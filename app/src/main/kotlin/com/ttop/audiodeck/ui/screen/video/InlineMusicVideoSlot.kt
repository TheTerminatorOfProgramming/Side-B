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

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.MusicVideoProvider
import com.ttop.audiodeck.data.remote.youtube.YouTubeCaptionsService
import com.ttop.audiodeck.data.remote.youtube.YouTubeCaptionsStatus
import com.ttop.audiodeck.data.remote.youtube.YouTubeCaptionsTrack
import com.ttop.audiodeck.data.remote.youtube.YouTubeVideoMatcher
import com.ttop.audiodeck.data.remote.youtube.model.MusicVideoCandidate
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.playback.MusicVideoPlaybackBridge
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds
import android.graphics.Color as AndroidColor

private const val YOUTUBE_API_CONSOLE_URL =
    "https://console.cloud.google.com/apis/library/youtube.googleapis.com"
private const val DEFAULT_VIDEO_ASPECT_RATIO = 16f / 9f
private const val MIN_VIDEO_ASPECT_RATIO = 0.4f
private const val MAX_VIDEO_ASPECT_RATIO = 3.5f

/**
 * Replaces the Now Playing album artwork with an embedded YouTube IFrame Player and compact
 * match-switching / recovery controls.
 */
@Composable
fun InlineMusicVideoSlot(
    videoState: MusicVideoUiState,
    isPaused: Boolean,
    surfaceColor: Color,
    primaryColor: Color,
    onPlayerPlaying: () -> Unit,
    onPlayerBuffering: () -> Unit = {},
    onPlayerPaused: () -> Unit = {},
    onPlayerProgress: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onPlayerError: (Int) -> Unit,
    onSelectCandidate: (MusicVideoCandidate) -> Unit,
    onTryNextCandidate: () -> Unit,
    onRefresh: () -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSwitchToInnerTube: () -> Unit,
    onCloseVideo: () -> Unit,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true,
    onLoadCaptions: (videoId: String) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val view = LocalView.current

    var showMatchesDialog by rememberSaveable { mutableStateOf(false) }
    var showApiKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showSignInDialog by rememberSaveable { mutableStateOf(false) }
    var watchReloadNonce by rememberSaveable { mutableIntStateOf(0) }
    var captionsEnabled by rememberSaveable { mutableStateOf(false) }
    var isLocalFullscreen by rememberSaveable { mutableStateOf(false) }

    var fullscreenContainer by remember { mutableStateOf<FrameLayout?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    fun exitFullscreen() {
        val decor = activity?.window?.decorView as? ViewGroup
        fullscreenContainer?.let { container ->
            container.removeAllViews()
            decor?.removeView(container)
        }
        fullscreenContainer = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        if (activity != null && decor != null) {
            WindowCompat.getInsetsController(activity.window, decor)
                .show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun enterFullscreen(customView: View, callback: WebChromeClient.CustomViewCallback) {
        if (fullscreenContainer != null || activity == null) {
            callback.onCustomViewHidden()
            return
        }
        val decor = activity.window.decorView as? ViewGroup ?: run {
            callback.onCustomViewHidden()
            return
        }
        val container = FrameLayout(activity).apply {
            setBackgroundColor(AndroidColor.BLACK)
            addView(
                customView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        decor.addView(
            container,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        fullscreenContainer = container
        fullscreenCallback = callback
        WindowCompat.getInsetsController(activity.window, decor).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler(enabled = fullscreenContainer != null) {
        exitFullscreen()
    }

    DisposableEffect(Unit) {
        onDispose {
            exitFullscreen()
        }
    }

    fun openInYouTube(videoId: String?) {
        val url = if (!videoId.isNullOrBlank()) {
            "https://www.youtube.com/watch?v=$videoId"
        } else {
            val query = YouTubeVideoMatcher.buildSearchQuery(
                videoState.songTitle,
                videoState.songArtist
            )
            "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }
    }

    fun openCloudConsole() {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, YOUTUBE_API_CONSOLE_URL.toUri()))
        }
    }

    Surface(
        color = surfaceColor,
        shape = RectangleShape,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        when {
            videoState.isLoading -> {
                VideoAspectBox(
                    aspectRatio = DEFAULT_VIDEO_ASPECT_RATIO,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.85f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        CircularProgressIndicator(color = primaryColor)
                        Text(
                            text = stringResource(
                                R.string.music_video_searching,
                                videoState.songTitle
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            view.performHapticFeedback()
                            onCloseVideo()
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = stringResource(R.string.music_video_close_action),
                            tint = Color.White
                        )
                    }
                }
            }

            videoState.selectedVideo != null -> {
                val activeVideo = videoState.selectedVideo
                val activeIndex = videoState.candidates.indexOfFirst { it.videoId == activeVideo.videoId }
                val hasNextMatch = activeIndex >= 0 && activeIndex + 1 < videoState.candidates.size
                val isLocalVideo = activeVideo.isLocal
                val fallbackDurationMs = activeVideo.durationMs
                    ?.takeIf { it > 0L }
                    ?: videoState.songDurationMs.coerceAtLeast(0L)
                var videoAspectRatio by remember(activeVideo.videoId) {
                    mutableFloatStateOf(DEFAULT_VIDEO_ASPECT_RATIO)
                }

                LaunchedEffect(captionsEnabled, activeVideo.videoId, isLocalVideo) {
                    if (captionsEnabled && !isLocalVideo) {
                        onLoadCaptions(activeVideo.videoId)
                    }
                }

                LaunchedEffect(activeVideo.videoId) {
                    isLocalFullscreen = false
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VideoAspectBox(
                        aspectRatio = videoAspectRatio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        if (isLocalVideo) {
                            LocalMusicVideoPlayer(
                                videoId = activeVideo.videoId,
                                videoUri = activeVideo.localUri.orEmpty(),
                                fallbackDurationMs = fallbackDurationMs,
                                isPaused = isPaused,
                                autoPlay = autoPlay,
                                isFullscreen = isLocalFullscreen,
                                onExitFullscreen = { isLocalFullscreen = false },
                                surfaceColor = surfaceColor,
                                primaryColor = primaryColor,
                                onPlayerPlaying = onPlayerPlaying,
                                onPlayerBuffering = onPlayerBuffering,
                                onPlayerPaused = onPlayerPaused,
                                onPlayerProgress = onPlayerProgress,
                                onPlayerError = onPlayerError,
                                onVideoAspectRatioChanged = { ratio ->
                                    videoAspectRatio = ratio
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            YouTubeIFramePlayer(
                                videoId = activeVideo.videoId,
                                embeddable = activeVideo.embeddable,
                                reloadNonce = watchReloadNonce,
                                isPaused = isPaused,
                                autoPlay = autoPlay,
                                onPlayerPlaying = onPlayerPlaying,
                                onPlayerBuffering = onPlayerBuffering,
                                onPlayerPaused = onPlayerPaused,
                                onPlayerProgress = onPlayerProgress,
                                onPlayerError = onPlayerError,
                                onVideoAspectRatioChanged = { ratio ->
                                    videoAspectRatio = ratio
                                },
                                onEnterFullscreen = { customView, cb -> enterFullscreen(customView, cb) },
                                onExitFullscreen = { exitFullscreen() },
                                modifier = Modifier.fillMaxSize()
                            )

                            if (captionsEnabled && videoState.embedErrorCode == null) {
                                MusicVideoCaptionOverlay(
                                    videoId = activeVideo.videoId,
                                    captionsTrack = videoState.captionsTrack,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        if (videoState.embedErrorCode != null) {
                            val isSignInRequired = !isLocalVideo &&
                                videoState.embedErrorCode == YT_ERROR_SIGN_IN_REQUIRED
                            Surface(
                                color = Color.Black.copy(alpha = 0.9f),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(
                                            when {
                                                isLocalVideo -> R.string.music_video_local_error_title
                                                isSignInRequired -> R.string.music_video_sign_in_title
                                                else -> R.string.music_video_embed_error_title
                                            }
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = when {
                                            isLocalVideo -> stringResource(R.string.music_video_local_error_summary)
                                            isSignInRequired -> stringResource(R.string.music_video_sign_in_summary)
                                            else -> stringResource(
                                                R.string.music_video_embed_error_summary,
                                                videoState.embedErrorCode
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    if (isSignInRequired) {
                                        Button(
                                            onClick = {
                                                view.performHapticFeedback()
                                                showSignInDialog = true
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = primaryColor,
                                                contentColor = surfaceColor
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(R.string.music_video_sign_in_action),
                                                color = surfaceColor
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (hasNextMatch) {
                                            if (isSignInRequired) {
                                                OutlinedButton(
                                                    onClick = {
                                                        view.performHapticFeedback()
                                                        onTryNextCandidate()
                                                    },
                                                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.75f)),
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        contentColor = Color.White
                                                    )
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.music_video_try_next),
                                                        color = Color.White
                                                    )
                                                }
                                            } else {
                                                Button(
                                                    onClick = {
                                                        view.performHapticFeedback()
                                                        onTryNextCandidate()
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = primaryColor,
                                                        contentColor = surfaceColor
                                                    )
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.music_video_try_next),
                                                        color = surfaceColor
                                                    )
                                                }
                                            }
                                        }
                                        if (isLocalVideo) {
                                            OutlinedButton(
                                                onClick = {
                                                    view.performHapticFeedback()
                                                    onRefresh()
                                                },
                                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.75f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = Color.White
                                                )
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.retry_action),
                                                    color = Color.White
                                                )
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    view.performHapticFeedback()
                                                    openInYouTube(activeVideo.videoId)
                                                },
                                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.75f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = Color.White
                                                )
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.music_video_open_youtube),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interactive tap-and-drag seekbar and captions toggle for the embedded music video
                    MusicVideoSeekBar(
                        videoId = activeVideo.videoId,
                        fallbackDurationMs = fallbackDurationMs,
                        surfaceColor = surfaceColor,
                        primaryColor = primaryColor,
                        captionsEnabled = captionsEnabled,
                        showCaptionsToggle = !isLocalVideo,
                        onToggleCaptions = { captionsEnabled = !captionsEnabled },
                        onSeekTo = { targetMs, effectiveDurationMs ->
                            if (targetMs == 0L) {
                                MusicVideoPlaybackBridge.clearResumePosition(activeVideo.videoId)
                            }
                            MusicVideoPlaybackBridge.updateProgress(targetMs, effectiveDurationMs)
                            MusicVideoPlaybackBridge.dispatchCommand(
                                MusicVideoPlaybackBridge.Command.SeekTo(targetMs)
                            )
                        }
                    )

                    // Slim control bar below the video inside the cover slot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(surfaceColor.copy(alpha = 0.94f))
                            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeVideo.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeVideo.channelTitle.isNotBlank()) {
                                Text(
                                    text = activeVideo.channelTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryColor.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (videoState.candidates.size > 1) {
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback()
                                    showMatchesDialog = true
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_queue_music_24dp),
                                    contentDescription = stringResource(R.string.music_video_switch_match),
                                    tint = primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                view.performHapticFeedback()
                                onRefresh()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh_24dp),
                                contentDescription = stringResource(R.string.music_video_refresh_action),
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (isLocalVideo) {
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback()
                                    isLocalFullscreen = true
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_fullscreen_24dp),
                                    contentDescription = stringResource(R.string.music_video_fullscreen_enter),
                                    tint = primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback()
                                    openInYouTube(activeVideo.videoId)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_open_in_new_24dp),
                                    contentDescription = stringResource(R.string.music_video_open_youtube),
                                    tint = primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                view.performHapticFeedback()
                                onCloseVideo()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close_24dp),
                                contentDescription = stringResource(R.string.music_video_close_action),
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            else -> {
                InlineMusicVideoErrorCard(
                    errorType = videoState.errorType ?: MusicVideoErrorType.NETWORK_ERROR,
                    errorDetail = videoState.errorDetail,
                    activeProvider = videoState.activeProvider,
                    surfaceColor = surfaceColor,
                    primaryColor = primaryColor,
                    onRetry = {
                        view.performHapticFeedback()
                        onRefresh()
                    },
                    onConfigureKey = {
                        view.performHapticFeedback()
                        showApiKeyDialog = true
                    },
                    onSwitchToInnerTube = {
                        view.performHapticFeedback()
                        onSwitchToInnerTube()
                    },
                    onOpenYouTubeSearch = {
                        view.performHapticFeedback()
                        openInYouTube(null)
                    },
                    onCloseVideo = {
                        view.performHapticFeedback()
                        onCloseVideo()
                    }
                )
            }
        }
    }

    if (showMatchesDialog && videoState.candidates.isNotEmpty()) {
        InlineMatchesPickerDialog(
            candidates = videoState.candidates,
            activeVideoId = videoState.selectedVideo?.videoId.orEmpty(),
            surfaceColor = surfaceColor,
            primaryColor = primaryColor,
            onDismiss = { showMatchesDialog = false },
            onSelect = { candidate ->
                showMatchesDialog = false
                onSelectCandidate(candidate)
            }
        )
    }

    if (showApiKeyDialog) {
        InlineApiKeyDialog(
            initialKey = Preferences.youtubeApiKey,
            hasBuiltInKey = videoState.hasBuiltInApiKey,
            surfaceColor = surfaceColor,
            primaryColor = primaryColor,
            onDismiss = { showApiKeyDialog = false },
            onSave = { newKey ->
                showApiKeyDialog = false
                onSaveApiKey(newKey)
            },
            onOpenCloudConsole = { openCloudConsole() }
        )
    }

    if (showSignInDialog) {
        YouTubeSignInDialog(
            videoId = videoState.selectedVideo?.videoId.orEmpty(),
            surfaceColor = surfaceColor,
            primaryColor = primaryColor,
            onSignedIn = {
                showSignInDialog = false
                watchReloadNonce += 1
            },
            onDismiss = { showSignInDialog = false }
        )
    }
}

@Composable
private fun VideoAspectBox(
    aspectRatio: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val safeAspectRatio = aspectRatio.coerceIn(MIN_VIDEO_ASPECT_RATIO, MAX_VIDEO_ASPECT_RATIO)
        val widthBasedHeight = maxWidth / safeAspectRatio
        val boxModifier = if (maxHeight != Dp.Infinity && widthBasedHeight > maxHeight) {
            Modifier
                .height(maxHeight)
                .width(maxHeight * safeAspectRatio)
        } else {
            Modifier
                .fillMaxWidth()
                .height(widthBasedHeight)
        }
        Box(
            modifier = boxModifier,
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
private fun InlineMusicVideoErrorCard(
    errorType: MusicVideoErrorType,
    errorDetail: String?,
    activeProvider: MusicVideoProvider,
    surfaceColor: Color,
    primaryColor: Color,
    onRetry: () -> Unit,
    onConfigureKey: () -> Unit,
    onSwitchToInnerTube: () -> Unit,
    onOpenYouTubeSearch: () -> Unit,
    onCloseVideo: () -> Unit
) {
    val titleRes = when (errorType) {
        MusicVideoErrorType.MISSING_API_KEY -> R.string.youtube_api_key_setup_title
        MusicVideoErrorType.INVALID_API_KEY -> R.string.music_video_error_invalid_key_title
        MusicVideoErrorType.QUOTA_EXCEEDED -> R.string.music_video_error_quota_title
        MusicVideoErrorType.API_DISABLED -> R.string.music_video_error_disabled_title
        MusicVideoErrorType.NO_LOCAL_VIDEO -> R.string.music_video_error_no_local_title
        MusicVideoErrorType.NO_RESULTS -> R.string.music_video_error_no_results_title
        MusicVideoErrorType.NETWORK_ERROR -> R.string.music_video_error_generic_title
    }
    val summaryRes = when (errorType) {
        MusicVideoErrorType.MISSING_API_KEY -> R.string.youtube_api_key_setup_summary
        MusicVideoErrorType.INVALID_API_KEY -> R.string.music_video_error_invalid_key_summary
        MusicVideoErrorType.QUOTA_EXCEEDED -> R.string.music_video_error_quota_summary
        MusicVideoErrorType.API_DISABLED -> R.string.music_video_error_disabled_summary
        MusicVideoErrorType.NO_LOCAL_VIDEO -> R.string.music_video_error_no_local_summary
        MusicVideoErrorType.NO_RESULTS -> R.string.music_video_error_no_results_summary
        MusicVideoErrorType.NETWORK_ERROR -> R.string.music_video_error_generic_summary
    }
    val isLocalOnlyError = errorType == MusicVideoErrorType.NO_LOCAL_VIDEO
    val isOfficialKeyIssue = errorType == MusicVideoErrorType.MISSING_API_KEY ||
        errorType == MusicVideoErrorType.INVALID_API_KEY ||
        errorType == MusicVideoErrorType.QUOTA_EXCEEDED ||
        errorType == MusicVideoErrorType.API_DISABLED
    val canOfferInnerTube = !isLocalOnlyError &&
        BuildConfig.ENABLE_INNERTUBE &&
        activeProvider.usesOfficialApi

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(surfaceColor.copy(alpha = 0.96f))
    ) {
        IconButton(
            onClick = onCloseVideo,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close_24dp),
                contentDescription = stringResource(R.string.music_video_close_action),
                tint = primaryColor
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_music_video_24dp),
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(summaryRes),
                style = MaterialTheme.typography.bodySmall,
                color = primaryColor.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
            if (!errorDetail.isNullOrBlank() &&
                errorType != MusicVideoErrorType.NO_RESULTS &&
                errorType != MusicVideoErrorType.MISSING_API_KEY
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = errorDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = primaryColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isOfficialKeyIssue) {
                    Button(
                        onClick = onConfigureKey,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = surfaceColor
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.youtube_api_key_title),
                            color = surfaceColor
                        )
                    }
                } else {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = surfaceColor
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.retry_action),
                            color = surfaceColor
                        )
                    }
                }
                if (canOfferInnerTube) {
                    OutlinedButton(
                        onClick = onSwitchToInnerTube,
                        border = BorderStroke(1.5.dp, primaryColor),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = primaryColor
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.music_video_use_innertube),
                            color = primaryColor
                        )
                    }
                }
            }
            if (!isLocalOnlyError) {
                TextButton(
                    onClick = onOpenYouTubeSearch,
                    colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
                ) {
                    Text(
                        text = stringResource(R.string.music_video_open_youtube_search),
                        color = primaryColor
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineMatchesPickerDialog(
    candidates: List<MusicVideoCandidate>,
    activeVideoId: String,
    surfaceColor: Color,
    primaryColor: Color,
    onDismiss: () -> Unit,
    onSelect: (MusicVideoCandidate) -> Unit
) {
    val view = LocalView.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        title = {
            Text(
                text = stringResource(R.string.music_video_matches_header),
                color = primaryColor
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = candidates, key = { it.videoId }) { candidate ->
                    val isSelected = candidate.videoId == activeVideoId
                    val itemTextColor = if (isSelected) surfaceColor else primaryColor
                    Surface(
                        color = if (isSelected) {
                            primaryColor
                        } else {
                            primaryColor.copy(alpha = 0.10f)
                        },
                        border = if (isSelected) null else BorderStroke(1.dp, primaryColor.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                view.performHapticFeedback()
                                onSelect(candidate)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(84.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                if (candidate.thumbnailUrl != null) {
                                    AsyncImage(
                                        model = candidate.thumbnailUrl,
                                        contentDescription = candidate.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_music_video_24dp),
                                        contentDescription = candidate.title,
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                candidate.durationMs?.takeIf { it > 0L }?.let { duration ->
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.78f),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(3.dp)
                                    ) {
                                        Text(
                                            text = duration.durationStr(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = candidate.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = itemTextColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = candidate.channelTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = itemTextColor.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
            ) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = primaryColor
                )
            }
        }
    )
}

@Composable
private fun InlineApiKeyDialog(
    initialKey: String,
    hasBuiltInKey: Boolean,
    surfaceColor: Color,
    primaryColor: Color,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onOpenCloudConsole: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initialKey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        title = {
            Text(
                text = stringResource(R.string.youtube_api_key_title),
                color = primaryColor
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasBuiltInKey) {
                        stringResource(R.string.youtube_api_key_override_hint)
                    } else {
                        stringResource(R.string.youtube_api_key_setup_summary)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = primaryColor.copy(alpha = 0.82f)
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.youtube_api_key_label)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryColor,
                        unfocusedBorderColor = primaryColor.copy(alpha = 0.7f),
                        focusedTextColor = primaryColor,
                        unfocusedTextColor = primaryColor,
                        focusedLabelColor = primaryColor,
                        unfocusedLabelColor = primaryColor.copy(alpha = 0.8f),
                        cursorColor = primaryColor,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = onOpenCloudConsole,
                    colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
                ) {
                    Text(
                        text = stringResource(R.string.youtube_api_key_get_key),
                        color = primaryColor
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                )
            ) {
                Text(
                    text = stringResource(R.string.save_action),
                    color = surfaceColor
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
            ) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = primaryColor
                )
            }
        }
    )
}

private const val VIDEO_SEEK_SETTLE_TOLERANCE_MS = 2_000L
private const val VIDEO_SEEK_SETTLE_TIMEOUT_MS = 1_800L
private const val VIDEO_SEEK_TICK_MS = 250L

internal fun computeMusicVideoSeekTargetMs(
    touchX: Float,
    trackWidth: Float,
    durationMs: Long
): Long {
    if (trackWidth <= 0f || durationMs <= 0L) return 0L
    val fraction = (touchX / trackWidth).coerceIn(0f, 1f)
    return (fraction.toDouble() * durationMs.toDouble()).roundToLong().coerceIn(0L, durationMs)
}

@Composable
internal fun MusicVideoSeekBar(
    videoId: String,
    fallbackDurationMs: Long,
    surfaceColor: Color,
    primaryColor: Color,
    captionsEnabled: Boolean,
    onToggleCaptions: () -> Unit,
    onSeekTo: (targetMs: Long, effectiveDurationMs: Long) -> Unit,
    modifier: Modifier = Modifier,
    showCaptionsToggle: Boolean = true
) {
    val view = LocalView.current
    val bridgeState by MusicVideoPlaybackBridge.state.collectAsStateWithLifecycle()

    val matchesVideo = bridgeState.videoId.isBlank() || bridgeState.videoId == videoId
    val effectiveDurationMs = (if (matchesVideo) bridgeState.durationMs else 0L)
        .takeIf { it > 0L }
        ?: fallbackDurationMs.coerceAtLeast(0L)
    val reportedPositionMs = if (matchesVideo) {
        bridgeState.positionMs.coerceAtLeast(0L)
    } else {
        MusicVideoPlaybackBridge.getResumePositionMs(videoId)
    }

    var isDragging by remember(videoId) { mutableStateOf(false) }
    var dragPositionMs by remember(videoId) { mutableLongStateOf(0L) }
    var pendingSeekTargetMs by remember(videoId) { mutableStateOf<Long?>(null) }
    var pendingSeekSetAtMs by remember(videoId) { mutableLongStateOf(0L) }

    var anchorPositionMs by remember(videoId) { mutableLongStateOf(reportedPositionMs) }
    var anchorRealtimeMs by remember(videoId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var livePositionMs by remember(videoId) { mutableLongStateOf(reportedPositionMs) }

    LaunchedEffect(reportedPositionMs, videoId) {
        anchorPositionMs = reportedPositionMs
        anchorRealtimeMs = SystemClock.elapsedRealtime()
        livePositionMs = reportedPositionMs

        val pending = pendingSeekTargetMs
        if (pending != null) {
            val elapsed = SystemClock.elapsedRealtime() - pendingSeekSetAtMs
            if (abs(reportedPositionMs - pending) <= VIDEO_SEEK_SETTLE_TOLERANCE_MS ||
                elapsed >= VIDEO_SEEK_SETTLE_TIMEOUT_MS
            ) {
                pendingSeekTargetMs = null
            }
        }
    }

    val isActivelyPlaying = matchesVideo && bridgeState.isActive && bridgeState.isPlaying && !bridgeState.isBuffering
    LaunchedEffect(isActivelyPlaying, isDragging, pendingSeekTargetMs, effectiveDurationMs, videoId) {
        if (!isActivelyPlaying || isDragging || effectiveDurationMs <= 0L) return@LaunchedEffect
        while (true) {
            delay(VIDEO_SEEK_TICK_MS.milliseconds)
            val now = SystemClock.elapsedRealtime()
            val pending = pendingSeekTargetMs
            if (pending != null && now - pendingSeekSetAtMs >= VIDEO_SEEK_SETTLE_TIMEOUT_MS) {
                pendingSeekTargetMs = null
            }
            val elapsed = (now - anchorRealtimeMs).coerceAtLeast(0L)
            livePositionMs = (anchorPositionMs + elapsed).coerceIn(0L, effectiveDurationMs)
        }
    }

    val displayedPositionMs = when {
        isDragging -> dragPositionMs
        pendingSeekTargetMs != null -> pendingSeekTargetMs!!
        else -> livePositionMs
    }.let { pos ->
        if (effectiveDurationMs > 0L) pos.coerceIn(0L, effectiveDurationMs) else pos.coerceAtLeast(0L)
    }

    val progressFraction = if (effectiveDurationMs > 0L) {
        (displayedPositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 7.dp else 5.dp,
        animationSpec = tween(durationMillis = 120),
        label = "musicVideoSeekThumbRadius"
    )

    val latestDurationMs by rememberUpdatedState(effectiveDurationMs)
    val latestOnSeekTo by rememberUpdatedState(onSeekTo)

    val isVideoPlaying = matchesVideo && bridgeState.isActive && bridgeState.isPlaying

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(surfaceColor.copy(alpha = 0.94f))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = {
                view.performHapticFeedback()
                MusicVideoPlaybackBridge.dispatchCommand(
                    MusicVideoPlaybackBridge.Command.TogglePlayPause
                )
            },
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                painter = painterResource(
                    if (isVideoPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
                ),
                contentDescription = stringResource(
                    if (isVideoPlaying) R.string.action_pause else R.string.action_play
                ),
                tint = primaryColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Text(
            text = displayedPositionMs.durationStr(),
            style = MaterialTheme.typography.labelSmall,
            color = primaryColor.copy(alpha = 0.85f),
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 36.dp)
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .pointerInput(videoId) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val duration = latestDurationMs
                        val width = size.width.toFloat()
                        if (duration <= 0L || width <= 0f) return@awaitEachGesture

                        down.consume()
                        isDragging = true
                        pendingSeekTargetMs = null
                        dragPositionMs = computeMusicVideoSeekTargetMs(down.position.x, width, duration)
                        view.performHapticFeedback()

                        val pointerId = down.id
                        var completedNormally = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                if (change == null || !change.pressed) {
                                    break
                                }
                                val currentWidth = size.width.toFloat()
                                if (currentWidth > 0f) {
                                    dragPositionMs = computeMusicVideoSeekTargetMs(
                                        change.position.x,
                                        currentWidth,
                                        latestDurationMs
                                    )
                                }
                                change.consume()
                            }

                            completedNormally = true
                            val targetMs = dragPositionMs
                            val finalDuration = latestDurationMs
                            anchorPositionMs = targetMs
                            anchorRealtimeMs = SystemClock.elapsedRealtime()
                            livePositionMs = targetMs
                            pendingSeekTargetMs = targetMs
                            pendingSeekSetAtMs = SystemClock.elapsedRealtime()
                            isDragging = false
                            view.performHapticFeedback()
                            latestOnSeekTo(targetMs, finalDuration)
                        } finally {
                            if (!completedNormally) {
                                isDragging = false
                            }
                        }
                    }
                }
        ) {
            val trackHeight = 4.dp.toPx()
            val trackTop = (size.height - trackHeight) / 2f
            val trackCorner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            val fillWidth = (size.width * progressFraction).coerceIn(0f, size.width)

            drawRoundRect(
                color = primaryColor.copy(alpha = 0.28f),
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeight),
                cornerRadius = trackCorner
            )

            if (fillWidth > 0f) {
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(0f, trackTop),
                    size = Size(fillWidth, trackHeight),
                    cornerRadius = trackCorner
                )
            }

            if (effectiveDurationMs > 0L) {
                val radiusPx = thumbRadius.toPx()
                val thumbX = fillWidth.coerceIn(radiusPx, (size.width - radiusPx).coerceAtLeast(radiusPx))
                drawCircle(
                    color = primaryColor,
                    radius = radiusPx,
                    center = Offset(thumbX, size.height / 2f)
                )
            }
        }

        Text(
            text = effectiveDurationMs.durationStr(),
            style = MaterialTheme.typography.labelSmall,
            color = primaryColor.copy(alpha = 0.85f),
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 36.dp)
        )

        if (showCaptionsToggle) {
            IconButton(
                onClick = {
                    view.performHapticFeedback()
                    onToggleCaptions()
                },
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (captionsEnabled) primaryColor.copy(alpha = 0.18f) else Color.Transparent
                    )
            ) {
                Icon(
                    painter = painterResource(
                        if (captionsEnabled) {
                            R.drawable.ic_closed_caption_24dp
                        } else {
                            R.drawable.ic_closed_caption_outline_24dp
                        }
                    ),
                    contentDescription = stringResource(
                        if (captionsEnabled) {
                            R.string.music_video_captions_off
                        } else {
                            R.string.music_video_captions_on
                        }
                    ),
                    tint = if (captionsEnabled) primaryColor else primaryColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(6.dp))
        }
    }
}

