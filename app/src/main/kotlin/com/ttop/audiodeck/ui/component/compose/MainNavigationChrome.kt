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

package com.ttop.audiodeck.ui.component.compose

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.ui.theme.LocalUiEffect
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Returns a Compose-compatible vector drawable resource for [CategoryInfo.Category].
 * Unlike [CategoryInfo.Category.iconRes] (which points to XML `<selector>` drawables for Views),
 * this resolves directly to vector assets for filled (selected) and outline (unselected) states.
 */
@DrawableRes
fun CategoryInfo.Category.composeIconRes(selected: Boolean): Int = when (this) {
    CategoryInfo.Category.Home -> R.drawable.ic_home_24dp
    CategoryInfo.Category.Songs -> R.drawable.ic_music_note_24dp
    CategoryInfo.Category.Artists -> if (selected) R.drawable.ic_artist_filled_24dp else R.drawable.ic_artist_24dp
    CategoryInfo.Category.Albums -> if (selected) R.drawable.ic_album_filled_24dp else R.drawable.ic_album_24dp
    CategoryInfo.Category.Playlists -> R.drawable.ic_queue_music_24dp
    CategoryInfo.Category.Genres -> if (selected) R.drawable.ic_radio_filled_24dp else R.drawable.ic_radio_24dp
    CategoryInfo.Category.Years -> if (selected) R.drawable.ic_event_filled_24dp else R.drawable.ic_event_24dp
    CategoryInfo.Category.Folders -> if (selected) R.drawable.ic_folder_filled_24dp else R.drawable.ic_folder_24dp
    CategoryInfo.Category.Search -> R.drawable.ic_search_24dp
    CategoryInfo.Category.Settings -> R.drawable.ic_settings_24dp
}

internal fun computeBottomNavLabelFontSizeSp(tabCount: Int): Int = if (tabCount > 5) 10 else 11

internal data class BottomNavSlotLayout(
    val activeLabelOnly: Boolean,
    val activeSlotWidthDp: Float,
    val inactiveSlotWidthDp: Float,
    val indicatorWidthDp: Float,
    val stepWidthDp: Float,
)

internal fun computeBottomNavSlotLayout(
    innerWidthDp: Float,
    innerHeightDp: Float,
    tabCount: Int,
    showLabels: Boolean,
): BottomNavSlotLayout {
    if (tabCount <= 0 || innerWidthDp <= 0f) {
        return BottomNavSlotLayout(
            activeLabelOnly = false,
            activeSlotWidthDp = 0f,
            inactiveSlotWidthDp = 0f,
            indicatorWidthDp = 0f,
            stepWidthDp = 0f,
        )
    }
    if (tabCount == 1) {
        val singleWidth = if (showLabels) {
            minOf(innerWidthDp, maxOf(innerHeightDp * 1.6f, 88f))
        } else {
            minOf(innerWidthDp, innerHeightDp)
        }
        return BottomNavSlotLayout(
            activeLabelOnly = false,
            activeSlotWidthDp = singleWidth,
            inactiveSlotWidthDp = singleWidth,
            indicatorWidthDp = singleWidth,
            stepWidthDp = 0f,
        )
    }
    if (!showLabels) {
        val circleWidth = minOf(innerWidthDp, innerHeightDp)
        val step = ((innerWidthDp - circleWidth) / (tabCount - 1)).coerceAtLeast(0f)
        val hitWidth = minOf(circleWidth, step).coerceAtLeast(1f)
        return BottomNavSlotLayout(
            activeLabelOnly = false,
            activeSlotWidthDp = hitWidth,
            inactiveSlotWidthDp = hitWidth,
            indicatorWidthDp = circleWidth,
            stepWidthDp = step,
        )
    }

    val uniformSlotWidth = innerWidthDp / tabCount
    val minAllLabelsSlotWidth = 58f
    if (uniformSlotWidth >= minAllLabelsSlotWidth) {
        return BottomNavSlotLayout(
            activeLabelOnly = false,
            activeSlotWidthDp = uniformSlotWidth,
            inactiveSlotWidthDp = uniformSlotWidth,
            indicatorWidthDp = uniformSlotWidth,
            stepWidthDp = uniformSlotWidth,
        )
    }

    // Dense bar on compact phones (e.g. 6-7 tabs): keep unselected tabs icon-only and give
    // the active/highlighted tab a spacious stadium capsule so labels never crowd or truncate.
    val desiredActiveWidth = (uniformSlotWidth * 1.65f).coerceIn(76f, 96f)
    val minInactiveWidth = 38f
    val maxActiveAllowed = (innerWidthDp - (tabCount - 1) * minInactiveWidth).coerceAtLeast(uniformSlotWidth)
    val activeWidth = minOf(desiredActiveWidth, maxActiveAllowed)
    val inactiveWidth = ((innerWidthDp - activeWidth) / (tabCount - 1)).coerceAtLeast(1f)
    return BottomNavSlotLayout(
        activeLabelOnly = true,
        activeSlotWidthDp = activeWidth,
        inactiveSlotWidthDp = inactiveWidth,
        indicatorWidthDp = activeWidth,
        stepWidthDp = inactiveWidth,
    )
}

