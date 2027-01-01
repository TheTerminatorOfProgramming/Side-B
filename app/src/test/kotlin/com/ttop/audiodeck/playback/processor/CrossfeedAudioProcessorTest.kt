package com.ttop.audiodeck.playback.processor

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.ttop.audiodeck.core.model.equalizer.CrossfeedMode
import com.ttop.audiodeck.core.model.equalizer.TempoState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

class CrossfeedAudioProcessorTest {

    @Test
    fun `off mode passes stereo pcm16 samples through bit-exactly`() {
        val processor = CrossfeedAudioProcessor(CrossfeedMode.Off)
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val frames = 128
        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
        val expected = ShortArray(frames * 2) { idx -> ((idx * 313) % 30000 - 15000).toShort() }
        expected.forEach { input.putShort(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(frames * 4, output.remaining())
        for (i in expected.indices) {
            assertEquals("Sample mismatch at $i", expected[i], output.short)
        }
    }

    @Test
    fun `mono signal maintains exact unity gain across all BS2B presets`() {
        val presets = listOf(CrossfeedMode.Default, CrossfeedMode.CMoy, CrossfeedMode.JMeier)
        for (mode in presets) {
            val processor = CrossfeedAudioProcessor(mode)
            processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
            processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

            val frames = 4800 // 100 ms to settle ramp + filter
            val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
            repeat(frames) {
                input.putShort(12000)
                input.putShort(12000)
            }
            input.flip()

            processor.queueInput(input)
            val output = processor.getOutput().order(ByteOrder.nativeOrder())
            var lastL = 0
            var lastR = 0
            while (output.hasRemaining()) {
                lastL = output.short.toInt()
                lastR = output.short.toInt()
            }
            assertEquals("Left mono unity failed for $mode", 12000.0, lastL.toDouble(), 25.0)
            assertEquals("Right mono unity failed for $mode", 12000.0, lastR.toDouble(), 25.0)
        }
    }

    @Test
    fun `dc left-only signal produces exact BS2B feed attenuation ratio on right channel`() {
        val presets = listOf(CrossfeedMode.Default, CrossfeedMode.CMoy, CrossfeedMode.JMeier)
        for (mode in presets) {
            val processor = CrossfeedAudioProcessor(mode)
            processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
            processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

            val frames = 9600 // 200 ms for DC steady state
            val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
            repeat(frames) {
                input.putShort(20000)
                input.putShort(0)
            }
            input.flip()

            processor.queueInput(input)
            val output = processor.getOutput().order(ByteOrder.nativeOrder())
            var lastL = 0.0
            var lastR = 0.0
            while (output.hasRemaining()) {
                lastL = output.short.toDouble()
                lastR = output.short.toDouble()
            }

            assertTrue("Expected positive crossfeed into right channel for $mode", lastR > 1000.0)
            val measuredFeedDb = 20.0 * log10(lastL / lastR)
            assertEquals(
                "DC feed dB mismatch for $mode",
                mode.feedDb.toDouble(),
                measuredFeedDb,
                0.2
            )
            // Sum of L + R equals original 20000 (unity mono preservation)
            assertEquals(20000.0, lastL + lastR, 30.0)
        }
    }

    @Test
    fun `high frequency stereo signal preserves separation while low frequency crossfeeds strongly`() {
        fun measureRightRmsForLeftSine(freqHz: Double): Double {
            val processor = CrossfeedAudioProcessor(CrossfeedMode.Default)
            val sr = 48000
            processor.configure(AudioProcessor.AudioFormat(sr, 2, C.ENCODING_PCM_16BIT))
            processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

            val frames = 9600
            val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
            for (n in 0 until frames) {
                val sample = (16000.0 * sin(2.0 * PI * freqHz * n / sr)).toInt().toShort()
                input.putShort(sample)
                input.putShort(0)
            }
            input.flip()
            processor.queueInput(input)
            val out = processor.getOutput().order(ByteOrder.nativeOrder())

            // Measure second half after ramp & filter settle
            var sumSq = 0.0
            var count = 0
            for (n in 0 until frames) {
                out.short // L
                val r = out.short.toDouble()
                if (n >= frames / 2) {
                    sumSq += r * r
                    count++
                }
            }
            return sqrt(sumSq / count)
        }

        val lowFreqCrossfeedRms = measureRightRmsForLeftSine(120.0)
        val highFreqCrossfeedRms = measureRightRmsForLeftSine(8000.0)
        assertTrue(
            "Expected low-freq crossfeed ($lowFreqCrossfeedRms) >> high-freq crossfeed ($highFreqCrossfeedRms)",
            lowFreqCrossfeedRms > highFreqCrossfeedRms * 4.0
        )
    }

    @Test
    fun `full scale stereo input does not clip in pcm float mode`() {
        val processor = CrossfeedAudioProcessor(CrossfeedMode.Default)
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val frames = 2400
        val input = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.nativeOrder())
        repeat(frames) { idx ->
            val v = if (idx % 2 == 0) 1.0f else -1.0f
            input.putFloat(v)
            input.putFloat(-v)
        }
        input.flip()

        processor.queueInput(input)
        val out = processor.getOutput().order(ByteOrder.nativeOrder())
        while (out.hasRemaining()) {
            val s = out.float
            assertTrue("Sample clipped: $s", abs(s) <= 1.0001f)
        }
    }

    @Test
    fun `tempo state semitone and 432hz tuning math are accurate`() {
        val defaultState = TempoState.Unspecified.copy(speed = 1f, pitch = 1f, isFixedPitch = false)
        assertEquals(0f, defaultState.semitones, 0.001f)
        assertEquals(440f, defaultState.tuningHz, 0.05f)

        val upOctave = TempoState.semitonesToPitch(12f)
        assertEquals(2.0f, upOctave, 0.0001f)
        assertEquals(12f, TempoState.pitchToSemitones(upOctave), 0.001f)

        val downOctave = TempoState.semitonesToPitch(-12f)
        assertEquals(0.5f, downOctave, 0.0001f)

        val tuning432 = TempoState.Unspecified.copy(
            speed = 1f,
            pitch = TempoState.TUNING_432_HZ_PITCH,
            isFixedPitch = false
        )
        assertEquals(432f, tuning432.tuningHz, 0.05f)
        assertEquals(-0.3177f, tuning432.semitones, 0.01f)
    }
}
