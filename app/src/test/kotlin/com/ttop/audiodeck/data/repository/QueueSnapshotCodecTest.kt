package com.ttop.audiodeck.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueSnapshotCodecTest {

    @Test
    fun `encode and decode song ids round-trips order and duplicates`() {
        val ids = listOf(101L, 5L, 42L, 5L, 999999999L)
        val encoded = QueueSnapshotCodec.encodeSongIds(ids)
        val decoded = QueueSnapshotCodec.decodeSongIds(encoded)
        assertEquals(ids, decoded)
    }

    @Test
    fun `decode handles empty or malformed json safely`() {
        assertTrue(QueueSnapshotCodec.decodeSongIds("").isEmpty())
        assertTrue(QueueSnapshotCodec.decodeSongIds("[]").isEmpty())
        assertEquals(listOf(7L, 9L), QueueSnapshotCodec.decodeSongIds("[ 7, bad, 9 ]"))
    }

    @Test
    fun `resolveRestoredQueue remaps active index and keeps exact playback position when earlier track is removed`() {
        val available = mapOf(
            2L to "Track B",
            3L to "Track C",
            4L to "Track D"
        )
        // Original queue was [1, 2, 3, 4], active was index 2 ("Track C") at 74_500ms.
        // Track 1 is now missing from library.
        val resolved = QueueSnapshotCodec.resolveRestoredQueue(
            savedIds = listOf(1L, 2L, 3L, 4L),
            savedIndex = 2,
            savedPositionMs = 74_500L,
            availableById = available
        )

        assertEquals(listOf("Track B", "Track C", "Track D"), resolved.items)
        assertEquals(1, resolved.resolvedIndex)
        assertEquals(74_500L, resolved.resolvedPositionMs)
        assertEquals(1, resolved.missingCount)
    }

    @Test
    fun `resolveRestoredQueue resets playback position to 0 when active track itself was deleted`() {
        val available = mapOf(
            1L to "Track A",
            3L to "Track C"
        )
        // Original active track was index 1 (id=2), which was deleted
        val resolved = QueueSnapshotCodec.resolveRestoredQueue(
            savedIds = listOf(1L, 2L, 3L),
            savedIndex = 1,
            savedPositionMs = 55_000L,
            availableById = available
        )

        assertEquals(listOf("Track A", "Track C"), resolved.items)
        assertEquals(1, resolved.resolvedIndex) // advances cleanly to next surviving track ("Track C")
        assertEquals(0L, resolved.resolvedPositionMs)
        assertEquals(1, resolved.missingCount)
    }

    @Test
    fun `resolveRestoredQueue returns empty when no tracks remain in library`() {
        val resolved = QueueSnapshotCodec.resolveRestoredQueue(
            savedIds = listOf(10L, 20L),
            savedIndex = 0,
            savedPositionMs = 12_000L,
            availableById = emptyMap<Long, String>()
        )

        assertTrue(resolved.items.isEmpty())
        assertEquals(0, resolved.resolvedIndex)
        assertEquals(0L, resolved.resolvedPositionMs)
        assertEquals(2, resolved.missingCount)
    }
}
