package com.ttop.audiodeck.playback.processor

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class MonoAndClipGuardProcessorTest {

    @Test
    fun `mono downmix disabled passes stereo pcm16 samples bit-exactly`() {
        val processor = MonoDownmixAudioProcessor(initialEnabled = false)
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val frames = 128
        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
        val expected = ShortArray(frames * 2) { idx -> if (idx % 2 == 0) 14000 else -6000 }
        expected.forEach { input.putShort(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(frames * 4, output.remaining())
        for (i in expected.indices) {
            assertEquals("Mismatch at sample $i", expected[i], output.short)
        }
    }

    @Test
    fun `mono downmix enabled averages left and right channels equally after ramp`() {
        val processor = MonoDownmixAudioProcessor(initialEnabled = true)
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val frames = 2400 // 50ms > 10ms ramp
        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
        repeat(frames) {
            input.putShort(20000)
            input.putShort(-4000)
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

        // (20000 + (-4000)) / 2 = 8000
        assertEquals(8000.0, lastL.toDouble(), 15.0)
        assertEquals(8000.0, lastR.toDouble(), 15.0)
        assertEquals(lastL, lastR)
    }

    @Test
    fun `clip guard disabled passes float samples bit-exactly even above full scale`() {
        val processor = ClipGuardAudioProcessor(initialEnabled = false)
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val frames = 64
        val input = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.nativeOrder())
        repeat(frames) {
            input.putFloat(1.35f)
            input.putFloat(-1.25f)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(frames * 8, output.remaining())
        repeat(frames) {
            assertEquals(1.35f, output.float, 0f)
            assertEquals(-1.25f, output.float, 0f)
        }
    }

    @Test
    fun `clip guard leaves quiet signals untouched below knee threshold`() {
        val processor = ClipGuardAudioProcessor(initialEnabled = true)
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val frames = 512
        val input = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.nativeOrder())
        repeat(frames) {
            input.putFloat(0.45f)
            input.putFloat(-0.30f)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.getOutput().order(ByteOrder.nativeOrder())
        var lastL = 0f
        var lastR = 0f
        while (output.hasRemaining()) {
            lastL = output.float
            lastR = output.float
        }
        assertEquals(0.45f, lastL, 1e-4f)
        assertEquals(-0.30f, lastR, 1e-4f)
        assertEquals(0f, processor.gainReductionDb, 1e-3f)
    }

    @Test
    fun `clip guard attenuates hot overloaded float signal below ceiling and reports gain reduction`() {
        val processor = ClipGuardAudioProcessor(initialEnabled = true)
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val frames = 1024
        val input = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.nativeOrder())
        repeat(frames) {
            input.putFloat(1.8f)
            input.putFloat(-1.8f)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.getOutput().order(ByteOrder.nativeOrder())
        var maxObserved = 0f
        while (output.hasRemaining()) {
            maxObserved = maxOf(maxObserved, abs(output.float))
        }

        // Ceiling is -0.15 dBFS (~0.9829), strictly below 1.0 full scale
        assertTrue("Expected peak strictly below 0.99, got $maxObserved", maxObserved < 0.99f)
        assertTrue("Expected negative gain reduction in dB, got ${processor.gainReductionDb}", processor.gainReductionDb < -2.0f)
    }
}
