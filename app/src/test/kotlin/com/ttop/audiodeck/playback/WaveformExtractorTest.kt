package com.ttop.audiodeck.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class WaveformExtractorTest {

    @Test
    fun `computeRmsPeaks distinguishes louder sections from quiet sections`() {
        val sampleCount = 4000
        val samples = ShortArray(sampleCount) { i ->
            val amplitude = if (i < sampleCount / 2) 3000.0 else 28000.0
            (amplitude * sin(2.0 * PI * 440.0 * i / 44100.0)).toInt().toShort()
        }

        val peaks = WaveformExtractor.computeRmsPeaks(samples, sampleCount, bucketCount = 10)
        assertEquals(10, peaks.size)

        val quietAvg = peaks.slice(0..4).average()
        val loudAvg = peaks.slice(5..9).average()
        assertTrue("Expected loud average ($loudAvg) > quiet average ($quietAvg)", loudAvg > quietAvg * 1.5)
        assertTrue("All peaks should stay within visual bounds", peaks.all { it in 0.14f..1.0f })
    }

    @Test
    fun `normalizePeaks handles silence without NaN`() {
        val peaks = WaveformExtractor.normalizePeaks(FloatArray(16) { 0f }, minHeight = 0.14f)
        assertEquals(16, peaks.size)
        assertTrue(peaks.all { it == 0.14f })
    }

    @Test
    fun `resamplePeaks upsamples and downsamples cleanly`() {
        val input = floatArrayOf(0.2f, 0.8f, 0.4f, 1.0f)

        val upsampled = WaveformExtractor.resamplePeaks(input, targetCount = 10)
        assertEquals(10, upsampled.size)
        assertEquals(0.2f, upsampled.first(), 0.001f)
        assertEquals(1.0f, upsampled.last(), 0.001f)

        val downsampled = WaveformExtractor.resamplePeaks(input, targetCount = 2)
        assertEquals(2, downsampled.size)
        assertTrue(downsampled.all { it in 0.05f..1.0f })
    }

    @Test
    fun `interpolateMissingPeaks heals isolated zero dips while preserving genuine silent runs`() {
        val input = floatArrayOf(0.5f, 0f, 0.9f, 0f, 0f, 0.4f)
        val healed = WaveformExtractor.interpolateMissingPeaks(input)

        assertEquals(0.5f, healed[0], 0.001f)
        assertEquals(0.7f, healed[1], 0.001f)
        assertEquals(0.9f, healed[2], 0.001f)
        assertEquals(0f, healed[3], 0.001f)
        assertEquals(0f, healed[4], 0.001f)
        assertEquals(0.4f, healed[5], 0.001f)
    }

    @Test
    fun `normalizePeaks and resamplePeaks sanitize NaN and infinite values`() {
        val raw = floatArrayOf(0.2f, Float.NaN, 0.8f, Float.POSITIVE_INFINITY, 0.5f)
        val normalized = WaveformExtractor.normalizePeaks(raw, minHeight = 0.14f)

        assertEquals(raw.size, normalized.size)
        assertTrue(normalized.all { it.isFinite() && it in 0.14f..1.0f })

        val dirtyPeaks = floatArrayOf(Float.NaN, 0.6f, Float.NEGATIVE_INFINITY, 0.9f)
        val upsampled = WaveformExtractor.resamplePeaks(dirtyPeaks, targetCount = 8)
        val downsampled = WaveformExtractor.resamplePeaks(dirtyPeaks, targetCount = 2)
        assertTrue(upsampled.all { it.isFinite() && it in 0.05f..1.0f })
        assertTrue(downsampled.all { it.isFinite() && it in 0.05f..1.0f })
    }
}
