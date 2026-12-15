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

package com.ttop.audiodeck.ui.component.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * A non-seekable waveform progress indicator designed specifically for the miniplayer.
 */
@Composable
fun WaveformProgressIndicator(
    progress: Float, // 0f to 1f
    modifier: Modifier = Modifier,
    songId: Long = 0L,
    progressColor: Color = Color.White,
    waveColor: Color = Color.White.copy(alpha = 0.4f),
    barWidth: Dp = 2.5.dp,
    barGap: Dp = 2.dp,
    barRadius: Dp = 1.dp
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else 0f
        val density = LocalDensity.current
        val barWidthPx = with(density) { barWidth.toPx() }
        val barGapPx = with(density) { barGap.toPx() }
        val barRadiusPx = with(density) { barRadius.toPx() }

        val itemWidth = barWidthPx + barGapPx
        val targetBarCount = if (widthPx > 0f && itemWidth > 0f) {
            (widthPx / itemWidth).toInt().coerceIn(30, 500)
        } else {
            30
        }

        val samples = remember(songId, targetBarCount) {
            val random = Random(songId)
            List(targetBarCount) { random.nextFloat() * 0.8f + 0.2f }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val totalBars = samples.size
            if (totalBars == 0) return@Canvas

            val progressX = width * progress.coerceIn(0f, 1f)

            samples.forEachIndexed { index, amplitude ->
                val barX = index * (barWidthPx + barGapPx)
                if (barX + barWidthPx > width) return@forEachIndexed

                val barHeight = (amplitude.coerceIn(0.1f, 1f) * height).coerceAtLeast(4f)
                val barY = (height - barHeight) / 2f

                // 1. Draw unplayed background bar
                drawRoundRect(
                    color = waveColor,
                    topLeft = Offset(barX, barY),
                    size = Size(barWidthPx, barHeight),
                    cornerRadius = CornerRadius(barRadiusPx, barRadiusPx)
                )

                // 2. Draw played progress portion on top
                if (progressX > barX) {
                    val playedWidth = (progressX - barX).coerceAtMost(barWidthPx)
                    if (playedWidth >= barWidthPx) {
                        drawRoundRect(
                            color = progressColor,
                            topLeft = Offset(barX, barY),
                            size = Size(barWidthPx, barHeight),
                            cornerRadius = CornerRadius(barRadiusPx, barRadiusPx)
                        )
                    } else {
                        clipRect(
                            left = barX,
                            top = barY,
                            right = barX + playedWidth,
                            bottom = barY + barHeight
                        ) {
                            drawRoundRect(
                                color = progressColor,
                                topLeft = Offset(barX, barY),
                                size = Size(barWidthPx, barHeight),
                                cornerRadius = CornerRadius(barRadiusPx, barRadiusPx)
                            )
                        }
                    }
                }
            }
        }
    }
}
