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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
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
    amplitudes: FloatArray? = null,
    isWaveformReady: Boolean = true,
    loopStartFraction: Float? = null,
    loopEndFraction: Float? = null,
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
        if (isDragging) {
            isDragging = false
            currentOnStopTrackingTouch?.invoke()
        }
        seekProgress = null
    }

    // Automatically hand off from seekProgress to actual progress when player catches up
    LaunchedEffect(progress, seekProgress) {
        val sp = seekProgress
        if (sp != null && abs(progress - sp) < 0.03f) {
            seekProgress = null
        }
    }

    val view = LocalView.current
    val currentProgress = if (isDragging) dragProgress else (seekProgress ?: progress)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else 0f
        val density = LocalDensity.current
        val barWidthPx = with(density) { barWidth.toPx() }
        val barGapPx = with(density) { barGap.toPx() }
        val barRadiusPx = with(density) { barRadius.toPx() }
        val baselineHeightPx = with(density) { 2.5.dp.toPx() }
        val playheadWidthPx = with(density) { 2.5.dp.toPx() }
        val playheadHaloWidthPx = with(density) { 7.dp.toPx() }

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

        val waveformAlpha by animateFloatAsState(
            targetValue = if (isWaveformReady) 1f else 0f,
            animationSpec = tween(durationMillis = 140),
            label = "waveformRevealAlpha"
        )

        val playheadAlpha by animateFloatAsState(
            targetValue = if (isDragging) 1f else 0f,
            animationSpec = tween(durationMillis = 120),
            label = "waveformPlayheadAlpha"
        )

        val samples = remember(songId, targetBarCount, amplitudes, isWaveformReady) {
            if (!isWaveformReady) {
                emptyList()
            } else if (amplitudes != null && amplitudes.isNotEmpty()) {
                com.ttop.audiodeck.playback.WaveformExtractor
                    .resamplePeaks(amplitudes, targetBarCount)
                    .toList()
            } else {
                val random = Random(songId)
                List(targetBarCount) { random.nextFloat() * 0.8f + 0.2f }
            }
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
                        view.performHapticFeedback()
                        currentOnStartTrackingTouch?.invoke()

                        var completedNormally = false
                        try {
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
                            completedNormally = true
                            seekProgress = dragProgress
                            isDragging = false
                            view.performHapticFeedback()
                            currentOnSeek(dragProgress)
                            currentOnStopTrackingTouch?.invoke()
                        } finally {
                            if (!completedNormally) {
                                isDragging = false
                                seekProgress = null
                                currentOnStopTrackingTouch?.invoke()
                            }
                        }
                    }
                }
        ) {
            val width = size.width
            val height = size.height
            val progressX = width * currentProgress.coerceIn(0f, 1f)

            // Draw a subtle centered baseline while an uncached track's waveform is still decoding,
            // crossfading out smoothly as the real amplitude bars appear (no fake-bar flash).
            val baselineAlpha = (1f - waveformAlpha).coerceIn(0f, 1f)
            if (baselineAlpha > 0.01f && width > 0f) {
                val trackY = (height - baselineHeightPx) / 2f
                val corner = CornerRadius(baselineHeightPx / 2f, baselineHeightPx / 2f)
                drawRoundRect(
                    color = waveColor.copy(alpha = waveColor.alpha * 0.85f * baselineAlpha),
                    topLeft = Offset(0f, trackY),
                    size = Size(width, baselineHeightPx),
                    cornerRadius = corner
                )
                if (progressX > 0f) {
                    drawRoundRect(
                        color = progressColor.copy(alpha = 0.75f * baselineAlpha),
                        topLeft = Offset(0f, trackY),
                        size = Size(progressX.coerceAtMost(width), baselineHeightPx),
                        cornerRadius = corner
                    )
                }
            }

            val loopStart = loopStartFraction?.coerceIn(0f, 1f)
            val loopEnd = loopEndFraction?.coerceIn(0f, 1f)

            val totalBars = samples.size
            if (totalBars > 0 && waveformAlpha > 0.01f) {
                // Draw translucent A-B loop region behind the bars when active
                if (loopStart != null && loopEnd != null && loopEnd > loopStart) {
                    val startX = width * loopStart
                    val endX = width * loopEnd
                    drawRoundRect(
                        color = progressColor.copy(alpha = 0.16f * waveformAlpha),
                        topLeft = Offset(startX, 0f),
                        size = Size((endX - startX).coerceAtLeast(2f), height),
                        cornerRadius = CornerRadius(barRadiusPx * 2f, barRadiusPx * 2f)
                    )
                }

                val activeWaveColor = waveColor.copy(alpha = waveColor.alpha * waveformAlpha)
                val activeProgressColor = progressColor.copy(alpha = progressColor.alpha * waveformAlpha)
                val stepPx = barWidthPx + actualBarGapPx

                samples.forEachIndexed { index, amplitude ->
                    val barX = index * stepPx
                    if (barX > width) return@forEachIndexed

                    val baseBarHeight = (amplitude.coerceIn(0.05f, 1f) * height).coerceAtLeast(6f)
                    val isUnderFinger = isDragging && abs((barX + barWidthPx / 2f) - progressX) <= stepPx * 0.75f
                    val barHeight = if (isUnderFinger) {
                        (baseBarHeight * 1.15f).coerceAtMost(height)
                    } else {
                        baseBarHeight
                    }
                    val barY = (height - barHeight) / 2f

                    // 1. Draw unplayed background bar
                    drawRoundRect(
                        color = activeWaveColor,
                        topLeft = Offset(barX, barY),
                        size = Size(barWidthPx, barHeight),
                        cornerRadius = CornerRadius(barRadiusPx, barRadiusPx)
                    )

                    // 2. Draw played progress portion on top (smooth pixel-by-pixel clip)
                    if (progressX > barX) {
                        val playedWidth = (progressX - barX).coerceAtMost(barWidthPx)
                        if (playedWidth >= barWidthPx) {
                            drawRoundRect(
                                color = activeProgressColor,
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
                                    color = activeProgressColor,
                                    topLeft = Offset(barX, barY),
                                    size = Size(barWidthPx, barHeight),
                                    cornerRadius = CornerRadius(barRadiusPx, barRadiusPx)
                                )
                            }
                        }
                    }
                }
            }

            // Crisp playhead highlight while scrubbing for precise seek feedback
            if (playheadAlpha > 0.01f && width > 0f) {
                val playheadX = progressX.coerceIn(playheadWidthPx / 2f, width - playheadWidthPx / 2f)
                drawRoundRect(
                    color = progressColor.copy(alpha = 0.22f * playheadAlpha),
                    topLeft = Offset(playheadX - playheadHaloWidthPx / 2f, 0f),
                    size = Size(playheadHaloWidthPx, height),
                    cornerRadius = CornerRadius(playheadHaloWidthPx / 2f, playheadHaloWidthPx / 2f)
                )
                drawRoundRect(
                    color = progressColor.copy(alpha = playheadAlpha),
                    topLeft = Offset(playheadX - playheadWidthPx / 2f, 0f),
                    size = Size(playheadWidthPx, height),
                    cornerRadius = CornerRadius(playheadWidthPx / 2f, playheadWidthPx / 2f)
                )
            }

            // Draw crisp A and B loop markers on top of bars
            val markerWidth = with(density) { 2.dp.toPx() }
            val capRadius = with(density) { 3.dp.toPx() }
            val markerColor = progressColor.copy(alpha = progressColor.alpha * waveformAlpha)
            if (loopStart != null && waveformAlpha > 0.01f) {
                val startX = (width * loopStart).coerceIn(markerWidth / 2f, width - markerWidth / 2f)
                drawLine(
                    color = markerColor,
                    start = Offset(startX, capRadius),
                    end = Offset(startX, height - capRadius),
                    strokeWidth = markerWidth
                )
                drawCircle(
                    color = markerColor,
                    radius = capRadius,
                    center = Offset(startX, capRadius)
                )
            }
            if (loopEnd != null && waveformAlpha > 0.01f) {
                val endX = (width * loopEnd).coerceIn(markerWidth / 2f, width - markerWidth / 2f)
                drawLine(
                    color = markerColor,
                    start = Offset(endX, capRadius),
                    end = Offset(endX, height - capRadius),
                    strokeWidth = markerWidth
                )
                drawCircle(
                    color = markerColor,
                    radius = capRadius,
                    center = Offset(endX, height - capRadius)
                )
            }
        }
    }
}
