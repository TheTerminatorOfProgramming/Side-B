package com.ttop.audiodeck.ui.screen.library.albums

import com.ttop.audiodeck.ui.component.compose.LibraryItemStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumLayoutResolverTest {

    @Test
    fun fromKey_resolvesAllKnownModesAndFallsBackToList() {
        assertEquals(AlbumLayoutMode.List, AlbumLayoutMode.fromKey("list"))
        assertEquals(AlbumLayoutMode.Grid2, AlbumLayoutMode.fromKey("grid_2"))
        assertEquals(AlbumLayoutMode.Grid3, AlbumLayoutMode.fromKey("GRID_3"))
        assertEquals(AlbumLayoutMode.Mosaic, AlbumLayoutMode.fromKey("mosaic"))
        assertEquals(AlbumLayoutMode.List, AlbumLayoutMode.fromKey("unknown"))
        assertEquals(AlbumLayoutMode.List, AlbumLayoutMode.fromKey(null))
    }

    @Test
    fun resolve_phonePortraitMapsExpectedColumnsAndStyles() {
        assertEquals(
            AlbumLayoutSpec(1, LibraryItemStyle.ListRow),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.List, isTablet = false, isMasterDetailActive = false, isLandscape = false)
        )
        assertEquals(
            AlbumLayoutSpec(2, LibraryItemStyle.GridCard),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.Grid2, isTablet = false, isMasterDetailActive = false, isLandscape = false)
        )
        assertEquals(
            AlbumLayoutSpec(3, LibraryItemStyle.GridNormal),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.Grid3, isTablet = false, isMasterDetailActive = false, isLandscape = false)
        )
        assertEquals(
            AlbumLayoutSpec(3, LibraryItemStyle.GridMosaic),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.Mosaic, isTablet = false, isMasterDetailActive = false, isLandscape = false)
        )
    }

    @Test
    fun resolve_largeDevicesKeepExactSelectedColumnCounts() {
        assertEquals(
            AlbumLayoutSpec(1, LibraryItemStyle.ListRow),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.List, isTablet = true, isMasterDetailActive = false, isLandscape = true)
        )
        assertEquals(
            AlbumLayoutSpec(2, LibraryItemStyle.GridCard),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.Grid2, isTablet = true, isMasterDetailActive = false, isLandscape = false)
        )
        assertEquals(
            AlbumLayoutSpec(3, LibraryItemStyle.GridNormal),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.Grid3, isTablet = true, isMasterDetailActive = false, isLandscape = false)
        )
        assertEquals(
            AlbumLayoutSpec(3, LibraryItemStyle.GridMosaic),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.Mosaic, isTablet = true, isMasterDetailActive = false, isLandscape = false)
        )
        assertEquals(
            AlbumLayoutSpec(3, LibraryItemStyle.GridMosaic),
            AlbumLayoutResolver.resolve(AlbumLayoutMode.Mosaic, isTablet = true, isMasterDetailActive = true, isLandscape = true)
        )
    }

    @Test
    fun stepLayoutMode_stepsForwardBackwardAndClampsAtBounds() {
        assertEquals(AlbumLayoutMode.Grid2, stepLayoutMode(AlbumLayoutMode.List, +1))
        assertEquals(AlbumLayoutMode.Grid3, stepLayoutMode(AlbumLayoutMode.Grid2, +1))
        assertEquals(AlbumLayoutMode.Mosaic, stepLayoutMode(AlbumLayoutMode.Grid3, +1))
        assertEquals(AlbumLayoutMode.Mosaic, stepLayoutMode(AlbumLayoutMode.Mosaic, +1))

        assertEquals(AlbumLayoutMode.Grid3, stepLayoutMode(AlbumLayoutMode.Mosaic, -1))
        assertEquals(AlbumLayoutMode.Grid2, stepLayoutMode(AlbumLayoutMode.Grid3, -1))
        assertEquals(AlbumLayoutMode.List, stepLayoutMode(AlbumLayoutMode.Grid2, -1))
        assertEquals(AlbumLayoutMode.List, stepLayoutMode(AlbumLayoutMode.List, -1))
    }
}
