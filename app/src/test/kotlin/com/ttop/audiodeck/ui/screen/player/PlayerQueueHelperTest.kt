package com.ttop.audiodeck.ui.screen.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerQueueHelperTest {

    @Test
    fun `resolveMoveToNextTargetPosition handles items before, after, and when current is last`() {
        // Queue [A, B, C, D], current=2 (C): moving A (0) -> target 2 yields [B, C, A, D]
        assertEquals(2, resolveMoveToNextTargetPosition(fromPosition = 0, currentPosition = 2, queueSize = 4))
        // Queue [A, B, C, D], current=3 (D, last track): moving A (0) -> target 3 yields [B, C, D, A]
        assertEquals(3, resolveMoveToNextTargetPosition(fromPosition = 0, currentPosition = 3, queueSize = 4))
        // Queue [A, B, C, D, E], current=1 (B): moving E (4) -> target 2 yields [A, B, E, C, D]
        assertEquals(2, resolveMoveToNextTargetPosition(fromPosition = 4, currentPosition = 1, queueSize = 5))
        // Already directly after current: no-op
        assertEquals(-1, resolveMoveToNextTargetPosition(fromPosition = 3, currentPosition = 2, queueSize = 4))
        // Moving currently playing track: no-op
        assertEquals(-1, resolveMoveToNextTargetPosition(fromPosition = 2, currentPosition = 2, queueSize = 4))
        // Single-item queue or out of bounds: no-op
        assertEquals(-1, resolveMoveToNextTargetPosition(fromPosition = 0, currentPosition = 0, queueSize = 1))
        assertEquals(-1, resolveMoveToNextTargetPosition(fromPosition = -1, currentPosition = 0, queueSize = 4))
        assertEquals(-1, resolveMoveToNextTargetPosition(fromPosition = 0, currentPosition = 4, queueSize = 4))
    }
}
