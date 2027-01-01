package com.ttop.audiodeck.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayGainTagExtractorTest {

    @Test
    fun `empty tags return default neutral ReplayGain`() {
        val gain = ReplayGainTagExtractor.parseFromTags(emptyMap())

        assertEquals(0f, gain.trackGain, 0.0001f)
        assertEquals(0f, gain.albumGain, 0.0001f)
        assertEquals(1f, gain.trackPeak, 0.0001f)
        assertEquals(1f, gain.albumPeak, 0.0001f)
        assertFalse(gain.hasTrackGain)
        assertFalse(gain.hasAlbumGain)
    }

    @Test
    fun `parses standard ReplayGain tags with dB suffix and signs`() {
        val gain = ReplayGainTagExtractor.parseFromTags(
            mapOf(
                "REPLAYGAIN_TRACK_GAIN" to arrayOf("-6.42 dB"),
                "REPLAYGAIN_ALBUM_GAIN" to arrayOf("+1.25 DB"),
                "REPLAYGAIN_TRACK_PEAK" to arrayOf("0.987654"),
                "REPLAYGAIN_ALBUM_PEAK" to arrayOf("1.0")
            )
        )

        assertEquals(-6.42f, gain.trackGain, 0.0001f)
        assertEquals(1.25f, gain.albumGain, 0.0001f)
        assertEquals(0.987654f, gain.trackPeak, 0.0001f)
        assertEquals(1.0f, gain.albumPeak, 0.0001f)
        assertTrue(gain.hasTrackGain)
        assertTrue(gain.hasAlbumGain)
    }

    @Test
    fun `parses European decimal comma ReplayGain tags`() {
        val gain = ReplayGainTagExtractor.parseFromTags(
            mapOf(
                "REPLAYGAIN_TRACK_GAIN" to arrayOf("-4,50 dB"),
                "REPLAYGAIN_TRACK_PEAK" to arrayOf("0,91")
            )
        )

        assertEquals(-4.50f, gain.trackGain, 0.0001f)
        assertEquals(0.91f, gain.trackPeak, 0.0001f)
        assertTrue(gain.hasTrackGain)
        assertFalse(gain.hasAlbumGain)
    }

    @Test
    fun `parses iTunes prefixed ReplayGain tags`() {
        val gain = ReplayGainTagExtractor.parseFromTags(
            mapOf(
                "----:com.apple.iTunes:REPLAYGAIN_TRACK_GAIN" to arrayOf("-3.50 dB"),
                "----:com.apple.iTunes:REPLAYGAIN_ALBUM_GAIN" to arrayOf("-4.10 dB"),
                "----:com.apple.iTunes:REPLAYGAIN_TRACK_PEAK" to arrayOf("0.85"),
                "----:com.apple.iTunes:REPLAYGAIN_ALBUM_PEAK" to arrayOf("0.92")
            )
        )

        assertEquals(-3.50f, gain.trackGain, 0.0001f)
        assertEquals(-4.10f, gain.albumGain, 0.0001f)
        assertEquals(0.85f, gain.trackPeak, 0.0001f)
        assertEquals(0.92f, gain.albumPeak, 0.0001f)
    }

    @Test
    fun `converts Opus R128 Q7_8 gain values to dB with +5 dB reference offset`() {
        val gain = ReplayGainTagExtractor.parseFromTags(
            mapOf(
                "R128_TRACK_GAIN" to arrayOf("-1280"), // -1280 / 256 + 5 = 0.0 dB
                "R128_ALBUM_GAIN" to arrayOf("-2560")  // -2560 / 256 + 5 = -5.0 dB
            )
        )

        assertEquals(0.0f, gain.trackGain, 0.0001f)
        assertEquals(-5.0f, gain.albumGain, 0.0001f)
    }

    @Test
    fun `parses lowercase and mixed-case tags across Vorbis iTunes and Opus`() {
        val vorbis = ReplayGainTagExtractor.parseFromTags(
            mapOf(
                "replaygain_track_gain" to arrayOf("-4.50 dB"),
                "ReplayGain_Track_Peak" to arrayOf("0.91")
            )
        )
        assertEquals(-4.50f, vorbis.trackGain, 0.0001f)
        assertEquals(0.91f, vorbis.trackPeak, 0.0001f)

        val itunes = ReplayGainTagExtractor.parseFromTags(
            mapOf(
                "----:com.apple.iTunes:replaygain_track_gain" to arrayOf("-2.25 dB")
            )
        )
        assertEquals(-2.25f, itunes.trackGain, 0.0001f)

        val opus = ReplayGainTagExtractor.parseFromTags(
            mapOf(
                "r128_track_gain" to arrayOf("-2560")
            )
        )
        assertEquals(-5.0f, opus.trackGain, 0.0001f)
    }

    @Test
    fun `malformed values fall back to safe defaults without marking track as tagged`() {
        val gain = ReplayGainTagExtractor.parseFromTags(
            mapOf(
                "REPLAYGAIN_TRACK_GAIN" to arrayOf("not-a-number"),
                "REPLAYGAIN_ALBUM_GAIN" to arrayOf("--1.2 dB"),
                "REPLAYGAIN_TRACK_PEAK" to arrayOf("-0.5"),
                "R128_ALBUM_GAIN" to arrayOf("invalid")
            )
        )

        assertEquals(0f, gain.trackGain, 0.0001f)
        assertEquals(0f, gain.albumGain, 0.0001f)
        assertEquals(1f, gain.trackPeak, 0.0001f)
        assertFalse(gain.hasTrackGain)
        assertFalse(gain.hasAlbumGain)
    }
}
