package com.ttop.audiodeck.ui.screen.video

import org.junit.Assert.assertEquals
import org.junit.Test

class InlineMusicVideoSeekTest {

    @Test
    fun `computeMusicVideoSeekTargetMs maps tap coordinates proportionally across duration`() {
        assertEquals(0L, computeMusicVideoSeekTargetMs(touchX = 0f, trackWidth = 400f, durationMs = 200_000L))
        assertEquals(50_000L, computeMusicVideoSeekTargetMs(touchX = 100f, trackWidth = 400f, durationMs = 200_000L))
        assertEquals(100_000L, computeMusicVideoSeekTargetMs(touchX = 200f, trackWidth = 400f, durationMs = 200_000L))
        assertEquals(200_000L, computeMusicVideoSeekTargetMs(touchX = 400f, trackWidth = 400f, durationMs = 200_000L))
    }

    @Test
    fun `computeMusicVideoSeekTargetMs clamps out of bounds taps and invalid sizes`() {
        assertEquals(0L, computeMusicVideoSeekTargetMs(touchX = -50f, trackWidth = 400f, durationMs = 200_000L))
        assertEquals(200_000L, computeMusicVideoSeekTargetMs(touchX = 500f, trackWidth = 400f, durationMs = 200_000L))
        assertEquals(0L, computeMusicVideoSeekTargetMs(touchX = 100f, trackWidth = 0f, durationMs = 200_000L))
        assertEquals(0L, computeMusicVideoSeekTargetMs(touchX = 100f, trackWidth = 400f, durationMs = 0L))
    }
}