internal fun shouldShowNavigationLabel(
    hideLabels: Boolean,
    isRailExpanded: Boolean = false,
): Boolean = isRailExpanded || !hideLabels

internal fun computeNavBarExpandAlpha(expandProgress: Float): Float {
    return (1f - (expandProgress.coerceIn(0f, 1f) / 0.35f)).coerceIn(0f, 1f)
}

internal fun computeNavBarExpandTranslationFraction(expandProgress: Float): Float {
    return (expandProgress.coerceIn(0f, 1f) / 0.45f).coerceIn(0f, 1f)
}

internal fun computeSwipeTabFraction(
    positionPx: Float,
    containerSizePx: Float,
    tabCount: Int,
    reverseDirection: Boolean = false,
    itemSizePx: Float = if (tabCount > 0) containerSizePx / tabCount else 0f,
): Float {
    if (tabCount <= 1 || containerSizePx <= 0f) return 0f
    val directedPos = if (reverseDirection) containerSizePx - positionPx else positionPx
    val spanPx = containerSizePx - itemSizePx
    if (spanPx <= 0f) return 0f
    return (((directedPos - itemSizePx / 2f) / spanPx) * (tabCount - 1))
        .coerceIn(0f, (tabCount - 1).toFloat())
}

internal fun resolveSwipeTargetTabIndex(
    touchStartIndex: Int,
    currentFraction: Float,
    totalDragDeltaPx: Float,
    flickThresholdPx: Float,
    tabCount: Int,
    reverseDirection: Boolean = false,
    allowFlickFallback: Boolean = true,
): Int {
    if (tabCount <= 0) return -1
    val lastIndex = tabCount - 1
    val hoveredIndex = currentFraction.roundToInt().coerceIn(0, lastIndex)
    if (hoveredIndex != touchStartIndex || !allowFlickFallback) {
        return hoveredIndex
    }
    val directedDelta = if (reverseDirection) -totalDragDeltaPx else totalDragDeltaPx
    return when {
        directedDelta >= flickThresholdPx -> (touchStartIndex + 1).coerceIn(0, lastIndex)
        directedDelta <= -flickThresholdPx -> (touchStartIndex - 1).coerceIn(0, lastIndex)
        else -> hoveredIndex
    }
}

internal val FLOATING_CHROME_BORDER_WIDTH = 2.dp
internal const val FLOATING_CHROME_BORDER_ALPHA = 0.42f

internal fun resolveNavigationChromeContainerColor(
    surfaceColor: Color,
    primaryColor: Color,
    uiEffectEnabled: Boolean
): Color = lerp(surfaceColor, primaryColor, if (uiEffectEnabled) 0.08f else 0.11f)

/**
 * Floating capsule bottom navigation bar for compact (phone) layouts.
 * Floats above the system navigation bar, supports both tapping and horizontal swiping/scrubbing
 * across tabs with a sliding selection pill, and smoothly slides away as the player expands
 * or when navigating into sub-destinations.
 */
