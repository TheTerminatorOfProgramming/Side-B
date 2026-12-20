/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.player.styles

import android.graphics.RenderEffect
import android.graphics.Shader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.base.AbsSlidingMusicPanelActivity
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.UiEffectSurface
import com.ttop.audiodeck.ui.component.compose.player.ComposeAlbumCoverPager
import com.ttop.audiodeck.ui.component.compose.player.PlayerActions
import com.ttop.audiodeck.ui.component.compose.player.PlayerExtraInfoText
import com.ttop.audiodeck.ui.component.compose.player.PlayerMarqueeText
import com.ttop.audiodeck.ui.component.compose.player.PlayerNextSongPill
import com.ttop.audiodeck.ui.component.compose.player.PlayerTopActionBar
import com.ttop.audiodeck.ui.component.compose.player.PlayerTransportRow
import com.ttop.audiodeck.ui.component.compose.player.PlayerUiState
import com.ttop.audiodeck.ui.component.compose.player.PlayerWaveformSection
import com.ttop.audiodeck.ui.component.compose.player.rememberAnimatedSchemeColor
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import kotlin.math.roundToInt

private const val CARD_SIDE_QUEUE_BLUR_RADIUS_DP = 8f
internal const val CARD_SIDE_QUEUE_TINT_ALPHA = 0.78f

@Immutable
internal data class CardSideQueueOverlayInsets(
    val startDp: Float = 0f,
    val endDp: Float = 0f,
    val topDp: Float = 0f,
    val bottomDp: Float = 0f
) {
    val isActive: Boolean
        get() = startDp > 0f || endDp > 0f || topDp > 0f || bottomDp > 0f
}

internal fun computeCardSideQueueOverlayInsets(
    containerWidthDp: Float,
    containerHeightDp: Float,
    position: SideQueuePosition,
    progress: Float
): CardSideQueueOverlayInsets {
    val clampedProgress = progress.coerceIn(0f, 1f)
    if (clampedProgress <= 0f || containerWidthDp <= 0f || containerHeightDp <= 0f) {
        return CardSideQueueOverlayInsets()
    }
    val horizontalInset =
        containerWidthDp * AbsSlidingMusicPanelActivity.SIDE_QUEUE_WIDTH_FRACTION * clampedProgress
    val verticalInset =
        containerHeightDp * AbsSlidingMusicPanelActivity.SIDE_QUEUE_HEIGHT_FRACTION * clampedProgress
    return when (position) {
        SideQueuePosition.Left -> CardSideQueueOverlayInsets(startDp = horizontalInset)
        SideQueuePosition.Right -> CardSideQueueOverlayInsets(endDp = horizontalInset)
        SideQueuePosition.Top -> CardSideQueueOverlayInsets(topDp = verticalInset)
        SideQueuePosition.Bottom -> CardSideQueueOverlayInsets(bottomDp = verticalInset)
    }
}

@Immutable
internal data class CardSideQueueBlurBounds(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float
)

internal fun computeCardSideQueueBlurBounds(
    containerWidthPx: Float,
    containerHeightPx: Float,
    position: SideQueuePosition,
    progress: Float
): CardSideQueueBlurBounds? {
    val clampedProgress = progress.coerceIn(0f, 1f)
    if (clampedProgress <= 0.001f || containerWidthPx <= 0f || containerHeightPx <= 0f) {
        return null
    }
    return when (position) {
        SideQueuePosition.Left -> {
            val width = (containerWidthPx * AbsSlidingMusicPanelActivity.SIDE_QUEUE_WIDTH_FRACTION)
                .coerceIn(1f, containerWidthPx)
            CardSideQueueBlurBounds(
                leftPx = 0f,
                topPx = 0f,
                widthPx = width,
                heightPx = containerHeightPx
            )
        }

        SideQueuePosition.Right -> {
            val width = (containerWidthPx * AbsSlidingMusicPanelActivity.SIDE_QUEUE_WIDTH_FRACTION)
                .coerceIn(1f, containerWidthPx)
            CardSideQueueBlurBounds(
                leftPx = (containerWidthPx - width).coerceAtLeast(0f),
                topPx = 0f,
                widthPx = width,
                heightPx = containerHeightPx
            )
        }

        SideQueuePosition.Top -> {
            val height = (containerHeightPx * AbsSlidingMusicPanelActivity.SIDE_QUEUE_HEIGHT_FRACTION)
                .coerceIn(1f, containerHeightPx)
            CardSideQueueBlurBounds(
                leftPx = 0f,
                topPx = 0f,
                widthPx = containerWidthPx,
                heightPx = height
            )
        }

        SideQueuePosition.Bottom -> {
            val height = (containerHeightPx * AbsSlidingMusicPanelActivity.SIDE_QUEUE_HEIGHT_FRACTION)
                .coerceIn(1f, containerHeightPx)
            CardSideQueueBlurBounds(
                leftPx = 0f,
                topPx = (containerHeightPx - height).coerceAtLeast(0f),
                widthPx = containerWidthPx,
                heightPx = height
            )
        }
    }
}

