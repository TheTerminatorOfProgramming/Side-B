package com.ttop.audiodeck.playback

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackServiceHelperTest {

    @Test
    fun `shouldCountSongSleepTimerTransition counts auto, repeat, and crossfade seek transitions`() {
        assertTrue(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_AUTO,
                isCrossfading = false
            )
        )
        assertTrue(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT,
                isCrossfading = false
            )
        )
        assertTrue(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_SEEK,
                isCrossfading = true
            )
        )
        assertFalse(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_SEEK,
                isCrossfading = false
            )
        )
        assertFalse(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED,
                isCrossfading = false
            )
        )
    }

    @Test
    fun `resolveStopIndexAfterTimelineChange tracks moved items and clears removed items`() {
        assertEquals(
            2,
            PlaybackService.resolveStopIndexAfterTimelineChange(
                currentStopIndex = 2,
                targetMediaId = "song-c",
                mediaIds = listOf("song-a", "song-b", "song-c", "song-d")
            )
        )
        assertEquals(
            1,
            PlaybackService.resolveStopIndexAfterTimelineChange(
                currentStopIndex = 2,
                targetMediaId = "song-c",
                mediaIds = listOf("song-b", "song-c", "song-d")
            )
        )
        assertEquals(
            -1,
            PlaybackService.resolveStopIndexAfterTimelineChange(
                currentStopIndex = 2,
                targetMediaId = "song-c",
                mediaIds = listOf("song-x", "song-y", "song-z")
            )
        )
        assertEquals(
            -1,
            PlaybackService.resolveStopIndexAfterTimelineChange(
                currentStopIndex = 1,
                targetMediaId = null,
                mediaIds = listOf("song-a", "song-b")
            )
        )
    }
}
