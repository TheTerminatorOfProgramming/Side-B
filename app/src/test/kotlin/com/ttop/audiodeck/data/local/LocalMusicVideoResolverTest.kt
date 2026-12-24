package com.ttop.audiodeck.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMusicVideoResolverTest {

    @Test
    fun `matches video with exact same base name as audio file case-insensitively`() {
        val siblings = listOf(
            LocalMusicVideoResolver.SiblingFile("01 - Starlight.flac", "content://doc/audio"),
            LocalMusicVideoResolver.SiblingFile("01 - starlight.MP4", "content://doc/video_mp4"),
            LocalMusicVideoResolver.SiblingFile("01 - Starlight (Live).mp4", "content://doc/live"),
            LocalMusicVideoResolver.SiblingFile("01 - Starlight.lrc", "content://doc/lrc"),
            LocalMusicVideoResolver.SiblingFile("02 - Other.mp4", "content://doc/other")
        )

        val matches = LocalMusicVideoResolver.findMatchingVideoEntries(
            audioFileName = "01 - Starlight.flac",
            songTitle = "Starlight",
            siblings = siblings
        )

        assertEquals(1, matches.size)
        assertEquals("content://doc/video_mp4", matches.first().uri)
        assertEquals("01 - starlight.MP4", matches.first().displayName)
    }

    @Test
    fun `matches video named after song title when filename includes track number`() {
        val siblings = listOf(
            LocalMusicVideoResolver.SiblingFile("01 - Starlight.flac", "content://doc/audio"),
            LocalMusicVideoResolver.SiblingFile("Starlight.mkv", "content://doc/title_mkv"),
            LocalMusicVideoResolver.SiblingFile("Starlight Remix.mp4", "content://doc/remix")
        )

        val matches = LocalMusicVideoResolver.findMatchingVideoEntries(
            audioFileName = "01 - Starlight.flac",
            songTitle = "Starlight",
            siblings = siblings
        )

        assertEquals(1, matches.size)
        assertEquals("content://doc/title_mkv", matches.first().uri)
    }

    @Test
    fun `prefers audio filename match over song title match and mp4 over mkv`() {
        val siblings = listOf(
            LocalMusicVideoResolver.SiblingFile("Starlight.mp4", "content://doc/title_mp4"),
            LocalMusicVideoResolver.SiblingFile("01 - Starlight.mkv", "content://doc/file_mkv"),
            LocalMusicVideoResolver.SiblingFile("01 - Starlight.mp4", "content://doc/file_mp4")
        )

        val matches = LocalMusicVideoResolver.findMatchingVideoEntries(
            audioFileName = "01 - Starlight.flac",
            songTitle = "Starlight",
            siblings = siblings
        )

        assertEquals(
            listOf("content://doc/file_mp4", "content://doc/file_mkv", "content://doc/title_mp4"),
            matches.map { it.uri }
        )
    }

    @Test
    fun `does not match the song file itself or hidden files`() {
        val siblings = listOf(
            LocalMusicVideoResolver.SiblingFile("Track.webm", "content://doc/self"),
            LocalMusicVideoResolver.SiblingFile(".Track.mp4", "content://doc/hidden"),
            LocalMusicVideoResolver.SiblingFile("Track.jpg", "content://doc/cover")
        )

        val matches = LocalMusicVideoResolver.findMatchingVideoEntries(
            audioFileName = "Track.webm",
            songTitle = "Track",
            siblings = siblings
        )

        assertTrue(matches.isEmpty())
        assertFalse(LocalMusicVideoResolver.isVideoFile(".Track.mp4"))
        assertFalse(LocalMusicVideoResolver.isVideoFile("Track.flac", "audio/flac"))
        assertTrue(LocalMusicVideoResolver.isVideoFile("Track.mp4"))
    }

    @Test
    fun `deriveParentDocumentId resolves SAF parent directories accurately`() {
        assertEquals(
            "primary:Music/Rock",
            LocalMusicVideoResolver.deriveParentDocumentId(
                treeDocId = "primary:Music",
                documentId = "primary:Music/Rock/01 Song.flac"
            )
        )
        assertEquals(
            "primary:Music",
            LocalMusicVideoResolver.deriveParentDocumentId(
                treeDocId = "primary:Music",
                documentId = "primary:Music/01 Song.flac"
            )
        )
        assertEquals(
            "primary:",
            LocalMusicVideoResolver.deriveParentDocumentId(
                treeDocId = "primary:",
                documentId = "primary:01 Song.flac"
            )
        )
        assertEquals(
            "1234-5678:Audio/Album",
            LocalMusicVideoResolver.deriveParentDocumentId(
                treeDocId = "1234-5678:Audio",
                documentId = "1234-5678:Audio/Album/Track.mp3"
            )
        )
    }

    @Test
    fun `deriveSubDocumentId resolves virtual folder paths under SAF tree roots`() {
        assertEquals(
            "primary:Music",
            LocalMusicVideoResolver.deriveSubDocumentId(
                treeDocId = "primary:Music",
                treeVirtualPath = "/storage/emulated/0/Music",
                targetFolderPath = "/storage/emulated/0/Music"
            )
        )
        assertEquals(
            "primary:Music/Artist/Album",
            LocalMusicVideoResolver.deriveSubDocumentId(
                treeDocId = "primary:Music",
                treeVirtualPath = "/storage/emulated/0/Music",
                targetFolderPath = "/storage/emulated/0/Music/Artist/Album"
            )
        )
        assertEquals(
            "primary:Music/Album",
            LocalMusicVideoResolver.deriveSubDocumentId(
                treeDocId = "primary:",
                treeVirtualPath = "/storage/emulated/0",
                targetFolderPath = "/storage/emulated/0/Music/Album"
            )
        )
        assertNull(
            LocalMusicVideoResolver.deriveSubDocumentId(
                treeDocId = "primary:Music",
                treeVirtualPath = "/storage/emulated/0/Music",
                targetFolderPath = "/storage/emulated/0/Music2/Album"
            )
        )
    }

    @Test
    fun `normalizeStoragePath normalizes sdcard symlink prefix`() {
        assertEquals(
            "/storage/emulated/0/Music/Album",
            LocalMusicVideoResolver.normalizeStoragePath("/sdcard/Music/Album")
        )
        assertEquals(
            "/storage/emulated/0",
            LocalMusicVideoResolver.normalizeStoragePath("/sdcard")
        )
        assertEquals(
            "/storage/1234-5678/Music",
            LocalMusicVideoResolver.normalizeStoragePath("/storage/1234-5678/Music")
        )
    }

    @Test
    fun `deriveMediaStoreRelativePath resolves primary and external volume relative paths`() {
        assertEquals(
            "Music/Artist/Album/",
            LocalMusicVideoResolver.deriveMediaStoreRelativePath("/storage/emulated/0/Music/Artist/Album")
        )
        assertEquals(
            "Music/Album/",
            LocalMusicVideoResolver.deriveMediaStoreRelativePath("/sdcard/Music/Album/")
        )
        assertEquals(
            "Audio/Rock/",
            LocalMusicVideoResolver.deriveMediaStoreRelativePath("/storage/1234-5678/Audio/Rock")
        )
        assertNull(
            LocalMusicVideoResolver.deriveMediaStoreRelativePath("/data/local/tmp")
        )
    }

    @Test
    fun `matches Unicode NFC and NFD filenames and sanitized illegal-character titles`() {
        val decomposedName = "Cafe\u0301.mp4"
        val composedTitle = "Caf\u00E9"
        val unicodeMatches = LocalMusicVideoResolver.findMatchingVideoEntries(
            audioFileName = "01 - Track.flac",
            songTitle = composedTitle,
            siblings = listOf(
                LocalMusicVideoResolver.SiblingFile(decomposedName, "content://doc/cafe_mp4")
            )
        )
        assertEquals(1, unicodeMatches.size)
        assertEquals("content://doc/cafe_mp4", unicodeMatches.first().uri)

        val sanitizedMatches = LocalMusicVideoResolver.findMatchingVideoEntries(
            audioFileName = "02 - Question.flac",
            songTitle = "Who: Are / You?",
            siblings = listOf(
                LocalMusicVideoResolver.SiblingFile("Who_ Are _ You_.mp4", "content://doc/sanitized_underscore"),
                LocalMusicVideoResolver.SiblingFile("Who Are You.mkv", "content://doc/sanitized_removed")
            )
        )
        assertEquals(2, sanitizedMatches.size)
        assertEquals("content://doc/sanitized_removed", sanitizedMatches.first().uri)
    }

    @Test
    fun `prefers matching parent subfolder when separate video folder contains duplicate names`() {
        val matches = LocalMusicVideoResolver.findMatchingVideoEntries(
            audioFileName = "01 - Intro.flac",
            songTitle = "Intro",
            siblings = listOf(
                LocalMusicVideoResolver.SiblingFile(
                    displayName = "Intro.mp4",
                    uri = "content://doc/other_album/intro",
                    parentFolderName = "Other Album"
                ),
                LocalMusicVideoResolver.SiblingFile(
                    displayName = "Intro.mkv",
                    uri = "content://doc/discovery/intro",
                    parentFolderName = "Discovery"
                )
            ),
            preferredParentFolderName = "Discovery"
        )

        assertEquals(2, matches.size)
        assertEquals("content://doc/discovery/intro", matches.first().uri)
    }

    @Test
    fun `formatFolderDisplayPath and resolveVirtualPathFromFolderUri parse SAF tree URIs`() {
        val primaryTree =
            "content://com.android.externalstorage.documents/tree/primary%3AMovies%2FMusic%20Videos"
        assertEquals(
            "/storage/emulated/0/Movies/Music Videos",
            LocalMusicVideoResolver.resolveVirtualPathFromFolderUri(primaryTree)
        )
        assertEquals(
            "Movies/Music Videos",
            LocalMusicVideoResolver.formatFolderDisplayPath(primaryTree)
        )

        val rootPrimaryTree = "content://com.android.externalstorage.documents/tree/primary%3A"
        assertEquals(
            "Internal storage",
            LocalMusicVideoResolver.formatFolderDisplayPath(rootPrimaryTree)
        )

        val sdCardTree =
            "content://com.android.externalstorage.documents/tree/1234-5678%3AVideos%2FConcerts"
        assertEquals(
            "/storage/1234-5678/Videos/Concerts",
            LocalMusicVideoResolver.resolveVirtualPathFromFolderUri(sdCardTree)
        )
        assertEquals(
            "1234-5678/Videos/Concerts",
            LocalMusicVideoResolver.formatFolderDisplayPath(sdCardTree)
        )
    }

    @Test
    fun `LocalMusicVideoLocation fromPrefValue falls back to SameAsSong`() {
        assertEquals(
            com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation.SameAsSong,
            com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation.fromPrefValue(null)
        )
        assertEquals(
            com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation.SameAsSong,
            com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation.fromPrefValue("same_as_song")
        )
        assertEquals(
            com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation.CustomFolder,
            com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation.fromPrefValue("custom_folder")
        )
        assertEquals(
            com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation.SameAsSong,
            com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation.fromPrefValue("unknown")
        )
    }
}