@Composable
fun FloatingBottomNavigationBar(
    tabs: List<CategoryInfo.Category>,
    selectedDestinationId: Int,
    visible: Boolean,
    expandProgress: Float,
    surfaceColor: Color,
    primaryColor: Color,
    onSelectTab: (CategoryInfo.Category) -> Unit,
    onReselectTab: (CategoryInfo.Category) -> Unit,
    modifier: Modifier = Modifier,
    hideLabels: Boolean = false,
    onBarHeightChangedPx: (Int) -> Unit = {}
) {
    if (tabs.isEmpty()) return

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val uiEffect = LocalUiEffect.current

    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val horizInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val leftInsetDp = with(density) { horizInsets.getLeft(density, layoutDirection).toDp() }
    val rightInsetDp = with(density) { horizInsets.getRight(density, layoutDirection).toDp() }
    val startInsetDp = if (isRtl) rightInsetDp else leftInsetDp
    val endInsetDp = if (isRtl) leftInsetDp else rightInsetDp

    val barHeight = dimensionResource(R.dimen.floating_nav_bar_height)
    val bottomMargin = dimensionResource(R.dimen.floating_chrome_margin_bottom)

    val visibilityProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "floatingNavVisibility"
    )

    val expandAlpha = computeNavBarExpandAlpha(expandProgress)
    val expandSlideFraction = computeNavBarExpandTranslationFraction(expandProgress)
    val combinedAlpha = (visibilityProgress * expandAlpha).coerceIn(0f, 1f)

    if ((combinedAlpha <= 0.005f) && !visible) return

    val slideDistancePx = with(density) { (barHeight + bottomMargin + navBarBottomDp + 24.dp).toPx() }
    val hiddenSlidePx = (1f - visibilityProgress) * slideDistancePx
    val expandSlidePx = expandSlideFraction * slideDistancePx * 0.85f
    val totalTranslationY = hiddenSlidePx + expandSlidePx

    val barInnerPadding = if (shouldShowNavigationLabel(hideLabels = hideLabels)) 6.dp else 8.dp
    val containerBase = resolveNavigationChromeContainerColor(
        surfaceColor = surfaceColor,
        primaryColor = primaryColor,
        uiEffectEnabled = uiEffect.isEnabled
    )
    val showLabel = shouldShowNavigationLabel(hideLabels = hideLabels)
    val labelFontSizeSp = computeBottomNavLabelFontSizeSp(tabs.size)
    val tabIconSize = when {
        !showLabel && tabs.size > 5 -> 24.dp
        !showLabel -> 26.dp
        else -> 22.dp
    }

    val selectedIndex = tabs.indexOfFirst { it.id == selectedDestinationId }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.coerceAtLeast(0).toFloat()) }
    var dragStartIndex by remember { mutableIntStateOf(0) }
    var lastHapticIndex by remember { mutableIntStateOf(-1) }
    var lastDispatchedTabId by remember { mutableIntStateOf(-1) }
    var hasSwitchedTabDuringDrag by remember { mutableStateOf(false) }
    var totalDragDeltaPx by remember { mutableFloatStateOf(0f) }

    val currentTabs by rememberUpdatedState(tabs)
    val currentSelectedId by rememberUpdatedState(selectedDestinationId)
    val currentCombinedAlpha by rememberUpdatedState(combinedAlpha)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val flickThresholdPx = with(density) { 24.dp.toPx() }

    val highlightedIndex = if (isDragging) {
        dragFraction.roundToInt().coerceIn(0, tabs.lastIndex)
    } else {
        selectedIndex
    }
    val showIndicator = isDragging || selectedIndex >= 0
    val targetIndicatorIndex = if (isDragging) {
        dragFraction.coerceIn(0f, tabs.lastIndex.toFloat())
    } else {
        selectedIndex.coerceAtLeast(0).toFloat()
    }
    val animatedIndicatorIndex by animateFloatAsState(
        targetValue = targetIndicatorIndex,
        animationSpec = if (isDragging) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessHigh
            )
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "bottomNavIndicatorIndex"
    )
    val indicatorScale by animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bottomNavIndicatorScale"
    )
    val indicatorColor by animateColorAsState(
        targetValue = primaryColor.copy(alpha = if (isDragging) 0.22f else 0.16f),
        animationSpec = tween(160),
        label = "bottomNavIndicatorColor"
    )

    val outerHorizontalMargin = if (showLabel) 10.dp else 12.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = totalTranslationY
                alpha = combinedAlpha
            }
            .padding(
                start = startInsetDp + outerHorizontalMargin,
                end = endInsetDp + outerHorizontalMargin,
                bottom = navBarBottomDp + bottomMargin
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val innerWidth = (maxWidth - barInnerPadding * 2).coerceAtLeast(0.dp)
        val innerHeight = (barHeight - barInnerPadding * 2).coerceIn(0.dp, innerWidth)
        val effectiveBarHeight = innerHeight + barInnerPadding * 2
        val barCornerRadius = effectiveBarHeight / 2

        val slotLayout = remember(innerWidth, innerHeight, tabs.size, showLabel) {
            computeBottomNavSlotLayout(
                innerWidthDp = innerWidth.value,
                innerHeightDp = innerHeight.value,
                tabCount = tabs.size,
                showLabels = showLabel,
            )
        }
        val indicatorWidth = slotLayout.indicatorWidthDp.dp
        val indicatorWidthPx = with(density) { indicatorWidth.toPx() }
        val currentIndicatorWidthPx by rememberUpdatedState(indicatorWidthPx)
        val stepXPx = with(density) { slotLayout.stepWidthDp.dp.toPx() }
        val hitWidth = slotLayout.inactiveSlotWidthDp.dp
        val hitOffsetDeltaXPx = with(density) { ((indicatorWidth - hitWidth) / 2).toPx() }
        val singleOffsetXPx = if (tabs.size == 1) {
            with(density) { ((innerWidth - indicatorWidth) / 2).toPx() }
        } else {
            0f
        }
        val effectiveLabelFontSizeSp = if (slotLayout.activeLabelOnly) 11 else labelFontSizeSp
        val labelLineHeightSp = (effectiveLabelFontSizeSp + 2).sp
        val labelStyle = MaterialTheme.typography.labelSmall.copy(
            fontSize = effectiveLabelFontSizeSp.sp,
            lineHeight = labelLineHeightSp,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            )
        )

        UiEffectSurface(
            shape = CircleShape,
            baseColor = containerBase,
            accentColor = primaryColor,
            defaultBorder = BorderStroke(
                FLOATING_CHROME_BORDER_WIDTH,
                primaryColor.copy(alpha = FLOATING_CHROME_BORDER_ALPHA)
            ),
            cornerRadiusHintDp = barCornerRadius,
            isFloatingChrome = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(effectiveBarHeight)
                .onSizeChanged { onBarHeightChangedPx(it.height) }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(barInnerPadding)
                    .pointerInput(tabs.size, isRtl) {
                        if (tabs.size <= 1) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (currentCombinedAlpha <= 0.5f) return@detectHorizontalDragGestures
                                val activeTabs = currentTabs
                                val count = activeTabs.size
                                val startFrac = computeSwipeTabFraction(
                                    positionPx = offset.x,
                                    containerSizePx = size.width.toFloat(),
                                    tabCount = count,
                                    reverseDirection = isRtl,
                                    itemSizePx = currentIndicatorWidthPx
                                )
                                val startIdx = startFrac.roundToInt().coerceIn(0, count - 1)
                                isDragging = true
                                dragFraction = startFrac
                                dragStartIndex = startIdx
                                lastHapticIndex = startIdx
                                lastDispatchedTabId = currentSelectedId
                                hasSwitchedTabDuringDrag = false
                                totalDragDeltaPx = 0f
                                val startCategory = activeTabs[startIdx]
                                if (startCategory.id != lastDispatchedTabId) {
                                    lastDispatchedTabId = startCategory.id
                                    hasSwitchedTabDuringDrag = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelectTab(startCategory)
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                lastHapticIndex = -1
                                lastDispatchedTabId = -1
                                hasSwitchedTabDuringDrag = false
                                totalDragDeltaPx = 0f
                            },
                            onDragEnd = {
                                if (!isDragging) return@detectHorizontalDragGestures
                                val activeTabs = currentTabs
                                val targetIdx = resolveSwipeTargetTabIndex(
                                    touchStartIndex = dragStartIndex,
                                    currentFraction = dragFraction,
                                    totalDragDeltaPx = totalDragDeltaPx,
                                    flickThresholdPx = flickThresholdPx,
                                    tabCount = activeTabs.size,
                                    reverseDirection = isRtl,
                                    allowFlickFallback = !hasSwitchedTabDuringDrag
                                )
                                val previousHapticIdx = lastHapticIndex
                                val previousDispatchedId = lastDispatchedTabId
                                isDragging = false
                                lastHapticIndex = -1
                                lastDispatchedTabId = -1
                                hasSwitchedTabDuringDrag = false
                                totalDragDeltaPx = 0f
                                if (targetIdx in activeTabs.indices) {
                                    val targetCategory = activeTabs[targetIdx]
                                    if (targetCategory.id != previousDispatchedId &&
                                        targetCategory.id != currentSelectedId
                                    ) {
                                        if (targetIdx != previousHapticIdx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        currentOnSelectTab(targetCategory)
                                    }
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (!isDragging) return@detectHorizontalDragGestures
                                change.consume()
                                totalDragDeltaPx += dragAmount
                                val activeTabs = currentTabs
                                val count = activeTabs.size
                                val frac = computeSwipeTabFraction(
                                    positionPx = change.position.x,
                                    containerSizePx = size.width.toFloat(),
                                    tabCount = count,
                                    reverseDirection = isRtl,
                                    itemSizePx = currentIndicatorWidthPx
                                )
                                dragFraction = frac
                                val hoveredIdx = frac.roundToInt().coerceIn(0, count - 1)
                                if (hoveredIdx != lastHapticIndex) {
                                    lastHapticIndex = hoveredIdx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val hoveredCategory = activeTabs[hoveredIdx]
                                    if (hoveredCategory.id != lastDispatchedTabId) {
                                        lastDispatchedTabId = hoveredCategory.id
                                        hasSwitchedTabDuringDrag = true
                                        currentOnSelectTab(hoveredCategory)
                                    }
                                }
                            }
                        )
                    }
            ) {
                if (showIndicator) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset {
                                IntOffset(
                                    (singleOffsetXPx + stepXPx * animatedIndicatorIndex).roundToInt(),
                                    0
                                )
                            }
                            .width(indicatorWidth)
                            .height(innerHeight)
                            .graphicsLayer {
                                scaleX = indicatorScale
                                scaleY = indicatorScale
                            }
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                }

                if (showLabel && tabs.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, category ->
                            val isSelected = category.id == selectedDestinationId
                            val isHighlighted = index == highlightedIndex
                            val itemInteraction = remember(category) { MutableInteractionSource() }

                            val contentTint by animateColorAsState(
                                targetValue = if (isHighlighted) {
                                    primaryColor
                                } else {
                                    primaryColor.copy(alpha = 0.58f)
                                },
                                animationSpec = tween(180),
                                label = "tabTint"
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (isHighlighted) 1.06f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tabIconScale"
                            )

                            val slotWeight = if (slotLayout.activeLabelOnly) {
                                val proximity = (1f - abs(animatedIndicatorIndex - index)).coerceIn(0f, 1f)
                                (slotLayout.inactiveSlotWidthDp +
                                    (slotLayout.activeSlotWidthDp - slotLayout.inactiveSlotWidthDp) * proximity)
                                    .coerceAtLeast(1f)
                            } else {
                                1f
                            }
                            val showTabLabel = !slotLayout.activeLabelOnly || isHighlighted
                            val labelAlpha by animateFloatAsState(
                                targetValue = if (showTabLabel) 1f else 0f,
                                animationSpec = tween(durationMillis = 150),
                                label = "tabLabelAlpha"
                            )

                            val onClick: () -> Unit = {
                                if (combinedAlpha > 0.5f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isSelected) {
                                        onReselectTab(category)
                                    } else {
                                        onSelectTab(category)
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(slotWeight)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .semantics { selected = isSelected }
                                    .clickable(
                                        interactionSource = itemInteraction,
                                        indication = null,
                                        role = Role.Tab,
                                        enabled = combinedAlpha > 0.5f,
                                        onClick = onClick
                                    )
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(category.composeIconRes(isHighlighted)),
                                        contentDescription = stringResource(category.titleRes),
                                        tint = contentTint,
                                        modifier = Modifier
                                            .size(tabIconSize)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                    if (showTabLabel) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(category.titleRes),
                                            style = labelStyle,
                                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                            color = contentTint.copy(alpha = contentTint.alpha * labelAlpha),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    tabs.forEachIndexed { index, category ->
                        val isSelected = category.id == selectedDestinationId
                        val isHighlighted = index == highlightedIndex
                        val itemInteraction = remember(category) { MutableInteractionSource() }

                        val contentTint by animateColorAsState(
                            targetValue = if (isHighlighted) {
                                primaryColor
                            } else {
                                primaryColor.copy(alpha = 0.58f)
                            },
                            animationSpec = tween(180),
                            label = "tabTint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isHighlighted) 1.06f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "tabIconScale"
                        )

                        val onClick: () -> Unit = {
                            if (combinedAlpha > 0.5f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isSelected) {
                                    onReselectTab(category)
                                } else {
                                    onSelectTab(category)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset {
                                    IntOffset(
                                        (singleOffsetXPx + stepXPx * index + hitOffsetDeltaXPx).roundToInt(),
                                        0
                                    )
                                }
                                .width(hitWidth)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .semantics { selected = isSelected }
                                .clickable(
                                    interactionSource = itemInteraction,
                                    indication = null,
                                    role = Role.Tab,
                                    enabled = combinedAlpha > 0.5f,
                                    onClick = onClick
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(category.composeIconRes(isHighlighted)),
                                    contentDescription = stringResource(category.titleRes),
                                    tint = contentTint,
                                    modifier = Modifier
                                        .size(tabIconSize)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                if (showLabel) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(category.titleRes),
                                        style = labelStyle,
                                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                        color = contentTint,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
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
 * Floating Compose Navigation Rail for tablet / large-screen layouts (`sw600dp`+).
 * Renders as an elevated rounded floating capsule matching [FloatingBottomNavigationBar],
 * supports horizontal swipe gestures to expand/collapse and vertical swipe/scrub gestures
 * (as well as tapping) to switch tabs with a sliding selection pill,
 * respects [LocalUiEffect], and reports its live lane width
 * so the floating mini player stays centered in the content pane.
 */
@Composable
fun SideBNavigationRail(
    tabs: List<CategoryInfo.Category>,
    selectedDestinationId: Int,
    visible: Boolean,
    expanded: Boolean,
    surfaceColor: Color,
    primaryColor: Color,
    onToggleExpanded: (Boolean) -> Unit,
    onSelectTab: (CategoryInfo.Category) -> Unit,
    onReselectTab: (CategoryInfo.Category) -> Unit,
    onWidthChangedPx: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hideLabels: Boolean = true
) {
    if (!visible || tabs.isEmpty()) {
        Box(
            modifier = modifier
                .width(0.dp)
                .fillMaxHeight()
                .onSizeChanged { onWidthChangedPx(0) }
        )
        return
    }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val haptic = LocalHapticFeedback.current
    val uiEffect = LocalUiEffect.current

    val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val horizInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val startInsetDp = with(density) {
        if (layoutDirection == LayoutDirection.Rtl) {
            horizInsets.getRight(density, layoutDirection).toDp()
        } else {
            horizInsets.getLeft(density, layoutDirection).toDp()
        }
    }

    val showCollapsedLabel = shouldShowNavigationLabel(
        hideLabels = hideLabels,
        isRailExpanded = false
    )
    val railInnerPadding = 8.dp
    val collapsedItemWidth = if (showCollapsedLabel) 60.dp else 52.dp
    val collapsedWidth = collapsedItemWidth + railInnerPadding * 2
    val railIconSize = if (showCollapsedLabel) 22.dp else 24.dp
    val expandedLabelStartPadding = (collapsedItemWidth + railIconSize) / 2 + 12.dp

    val targetWidth by animateDpAsState(
        targetValue = if (expanded) 196.dp else collapsedWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "navRailWidth"
    )
    val itemHeight by animateDpAsState(
        targetValue = collapsedItemWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "navRailItemHeight"
    )
    val expandedLabelAlpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (expanded) 180 else 100,
            delayMillis = if (expanded) 40 else 0
        ),
        label = "navRailExpandedLabelAlpha"
    )
    val collapsedLabelAlpha by animateFloatAsState(
        targetValue = if (!expanded && showCollapsedLabel) 1f else 0f,
        animationSpec = tween(durationMillis = if (expanded) 90 else 160),
        label = "navRailCollapsedLabelAlpha"
    )
    val itemSpacing = 12.dp

    val collapsedCircleDiameter = minOf(collapsedItemWidth, itemHeight)
    val railCornerRadius = (collapsedCircleDiameter / 2) + railInnerPadding
    val pillShape = RoundedCornerShape(railCornerRadius)
    val itemShape = CircleShape
    val railBase = resolveNavigationChromeContainerColor(
        surfaceColor = surfaceColor,
        primaryColor = primaryColor,
        uiEffectEnabled = uiEffect.isEnabled
    )

    val scrollState = rememberScrollState()
    val canScrollVertically by remember { derivedStateOf { scrollState.maxValue > 0 } }

    val selectedIndex = tabs.indexOfFirst { it.id == selectedDestinationId }
    var isVerticalDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.coerceAtLeast(0).toFloat()) }
    var dragStartIndex by remember { mutableIntStateOf(0) }
    var lastHapticIndex by remember { mutableIntStateOf(-1) }
    var lastDispatchedTabId by remember { mutableIntStateOf(-1) }
    var hasSwitchedTabDuringDrag by remember { mutableStateOf(false) }
    var totalVerticalDragPx by remember { mutableFloatStateOf(0f) }

    val currentTabs by rememberUpdatedState(tabs)
    val currentSelectedId by rememberUpdatedState(selectedDestinationId)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val flickThresholdPx = with(density) { 24.dp.toPx() }

    val highlightedIndex = if (isVerticalDragging) {
        dragFraction.roundToInt().coerceIn(0, tabs.lastIndex)
    } else {
        selectedIndex
    }
    val showIndicator = isVerticalDragging || selectedIndex >= 0
    val targetIndicatorIndex = if (isVerticalDragging) {
        dragFraction.coerceIn(0f, tabs.lastIndex.toFloat())
    } else {
        selectedIndex.coerceAtLeast(0).toFloat()
    }
    val animatedIndicatorIndex by animateFloatAsState(
        targetValue = targetIndicatorIndex,
        animationSpec = if (isVerticalDragging) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessHigh
            )
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "navRailIndicatorIndex"
    )
    val indicatorScale by animateFloatAsState(
        targetValue = if (isVerticalDragging) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "navRailIndicatorScale"
    )
    val indicatorColor by animateColorAsState(
        targetValue = primaryColor.copy(alpha = if (isVerticalDragging) 0.22f else 0.16f),
        animationSpec = tween(160),
        label = "navRailIndicatorColor"
    )

    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    val dragDirectionSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(surfaceColor)
            .onSizeChanged { onWidthChangedPx(it.width) }
            .pointerInput(expanded, dragDirectionSign) {
                detectHorizontalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onDragEnd = {
                        val directedDrag = accumulatedDrag * dragDirectionSign
                        if (directedDrag > 48f && !expanded) {
                            onToggleExpanded(true)
                        } else if (directedDrag < -48f && expanded) {
                            onToggleExpanded(false)
                        }
                        accumulatedDrag = 0f
                    },
                    onDragCancel = { accumulatedDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                    }
                )
            }
            .padding(
                start = startInsetDp + 16.dp,
                end = 0.dp,
                top = statusBarTopDp + 12.dp,
                bottom = navBarBottomDp + 12.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        UiEffectSurface(
            shape = pillShape,
            baseColor = railBase,
            accentColor = primaryColor,
            defaultBorder = BorderStroke(
                FLOATING_CHROME_BORDER_WIDTH,
                primaryColor.copy(alpha = FLOATING_CHROME_BORDER_ALPHA)
            ),
            cornerRadiusHintDp = railCornerRadius,
            isFloatingChrome = true,
            modifier = Modifier.width(targetWidth)
        ) {
            val currentItemHeightPx by rememberUpdatedState(with(density) { itemHeight.toPx() })

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(railInnerPadding)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(tabs.size, canScrollVertically) {
                            if (tabs.size <= 1 || canScrollVertically) return@pointerInput
                            detectVerticalDragGestures(
                                onDragStart = { offset ->
                                    val activeTabs = currentTabs
                                    val count = activeTabs.size
                                    val startFrac = computeSwipeTabFraction(
                                        positionPx = offset.y,
                                        containerSizePx = size.height.toFloat(),
                                        tabCount = count,
                                        itemSizePx = currentItemHeightPx
                                    )
                                    val startIdx = startFrac.roundToInt().coerceIn(0, count - 1)
                                    isVerticalDragging = true
                                    dragFraction = startFrac
                                    dragStartIndex = startIdx
                                    lastHapticIndex = startIdx
                                    lastDispatchedTabId = currentSelectedId
                                    hasSwitchedTabDuringDrag = false
                                    totalVerticalDragPx = 0f
                                    val startCategory = activeTabs[startIdx]
                                    if (startCategory.id != lastDispatchedTabId) {
                                        lastDispatchedTabId = startCategory.id
                                        hasSwitchedTabDuringDrag = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnSelectTab(startCategory)
                                    }
                                },
                                onDragCancel = {
                                    isVerticalDragging = false
                                    lastHapticIndex = -1
                                    lastDispatchedTabId = -1
                                    hasSwitchedTabDuringDrag = false
                                    totalVerticalDragPx = 0f
                                },
                                onDragEnd = {
                                    if (!isVerticalDragging) return@detectVerticalDragGestures
                                    val activeTabs = currentTabs
                                    val targetIdx = resolveSwipeTargetTabIndex(
                                        touchStartIndex = dragStartIndex,
                                        currentFraction = dragFraction,
                                        totalDragDeltaPx = totalVerticalDragPx,
                                        flickThresholdPx = flickThresholdPx,
                                        tabCount = activeTabs.size,
                                        allowFlickFallback = !hasSwitchedTabDuringDrag
                                    )
                                    val previousHapticIdx = lastHapticIndex
                                    val previousDispatchedId = lastDispatchedTabId
                                    isVerticalDragging = false
                                    lastHapticIndex = -1
                                    lastDispatchedTabId = -1
                                    hasSwitchedTabDuringDrag = false
                                    totalVerticalDragPx = 0f
                                    if (targetIdx in activeTabs.indices) {
                                        val targetCategory = activeTabs[targetIdx]
                                        if (targetCategory.id != previousDispatchedId &&
                                            targetCategory.id != currentSelectedId
                                        ) {
                                            if (targetIdx != previousHapticIdx) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            currentOnSelectTab(targetCategory)
                                        }
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (!isVerticalDragging) return@detectVerticalDragGestures
                                    change.consume()
                                    totalVerticalDragPx += dragAmount
                                    val activeTabs = currentTabs
                                    val count = activeTabs.size
                                    val frac = computeSwipeTabFraction(
                                        positionPx = change.position.y,
                                        containerSizePx = size.height.toFloat(),
                                        tabCount = count,
                                        itemSizePx = currentItemHeightPx
                                    )
                                    dragFraction = frac
                                    val hoveredIdx = frac.roundToInt().coerceIn(0, count - 1)
                                    if (hoveredIdx != lastHapticIndex) {
                                        lastHapticIndex = hoveredIdx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val hoveredCategory = activeTabs[hoveredIdx]
                                        if (hoveredCategory.id != lastDispatchedTabId) {
                                            lastDispatchedTabId = hoveredCategory.id
                                            hasSwitchedTabDuringDrag = true
                                            currentOnSelectTab(hoveredCategory)
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    val stepHeightPx = with(density) { (itemHeight.roundToPx() + itemSpacing.roundToPx()).toFloat() }
                    val innerWidth = (targetWidth - railInnerPadding * 2).coerceAtLeast(collapsedCircleDiameter)
                    val expandFraction = ((targetWidth - collapsedWidth) / (196.dp - collapsedWidth))
                        .coerceIn(0f, 1f)
                    val indicatorWidth =
                        collapsedCircleDiameter + (innerWidth - collapsedCircleDiameter) * expandFraction
                    val collapsedStartOffset = (collapsedItemWidth - collapsedCircleDiameter) / 2
                    val indicatorOffsetXPx =
                        with(density) { (collapsedStartOffset * (1f - expandFraction)).toPx() }
                    val indicatorOffsetYPx =
                        with(density) { ((itemHeight - collapsedCircleDiameter) / 2).toPx() }

                    if (showIndicator) {
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        indicatorOffsetXPx.roundToInt(),
                                        (stepHeightPx * animatedIndicatorIndex + indicatorOffsetYPx).roundToInt()
                                    )
                                }
                                .width(indicatorWidth)
                                .height(collapsedCircleDiameter)
                                .graphicsLayer {
                                    scaleX = indicatorScale
                                    scaleY = indicatorScale
                                }
                                .clip(CircleShape)
                                .background(indicatorColor)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        tabs.forEachIndexed { index, category ->
                            val isSelected = category.id == selectedDestinationId
                            val isHighlighted = index == highlightedIndex
                            val itemInteraction = remember(category) { MutableInteractionSource() }

                            val tint by animateColorAsState(
                                targetValue = if (isHighlighted) {
                                    primaryColor
                                } else {
                                    primaryColor.copy(alpha = 0.62f)
                                },
                                animationSpec = tween(180),
                                label = "railTint"
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (isHighlighted) 1.06f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "railIconScale"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight)
                                    .clip(itemShape)
                                    .semantics { selected = isSelected }
                                    .clickable(
                                        interactionSource = itemInteraction,
                                        indication = null,
                                        role = Role.Tab
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isSelected) {
                                            onReselectTab(category)
                                        } else {
                                            onSelectTab(category)
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                val collapseFraction = (1f - expandFraction).coerceIn(0f, 1f)
                                Column(
                                    modifier = Modifier
                                        .width(collapsedItemWidth)
                                        .fillMaxHeight()
                                        .padding(horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(category.composeIconRes(isHighlighted)),
                                        contentDescription = stringResource(category.titleRes),
                                        tint = tint,
                                        modifier = Modifier
                                            .size(railIconSize)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                    if (showCollapsedLabel && collapseFraction > 0.01f) {
                                        Text(
                                            text = stringResource(category.titleRes),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp
                                            ),
                                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                            color = tint,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .layout { measurable, constraints ->
                                                    val placeable = measurable.measure(constraints)
                                                    val topGapPx = 2.dp.roundToPx()
                                                    val fullHeight = placeable.height + topGapPx
                                                    val scaledHeight = (fullHeight * collapseFraction).roundToInt()
                                                    layout(placeable.width, scaledHeight) {
                                                        placeable.placeRelative(
                                                            0,
                                                            (topGapPx * collapseFraction).roundToInt()
                                                        )
                                                    }
                                                }
                                                .graphicsLayer { alpha = collapsedLabelAlpha }
                                        )
                                    }
                                }

                                if (expandedLabelAlpha > 0.01f) {
                                    Text(
                                        text = stringResource(category.titleRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                        color = tint,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(start = expandedLabelStartPadding, end = 16.dp)
                                            .graphicsLayer { alpha = expandedLabelAlpha }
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
