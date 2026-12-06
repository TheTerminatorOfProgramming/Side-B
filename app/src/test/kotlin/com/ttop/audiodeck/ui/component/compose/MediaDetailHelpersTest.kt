package com.ttop.audiodeck.ui.component.compose

import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaDetailHelpersTest {

    private fun song(
        trackNumber: Int = 3,
        year: Int = 2001,
        albumName: String = "Discovery",
        artistName: String = "Daft Punk"
    ) = Song(
        id = 1L,
        data = "/music/track.flac",
        title = "Digital Love",
        trackNumber = trackNumber,
        year = year,
        size = 2048L,
        duration = 298_000L,
        dateAdded = 1L,
        rawDateModified = 1L,
        albumId = 10L,
        albumName = albumName,
        artistId = 20L,
        artistName = artistName,
        albumArtistName = artistName,
        genreName = "Electronic"
    )

    @Test
    fun `shouldUseSplitTabletHeader only enables split layout on standalone tablets`() {
        assertTrue(shouldUseSplitTabletHeader(isTablet = true, isEmbeddedInMasterDetail = false))
        assertFalse(shouldUseSplitTabletHeader(isTablet = true, isEmbeddedInMasterDetail = true))
        assertFalse(shouldUseSplitTabletHeader(isTablet = false, isEmbeddedInMasterDetail = false))
        assertFalse(shouldUseSplitTabletHeader(isTablet = false, isEmbeddedInMasterDetail = true))
    }

    @Test
    fun `formatDetailTrackNumber strips disc prefix and falls back to dash`() {
        assertEquals("7", formatDetailTrackNumber(7))
        assertEquals("5", formatDetailTrackNumber(2005))
        assertEquals("-", formatDetailTrackNumber(0))
        assertEquals("-", formatDetailTrackNumber(-1))
    }

    @Test
    fun `formatDetailSongSubtitle formats metadata according to active SortKey`() {
        val track = song(trackNumber = 2004, year = 2001, albumName = "Discovery", artistName = "Daft Punk")

        assertEquals("4 • Discovery", formatDetailSongSubtitle(track, SortKey.Album, artistLabel = track.artistName))
        assertEquals("4 • Daft Punk", formatDetailSongSubtitle(track, SortKey.Track, artistLabel = track.artistName))
        assertEquals("2001 • Daft Punk", formatDetailSongSubtitle(track, SortKey.Year, artistLabel = track.artistName))
        assertEquals("Daft Punk", formatDetailSongSubtitle(track, SortKey.Name, artistLabel = track.artistName))

        val yearless = song(year = 0, artistName = "Daft Punk")
        assertEquals("Daft Punk", formatDetailSongSubtitle(yearless, SortKey.Year, artistLabel = yearless.artistName))
    }

    @Test
    fun `resolveArtistAlbumGridColumns respects embedded landscape and minimum span`() {
        assertEquals(
            2,
            resolveArtistAlbumGridColumns(
                isEmbeddedInMasterDetail = true,
                isLandscape = true,
                isHorizontalAlbums = false,
                defaultColumns = 3
            )
        )
        assertEquals(
            4,
            resolveArtistAlbumGridColumns(
                isEmbeddedInMasterDetail = false,
                isLandscape = true,
                isHorizontalAlbums = false,
                defaultColumns = 3
            )
        )
        assertEquals(
            3,
            resolveArtistAlbumGridColumns(
                isEmbeddedInMasterDetail = false,
                isLandscape = false,
                isHorizontalAlbums = false,
                defaultColumns = 3
            )
        )
        assertEquals(
            2,
            resolveArtistAlbumGridColumns(
                isEmbeddedInMasterDetail = false,
                isLandscape = false,
                isHorizontalAlbums = false,
                defaultColumns = 1
            )
        )
    }

    @Test
    fun `reorderListItem moves elements safely and ignores invalid indices`() {
        val original = listOf("A", "B", "C", "D")

        assertEquals(listOf("B", "C", "A", "D"), reorderListItem(original, fromIndex = 0, toIndex = 2))
        assertEquals(listOf("A", "D", "B", "C"), reorderListItem(original, fromIndex = 3, toIndex = 1))
        assertEquals(original, reorderListItem(original, fromIndex = 1, toIndex = 1))
        assertEquals(original, reorderListItem(original, fromIndex = -1, toIndex = 2))
        assertEquals(original, reorderListItem(original, fromIndex = 0, toIndex = 10))
    }

    @Test
    fun `cleanWikiText strips html tags decodes entities and collapses whitespace`() {
        val raw = "<p>Daft Punk &amp; friends<br/>Formed in 1993.</p><a href=\"https://last.fm\">Read &quot;more&quot;</a>"
        assertEquals("Daft Punk & friends\nFormed in 1993.\n\nRead \"more\"", cleanWikiText(raw))
        assertEquals("", cleanWikiText("   "))
    }
}
