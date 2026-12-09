package com.ttop.audiodeck.playback

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MusicVideoPlaybackBridgeTest {

    @Before
    fun setUp() {
        MusicVideoPlaybackBridge.clear()
        MusicVideoPlaybackBridge.clearAllResumePositions()
    }

    @After
    fun tearDown() {
        MusicVideoPlaybackBridge.clear()
        MusicVideoPlaybackBridge.clearAllResumePositions()
    }

    @Test
    fun `updatePlayback activates, buffers, tracks progress, and pauses music video state`() {
        MusicVideoPlaybackBridge.updatePlayback(
            isActive = true,
            isPlaying = true,
            isBuffering = true,
            title = "Bohemian Rhapsody",
            artist = "Queen",
            videoId = "fJ9rUzIMcZQ"
        )

        assertTrue(MusicVideoPlaybackBridge.isActive)
        assertTrue(MusicVideoPlaybackBridge.isPlaying)
        assertTrue(MusicVideoPlaybackBridge.state.value.isBuffering)
        assertEquals("Bohemian Rhapsody", MusicVideoPlaybackBridge.state.value.title)
        assertEquals("Queen", MusicVideoPlaybackBridge.state.value.artist)
        assertEquals("fJ9rUzIMcZQ", MusicVideoPlaybackBridge.state.value.videoId)

        MusicVideoPlaybackBridge.updatePlayback(
            isActive = true,
            isPlaying = true,
            isBuffering = false
        )
        MusicVideoPlaybackBridge.updateProgress(positionMs = 45_000L, durationMs = 355_000L)
        assertFalse(MusicVideoPlaybackBridge.state.value.isBuffering)
        assertEquals(45_000L, MusicVideoPlaybackBridge.state.value.positionMs)
        assertEquals(355_000L, MusicVideoPlaybackBridge.state.value.durationMs)

        MusicVideoPlaybackBridge.updatePlayback(
            isActive = true,
            isPlaying = false,
            isBuffering = false
        )

        assertTrue(MusicVideoPlaybackBridge.isActive)
        assertFalse(MusicVideoPlaybackBridge.isPlaying)
        assertEquals(45_000L, MusicVideoPlaybackBridge.state.value.positionMs)

        MusicVideoPlaybackBridge.updatePlayback(
            isActive = false,
            isPlaying = false
        )

        assertFalse(MusicVideoPlaybackBridge.isActive)
        assertFalse(MusicVideoPlaybackBridge.isPlaying)
        assertEquals("", MusicVideoPlaybackBridge.state.value.title)
        assertEquals(0L, MusicVideoPlaybackBridge.state.value.positionMs)
        // Resume position for the video is preserved after deactivating
        assertEquals(45_000L, MusicVideoPlaybackBridge.getResumePositionMs("fJ9rUzIMcZQ"))
    }

    @Test
    fun `resume position is retained across clear and restored on reactivation until video ends`() {
        val owner = Any()
        MusicVideoPlaybackBridge.registerCommandHandler(owner) {}
        MusicVideoPlaybackBridge.updatePlayback(
            isActive = true,
            isPlaying = true,
            title = "Track A",
            artist = "Artist A",
            videoId = "vid_resume_1"
        )
        MusicVideoPlaybackBridge.updateProgress(positionMs = 92_000L, durationMs = 240_000L)

        // Disposing the WebView clears active playback state but preserves resume position
        MusicVideoPlaybackBridge.clear(owner)
        assertFalse(MusicVideoPlaybackBridge.isActive)
        assertEquals(92_000L, MusicVideoPlaybackBridge.getResumePositionMs("vid_resume_1"))

        // Reactivating the same video immediately restores its saved position
        MusicVideoPlaybackBridge.updatePlayback(
            isActive = true,
            isPlaying = true,
            isBuffering = true,
            title = "Track A",
            artist = "Artist A",
            videoId = "vid_resume_1"
        )
        assertEquals(92_000L, MusicVideoPlaybackBridge.state.value.positionMs)

        // Reaching end of video or marking ended clears the saved resume position
        MusicVideoPlaybackBridge.markVideoEnded("vid_resume_1")
        assertEquals(0L, MusicVideoPlaybackBridge.getResumePositionMs("vid_resume_1"))

        // Progress within the final 2 seconds also resets saved resume position
        MusicVideoPlaybackBridge.updateProgress(positionMs = 239_000L, durationMs = 240_000L)
        assertEquals(0L, MusicVideoPlaybackBridge.getResumePositionMs("vid_resume_1"))
    }

    @Test
    fun `command handler dispatch supports play pause toggle seek and owner-guarded clear`() {
        val ownerA = Any()
        val ownerB = Any()
        val receivedA = mutableListOf<MusicVideoPlaybackBridge.Command>()

        MusicVideoPlaybackBridge.registerCommandHandler(ownerA) { receivedA.add(it) }
        MusicVideoPlaybackBridge.updatePlayback(
            isActive = true,
            isPlaying = true,
            title = "Track A",
            artist = "Artist A",
            videoId = "abc123"
        )

        // Newer owner takes over before older owner disposes
        val receivedB = mutableListOf<MusicVideoPlaybackBridge.Command>()
        MusicVideoPlaybackBridge.registerCommandHandler(ownerB) { receivedB.add(it) }

        // Disposing ownerA must NOT clear ownerB's handler or active state
        MusicVideoPlaybackBridge.clear(ownerA)
        assertTrue(MusicVideoPlaybackBridge.isActive)
        assertTrue(MusicVideoPlaybackBridge.dispatchCommand(MusicVideoPlaybackBridge.Command.TogglePlayPause))
        assertTrue(MusicVideoPlaybackBridge.dispatchCommand(MusicVideoPlaybackBridge.Command.SeekTo(12_000L)))
        assertTrue(receivedA.isEmpty())
        assertEquals(
            listOf(
                MusicVideoPlaybackBridge.Command.TogglePlayPause,
                MusicVideoPlaybackBridge.Command.SeekTo(12_000L)
            ),
            receivedB
        )

        // Disposing ownerB clears everything cleanly
        MusicVideoPlaybackBridge.clear(ownerB)
        assertFalse(MusicVideoPlaybackBridge.isActive)
        assertFalse(MusicVideoPlaybackBridge.dispatchCommand(MusicVideoPlaybackBridge.Command.Play))
    }
}
