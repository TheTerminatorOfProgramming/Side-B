/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.component.compose.player

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Precision
import coil3.size.Scale
import com.commit451.coiltransformations.BlurTransformation
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_SONG_IMAGE
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTransition
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.playback.AbLoopState
import com.ttop.audiodeck.playback.WaveformExtractor
import com.ttop.audiodeck.ui.component.compose.WaveformSeekBar
import com.ttop.audiodeck.ui.component.compose.rememberMediaPlaceholderPainter
import com.ttop.audiodeck.ui.screen.lyrics.CoverLyricsScreen
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val SEEK_SETTLE_TOLERANCE_MS = 1500L
private const val SEEK_SETTLE_TIMEOUT_MS = 1500L
private const val PREVIOUS_RESTART_THRESHOLD_MS = 5000L
private const val SKIP_HOLD_INITIAL_DELAY_MS = 1000L
private const val SKIP_HOLD_REPEAT_INTERVAL_MS = 250L

@Immutable
data class PlayerUiState(
    val screen: NowPlayingScreen,
    val colorScheme: PlayerColorScheme,
    val transition: PlayerTransition,
    val queue: List<Song>,
    val currentPosition: Int,
    val currentSong: Song,
    val nextSong: Song,
    val nextSongLabel: String,
    val artistLabel: String,
    val extraInfo: String?,
    val isExtraInfoEnabled: Boolean,
    val isPlaying: Boolean,
    val isFavorite: Boolean,
    val repeatMode: Int,
    val shuffleModeEnabled: Boolean,
    val progressMsProvider: () -> Long,
    val durationMs: Long,
    val abLoop: AbLoopState,
    val waveformState: PlayerViewModel.WaveformState,
    val roundAlbumCover: Boolean,
    val enableScrollingText: Boolean,
    val isPanelExpanded: Boolean,
    val isLyricsVisible: Boolean,
    val lyricsOverAlbumArt: Boolean,
    val lyricsGestureDoubleTap: Boolean,
    val alwaysShowLyrics: Boolean,
    val isCasting: Boolean,
    val hasSideQueue: Boolean,
    val hideQueueButton: Boolean = false,
    val isTopArtworkLight: Boolean = false,
    val sideQueueOverlayProgress: Float = 0f,
    val sideQueueOverlayPosition: SideQueuePosition = SideQueuePosition.Left
)

@Immutable
data class PlayerActions(
    val onTogglePlayPause: () -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onSeekToNext: () -> Unit,
    val onSeekToPrevious: () -> Unit,
    val onSeekForward: () -> Unit,
    val onSeekBackward: () -> Unit,
    val onPlaySongAt: (Int) -> Unit,
    val onCycleRepeatMode: () -> Unit,
    val onToggleShuffleMode: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onToggleLyrics: () -> Unit,
    val onOpenQueue: () -> Unit,
    val onOpenOverflowMenu: () -> Unit,
    val onOpenExtraInfoDialog: () -> Unit,
    val onCollapsePanel: () -> Unit,
    val onQuickAction: (NowPlayingAction) -> Unit,
    val onOpenEqualizer: () -> Unit,
    val onOpenLyricsEditor: () -> Unit,
    val onOpenTagEditor: () -> Unit
)

@Immutable
data class PageTransformParams(
    val translationXFactor: Float = 0f,
    val translationYFactor: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotationZ: Float = 0f,
    val rotationY: Float = 0f,
    val rotationX: Float = 0f,
    val alpha: Float = 1f,
    val pivotX: Float = 0.5f,
    val pivotY: Float = 0.5f
)

@Immutable
data class SkipAvailability(
    val canSkipPrevious: Boolean,
    val canSkipNext: Boolean
)

/**
 * Pure helper computing whether Previous and Next controls should be enabled.
 * Matches Side-B playback rules: when repeat is off, Next is disabled on the last track,
 * and Previous is disabled on the first track for the first 5 seconds (then enabled to restart).
 */
