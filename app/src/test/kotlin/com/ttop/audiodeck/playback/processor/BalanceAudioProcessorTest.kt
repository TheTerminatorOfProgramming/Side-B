package com.ttop.audiodeck.playback.processor

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class BalanceAudioProcessorTest {

    @Test
    fun `mono stream ramps smoothly back to unity instead of abruptly jumping`() {
        val processor = BalanceAudioProcessor(leftGain = 1.0f, rightGain = 1.0f)
        processor.configure(AudioProcessor.AudioFormat(48000, 1, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        // Move balance off-center so mono target becomes 0.5 and process enough frames to settle.
        processor.setBalance(left = 0.0f, right = 1.0f)
        val settleFrames = 4800 // 100 ms at 48 kHz (10x ramp time constant)
        val settleInput = ByteBuffer.allocateDirect(settleFrames * 2).order(ByteOrder.nativeOrder())
        repeat(settleFrames) { settleInput.putShort(10000) }
        settleInput.flip()
        processor.queueInput(settleInput)
        val settledOut = processor.getOutput().order(ByteOrder.nativeOrder())
        var lastSettledSample: Short = 0
        while (settledOut.hasRemaining()) {
            lastSettledSample = settledOut.short
        }
        assertEquals(5000.0, lastSettledSample.toDouble(), 20.0)

        // Recenter balance to (1.0, 1.0). The first output sample must ramp from ~0.5, not jump to 1.0.
        processor.setBalance(left = 1.0f, right = 1.0f)
        val rampInput = ByteBuffer.allocateDirect(settleFrames * 2).order(ByteOrder.nativeOrder())
        repeat(settleFrames) { rampInput.putShort(10000) }
        rampInput.flip()
        processor.queueInput(rampInput)
        val rampOut = processor.getOutput().order(ByteOrder.nativeOrder())
        val firstSample = rampOut.short
        var lastSample = firstSample
        while (rampOut.hasRemaining()) {
            lastSample = rampOut.short
        }

        assertTrue(
            "Expected first sample after recentering mono balance to ramp from ~5000, got $firstSample",
            firstSample < 6000
        )
        assertEquals(10000.0, lastSample.toDouble(), 20.0)
    }
}