@Composable
private fun MusicVideoCaptionOverlay(
    videoId: String,
    captionsTrack: YouTubeCaptionsTrack,
    modifier: Modifier = Modifier
) {
    val bridgeState by MusicVideoPlaybackBridge.state.collectAsStateWithLifecycle()
    val matchesTrack = captionsTrack.videoId == videoId
    val status = if (matchesTrack) captionsTrack.status else YouTubeCaptionsStatus.LOADING

    val matchesVideo = bridgeState.videoId.isBlank() || bridgeState.videoId == videoId
    val reportedPositionMs = if (matchesVideo) {
        bridgeState.positionMs.coerceAtLeast(0L)
    } else {
        MusicVideoPlaybackBridge.getResumePositionMs(videoId)
    }
    val effectiveDurationMs = if (matchesVideo) bridgeState.durationMs.coerceAtLeast(0L) else 0L

    var anchorPositionMs by remember(videoId) { mutableLongStateOf(reportedPositionMs) }
    var anchorRealtimeMs by remember(videoId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var livePositionMs by remember(videoId) { mutableLongStateOf(reportedPositionMs) }

    LaunchedEffect(reportedPositionMs, videoId) {
        anchorPositionMs = reportedPositionMs
        anchorRealtimeMs = SystemClock.elapsedRealtime()
        livePositionMs = reportedPositionMs
    }

    val isActivelyPlaying = matchesVideo && bridgeState.isActive && bridgeState.isPlaying && !bridgeState.isBuffering
    LaunchedEffect(isActivelyPlaying, status, videoId) {
        if (!isActivelyPlaying || status != YouTubeCaptionsStatus.AVAILABLE) return@LaunchedEffect
        while (true) {
            delay(200.milliseconds)
            val elapsed = (SystemClock.elapsedRealtime() - anchorRealtimeMs).coerceAtLeast(0L)
            val next = anchorPositionMs + elapsed
            livePositionMs = if (effectiveDurationMs > 0L) {
                next.coerceIn(0L, effectiveDurationMs)
            } else {
                next.coerceAtLeast(0L)
            }
        }
    }

    var showUnavailableNotice by remember(videoId, status) {
        mutableStateOf(status == YouTubeCaptionsStatus.UNAVAILABLE)
    }
    LaunchedEffect(videoId, status) {
        if (status == YouTubeCaptionsStatus.UNAVAILABLE) {
            showUnavailableNotice = true
            delay(3_000.milliseconds)
            showUnavailableNotice = false
        } else {
            showUnavailableNotice = false
        }
    }

    val overlayText = when (status) {
        YouTubeCaptionsStatus.LOADING -> stringResource(R.string.music_video_captions_loading)
        YouTubeCaptionsStatus.AVAILABLE -> YouTubeCaptionsService.findActiveCaptionText(
            cues = captionsTrack.cues,
            positionMs = livePositionMs
        )
        YouTubeCaptionsStatus.UNAVAILABLE -> if (showUnavailableNotice) {
            stringResource(R.string.music_video_captions_unavailable)
        } else {
            ""
        }
        YouTubeCaptionsStatus.IDLE -> ""
    }

    if (overlayText.isNotEmpty()) {
        Surface(
            color = Color.Black.copy(alpha = 0.78f),
            shape = RoundedCornerShape(6.dp),
            modifier = modifier
        ) {
            Text(
                text = overlayText,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}
