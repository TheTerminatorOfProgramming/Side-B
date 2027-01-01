package com.ttop.audiodeck.data.repository

import android.net.Uri
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.lyrics.LyricsFile
import com.ttop.audiodeck.data.model.lyrics.LyricsSource
import com.ttop.audiodeck.data.model.lyrics.ParsedLyrics
import com.ttop.audiodeck.data.model.lyrics.RawLyrics
import com.ttop.audiodeck.data.model.lyrics.SyncedLyrics
import com.ttop.audiodeck.data.remote.lyrics.LyricsProviderParams
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsSyncFallbackTest {

    private class FakeLyricsRepository(
        private val file: RawLyrics.File? = null,
        private val embedded: RawLyrics.Embedded? = null,
        private val stored: RawLyrics.Stored? = null,
        private val parsedByRaw: Map<RawLyrics, ParsedLyrics>
    ) : LyricsRepository {
        override suspend fun parseRawLyrics(song: Song, rawLyrics: RawLyrics): ParsedLyrics =
            parsedByRaw[rawLyrics] ?: ParsedLyrics.Empty

        override suspend fun fileLyrics(song: Song): RawLyrics.File? = file
        override suspend fun embeddedLyrics(song: Song): RawLyrics.Embedded? = embedded
        override suspend fun storedLyrics(song: Song, allowDownload: Boolean): RawLyrics.Stored? = stored
        override suspend fun downloadLyrics(
            song: Song,
            searchTitle: String,
            searchArtist: String,
            providerParams: LyricsProviderParams
        ): RawLyrics.Remote? = null

        override suspend fun setUserOffset(song: Song, offset: Long) = Unit
        override suspend fun saveLyrics(
            song: Song,
            originalLyricsBySource: Map<LyricsSource, RawLyrics?>,
            newContentBySource: Map<LyricsSource, String>
        ): Boolean? = null

        override suspend fun writableUris(song: Song): List<Uri> = emptyList()
        override suspend fun deleteAllLyrics() = Unit
    }

    @Test
    fun `findFirstSyncedLyrics falls through plain file and embedded lyrics to synced stored lyrics`() = runBlocking {
        val plainFile = RawLyrics.File(LyricsFile("/song.lrc", LyricsFile.Format.LRC), "Plain line")
        val plainEmbedded = RawLyrics.Embedded("Plain embedded")
        val syncedStored = RawLyrics.Stored(lyrics = "[00:05.00]First vocal", provider = "Test")
        val expectedSynced = SyncedLyrics(
            lines = listOf(
                SyncedLyrics.Line(
                    start = 5_000L,
                    end = 10_000L,
                    duration = 5_000L,
                    content = SyncedLyrics.TextContent("First vocal", null, "First vocal", emptyList()),
                    transliteration = null,
                    translation = null,
                    actor = null
                )
            ),
            offset = 0L
        )
        val repo = FakeLyricsRepository(
            file = plainFile,
            embedded = plainEmbedded,
            stored = syncedStored,
            parsedByRaw = mapOf(
                plainFile to ParsedLyrics.Plain("Plain line"),
                plainEmbedded to ParsedLyrics.Plain("Plain embedded"),
                syncedStored to ParsedLyrics.Synced(expectedSynced)
            )
        )

        val result = repo.findFirstSyncedLyrics(Song.emptySong, allowDownload = true)
        assertNotNull(result)
        assertEquals(5_000L, result?.lines?.first()?.start)
    }

    @Test
    fun `findFirstSyncedLyrics stops when higher-priority source is instrumental`() = runBlocking {
        val instrumentalEmbedded = RawLyrics.Embedded("Instrumental")
        val syncedStored = RawLyrics.Stored(lyrics = "[00:05.00]Vocal", provider = "Test")
        val repo = FakeLyricsRepository(
            embedded = instrumentalEmbedded,
            stored = syncedStored,
            parsedByRaw = mapOf(
                instrumentalEmbedded to ParsedLyrics.Instrumental,
                syncedStored to ParsedLyrics.Synced(SyncedLyrics(emptyList(), 0L))
            )
        )

        assertNull(repo.findFirstSyncedLyrics(Song.emptySong, allowDownload = true))
    }
}
