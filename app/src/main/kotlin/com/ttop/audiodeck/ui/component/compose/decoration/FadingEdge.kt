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

package com.ttop.audiodeck.ui.component.compose.decoration

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class FadingEdges(
    val start: Dp = 0.dp,
    val top: Dp = 0.dp,
    val end: Dp = 0.dp,
    val bottom: Dp = 0.dp,
) {
    companion object {
        val None = FadingEdges()
    }
}

fun Modifier.fadingEdges(
    edges: FadingEdges,
    gradientStartAlpha: Float = 1f,
    gradientEndAlpha: Float = 0f,
): Modifier = if (edges != FadingEdges.None) {
    this.fadingEdges(
        startEdgeLength = edges.start,
        topEdgeLength = edges.top,
        endEdgeLength = edges.end,
        bottomEdgeLength = edges.bottom,
        gradientStartAlpha = gradientStartAlpha,
        gradientEndAlpha = gradientEndAlpha,
    )
} else {
    this
}

fun Modifier.fadingEdges(
    startEdgeLength: Dp,
    topEdgeLength: Dp,
    endEdgeLength: Dp,
    bottomEdgeLength: Dp,
    gradientStartAlpha: Float = 1f,
    gradientEndAlpha: Float = 0f,
): Modifier = this
    .graphicsLayer { alpha = 0.99f }
    .drawWithCache {
        val isRtl = layoutDirection == LayoutDirection.Rtl

        val startEdgeLengthPx = startEdgeLength.toPx()
        val topEdgeLengthPx = topEdgeLength.toPx()
        val endEdgeLengthPx = endEdgeLength.toPx()
        val bottomEdgeLengthPx = bottomEdgeLength.toPx()

        val colorsT2B = listOf(
            Color.Black.copy(gradientEndAlpha),
            Color.Black.copy(gradientStartAlpha),
        )

        val colorsB2T = colorsT2B.reversed()

        val width = size.width
        val height = size.height
        val startBrush = if (isRtl) {
            Brush.horizontalGradient(
                colors = colorsB2T,
                startX = width - startEdgeLengthPx,
                endX = width
            )
        } else {
            Brush.horizontalGradient(
                colors = colorsT2B,
                startX = 0f,
                endX = startEdgeLengthPx
            )
        }
        val endBrush = if (isRtl) {
            Brush.horizontalGradient(
                colors = colorsT2B,
                startX = 0f,
                endX = endEdgeLengthPx
            )
        } else {
            Brush.horizontalGradient(
                colors = colorsB2T,
                startX = width - endEdgeLengthPx,
                endX = width
            )
        }
        val topBrush = Brush.verticalGradient(
            colors = colorsT2B,
            startY = 0f,
            endY = topEdgeLengthPx
        )
        val bottomBrush = Brush.verticalGradient(
            colors = colorsB2T,
            startY = height - bottomEdgeLengthPx,
            endY = height
        )
        onDrawWithContent {
            drawContent()
            // Start edge
            if (startEdgeLengthPx > 0) {
                val size = Size(startEdgeLengthPx, height)
                if (isRtl) {
                    drawRect(
                        startBrush,
                        topLeft = Offset(width - startEdgeLengthPx, 0f),
                        size = size,
                        blendMode = BlendMode.DstIn
                    )
                } else {
                    drawRect(
                        startBrush,
                        topLeft = Offset(0f, 0f),
                        size = size,
                        blendMode = BlendMode.DstIn
                    )
                }
            }

            // End edge
            if (endEdgeLengthPx > 0) {
                val size = Size(endEdgeLengthPx, height)
                if (isRtl) {
                    drawRect(
                        brush = endBrush,
                        topLeft = Offset(0f, 0f),
                        size = size,
                        blendMode = BlendMode.DstIn
                    )
                } else {
                    drawRect(
                        brush = endBrush,
                        topLeft = Offset(width - endEdgeLengthPx, 0f),
                        size = size,
                        blendMode = BlendMode.DstIn,
                    )
                }
            }

            // Top edge
            if (topEdgeLengthPx > 0) {
                drawRect(
                    brush = topBrush,
                    topLeft = Offset(0f, 0f),
                    size = Size(width, topEdgeLengthPx),
                    blendMode = BlendMode.DstIn
                )
            }

            // Bottom edge
            if (bottomEdgeLengthPx > 0) {
                drawRect(
                    brush = bottomBrush,
                    topLeft = Offset(0f, height - bottomEdgeLengthPx),
                    size = Size(width, bottomEdgeLengthPx),
                    blendMode = BlendMode.DstIn
                )
            }
        }
    }
