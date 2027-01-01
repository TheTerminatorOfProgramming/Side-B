package com.ttop.audiodeck.playback.equalizer.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class DynamicsProcessingEngineTest {

    @Test
    fun `normalizeBandCount preserves supported counts and snaps unsupported counts to nearest supported`() {
        assertEquals(5, DynamicsProcessingEngine.normalizeBandCount(5))
        assertEquals(10, DynamicsProcessingEngine.normalizeBandCount(10))
        assertEquals(15, DynamicsProcessingEngine.normalizeBandCount(15))
        assertEquals(32, DynamicsProcessingEngine.normalizeBandCount(32))

        assertEquals(5, DynamicsProcessingEngine.normalizeBandCount(0))
        assertEquals(5, DynamicsProcessingEngine.normalizeBandCount(-3))
        assertEquals(5, DynamicsProcessingEngine.normalizeBandCount(7))
        assertEquals(10, DynamicsProcessingEngine.normalizeBandCount(8))
        assertEquals(15, DynamicsProcessingEngine.normalizeBandCount(16))
        assertEquals(32, DynamicsProcessingEngine.normalizeBandCount(31))
        assertEquals(32, DynamicsProcessingEngine.normalizeBandCount(64))
    }
}
