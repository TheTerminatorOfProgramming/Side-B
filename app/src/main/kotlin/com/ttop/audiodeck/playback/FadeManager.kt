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

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.ttop.audiodeck.playback.equalizer.EqualizerManager
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Manages smooth Play/Pause Fade In and Fade Out effects without ever fading during seeks
 * or when starting a new track from the beginning.
 */
@OptIn(UnstableApi::class)
class FadeManager(
    private val player: Player,
    private val scope: CoroutineScope,
    private val isPauseFadeEnabled: () -> Boolean,
    private val getTargetVolume: () -> Float,
    private val fadeDurationMs: Long = DEFAULT_FADE_DURATION_MS
) {
    constructor(
        player: AdvancedForwardingPlayer,
        equalizerManager: EqualizerManager,
        scope: CoroutineScope
    ) : this(
        player = player,
        scope = scope,
        isPauseFadeEnabled = { Preferences.enablePauseFade },
        getTargetVolume = { equalizerManager.soundSettings.value.volume.currentVolume }
    )

    var isFading = false
        private set

    val isFadingOut: Boolean
        get() = fadeOutJob?.isActive == true

    private var fadeInJob: Job? = null
    private var fadeOutJob: Job? = null
    private var pendingPauseAction: (() -> Unit)? = null
    private var pendingResumeFadeIn = false
    private var lastPlayWhenReady = player.playWhenReady
    private var awaitingNewTrackStart = !player.isPlaying && (player.currentPosition <= 0L)

    private val targetVolume: Float
        get() = getTargetVolume().coerceIn(0f, 1f)

    private fun canFadeInOnResume(): Boolean {
        val state = player.playbackState
        return !awaitingNewTrackStart &&
            state != Player.STATE_IDLE &&
            state != Player.STATE_ENDED &&
            player.currentPosition > 0L
    }

    private fun cancelFadesAndRestoreVolume(restoreAlways: Boolean = false) {
        val hadActiveFade = isFading ||
            pendingResumeFadeIn ||
            fadeInJob?.isActive == true ||
            fadeOutJob?.isActive == true
        val pauseAction = pendingPauseAction
        pendingPauseAction = null
        fadeInJob?.cancel()
        fadeOutJob?.cancel()
        fadeInJob = null
        fadeOutJob = null
        pendingResumeFadeIn = false
        isFading = false
        if (pauseAction != null) {
            lastPlayWhenReady = false
            pauseAction()
        }
        if (hadActiveFade || restoreAlways || pauseAction != null) {
            player.volume = targetVolume
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            cancelFadesAndRestoreVolume()
            lastPlayWhenReady = player.playWhenReady
            awaitingNewTrackStart = !player.isPlaying &&
                !player.playWhenReady &&
                player.currentPosition <= 0L
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
            ) {
                onSeekRequested()
            } else {
                cancelFadesAndRestoreVolume()
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            val wasPlayWhenReady = lastPlayWhenReady
            lastPlayWhenReady = playWhenReady

            if (playWhenReady && !wasPlayWhenReady) {
                if (isPauseFadeEnabled()) {
                    val isResumeReason = reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST ||
                        reason == Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE
                    if (isResumeReason &&
                        !pendingResumeFadeIn &&
                        fadeInJob?.isActive != true &&
                        canFadeInOnResume()
                    ) {
                        pendingResumeFadeIn = true
                        isFading = true
                        player.volume = 0f
                    }
                    if (pendingResumeFadeIn && player.isPlaying) {
                        pendingResumeFadeIn = false
                        triggerPauseFadeIn(startVolume = 0f)
                    }
                }
            } else if (!playWhenReady && fadeOutJob?.isActive != true) {
                if (pendingResumeFadeIn || fadeInJob?.isActive == true) {
                    cancelFadesAndRestoreVolume()
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                awaitingNewTrackStart = false
                if (pendingResumeFadeIn && isPauseFadeEnabled()) {
                    pendingResumeFadeIn = false
                    triggerPauseFadeIn(startVolume = 0f)
                } else if (isFading && fadeInJob?.isActive != true && fadeOutJob?.isActive != true) {
                    cancelFadesAndRestoreVolume()
                }
            } else {
                // Ignore transient isPlaying=false transitions while playWhenReady is still true
                // (e.g., buffering during a seek) so seeking never triggers a fade-in.
                if (!player.playWhenReady && fadeOutJob?.isActive != true && !pendingResumeFadeIn) {
                    if (fadeInJob?.isActive == true) {
                        cancelFadesAndRestoreVolume()
                    }
                }
            }
        }
    }

    init {
        player.addListener(playerListener)
    }

    /**
     * Cancels any in-progress fade and immediately restores target volume so seeking never fades.
     */
    fun onSeekRequested() {
        cancelFadesAndRestoreVolume()
    }

    fun prepareFadeInBeforePlay() {
        if (!isPauseFadeEnabled()) return

        val wasFadingOut = fadeOutJob?.isActive == true
        val currentVol = player.volume.coerceIn(0f, targetVolume)
        pendingPauseAction = null
        fadeInJob?.cancel()
        fadeOutJob?.cancel()
        fadeInJob = null
        fadeOutJob = null

        if (wasFadingOut && player.isPlaying) {
            // Reversing an active pause fade-out before playback actually paused:
            // fade back up smoothly from the current attenuated volume.
            pendingResumeFadeIn = false
            triggerPauseFadeIn(startVolume = currentVol)
        } else if ((!player.playWhenReady || !player.isPlaying) && canFadeInOnResume()) {
            pendingResumeFadeIn = true
            isFading = true
            player.volume = 0f
        } else if (wasFadingOut || pendingResumeFadeIn || isFading) {
            pendingResumeFadeIn = false
            isFading = false
            player.volume = targetVolume
        }
    }

    fun triggerPauseFadeIn(startVolume: Float = 0f) {
        if (!isPauseFadeEnabled()) {
            pendingPauseAction = null
            cancelFadesAndRestoreVolume()
            return
        }
        pendingPauseAction = null
        fadeInJob?.cancel()
        fadeOutJob?.cancel()
        fadeOutJob = null

        fadeInJob = scope.launch {
            isFading = true
            val destinationVolume = targetVolume
            val clampedStart = startVolume.coerceIn(0f, destinationVolume)
            player.volume = clampedStart
            val interval = (fadeDurationMs / FADE_STEPS).coerceAtLeast(1L)
            val startMark = kotlin.time.TimeSource.Monotonic.markNow()

            try {
                while (isFading) {
                    delay(interval.milliseconds)
                    val elapsedMs = startMark.elapsedNow().inWholeMilliseconds
                    val progress = if (fadeDurationMs <= 0L) {
                        1f
                    } else {
                        (elapsedMs.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                    }
                    val vol = (clampedStart + (destinationVolume - clampedStart) * progress)
                        .coerceIn(0f, destinationVolume)
                    player.volume = vol
                    if (progress >= 1f) break
                }
                if (isFading) {
                    player.volume = targetVolume
                }
            } finally {
                if (fadeInJob === coroutineContext[Job]) {
                    fadeInJob = null
                    if (fadeOutJob?.isActive != true && !pendingResumeFadeIn) {
                        isFading = false
                    }
                }
            }
        }
    }

    fun fadeAndPause(onComplete: () -> Unit) {
        if (!isPauseFadeEnabled()) {
            cancelFadesAndRestoreVolume()
            onComplete()
            return
        }
        if (fadeOutJob?.isActive == true) {
            return
        }
        fadeInJob?.cancel()
        fadeInJob = null
        pendingResumeFadeIn = false
        pendingPauseAction = onComplete

        val initialVolume = player.volume.coerceIn(0f, targetVolume).let { current ->
            if (current <= 0.01f) targetVolume else current
        }

        fadeOutJob = scope.launch {
            isFading = true
            val interval = (fadeDurationMs / FADE_STEPS).coerceAtLeast(1L)
            val startMark = kotlin.time.TimeSource.Monotonic.markNow()
            var completed = false

            try {
                while (isFading) {
                    val elapsedMs = startMark.elapsedNow().inWholeMilliseconds
                    val progress = if (fadeDurationMs <= 0L) {
                        1f
                    } else {
                        (elapsedMs.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                    }
                    val vol = ((1f - progress) * initialVolume).coerceIn(0f, initialVolume)
                    player.volume = vol
                    if (progress >= 1f) break
                    delay(interval.milliseconds)
                }
                player.volume = 0f
                completed = true
            } finally {
                val isCurrentJob = fadeOutJob === coroutineContext[Job]
                if (isCurrentJob) {
                    fadeOutJob = null
                    if (fadeInJob?.isActive != true && !pendingResumeFadeIn) {
                        isFading = false
                    }
                }
                if (completed) {
                    val pauseAction = pendingPauseAction
                    pendingPauseAction = null
                    if (pauseAction != null) {
                        lastPlayWhenReady = false
                        pauseAction()
                    }
                    // Restore volume once paused so playback never resumes muted if pause-fade
                    // is later disabled, unless a resume fade-in has already been armed.
                    if (!pendingResumeFadeIn && !isFading) {
                        player.volume = targetVolume
                    }
                }
            }
        }
    }

    fun release() {
        player.removeListener(playerListener)
        pendingPauseAction = null
        fadeInJob?.cancel()
        fadeOutJob?.cancel()
        fadeInJob = null
        fadeOutJob = null
        pendingResumeFadeIn = false
        awaitingNewTrackStart = false
        isFading = false
    }

    companion object {
        private const val DEFAULT_FADE_DURATION_MS = 1000L
        private const val FADE_STEPS = 30
    }
}
