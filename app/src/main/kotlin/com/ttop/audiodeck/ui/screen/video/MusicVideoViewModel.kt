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

package com.ttop.audiodeck.ui.screen.video

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation
import com.ttop.audiodeck.core.model.player.MusicVideoProvider
import com.ttop.audiodeck.data.remote.youtube.YouTubeCaptionsService
import com.ttop.audiodeck.data.remote.youtube.YouTubeCaptionsStatus
import com.ttop.audiodeck.data.remote.youtube.YouTubeCaptionsTrack
import com.ttop.audiodeck.data.remote.youtube.model.MusicVideoCandidate
import com.ttop.audiodeck.data.remote.youtube.model.YouTubeSearchException
import com.ttop.audiodeck.data.repository.MusicVideoRepository
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class MusicVideoErrorType {
    MISSING_API_KEY,
    INVALID_API_KEY,
    QUOTA_EXCEEDED,
    API_DISABLED,
    NO_LOCAL_VIDEO,
    NO_RESULTS,
    NETWORK_ERROR
}

@Immutable
data class MusicVideoUiState(
    val songId: Long = -1L,
    val songTitle: String = "",
    val songArtist: String = "",
    val songDurationMs: Long = 0L,
    val songFilePath: String = "",
    val songContentUri: String? = null,
    val isLoading: Boolean = false,
    val selectedVideo: MusicVideoCandidate? = null,
    val candidates: List<MusicVideoCandidate> = emptyList(),
    val fromCache: Boolean = false,
    val activeProvider: MusicVideoProvider = MusicVideoProvider.Official,
    val errorType: MusicVideoErrorType? = null,
    val errorDetail: String? = null,
    val embedErrorCode: Int? = null,
    val captionsTrack: YouTubeCaptionsTrack = YouTubeCaptionsTrack(),
    val hasCustomApiKey: Boolean = false,
    val hasBuiltInApiKey: Boolean = false
)

