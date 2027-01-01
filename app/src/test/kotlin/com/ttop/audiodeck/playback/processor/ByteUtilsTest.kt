package com.ttop.audiodeck.playback.processor

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class ByteUtilsTest {

    private val allEncodings = listOf(
        C.ENCODING_PCM_8BIT,
        C.ENCODING_PCM_16BIT,
        C.ENCODING_PCM_16BIT_BIG_ENDIAN,
        C.ENCODING_PCM_24BIT,
        C.ENCODING_PCM_24BIT_BIG_ENDIAN,
        C.ENCODING_PCM_32BIT,
        C.ENCODING_PCM_32BIT_BIG_ENDIAN,
        C.ENCODING_PCM_FLOAT,
        C.ENCODING_PCM_FLOAT_BIG_ENDIAN
    )

    @Test
    fun `writeSample sanitizes NaN and infinite samples without throwing across all encodings`() {
        val nonFiniteSamples = listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)

        for (encoding in allEncodings) {
            for (sample in nonFiniteSamples) {
                val buffer = ByteBuffer.allocate(8)
                ByteUtils.writeSample(buffer, sample, encoding)
                buffer.flip()
                val readBack = ByteUtils.readSample(buffer, encoding)
                assertTrue("Expected finite sample for encoding=$encoding", readBack.isFinite())
                assertEquals("Expected silent 0.0f for non-finite input in encoding=$encoding", 0.0f, readBack, 1e-6f)
            }
        }
    }

    @Test
    fun `writeSample still clamps finite out-of-range samples for integer PCM`() {
        val buffer = ByteBuffer.allocate(4)
        ByteUtils.writeSample(buffer, 1.5f, C.ENCODING_PCM_16BIT)
        ByteUtils.writeSample(buffer, -1.5f, C.ENCODING_PCM_16BIT)
        buffer.flip()

        assertEquals(Short.MAX_VALUE / ByteUtils.PCM_16BIT_SCALE, ByteUtils.readSample(buffer, C.ENCODING_PCM_16BIT), 1e-5f)
        assertEquals(Short.MIN_VALUE / ByteUtils.PCM_16BIT_SCALE, ByteUtils.readSample(buffer, C.ENCODING_PCM_16BIT), 1e-5f)
    }
}
