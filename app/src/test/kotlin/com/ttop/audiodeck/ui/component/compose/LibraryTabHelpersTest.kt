package com.ttop.audiodeck.ui.component.compose

import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.ttop.audiodeck.core.model.GridViewType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTabHelpersTest {

    @Test
    fun `toDecadeLabel maps valid years to short decade strings and invalid to hash`() {
        assertEquals("'90s", toDecadeLabel(1999))
        assertEquals("'00s", toDecadeLabel(2004))
        assertEquals("'20s", toDecadeLabel(2026))
        assertEquals("#", toDecadeLabel(0))
        assertEquals("#", toDecadeLabel(-1))
        assertEquals("#", toDecadeLabel(1850))
    }

    @Test
    fun `computeAlphabetIndexItems builds sorted alphabetical and decade sections`() {
        val alphaItems = computeAlphabetIndexItems(
            rawLabels = listOf("Zebra", "apple", "1984", "Ambient", "", "Beta"),
            isYearIndexBar = false
        )
        assertEquals(listOf("#", "A", "B", "Z"), alphaItems)

        val yearItems = computeAlphabetIndexItems(
            rawLabels = listOf("2023", "1995", "Unknown", "2001", "1998", "2020"),
            isYearIndexBar = true
        )
        assertEquals(listOf("'90s", "'00s", "'20s", "#"), yearItems)
    }

    @Test
    fun `findFirstIndexForSection locates matching index for alpha and decade labels`() {
        val alphaLabels = listOf("100", "Alpha", "ambient", "Beta", "delta")
        assertEquals(0, findFirstIndexForSection(alphaLabels, "#", isYearIndexBar = false))
        assertEquals(1, findFirstIndexForSection(alphaLabels, "A", isYearIndexBar = false))
        assertEquals(3, findFirstIndexForSection(alphaLabels, "B", isYearIndexBar = false))
        assertEquals(4, findFirstIndexForSection(alphaLabels, "D", isYearIndexBar = false))
        assertEquals(-1, findFirstIndexForSection(alphaLabels, "Z", isYearIndexBar = false))

        val yearLabels = listOf("1989", "1992", "1997", "2014", "Unknown")
        assertEquals(0, findFirstIndexForSection(yearLabels, "'80s", isYearIndexBar = true))
        assertEquals(1, findFirstIndexForSection(yearLabels, "'90s", isYearIndexBar = true))
        assertEquals(3, findFirstIndexForSection(yearLabels, "'10s", isYearIndexBar = true))
        assertEquals(4, findFirstIndexForSection(yearLabels, "#", isYearIndexBar = true))
        assertEquals(-1, findFirstIndexForSection(yearLabels, "'20s", isYearIndexBar = true))
    }

    @Test
    fun `resolveIndexSectionLabel normalizes letters non-letters and years`() {
        assertEquals("M", resolveIndexSectionLabel("miles", isYearIndexBar = false))
        assertEquals("#", resolveIndexSectionLabel("42", isYearIndexBar = false))
        assertEquals("#", resolveIndexSectionLabel("", isYearIndexBar = false))
        assertEquals("'70s", resolveIndexSectionLabel("1975", isYearIndexBar = true))
        assertEquals("#", resolveIndexSectionLabel("N/A", isYearIndexBar = true))
    }

    @Test
    fun `grid size and mode resolution honors master detail and list clamping`() {
        assertEquals(3, resolveMaxGridSize(isMasterDetailActive = true, isLandscape = true, defaultMaxColumns = 6))
        assertEquals(2, resolveMaxGridSize(isMasterDetailActive = true, isLandscape = false, defaultMaxColumns = 6))
        assertEquals(6, resolveMaxGridSize(isMasterDetailActive = false, isLandscape = true, defaultMaxColumns = 6))
        assertEquals(2, resolveMaxGridSize(isMasterDetailActive = true, isLandscape = true, defaultMaxColumns = 4, masterDetailLandscapeMax = 2, masterDetailPortraitMax = 1))

        assertEquals(2, resolveEffectiveGridSize(savedGridSize = 5, maxGridSize = 2))
        assertEquals(1, resolveEffectiveGridSize(savedGridSize = 0, maxGridSize = 3))

        assertFalse(resolveIsGridMode(effectiveGridSize = 1, maxGridSizeForList = 1, isMasterDetailActive = false))
        assertTrue(resolveIsGridMode(effectiveGridSize = 2, maxGridSizeForList = 1, isMasterDetailActive = false))
        assertFalse(resolveIsGridMode(effectiveGridSize = 1, maxGridSizeForList = 2, isMasterDetailActive = true))
        assertTrue(resolveIsGridMode(effectiveGridSize = 2, maxGridSizeForList = 2, isMasterDetailActive = true))
        assertTrue(resolveIsGridMode(effectiveGridSize = 3, maxGridSizeForList = 3, isMasterDetailActive = true))
        assertFalse(resolveIsGridMode(effectiveGridSize = 2, maxGridSizeForList = 1, isMasterDetailActive = true, forceListMode = true))
    }

    @Test
    fun `shouldPlaceIndexBarAtScreenEnd only moves index bar on large master-detail screens`() {
        assertTrue(shouldPlaceIndexBarAtScreenEnd(isTablet = true, isMasterDetailActive = true))
        assertFalse(shouldPlaceIndexBarAtScreenEnd(isTablet = true, isMasterDetailActive = false))
        assertFalse(shouldPlaceIndexBarAtScreenEnd(isTablet = false, isMasterDetailActive = false))
        assertFalse(shouldPlaceIndexBarAtScreenEnd(isTablet = false, isMasterDetailActive = true))
    }

    @Test
    fun `shouldShowMasterDetailEmptyState shows prompt whenever key is missing or container is empty`() {
        assertTrue(shouldShowMasterDetailEmptyState(selectedDetailKey = null, hasAttachedDetailView = false))
        assertTrue(shouldShowMasterDetailEmptyState(selectedDetailKey = null, hasAttachedDetailView = true))
        assertTrue(shouldShowMasterDetailEmptyState(selectedDetailKey = "album_1", hasAttachedDetailView = false))
        assertFalse(shouldShowMasterDetailEmptyState(selectedDetailKey = "album_1", hasAttachedDetailView = true))
    }

    @Test
    fun `resolveLibraryItemStyle selects expected layout variant`() {
        assertEquals(LibraryItemStyle.ListRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.ColoredCard))
        assertEquals(LibraryItemStyle.ListRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.Normal))
        assertEquals(LibraryItemStyle.ListRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.Card))
        assertEquals(LibraryItemStyle.ListRow, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.List))
        assertEquals(LibraryItemStyle.GridNormal, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.Normal))
        assertEquals(LibraryItemStyle.GridCard, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.Card))
        assertEquals(LibraryItemStyle.GridColoredCard, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.ColoredCard))
        assertEquals(LibraryItemStyle.PlaylistGrid, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.Card, isPlaylistGrid = true))
        assertEquals(LibraryItemStyle.ListRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.Normal, isPlaylistGrid = true))
        assertEquals(LibraryItemStyle.FolderRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.Normal, isFolderLayout = true, isMasterDetailActive = false))
        assertEquals(LibraryItemStyle.FolderMasterDetailRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.Normal, isFolderLayout = true, isMasterDetailActive = true))
    }

    @Test
    fun `resolveEffectiveListColumns clamps list rows on phone and master detail`() {
        assertEquals(
            1,
            resolveEffectiveListColumns(
                gridColumns = 3,
                itemStyle = LibraryItemStyle.ListRow,
                maxGridSizeForList = 1,
                isMasterDetailActive = false
            )
        )
        assertEquals(
            2,
            resolveEffectiveListColumns(
                gridColumns = 4,
                itemStyle = LibraryItemStyle.ListRow,
                maxGridSizeForList = 2,
                isMasterDetailActive = false
            )
        )
        assertEquals(
            1,
            resolveEffectiveListColumns(
                gridColumns = 2,
                itemStyle = LibraryItemStyle.ListRow,
                maxGridSizeForList = 2,
                isMasterDetailActive = true
            )
        )
        assertEquals(
            3,
            resolveEffectiveListColumns(
                gridColumns = 3,
                itemStyle = LibraryItemStyle.GridCard,
                maxGridSizeForList = 1,
                isMasterDetailActive = true
            )
        )
    }

    @Test
    fun `computeAlphabetIndexBarMetrics scales down to fit all items on constrained heights and stays compact for few items`() {
        val tabletFull = computeAlphabetIndexBarMetrics(
            availableHeightDp = 550f,
            itemCount = 27,
            isTablet = true
        )
        assertEquals(550f, tabletFull.barHeightDp, 0.01f)
        val tabletSlot = tabletFull.barHeightDp / 27f
        assertTrue(tabletFull.normalFontDp <= tabletSlot)
        assertTrue(tabletFull.selectedFontDp <= tabletSlot)
        assertTrue(tabletFull.selectedFontDp >= tabletFull.normalFontDp)

        val tabletLandscape = computeAlphabetIndexBarMetrics(
            availableHeightDp = 420f,
            itemCount = 27,
            isTablet = true
        )
        assertEquals(420f, tabletLandscape.barHeightDp, 0.01f)
        assertTrue(tabletLandscape.selectedFontDp <= 420f / 27f)

        val tabletFew = computeAlphabetIndexBarMetrics(
            availableHeightDp = 620f,
            itemCount = 8,
            isTablet = true
        )
        assertEquals(192f, tabletFew.barHeightDp, 0.01f)
        assertEquals(16f, tabletFew.normalFontDp, 0.01f)
        assertEquals(19f, tabletFew.selectedFontDp, 0.01f)

        val phoneFew = computeAlphabetIndexBarMetrics(
            availableHeightDp = 620f,
            itemCount = 8,
            isTablet = false
        )
        assertEquals(176f, phoneFew.barHeightDp, 0.01f)
        assertEquals(14f, phoneFew.normalFontDp, 0.01f)
        assertEquals(17f, phoneFew.selectedFontDp, 0.01f)
    }

    @Test
    fun `resolveAlphabetIndexCapsuleAlignment anchors capsule to top on both phones and large devices`() {
        assertEquals(Alignment.TopCenter, resolveAlphabetIndexCapsuleAlignment())
    }

    @Test
    fun `computeAlphabetIndexFraction maps vertical touch positions smoothly across slots`() {
        assertEquals(0f, computeAlphabetIndexFraction(positionYPx = -10f, containerHeightPx = 400f, itemCount = 4), 0.001f)
        assertEquals(0f, computeAlphabetIndexFraction(positionYPx = 50f, containerHeightPx = 400f, itemCount = 4), 0.001f)
        assertEquals(0.5f, computeAlphabetIndexFraction(positionYPx = 100f, containerHeightPx = 400f, itemCount = 4), 0.001f)
        assertEquals(2f, computeAlphabetIndexFraction(positionYPx = 250f, containerHeightPx = 400f, itemCount = 4), 0.001f)
        assertEquals(3f, computeAlphabetIndexFraction(positionYPx = 450f, containerHeightPx = 400f, itemCount = 4), 0.001f)
        assertEquals(0f, computeAlphabetIndexFraction(positionYPx = 50f, containerHeightPx = 400f, itemCount = 1), 0.001f)
    }

    @Test
    fun `computeAlphabetIndicatorTopPx clamps pill within container bounds even when pill exceeds slot height`() {
        assertEquals(
            0,
            computeAlphabetIndicatorTopPx(
                indicatorIndex = 0f,
                slotHeightPx = 14f,
                pillHeightPx = 18f,
                containerHeightPx = 378f
            )
        )
        assertEquals(
            360,
            computeAlphabetIndicatorTopPx(
                indicatorIndex = 26f,
                slotHeightPx = 14f,
                pillHeightPx = 18f,
                containerHeightPx = 378f
            )
        )
        assertEquals(
            180,
            computeAlphabetIndicatorTopPx(
                indicatorIndex = 13f,
                slotHeightPx = 14f,
                pillHeightPx = 18f,
                containerHeightPx = 378f
            )
        )
    }

    @Test
    fun `computeOpticalGlyphCenterOffset shifts cap-height glyph to exact layout midpoint`() {
        // 40px tall layout (midpoint = 20px), baseline at 31px, cap glyph ink [-27..0]
        // Ink spans [4..31], visual center = 17.5px -> needs +2.5px downward shift
        assertEquals(
            2.5f,
            computeOpticalGlyphCenterOffset(
                layoutSizePx = 40f,
                glyphOriginPx = 31f,
                glyphBoundsStartPx = -27,
                glyphBoundsEndPx = 0
            ),
            0.01f
        )

        // Already optically centered ink returns 0
        assertEquals(
            0f,
            computeOpticalGlyphCenterOffset(
                layoutSizePx = 40f,
                glyphOriginPx = 34f,
                glyphBoundsStartPx = -28,
                glyphBoundsEndPx = 0
            ),
            0.01f
        )

        // Empty bounds or invalid size returns 0 safely
        assertEquals(
            0f,
            computeOpticalGlyphCenterOffset(
                layoutSizePx = 40f,
                glyphOriginPx = 31f,
                glyphBoundsStartPx = 0,
                glyphBoundsEndPx = 0
            ),
            0.01f
        )
    }

    @Test
    fun `resolveLibraryMenuOrbPlacement docks orb in active index lane or falls back cleanly`() {
        assertEquals(
            LibraryMenuOrbPlacement.InIndexLane,
            resolveLibraryMenuOrbPlacement(
                showIndexBar = true,
                placeIndexBarAtScreenEnd = false,
                selectedCount = 0
            )
        )
        assertEquals(
            LibraryMenuOrbPlacement.InScreenEndIndexLane,
            resolveLibraryMenuOrbPlacement(
                showIndexBar = true,
                placeIndexBarAtScreenEnd = true,
                selectedCount = 0
            )
        )
        assertEquals(
            LibraryMenuOrbPlacement.FloatingOverlay,
            resolveLibraryMenuOrbPlacement(
                showIndexBar = false,
                placeIndexBarAtScreenEnd = false,
                selectedCount = 0
            )
        )
        assertEquals(
            LibraryMenuOrbPlacement.FloatingOverlay,
            resolveLibraryMenuOrbPlacement(
                showIndexBar = false,
                placeIndexBarAtScreenEnd = true,
                selectedCount = 0
            )
        )
        assertEquals(
            LibraryMenuOrbPlacement.HiddenForSelection,
            resolveLibraryMenuOrbPlacement(
                showIndexBar = true,
                placeIndexBarAtScreenEnd = false,
                selectedCount = 2
            )
        )
        assertEquals(
            LibraryMenuOrbPlacement.HiddenForSelection,
            resolveLibraryMenuOrbPlacement(
                showIndexBar = false,
                placeIndexBarAtScreenEnd = false,
                selectedCount = 1
            )
        )
    }

    @Test
    fun `resolveLibraryIndexLane metrics and grid bottom clearance match phone and tablet geometry`() {
        assertEquals(30, resolveLibraryIndexLaneWidthDp(isTablet = false))
        assertEquals(36, resolveLibraryIndexLaneWidthDp(isTablet = true))
        assertEquals(6, resolveLibraryIndexLaneEndMarginDp(isTablet = false))
        assertEquals(8, resolveLibraryIndexLaneEndMarginDp(isTablet = true))
        assertEquals(10, resolveLibraryIndexLaneBottomMarginDp(isTablet = false))
        assertEquals(75, resolveLibraryIndexLaneBottomMarginDp(isTablet = true))
        assertEquals(80, resolveLibraryIndexLaneBottomMarginDp(isTablet = false, selectedCount = 2))
        assertEquals(80, resolveLibraryIndexLaneBottomMarginDp(isTablet = true, selectedCount = 1))

        assertEquals(
            16,
            resolveLibraryGridBottomExtraPaddingDp(
                placement = LibraryMenuOrbPlacement.InIndexLane,
                buttonsOnTop = false
            )
        )
        assertEquals(
            16,
            resolveLibraryGridBottomExtraPaddingDp(
                placement = LibraryMenuOrbPlacement.InScreenEndIndexLane,
                buttonsOnTop = false
            )
        )
        assertEquals(
            64,
            resolveLibraryGridBottomExtraPaddingDp(
                placement = LibraryMenuOrbPlacement.FloatingOverlay,
                buttonsOnTop = false
            )
        )
        assertEquals(
            16,
            resolveLibraryGridBottomExtraPaddingDp(
                placement = LibraryMenuOrbPlacement.FloatingOverlay,
                buttonsOnTop = true
            )
        )
        assertEquals(
            88,
            resolveLibraryGridBottomExtraPaddingDp(
                placement = LibraryMenuOrbPlacement.HiddenForSelection,
                buttonsOnTop = true
            )
        )
    }

    @Test
    fun `formatInlineMetadata joins non-blank metadata cleanly with bullet separator`() {
        assertEquals("Artist • 3:42", formatInlineMetadata("Artist", "3:42"))
        assertEquals("Artist", formatInlineMetadata("Artist", null))
        assertEquals("Artist", formatInlineMetadata("Artist", "   "))
        assertEquals("3:42", formatInlineMetadata("", "3:42"))
        assertEquals("", formatInlineMetadata(" ", null))
    }

    @Test
    fun `computeDockedAlphabetIndexBarHeightDp tightly wraps items on tall screens and clamps on short screens`() {
        // Tall tablet portrait: 27 items * 24dp + 12dp inner padding = 660dp (no extra blank space)
        assertEquals(
            660f,
            computeDockedAlphabetIndexBarHeightDp(
                availableLaneHeightDp = 1100f,
                menuCapSizeDp = 44f,
                itemCount = 27,
                isTablet = true
            ),
            0.01f
        )

        // Tall tablet with few items: 6 items * 24dp + 12dp inner padding = 156dp
        assertEquals(
            156f,
            computeDockedAlphabetIndexBarHeightDp(
                availableLaneHeightDp = 1100f,
                menuCapSizeDp = 44f,
                itemCount = 6,
                isTablet = true
            ),
            0.01f
        )

        // Constrained tablet landscape: clamps to available height minus menu cap (36) and divider (1)
        assertEquals(
            363f,
            computeDockedAlphabetIndexBarHeightDp(
                availableLaneHeightDp = 400f,
                menuCapSizeDp = 36f,
                itemCount = 27,
                isTablet = true
            ),
            0.01f
        )
    }

    @Test
    fun `resolveNavigationChromeContainerColor matches navigation bar blend`() {
        val surface = Color(0xFF101218)
        val primary = Color(0xFFD0E4FF)

        assertEquals(
            lerp(surface, primary, 0.11f),
            resolveNavigationChromeContainerColor(
                surfaceColor = surface,
                primaryColor = primary
            )
        )
    }

    @Test
    fun `computeAlphabetIndicatorGeometry rounds top bubble concentrically with capsule top cap`() {
        // Tablet dimensions at 1px/dp: barWidth=44, horizontalPad=4, innerWidth=36, capRadius=18,
        // verticalPad=6 -> capEdgeInsetDelta=2, slotHeight=24, basePillHeight=24, 27 items
        val topItem = computeAlphabetIndicatorGeometry(
            indicatorIndex = 0f,
            itemCount = 27,
            slotHeightPx = 24f,
            basePillHeightPx = 24f,
            containerHeightPx = 27 * 24f,
            innerWidthPx = 36f,
            concentricCapRadiusPx = 18f,
            capEdgeInsetDeltaPx = 2f,
            hasRoundedTopCap = true,
            hasRoundedBottomCap = false
        )
        assertEquals(-2, topItem.topPx)
        assertEquals(26f, topItem.heightPx, 0.01f)
        assertEquals(18f, topItem.topCornerRadiusPx, 0.01f)
        assertEquals(8f, topItem.bottomCornerRadiusPx, 0.01f)
        assertTrue(topItem.topCornerRadiusPx + topItem.bottomCornerRadiusPx <= topItem.heightPx + 0.01f)

        // Middle item keeps standard circular pill shape
        val midItem = computeAlphabetIndicatorGeometry(
            indicatorIndex = 5f,
            itemCount = 27,
            slotHeightPx = 24f,
            basePillHeightPx = 24f,
            containerHeightPx = 27 * 24f,
            innerWidthPx = 36f,
            concentricCapRadiusPx = 18f,
            capEdgeInsetDeltaPx = 2f,
            hasRoundedTopCap = true,
            hasRoundedBottomCap = false
        )
        assertEquals(120, midItem.topPx)
        assertEquals(24f, midItem.heightPx, 0.01f)
        assertEquals(12f, midItem.topCornerRadiusPx, 0.01f)
        assertEquals(12f, midItem.bottomCornerRadiusPx, 0.01f)

        // Bottom item stays standard when bottom is above the menu divider
        val bottomWithDivider = computeAlphabetIndicatorGeometry(
            indicatorIndex = 26f,
            itemCount = 27,
            slotHeightPx = 24f,
            basePillHeightPx = 24f,
            containerHeightPx = 27 * 24f,
            innerWidthPx = 36f,
            concentricCapRadiusPx = 18f,
            capEdgeInsetDeltaPx = 2f,
            hasRoundedTopCap = true,
            hasRoundedBottomCap = false
        )
        assertEquals(12f, bottomWithDivider.topCornerRadiusPx, 0.01f)
        assertEquals(12f, bottomWithDivider.bottomCornerRadiusPx, 0.01f)

        // Compact phone slot (14px height, 30px innerWidth, 15px capRadius) still preserves full 15px top cap
        val compactPhoneTop = computeAlphabetIndicatorGeometry(
            indicatorIndex = 0f,
            itemCount = 27,
            slotHeightPx = 14f,
            basePillHeightPx = 14f,
            containerHeightPx = 27 * 14f,
            innerWidthPx = 30f,
            concentricCapRadiusPx = 15f,
            capEdgeInsetDeltaPx = 2f,
            hasRoundedTopCap = true,
            hasRoundedBottomCap = false
        )
        assertEquals(-2, compactPhoneTop.topPx)
        assertEquals(15f, compactPhoneTop.topCornerRadiusPx, 0.01f)
        assertTrue(compactPhoneTop.heightPx >= compactPhoneTop.topCornerRadiusPx + compactPhoneTop.bottomCornerRadiusPx - 0.01f)
    }
}
