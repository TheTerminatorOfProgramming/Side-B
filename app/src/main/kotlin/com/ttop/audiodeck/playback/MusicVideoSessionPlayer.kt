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

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.ttop.audiodeck.util.Preferences
import kotlin.math.abs

/**
 * [ForwardingSimpleBasePlayer] exposed to `MediaLibrarySession` so an active in-app YouTube
 * music video uses the exact same Media3 live notification, lockscreen controls, foreground
 * `mediaPlayback` lifecycle, seek bar, and transport actions as ExoPlayer.
 *
 * When [MusicVideoPlaybackState.isActive] is `false`, all state and commands forward directly to
 * the underlying [player] (`CastPlayer` / `ExoPlayer`) untouched.
 */
@OptIn(UnstableApi::class)
class MusicVideoSessionPlayer(
    player: Player
) : ForwardingSimpleBasePlayer(player) {

    private var videoState: MusicVideoPlaybackState = MusicVideoPlaybackState()
    private var anchorPositionMs: Long = 0L
    private var anchorElapsedRealtimeMs: Long = 0L

    fun updateMusicVideoState(newState: MusicVideoPlaybackState) {
        val old = videoState
        val stateChanged = old.isActive != newState.isActive ||
            old.isPlaying != newState.isPlaying ||
            old.isBuffering != newState.isBuffering ||
            old.videoId != newState.videoId

        val now = SystemClock.elapsedRealtime()
        val expectedPos = currentEstimatedVideoPositionMs(now)
        val positionJumped = newState.isActive &&
            abs(newState.positionMs - expectedPos) > POSITION_DRIFT_THRESHOLD_MS

        videoState = newState
        if (stateChanged || positionJumped) {
            anchorPositionMs = newState.positionMs.coerceAtLeast(0L)
            anchorElapsedRealtimeMs = now
            invalidateState()
        }
    }

    private fun currentEstimatedVideoPositionMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        if (!videoState.isActive) return 0L
        val elapsed = if (videoState.isPlaying && !videoState.isBuffering) {
            (nowElapsedMs - anchorElapsedRealtimeMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return (anchorPositionMs + elapsed).coerceAtLeast(0L)
    }

    override fun getState(): State {
        val base = super.getState()
        val current = videoState
        if (!current.isActive || !Preferences.showMusicVideo) {
            return base
        }

        val playbackState = if (current.isBuffering) {
            STATE_BUFFERING
        } else {
            STATE_READY
        }

        val trackDurationMs = resolveTrackDurationMs(base)
        val rawPosMs = currentEstimatedVideoPositionMs()
        val clampedPosMs = if (trackDurationMs > 0L) {
            rawPosMs.coerceIn(0L, trackDurationMs)
        } else {
            rawPosMs
        }

        val positionSupplier = if (current.isPlaying && !current.isBuffering) {
            PositionSupplier.getExtrapolating(clampedPosMs, /* playbackSpeed= */ 1f)
        } else {
            PositionSupplier.getConstant(clampedPosMs)
        }

        val commands = base.availableCommands.buildUpon()
            .add(Player.COMMAND_PLAY_PAUSE)
            .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_BACK)
            .add(Player.COMMAND_SEEK_FORWARD)
            .build()

        return base.buildUpon()
            .setAvailableCommands(commands)
            .setPlayWhenReady(current.isPlaying, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(playbackState)
            .setPlaybackSuppressionReason(Player.PLAYBACK_SUPPRESSION_REASON_NONE)
            .setPlayerError(null)
            .setContentPositionMs(positionSupplier)
            .build()
    }

    private fun resolveTrackDurationMs(state: State): Long {
        val index = state.currentMediaItemIndex
        if (index in 0 until state.playlist.size) {
            val durationUs = state.playlist[index].durationUs
            if (durationUs != C.TIME_UNSET && durationUs > 0L) {
                return durationUs / 1000L
            }
        }
        return videoState.durationMs.coerceAtLeast(0L)
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (!videoState.isActive || !Preferences.showMusicVideo) {
            if (videoState.isActive) {
                videoState = MusicVideoPlaybackState()
                MusicVideoPlaybackBridge.updatePlayback(isActive = false, isPlaying = false)
            }
            return super.handleSetPlayWhenReady(playWhenReady)
        }
        val now = SystemClock.elapsedRealtime()
        anchorPositionMs = currentEstimatedVideoPositionMs(now)
        anchorElapsedRealtimeMs = now
        videoState = videoState.copy(
            isPlaying = playWhenReady,
            isBuffering = if (!playWhenReady) false else videoState.isBuffering,
            positionMs = anchorPositionMs
        )
        MusicVideoPlaybackBridge.updatePlayback(
            isActive = true,
            isPlaying = playWhenReady,
            isBuffering = videoState.isBuffering,
            title = videoState.title,
            artist = videoState.artist,
            videoId = videoState.videoId
        )
        MusicVideoPlaybackBridge.dispatchCommand(
            if (playWhenReady) MusicVideoPlaybackBridge.Command.Play
            else MusicVideoPlaybackBridge.Command.Pause
        )
        return Futures.immediateVoidFuture()
    }

    override fun handlePrepare(): ListenableFuture<*> {
        if (videoState.isActive && Preferences.showMusicVideo) {
            return Futures.immediateVoidFuture()
        }
        return super.handlePrepare()
    }

    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: @Player.Command Int
    ): ListenableFuture<*> {
        if (!videoState.isActive || !Preferences.showMusicVideo) {
            return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
        }

        val currentPos = currentEstimatedVideoPositionMs()
        return when (seekCommand) {
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM -> {
                seekVideoTo(positionMs.coerceAtLeast(0L))
                Futures.immediateVoidFuture()
            }

            Player.COMMAND_SEEK_TO_DEFAULT_POSITION -> {
                seekVideoTo(0L)
                Futures.immediateVoidFuture()
            }

            Player.COMMAND_SEEK_BACK -> {
                seekVideoTo((currentPos - player.seekBackIncrement).coerceAtLeast(0L))
                Futures.immediateVoidFuture()
            }

            Player.COMMAND_SEEK_FORWARD -> {
                val target = currentPos + player.seekForwardIncrement
                val maxDur = videoState.durationMs
                seekVideoTo(if (maxDur > 0L) target.coerceAtMost(maxDur) else target)
                Futures.immediateVoidFuture()
            }

            Player.COMMAND_SEEK_TO_PREVIOUS -> {
                if (currentPos > player.maxSeekToPreviousPosition) {
                    seekVideoTo(0L)
                    Futures.immediateVoidFuture()
                } else {
                    super.handleSeek(mediaItemIndex, positionMs, seekCommand)
                }
            }

            else -> super.handleSeek(mediaItemIndex, positionMs, seekCommand)
        }
    }

    private fun seekVideoTo(targetMs: Long) {
        val clamped = targetMs.coerceAtLeast(0L)
        anchorPositionMs = clamped
        anchorElapsedRealtimeMs = SystemClock.elapsedRealtime()
        videoState = videoState.copy(positionMs = clamped)
        if (clamped == 0L) {
            MusicVideoPlaybackBridge.clearResumePosition(videoState.videoId)
        }
        MusicVideoPlaybackBridge.updateProgress(clamped, videoState.durationMs)
        MusicVideoPlaybackBridge.dispatchCommand(MusicVideoPlaybackBridge.Command.SeekTo(clamped))
    }

    companion object {
        private const val POSITION_DRIFT_THRESHOLD_MS = 2_500L
    }
}