/**
 * Full-bleed edge-to-edge artwork with a floating rounded control card anchored at the bottom.
 * On large devices with an active side queue, the album artwork spans the entire player behind
 * the queue with a subtle blur strictly behind the queue bounds.
 */
@Composable
fun CardPlayerScreen(
    state: PlayerUiState,
    actions: PlayerActions,
    lyricsViewModel: LyricsViewModel,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val surfaceColor = rememberAnimatedSchemeColor(state.colorScheme.surface)
    val primaryColor = state.colorScheme.primary
    val marquee = state.enableScrollingText && state.isPanelExpanded
    val isMusicVideoActive = state.showMusicVideo && !state.isLyricsVisible

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceColor)
    ) {
        val density = LocalDensity.current
        val queueOverlayInsets = computeCardSideQueueOverlayInsets(
            containerWidthDp = maxWidth.value,
            containerHeightDp = maxHeight.value,
            position = state.sideQueueOverlayPosition,
            progress = state.sideQueueOverlayProgress
        )
        val queueContentPadding = PaddingValues(
            start = queueOverlayInsets.startDp.dp,
            end = queueOverlayInsets.endDp.dp,
            top = queueOverlayInsets.topDp.dp,
            bottom = queueOverlayInsets.bottomDp.dp
        )

        if (isMusicVideoActive) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(queueContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayerTopActionBar(
                    showMediaModeSelector = state.isMusicVideoEnabled,
                    showMusicVideo = state.showMusicVideo,
                    onSelectMusicVideo = actions.onSetShowMusicVideo,
                    onOpenTrivia = actions.onOpenTrivia,
                    containerColor = surfaceColor.copy(alpha = 0.90f),
                    activeContainerColor = primaryColor,
                    activeContentColor = surfaceColor,
                    inactiveContentColor = primaryColor.copy(alpha = 0.80f),
                    showTriviaButton = state.showTriviaButton,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .padding(top = 10.dp, bottom = 4.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ComposeAlbumCoverPager(
                        state = state,
                        actions = actions,
                        lyricsViewModel = lyricsViewModel,
                        fullBleed = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UiEffectSurface(
                        shape = CircleShape,
                        baseColor = surfaceColor,
                        accentColor = primaryColor,
                        defaultBorder = BorderStroke(2.dp, primaryColor),
                        shadowElevation = 4.dp,
                        cornerRadiusHintDp = 24.dp
                    ) {
                        IconButton(
                            onClick = {
                                view.performHapticFeedback()
                                actions.onOpenOverflowMenu()
                            }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_more_vert_24dp),
                                contentDescription = stringResource(R.string.menu_label),
                                tint = primaryColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        } else {
            var bottomCardHeightPx by remember { mutableIntStateOf(0) }
            val bottomCardInsetDp = with(density) { bottomCardHeightPx.toDp() }
            val backdropState = rememberUiEffectBackdropState()
            val hasQueueBlurOverlay = state.sideQueueOverlayProgress > 0.001f

            CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
                ComposeAlbumCoverPager(
                    state = state,
                    actions = actions,
                    lyricsViewModel = lyricsViewModel,
                    fullBleed = true,
                    lyricsBottomPadding = bottomCardInsetDp,
                    overlayContentPadding = queueContentPadding,
                    modifier = Modifier
                        .fillMaxSize()
                        .uiEffectBackdropSource(
                            state = backdropState,
                            forceRecord = hasQueueBlurOverlay
                        )
                )

                if (hasQueueBlurOverlay) {
                    CardSideQueueBlurBackdrop(
                        sourceLayer = backdropState.sourceLayer,
                        containerWidthPx = constraints.maxWidth.toFloat(),
                        containerHeightPx = constraints.maxHeight.toFloat(),
                        position = state.sideQueueOverlayPosition,
                        progress = state.sideQueueOverlayProgress,
                        surfaceColor = surfaceColor,
                        modifier = Modifier.align(AbsoluteAlignment.TopLeft)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(queueContentPadding)
                ) {
                    if (!state.isLyricsVisible) {
                        PlayerTopActionBar(
                            showMediaModeSelector = state.isMusicVideoEnabled,
                            showMusicVideo = state.showMusicVideo,
                            onSelectMusicVideo = actions.onSetShowMusicVideo,
                            onOpenTrivia = actions.onOpenTrivia,
                            containerColor = surfaceColor.copy(alpha = 0.88f),
                            activeContainerColor = primaryColor,
                            activeContentColor = surfaceColor,
                            inactiveContentColor = primaryColor.copy(alpha = 0.80f),
                            border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.35f)),
                            showTriviaButton = state.showTriviaButton,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.displayCutout)
                                .padding(top = 10.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .onSizeChanged { bottomCardHeightPx = it.height }
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .windowInsetsPadding(
                                WindowInsets.displayCutout.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                )
                            )
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    ) {
                        UiEffectSurface(
                            shape = RoundedCornerShape(28.dp),
                            baseColor = surfaceColor,
                            accentColor = primaryColor,
                            defaultBorder = BorderStroke(2.dp, primaryColor),
                            shadowElevation = 6.dp,
                            cornerRadiusHintDp = 28.dp,
                            useBackdrop = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            view.performHapticFeedback()
                                            actions.onToggleFavorite()
                                        }
                                    ) {
                                        val iconRes = if (state.isFavorite) {
                                            R.drawable.ic_favorite_24dp
                                        } else {
                                            R.drawable.ic_favorite_outline_24dp
                                        }
                                        Icon(
                                            painter = painterResource(iconRes),
                                            contentDescription = stringResource(R.string.action_add_to_favorites),
                                            tint = primaryColor,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        PlayerMarqueeText(
                                            text = state.currentSong.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor,
                                            enableMarquee = marquee,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        PlayerMarqueeText(
                                            text = state.artistLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = primaryColor,
                                            enableMarquee = marquee,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            view.performHapticFeedback()
                                            actions.onOpenOverflowMenu()
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_more_vert_24dp),
                                            contentDescription = stringResource(R.string.menu_label),
                                            tint = primaryColor,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))

                                PlayerWaveformSection(
                                    state = state,
                                    onSeekTo = actions.onSeekTo,
                                    accentColor = primaryColor,
                                    timeColor = primaryColor,
                                    waveformHeight = 52.dp
                                )

                                Spacer(Modifier.height(10.dp))

                                PlayerTransportRow(
                                    state = state,
                                    actions = actions,
                                    buttonContainerColor = primaryColor,
                                    buttonContentColor = surfaceColor,
                                    playButtonSize = 60.dp,
                                    skipButtonSize = 48.dp,
                                    auxButtonSize = 42.dp,
                                    playIconSize = 36.dp
                                )

                                if (state.isExtraInfoEnabled && !state.extraInfo.isNullOrBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    PlayerExtraInfoText(
                                        extraInfo = state.extraInfo,
                                        visible = true,
                                        color = primaryColor,
                                        enableMarquee = marquee,
                                        onLongClick = actions.onOpenExtraInfoDialog,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp)
                                    )
                                }

                                if (!state.hideQueueButton) {
                                    Spacer(Modifier.height(10.dp))

                                    PlayerNextSongPill(
                                        label = state.nextSongLabel,
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor,
                                        enableMarquee = marquee,
                                        onClick = actions.onOpenQueue
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders a subtle GPU blur of the full-bleed album artwork tinted with the player color scheme's
 * surface color strictly behind the side queue bounds.
 */
@Composable
private fun CardSideQueueBlurBackdrop(
    sourceLayer: GraphicsLayer,
    containerWidthPx: Float,
    containerHeightPx: Float,
    position: SideQueuePosition,
    progress: Float,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val physicalPosition = remember(position, layoutDirection) {
        if (layoutDirection == LayoutDirection.Rtl) {
            when (position) {
                SideQueuePosition.Left -> SideQueuePosition.Right
                SideQueuePosition.Right -> SideQueuePosition.Left
                else -> position
            }
        } else {
            position
        }
    }

    val bounds = computeCardSideQueueBlurBounds(
        containerWidthPx = containerWidthPx,
        containerHeightPx = containerHeightPx,
        position = physicalPosition,
        progress = progress
    ) ?: return

    val clampedProgress = progress.coerceIn(0f, 1f)
    val blurPx = with(density) { CARD_SIDE_QUEUE_BLUR_RADIUS_DP.dp.toPx() }
    val blurRenderEffect = remember(blurPx) {
        if (blurPx > 0.5f) {
            runCatching {
                RenderEffect.createBlurEffect(
                    blurPx,
                    blurPx,
                    Shader.TileMode.CLAMP
                ).asComposeRenderEffect()
            }.getOrNull()
        } else {
            null
        }
    }

    val widthDp = with(density) { bounds.widthPx.toDp() }
    val heightDp = with(density) { bounds.heightPx.toDp() }

    Box(
        modifier = modifier
            .absoluteOffset { IntOffset(bounds.leftPx.roundToInt(), bounds.topPx.roundToInt()) }
            .size(width = widthDp, height = heightDp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    clip = true
                    alpha = clampedProgress
                    renderEffect = blurRenderEffect
                }
                .drawBehind {
                    if (!sourceLayer.isReleased &&
                        sourceLayer.size.width > 0 &&
                        sourceLayer.size.height > 0
                    ) {
                        translate(left = -bounds.leftPx, top = -bounds.topPx) {
                            drawLayer(sourceLayer)
                        }
                    }
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceColor.copy(alpha = CARD_SIDE_QUEUE_TINT_ALPHA * clampedProgress))
        )
    }
}
