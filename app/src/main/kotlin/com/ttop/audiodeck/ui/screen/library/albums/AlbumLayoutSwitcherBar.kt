/*
 * Copyright (c) 2026 Side-B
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

package com.ttop.audiodeck.ui.screen.library.albums

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.component.compose.FLOATING_CHROME_BORDER_ALPHA
import com.ttop.audiodeck.ui.component.compose.FLOATING_CHROME_BORDER_WIDTH
import com.ttop.audiodeck.ui.component.compose.LibraryItemStyle
import kotlin.math.abs

enum class AlbumLayoutMode(val storageKey: String) {
    List("list"),
    Grid2("grid_2"),
    Grid3("grid_3"),
    Mosaic("mosaic");

    companion object {
        fun fromKey(key: String?): AlbumLayoutMode {
            return entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: List
        }
    }
}

@Immutable
data class AlbumLayoutSpec(
    val columns: Int,
    val itemStyle: LibraryItemStyle
)

object AlbumLayoutResolver {

    @Suppress("UNUSED_PARAMETER")
    fun resolve(
        mode: AlbumLayoutMode,
        isTablet: Boolean,
        isMasterDetailActive: Boolean,
        isLandscape: Boolean
    ): AlbumLayoutSpec {
        return when (mode) {
            AlbumLayoutMode.List -> AlbumLayoutSpec(
                columns = 1,
                itemStyle = LibraryItemStyle.ListRow
            )
            AlbumLayoutMode.Grid2 -> AlbumLayoutSpec(
                columns = 2,
                itemStyle = LibraryItemStyle.GridCard
            )
            AlbumLayoutMode.Grid3 -> AlbumLayoutSpec(
                columns = 3,
                itemStyle = LibraryItemStyle.GridNormal
            )
            AlbumLayoutMode.Mosaic -> AlbumLayoutSpec(
                columns = 3,
                itemStyle = LibraryItemStyle.GridMosaic
            )
        }
    }
}

@Composable
internal fun AlbumLayoutSwitcherBar(
    albumCount: Int,
    selectedMode: AlbumLayoutMode,
    primaryColor: Color,
    surfaceColor: Color,
    onModeSelected: (AlbumLayoutMode) -> Unit,
    modifier: Modifier = Modifier
) {
    LibraryLayoutSwitcherBar(
        countText = stringResource(R.string.album_layout_count, albumCount),
        selectedMode = selectedMode,
        primaryColor = primaryColor,
        surfaceColor = surfaceColor,
        onModeSelected = onModeSelected,
        modifier = modifier
    )
}

internal fun stepLayoutMode(
    current: AlbumLayoutMode,
    stepDelta: Int
): AlbumLayoutMode {
    val modes = AlbumLayoutMode.entries
    val currentIndex = modes.indexOf(current).coerceAtLeast(0)
    val nextIndex = (currentIndex + stepDelta).coerceIn(0, modes.lastIndex)
    return modes[nextIndex]
}

@Composable
internal fun LibraryLayoutSwitcherBar(
    countText: String,
    selectedMode: AlbumLayoutMode,
    primaryColor: Color,
    surfaceColor: Color,
    onModeSelected: (AlbumLayoutMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl

    val currentSelectedMode by rememberUpdatedState(selectedMode)
    val currentOnModeSelected by rememberUpdatedState(onModeSelected)

    val stepThresholdPx = with(density) { 36.dp.toPx() }
    val quickFlickThresholdPx = with(density) { 16.dp.toPx() }
    val maxNudgePx = with(density) { 6.dp.toPx() }
    var targetNudgePx by remember { mutableFloatStateOf(0f) }
    val animatedNudgePx by animateFloatAsState(
        targetValue = targetNudgePx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "layoutSwitcherSwipeNudge"
    )

    val containerBg = remember(surfaceColor, primaryColor) { lerp(surfaceColor, primaryColor, 0.08f) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerBg,
        border = BorderStroke(
            width = FLOATING_CHROME_BORDER_WIDTH,
            color = primaryColor.copy(alpha = FLOATING_CHROME_BORDER_ALPHA)
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .pointerInput(isRtl, stepThresholdPx, quickFlickThresholdPx) {
                var accumulatedDragPx = 0f
                var steppedDuringGesture = false
                var activeMode = currentSelectedMode

                fun applyStep(delta: Int) {
                    val next = stepLayoutMode(activeMode, delta)
                    if (next != activeMode) {
                        activeMode = next
                        steppedDuringGesture = true
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        currentOnModeSelected(next)
                    }
                }

                detectHorizontalDragGestures(
                    onDragStart = {
                        accumulatedDragPx = 0f
                        steppedDuringGesture = false
                        activeMode = currentSelectedMode
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val directionalDrag = if (isRtl) -dragAmount else dragAmount
                        accumulatedDragPx += directionalDrag
                        targetNudgePx = (accumulatedDragPx * 0.25f).coerceIn(-maxNudgePx, maxNudgePx)

                        while (accumulatedDragPx >= stepThresholdPx) {
                            accumulatedDragPx -= stepThresholdPx
                            applyStep(+1)
                        }
                        while (accumulatedDragPx <= -stepThresholdPx) {
                            accumulatedDragPx += stepThresholdPx
                            applyStep(-1)
                        }
                    },
                    onDragEnd = {
                        if (!steppedDuringGesture && abs(accumulatedDragPx) >= quickFlickThresholdPx) {
                            applyStep(if (accumulatedDragPx > 0f) +1 else -1)
                        }
                        accumulatedDragPx = 0f
                        targetNudgePx = 0f
                    },
                    onDragCancel = {
                        accumulatedDragPx = 0f
                        targetNudgePx = 0f
                    }
                )
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = countText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.graphicsLayer {
                    translationX = if (isRtl) -animatedNudgePx else animatedNudgePx
                }
            ) {
                AlbumLayoutMode.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) primaryColor else Color.Transparent,
                        animationSpec = tween(180),
                        label = "albumLayoutBg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) surfaceColor else primaryColor.copy(alpha = 0.74f),
                        animationSpec = tween(180),
                        label = "albumLayoutTint"
                    )
                    val labelRes = when (mode) {
                        AlbumLayoutMode.List -> R.string.album_layout_list
                        AlbumLayoutMode.Grid2 -> R.string.album_layout_grid_2
                        AlbumLayoutMode.Grid3 -> R.string.album_layout_grid_3
                        AlbumLayoutMode.Mosaic -> R.string.album_layout_mosaic
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = pillBg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onModeSelected(mode)
                                }
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            DensityGlyphIcon(
                                mode = mode,
                                color = iconTint,
                                modifier = Modifier.size(14.dp)
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(tween(150)) + expandHorizontally(tween(180)),
                                exit = fadeOut(tween(120)) + shrinkHorizontally(tween(150))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = surfaceColor,
                                        maxLines = 1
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

@Composable
private fun DensityGlyphIcon(
    mode: AlbumLayoutMode,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cr = CornerRadius(w * 0.14f, w * 0.14f)
        when (mode) {
            AlbumLayoutMode.List -> {
                val rowH = h * 0.22f
                val gap = h * 0.17f
                for (r in 0..2) {
                    val y = r * (rowH + gap)
                    drawRoundRect(color, Offset(0f, y), Size(rowH, rowH), cr)
                    drawRoundRect(color, Offset(rowH + w * 0.12f, y + rowH * 0.18f), Size(w - rowH - w * 0.12f, rowH * 0.64f), cr)
                }
            }
            AlbumLayoutMode.Grid2 -> {
                val cell = w * 0.43f
                val gap = w * 0.14f
                for (r in 0..1) {
                    for (c in 0..1) {
                        drawRoundRect(color, Offset(c * (cell + gap), r * (cell + gap)), Size(cell, cell), cr)
                    }
                }
            }
            AlbumLayoutMode.Grid3 -> {
                val cell = w * 0.26f
                val gap = w * 0.11f
                for (r in 0..2) {
                    for (c in 0..2) {
                        drawRoundRect(color, Offset(c * (cell + gap), r * (cell + gap)), Size(cell, cell), CornerRadius(w * 0.08f, w * 0.08f))
                    }
                }
            }
            AlbumLayoutMode.Mosaic -> {
                val gap = w * 0.09f
                val big = w * 0.56f
                val small = w - big - gap
                drawRoundRect(color, Offset(0f, 0f), Size(big, h), cr)
                drawRoundRect(color, Offset(big + gap, 0f), Size(small, (h - gap) / 2f), cr)
                drawRoundRect(color, Offset(big + gap, (h + gap) / 2f), Size(small, (h - gap) / 2f), cr)
            }
        }
    }
}
