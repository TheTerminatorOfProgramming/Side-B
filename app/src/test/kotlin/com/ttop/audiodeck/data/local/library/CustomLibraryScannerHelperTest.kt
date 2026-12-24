package com.ttop.audiodeck.data.local.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomLibraryScannerHelperTest {

    @Test
    fun isDirectFileFolderUri_distinguishesFileAndSafSchemes() {
        assertTrue(CustomLibraryScanner.isDirectFileFolderUri("file:///storage/emulated/0/Music"))
        assertTrue(CustomLibraryScanner.isDirectFileFolderUri("FILE:///storage/emulated/0/Music"))
        assertFalse(
            CustomLibraryScanner.isDirectFileFolderUri(
                "content://com.android.externalstorage.documents/tree/primary%3AMusic"
            )
        )
    }

    @Test
    fun isFolderUriAccessible_checksAppropriatePermissionPerScheme() {
        val defaultMusicUri = "file:///storage/emulated/0/Music"
        val safUri = "content://com.android.externalstorage.documents/tree/primary%3ADownloads"

        assertTrue(
            CustomLibraryScanner.isFolderUriAccessible(
                folderUri = defaultMusicUri,
                persistedUris = emptySet(),
                hasReadAudioPermission = true
            )
        )
        assertFalse(
            CustomLibraryScanner.isFolderUriAccessible(
                folderUri = defaultMusicUri,
                persistedUris = setOf(safUri),
                hasReadAudioPermission = false
            )
        )
        assertTrue(
            CustomLibraryScanner.isFolderUriAccessible(
                folderUri = safUri,
                persistedUris = setOf(safUri),
                hasReadAudioPermission = false
            )
        )
        assertFalse(
            CustomLibraryScanner.isFolderUriAccessible(
                folderUri = safUri,
                persistedUris = emptySet(),
                hasReadAudioPermission = true
            )
        )
    }

    @Test
    fun pathsMatchIgnoreCase_normalizesTrailingSlashesAndCase() {
        assertTrue(
            CustomLibraryScanner.pathsMatchIgnoreCase(
                "/storage/emulated/0/Music",
                "/storage/emulated/0/music/"
            )
        )
        assertFalse(
            CustomLibraryScanner.pathsMatchIgnoreCase(
                "/storage/emulated/0/Music",
                "/storage/emulated/0/Music2"
            )
        )
    }

    @Test
    fun deduplicateDiscoveredFiles_keepsSafEntryWhenOverlappingWithDefaultMusicFolder() {
        val safTrack = CustomLibraryScanner.DiscoveredAudioFile(
            treeUri = "content://com.android.externalstorage.documents/tree/primary%3AMusic",
            contentUri = "content://com.android.externalstorage.documents/tree/primary%3AMusic/document/primary%3AMusic%2FAlbum%2FTrack.flac",
            folderPath = "/storage/emulated/0/Music/Album",
            displayName = "Track.flac",
            mimeType = "audio/flac",
            size = 10_000L,
            lastModifiedSeconds = 100L,
            folderArtUri = null,
            siblingLyricsFiles = emptyList()
        )
        val mediaStoreDuplicate = CustomLibraryScanner.DiscoveredAudioFile(
            treeUri = "file:///storage/emulated/0/Music",
            contentUri = "content://media/external/audio/media/42",
            folderPath = "/storage/emulated/0/music/album",
            displayName = "track.flac",
            mimeType = "audio/flac",
            size = 10_000L,
            lastModifiedSeconds = 100L,
            folderArtUri = null,
            siblingLyricsFiles = emptyList()
        )
        val uniqueTrack = CustomLibraryScanner.DiscoveredAudioFile(
            treeUri = "file:///storage/emulated/0/Music",
            contentUri = "content://media/external/audio/media/43",
            folderPath = "/storage/emulated/0/Music/Album",
            displayName = "Track2.opus",
            mimeType = "audio/opus",
            size = 8_000L,
            lastModifiedSeconds = 120L,
            folderArtUri = null,
            siblingLyricsFiles = emptyList()
        )

        val deduped = CustomLibraryScanner.deduplicateDiscoveredFiles(
            listOf(safTrack, mediaStoreDuplicate, uniqueTrack)
        )

        assertEquals(2, deduped.size)
        assertEquals(safTrack.contentUri, deduped[0].contentUri)
        assertEquals(uniqueTrack.contentUri, deduped[1].contentUri)
    }

    @Test
    fun isPathUnderNoMedia_matchesDirectoryAndDescendantsOnly() {
        val noMediaDirs = setOf("/storage/emulated/0/music/hidden")

        assertTrue(CustomLibraryScanner.isPathUnderNoMedia("/storage/emulated/0/Music/Hidden", noMediaDirs))
        assertTrue(CustomLibraryScanner.isPathUnderNoMedia("/storage/emulated/0/Music/Hidden/Sub", noMediaDirs))
        assertFalse(CustomLibraryScanner.isPathUnderNoMedia("/storage/emulated/0/Music/Hidden2", noMediaDirs))
        assertFalse(CustomLibraryScanner.isPathUnderNoMedia("/storage/emulated/0/Music", noMediaDirs))
    }

    @Test
    fun hasHiddenPathSegment_detectsHiddenSegmentsUnderRoot() {
        val root = "/storage/emulated/0/Music"

        assertTrue(CustomLibraryScanner.hasHiddenPathSegment("/storage/emulated/0/Music/.cache/track.mp3", root))
        assertTrue(CustomLibraryScanner.hasHiddenPathSegment("/storage/emulated/0/Music/.hidden.mp3", root))
        assertFalse(CustomLibraryScanner.hasHiddenPathSegment("/storage/emulated/0/Music/Artist/Track.mp3", root))
    }

    @Test
    fun escapeSqlLikePattern_escapesWildcardsAndBackslashes() {
        assertEquals(
            "/storage/emulated/0/Music\\_100\\%\\\\Mix",
            CustomLibraryScanner.escapeSqlLikePattern("/storage/emulated/0/Music_100%\\Mix")
        )
        assertEquals(
            "/storage/emulated/0/Music",
            CustomLibraryScanner.escapeSqlLikePattern("/storage/emulated/0/Music")
        )
    }

    @Test
    fun shouldRunIncrementalScan_respectsCooldownAndActiveScan() {
        assertFalse(
            CustomLibraryScanner.shouldRunIncrementalScan(
                isScanning = true,
                lastScanCompletedAtMs = 0L,
                nowMs = 100_000L,
                minIntervalMs = 60_000L
            )
        )
        assertTrue(
            CustomLibraryScanner.shouldRunIncrementalScan(
                isScanning = false,
                lastScanCompletedAtMs = 0L,
                nowMs = 1_000L,
                minIntervalMs = 60_000L
            )
        )
        assertFalse(
            CustomLibraryScanner.shouldRunIncrementalScan(
                isScanning = false,
                lastScanCompletedAtMs = 50_000L,
                nowMs = 90_000L,
                minIntervalMs = 60_000L
            )
        )
        assertTrue(
            CustomLibraryScanner.shouldRunIncrementalScan(
                isScanning = false,
                lastScanCompletedAtMs = 50_000L,
                nowMs = 110_000L,
                minIntervalMs = 60_000L
            )
        )
    }

    @Test
    fun resolveSongIdsToPrune_preservesSkippedFoldersAndPrunesDeletedOrRemovedFolders() {
        val existing = listOf(
            indexedSong(id = 1L, uri = "content://tree1/kept.flac", treeUri = "content://tree1"),
            indexedSong(id = 2L, uri = "content://tree1/deleted.flac", treeUri = "content://tree1"),
            indexedSong(id = 3L, uri = "content://tree2/inaccessible.flac", treeUri = "content://tree2"),
            indexedSong(id = 4L, uri = "content://tree3/removed_folder.flac", treeUri = "content://tree3")
        )

        val toPrune = CustomLibraryScanner.resolveSongIdsToPrune(
            existingSongs = existing,
            seenUris = setOf("content://tree1/kept.flac"),
            activeTreeUris = setOf("content://tree1", "content://tree2"),
            scannedTreeUris = setOf("content://tree1")
        )

        assertEquals(listOf(2L, 4L), toPrune)
    }

    @Test
    fun resolveSongIdsToPrune_alwaysPrunesPreviouslyIndexedVideoFiles() {
        val existing = listOf(
            indexedSong(
                id = 1L,
                uri = "content://tree1/track.flac",
                treeUri = "content://tree1",
                fileName = "track.flac",
                mimeType = "audio/flac"
            ),
            indexedSong(
                id = 2L,
                uri = "content://tree1/video.mp4",
                treeUri = "content://tree1",
                fileName = "video.mp4",
                mimeType = "audio/mp4"
            ),
            indexedSong(
                id = 3L,
                uri = "content://tree2/video.webm",
                treeUri = "content://tree2",
                fileName = "video.webm",
                mimeType = "audio/webm"
            )
        )

        val toPrune = CustomLibraryScanner.resolveSongIdsToPrune(
            existingSongs = existing,
            seenUris = setOf("content://tree1/track.flac"),
            activeTreeUris = setOf("content://tree1", "content://tree2"),
            scannedTreeUris = setOf("content://tree1")
        )

        assertEquals(listOf(2L, 3L), toPrune)
    }

    private fun indexedSong(
        id: Long,
        uri: String,
        treeUri: String,
        fileName: String = "$id.flac",
        mimeType: String = "audio/flac"
    ): com.ttop.audiodeck.data.local.room.IndexedSongEntity {
        return com.ttop.audiodeck.data.local.room.IndexedSongEntity(
            id = id,
            contentUri = uri,
            treeUri = treeUri,
            folderPath = "/Music",
            data = "/Music/$fileName",
            fileName = fileName,
            title = "Track $id",
            trackNumber = 1,
            year = 2026,
            size = 1024L,
            duration = 180_000L,
            dateAdded = 100L,
            dateModified = 100L,
            albumId = 1L,
            albumName = "Album",
            artistId = 1L,
            artistName = "Artist",
            albumArtistName = "Artist",
            genreId = 0L,
            genreName = null,
            folderArtUri = null,
            lyricsFileUri = null,
            mimeType = mimeType
        )
    }
}