fun computeSkipButtonAvailability(
    queueSize: Int,
    currentPosition: Int,
    repeatMode: Int,
    progressMs: Long
): SkipAvailability {
    val isOff = repeatMode == Player.REPEAT_MODE_OFF
    val isLast = isOff && (queueSize <= 0 || currentPosition >= queueSize - 1)
    val isFirst = isOff && (queueSize <= 0 || currentPosition <= 0)
    val safeProgress = if (progressMs == C.TIME_UNSET) 0L else progressMs.coerceAtLeast(0L)
    val isPreviousDisabled = isFirst && safeProgress <= PREVIOUS_RESTART_THRESHOLD_MS
    return SkipAvailability(
        canSkipPrevious = !isPreviousDisabled,
        canSkipNext = !isLast
    )
}

@Composable
fun rememberSkipButtonAvailability(state: PlayerUiState): SkipAvailability {
    val queueSize = state.queue.size
    val currentPosition = state.currentPosition
    val repeatMode = state.repeatMode
    val progressProvider = state.progressMsProvider
    val availability by remember(queueSize, currentPosition, repeatMode, progressProvider) {
        derivedStateOf {
            computeSkipButtonAvailability(
                queueSize = queueSize,
                currentPosition = currentPosition,
                repeatMode = repeatMode,
                progressMs = progressProvider()
            )
        }
    }
    return availability
}

/**
 * Pure helper computing `graphicsLayer` parameters for every [PlayerTransition]
 * given a signed `pageOffset` (`0f` = centered, `-1f` = scrolled left, `+1f` = scrolled right).
 */
fun computePagerPageTransform(
    transition: PlayerTransition,
    pageOffset: Float
): PageTransformParams {
    val absOffset = abs(pageOffset).coerceIn(0f, 1.5f)
    val clamped = pageOffset.coerceIn(-1f, 1f)
    return when (transition) {
        PlayerTransition.Simple -> PageTransformParams()

        PlayerTransition.Parallax -> PageTransformParams(
            translationXFactor = -clamped * 0.30f,
            alpha = (1f - absOffset * 0.25f).coerceIn(0.4f, 1f)
        )

        PlayerTransition.Carousel -> {
            val scale = (1f - absOffset * 0.16f).coerceIn(0.82f, 1f)
            PageTransformParams(
                scaleX = scale,
                scaleY = scale,
                alpha = (1f - absOffset * 0.30f).coerceIn(0.65f, 1f)
            )
        }

        PlayerTransition.CoverFlow -> {
            val scale = (1f - absOffset * 0.22f).coerceIn(0.76f, 1f)
            PageTransformParams(
                scaleX = scale,
                scaleY = scale,
                rotationY = -clamped * 26f,
                alpha = (1f - absOffset * 0.28f).coerceIn(0.6f, 1f)
            )
        }

        PlayerTransition.Depth -> {
            if (pageOffset <= 0f) {
                PageTransformParams()
            } else {
                val scale = (1f - 0.25f * absOffset).coerceIn(0.75f, 1f)
                PageTransformParams(
                    translationXFactor = -clamped,
                    scaleX = scale,
                    scaleY = scale,
                    alpha = (1f - absOffset).coerceIn(0f, 1f)
                )
            }
        }

        PlayerTransition.Cascading -> {
            if (pageOffset <= 0f) {
                PageTransformParams()
            } else {
                val scale = (1f - 0.12f * absOffset).coerceIn(0.84f, 1f)
                PageTransformParams(
                    translationXFactor = -clamped * 0.85f,
                    translationYFactor = absOffset * 0.06f,
                    scaleX = scale,
                    scaleY = scale,
                    alpha = (1f - absOffset * 0.35f).coerceIn(0f, 1f)
                )
            }
        }

        PlayerTransition.Stack -> {
            if (pageOffset <= 0f) {
                PageTransformParams()
            } else {
                val scale = (1f - 0.10f * absOffset).coerceIn(0.88f, 1f)
                PageTransformParams(
                    translationXFactor = -clamped,
                    scaleX = scale,
                    scaleY = scale,
                    alpha = (1f - absOffset * 0.2f).coerceIn(0f, 1f)
                )
            }
        }

        PlayerTransition.ZoomOut -> {
            val scale = (1f - absOffset * 0.15f).coerceIn(0.85f, 1f)
            PageTransformParams(
                scaleX = scale,
                scaleY = scale,
                alpha = (1f - absOffset * 0.5f).coerceIn(0.5f, 1f)
            )
        }

        PlayerTransition.Pop -> {
            val scale = (1f - absOffset).coerceIn(0f, 1f)
            PageTransformParams(
                translationXFactor = -clamped,
                scaleX = scale,
                scaleY = scale,
                alpha = scale
            )
        }

        PlayerTransition.HorizontalFlip -> {
            PageTransformParams(
                translationXFactor = -clamped,
                rotationY = -clamped * 180f,
                alpha = if (absOffset <= 0.5f) 1f else 0f
            )
        }

        PlayerTransition.VerticalFlip -> {
            PageTransformParams(
                translationXFactor = -clamped,
                rotationX = clamped * 180f,
                alpha = if (absOffset <= 0.5f) 1f else 0f
            )
        }

        PlayerTransition.Gate -> {
            val pivotX = if (clamped < 0f) 1f else 0f
            PageTransformParams(
                translationXFactor = -clamped,
                rotationY = clamped * 90f,
                pivotX = pivotX,
                alpha = (1f - absOffset * 0.35f).coerceIn(0f, 1f)
            )
        }

        PlayerTransition.Hinge -> {
            PageTransformParams(
                translationXFactor = -clamped,
                rotationZ = if (clamped < 0f) clamped * 90f else -clamped * 90f,
                pivotX = 0f,
                pivotY = 0f,
                alpha = (1f - absOffset).coerceIn(0f, 1f)
            )
        }
    }
}

