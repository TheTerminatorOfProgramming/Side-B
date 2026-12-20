package com.ttop.audiodeck.ui.component.base

import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MasterDetailHandoffTest {

    private fun artist(
        id: Long,
        name: String,
        isAlbumArtist: Boolean = false,
        customName: String? = null
    ): Artist {
        val song = Song(
            id = id * 10,
            data = "/music/$id.flac",
            title = "Track $id",
            trackNumber = 1,
            year = 2024,
            size = 1024L,
            duration = 180_000L,
            dateAdded = 1L,
            rawDateModified = 1L,
            albumId = id * 100,
            albumName = "Album $id",
            artistId = id,
            artistName = name,
            albumArtistName = name,
            genreName = "Rock"
        )
        val album = Album(
            id = id * 100,
            artistName = name,
            albumArtistName = name,
            year = 2024,
            firstSongIndex = 0,
            songs = listOf(song)
        )
        return Artist(
            id = id,
            albums = listOf(album),
            filterSingles = false,
            isAlbumArtist = isAlbumArtist,
            customName = customName
        )
    }

    @Test
    fun `promotes library tab detail screens back to their matching master host`() {
        assertTrue(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_album_detail,
                previousDestinationId = R.id.nav_albums,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
        assertTrue(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_artist_detail,
                previousDestinationId = R.id.nav_artists,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
        assertTrue(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_playlist_detail,
                previousDestinationId = R.id.nav_playlists,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
        assertTrue(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_genre_detail,
                previousDestinationId = R.id.nav_genres,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
        assertTrue(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_year_detail,
                previousDestinationId = R.id.nav_years,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
        assertTrue(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_folder_detail,
                previousDestinationId = R.id.nav_folders,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
    }

    @Test
    fun `does not promote folder detail when hierarchy folder view is enabled`() {
        assertFalse(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_folder_detail,
                previousDestinationId = R.id.nav_folders,
                hierarchyFolderView = true,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
    }

    @Test
    fun `promotes search result detail screens only when search uses two-pane and item came from search`() {
        val searchSupportedDetails = listOf(
            R.id.nav_album_detail,
            R.id.nav_artist_detail,
            R.id.nav_playlist_detail,
            R.id.nav_genre_detail
        )
        for (detailId in searchSupportedDetails) {
            assertTrue(
                canPromoteDetailToMasterDetail(
                    currentDestinationId = detailId,
                    previousDestinationId = R.id.nav_search,
                    hierarchyFolderView = false,
                    useCompactSearchLayout = false,
                    fromSearchResult = true
                )
            )
            assertFalse(
                canPromoteDetailToMasterDetail(
                    currentDestinationId = detailId,
                    previousDestinationId = R.id.nav_search,
                    hierarchyFolderView = false,
                    useCompactSearchLayout = true,
                    fromSearchResult = true
                )
            )
            assertFalse(
                canPromoteDetailToMasterDetail(
                    currentDestinationId = detailId,
                    previousDestinationId = R.id.nav_search,
                    hierarchyFolderView = false,
                    useCompactSearchLayout = false,
                    fromSearchResult = false
                )
            )
        }
    }

    @Test
    fun `does not promote detail screens opened from non-host destinations`() {
        assertFalse(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_album_detail,
                previousDestinationId = R.id.nav_home,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
        assertFalse(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_artist_detail,
                previousDestinationId = R.id.nav_albums,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
        assertFalse(
            canPromoteDetailToMasterDetail(
                currentDestinationId = R.id.nav_album_detail,
                previousDestinationId = null,
                hierarchyFolderView = false,
                useCompactSearchLayout = false,
                fromSearchResult = false
            )
        )
    }

    @Test
    fun `matchArtistForDetailArgs matches regular album and split artists`() {
        val regular = artist(id = 42L, name = "Pink Floyd")
        val albumArtist = artist(id = 77L, name = "Daft Punk", isAlbumArtist = true)
        val splitArtist = artist(id = 99L, name = "Boards of Canada", customName = "Boards of Canada")
        val all = listOf(regular, albumArtist, splitArtist)

        assertEquals(regular, matchArtistForDetailArgs(all, artistId = 42L, artistName = null))
        assertEquals(albumArtist, matchArtistForDetailArgs(all, artistId = -1L, artistName = "daft punk"))
        assertEquals(
            splitArtist,
            matchArtistForDetailArgs(all, artistId = Artist.MULTI_ARTIST_ID, artistName = "Boards of Canada")
        )
        assertNull(matchArtistForDetailArgs(all, artistId = 999L, artistName = null))
        assertNull(matchArtistForDetailArgs(all, artistId = -1L, artistName = "Unknown Artist"))
    }
}
