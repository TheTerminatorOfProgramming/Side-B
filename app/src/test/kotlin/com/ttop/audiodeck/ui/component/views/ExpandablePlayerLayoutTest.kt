package com.ttop.audiodeck.ui.component.views

import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.ui.component.compose.composeIconRes
import com.ttop.audiodeck.ui.component.compose.computeBottomNavLabelFontSizeSp
import com.ttop.audiodeck.ui.component.compose.computeBottomNavSlotLayout
import com.ttop.audiodeck.ui.component.compose.computeNavBarExpandAlpha
import com.ttop.audiodeck.ui.component.compose.computeNavBarExpandTranslationFraction
import com.ttop.audiodeck.ui.component.compose.computeSwipeTabFraction
import com.ttop.audiodeck.ui.component.compose.resolveSwipeTargetTabIndex
import com.ttop.audiodeck.ui.component.compose.shouldShowNavigationLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandablePlayerLayoutTest {

    @Test
    fun resolveExpandTarget_upwardFlingAlwaysExpands() {
        assertTrue(
            resolveExpandTarget(
                progress = 0.05f,
                velocityYPxPerSec = -900f,
                flingThresholdPxPerSec = 500f,
                startedExpanded = false,
            )
        )
        assertTrue(
            resolveExpandTarget(
                progress = 0.1f,
                velocityYPxPerSec = -600f,
                flingThresholdPxPerSec = 500f,
                startedExpanded = true,
            )
        )
    }

    @Test
    fun resolveExpandTarget_downwardFlingAlwaysCollapses() {
        assertFalse(
            resolveExpandTarget(
                progress = 0.95f,
                velocityYPxPerSec = 900f,
                flingThresholdPxPerSec = 500f,
                startedExpanded = true,
            )
        )
        assertFalse(
            resolveExpandTarget(
                progress = 0.8f,
                velocityYPxPerSec = 600f,
                flingThresholdPxPerSec = 500f,
                startedExpanded = false,
            )
        )
    }

    @Test
    fun resolveExpandTarget_slowDragUsesDirectionalThreshold() {
        assertFalse(
            resolveExpandTarget(
                progress = 0.25f,
                velocityYPxPerSec = 0f,
                flingThresholdPxPerSec = 500f,
                startedExpanded = false,
            )
        )
        assertTrue(
            resolveExpandTarget(
                progress = 0.30f,
                velocityYPxPerSec = 0f,
                flingThresholdPxPerSec = 500f,
                startedExpanded = false,
            )
        )
        assertTrue(
            resolveExpandTarget(
                progress = 0.75f,
                velocityYPxPerSec = 0f,
                flingThresholdPxPerSec = 500f,
                startedExpanded = true,
            )
        )
        assertFalse(
            resolveExpandTarget(
                progress = 0.70f,
                velocityYPxPerSec = 0f,
                flingThresholdPxPerSec = 500f,
                startedExpanded = true,
            )
        )
    }

    @Test
    fun computeFloatingMiniPlayerRect_phoneAppliesMarginsAndBottomOffset() {
        val rect = computeFloatingMiniPlayerRect(
            parentWidth = 1080,
            parentHeight = 2400,
            isTablet = false,
            leftInsetPx = 0,
            rightInsetPx = 0,
            bottomOffsetPx = 240f,
            miniPlayerHeightPx = 192f,
            phoneHorizontalMarginPx = 36f,
            tabletHorizontalPaddingPx = 72f,
            tabletMaxWidthPx = 1680f,
        )

        assertEquals(36f, rect.left, 0.01f)
        assertEquals(1044f, rect.right, 0.01f)
        assertEquals(2160f, rect.bottom, 0.01f)
        assertEquals(1968f, rect.top, 0.01f)
    }

    @Test
    fun computeFloatingMiniPlayerRect_tabletCentersOnScreenAndRespectsMaxWidth() {
        val rect = computeFloatingMiniPlayerRect(
            parentWidth = 2000,
            parentHeight = 1400,
            isTablet = true,
            leftInsetPx = 0,
            rightInsetPx = 0,
            bottomOffsetPx = 40f,
            miniPlayerHeightPx = 140f,
            phoneHorizontalMarginPx = 24f,
            tabletHorizontalPaddingPx = 48f,
            tabletMaxWidthPx = 1000f,
        )

        // Centered across full screen [0, 2000] with width 1000 -> [500, 1500]
        assertEquals(500f, rect.left, 0.01f)
        assertEquals(1500f, rect.right, 0.01f)
        assertEquals(1360f, rect.bottom, 0.01f)
        assertEquals(1220f, rect.top, 0.01f)
    }

    @Test
    fun navigationChromeHelpers_behaveDeterministically() {
        assertEquals(11, computeBottomNavLabelFontSizeSp(3))
        assertEquals(11, computeBottomNavLabelFontSizeSp(5))
        assertEquals(10, computeBottomNavLabelFontSizeSp(6))
        assertEquals(10, computeBottomNavLabelFontSizeSp(7))

        assertEquals(1f, computeNavBarExpandAlpha(0f), 0.001f)
        assertEquals(0f, computeNavBarExpandAlpha(0.35f), 0.001f)
        assertEquals(0f, computeNavBarExpandAlpha(1f), 0.001f)

        assertEquals(0f, computeNavBarExpandTranslationFraction(0f), 0.001f)
        assertEquals(1f, computeNavBarExpandTranslationFraction(0.45f), 0.001f)
        assertEquals(1f, computeNavBarExpandTranslationFraction(1f), 0.001f)

        assertTrue(shouldShowNavigationLabel(hideLabels = false, isRailExpanded = false))
        assertFalse(shouldShowNavigationLabel(hideLabels = true, isRailExpanded = false))
        assertTrue(shouldShowNavigationLabel(hideLabels = false, isRailExpanded = true))
        assertTrue(shouldShowNavigationLabel(hideLabels = true, isRailExpanded = true))

        CategoryInfo.Category.entries.forEach { category ->
            assertNotEquals(0, category.composeIconRes(selected = true))
            assertNotEquals(0, category.composeIconRes(selected = false))
        }
    }

    @Test
    fun computeBottomNavSlotLayout_adaptsIndicatorAndDensityForLabels() {
        // Icon-only mode keeps a circular indicator matching the inner height.
        val iconOnly = computeBottomNavSlotLayout(
            innerWidthDp = 352f,
            innerHeightDp = 56f,
            tabCount = 5,
            showLabels = false,
        )
        assertFalse(iconOnly.activeLabelOnly)
        assertEquals(56f, iconOnly.indicatorWidthDp, 0.01f)
        assertEquals((352f - 56f) / 4f, iconOnly.stepWidthDp, 0.01f)

        // Spacious labeled bar (5 tabs on standard phone) gives uniform full-slot stadium pills.
        val spaciousLabeled = computeBottomNavSlotLayout(
            innerWidthDp = 358f,
            innerHeightDp = 60f,
            tabCount = 5,
            showLabels = true,
        )
        assertFalse(spaciousLabeled.activeLabelOnly)
        assertEquals(358f / 5f, spaciousLabeled.indicatorWidthDp, 0.01f)
        assertEquals(358f / 5f, spaciousLabeled.activeSlotWidthDp, 0.01f)
        assertEquals(358f / 5f, spaciousLabeled.inactiveSlotWidthDp, 0.01f)
        assertEquals(358f / 5f, spaciousLabeled.stepWidthDp, 0.01f)

        // Dense labeled bar (7 tabs on compact phone) switches to active-label expanding pill
        // while keeping total slot width exact and step aligned with inactive slots.
        val denseLabeled = computeBottomNavSlotLayout(
            innerWidthDp = 328f,
            innerHeightDp = 60f,
            tabCount = 7,
            showLabels = true,
        )
        assertTrue(denseLabeled.activeLabelOnly)
        assertTrue(denseLabeled.activeSlotWidthDp >= 76f)
        assertEquals(denseLabeled.activeSlotWidthDp, denseLabeled.indicatorWidthDp, 0.01f)
        assertEquals(denseLabeled.inactiveSlotWidthDp, denseLabeled.stepWidthDp, 0.01f)
        assertEquals(
            328f,
            denseLabeled.activeSlotWidthDp + 6 * denseLabeled.inactiveSlotWidthDp,
            0.01f,
        )
    }

    @Test
    fun nestedScrollConsumption_letsExpandedChildrenScrollBeforeCollapsing() {
        // Expanded & not dragging: pre-scroll must NOT steal downward finger drag (dy < 0)
        // so inner scrollables like Lyrics can scroll up first.
        assertFalse(
            shouldConsumeNestedPreScroll(
                expandProgress = 1f,
                dy = -24,
                isNestedDragging = false,
                isMiniPlayerShown = true
            )
        )
        assertFalse(
            shouldConsumeNestedPreScroll(
                expandProgress = 1f,
                dy = 24,
                isNestedDragging = false,
                isMiniPlayerShown = true
            )
        )

        // Expanded & child reached top (unconsumed downward drag): post-scroll collapses panel.
        assertTrue(
            shouldConsumeNestedPostScroll(
                expandProgress = 1f,
                dyUnconsumed = -24,
                isNestedDragging = false,
                isMiniPlayerShown = true
            )
        )
        // Expanded & child reached bottom (unconsumed upward drag): does NOT collapse panel.
        assertFalse(
            shouldConsumeNestedPostScroll(
                expandProgress = 1f,
                dyUnconsumed = 24,
                isNestedDragging = false,
                isMiniPlayerShown = true
            )
        )

        // Once dragging the panel, pre-scroll consumes both directions smoothly.
        assertTrue(
            shouldConsumeNestedPreScroll(
                expandProgress = 0.8f,
                dy = -24,
                isNestedDragging = true,
                isMiniPlayerShown = true
            )
        )
        assertTrue(
            shouldConsumeNestedPreScroll(
                expandProgress = 0.8f,
                dy = 24,
                isNestedDragging = true,
                isMiniPlayerShown = true
            )
        )

        // Collapsed mini player: upward drag (dy > 0) expands immediately.
        assertTrue(
            shouldConsumeNestedPreScroll(
                expandProgress = 0f,
                dy = 24,
                isNestedDragging = false,
                isMiniPlayerShown = true
            )
        )
        assertFalse(
            shouldConsumeNestedPreScroll(
                expandProgress = 0f,
                dy = -24,
                isNestedDragging = false,
                isMiniPlayerShown = true
            )
        )
    }

    @Test
    fun navigationSwipeHelpers_mapPositionsFlicksAndRtlCorrectly() {
        // 5 tabs across 500px -> centers at 50, 150, 250, 350, 450
        assertEquals(0f, computeSwipeTabFraction(50f, 500f, 5), 0.001f)
        assertEquals(2f, computeSwipeTabFraction(250f, 500f, 5), 0.001f)
        assertEquals(4f, computeSwipeTabFraction(450f, 500f, 5), 0.001f)
        // Clamps out-of-bounds positions
        assertEquals(0f, computeSwipeTabFraction(-100f, 500f, 5), 0.001f)
        assertEquals(4f, computeSwipeTabFraction(700f, 500f, 5), 0.001f)
        // RTL reverses mapping
        assertEquals(4f, computeSwipeTabFraction(50f, 500f, 5, reverseDirection = true), 0.001f)
        assertEquals(0f, computeSwipeTabFraction(450f, 500f, 5, reverseDirection = true), 0.001f)

        // Direct scrub onto another tab
        assertEquals(
            3,
            resolveSwipeTargetTabIndex(
                touchStartIndex = 0,
                currentFraction = 3.1f,
                totalDragDeltaPx = 300f,
                flickThresholdPx = 72f,
                tabCount = 5
            )
        )
        // Short flick right within the same tab steps forward by 1
        assertEquals(
            3,
            resolveSwipeTargetTabIndex(
                touchStartIndex = 2,
                currentFraction = 2.2f,
                totalDragDeltaPx = 80f,
                flickThresholdPx = 72f,
                tabCount = 5
            )
        )
        // Short flick left within the same tab steps back by 1
        assertEquals(
            1,
            resolveSwipeTargetTabIndex(
                touchStartIndex = 2,
                currentFraction = 1.8f,
                totalDragDeltaPx = -80f,
                flickThresholdPx = 72f,
                tabCount = 5
            )
        )
        // RTL flick left advances to next tab
        assertEquals(
            3,
            resolveSwipeTargetTabIndex(
                touchStartIndex = 2,
                currentFraction = 2.2f,
                totalDragDeltaPx = -80f,
                flickThresholdPx = 72f,
                tabCount = 5,
                reverseDirection = true
            )
        )
        // Scrubbing away and back to start tab stays on start tab
        assertEquals(
            2,
            resolveSwipeTargetTabIndex(
                touchStartIndex = 2,
                currentFraction = 2.05f,
                totalDragDeltaPx = 5f,
                flickThresholdPx = 72f,
                tabCount = 5
            )
        )
        // After already switching tabs live during a drag, returning to the start tab does not
        // falsely trigger flick fallback even if net drag delta exceeds the flick threshold.
        assertEquals(
            2,
            resolveSwipeTargetTabIndex(
                touchStartIndex = 2,
                currentFraction = 2.35f,
                totalDragDeltaPx = 90f,
                flickThresholdPx = 72f,
                tabCount = 5,
                allowFlickFallback = false
            )
        )
    }
}