class MusicVideoViewModel(
    private val repository: MusicVideoRepository,
    private val captionsService: YouTubeCaptionsService
) : ViewModel() {

    private var loadJob: Job? = null
    private var captionsJob: Job? = null
    private var lastRequestedSongId: Long = -1L
    private var lastRequestedProvider: MusicVideoProvider? = null
    private var lastRequestedLocalLocation: LocalMusicVideoLocation? = null
    private var lastRequestedLocalFolderUri: String? = null

    private val _uiState = MutableStateFlow(
        MusicVideoUiState(
            activeProvider = repository.resolveActiveProvider(),
            hasCustomApiKey = Preferences.youtubeApiKey.isNotBlank(),
            hasBuiltInApiKey = repository.hasBuiltInApiKey()
        )
    )
    val uiState: StateFlow<MusicVideoUiState> = _uiState.asStateFlow()

    suspend fun hasLocalVideoForSong(
        songFilePath: String,
        songContentUri: String?,
        songTitle: String
    ): Boolean = repository.hasLocalMusicVideo(
        songFilePath = songFilePath,
        songContentUri = songContentUri,
        songTitle = songTitle
    )

    fun loadForSongIfNeeded(
        songId: Long,
        songTitle: String,
        songArtist: String,
        songDurationMs: Long,
        songFilePath: String = "",
        songContentUri: String? = null
    ) {
        if (!Preferences.enableMusicVideo) return
        if (songId <= 0L || songTitle.isBlank()) return
        val provider = repository.resolveActiveProvider()
        val localLocation = Preferences.localMusicVideoLocation
        val localFolderUri = Preferences.localMusicVideoFolderUri
        val localConfigChanged = provider.usesLocalVideos &&
            (localLocation != lastRequestedLocalLocation ||
                (localLocation == LocalMusicVideoLocation.CustomFolder &&
                    localFolderUri != lastRequestedLocalFolderUri))
        val sameRequest = songId == lastRequestedSongId &&
            provider == lastRequestedProvider &&
            !localConfigChanged &&
            (_uiState.value.isLoading || _uiState.value.selectedVideo != null)
        if (sameRequest) return

        val forceRefresh = songId == lastRequestedSongId &&
            (provider != lastRequestedProvider || localConfigChanged)
        loadForSong(
            songId = songId,
            songTitle = songTitle,
            songArtist = songArtist,
            songDurationMs = songDurationMs,
            songFilePath = songFilePath,
            songContentUri = songContentUri,
            forceRefresh = forceRefresh
        )
    }

    fun loadForSong(
        songId: Long,
        songTitle: String,
        songArtist: String,
        songDurationMs: Long,
        songFilePath: String = "",
        songContentUri: String? = null,
        forceRefresh: Boolean = false
    ) {
        if (!Preferences.enableMusicVideo) return
        val provider = repository.resolveActiveProvider()
        lastRequestedSongId = songId
        lastRequestedProvider = provider
        lastRequestedLocalLocation = Preferences.localMusicVideoLocation
        lastRequestedLocalFolderUri = Preferences.localMusicVideoFolderUri
        loadJob?.cancel()

        _uiState.update {
            it.copy(
                songId = songId,
                songTitle = songTitle,
                songArtist = songArtist,
                songDurationMs = songDurationMs,
                songFilePath = songFilePath,
                songContentUri = songContentUri,
                isLoading = true,
                selectedVideo = if (it.songId == songId && !forceRefresh) it.selectedVideo else null,
                candidates = if (it.songId == songId && !forceRefresh) it.candidates else emptyList(),
                activeProvider = provider,
                errorType = null,
                errorDetail = null,
                embedErrorCode = null,
                hasCustomApiKey = Preferences.youtubeApiKey.isNotBlank(),
                hasBuiltInApiKey = repository.hasBuiltInApiKey()
            )
        }

        loadJob = viewModelScope.launch {
            try {
                val result = repository.findMusicVideo(
                    songId = songId,
                    songTitle = songTitle,
                    songArtist = songArtist,
                    songDurationMs = songDurationMs,
                    songFilePath = songFilePath,
                    songContentUri = songContentUri,
                    forceRefresh = forceRefresh
                )
                if (result.selectedVideo == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedVideo = null,
                            candidates = emptyList(),
                            fromCache = result.fromCache,
                            activeProvider = result.providerUsed,
                            errorType = if (result.providerUsed.isLocalOnly) {
                                MusicVideoErrorType.NO_LOCAL_VIDEO
                            } else {
                                MusicVideoErrorType.NO_RESULTS
                            }
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedVideo = result.selectedVideo,
                            candidates = result.candidates,
                            fromCache = result.fromCache,
                            activeProvider = result.providerUsed,
                            errorType = null,
                            errorDetail = null,
                            embedErrorCode = null
                        )
                    }
                }
            } catch (e: YouTubeSearchException) {
                val type = when (e) {
                    is YouTubeSearchException.MissingApiKey -> MusicVideoErrorType.MISSING_API_KEY
                    is YouTubeSearchException.InvalidApiKey -> MusicVideoErrorType.INVALID_API_KEY
                    is YouTubeSearchException.QuotaExceeded -> MusicVideoErrorType.QUOTA_EXCEEDED
                    is YouTubeSearchException.ApiDisabled -> MusicVideoErrorType.API_DISABLED
                    is YouTubeSearchException.NetworkFailure -> MusicVideoErrorType.NETWORK_ERROR
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        activeProvider = provider,
                        errorType = type,
                        errorDetail = e.message
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        activeProvider = provider,
                        errorType = MusicVideoErrorType.NETWORK_ERROR,
                        errorDetail = t.localizedMessage
                    )
                }
            }
        }
    }

    fun selectCandidate(candidate: MusicVideoCandidate) {
        val current = _uiState.value
        if (current.selectedVideo?.videoId == candidate.videoId && current.embedErrorCode == null) {
            return
        }
        _uiState.update {
            it.copy(
                selectedVideo = candidate,
                embedErrorCode = null
            )
        }
        viewModelScope.launch {
            repository.saveSelectedVideo(
                songId = current.songId,
                songTitle = current.songTitle,
                songArtist = current.songArtist,
                selectedVideoId = candidate.videoId,
                candidates = current.candidates
            )
        }
    }

    fun tryNextCandidate(): Boolean {
        val current = _uiState.value
        val activeId = current.selectedVideo?.videoId ?: return false
        val index = current.candidates.indexOfFirst { it.videoId == activeId }
        val next = current.candidates.getOrNull(index + 1) ?: return false
        selectCandidate(next)
        return true
    }

    fun onEmbedPlayerError(errorCode: Int) {
        _uiState.update { it.copy(embedErrorCode = errorCode) }
    }

    fun onEmbedPlayerBuffering() {
        if (_uiState.value.embedErrorCode != null) {
            _uiState.update { it.copy(embedErrorCode = null) }
        }
    }

    fun onEmbedPlayerPlaying() {
        if (_uiState.value.embedErrorCode != null) {
            _uiState.update { it.copy(embedErrorCode = null) }
        }
    }

    fun saveApiKeyAndRetry(rawKey: String) {
        Preferences.youtubeApiKey = rawKey.trim()
        refresh()
    }

    fun switchToInnerTubeAndRetry() {
        if (!BuildConfig.ENABLE_INNERTUBE) return
        Preferences.musicVideoProvider = Preferences.musicVideoProvider.withInnerTubeFallback()
        refresh()
    }

    fun loadCaptionsForVideo(
        videoId: String,
        preferredLanguage: String = Locale.getDefault().toLanguageTag()
    ) {
        if (_uiState.value.selectedVideo?.isLocal == true) return
        val cleanId = videoId.trim()
        if (cleanId.isBlank()) return
        val existing = _uiState.value.captionsTrack
        if (existing.videoId == cleanId &&
            (existing.status == YouTubeCaptionsStatus.LOADING ||
                existing.status == YouTubeCaptionsStatus.AVAILABLE ||
                existing.status == YouTubeCaptionsStatus.UNAVAILABLE)
        ) {
            return
        }

        captionsJob?.cancel()
        _uiState.update {
            it.copy(
                captionsTrack = YouTubeCaptionsTrack(
                    videoId = cleanId,
                    status = YouTubeCaptionsStatus.LOADING
                )
            )
        }

        captionsJob = viewModelScope.launch {
            val loaded = try {
                captionsService.fetchCaptions(cleanId, preferredLanguage)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                YouTubeCaptionsTrack(
                    videoId = cleanId,
                    status = YouTubeCaptionsStatus.UNAVAILABLE
                )
            }
            _uiState.update { state ->
                if (state.selectedVideo?.videoId == cleanId) {
                    state.copy(captionsTrack = loaded)
                } else {
                    state
                }
            }
        }
    }

    fun refresh() {
        val current = _uiState.value
        if (current.songId <= 0L || current.songTitle.isBlank()) return
        loadForSong(
            songId = current.songId,
            songTitle = current.songTitle,
            songArtist = current.songArtist,
            songDurationMs = current.songDurationMs,
            songFilePath = current.songFilePath,
            songContentUri = current.songContentUri,
            forceRefresh = true
        )
    }
}
