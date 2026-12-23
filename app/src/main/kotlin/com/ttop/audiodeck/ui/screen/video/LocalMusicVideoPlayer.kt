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

import android.os.Handler
import android.os.Looper
import android.annotation.SuppressLint
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.playback.MusicVideoPlaybackBridge
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * In-app local music video player backed by Media3 [ExoPlayer] and a `texture_view` [PlayerView].
 *
 * Bridges play/pause/seek state and transport commands through [MusicVideoPlaybackBridge] so
 * local music videos share the same seek bar, MiniPlayer, notification, lockscreen controls,
 * and resume behavior as YouTube music videos.
 */
@OptIn(UnstableApi::class)
@Composable
fun LocalMusicVideoPlayer(
    videoId: String,
    videoUri: String,
    fallbackDurationMs: Long,
    isPaused: Boolean,
    autoPlay: Boolean,
    isFullscreen: Boolean,
    onExitFullscreen: () -> Unit,
    surfaceColor: Color,
    primaryColor: Color,
    onPlayerPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayerBuffering: () -> Unit = {},
    onPlayerPaused: () -> Unit = {},
    onPlayerProgress: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onPlayerError: (Int) -> Unit = {},
    onVideoAspectRatioChanged: (Float) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current

    val currentVideoId by rememberUpdatedState(videoId)
    val currentOnPlaying by rememberUpdatedState(onPlayerPlaying)
    val currentOnBuffering by rememberUpdatedState(onPlayerBuffering)
    val currentOnPaused by rememberUpdatedState(onPlayerPaused)
    val currentOnProgress by rememberUpdatedState(onPlayerProgress)
    val currentOnError by rememberUpdatedState(onPlayerError)
    val currentOnVideoAspectRatioChanged by rememberUpdatedState(onVideoAspectRatioChanged)

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val bridgeOwner = remember { Any() }

    val exoPlayer = remember(context.applicationContext) {
        ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus= */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    var isCurrentlyPlaying by remember { mutableStateOf(false) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                reportVideoAspectRatio(videoSize)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val duration = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                val position = exoPlayer.currentPosition.coerceAtLeast(0L)
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        if (exoPlayer.playWhenReady) {
                            currentOnBuffering()
                        }
                    }

                    Player.STATE_READY -> {
                        reportVideoAspectRatio(exoPlayer.videoSize)
                        if (duration > 0L) {
                            currentOnProgress(position, duration)
                        }
                        if (exoPlayer.isPlaying) {
                            isCurrentlyPlaying = true
                            currentOnPlaying()
                        } else {
                            isCurrentlyPlaying = false
                            currentOnPaused()
                        }
                    }

                    Player.STATE_ENDED -> {
                        isCurrentlyPlaying = false
                        MusicVideoPlaybackBridge.markVideoEnded(currentVideoId)
                        currentOnPaused()
                    }

                    Player.STATE_IDLE -> {
                        isCurrentlyPlaying = false
                    }
                }
            }

            private fun reportVideoAspectRatio(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) /
                        videoSize.height.toFloat()
                    if (ratio.isFinite() && ratio > 0f) {
                        currentOnVideoAspectRatioChanged(ratio)
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isCurrentlyPlaying = isPlaying
                val duration = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                val position = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (duration > 0L) {
                    currentOnProgress(position, duration)
                }
                if (isPlaying) {
                    currentOnPlaying()
                } else if (exoPlayer.playbackState == Player.STATE_READY) {
                    currentOnPaused()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isCurrentlyPlaying = false
                currentOnError(error.errorCode)
            }
        }

        exoPlayer.addListener(listener)
        MusicVideoPlaybackBridge.registerCommandHandler(bridgeOwner) { command ->
            mainHandler.post {
                when (command) {
                    MusicVideoPlaybackBridge.Command.Play -> {
                        if (exoPlayer.playbackState == Player.STATE_ENDED) {
                            exoPlayer.seekTo(0L)
                        }
                        exoPlayer.play()
                    }

                    MusicVideoPlaybackBridge.Command.Pause -> {
                        exoPlayer.pause()
                    }

                    MusicVideoPlaybackBridge.Command.TogglePlayPause -> {
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                        } else {
                            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                exoPlayer.seekTo(0L)
                            }
                            exoPlayer.play()
                        }
                    }

                    is MusicVideoPlaybackBridge.Command.SeekTo -> {
                        exoPlayer.seekTo(command.positionMs.coerceAtLeast(0L))
                    }
                }
            }
        }

        onDispose {
            MusicVideoPlaybackBridge.clear(bridgeOwner)
            mainHandler.removeCallbacksAndMessages(null)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer, videoId, videoUri) {
        val resumeMs = MusicVideoPlaybackBridge.getResumePositionMs(videoId)
        val mediaItem = MediaItem.fromUri(videoUri.toUri())
        exoPlayer.setMediaItem(mediaItem)
        if (resumeMs > 0L) {
            exoPlayer.seekTo(resumeMs)
        }
        exoPlayer.playWhenReady = autoPlay && !isPaused
        exoPlayer.prepare()
    }

    LaunchedEffect(isPaused, exoPlayer) {
        if (isPaused && exoPlayer.playWhenReady) {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(exoPlayer, videoId) {
        var lastReportedPos = -1L
        var lastReportedDur = -1L
        while (true) {
            delay(500.milliseconds)
            val state = exoPlayer.playbackState
            if (state == Player.STATE_READY || state == Player.STATE_BUFFERING) {
                val duration = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                val position = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (exoPlayer.isPlaying || position != lastReportedPos || duration != lastReportedDur) {
                    lastReportedPos = position
                    lastReportedDur = duration
                    currentOnProgress(position, duration)
                }
            }
        }
    }

    val togglePlayPause = {
        view.performHapticFeedback()
        MusicVideoPlaybackBridge.dispatchCommand(MusicVideoPlaybackBridge.Command.TogglePlayPause)
    }

    if (!isFullscreen) {
        Box(
            modifier = modifier
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { togglePlayPause() },
            contentAlignment = Alignment.Center
        ) {
            TexturePlayerView(
                player = exoPlayer,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Box(modifier = modifier.background(Color.Black))

        LocalMusicVideoFullscreenDialog(
            exoPlayer = exoPlayer,
            videoId = videoId,
            fallbackDurationMs = fallbackDurationMs,
            isPlaying = isCurrentlyPlaying,
            surfaceColor = surfaceColor,
            primaryColor = primaryColor,
            onTogglePlayPause = { togglePlayPause() },
            onDismiss = onExitFullscreen
        )
    }
}

@SuppressLint("InflateParams")
@OptIn(UnstableApi::class)
@Composable
private fun TexturePlayerView(
    player: Player,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            (LayoutInflater.from(ctx).inflate(
                R.layout.view_local_music_video_player,
                null,
                false
            ) as PlayerView).apply {
                this.player = player
            }
        },
        update = { playerView ->
            if (playerView.player !== player) {
                playerView.player = player
            }
        },
        onRelease = { playerView ->
            playerView.player = null
        }
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun LocalMusicVideoFullscreenDialog(
    exoPlayer: ExoPlayer,
    videoId: String,
    fallbackDurationMs: Long,
    isPlaying: Boolean,
    surfaceColor: Color,
    primaryColor: Color,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var controlsVisible by remember { mutableStateOf(true) }

    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying) {
            delay(3_000.milliseconds)
            controlsVisible = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(dialogWindow) {
            val controller = dialogWindow?.let { WindowCompat.getInsetsController(it, it.decorView) }
            controller?.apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose {
                controller?.show(WindowInsetsCompat.Type.systemBars())
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { controlsVisible = !controlsVisible },
            contentAlignment = Alignment.Center
        ) {
            TexturePlayerView(
                player = exoPlayer,
                modifier = Modifier.fillMaxSize()
            )

            if (controlsVisible) {
                IconButton(
                    onClick = {
                        view.performHapticFeedback()
                        onDismiss()
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(12.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = CircleShape
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_fullscreen_exit_24dp),
                            contentDescription = stringResource(R.string.music_video_fullscreen_exit),
                            tint = Color.White,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = CircleShape
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
                            ),
                            contentDescription = stringResource(
                                if (isPlaying) R.string.action_pause else R.string.action_play
                            ),
                            tint = Color.White,
                            modifier = Modifier
                                .padding(14.dp)
                                .size(36.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .safeDrawingPadding()
                ) {
                    MusicVideoSeekBar(
                        videoId = videoId,
                        fallbackDurationMs = fallbackDurationMs,
                        surfaceColor = surfaceColor,
                        primaryColor = primaryColor,
                        captionsEnabled = false,
                        showCaptionsToggle = false,
                        onToggleCaptions = {},
                        onSeekTo = { targetMs, effectiveDurationMs ->
                            if (targetMs == 0L) {
                                MusicVideoPlaybackBridge.clearResumePosition(videoId)
                            }
                            MusicVideoPlaybackBridge.updateProgress(targetMs, effectiveDurationMs)
                            MusicVideoPlaybackBridge.dispatchCommand(
                                MusicVideoPlaybackBridge.Command.SeekTo(targetMs)
                            )
                        }
                    )
                }
            }
        }
    }
}
