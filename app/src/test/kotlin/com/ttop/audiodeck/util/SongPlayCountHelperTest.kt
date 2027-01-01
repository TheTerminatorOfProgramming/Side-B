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

    @Test
    fun `pause while stopped and duplicate start or pause calls keep elapsed time accurate`() {
        var now = 1_000_000L
        val watch = StopWatch(nowMillis = { now })

        // Pausing before ever starting or right after reset must stay 0
        watch.pause()
        assertEquals(0L, watch.elapsedTime)
        watch.reset()
        watch.pause()
        assertEquals(0L, watch.elapsedTime)

        // Duplicate start while running must not discard elapsed time
        watch.start()
        now += 500L
        watch.start()
        now += 300L
        assertEquals(800L, watch.elapsedTime)

        // Duplicate pause while paused must not add idle time
        watch.pause()
        now += 10_000L
        watch.pause()
        assertEquals(800L, watch.elapsedTime)
    }

    @Test
    fun `notifyPlayStateChanged false on paused track never falsely bumps play count`() {
        var now = 5_000_000L
        val helper = SongPlayCountHelper(StopWatch(nowMillis = { now }))
        val song = testSong(id = 42L, durationMs = 180_000L)

        helper.transitionTo(song, isPlaying = false)
        helper.notifyPlayStateChanged(false)
        now += 60_000L
        helper.notifyPlayStateChanged(false)

        assertFalse(helper.shouldBumpPlayCount())
        val result = helper.transitionTo(Song.emptySong, isPlaying = false)
        assertFalse(result.shouldBumpPlayCount)
    }
}
