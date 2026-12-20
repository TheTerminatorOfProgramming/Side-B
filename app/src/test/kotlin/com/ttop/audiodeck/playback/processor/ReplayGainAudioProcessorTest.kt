package com.ttop.audiodeck.playback.processor

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.ttop.audiodeck.data.local.ReplayGainTagExtractor
import com.ttop.audiodeck.data.model.replaygain.ReplayGain
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ReplayGainAudioProcessorTest {

    @Test
    fun `explicit 0 dB track tag uses preAmpGain rather than preAmpGainWithoutTag`() {
        val parsed = ReplayGainTagExtractor.parseFromTags(
            mapOf("REPLAYGAIN_TRACK_GAIN" to arrayOf("+0.00 dB"))
        )
        assertTrue(parsed.hasTrackGain)

        val processor = ReplayGainAudioProcessor(
            mode = ReplayGainMode.Track,
            preAmpGain = -2.0f,
            preAmpGainWithoutTag = -6.0f
        )
        processor.submitGain(null, parsed)

        assertEquals(-2.0f, processor.gain, 0.001f)
    }

    @Test
    fun `untagged track uses preAmpGainWithoutTag`() {
        val processor = ReplayGainAudioProcessor(
            mode = ReplayGainMode.Track,
            preAmpGain = -1.0f,
            preAmpGainWithoutTag = -4.5f
        )
        processor.submitGain(null, ReplayGain.Empty)

        assertEquals(-4.5f, processor.gain, 0.001f)
    }

    @Test
    fun `mode Off always returns zero gain`() {
        val processor = ReplayGainAudioProcessor(
            mode = ReplayGainMode.Off,
            preAmpGain = -3.0f,
            preAmpGainWithoutTag = -6.0f
        )
        processor.submitGain(
            null,
            ReplayGain(albumGain = -5f, trackGain = -7f, albumPeak = 0.9f, trackPeak = 0.9f)
        )

        assertEquals(0f, processor.gain, 0.0001f)
    }

    @Test
    fun `reset clears previously submitted gain`() {
        val processor = ReplayGainAudioProcessor(
            mode = ReplayGainMode.Track,
            preAmpGain = 0f,
            preAmpGainWithoutTag = -3.0f
        )
        processor.submitGain(
            null,
            ReplayGain(albumGain = 0f, trackGain = -8.0f, albumPeak = 1f, trackPeak = 1f)
        )
        assertEquals(-8.0f, processor.gain, 0.001f)

        processor.reset()
        assertEquals(-3.0f, processor.gain, 0.001f)
    }

    @Test
    fun `unity gain performs bit-exact bypass and negative gain attenuates PCM16`() {
        val processor = ReplayGainAudioProcessor(mode = ReplayGainMode.Off)
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val input = ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder()).apply {
            putShort(10000)
            putShort(-10000)
            putShort(20000)
            putShort(-20000)
            flip()
        }
        processor.queueInput(input)
        val bypassed = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(10000.toShort(), bypassed.short)
        assertEquals((-10000).toShort(), bypassed.short)

        // Now configure -6.0206 dB (~0.5x linear) and flush so ramp snaps to target
        processor.mode = ReplayGainMode.Track
        processor.preAmpGainWithoutTag = -6.0206f
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val input2 = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
            putShort(10000)
            putShort(-10000)
            flip()
        }
        processor.queueInput(input2)
        val scaled = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(5000.0, scaled.short.toDouble(), 5.0)
        assertEquals(-5000.0, scaled.short.toDouble(), 5.0)
    }
}
