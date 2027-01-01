package com.ttop.audiodeck.util.m3u

import org.junit.Assert.assertEquals
import org.junit.Test

class M3UWriterTest {

    @Test
    fun `formatM3UDurationSeconds converts milliseconds to integer seconds or -1 for unknown`() {
        assertEquals(215L, M3UWriter.formatM3UDurationSeconds(215_432L))
        assertEquals(0L, M3UWriter.formatM3UDurationSeconds(500L))
        assertEquals(-1L, M3UWriter.formatM3UDurationSeconds(0L))
        assertEquals(-1L, M3UWriter.formatM3UDurationSeconds(-1000L))
    }
}
