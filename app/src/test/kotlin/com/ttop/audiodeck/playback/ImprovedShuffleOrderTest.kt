package com.ttop.audiodeck.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(UnstableApi::class)
class ImprovedShuffleOrderTest {

    private fun traverseForward(order: ImprovedShuffleOrder): List<Int> {
        val result = mutableListOf<Int>()
        var current = order.firstIndex
        while (current != C.INDEX_UNSET) {
            result.add(current)
            current = order.getNextIndex(current)
        }
        return result
    }

    private fun traverseBackward(order: ImprovedShuffleOrder): List<Int> {
        val result = mutableListOf<Int>()
        var current = order.lastIndex
        while (current != C.INDEX_UNSET) {
            result.add(current)
            current = order.getPreviousIndex(current)
        }
        return result
    }

    @Test
    fun `empty shuffle order reports unset indices`() {
        val order = ImprovedShuffleOrder(firstIndex = 0, length = 0, randomSeed = 42L)

        assertEquals(0, order.length)
        assertEquals(C.INDEX_UNSET, order.firstIndex)
        assertEquals(C.INDEX_UNSET, order.lastIndex)
    }

    @Test
    fun `firstIndex is placed at front and traversal visits every item exactly once`() {
        val order = ImprovedShuffleOrder(firstIndex = 4, length = 10, randomSeed = 12345L)
        val forward = traverseForward(order)
        val backward = traverseBackward(order)

        assertEquals(10, order.length)
        assertEquals(4, order.firstIndex)
        assertEquals(10, forward.size)
        assertEquals((0 until 10).toSet(), forward.toSet())
        assertEquals(forward.reversed(), backward)
    }

    @Test
    fun `cloneAndInsert into empty order honors staged playerIndex`() {
        val empty = ImprovedShuffleOrder(firstIndex = 0, length = 0, randomSeed = 99L)
        empty.playerIndex = 3

        val populated = empty.cloneAndInsert(0, 6) as ImprovedShuffleOrder
        assertEquals(6, populated.length)
        assertEquals(3, populated.firstIndex)
        assertEquals((0 until 6).toSet(), traverseForward(populated).toSet())
    }

    @Test
    fun `cloneAndInsert into non-empty order maintains valid permutation`() {
        val base = ImprovedShuffleOrder(firstIndex = 1, length = 5, randomSeed = 7L)
        val expanded = base.cloneAndInsert(insertionIndex = 2, insertionCount = 3) as ImprovedShuffleOrder

        assertEquals(8, expanded.length)
        val forward = traverseForward(expanded)
        assertEquals(8, forward.size)
        assertEquals((0 until 8).toSet(), forward.toSet())
    }

    @Test
    fun `cloneAndRemove shrinks order and re-indexes remaining elements`() {
        val base = ImprovedShuffleOrder(firstIndex = 0, length = 6, randomSeed = 55L)
        val shrunk = base.cloneAndRemove(indexFrom = 2, indexToExclusive = 4) as ImprovedShuffleOrder

        assertEquals(4, shrunk.length)
        val forward = traverseForward(shrunk)
        assertEquals(4, forward.size)
        assertEquals((0 until 4).toSet(), forward.toSet())
    }

    @Test
    fun `cloneAndClear produces empty shuffle order`() {
        val base = ImprovedShuffleOrder(firstIndex = 2, length = 5, randomSeed = 11L)
        val cleared = base.cloneAndClear()

        assertEquals(0, cleared.length)
        assertEquals(C.INDEX_UNSET, cleared.firstIndex)
        assertEquals(C.INDEX_UNSET, cleared.lastIndex)
    }

    @Test
    fun `serialized order JSON round-trip preserves exact sequence`() {
        val original = ImprovedShuffleOrder(firstIndex = 5, length = 12, randomSeed = 2026L)
        val json = ImprovedShuffleOrder.SerializedOrder.serializedFromOrder(original).toString()
        val restored = ImprovedShuffleOrder.SerializedOrder.serializedFromJson(json).toShuffleOrder()

        assertEquals(traverseForward(original), traverseForward(restored))
        assertEquals(traverseBackward(original), traverseBackward(restored))
    }

    @Test
    fun `serialized order without data requires firstIndex and length`() {
        val emptyData = ImprovedShuffleOrder.SerializedOrder(data = null, seed = 77L)

        assertThrows(IllegalArgumentException::class.java) {
            emptyData.toShuffleOrder()
        }

        val rebuilt = emptyData.toShuffleOrder(firstIndex = 2, length = 5)
        assertEquals(5, rebuilt.length)
        assertEquals(2, rebuilt.firstIndex)
        assertTrue(traverseForward(rebuilt).size == 5)
    }

    @Test
    fun `cloneAndMove handles single-item moves and preserves valid permutation`() {
        val base = ImprovedShuffleOrder(firstIndex = 0, length = 6, randomSeed = 101L)
        val moved = base.cloneAndMove(indexFrom = 1, indexToExclusive = 2, newIndexFrom = 4) as ImprovedShuffleOrder

        val forward = traverseForward(moved)
        assertEquals(6, moved.length)
        assertEquals(6, forward.size)
        assertEquals((0 until 6).toSet(), forward.toSet())
        assertEquals(forward.reversed(), traverseBackward(moved))
    }

    @Test
    fun `cloneAndMove handles multi-item range moves forward and backward`() {
        val base = ImprovedShuffleOrder(firstIndex = 2, length = 8, randomSeed = 202L)

        val movedForward = base.cloneAndMove(indexFrom = 1, indexToExclusive = 4, newIndexFrom = 5) as ImprovedShuffleOrder
        val forwardList = traverseForward(movedForward)
        assertEquals(8, movedForward.length)
        assertEquals(8, forwardList.size)
        assertEquals((0 until 8).toSet(), forwardList.toSet())
        assertEquals(forwardList.reversed(), traverseBackward(movedForward))

        val movedBackward = base.cloneAndMove(indexFrom = 4, indexToExclusive = 7, newIndexFrom = 1) as ImprovedShuffleOrder
        val backwardList = traverseForward(movedBackward)
        assertEquals(8, movedBackward.length)
        assertEquals(8, backwardList.size)
        assertEquals((0 until 8).toSet(), backwardList.toSet())
        assertEquals(backwardList.reversed(), traverseBackward(movedBackward))
    }

    @Test
    fun `isValidPermutation and SerializedOrder reject out-of-range and duplicate indices`() {
        assertTrue(ImprovedShuffleOrder.isValidPermutation(intArrayOf(2, 0, 1), expectedSize = 3))
        assertTrue(ImprovedShuffleOrder.isValidPermutation(intArrayOf(), expectedSize = 0))
        assertFalse(ImprovedShuffleOrder.isValidPermutation(intArrayOf(0, 1, 5), expectedSize = 3))
        assertFalse(ImprovedShuffleOrder.isValidPermutation(intArrayOf(-1, 0, 1), expectedSize = 3))
        assertFalse(ImprovedShuffleOrder.isValidPermutation(intArrayOf(0, 1, 1), expectedSize = 3))
        assertFalse(ImprovedShuffleOrder.isValidPermutation(intArrayOf(0, 1), expectedSize = 3))

        assertThrows(IllegalArgumentException::class.java) {
            ImprovedShuffleOrder.SerializedOrder(data = intArrayOf(0, 1, 99), seed = 1L)
                .toShuffleOrder(firstIndex = 0, length = 3)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ImprovedShuffleOrder.SerializedOrder(data = intArrayOf(0, 1, 1), seed = 1L)
                .toShuffleOrder(firstIndex = 0, length = 3)
        }
    }
}
