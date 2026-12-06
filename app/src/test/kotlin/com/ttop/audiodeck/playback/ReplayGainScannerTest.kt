package com.ttop.audiodeck.playback

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class ReplayGainScannerTest {

    @Test
    fun `full-scale 1kHz stereo sine produces negative gain around -15 dB and peak near 1`() {
        val sampleRate = 48000
        val seconds = 2
        val totalFrames = sampleRate * seconds
        val pcm = ShortArray(totalFrames * 2)
        for (i in 0 until totalFrames) {
            val sample = (Short.MAX_VALUE * sin(2.0 * PI * 1000.0 * i / sampleRate)).toInt().toShort()
            pcm[i * 2] = sample
            pcm[i * 2 + 1] = sample
        }

        val acc = ReplayGainScanner.LoudnessAccumulator(sampleRate, channelCount = 2)
        acc.processInterleavedPcm16(pcm)
        val result = acc.finish()

        assertNotNull(result)
        // A 0 dBFS stereo 1 kHz sine is ~ -0.7 LUFS (dual mono summed = ~ +0 to -0.7 LUFS),
        // so ReplayGain target (-18 LUFS) should attenuate strongly (~ -17 to -18 dB).
        assertTrue(
            "Expected strong negative ReplayGain for 0 dBFS stereo sine, got ${result!!.trackGain}",
            result.trackGain in -20.5f..-14.5f
        )
        assertTrue("Expected sample peak near 1.0, got ${result.trackPeak}", result.trackPeak > 0.99f)
    }

    @Test
    fun `quiet sine wave produces positive ReplayGain`() {
        val sampleRate = 44100
        val totalFrames = sampleRate * 2
        val pcm = ShortArray(totalFrames * 2)
        for (i in 0 until totalFrames) {
            // ~ -30 dBFS signal
            val sample = (1000.0 * sin(2.0 * PI * 1000.0 * i / sampleRate)).toInt().toShort()
            pcm[i * 2] = sample
            pcm[i * 2 + 1] = sample
        }

        val acc = ReplayGainScanner.LoudnessAccumulator(sampleRate, channelCount = 2)
        acc.processInterleavedPcm16(pcm)
        val result = acc.finish()

        assertNotNull(result)
        assertTrue(
            "Expected positive ReplayGain boost for quiet track, got ${result!!.trackGain}",
            result.trackGain > 8f
        )
        assertTrue("Expected low peak, got ${result.trackPeak}", result.trackPeak < 0.05f)
    }

    @Test
    fun `pure silence returns null`() {
        val acc = ReplayGainScanner.LoudnessAccumulator(48000, channelCount = 2)
        acc.processInterleavedPcm16(ShortArray(48000 * 2))
        assertNull(acc.finish())
    }
}
