package com.ttop.audiodeck.util

import com.ttop.audiodeck.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongPlayCountHelperTest {

    private fun testSong(id: Long, durationMs: Long): Song = Song(
        id = id,
        data = "/music/track_$id.mp3",
        title = "Track $id",
        trackNumber = 1,
        year = 2026,
        size = 1024L,
        duration = durationMs,
        dateAdded = 0L,
        rawDateModified = 0L,
        albumId = 1L,
        albumName = "Album",
        artistId = 1L,
        artistName = "Artist",
        albumArtistName = null,
        genreName = null
    )

    @Test
    fun `transitionTo ignores empty song and zero duration songs`() {
        val helper = SongPlayCountHelper()
        val first = testSong(id = 1L, durationMs = 0L)

        val initial = helper.transitionTo(first, isPlaying = true)
        assertEquals(Song.emptySong, initial.previousSong)
        assertFalse(initial.shouldBumpPlayCount)

        Thread.sleep(20L)
        val next = helper.transitionTo(testSong(id = 2L, durationMs = 40L), isPlaying = true)
        assertEquals(first, next.previousSong)
        assertFalse(next.shouldBumpPlayCount)
    }

    @Test
    fun `transitionTo bumps play count after more than half duration elapsed`() {
        val helper = SongPlayCountHelper()
        val songA = testSong(id = 10L, durationMs = 60L)
        val songB = testSong(id = 20L, durationMs = 60_000L)

        helper.transitionTo(songA, isPlaying = true)
        Thread.sleep(50L)

        val transitionAtoB = helper.transitionTo(songB, isPlaying = true)
        assertEquals(songA, transitionAtoB.previousSong)
        assertTrue(transitionAtoB.shouldBumpPlayCount)
        assertEquals(songB, helper.song)

        val immediateSkip = helper.transitionTo(Song.emptySong, isPlaying = false)
        assertEquals(songB, immediateSkip.previousSong)
        assertFalse(immediateSkip.shouldBumpPlayCount)
    }
}
