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
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.ttop.audiodeck.playback.equalizer.EqualizerManager
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.CoroutineScope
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
    var isCrossfading = false
        private set
    private var lastCrossfadedFromIndex = -1

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // Reset crossfade tracker when current track changes
            lastCrossfadedFromIndex = -1
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            // Reset crossfade tracker on track seeks or rewinds
            lastCrossfadedFromIndex = -1
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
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
        scope.launch {
            while (true) {
                delay(100.milliseconds)
                if ((Preferences.enableCrossfade && Preferences.enableExperimentalSettings) && primaryPlayer.isPlaying && !isCrossfading) {
                    val duration = primaryPlayer.duration
                    val position = primaryPlayer.currentPosition
                    val fadeDuration = Preferences.crossfadeDuration

                    // Verify track duration is sufficient for crossfading
                    if (duration != C.TIME_UNSET && duration > (fadeDuration + 1000L)) {
                        val remaining = duration - position
                        val currentIndex = primaryPlayer.currentMediaItemIndex
                        val nextIndex = primaryPlayer.nextMediaItemIndex

                        // Trigger crossfade when approaching the end of the current track
                        if (remaining <= fadeDuration && nextIndex != C.INDEX_UNSET && currentIndex != lastCrossfadedFromIndex) {
                            lastCrossfadedFromIndex = currentIndex
                            executeCrossfade(nextIndex, fadeDuration)
                        }
                    }
                }
            }
        }
    }

    /**
     * Executes the dual-player crossfade transition from the current track to the next track.
     * The primary player continues playing the outgoing track while the secondary player
     * fades in the incoming track. Once complete, control is handed over to the primary player.
     */
    private fun executeCrossfade(nextIndex: Int, fadeDuration: Long) {
        isCrossfading = true
        val currentMediaItem = primaryPlayer.currentMediaItem ?: return
        val currentPosition = primaryPlayer.currentPosition
        val currentVolume = primaryPlayer.volume

        scope.launch {
            val targetVolume = equalizerManager.soundSettings.value.volume.currentVolume

            // Setup secondary player to take over playing the OUTGOING track (Track A)
            // from currentPosition at currentVolume, ensuring Track A continues uninterrupted.
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build()

            val secondary = ExoPlayer.Builder(context)
                .setAudioAttributes(audioAttributes, false)
                .build().also {
                    secondaryExoPlayer = it
                    it.setMediaItem(currentMediaItem)
                    it.prepare()
                    it.seekTo(currentPosition)
                    it.volume = currentVolume
                    it.playWhenReady = primaryPlayer.isPlaying
                }

            // Wait until secondary player is fully READY and outputting Track A audio
            var waited = 0
            while ((secondary.playbackState != Player.STATE_READY || !secondary.isPlaying) && waited < 1000 && isCrossfading) {
                delay(10.milliseconds)
                waited += 10
            }

            // Now that secondary is smoothly playing Track A, switch primaryPlayer to the INCOMING track (Track B)
            primaryPlayer.seekTo(nextIndex, 0L)
            primaryPlayer.volume = 0f
            primaryPlayer.play()

            // Wait until primaryPlayer is ready playing Track B
            waited = 0
            while ((primaryPlayer.playbackState != Player.STATE_READY || !primaryPlayer.isPlaying) && waited < 1000 && isCrossfading) {
                delay(10.milliseconds)
                waited += 10
            }

            val steps = 30
            val interval = fadeDuration / steps
            val delta = 1f / steps
            var progress = 0f

            // Equal-power crossfade loop:
            // Outgoing track (secondary) fades out using cosine curve (currentVolume -> 0f)
            // Incoming track (primaryPlayer) fades in using sine curve (0f -> targetVolume)
            while (progress < 1f && isCrossfading) {
                progress = (progress + delta).coerceAtMost(1f)
                val angle = progress * (Math.PI / 2.0)
                val secVol = (cos(angle).toFloat() * currentVolume).coerceIn(0f, currentVolume)
                val primVol = (sin(angle).toFloat() * targetVolume).coerceIn(0f, targetVolume)

                if (secondary.playbackState != Player.STATE_ENDED) {
                    secondary.volume = secVol
                }
                primaryPlayer.volume = primVol
                delay(interval.milliseconds)
            }

            // Cleanup: Crossfade complete. Primary player is already playing Track B natively at full targetVolume.
            // NO SEEK AT THE END! This prevents any pause, gap, or screen-change crossfade anomaly.
            primaryPlayer.volume = targetVolume
            secondary.stop()
            secondary.release()
            secondaryExoPlayer = null
            isCrossfading = false
        }
    }

    /**
     * Releases listeners and player resources.
     */
    fun release() {
        primaryPlayer.removeListener(playerListener)
        isCrossfading = false
        secondaryExoPlayer?.release()
        secondaryExoPlayer = null
    }
}
