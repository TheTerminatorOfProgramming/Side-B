/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.data.remote.youtube

import com.ttop.audiodeck.data.remote.youtube.model.MusicVideoCandidate
import com.ttop.audiodeck.data.remote.youtube.model.YouTubeSearchException
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Unofficial YouTube InnerTube `/youtubei/v1/search` client for non-Play builds.
 * Searches YouTube without requiring a Google Cloud API key and feeds results into
 * [YouTubeVideoMatcher.rankCandidates] for playback in the embedded IFrame player.
 */
class InnerTubeService(private val client: HttpClient) {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    suspend fun searchMusicVideos(
        songTitle: String,
        songArtist: String,
        songDurationMs: Long,
        maxResults: Int = DEFAULT_MAX_RESULTS
    ): List<MusicVideoCandidate> {
        val query = YouTubeVideoMatcher.buildSearchQuery(songTitle, songArtist)
        val payload = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", CLIENT_NAME)
                    put("clientVersion", CLIENT_VERSION)
                    put("hl", "en")
                    put("gl", "US")
                }
            }
            put("query", query)
            // Standard YouTube search filter for Videos only (excludes channels/playlists).
            put("params", VIDEOS_ONLY_PARAMS)
        }.toString()

        val response = try {
            client.post(SEARCH_URL) {
                contentType(ContentType.Application.Json)
                header("User-Agent", WEB_USER_AGENT)
                header("Origin", "https://www.youtube.com")
                header("Referer", "https://www.youtube.com/")
                header("X-YouTube-Client-Name", "1")
                header("X-YouTube-Client-Version", CLIENT_VERSION)
                setBody(payload)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            throw YouTubeSearchException.NetworkFailure(t.localizedMessage, t)
        }

        if (!response.status.isSuccess()) {
            throw YouTubeSearchException.NetworkFailure("InnerTube HTTP ${response.status.value}")
        }

        val rawBody = try {
            response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            throw YouTubeSearchException.NetworkFailure(t.localizedMessage, t)
        }

        val extracted = parseInnerTubeSearchResponse(rawBody, maxResults)
        return YouTubeVideoMatcher.rankCandidates(
            songTitle = songTitle,
            songArtist = songArtist,
            songDurationMs = songDurationMs,
            candidates = extracted
        )
    }

    internal fun parseInnerTubeSearchResponse(
        rawJson: String,
        maxResults: Int = DEFAULT_MAX_RESULTS
    ): List<MusicVideoCandidate> {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return emptyList()
        val results = mutableListOf<MusicVideoCandidate>()
        val seenIds = hashSetOf<String>()
        collectVideoRenderers(root, results, seenIds, maxResults)
        return results
    }

    private fun collectVideoRenderers(
        element: JsonElement,
        out: MutableList<MusicVideoCandidate>,
        seenIds: MutableSet<String>,
        limit: Int
    ) {
        if (out.size >= limit) return
        when (element) {
            is JsonObject -> {
                val renderer = element["videoRenderer"] as? JsonObject
                if (renderer != null) {
                    parseVideoRenderer(renderer)?.let { candidate ->
                        if (seenIds.add(candidate.videoId)) {
                            out.add(candidate)
                        }
                    }
                    if (out.size >= limit) return
                }
                for ((key, value) in element) {
                    if (key != "videoRenderer") {
                        collectVideoRenderers(value, out, seenIds, limit)
                        if (out.size >= limit) return
                    }
                }
            }
            is JsonArray -> {
                for (item in element) {
                    collectVideoRenderers(item, out, seenIds, limit)
                    if (out.size >= limit) return
                }
            }
            else -> Unit
        }
    }

    private fun parseVideoRenderer(renderer: JsonObject): MusicVideoCandidate? {
        val videoId = renderer["videoId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return null
        val title = extractText(renderer["title"]).orEmpty()
        if (title.isBlank()) return null

        val channelTitle = extractText(renderer["ownerText"])
            ?: extractText(renderer["longBylineText"])
            ?: extractText(renderer["shortBylineText"])
            ?: ""

        val thumbnailUrl = extractBestThumbnail(renderer["thumbnail"])
        val lengthText = extractText(renderer["lengthText"])
        val viewCountText = extractText(renderer["viewCountText"])
            ?: extractText(renderer["shortViewCountText"])

        return MusicVideoCandidate(
            videoId = videoId,
            title = title,
            channelTitle = channelTitle,
            thumbnailUrl = thumbnailUrl,
            durationMs = YouTubeVideoMatcher.parseClockDurationMs(lengthText),
            viewCount = YouTubeVideoMatcher.parseViewCount(viewCountText),
            embeddable = true
        )
    }

    private fun extractText(element: JsonElement?): String? {
        val obj = element as? JsonObject ?: return null
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return null
        val joined = buildString {
            for (run in runs) {
                val text = (run as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull
                if (text != null) append(text)
            }
        }.trim()
        return joined.ifEmpty { null }
    }

    private fun extractBestThumbnail(element: JsonElement?): String? {
        val thumbnails = (element as? JsonObject)?.get("thumbnails") as? JsonArray ?: return null
        val rawUrl = thumbnails
            .mapNotNull { (it as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull }
            .lastOrNull()
            ?: return null
        return if (rawUrl.startsWith("//")) "https:$rawUrl" else rawUrl
    }

    companion object {
        private const val SEARCH_URL = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false"
        private const val CLIENT_NAME = "WEB"
        private const val CLIENT_VERSION = "2.20250101.00.00"
        private const val VIDEOS_ONLY_PARAMS = "EgIQAQ%3D%3D"
        private const val WEB_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private const val DEFAULT_MAX_RESULTS = 10
    }
}
