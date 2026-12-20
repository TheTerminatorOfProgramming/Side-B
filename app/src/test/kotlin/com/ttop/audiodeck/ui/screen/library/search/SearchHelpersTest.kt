package com.ttop.audiodeck.ui.screen.library.search

import com.ttop.audiodeck.data.local.room.PlaylistEntity
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.search.SearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHelpersTest {

    private fun song(id: Long, title: String) = Song(
        id = id,
        data = "/music/$id.flac",
        title = title,
        trackNumber = 1,
        year = 2024,
        size = 1024L,
        duration = 180_000L,
        dateAdded = 1L,
        rawDateModified = 1L,
        albumId = 10L,
        albumName = "Discovery",
        artistId = 20L,
        artistName = "Daft Punk",
        albumArtistName = "Daft Punk",
        genreName = "Electronic"
    )

    private fun album(id: Long) = Album(
        id = id,
        artistName = "Daft Punk",
        albumArtistName = "Daft Punk",
        year = 2001,
        firstSongIndex = 0,
        songs = listOf(song(1L, "One More Time"))
    )

    private fun artist(id: Long, name: String) = Artist(
        id = id,
        albums = listOf(album(10L)),
        filterSingles = false,
        customName = name
    )

    @Test
    fun `formatSearchResultsForBottomUp places each section header after its items for reverseLayout`() {
        val songA = song(1L, "Aerodynamic")
        val songB = song(2L, "Digital Love")
        val albumA = album(10L)

        val formatted = formatSearchResultsForBottomUp(
            listOf("Songs", songA, songB, "Albums", albumA)
        )

        assertEquals(
            listOf(
                SearchListEntry.SongEntry(songA),
                SearchListEntry.SongEntry(songB),
                SearchListEntry.SectionHeader("Songs"),
                SearchListEntry.AlbumEntry(albumA),
                SearchListEntry.SectionHeader("Albums")
            ),
            formatted
        )
    }

    @Test
    fun `formatSearchResultsForBottomUp handles empty and headerless lists`() {
        assertTrue(formatSearchResultsForBottomUp(emptyList()).isEmpty())

        val songA = song(1L, "Harder Better")
        assertEquals(
            listOf(SearchListEntry.SongEntry(songA)),
            formatSearchResultsForBottomUp(listOf(songA))
        )
    }

    @Test
    fun `buildSearchDisplayEntries shows recents with header when query is blank and no filter`() {
        val entries = buildSearchDisplayEntries(
            query = "   ",
            hasActiveSearchFilter = false,
            results = listOf(song(1L, "Ignored")),
            recentSearches = listOf("Daft Punk", "Ambient")
        )

        assertEquals(
            listOf(
                SearchListEntry.RecentEntry("Daft Punk"),
                SearchListEntry.RecentEntry("Ambient"),
                SearchListEntry.RecentHeader
            ),
            entries
        )
    }

    @Test
    fun `buildSearchDisplayEntries suppresses recents when search filter is active`() {
        val entries = buildSearchDisplayEntries(
            query = "",
            hasActiveSearchFilter = true,
            results = emptyList(),
            recentSearches = listOf("Daft Punk")
        )

        assertTrue(entries.isEmpty())
    }

    @Test
    fun `findHighlightRanges matches exact phrase case-insensitively and multiple occurrences`() {
        val ranges = findHighlightRanges("One More Time - one more mix", "ONE MORE")
        assertEquals(listOf(0..7, 16..23), ranges)
    }

    @Test
    fun `findHighlightRanges falls back to multi-word tokens ignoring single-char tokens`() {
        val ranges = findHighlightRanges("Daft Punk - Discovery", "a discovery daft")
        assertEquals(listOf(12..20, 0..3), ranges)
    }

    @Test
    fun `findNextSelectableSearchIndex skips section and recent headers in both directions`() {
        val entries = listOf(
            SearchListEntry.RecentEntry("First"),
            SearchListEntry.RecentHeader,
            SearchListEntry.SongEntry(song(1L, "Track")),
            SearchListEntry.SectionHeader("Songs")
        )

        assertEquals(0, findNextSelectableSearchIndex(entries, fromIndex = -1, direction = +1))
        assertEquals(2, findNextSelectableSearchIndex(entries, fromIndex = 0, direction = +1))
        assertEquals(-1, findNextSelectableSearchIndex(entries, fromIndex = 2, direction = +1))

        assertEquals(0, findNextSelectableSearchIndex(entries, fromIndex = 2, direction = -1))
        assertEquals(-1, findNextSelectableSearchIndex(entries, fromIndex = 0, direction = -1))
        assertEquals(-1, findNextSelectableSearchIndex(entries, fromIndex = -1, direction = -1))
    }

    @Test
    fun `computeSearchTwoPaneGeometry clamps flat 45 percent split within bounds`() {
        val flat = computeSearchTwoPaneGeometry(
            containerWidthPx = 1000,
            containerLeftInWindowPx = 0,
            isRtl = false,
            minLeftPanePx = 280,
            maxFlatLeftPanePx = 460,
            minRightPanePx = 280,
            defaultDividerWidthPx = 2
        )
        assertEquals(SearchTwoPaneGeometry(leftPaneWidthPx = 450, dividerWidthPx = 2), flat)

        val wide = computeSearchTwoPaneGeometry(
            containerWidthPx = 1600,
            containerLeftInWindowPx = 0,
            isRtl = false,
            minLeftPanePx = 280,
            maxFlatLeftPanePx = 460,
            minRightPanePx = 280,
            defaultDividerWidthPx = 2
        )
        assertEquals(SearchTwoPaneGeometry(leftPaneWidthPx = 460, dividerWidthPx = 2), wide)
    }

    @Test
    fun `computeSearchTwoPaneGeometry aligns split to vertical fold hinge in LTR and RTL`() {
        val ltr = computeSearchTwoPaneGeometry(
            containerWidthPx = 1000,
            containerLeftInWindowPx = 100,
            isRtl = false,
            minLeftPanePx = 280,
            maxFlatLeftPanePx = 460,
            minRightPanePx = 280,
            defaultDividerWidthPx = 2,
            verticalFoldLeftPx = 580,
            verticalFoldRightPx = 620
        )
        assertEquals(SearchTwoPaneGeometry(leftPaneWidthPx = 480, dividerWidthPx = 40), ltr)

        val rtl = computeSearchTwoPaneGeometry(
            containerWidthPx = 1000,
            containerLeftInWindowPx = 100,
            isRtl = true,
            minLeftPanePx = 280,
            maxFlatLeftPanePx = 460,
            minRightPanePx = 280,
            defaultDividerWidthPx = 2,
            verticalFoldLeftPx = 580,
            verticalFoldRightPx = 620
        )
        assertEquals(SearchTwoPaneGeometry(leftPaneWidthPx = 480, dividerWidthPx = 40), rtl)
    }

    @Test
    fun `searchDetailKeyFor returns stable keys only for master-detail item types`() {
        val playlist = PlaylistWithSongs(PlaylistEntity(playListId = 7L, playlistName = "Mix"), emptyList())
        val genre = Genre(id = 9L, name = "Electronic", songCount = 5)

        assertEquals("album_10", searchDetailKeyFor(SearchListEntry.AlbumEntry(album(10L))))
        assertEquals("artist_20_Daft Punk", searchDetailKeyFor(SearchListEntry.ArtistEntry(artist(20L, "Daft Punk"))))
        assertEquals("playlist_7", searchDetailKeyFor(SearchListEntry.PlaylistEntry(playlist)))
        assertEquals("genre_9_Electronic", searchDetailKeyFor(SearchListEntry.GenreEntry(genre)))

        assertNull(searchDetailKeyFor(SearchListEntry.SongEntry(song(1L, "Track"))))
        assertNull(searchDetailKeyFor(SearchListEntry.SectionHeader("Songs")))
        assertNull(searchDetailKeyFor(SearchListEntry.RecentHeader))
        assertNull(searchDetailKeyFor(SearchListEntry.RecentEntry("Daft")))
    }

    @Test
    fun `shouldKeepSelectedSearchDetail clears detail when query, mode, or results no longer include it`() {
        val albumItem = album(10L)
        val artistItem = artist(20L, "Daft Punk")
        val playlistItem = PlaylistWithSongs(PlaylistEntity(playListId = 7L, playlistName = "Mix"), emptyList())
        val genreItem = Genre(id = 9L, name = "Electronic", songCount = 5)
        val results = listOf("Albums", albumItem, "Artists", artistItem, "Playlists", playlistItem, "Genres", genreItem)

        // Present in results and compatible mode -> keep detail pane open
        assertTrue(shouldKeepSelectedSearchDetail("album_10", "Daft", null, results))
        assertTrue(shouldKeepSelectedSearchDetail("album_10", "Daft", SearchQuery.FilterMode.Albums, results))
        assertTrue(shouldKeepSelectedSearchDetail("artist_20_Daft Punk", "Daft", SearchQuery.FilterMode.Artists, results))
        assertTrue(shouldKeepSelectedSearchDetail("playlist_7", "Mix", SearchQuery.FilterMode.Playlists, results))
        assertTrue(shouldKeepSelectedSearchDetail("genre_9_Electronic", "Elec", SearchQuery.FilterMode.Genres, results))

        // Blank query -> revert right pane to empty prompt
        assertFalse(shouldKeepSelectedSearchDetail("album_10", "", null, results))
        assertFalse(shouldKeepSelectedSearchDetail("album_10", "   ", SearchQuery.FilterMode.Albums, results))

        // Incompatible filter mode -> revert right pane immediately
        assertFalse(shouldKeepSelectedSearchDetail("album_10", "Daft", SearchQuery.FilterMode.Songs, results))
        assertFalse(shouldKeepSelectedSearchDetail("album_10", "Daft", SearchQuery.FilterMode.Artists, results))
        assertFalse(shouldKeepSelectedSearchDetail("artist_20_Daft Punk", "Daft", SearchQuery.FilterMode.Albums, results))
        assertFalse(shouldKeepSelectedSearchDetail("playlist_7", "Mix", SearchQuery.FilterMode.Genres, results))
        assertFalse(shouldKeepSelectedSearchDetail("genre_9_Electronic", "Elec", SearchQuery.FilterMode.Playlists, results))

        // Item no longer present in search results -> revert right pane
        assertFalse(shouldKeepSelectedSearchDetail("album_10", "Beatles", null, listOf(artistItem)))
        assertFalse(shouldKeepSelectedSearchDetail("album_99", "Daft", SearchQuery.FilterMode.Albums, results))
        assertFalse(shouldKeepSelectedSearchDetail(null, "Daft", null, results))
    }
}