/**
 * Formats 1-based track counter label (e.g. "3 / 14") for player metadata.
 */
internal fun shouldCommitAlbumCoverSwipe(
    currentPage: Int,
    currentTargetPage: Int,
    queueSize: Int,
    pendingUserSwipe: Boolean,
    isUserDragging: Boolean,
    isProgrammaticScroll: Boolean
): Boolean {
    return !isUserDragging &&
        pendingUserSwipe &&
        !isProgrammaticScroll &&
        currentPage != currentTargetPage &&
        currentPage in 0 until queueSize
}

fun formatTrackPositionLabel(currentPosition: Int, queueSize: Int): String {
    if (queueSize <= 0 || currentPosition < 0) return ""
    val safeIndex = (currentPosition + 1).coerceIn(1, queueSize)
    return "$safeIndex / $queueSize"
}

@Composable
fun rememberAnimatedSchemeColor(target: Color, durationMillis: Int = 150): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = durationMillis),
        label = "playerSchemeColor"
    )
    return animated
}

/**
 * Animated vertical gradient overlay for [PlayerColorSchemeMode.VibrantGradient].
 */
@Composable
fun PlayerVibrantGradientBackground(
    scheme: PlayerColorScheme,
    modifier: Modifier = Modifier,
    topWeightFraction: Float = 0.4f,
    invertGradient: Boolean = false
) {
    val surface = rememberAnimatedSchemeColor(scheme.surface)
    val primary = rememberAnimatedSchemeColor(scheme.primary)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(surface)
    ) {
        if (scheme.mode == PlayerColorSchemeMode.VibrantGradient) {
            val colors = if (invertGradient) {
                listOf(primary, surface)
            } else {
                listOf(surface, primary)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to colors[0],
                            topWeightFraction.coerceIn(0.05f, 0.8f) to colors[0],
                            1f to colors[1]
                        )
                    )
            )
        }
    }
}

/**
 * Full-bleed blurred album artwork backdrop with radial/vertical atmospheric tint scrim.
 */
