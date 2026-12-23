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

package com.ttop.audiodeck.data.repository

import android.content.Context
import android.util.Log
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.core.model.player.MusicVideoProvider
import com.ttop.audiodeck.data.local.LocalMusicVideoResolver
import com.ttop.audiodeck.data.remote.youtube.InnerTubeService
import com.ttop.audiodeck.data.remote.youtube.YouTubeService
import com.ttop.audiodeck.data.remote.youtube.YouTubeVideoMatcher
import com.ttop.audiodeck.data.remote.youtube.model.MusicVideoCandidate
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class CachedMusicVideoEntry(
    val songId: Long,
    val cacheKey: String,
    val selectedVideoId: String,
    val candidates: List<MusicVideoCandidate>,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Serializable
private data class MusicVideoCachePayload(
    val entries: List<CachedMusicVideoEntry> = emptyList()
)

data class MusicVideoLookupResult(
    val selectedVideo: MusicVideoCandidate?,
    val candidates: List<MusicVideoCandidate>,
    val fromCache: Boolean,
    val providerUsed: MusicVideoProvider
)

class MusicVideoRepository(
    private val context: Context,
    private val youTubeService: YouTubeService,
    private val innerTubeService: InnerTubeService,
    private val localMusicVideoResolver: LocalMusicVideoResolver = LocalMusicVideoResolver(context)
) {
    private val cacheMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
    private var memoryCache: MutableMap<String, CachedMusicVideoEntry>? = null

    fun resolveActiveProvider(): MusicVideoProvider {
        return Preferences.musicVideoProvider.coerceForBuild(BuildConfig.ENABLE_INNERTUBE)
    }

    fun resolveActiveApiKey(): String {
        return Preferences.youtubeApiKey.trim().ifEmpty { BuildConfig.YOUTUBE_API_KEY.trim() }
    }

    fun hasBuiltInApiKey(): Boolean = BuildConfig.YOUTUBE_API_KEY.isNotBlank()

    suspend fun hasLocalMusicVideo(
        songFilePath: String,
        songContentUri: String?,
        songTitle: String
    ): Boolean = withContext(Dispatchers.IO) {
        localMusicVideoResolver.findLocalMusicVideos(
            songFilePath = songFilePath,
            songContentUri = songContentUri,
            songTitle = songTitle,
            location = Preferences.localMusicVideoLocation,
            customFolderUri = Preferences.localMusicVideoFolderUri
        ).isNotEmpty()
    }

    suspend fun findMusicVideo(
        songId: Long,
        songTitle: String,
        songArtist: String,
        songDurationMs: Long,
        songFilePath: String = "",
        songContentUri: String? = null,
        forceRefresh: Boolean = false
    ): MusicVideoLookupResult = withContext(Dispatchers.IO) {
        val provider = resolveActiveProvider()
        if (provider.usesLocalVideos) {
            val localMatches = localMusicVideoResolver.findLocalMusicVideos(
                songFilePath = songFilePath,
                songContentUri = songContentUri,
                songTitle = songTitle,
                location = Preferences.localMusicVideoLocation,
                customFolderUri = Preferences.localMusicVideoFolderUri
            )
            if (localMatches.isNotEmpty()) {
                val localCandidates = localMatches.map { match ->
                    MusicVideoCandidate(
                        videoId = "$LOCAL_VIDEO_ID_PREFIX${match.uri}",
                        title = songTitle.ifBlank { match.displayName.substringBeforeLast('.') },
                        channelTitle = match.displayName,
                        durationMs = match.durationMs ?: songDurationMs.takeIf { it > 0L },
                        embeddable = true,
                        localUri = match.uri
                    )
                }
                return@withContext MusicVideoLookupResult(
                    selectedVideo = localCandidates.first(),
                    candidates = localCandidates,
                    fromCache = false,
                    providerUsed = provider
                )
            }
            if (provider.isLocalOnly) {
                return@withContext MusicVideoLookupResult(
                    selectedVideo = null,
                    candidates = emptyList(),
                    fromCache = false,
                    providerUsed = provider
                )
            }
        }

        val cacheKey = YouTubeVideoMatcher.buildCacheKey(songTitle, songArtist)
        if (!forceRefresh) {
            val cached = getCachedEntry(songId, cacheKey)
            if (cached != null && cached.candidates.isNotEmpty()) {
                val selected = cached.candidates.firstOrNull { it.videoId == cached.selectedVideoId }
                    ?: cached.candidates.first()
                return@withContext MusicVideoLookupResult(
                    selectedVideo = selected,
                    candidates = cached.candidates,
                    fromCache = true,
                    providerUsed = provider
                )
            }
        }

        val ranked = when (provider) {
            MusicVideoProvider.InnerTube,
            MusicVideoProvider.LocalOrInnerTube -> {
                innerTubeService.searchMusicVideos(
                    songTitle = songTitle,
                    songArtist = songArtist,
                    songDurationMs = songDurationMs
                )
            }

            MusicVideoProvider.Official,
            MusicVideoProvider.LocalOrOfficial -> {
                val apiKey = resolveActiveApiKey()
                youTubeService.searchMusicVideos(
                    songTitle = songTitle,
                    songArtist = songArtist,
                    songDurationMs = songDurationMs,
                    apiKey = apiKey
                )
            }

            MusicVideoProvider.LocalOnly -> emptyList()
        }

        val best = ranked.firstOrNull()
        if (best != null) {
            saveCachedEntry(
                CachedMusicVideoEntry(
                    songId = songId,
                    cacheKey = cacheKey,
                    selectedVideoId = best.videoId,
                    candidates = ranked,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
        MusicVideoLookupResult(
            selectedVideo = best,
            candidates = ranked,
            fromCache = false,
            providerUsed = provider
        )
    }

    suspend fun saveSelectedVideo(
        songId: Long,
        songTitle: String,
        songArtist: String,
        selectedVideoId: String,
        candidates: List<MusicVideoCandidate>
    ) = withContext(Dispatchers.IO) {
        val remoteCandidates = candidates.filterNot { it.isLocal }
        if (remoteCandidates.isEmpty() || selectedVideoId.startsWith(LOCAL_VIDEO_ID_PREFIX)) {
            return@withContext
        }
        val cacheKey = YouTubeVideoMatcher.buildCacheKey(songTitle, songArtist)
        saveCachedEntry(
            CachedMusicVideoEntry(
                songId = songId,
                cacheKey = cacheKey,
                selectedVideoId = selectedVideoId,
                candidates = remoteCandidates,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        cacheMutex.withLock {
            memoryCache = linkedMapOf()
            runCatching { cacheFile().delete() }
        }
    }

    private suspend fun getCachedEntry(songId: Long, cacheKey: String): CachedMusicVideoEntry? {
        return cacheMutex.withLock {
            val map = loadCacheLocked()
            map[cacheKey] ?: if (songId > 0L) {
                map.values.firstOrNull { it.songId == songId }
            } else {
                null
            }
        }
    }

    private suspend fun saveCachedEntry(entry: CachedMusicVideoEntry) {
        cacheMutex.withLock {
            val map = loadCacheLocked()
            if (entry.songId > 0L) {
                val staleKeys = map.entries
                    .filter { it.key != entry.cacheKey && it.value.songId == entry.songId }
                    .map { it.key }
                staleKeys.forEach { map.remove(it) }
            }
            map[entry.cacheKey] = entry
            if (map.size > MAX_CACHE_ENTRIES) {
                val sortedKeys = map.entries
                    .asSequence()
                    .sortedBy { it.value.updatedAtMs }
                    .take(map.size - MAX_CACHE_ENTRIES)
                    .map { it.key }
                    .toList()
                sortedKeys.forEach { map.remove(it) }
            }
            persistCacheLocked(map)
        }
    }

    private fun loadCacheLocked(): MutableMap<String, CachedMusicVideoEntry> {
        memoryCache?.let { return it }
        val file = cacheFile()
        val loaded = linkedMapOf<String, CachedMusicVideoEntry>()
        if (file.isFile) {
            runCatching {
                val payload = json.decodeFromString<MusicVideoCachePayload>(file.readText())
                payload.entries.forEach { entry ->
                    loaded[entry.cacheKey] = entry
                }
            }.onFailure {
                Log.w(TAG, "Failed to read music video cache", it)
            }
        }
        memoryCache = loaded
        return loaded
    }

    private fun persistCacheLocked(map: Map<String, CachedMusicVideoEntry>) {
        runCatching {
            val target = cacheFile()
            val tmp = File(target.parentFile, "${target.name}.tmp")
            val serialized = json.encodeToString(MusicVideoCachePayload(map.values.toList()))
            tmp.writeText(serialized)
            if (!tmp.renameTo(target)) {
                target.writeText(serialized)
                tmp.delete()
            }
        }.onFailure {
            Log.w(TAG, "Failed to persist music video cache", it)
        }
    }

    private fun cacheFile(): File = File(context.filesDir, CACHE_FILE_NAME)

    companion object {
        private const val TAG = "MusicVideoRepository"
        private const val CACHE_FILE_NAME = "music_video_cache.json"
        private const val MAX_CACHE_ENTRIES = 500
        private const val LOCAL_VIDEO_ID_PREFIX = "local:"
    }
}
