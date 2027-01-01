package com.ttop.audiodeck.playback

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Test

class PersistentStorageResolutionTest {

    @Test
    fun `clamps out-of-bounds or unset index even when queue size matches and clears stale position`() {
        val saved = listOf("a" to 0, "b" to 1, "c" to 2)
        val restored = listOf("a", "b", "c")

        val (unsetIdx, unsetPos) = PersistentStorage.resolveRestoredStartPosition(
            savedIdsAndOrders = saved,
            restoredIds = restored,
            savedStartIndex = C.INDEX_UNSET,
            savedStartPositionMs = 45_000L
        )
        assertEquals(0, unsetIdx)
        assertEquals(C.TIME_UNSET, unsetPos)

        val (highIdx, highPos) = PersistentStorage.resolveRestoredStartPosition(
            savedIdsAndOrders = saved,
            restoredIds = restored,
            savedStartIndex = 99,
            savedStartPositionMs = 45_000L
        )
        assertEquals(2, highIdx)
        assertEquals(C.TIME_UNSET, highPos)
    }

    @Test
    fun `remaps surviving track index and preserves playback position when earlier items were deleted`() {
        val saved = listOf("a" to 0, "b" to 1, "c" to 2)
        val restored = listOf("b", "c")

        val (idx, pos) = PersistentStorage.resolveRestoredStartPosition(
            savedIdsAndOrders = saved,
            restoredIds = restored,
            savedStartIndex = 2,
            savedStartPositionMs = 32_500L
        )
        assertEquals(1, idx)
        assertEquals(32_500L, pos)
    }

    @Test
    fun `falls back to index 0 and resets playback position when saved track was deleted`() {
        val saved = listOf("a" to 0, "b" to 1, "c" to 2)
        val restored = listOf("a", "c")

        val (idx, pos) = PersistentStorage.resolveRestoredStartPosition(
            savedIdsAndOrders = saved,
            restoredIds = restored,
            savedStartIndex = 1,
            savedStartPositionMs = 75_000L
        )
        assertEquals(0, idx)
        assertEquals(C.TIME_UNSET, pos)
    }
}
