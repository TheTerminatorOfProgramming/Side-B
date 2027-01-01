package com.ttop.audiodeck.playback

import androidx.media3.common.C
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossfadeManagerTest {

    @Test
    fun `resolveCrossfadeTargetIndex returns valid next index and rejects invalid queue mutations`() {
        assertEquals(2, CrossfadeManager.resolveCrossfadeTargetIndex(nextIndex = 2, currentIndex = 1, mediaItemCount = 5))
        assertEquals(0, CrossfadeManager.resolveCrossfadeTargetIndex(nextIndex = 0, currentIndex = 4, mediaItemCount = 5))
        assertEquals(C.INDEX_UNSET, CrossfadeManager.resolveCrossfadeTargetIndex(nextIndex = C.INDEX_UNSET, currentIndex = 0, mediaItemCount = 3))
        assertEquals(C.INDEX_UNSET, CrossfadeManager.resolveCrossfadeTargetIndex(nextIndex = 3, currentIndex = 1, mediaItemCount = 3))
        assertEquals(C.INDEX_UNSET, CrossfadeManager.resolveCrossfadeTargetIndex(nextIndex = 1, currentIndex = 1, mediaItemCount = 3))
        assertEquals(C.INDEX_UNSET, CrossfadeManager.resolveCrossfadeTargetIndex(nextIndex = 0, currentIndex = 0, mediaItemCount = 1))
    }

    @Test
    fun `shouldTriggerCrossfade returns true when approaching end of eligible track`() {
        assertTrue(
            CrossfadeManager.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isCrossfading = false,
                pauseAtEndOfMediaItems = false,
                repeatMode = Player.REPEAT_MODE_OFF,
                durationMs = 180_000L,
                positionMs = 176_000L,
                fadeDurationMs = 5_000L,
                currentIndex = 0,
                nextIndex = 1,
                lastCrossfadedFromIndex = -1
            )
        )
    }

    @Test
    fun `shouldTriggerCrossfade returns false when pauseAtEndOfMediaItems is true`() {
        assertFalse(
            CrossfadeManager.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isCrossfading = false,
                pauseAtEndOfMediaItems = true,
                repeatMode = Player.REPEAT_MODE_OFF,
                durationMs = 180_000L,
                positionMs = 177_000L,
                fadeDurationMs = 5_000L,
                currentIndex = 0,
                nextIndex = 1,
                lastCrossfadedFromIndex = -1
            )
        )
    }

    @Test
    fun `shouldTriggerCrossfade returns false under REPEAT_MODE_ONE or self-transition`() {
        assertFalse(
            CrossfadeManager.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isCrossfading = false,
                pauseAtEndOfMediaItems = false,
                repeatMode = Player.REPEAT_MODE_ONE,
                durationMs = 180_000L,
                positionMs = 177_000L,
                fadeDurationMs = 5_000L,
                currentIndex = 0,
                nextIndex = 0,
                lastCrossfadedFromIndex = -1
            )
        )
        assertFalse(
            CrossfadeManager.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isCrossfading = false,
                pauseAtEndOfMediaItems = false,
                repeatMode = Player.REPEAT_MODE_ALL,
                durationMs = 180_000L,
                positionMs = 177_000L,
                fadeDurationMs = 5_000L,
                currentIndex = 0,
                nextIndex = 0,
                lastCrossfadedFromIndex = -1
            )
        )
    }

    @Test
    fun `shouldTriggerCrossfade returns false when no next track, too short, or already crossfaded`() {
        assertFalse(
            CrossfadeManager.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isCrossfading = false,
                pauseAtEndOfMediaItems = false,
                repeatMode = Player.REPEAT_MODE_OFF,
                durationMs = 180_000L,
                positionMs = 177_000L,
                fadeDurationMs = 5_000L,
                currentIndex = 0,
                nextIndex = C.INDEX_UNSET,
                lastCrossfadedFromIndex = -1
            )
        )
        assertFalse(
            CrossfadeManager.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isCrossfading = false,
                pauseAtEndOfMediaItems = false,
                repeatMode = Player.REPEAT_MODE_OFF,
                durationMs = 6_000L,
                positionMs = 4_000L,
                fadeDurationMs = 5_000L,
                currentIndex = 0,
                nextIndex = 1,
                lastCrossfadedFromIndex = -1
            )
        )
        assertFalse(
            CrossfadeManager.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isCrossfading = false,
                pauseAtEndOfMediaItems = false,
                repeatMode = Player.REPEAT_MODE_OFF,
                durationMs = 180_000L,
                positionMs = 177_000L,
                fadeDurationMs = 5_000L,
                currentIndex = 0,
                nextIndex = 1,
                lastCrossfadedFromIndex = 0
            )
        )
    }

    @Test
    fun `shouldAbortCrossfadeOnState aborts on idle, ended, or player error`() {
        assertTrue(CrossfadeManager.shouldAbortCrossfadeOnState(Player.STATE_IDLE, hasError = false))
        assertTrue(CrossfadeManager.shouldAbortCrossfadeOnState(Player.STATE_ENDED, hasError = false))
        assertTrue(CrossfadeManager.shouldAbortCrossfadeOnState(Player.STATE_READY, hasError = true))
        assertTrue(CrossfadeManager.shouldAbortCrossfadeOnState(Player.STATE_BUFFERING, hasError = true))
        assertFalse(CrossfadeManager.shouldAbortCrossfadeOnState(Player.STATE_READY, hasError = false))
        assertFalse(CrossfadeManager.shouldAbortCrossfadeOnState(Player.STATE_BUFFERING, hasError = false))
    }
}
