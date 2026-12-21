/*
 * Copyright (c) 2026 AudioDeck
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.ui.component.base.AbsSlidingMusicPanelActivity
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

    fun toPaddingValues(): PaddingValues = PaddingValues(
        start = startDp.dp,
        end = endDp.dp,
        top = topDp.dp,
        bottom = bottomDp.dp
    )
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
 * Renders a subtle GPU blur of the full-bleed album artwork tinted with the player color scheme's
 * surface color strictly behind the docked side queue bounds.
 */
@Composable
internal fun CardSideQueueBlurBackdrop(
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
