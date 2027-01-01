package com.ttop.audiodeck.playback

import com.ttop.audiodeck.data.model.replaygain.ReplayGain
import org.junit.Assert.assertFalse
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
    fun `float and double PCM paths match 16-bit PCM loudness calculation`() {
        val sampleRate = 48000
        val totalFrames = sampleRate * 2
        val pcm16 = ShortArray(totalFrames * 2)
        val pcmFloat = FloatArray(totalFrames * 2)
        val pcmDouble = DoubleArray(totalFrames * 2)
        for (i in 0 until totalFrames) {
            val s = 0.25 * sin(2.0 * PI * 1000.0 * i / sampleRate)
            val s16 = (s * 32768.0).toInt().toShort()
            pcm16[i * 2] = s16
            pcm16[i * 2 + 1] = s16
            pcmFloat[i * 2] = s.toFloat()
            pcmFloat[i * 2 + 1] = s.toFloat()
            pcmDouble[i * 2] = s
            pcmDouble[i * 2 + 1] = s
        }

        val r16 = ReplayGainScanner.LoudnessAccumulator(sampleRate, 2).apply { processInterleavedPcm16(pcm16) }.finish()
        val rFloat = ReplayGainScanner.LoudnessAccumulator(sampleRate, 2).apply { processInterleavedFloat(pcmFloat) }.finish()
        val rDouble = ReplayGainScanner.LoudnessAccumulator(sampleRate, 2).apply { processInterleavedDouble(pcmDouble) }.finish()

        assertNotNull(r16)
        assertNotNull(rFloat)
        assertNotNull(rDouble)
        assertTrue(kotlin.math.abs(r16!!.trackGain - rFloat!!.trackGain) < 0.05f)
        assertTrue(kotlin.math.abs(r16.trackGain - rDouble!!.trackGain) < 0.05f)
    }

    @Test
    fun `pure silence returns null`() {
        val acc = ReplayGainScanner.LoudnessAccumulator(48000, channelCount = 2)
        acc.processInterleavedPcm16(ShortArray(48000 * 2))
        assertNull(acc.finish())
    }

    @Test
    fun `resolveIsOpus detects opus from fileName even when MediaStore URI has numeric segment`() {
        assertTrue(
            ReplayGainScanner.resolveIsOpus(
                fileName = "/storage/emulated/0/Music/Track.opus",
                uriLastSegmentOrPath = "12345",
                mimeType = "audio/ogg"
            )
        )
        assertTrue(
            ReplayGainScanner.resolveIsOpus(
                fileName = null,
                uriLastSegmentOrPath = "12345",
                mimeType = "audio/opus"
            )
        )
        assertFalse(
            ReplayGainScanner.resolveIsOpus(
                fileName = "/storage/emulated/0/Music/Track.flac",
                uriLastSegmentOrPath = "12345",
                mimeType = "audio/flac"
            )
        )
    }

    @Test
    fun `isUntaggedForReplayGain treats empty as untagged and explicit 0 dB or album gain as tagged`() {
        assertTrue(ReplayGainScanManager.isUntaggedForReplayGain(ReplayGain.Empty))
        assertFalse(
            ReplayGainScanManager.isUntaggedForReplayGain(
                ReplayGain(
                    albumGain = 0f,
                    trackGain = 0f,
                    albumPeak = 1f,
                    trackPeak = 1f,
                    hasAlbumGain = false,
                    hasTrackGain = true
                )
            )
        )
        assertFalse(
            ReplayGainScanManager.isUntaggedForReplayGain(
                ReplayGain(
                    albumGain = -4.2f,
                    trackGain = 0f,
                    albumPeak = 1f,
                    trackPeak = 1f,
                    hasAlbumGain = true,
                    hasTrackGain = false
                )
            )
        )
    }

    @Test
    fun `NaN and infinite float or double samples do not poison loudness calculation`() {
        val sampleRate = 48000
        val totalFrames = sampleRate * 2
        val pcmFloat = FloatArray(totalFrames * 2)
        val pcmDouble = DoubleArray(totalFrames * 2)
        for (i in 0 until totalFrames) {
            val s = 0.25 * sin(2.0 * PI * 1000.0 * i / sampleRate)
            pcmFloat[i * 2] = s.toFloat()
            pcmFloat[i * 2 + 1] = s.toFloat()
            pcmDouble[i * 2] = s
            pcmDouble[i * 2 + 1] = s
        }
        pcmFloat[100] = Float.NaN
        pcmFloat[101] = Float.POSITIVE_INFINITY
        pcmDouble[100] = Double.NaN
        pcmDouble[101] = Double.NEGATIVE_INFINITY

        val rFloat = ReplayGainScanner.LoudnessAccumulator(sampleRate, 2)
            .apply { processInterleavedFloat(pcmFloat) }
            .finish()
        val rDouble = ReplayGainScanner.LoudnessAccumulator(sampleRate, 2)
            .apply { processInterleavedDouble(pcmDouble) }
            .finish()

        assertNotNull(rFloat)
        assertNotNull(rDouble)
        assertTrue(rFloat!!.trackGain.isFinite())
        assertTrue(rDouble!!.trackGain.isFinite())
    }

    @Test
    fun `7_1 surround ignores LFE channel 3 energy`() {
        val sampleRate = 48000
        val totalFrames = sampleRate
        val channels = 8
        val lfeOnly = FloatArray(totalFrames * channels)
        for (i in 0 until totalFrames) {
            lfeOnly[i * channels + 3] = (0.8 * sin(2.0 * PI * 80.0 * i / sampleRate)).toFloat()
        }

        val result = ReplayGainScanner.LoudnessAccumulator(sampleRate, channels)
            .apply { processInterleavedFloat(lfeOnly) }
            .finish()

        assertNull("LFE-only 7.1 signal should have zero weighted loudness", result)
    }
}
