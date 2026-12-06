package com.ttop.audiodeck.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AbLoopStateTest {

    @Test
    fun `cycles from idle to A to A-B active to cleared`() {
        val s0 = AbLoopState.Empty
        assertFalse(s0.hasStart)
        assertFalse(s0.isActive)

        val s1 = s0.nextState(currentSongId = 42L, positionMs = 15_000L)
        assertTrue(s1.hasStart)
        assertFalse(s1.isActive)
        assertEquals(15_000L, s1.startMs)
        assertNull(s1.endMs)

        val s2 = s1.nextState(currentSongId = 42L, positionMs = 30_000L)
        assertTrue(s2.isActive)
        assertEquals(15_000L, s2.startMs)
        assertEquals(30_000L, s2.endMs)
        assertFalse(s2.shouldLoopBack(42L, 29_999L))
        assertTrue(s2.shouldLoopBack(42L, 30_000L))
        assertFalse(s2.shouldLoopBack(99L, 35_000L))

        val s3 = s2.nextState(currentSongId = 42L, positionMs = 20_000L)
        assertEquals(AbLoopState.Empty, s3)
    }

    @Test
    fun `swaps A and B when second point is earlier than first`() {
        val s1 = AbLoopState.Empty.nextState(currentSongId = 7L, positionMs = 45_000L)
        val s2 = s1.nextState(currentSongId = 7L, positionMs = 12_000L)
        assertTrue(s2.isActive)
        assertEquals(12_000L, s2.startMs)
        assertEquals(45_000L, s2.endMs)
    }

    @Test
    fun `resets when B is too close to A`() {
        val s1 = AbLoopState.Empty.nextState(currentSongId = 7L, positionMs = 10_000L)
        val s2 = s1.nextState(currentSongId = 7L, positionMs = 10_200L)
        assertEquals(AbLoopState.Empty, s2)
    }
}
