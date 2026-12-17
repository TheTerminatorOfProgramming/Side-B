package com.ttop.audiodeck.data.local.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryIdGeneratorTest {

    @Test
    fun generatedIds_areDeterministicPositiveAndDisjointFromSyntheticArtistFlag() {
        val syntheticArtistIdFlag = 0x4000_0000_0000_0000L
        val songId1 = LibraryIdGenerator.songId("content://com.android.externalstorage.documents/tree/primary%3AMusic/document/primary%3AMusic%2Ftrack.flac")
        val songId2 = LibraryIdGenerator.songId("content://com.android.externalstorage.documents/tree/primary%3AMusic/document/primary%3AMusic%2Ftrack.flac")
        val albumId = LibraryIdGenerator.albumId("Dark Side of the Moon", "Pink Floyd")
        val artistId = LibraryIdGenerator.artistId("Pink Floyd")
        val genreId = LibraryIdGenerator.genreId("Progressive Rock")

        assertEquals(songId1, songId2)
        for (id in listOf(songId1, albumId, artistId, genreId)) {
            assertTrue("Expected strictly positive ID, got $id", id > 0L)
            assertEquals(
                "Generated ID must never collide with SYNTHETIC_ID_FLAG",
                0L,
                id and syntheticArtistIdFlag
            )
        }
    }

    @Test
    fun albumAndArtistIds_normalizeCaseAndWhitespace() {
        assertEquals(
            LibraryIdGenerator.artistId("Daft Punk"),
            LibraryIdGenerator.artistId("  daft punk  ")
        )
        assertEquals(
            LibraryIdGenerator.albumId("Discovery", "Daft Punk"),
            LibraryIdGenerator.albumId(" discovery ", "DAFT PUNK")
        )
        assertNotEquals(
            LibraryIdGenerator.albumId("Greatest Hits", "Queen"),
            LibraryIdGenerator.albumId("Greatest Hits", "Fleetwood Mac")
        )
    }

    @Test
    fun genreId_returnsNegativeOneForBlankAndStableIdForValidGenre() {
        assertEquals(-1L, LibraryIdGenerator.genreId(null))
        assertEquals(-1L, LibraryIdGenerator.genreId(""))
        assertEquals(-1L, LibraryIdGenerator.genreId("   "))
        assertEquals(
            LibraryIdGenerator.genreId("Electronic"),
            LibraryIdGenerator.genreId(" electronic ")
        )
    }

    @Test
    fun parseTrackNumber_handlesPlainSlashAndDiscEncodedNumbers() {
        assertEquals(0, LibraryIdGenerator.parseTrackNumber(null, null))
        assertEquals(5, LibraryIdGenerator.parseTrackNumber("5", null))
        assertEquals(7, LibraryIdGenerator.parseTrackNumber("07/12", null))
        assertEquals(1003, LibraryIdGenerator.parseTrackNumber("3/10", "1/2"))
        assertEquals(2011, LibraryIdGenerator.parseTrackNumber("11", "2"))
        assertEquals(2000, LibraryIdGenerator.parseTrackNumber(null, "2"))
    }

    @Test
    fun parseYear_extractsFourDigitYearFromIsoAndRawDates() {
        assertEquals(0, LibraryIdGenerator.parseYear(null))
        assertEquals(0, LibraryIdGenerator.parseYear(""))
        assertEquals(1999, LibraryIdGenerator.parseYear("1999"))
        assertEquals(2024, LibraryIdGenerator.parseYear("2024-05-17"))
        assertEquals(1973, LibraryIdGenerator.parseYear("Released 1973-03-01"))
    }

    @Test
    fun isAudioFile_acceptsAudioExtensionsAndMimeTypesAndRejectsHiddenOrNonAudio() {
        assertTrue(LibraryIdGenerator.isAudioFile("01 Track.flac", null))
        assertTrue(LibraryIdGenerator.isAudioFile("Song.MP3", "audio/mpeg"))
        assertTrue(LibraryIdGenerator.isAudioFile("CustomAudio.unknownext", "audio/ogg"))
        assertTrue(LibraryIdGenerator.isAudioFile("OggTrack.bin", "application/ogg"))

        assertFalse(LibraryIdGenerator.isAudioFile(".hidden.mp3", "audio/mpeg"))
        assertFalse(LibraryIdGenerator.isAudioFile("cover.jpg", "image/jpeg"))
        assertFalse(LibraryIdGenerator.isAudioFile("playlist.m3u8", "audio/x-mpegurl"))
        assertFalse(LibraryIdGenerator.isAudioFile("lyrics.lrc", "text/plain"))
        assertFalse(LibraryIdGenerator.isAudioFile("notes.txt", "text/plain"))
    }

    @Test
    fun coverArtPriority_ranksCoverAboveFolderAndRejectsNonCoverImages() {
        assertEquals(0, LibraryIdGenerator.coverArtPriority("cover.jpg"))
        assertEquals(0, LibraryIdGenerator.coverArtPriority("COVER.JPG"))
        assertTrue(
            LibraryIdGenerator.coverArtPriority("cover.jpg") <
                LibraryIdGenerator.coverArtPriority("folder.jpg")
        )
        assertTrue(
            LibraryIdGenerator.coverArtPriority("folder.jpg") <
                LibraryIdGenerator.coverArtPriority("cover.png")
        )
        assertEquals(-1, LibraryIdGenerator.coverArtPriority("photo_001.jpg"))
    }

    @Test
    fun findMatchingLyricsUri_prefersExactLrcOverTtmlAndMatchesArtistTitle() {
        val siblings = listOf(
            "01 Song.ttml" to "content://doc/ttml",
            "01 Song.lrc" to "content://doc/lrc",
            "Artist - Other.lrc" to "content://doc/other"
        )
        assertEquals(
            "content://doc/lrc",
            LibraryIdGenerator.findMatchingLyricsUri("01 Song.flac", "Artist", "Song", siblings)
        )
        assertEquals(
            "content://doc/other",
            LibraryIdGenerator.findMatchingLyricsUri("track02.mp3", "Artist", "Other", siblings)
        )
        assertNull(
            LibraryIdGenerator.findMatchingLyricsUri("unrelated.mp3", "Unknown", "Nothing", siblings)
        )
    }

    @Test
    fun resolveVirtualPathAndDisplayName_handlesPrimarySdCardHomeAndCustomProviders() {
        val primaryMusic = LibraryIdGenerator.resolveVirtualPathFromTreeDocId(
            "com.android.externalstorage.documents",
            "primary:Music/Rock"
        )
        assertEquals("/storage/emulated/0/Music/Rock", primaryMusic)
        assertEquals("Music/Rock", LibraryIdGenerator.resolveDisplayNameFromVirtualPath(primaryMusic))

        val primaryRoot = LibraryIdGenerator.resolveVirtualPathFromTreeDocId(
            "com.android.externalstorage.documents",
            "primary:"
        )
        assertEquals("/storage/emulated/0", primaryRoot)
        assertEquals("Internal Storage", LibraryIdGenerator.resolveDisplayNameFromVirtualPath(primaryRoot))

        val sdCard = LibraryIdGenerator.resolveVirtualPathFromTreeDocId(
            "com.android.externalstorage.documents",
            "1234-5678:Lossless"
        )
        assertEquals("/storage/1234-5678/Lossless", sdCard)
        assertEquals("1234-5678/Lossless", LibraryIdGenerator.resolveDisplayNameFromVirtualPath(sdCard))

        val customProvider = LibraryIdGenerator.resolveVirtualPathFromTreeDocId(
            "com.example.cloud.documents",
            "folder/albums"
        )
        assertEquals("/SAF/com.example.cloud.documents/folder/albums", customProvider)
        assertEquals("albums", LibraryIdGenerator.resolveDisplayNameFromVirtualPath(customProvider))
    }
}
