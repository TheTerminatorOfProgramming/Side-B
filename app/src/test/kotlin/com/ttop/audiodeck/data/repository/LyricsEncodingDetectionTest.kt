package com.ttop.audiodeck.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset

class LyricsEncodingDetectionTest {

    @Test
    fun `decodes UTF-8 lyrics larger than 4KB when forceUtf8 is disabled`() {
        val largeLyrics = buildString {
            repeat(200) { index ->
                append("[00:%02d.00] Line %d — café naïve résumé 日本語\n".format(index % 60, index))
            }
        }
        val bytes = largeLyrics.toByteArray(Charsets.UTF_8)
        assertTrue("Payload must exceed 4KB buffer size", bytes.size > 4096)

        val decoded = RealLyricsRepository.decodeLyricsBytes(bytes, forceUtf8 = false)
        assertEquals(largeLyrics, decoded)
    }

    @Test
    fun `decodes Shift_JIS lyrics larger than 4KB when forceUtf8 is disabled`() {
        val shiftJis = Charset.forName("Shift_JIS")
        val largeLyrics = buildString {
            repeat(250) { index ->
                append("[00:%02d.00] 歌詞のテスト行 %d こんにちは世界\n".format(index % 60, index))
            }
        }
        val bytes = largeLyrics.toByteArray(shiftJis)
        assertTrue("Payload must exceed 4KB buffer size", bytes.size > 4096)

        val decoded = RealLyricsRepository.decodeLyricsBytes(bytes, forceUtf8 = false)
        assertEquals(largeLyrics, decoded)
    }

    @Test
    fun `empty byte array decodes to empty string`() {
        assertEquals("", RealLyricsRepository.decodeLyricsBytes(ByteArray(0), forceUtf8 = false))
        assertEquals("", RealLyricsRepository.decodeLyricsBytes(ByteArray(0), forceUtf8 = true))
    }

    @Test
    fun `detectLyricsFormatFromUri handles percent-encoded SAF URIs and query parameters`() {
        assertEquals(
            com.ttop.audiodeck.data.model.lyrics.LyricsFile.Format.TTML,
            RealLyricsRepository.detectLyricsFormatFromUri(
                "content://com.android.externalstorage.documents/tree/primary%3AMusic/document/primary%3AMusic%2FSong.ttml?foo=bar"
            )
        )
        assertEquals(
            com.ttop.audiodeck.data.model.lyrics.LyricsFile.Format.TTML,
            RealLyricsRepository.detectLyricsFormatFromUri(
                "content://provider/doc/track%2ETTML#section"
            )
        )
        assertEquals(
            com.ttop.audiodeck.data.model.lyrics.LyricsFile.Format.LRC,
            RealLyricsRepository.detectLyricsFormatFromUri(
                "content://provider/doc/track.lrc?version=1"
            )
        )
    }

    @Test
    fun `selectMatchingLyricsFileNames rejects greedy substring collisions and prioritizes exact stems`() {
        val candidates = listOf(
            "Someone.lrc",
            "Money.ttml",
            "Alone.lrc",
            "One.en.lrc",
            "One.lrc",
            "Metallica - One.ttml",
            "notes.txt"
        )
        val matched = RealLyricsRepository.selectMatchingLyricsFileNames(
            candidateFileNames = candidates,
            songFileBaseName = "One",
            artistName = "Metallica",
            title = "One"
        )
        assertEquals(
            listOf("One.lrc", "Metallica - One.ttml", "One.en.lrc"),
            matched
        )
    }
}
