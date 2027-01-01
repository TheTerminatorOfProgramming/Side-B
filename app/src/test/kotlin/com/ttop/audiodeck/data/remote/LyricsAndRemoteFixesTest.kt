package com.ttop.audiodeck.data.remote

import com.ttop.audiodeck.data.remote.lastfm.LastFmService
import com.ttop.audiodeck.data.remote.lyrics.api.lrclib.LrcLibApi
import com.ttop.audiodeck.data.remote.lyrics.api.lyrically.LyricallyApi
import com.ttop.audiodeck.data.remote.lyrics.model.LRCLibResponse
import com.ttop.audiodeck.data.remote.lyrics.model.LyricallyLyricText
import com.ttop.audiodeck.data.remote.lyrics.model.LyricallyLyricsContent
import com.ttop.audiodeck.data.remote.lyrics.model.LyricallyLyricsResponse
import io.ktor.client.HttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsAndRemoteFixesTest {

    @Test
    fun `lrcLibApi selects matching duration version instead of far-off live cut`() {
        val liveCut = LRCLibResponse(
            title = "Test Song",
            artist = "Test Artist",
            instrumental = false,
            durationInSeconds = 480.0, // 8 minutes (300s off!)
            plainLyrics = "Live lyrics",
            syncedLyrics = "[00:01.00] Live lyrics"
        )
        val studioCut = LRCLibResponse(
            title = "Test Song",
            artist = "Test Artist",
            instrumental = false,
            durationInSeconds = 181.0, // 1s off from 180s
            plainLyrics = "Studio lyrics",
            syncedLyrics = "[00:01.00] Studio lyrics"
        )

        val chosen = LrcLibApi.selectBestLyrics(
            title = "Test Song",
            artist = "Test Artist",
            songDurationMs = 180_000L,
            lyrics = listOf(liveCut, studioCut)
        )
        assertEquals("Studio lyrics", chosen?.plainLyrics)
    }

    @Test
    fun `lyricallyApi Line parser skips entries with empty text list safely`() {
        val api = LyricallyApi(HttpClient())
        val response = LyricallyLyricsResponse(
            type = "Line",
            content = listOf(
                LyricallyLyricsContent(timestamp = 1_000L, endtime = 2_000L, duration = 1_000L, text = emptyList()),
                LyricallyLyricsContent(
                    timestamp = 3_000L,
                    endtime = 5_000L,
                    duration = 2_000L,
                    text = listOf(LyricallyLyricText(text = "Hello", timestamp = 3_000L, endtime = 5_000L, part = false))
                )
            )
        )

        val parsed = api.parseLyricallyContent(response)
        assertEquals("[00:03.000] Hello", parsed)
    }

    @Test
    fun `lastFmService error detection checks top-level error key rather than substring`() {
        val service = LastFmService(HttpClient())
        val validNowPlaying = """
            {"nowplaying":{"artist":{"#text":"Band","corrected":"0"},"track":{"#text":"error","corrected":"0"}}}
        """.trimIndent()
        val apiError = """{"error":6,"message":"Track not found"}"""

        assertFalse(service.isLastFmErrorResponse(validNowPlaying))
        assertTrue(service.isLastFmErrorResponse(apiError))
    }
}