@Composable
fun PlayerBlurredBackdrop(
    song: Song,
    surfaceColor: Color,
    primaryColor: Color,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.58f
) {
    val context = LocalContext.current
    val animatedSurface = rememberAnimatedSchemeColor(surfaceColor)
    val animatedPrimary = rememberAnimatedSchemeColor(primaryColor)

    Box(modifier = modifier.fillMaxSize().background(animatedSurface)) {
        if (song != Song.emptySong) {
            val request = remember(song.id) {
                ImageRequest.Builder(context)
                    .data(song)
                    .size(256)
                    .precision(Precision.INEXACT)
                    .scale(Scale.FILL)
                    .memoryCacheKey("nowplaying:blur:${song.id}")
                    .crossfade(450)
                    .transformations(BlurTransformation(context = context, radius = 22f))
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to animatedSurface.copy(alpha = (scrimAlpha * 0.72f).coerceIn(0f, 1f)),
                        0.45f to animatedSurface.copy(alpha = scrimAlpha),
                        1f to animatedSurface.copy(alpha = (scrimAlpha + 0.24f).coerceIn(0f, 0.94f))
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            animatedPrimary.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Native Jetpack Compose album artwork pager replacing legacy `CoverPagerFragment` + `ViewPager`.
 * Supports all 13 [PlayerTransition] effects, bidirectional queue sync, tap/double-tap/long-press
 * playback & lyrics gestures, optional custom page rendering, and seamless
 * `CoverLyricsScreen` overlay.
 */
@Composable
fun ComposeAlbumCoverPager(
    state: PlayerUiState,
    actions: PlayerActions,
    lyricsViewModel: LyricsViewModel,
    modifier: Modifier = Modifier,
    artworkShape: Shape = RoundedCornerShape(18.dp),
    fullBleed: Boolean = false,
    artworkPadding: Dp = if (fullBleed) 0.dp else 16.dp,
    artworkSizeFraction: Float = 1f,
    lyricsBottomPadding: Dp = 0.dp,
    overlayContentPadding: PaddingValues = PaddingValues(0.dp),
    pageContent: (@Composable BoxScope.(song: Song, isCurrentPage: Boolean) -> Unit)? = null
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val queue = state.queue
    val pageCount = queue.size.coerceAtLeast(1)
    val targetPage = state.currentPosition.coerceIn(0, pageCount - 1)

    val pagerState = rememberPagerState(
        initialPage = targetPage,
        pageCount = { pageCount }
    )

    val latestTargetPage by rememberUpdatedState(targetPage)
    val latestQueueSize by rememberUpdatedState(queue.size)
    val latestPlaySongAt by rememberUpdatedState(actions.onPlaySongAt)

    var isProgrammaticScroll by remember { mutableStateOf(false) }
    var isUserDragging by remember { mutableStateOf(false) }
    var pendingUserSwipe by remember { mutableStateOf(false) }

    LaunchedEffect(targetPage, pageCount) {
        if (pagerState.currentPage != targetPage && !pagerState.isScrollInProgress) {
            pendingUserSwipe = false
            isProgrammaticScroll = true
            try {
                val distance = abs(pagerState.currentPage - targetPage)
                if (distance <= 2) {
                    pagerState.animateScrollToPage(targetPage)
                } else {
                    pagerState.scrollToPage(targetPage)
                }
            } finally {
                isProgrammaticScroll = false
            }
        }
    }

    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isUserDragging = true
                    pendingUserSwipe = true
                }
                is DragInteraction.Stop,
                is DragInteraction.Cancel -> {
                    isUserDragging = false
                }
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow {
            Triple(pagerState.currentPage, isUserDragging, pagerState.isScrollInProgress)
        }
            .distinctUntilChanged()
            .collect { (page, dragging, scrolling) ->
                if (shouldCommitAlbumCoverSwipe(
                        currentPage = page,
                        currentTargetPage = latestTargetPage,
                        queueSize = latestQueueSize,
                        pendingUserSwipe = pendingUserSwipe,
                        isUserDragging = dragging,
                        isProgrammaticScroll = isProgrammaticScroll
                    )
                ) {
                    pendingUserSwipe = false
                    view.performHapticFeedback()
                    latestPlaySongAt(page)
                } else if (!dragging && !scrolling && pendingUserSwipe) {
                    pendingUserSwipe = false
                }
            }
    }

    val pagerAlpha by animateFloatAsState(
        targetValue = if (state.isLyricsVisible && !state.lyricsOverAlbumArt) 0f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "coverPagerAlpha"
    )

    val horizontalContentPadding = when {
        fullBleed -> 0.dp
        state.transition == PlayerTransition.Carousel -> 20.dp
        state.transition == PlayerTransition.CoverFlow -> 20.dp
        else -> 0.dp
    }
    val pageSpacing = when {
        fullBleed -> 0.dp
        state.transition == PlayerTransition.Carousel -> 8.dp
        state.transition == PlayerTransition.CoverFlow -> 8.dp
        else -> 0.dp
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !state.isLyricsVisible && queue.size > 1,
            beyondViewportPageCount = if (
                state.transition == PlayerTransition.Carousel ||
                state.transition == PlayerTransition.CoverFlow
            ) 2 else 1,
            contentPadding = PaddingValues(horizontal = horizontalContentPadding),
            pageSpacing = pageSpacing,
            modifier = Modifier
                .fillMaxSize()
                .alpha(pagerAlpha)
                .then(
                    if (!state.isLyricsVisible) {
                        Modifier.pointerInput(
                            state.lyricsGestureDoubleTap,
                            state.alwaysShowLyrics,
                            overlayContentPadding,
                            layoutDirection
                        ) {
                            detectTapGestures(
                                onTap = {
                                    view.performHapticFeedback()
                                    actions.onTogglePlayPause()
                                },
                                onDoubleTap = { offset ->
                                    val leftInsetPx = with(density) {
                                        overlayContentPadding.calculateLeftPadding(layoutDirection).toPx()
                                    }
                                    val rightInsetPx = with(density) {
                                        overlayContentPadding.calculateRightPadding(layoutDirection).toPx()
                                    }
                                    val activeWidth =
                                        (size.width.toFloat() - leftInsetPx - rightInsetPx).coerceAtLeast(1f)
                                    val localX = (offset.x - leftInsetPx).coerceIn(0f, activeWidth)
                                    val third = activeWidth / 3f
                                    when {
                                        localX < third -> {
                                            view.performHapticFeedback()
                                            actions.onSeekBackward()
                                        }
                                        localX > activeWidth - third -> {
                                            view.performHapticFeedback()
                                            actions.onSeekForward()
                                        }
                                        state.lyricsGestureDoubleTap -> {
                                            view.performHapticFeedback()
                                            actions.onToggleLyrics()
                                        }
                                    }
                                },
                                onLongPress = {
                                    if (!state.lyricsGestureDoubleTap) {
                                        view.performHapticFeedback()
                                        actions.onToggleLyrics()
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) { page ->
            val song = queue.getOrNull(page) ?: state.currentSong

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val pageOffset =
                            (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val transform = computePagerPageTransform(state.transition, pageOffset)
                        translationX = transform.translationXFactor * size.width
                        translationY = transform.translationYFactor * size.height
                        scaleX = transform.scaleX
                        scaleY = transform.scaleY
                        rotationZ = transform.rotationZ
                        rotationY = transform.rotationY
                        rotationX = transform.rotationX
                        alpha = transform.alpha
                        transformOrigin = TransformOrigin(transform.pivotX, transform.pivotY)
                        cameraDistance = 12f * density.density
                    },
                contentAlignment = Alignment.Center
            ) {
                if (pageContent != null) {
                    pageContent(song, page == pagerState.currentPage)
                } else {
                    DefaultPagerArtwork(
                        song = song,
                        shape = if (fullBleed) RoundedCornerShape(0.dp) else artworkShape,
                        fullBleed = fullBleed,
                        horizontalPadding = if (horizontalContentPadding > 0.dp) 0.dp else artworkPadding,
                        verticalPadding = artworkPadding,
                        artworkSizeFraction = artworkSizeFraction,
                        placeholderBackgroundColor = state.colorScheme.surface,
                        placeholderIconColor = state.colorScheme.primary.copy(alpha = 0.55f)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.isLyricsVisible && state.screen.supportsCoverLyrics,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(300)),
            modifier = Modifier
                .fillMaxSize()
                .padding(overlayContentPadding)
        ) {
            CoverLyricsScreen(
                lyricsViewModel = lyricsViewModel,
                nowPlayingScreen = state.screen,
                bottomOverlayPadding = lyricsBottomPadding,
                onEditorClick = actions.onOpenLyricsEditor,
                onTagClick = actions.onOpenTagEditor,
                onToggleLyrics = {
                    view.performHapticFeedback()
                    actions.onToggleLyrics()
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun DefaultPagerArtwork(
    song: Song,
    shape: Shape,
    fullBleed: Boolean,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    artworkSizeFraction: Float,
    placeholderBackgroundColor: Color,
    placeholderIconColor: Color
) {
    val placeholder = rememberMediaPlaceholderPainter(
        iconRes = DEFAULT_SONG_IMAGE,
        backgroundColor = placeholderBackgroundColor,
        iconColor = placeholderIconColor
    )
    if (fullBleed) {
        AsyncImage(
            model = song.takeIf { it != Song.emptySong },
            contentDescription = song.title,
            contentScale = ContentScale.Crop,
            placeholder = placeholder,
            error = placeholder,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        val clampedFraction = artworkSizeFraction.coerceIn(0.5f, 1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.fillMaxSize(clampedFraction),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = shape,
                    shadowElevation = 8.dp,
                    color = Color.Transparent,
                    modifier = Modifier.aspectRatio(1f)
                ) {
                    AsyncImage(
                        model = song.takeIf { it != Song.emptySong },
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        placeholder = placeholder,
                        error = placeholder,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * Interactive waveform seekbar paired with elapsed & remaining time labels, smooth seek-settle
 * handling, and A-B loop markers.
 */
@Composable
fun PlayerWaveformSection(
    state: PlayerUiState,
    onSeekTo: (Long) -> Unit,
    accentColor: Color,
    timeColor: Color,
    modifier: Modifier = Modifier,
    waveformHeight: Dp = 52.dp,
    barWidth: Dp = 4.dp,
    barGap: Dp = 3.dp,
    timestampsBelow: Boolean = false
) {
    val activeSongId = state.currentSong.id
    val songDuration = state.currentSong.duration.takeIf { it > 0L }
        ?: state.durationMs.coerceAtLeast(0L)

    var isTracking by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableLongStateOf(0L) }
    var pendingSeekTargetMs by remember(activeSongId) { mutableStateOf<Long?>(null) }
    var pendingSeekSetAtMs by remember(activeSongId) { mutableLongStateOf(0L) }

    val safeProgress = state.progressMsProvider().takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L

    LaunchedEffect(safeProgress, pendingSeekTargetMs) {
        val pending = pendingSeekTargetMs ?: return@LaunchedEffect
        val elapsed = SystemClock.elapsedRealtime() - pendingSeekSetAtMs
        if (abs(safeProgress - pending) <= SEEK_SETTLE_TOLERANCE_MS ||
            elapsed >= SEEK_SETTLE_TIMEOUT_MS
        ) {
            pendingSeekTargetMs = null
        }
    }

    val displayedProgressMs = when {
        isTracking -> dragPositionMs
        pendingSeekTargetMs != null -> pendingSeekTargetMs!!
        else -> safeProgress
    }
    val remainingMs = (songDuration - displayedProgressMs).coerceAtLeast(0L)
    val fraction = if (songDuration > 0L) {
        (displayedProgressMs.toFloat() / songDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val cachedAmplitudes = remember(activeSongId, state.currentSong.dateModified.time) {
        WaveformExtractor.getCachedWaveform(
            songId = activeSongId,
            dateModified = state.currentSong.dateModified.time
        )
    }
    val readyState = state.waveformState as? PlayerViewModel.WaveformState.Ready
    val isWaveformReady = cachedAmplitudes != null ||
        (readyState != null && readyState.songId == activeSongId)
    val extractedWaveform = cachedAmplitudes
        ?: readyState?.takeIf { it.songId == activeSongId }?.amplitudes

    val loopStartFraction = if (state.abLoop.matchesSong(activeSongId) && songDuration > 0L) {
        state.abLoop.startMs?.let { (it.toFloat() / songDuration.toFloat()).coerceIn(0f, 1f) }
    } else null
    val loopEndFraction = if (state.abLoop.matchesSong(activeSongId) && songDuration > 0L) {
        state.abLoop.endMs?.let { (it.toFloat() / songDuration.toFloat()).coerceIn(0f, 1f) }
    } else null

    val waveformBar: @Composable (Modifier) -> Unit = { barModifier ->
        Box(modifier = barModifier.height(waveformHeight)) {
            WaveformSeekBar(
                progress = fraction,
                isPlaying = state.isPlaying,
                songId = activeSongId,
                amplitudes = extractedWaveform,
                isWaveformReady = isWaveformReady,
                loopStartFraction = loopStartFraction,
                loopEndFraction = loopEndFraction,
                progressColor = accentColor,
                waveColor = accentColor.copy(alpha = 0.35f),
                barWidth = barWidth,
                barGap = barGap,
                onStartTrackingTouch = {
                    isTracking = true
                    pendingSeekTargetMs = null
                },
                onProgressChange = { newFraction ->
                    if (songDuration > 0L) {
                        dragPositionMs = (newFraction * songDuration).toLong().coerceIn(0L, songDuration)
                    }
                },
                onSeek = { newFraction ->
                    if (songDuration > 0L) {
                        val target = (newFraction * songDuration).toLong().coerceIn(0L, songDuration)
                        dragPositionMs = target
                        pendingSeekTargetMs = target
                        pendingSeekSetAtMs = SystemClock.elapsedRealtime()
                        onSeekTo(target)
                    }
                },
                onStopTrackingTouch = {
                    isTracking = false
                }
            )
        }
    }

    if (timestampsBelow) {
        Column(modifier = modifier.fillMaxWidth()) {
            waveformBar(Modifier.fillMaxWidth())
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayedProgressMs.durationStr(),
                    style = MaterialTheme.typography.labelSmall,
                    color = timeColor.copy(alpha = 0.8f),
                    maxLines = 1
                )
                Text(
                    text = remainingMs.durationStr(),
                    style = MaterialTheme.typography.labelSmall,
                    color = timeColor.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = displayedProgressMs.durationStr(),
                style = MaterialTheme.typography.bodySmall,
                color = timeColor,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 42.dp)
            )

            waveformBar(Modifier.weight(1f))

            Text(
                text = remainingMs.durationStr(),
                style = MaterialTheme.typography.bodySmall,
                color = timeColor,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 42.dp)
            )
        }
    }
}

/**
 * Circular / shaped button supporting both tap (skip next/prev) and press-and-hold (continuous
 * fast-forward / rewind seeking), replacing legacy `SkipButtonTouchHandler`.
 */
@Composable
fun HoldableSkipIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    onTap: () -> Unit,
    onHoldTick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp? = 48.dp,
    iconSize: Dp = 28.dp,
    shape: Shape = CircleShape,
    border: BorderStroke? = null,
    effectBaseColor: Color? = null,
    useBackdrop: Boolean = false
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnHoldTick by rememberUpdatedState(onHoldTick)

    val gestureModifier = modifier
        .then(if (buttonSize != null) Modifier.size(buttonSize) else Modifier)
        .alpha(if (enabled) 1f else 0.38f)
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                if (!currentEnabled) {
                    waitForUpOrCancellation()?.consume()
                    return@awaitEachGesture
                }

                var held = false
                val holdJob = scope.launch {
                    delay(SKIP_HOLD_INITIAL_DELAY_MS)
                    held = true
                    while (currentEnabled) {
                        view.performHapticFeedback()
                        currentOnHoldTick()
                        delay(SKIP_HOLD_REPEAT_INTERVAL_MS)
                    }
                }

                val up = waitForUpOrCancellation()
                holdJob.cancel()
                up?.consume()
                if (up != null && !held && currentEnabled) {
                    view.performHapticFeedback()
                    currentOnTap()
                }
            }
        }

    Surface(
        shape = shape,
        color = containerColor,
        border = border,
        modifier = gestureModifier.clip(shape)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun PlayerActionCircleButton(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    shape: Shape = CircleShape,
    border: BorderStroke? = null,
    effectBaseColor: Color? = null,
    useBackdrop: Boolean = false
) {
    val view = LocalView.current

    Surface(
        shape = shape,
        color = containerColor,
        border = border,
        modifier = modifier
            .size(buttonSize)
            .clip(shape)
            .clickable {
                view.performHapticFeedback()
                onClick()
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Standard 5-button Side-B transport row: Repeat, Previous, Play/Pause, Next, Shuffle.
 */
@Composable
fun PlayerTransportRow(
    state: PlayerUiState,
    actions: PlayerActions,
    buttonContainerColor: Color,
    buttonContentColor: Color,
    modifier: Modifier = Modifier,
    playButtonSize: Dp = 64.dp,
    skipButtonSize: Dp = 48.dp,
    auxButtonSize: Dp = 42.dp,
    playIconSize: Dp = 36.dp,
    skipIconSize: Dp = 28.dp,
    auxIconSize: Dp = 22.dp,
    buttonShape: Shape = CircleShape,
    playButtonShape: Shape = CircleShape,
    playButtonWidth: Dp = playButtonSize
) {
    val skipAvailability = rememberSkipButtonAvailability(state)
    val repeatIconRes = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
        R.drawable.ic_repeat_one_24dp
    } else {
        R.drawable.ic_repeat_24dp
    }
    val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
    val playIconRes = if (state.isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
    val view = LocalView.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerActionCircleButton(
            iconRes = repeatIconRes,
            contentDescription = stringResource(R.string.action_cycle_repeat),
            containerColor = buttonContainerColor,
            contentColor = if (repeatActive) buttonContentColor else buttonContentColor.copy(alpha = 0.5f),
            onClick = actions.onCycleRepeatMode,
            buttonSize = auxButtonSize,
            iconSize = auxIconSize,
            shape = buttonShape,
            useBackdrop = true
        )

        HoldableSkipIconButton(
            iconRes = R.drawable.ic_previous_24dp,
            contentDescription = stringResource(R.string.action_previous),
            enabled = skipAvailability.canSkipPrevious,
            containerColor = buttonContainerColor,
            contentColor = buttonContentColor,
            onTap = actions.onSeekToPrevious,
            onHoldTick = actions.onSeekBackward,
            buttonSize = skipButtonSize,
            iconSize = skipIconSize,
            shape = buttonShape,
            useBackdrop = true
        )

        Surface(
            shape = playButtonShape,
            color = buttonContainerColor,
            onClick = {
                view.performHapticFeedback()
                actions.onTogglePlayPause()
            },
            modifier = Modifier.size(width = playButtonWidth, height = playButtonSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(playIconRes),
                    contentDescription = stringResource(R.string.action_play_pause),
                    tint = buttonContentColor,
                    modifier = Modifier.size(playIconSize)
                )
            }
        }

        HoldableSkipIconButton(
            iconRes = R.drawable.ic_next_24dp,
            contentDescription = stringResource(R.string.action_next),
            enabled = skipAvailability.canSkipNext,
            containerColor = buttonContainerColor,
            contentColor = buttonContentColor,
            onTap = actions.onSeekToNext,
            onHoldTick = actions.onSeekForward,
            buttonSize = skipButtonSize,
            iconSize = skipIconSize,
            shape = buttonShape,
            useBackdrop = true
        )

        PlayerActionCircleButton(
            iconRes = R.drawable.ic_shuffle_24dp,
            contentDescription = stringResource(R.string.action_toggle_shuffle),
            containerColor = buttonContainerColor,
            contentColor = if (state.shuffleModeEnabled) buttonContentColor else buttonContentColor.copy(alpha = 0.5f),
            onClick = actions.onToggleShuffleMode,
            buttonSize = auxButtonSize,
            iconSize = auxIconSize,
            shape = buttonShape,
            useBackdrop = true
        )
    }
}

@Composable
fun PlayerNextSongPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    enableMarquee: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    effectBaseColor: Color? = null,
    useBackdrop: Boolean = false
) {
    val view = LocalView.current

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = border,
        modifier = modifier
            .clip(CircleShape)
            .clickable {
                view.performHapticFeedback()
                onClick()
            }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 5.dp)
                .then(if (enableMarquee) Modifier.basicMarquee() else Modifier)
        )
    }
}

@Composable
fun PlayerMarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    enableMarquee: Boolean,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign = TextAlign.Center
) {
    Text(
        text = text,
        style = style,
        fontWeight = fontWeight,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier.then(if (enableMarquee) Modifier.basicMarquee() else Modifier)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerExtraInfoText(
    extraInfo: String?,
    visible: Boolean,
    color: Color,
    enableMarquee: Boolean,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center
) {
    if (!visible || extraInfo.isNullOrBlank()) return
    val view = LocalView.current
    Text(
        text = extraInfo,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    view.performHapticFeedback()
                    onLongClick()
                }
            )
            .then(if (enableMarquee) Modifier.basicMarquee() else Modifier)
    )
}
