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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.random.Random

/**
 * A Jetpack Compose waveform seekbar component inspired by massoudss/WaveformSeekBar.
 * Displays audio amplitude bars with interactive tapping and dragging for seeking.
 */
@Composable
fun WaveformSeekBar(
    progress: Float, // 0f to 1f
    onProgressChange: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    songId: Long = 0L,
    progressColor: Color = Color.White,
    waveColor: Color = Color.White.copy(alpha = 0.4f),
    barWidth: Dp = 4.dp,
    barGap: Dp = 3.dp,
    barRadius: Dp = 2.dp,
    onStartTrackingTouch: (() -> Unit)? = null,
    onStopTrackingTouch: (() -> Unit)? = null
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var seekProgress by remember(songId) { mutableStateOf<Float?>(null) }

    val currentOnProgressChange by rememberUpdatedState(onProgressChange)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnStartTrackingTouch by rememberUpdatedState(onStartTrackingTouch)
    val currentOnStopTrackingTouch by rememberUpdatedState(onStopTrackingTouch)

    // Reset seek and drag state when active song changes
    LaunchedEffect(songId) {
        isDragging = false
        seekProgress = null
    }

    // Automatically hand off from seekProgress to actual progress when player catches up
    LaunchedEffect(progress, seekProgress) {
        val sp = seekProgress
        if (sp != null && abs(progress - sp) < 0.03f) {
            seekProgress = null
        }
    }

    val currentProgress = if (isDragging) dragProgress else (seekProgress ?: progress)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else 0f
        val density = LocalDensity.current
        val barWidthPx = with(density) { barWidth.toPx() }
        val barGapPx = with(density) { barGap.toPx() }
        val barRadiusPx = with(density) { barRadius.toPx() }

        val itemWidth = barWidthPx + barGapPx
        val targetBarCount = if (widthPx > 0f && itemWidth > 0f) {
            ((widthPx + barGapPx) / itemWidth).toInt().coerceIn(45, 500)
        } else {
            45
        }

        val actualBarGapPx = if (targetBarCount > 1) {
            ((widthPx - (targetBarCount * barWidthPx)) / (targetBarCount - 1)).coerceAtLeast(0f)
        } else {
            0f
        }

        val samples = remember(songId, targetBarCount) {
            val random = Random(songId)
            List(targetBarCount) { random.nextFloat() * 0.8f + 0.2f }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width = size.width.toFloat()
                        if (width <= 0f) return@awaitEachGesture

                        isDragging = true
                        seekProgress = null
                        currentOnStartTrackingTouch?.invoke()

                        val initialProgress = (down.position.x / width).coerceIn(0f, 1f)
                        dragProgress = initialProgress
                        currentOnProgressChange(initialProgress)

                        val pointerId = down.id

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null || !change.pressed) {
                                break
                            }

                            val currentWidth = size.width.toFloat()
                            if (currentWidth > 0f) {
                                val newProgress = (change.position.x / currentWidth).coerceIn(0f, 1f)
                                if (abs(newProgress - dragProgress) > 0.001f) {
                                    dragProgress = newProgress
                                    currentOnProgressChange(newProgress)
                                }
                                change.consume()
                            }
                        }

                        // On gesture completion (finger lift or tap), lock seekProgress and trigger seek
                        seekProgress = dragProgress
                        isDragging = false
                        currentOnSeek(dragProgress)
                        currentOnStopTrackingTouch?.invoke()
                    }
                }
        ) {
            val width = size.width
            val height = size.height
            val totalBars = samples.size
            if (totalBars == 0) return@Canvas

            val progressX = width * currentProgress.coerceIn(0f, 1f)

            samples.forEachIndexed { index, amplitude ->
                val barX = index * (barWidthPx + actualBarGapPx)
                if (barX > width) return@forEachIndexed

                val barHeight = (amplitude.coerceIn(0.05f, 1f) * height).coerceAtLeast(6f)
                val barY = (height - barHeight) / 2f

                // 1. Draw unplayed background bar
                drawRoundRect(
                    color = waveColor,
                    topLeft = Offset(barX, barY),
                    size = Size(barWidthPx, barHeight),
                    cornerRadius = CornerRadius(barRadiusPx, barRadiusPx)
                )

                // 2. Draw played progress portion on top (smooth pixel-by-pixel clip)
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
