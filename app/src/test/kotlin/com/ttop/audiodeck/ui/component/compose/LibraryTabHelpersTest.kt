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
        assertTrue(resolveIsGridMode(effectiveGridSize = 1, maxGridSizeForList = 2, isMasterDetailActive = true))
        assertFalse(resolveIsGridMode(effectiveGridSize = 2, maxGridSizeForList = 1, isMasterDetailActive = true, forceListMode = true))
    }

    @Test
    fun `resolveLibraryItemStyle selects expected layout variant`() {
        assertEquals(LibraryItemStyle.ListRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.ColoredCard))
        assertEquals(LibraryItemStyle.GridNormal, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.Normal))
        assertEquals(LibraryItemStyle.GridCard, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.Card))
        assertEquals(LibraryItemStyle.GridColoredCard, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.ColoredCard))
        assertEquals(LibraryItemStyle.PlaylistGrid, resolveLibraryItemStyle(isGridMode = true, viewType = GridViewType.Card, isPlaylistGrid = true))
        assertEquals(LibraryItemStyle.FolderRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.Normal, isFolderLayout = true, isMasterDetailActive = false))
        assertEquals(LibraryItemStyle.FolderMasterDetailRow, resolveLibraryItemStyle(isGridMode = false, viewType = GridViewType.Normal, isFolderLayout = true, isMasterDetailActive = true))
    }
}
