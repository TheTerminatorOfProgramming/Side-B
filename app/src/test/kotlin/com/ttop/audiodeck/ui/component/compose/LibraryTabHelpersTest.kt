package com.ttop.audiodeck.ui.component.compose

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
        assertEquals(18f, tabletFew.normalFontDp, 0.01f)
        assertEquals(22f, tabletFew.selectedFontDp, 0.01f)

        val phoneFew = computeAlphabetIndexBarMetrics(
            availableHeightDp = 620f,
            itemCount = 8,
            isTablet = false
        )
        assertEquals(176f, phoneFew.barHeightDp, 0.01f)
        assertEquals(16f, phoneFew.normalFontDp, 0.01f)
        assertEquals(20f, phoneFew.selectedFontDp, 0.01f)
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
}
