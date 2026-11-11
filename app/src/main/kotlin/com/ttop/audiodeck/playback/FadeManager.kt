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
 * Manages smooth Play/Pause Fade In and Fade Out effects.
 */
@OptIn(UnstableApi::class)
class FadeManager(
    private val player: AdvancedForwardingPlayer,
    private val equalizerManager: EqualizerManager,
    private val scope: CoroutineScope
) {
    var isFading = false
        private set

    private var fadeInJob: Job? = null
    private var fadeOutJob: Job? = null
    private var wasPaused = false

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            fadeInJob?.cancel()
            fadeOutJob?.cancel()
            isFading = false
            wasPaused = false
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            fadeInJob?.cancel()
            fadeOutJob?.cancel()
            isFading = false
            wasPaused = false
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                if (Preferences.enableExperimentalSettings && Preferences.enablePauseFade && wasPaused) {
                    player.volume = 0f
                    triggerPauseFadeIn()
                }
                wasPaused = false
            } else {
                wasPaused = true
            }
        }
    }

    init {
        player.addListener(playerListener)
    }

    fun prepareFadeInBeforePlay() {
        if (!Preferences.enableExperimentalSettings || !Preferences.enablePauseFade) return
        fadeInJob?.cancel()
        fadeOutJob?.cancel()
        isFading = true
        player.volume = 0f
    }

    fun triggerPauseFadeIn() {
        if (!Preferences.enableExperimentalSettings || !Preferences.enablePauseFade) return
        fadeInJob?.cancel()
        fadeOutJob?.cancel()

        fadeInJob = scope.launch {
            isFading = true
            val targetVolume = equalizerManager.soundSettings.value.volume.currentVolume
            player.volume = 0f
            val duration = 1000L // 1 second symmetrical fade in
            val steps = 30
            val interval = duration / steps
            var progress = 0f
            val delta = 1f / steps

            while (progress < 1f && isFading) {
                progress = (progress + delta).coerceAtMost(1f)
                val vol = (progress * targetVolume).coerceIn(0f, targetVolume)
                player.volume = vol
                delay(interval.milliseconds)
            }
            player.volume = targetVolume
            isFading = false
            fadeInJob = null
        }
    }

    fun fadeAndPause(onComplete: () -> Unit) {
        if (!Preferences.enableExperimentalSettings || !Preferences.enablePauseFade) {
            onComplete()
            return
        }
        fadeInJob?.cancel()
        fadeOutJob?.cancel()

        fadeOutJob = scope.launch {
            isFading = true
            val startVolume = equalizerManager.soundSettings.value.volume.currentVolume
            val duration = 1000L // 1 second symmetrical fade out
            val steps = 30
            val interval = duration / steps
            var progress = 0f
            val delta = 1f / steps

            while (progress < 1f && isFading) {
                progress = (progress + delta).coerceAtMost(1f)
                val vol = ((1f - progress) * startVolume).coerceIn(0f, startVolume)
                player.volume = vol
                delay(interval.milliseconds)
            }
            player.volume = 0f
            isFading = false
            fadeOutJob = null
            onComplete()
        }
    }

    fun release() {
        player.removeListener(playerListener)
        fadeInJob?.cancel()
        fadeOutJob?.cancel()
        isFading = false
    }
}
