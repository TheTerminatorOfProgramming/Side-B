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
import com.ttop.audiodeck.data.remote.youtube.model.YouTubeApiError
import com.ttop.audiodeck.data.remote.youtube.model.YouTubeApiErrorEnvelope
import com.ttop.audiodeck.data.remote.youtube.model.YouTubeSearchException
import com.ttop.audiodeck.data.remote.youtube.model.YouTubeSearchResponse
import com.ttop.audiodeck.data.remote.youtube.model.YouTubeVideosResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

class YouTubeService(private val client: HttpClient) {

    private val errorJson = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    suspend fun searchMusicVideos(
        songTitle: String,
        songArtist: String,
        songDurationMs: Long,
        apiKey: String,
        maxResults: Int = DEFAULT_MAX_RESULTS
    ): List<MusicVideoCandidate> {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            throw YouTubeSearchException.MissingApiKey()
        }

        val query = YouTubeVideoMatcher.buildSearchQuery(songTitle, songArtist)
        val searchHttpResponse = try {
            client.get("${BASE_URL}search") {
                parameter("part", "snippet")
                parameter("type", "video")
                parameter("videoCategoryId", MUSIC_CATEGORY_ID)
                parameter("videoEmbeddable", "true")
                parameter("maxResults", maxResults)
                parameter("q", query)
                parameter("key", trimmedKey)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            throw YouTubeSearchException.NetworkFailure(t.localizedMessage, t)
        }

        val searchResponse = parseResponseOrThrow<YouTubeSearchResponse>(searchHttpResponse)
        val snippetById = linkedMapOf<String, MusicVideoCandidate>()
        for (item in searchResponse.items) {
            val videoId = item.id?.videoId?.takeIf { it.isNotBlank() } ?: continue
            val snippet = item.snippet ?: continue
            snippetById[videoId] = MusicVideoCandidate(
                videoId = videoId,
                title = snippet.title.orEmpty(),
                channelTitle = snippet.channelTitle.orEmpty(),
                thumbnailUrl = snippet.thumbnails?.bestUrl()
            )
        }
        if (snippetById.isEmpty()) {
            return emptyList()
        }

        // Enrich with duration, embeddable status, and view count (costs only 1 quota unit).
        val enrichedCandidates = try {
            val detailsResponse = client.get("${BASE_URL}videos") {
                parameter("part", "contentDetails,status,statistics")
                parameter("id", snippetById.keys.joinToString(","))
                parameter("key", trimmedKey)
            }
            if (detailsResponse.status.isSuccess()) {
                val parsed = detailsResponse.body<YouTubeVideosResponse>()
                val detailsById = parsed.items.mapNotNull { detail ->
                    detail.id?.let { it to detail }
                }.toMap()
                snippetById.values.map { candidate ->
                    val detail = detailsById[candidate.videoId]
                    candidate.copy(
                        durationMs = YouTubeVideoMatcher.parseIso8601DurationMs(detail?.contentDetails?.duration),
                        viewCount = detail?.statistics?.viewCount?.toLongOrNull(),
                        embeddable = detail?.status?.embeddable ?: true
                    )
                }
            } else {
                snippetById.values.toList()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            snippetById.values.toList()
        }

        return YouTubeVideoMatcher.rankCandidates(
            songTitle = songTitle,
            songArtist = songArtist,
            songDurationMs = songDurationMs,
            candidates = enrichedCandidates
        )
    }

    private suspend inline fun <reified T> parseResponseOrThrow(response: HttpResponse): T {
        if (response.status.isSuccess()) {
            return response.body()
        }
        val rawBody = runCatching { response.bodyAsText() }.getOrDefault("")
        val parsedError = runCatching {
            errorJson.decodeFromString<YouTubeApiErrorEnvelope>(rawBody).error
        }.getOrNull()
        throw mapApiError(response.status.value, parsedError)
    }

    private fun mapApiError(httpCode: Int, error: YouTubeApiError?): YouTubeSearchException {
        val reasons = error?.errors?.mapNotNull { it.reason?.lowercase() }.orEmpty()
        val message = error?.message
        return when {
            reasons.any { it.contains("quota") || it == "ratelimitexceeded" } ->
                YouTubeSearchException.QuotaExceeded(message)
            reasons.any { it == "keyinvalid" || it == "badrequest" && message?.contains("API key", ignoreCase = true) == true } ||
                (httpCode == 400 && message?.contains("API key", ignoreCase = true) == true) ->
                YouTubeSearchException.InvalidApiKey(message)
            reasons.any { it == "accessnotconfigured" } ||
                (httpCode == 403 && message?.contains("has not been used", ignoreCase = true) == true) ->
                YouTubeSearchException.ApiDisabled(message)
            httpCode == 403 ->
                YouTubeSearchException.QuotaExceeded(message)
            else ->
                YouTubeSearchException.NetworkFailure(message ?: "HTTP $httpCode")
        }
    }

    companion object {
        const val BASE_URL = "https://www.googleapis.com/youtube/v3/"
        private const val MUSIC_CATEGORY_ID = "10"
        private const val DEFAULT_MAX_RESULTS = 8
    }
}
