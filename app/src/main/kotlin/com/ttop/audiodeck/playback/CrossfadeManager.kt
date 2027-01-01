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

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.ttop.audiodeck.playback.equalizer.EqualizerManager
import com.ttop.audiodeck.playback.extractor.SideBExtractorsFactory
import com.ttop.audiodeck.playback.renderer.AlacWorkaroundCodecSelector
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

/**
 * Manages seamless, gapless audio crossfading between tracks in ExoPlayer (Media3).
 *
 * Uses a dual-player architecture (Primary Player and Secondary Player) configured with
 * independent audio attributes (`handleAudioFocus = false` on secondary) to prevent AudioFocus
 * ducking conflicts or audio drops. Implements constant-power trigonometric (equal-power)
 * crossfading curves to maintain consistent acoustic loudness throughout track transitions.
 */
@OptIn(UnstableApi::class)
class CrossfadeManager(
    private val context: Context,
    private val primaryPlayer: AdvancedForwardingPlayer,
    private val equalizerManager: EqualizerManager,
    private val scope: CoroutineScope
) {
    private var secondaryExoPlayer: ExoPlayer? = null
    private var monitorJob: Job? = null
    private var crossfadeJob: Job? = null
    var isCrossfading = false
        private set
    private var lastCrossfadedFromIndex = -1
    private var isInternalCrossfadeSeek = false

    private val playerListener = object : Player.Listener {
        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
                lastCrossfadedFromIndex = -1
                if (!isInternalCrossfadeSeek && isCrossfading) {
                    cancelActiveCrossfade()
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // Reset crossfade tracker and abort any active crossfade on external track changes
            lastCrossfadedFromIndex = -1
            if (!isInternalCrossfadeSeek && isCrossfading) {
                cancelActiveCrossfade()
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            // Reset crossfade tracker and abort any active crossfade on manual seeks or queue changes
            lastCrossfadedFromIndex = -1
            if (!isInternalCrossfadeSeek &&
                isCrossfading &&
                (reason == Player.DISCONTINUITY_REASON_SEEK ||
                    reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT ||
                    reason == Player.DISCONTINUITY_REASON_REMOVE ||
                    reason == Player.DISCONTINUITY_REASON_SKIP)
            ) {
                cancelActiveCrossfade()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            lastCrossfadedFromIndex = -1
            if (isCrossfading) {
                cancelActiveCrossfade()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (!isInternalCrossfadeSeek &&
                isCrossfading &&
                shouldAbortCrossfadeOnState(playbackState, primaryPlayer.playerError != null)
            ) {
                cancelActiveCrossfade()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                startMonitorIfNeeded()
            } else {
                monitorJob?.cancel()
                monitorJob = null
            }

            // Synchronize play/pause state of the secondary player with the primary player
            secondaryExoPlayer?.let { secondary ->
                if (isPlaying) {
                    if (!secondary.isPlaying && secondary.playbackState != Player.STATE_ENDED) {
                        secondary.play()
                    }
                } else {
                    if (secondary.isPlaying) {
                        secondary.pause()
                    }
                }
            }
        }
    }

    init {
        primaryPlayer.addListener(playerListener)
        if (primaryPlayer.isPlaying) {
            startMonitorIfNeeded()
        }
    }

    private fun startMonitorIfNeeded() {
        if (monitorJob?.isActive == true) return
        monitorJob = scope.launch {
            while (primaryPlayer.isPlaying) {
                val crossfadeEnabled = Preferences.enableCrossfade
                val pauseAtEnd = primaryPlayer.exoPlayer.pauseAtEndOfMediaItems
                val repeatMode = primaryPlayer.repeatMode

                if (isCrossfading && (pauseAtEnd || repeatMode == Player.REPEAT_MODE_ONE)) {
                    cancelActiveCrossfade()
                } else if (crossfadeEnabled && !isCrossfading) {
                    val duration = primaryPlayer.duration
                    val position = primaryPlayer.currentPosition
                    val fadeDuration = Preferences.crossfadeDuration
                    val currentIndex = primaryPlayer.currentMediaItemIndex
                    val nextIndex = primaryPlayer.nextMediaItemIndex

                    if (shouldTriggerCrossfade(
                            crossfadeEnabled = true,
                            isCrossfading = false,
                            pauseAtEndOfMediaItems = pauseAtEnd,
                            repeatMode = repeatMode,
                            durationMs = duration,
                            positionMs = position,
                            fadeDurationMs = fadeDuration,
                            currentIndex = currentIndex,
                            nextIndex = nextIndex,
                            lastCrossfadedFromIndex = lastCrossfadedFromIndex
                        )
                    ) {
                        lastCrossfadedFromIndex = currentIndex
                        executeCrossfade(fadeDuration)
                    }
                }
                delay(if (crossfadeEnabled) 100.milliseconds else 500.milliseconds)
            }
        }
    }

    /**
     * Executes the dual-player crossfade transition from the current track to the next track.
     * The primary player continues playing the outgoing track while the secondary player
     * fades in the incoming track. Once complete, control is handed over to the primary player.
     */
    private fun executeCrossfade(fadeDuration: Long) {
        val currentMediaItem = primaryPlayer.currentMediaItem ?: return
        val currentPosition = primaryPlayer.currentPosition
        releaseSecondaryPlayer(secondaryExoPlayer)
        crossfadeJob?.cancel()
        isCrossfading = true

        crossfadeJob = scope.launch {
            val targetVolume = equalizerManager.soundSettings.value.volume.currentVolume
            var secondary: ExoPlayer? = null
            try {
                if (!isCrossfading ||
                    primaryPlayer.exoPlayer.pauseAtEndOfMediaItems ||
                    primaryPlayer.repeatMode == Player.REPEAT_MODE_ONE
                ) {
                    return@launch
                }

                // Setup secondary player to take over playing the OUTGOING track (Track A)
                // from currentPosition at currentVolume, ensuring Track A continues uninterrupted.
                val audioAttributes = AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build()

                secondary = ExoPlayer.Builder(context)
                    .setAudioAttributes(audioAttributes, false)
                    .setRenderersFactory(
                        DefaultRenderersFactory(context)
                            .setEnableAudioFloatOutput(equalizerManager.soundSettings.value.audioFloatOutput)
                            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                            .setMediaCodecSelector(AlacWorkaroundCodecSelector())
                            .setEnableDecoderFallback(true)
                    )
                    .setMediaSourceFactory(
                        DefaultMediaSourceFactory(
                            context,
                            SideBExtractorsFactory(
                                enableMp3IndexSeeking = Preferences.isMp3IndexSeeking
                            )
                        )
                    )
                    .setSkipSilenceEnabled(equalizerManager.soundSettings.value.skipSilence)
                    .build().also {
                        releaseSecondaryPlayer(secondaryExoPlayer)
                        secondaryExoPlayer = it
                        it.playbackParameters = primaryPlayer.playbackParameters
                        it.setMediaItem(currentMediaItem)
                        it.volume = 0f
                        it.playWhenReady = false
                        it.seekTo(currentPosition)
                        it.prepare()
                    }

                // Wait until secondary player is buffered and READY without overlapping audio
                var waited = 0
                while (secondary.playbackState != Player.STATE_READY && waited < 1000 && isCrossfading) {
                    delay(10.milliseconds)
                    waited += 10
                }

                if (!isCrossfading ||
                    secondary.playbackState != Player.STATE_READY ||
                    primaryPlayer.exoPlayer.pauseAtEndOfMediaItems ||
                    primaryPlayer.repeatMode == Player.REPEAT_MODE_ONE
                ) {
                    return@launch
                }

                val resolvedNextIndex = resolveCrossfadeTargetIndex(
                    nextIndex = primaryPlayer.nextMediaItemIndex,
                    currentIndex = primaryPlayer.currentMediaItemIndex,
                    mediaItemCount = primaryPlayer.mediaItemCount
                )
                if (resolvedNextIndex == C.INDEX_UNSET) {
                    return@launch
                }

                // Capture live position right at handoff to avoid position drift/stutter
                val handoffPosition = primaryPlayer.currentPosition
                val liveVolume = primaryPlayer.volume
                secondary.playbackParameters = primaryPlayer.playbackParameters
                secondary.seekTo(handoffPosition)
                secondary.volume = liveVolume
                secondary.playWhenReady = primaryPlayer.isPlaying

                // Switch primaryPlayer to the INCOMING track (Track B) starting silently
                primaryPlayer.volume = 0f
                isInternalCrossfadeSeek = true
                try {
                    primaryPlayer.seekTo(resolvedNextIndex, 0L)
                } finally {
                    isInternalCrossfadeSeek = false
                }
                if (secondary.playWhenReady) {
                    primaryPlayer.play()
                }

                // Wait until primaryPlayer is ready playing Track B (pausing cleanly if user paused)
                waited = 0
                while ((primaryPlayer.playbackState != Player.STATE_READY ||
                        (primaryPlayer.playWhenReady && !primaryPlayer.isPlaying)) &&
                    waited < 1000 && isCrossfading &&
                    !shouldAbortCrossfadeOnState(primaryPlayer.playbackState, primaryPlayer.playerError != null)
                ) {
                    delay(10.milliseconds)
                    waited += 10
                }

                if (!isCrossfading ||
                    shouldAbortCrossfadeOnState(primaryPlayer.playbackState, primaryPlayer.playerError != null)
                ) {
                    return@launch
                }

                val steps = 30
                val interval = (fadeDuration / steps).coerceAtLeast(1L)
                val delta = 1f / steps
                var progress = 0f

                // Equal-power crossfade loop:
                // Outgoing track (secondary) fades out using cosine curve (liveVolume -> 0f)
                // Incoming track (primaryPlayer) fades in using sine curve (0f -> targetVolume)
                while (progress < 1f && isCrossfading) {
                    if (shouldAbortCrossfadeOnState(primaryPlayer.playbackState, primaryPlayer.playerError != null)) {
                        break
                    }
                    if (!primaryPlayer.isPlaying) {
                        delay(50.milliseconds)
                        continue
                    }
                    progress = (progress + delta).coerceAtMost(1f)
                    val angle = progress * (Math.PI / 2.0)
                    val secVol = (cos(angle).toFloat() * liveVolume).coerceIn(0f, liveVolume)
                    val primVol = (sin(angle).toFloat() * targetVolume).coerceIn(0f, targetVolume)

                    if (secondary.playbackState != Player.STATE_ENDED) {
                        secondary.volume = secVol
                    }
                    primaryPlayer.volume = primVol
                    delay(interval.milliseconds)
                }
            } finally {
                // Cleanup: release this job's secondary player at most once; only reset shared state if still active.
                releaseSecondaryPlayer(secondary)
                val isCurrentJob = crossfadeJob === coroutineContext[Job]
                if (isCurrentJob) {
                    crossfadeJob = null
                    isCrossfading = false
                    primaryPlayer.volume = equalizerManager.soundSettings.value.volume.currentVolume
                }
            }
        }
    }

    /**
     * Releases [target] only if it is still the active [secondaryExoPlayer], preventing duplicate
     * stop()/release() calls when both [cancelActiveCrossfade] and the job's finally block run.
     */
    private fun releaseSecondaryPlayer(target: ExoPlayer?) {
        if (target == null || secondaryExoPlayer !== target) return
        secondaryExoPlayer = null
        runCatching { target.stop() }
        runCatching { target.release() }
    }

    /**
     * Immediately aborts any in-progress crossfade and releases the outgoing secondary player.
     */
    fun cancelActiveCrossfade(restoreVolume: Boolean = true) {
        val wasCrossfading = isCrossfading || crossfadeJob != null || secondaryExoPlayer != null
        isCrossfading = false
        crossfadeJob?.cancel()
        crossfadeJob = null
        releaseSecondaryPlayer(secondaryExoPlayer)
        if (wasCrossfading && restoreVolume) {
            primaryPlayer.volume = equalizerManager.soundSettings.value.volume.currentVolume
        }
    }

    /**
     * Releases listeners and player resources.
     */
    fun release() {
        primaryPlayer.removeListener(playerListener)
        monitorJob?.cancel()
        monitorJob = null
        cancelActiveCrossfade(restoreVolume = false)
    }

    companion object {
        internal fun shouldAbortCrossfadeOnState(
            playbackState: Int,
            hasError: Boolean
        ): Boolean = hasError ||
            playbackState == Player.STATE_IDLE ||
            playbackState == Player.STATE_ENDED

        internal fun resolveCrossfadeTargetIndex(
            nextIndex: Int,
            currentIndex: Int,
            mediaItemCount: Int
        ): Int {
            if (mediaItemCount <= 1) return C.INDEX_UNSET
            if (nextIndex == C.INDEX_UNSET || nextIndex !in 0 until mediaItemCount) return C.INDEX_UNSET
            if (nextIndex == currentIndex) return C.INDEX_UNSET
            return nextIndex
        }

        internal fun shouldTriggerCrossfade(
            crossfadeEnabled: Boolean,
            isCrossfading: Boolean,
            pauseAtEndOfMediaItems: Boolean,
            repeatMode: Int,
            durationMs: Long,
            positionMs: Long,
            fadeDurationMs: Long,
            currentIndex: Int,
            nextIndex: Int,
            lastCrossfadedFromIndex: Int
        ): Boolean {
            if (!crossfadeEnabled || isCrossfading || pauseAtEndOfMediaItems) return false
            if (repeatMode == Player.REPEAT_MODE_ONE) return false
            if (durationMs == C.TIME_UNSET || durationMs <= (fadeDurationMs + 1000L)) return false
            val remaining = durationMs - positionMs
            return remaining <= fadeDurationMs &&
                nextIndex != C.INDEX_UNSET &&
                nextIndex != currentIndex &&
                currentIndex != lastCrossfadedFromIndex
        }
    }
}
