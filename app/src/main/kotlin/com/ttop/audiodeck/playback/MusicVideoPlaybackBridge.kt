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

package com.ttop.audiodeck.playback

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Snapshot of in-app YouTube music video playback state shared between the embedded player UI
 * and [PlaybackService] / [MusicVideoSessionPlayer] so Media3's live media session and
 * notification treat an active music video identically to an ExoPlayer track.
 */
data class MusicVideoPlaybackState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val videoId: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

/**
 * Process-wide bridge between the embedded YouTube IFrame player, MiniPlayer, and [PlaybackService].
 */
object MusicVideoPlaybackBridge {

    private const val END_OF_VIDEO_RESET_MARGIN_MS = 2_000L

    sealed interface Command {
        data object Play : Command
        data object Pause : Command
        data object TogglePlayPause : Command
        data class SeekTo(val positionMs: Long) : Command
    }

    private val _state = MutableStateFlow(MusicVideoPlaybackState())
    val state: StateFlow<MusicVideoPlaybackState> = _state.asStateFlow()

    /**
     * Last known playback position (ms) keyed by YouTube `videoId`, retained across WebView
     * disposal/recreation so reopening or re-entering a video resumes where it left off.
     */
    private val resumePositionsMs = ConcurrentHashMap<String, Long>()

    @Volatile
    private var handlerOwner: Any? = null

    @Volatile
    private var commandHandler: ((Command) -> Unit)? = null

    val isActive: Boolean
        get() = _state.value.isActive

    val isPlaying: Boolean
        get() = _state.value.isActive && _state.value.isPlaying

    fun registerCommandHandler(owner: Any, handler: (Command) -> Unit) {
        handlerOwner = owner
        commandHandler = handler
    }

    fun unregisterCommandHandler(owner: Any) {
        if (handlerOwner === owner) {
            handlerOwner = null
            commandHandler = null
        }
    }

    fun dispatchCommand(command: Command): Boolean {
        val handler = commandHandler ?: return false
        handler(command)
        return true
    }

    fun getResumePositionMs(videoId: String): Long {
        if (videoId.isBlank()) return 0L
        return resumePositionsMs[videoId] ?: 0L
    }

    fun clearResumePosition(videoId: String) {
        if (videoId.isNotBlank()) {
            resumePositionsMs.remove(videoId)
        }
    }

    fun clearAllResumePositions() {
        resumePositionsMs.clear()
    }

    fun markVideoEnded(videoId: String) {
        clearResumePosition(videoId)
    }

    fun updatePlayback(
        isActive: Boolean,
        isPlaying: Boolean,
        isBuffering: Boolean = false,
        title: String = _state.value.title,
        artist: String = _state.value.artist,
        videoId: String = _state.value.videoId
    ) {
        val previous = _state.value
        val next = if (!isActive) {
            if (previous.videoId.isNotBlank() && previous.positionMs > 0L) {
                val nearEnd = previous.durationMs > 0L &&
                    previous.positionMs >= (previous.durationMs - END_OF_VIDEO_RESET_MARGIN_MS)
                if (nearEnd) {
                    resumePositionsMs.remove(previous.videoId)
                } else {
                    resumePositionsMs[previous.videoId] = previous.positionMs
                }
            }
            MusicVideoPlaybackState()
        } else {
            val videoChanged = videoId.isNotEmpty() && previous.videoId.isNotEmpty() && videoId != previous.videoId
            val restoredPosition = if (videoChanged || !previous.isActive) {
                getResumePositionMs(videoId)
            } else {
                previous.positionMs.takeIf { it > 0L } ?: getResumePositionMs(videoId)
            }
            MusicVideoPlaybackState(
                isActive = true,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                title = title,
                artist = artist,
                videoId = videoId,
                positionMs = restoredPosition,
                durationMs = if (videoChanged || !previous.isActive) 0L else previous.durationMs
            )
        }
        _state.value = next
    }

    fun updateProgress(positionMs: Long, durationMs: Long) {
        val safePosition = positionMs.coerceAtLeast(0L)
        val safeDuration = durationMs.coerceAtLeast(0L)
        _state.update { current ->
            if (!current.isActive) {
                current
            } else {
                val effectiveDuration = if (safeDuration > 0L) safeDuration else current.durationMs
                if (current.videoId.isNotBlank()) {
                    val nearEnd = effectiveDuration > 0L &&
                        safePosition >= (effectiveDuration - END_OF_VIDEO_RESET_MARGIN_MS)
                    if (nearEnd) {
                        resumePositionsMs.remove(current.videoId)
                    } else if (safePosition > 0L) {
                        resumePositionsMs[current.videoId] = safePosition
                    }
                }
                current.copy(
                    positionMs = safePosition,
                    durationMs = effectiveDuration
                )
            }
        }
    }

    fun clear(owner: Any? = null) {
        if (owner == null || handlerOwner === owner) {
            val current = _state.value
            if (current.videoId.isNotBlank() && current.positionMs > 0L) {
                val nearEnd = current.durationMs > 0L &&
                    current.positionMs >= (current.durationMs - END_OF_VIDEO_RESET_MARGIN_MS)
                if (nearEnd) {
                    resumePositionsMs.remove(current.videoId)
                } else {
                    resumePositionsMs[current.videoId] = current.positionMs
                }
            }
            handlerOwner = null
            commandHandler = null
            _state.value = MusicVideoPlaybackState()
        }
    }
}
