package com.ttop.audiodeck.playback.shuffle

import com.ttop.audiodeck.data.model.ExpandedSong
import com.ttop.audiodeck.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShuffleManagerWeightTest {

    @Test
    fun `recentlyAddedWeight converts Unix second dateAdded to milliseconds`() {
        val nowMillis = 1_765_000_000_000L
        val nowSeconds = nowMillis / 1000L
        val addedTodaySeconds = nowSeconds - 3_600L // 1 hour ago
        val addedTenDaysAgoSeconds = nowSeconds - (10L * 86_400L)
        val addedTwoYearsAgoSeconds = nowSeconds - (730L * 86_400L)

        val todayWeight = ShuffleManager.recentlyAddedWeight(addedTodaySeconds, nowMillis)
        val tenDaysWeight = ShuffleManager.recentlyAddedWeight(addedTenDaysAgoSeconds, nowMillis)
        val oldWeight = ShuffleManager.recentlyAddedWeight(addedTwoYearsAgoSeconds, nowMillis)

        assertTrue("Expected recent song weight > 9.0, was $todayWeight", todayWeight > 9.0)
        assertTrue("Expected 10-day-old song weight around 0.9, was $tenDaysWeight", tenDaysWeight in 0.8..1.0)
        assertEquals(0.1, oldWeight, 1e-6)
        assertTrue(todayWeight > tenDaysWeight)
        assertTrue(tenDaysWeight > oldWeight)
    }

    @Test
    fun `combinedWeight favors recently added songs over older songs when other stats match`() {
        val nowMillis = 1_765_000_000_000L
        val nowSeconds = nowMillis / 1000L

        val recentSong = ExpandedSong(
            song = testSong(id = 1L, dateAdded = nowSeconds - 3_600L),
            playCount = 5,
            skipCount = 0,
            lastPlayedAt = nowMillis - 86_400_000L,
            isFavorite = false
        )
        val olderSong = ExpandedSong(
            song = testSong(id = 2L, dateAdded = nowSeconds - (100L * 86_400L)),
            playCount = 5,
            skipCount = 0,
            lastPlayedAt = nowMillis - 86_400_000L,
            isFavorite = false
        )

        val maxAge = nowMillis - ShuffleManager.dateAddedToMillis(olderSong.dateAdded)
        val recentWeight = ShuffleManager.combinedWeight(recentSong, nowMillis, 10, 86_400_000L, maxAge)
        val olderWeight = ShuffleManager.combinedWeight(olderSong, nowMillis, 10, 86_400_000L, maxAge)

        assertTrue(
            "Expected recent song combined weight ($recentWeight) > older song ($olderWeight)",
            recentWeight - olderWeight > 0.25
        )
    }

    @Test
    fun `shuffleByAlbum keeps tracks of each album contiguous and ordered by disc and track number`() {
        val songs = listOf(
            testSong(id = 1L, dateAdded = 100L, albumId = 10L, albumName = "Alpha", trackNumber = 1003),
            testSong(id = 2L, dateAdded = 100L, albumId = 20L, albumName = "Beta", trackNumber = 2),
            testSong(id = 3L, dateAdded = 100L, albumId = 10L, albumName = "Alpha", trackNumber = 1001),
            testSong(id = 4L, dateAdded = 100L, albumId = 30L, albumName = "Gamma", trackNumber = 1),
            testSong(id = 5L, dateAdded = 100L, albumId = 20L, albumName = "Beta", trackNumber = 1),
            testSong(id = 6L, dateAdded = 100L, albumId = 10L, albumName = "Alpha", trackNumber = 2001)
        )

        val shuffled = ShuffleManager.shuffleByAlbum(songs, kotlin.random.Random(42))
        assertEquals(songs.size, shuffled.size)

        // Verify each album appears in a single contiguous block
        val seenAlbums = mutableSetOf<Long>()
        var currentAlbumId = -1L
        for (song in shuffled) {
            if (song.albumId != currentAlbumId) {
                assertTrue(
                    "Album ${song.albumId} was split across non-contiguous positions",
                    seenAlbums.add(song.albumId)
                )
                currentAlbumId = song.albumId
            }
        }

        // Verify tracks within Alpha are strictly ordered: disc 1 track 1, disc 1 track 3, disc 2 track 1
        val alphaTracks = shuffled.filter { it.albumId == 10L }.map { it.trackNumber }
        assertEquals(listOf(1001, 1003, 2001), alphaTracks)

        // Verify tracks within Beta are ordered: 1, 2
        val betaTracks = shuffled.filter { it.albumId == 20L }.map { it.trackNumber }
        assertEquals(listOf(1, 2), betaTracks)
    }

    @Test
    fun `discoveryWeight strongly favors unplayed tracks and down-weights frequent plays and skips`() {
        val nowMillis = 1_765_000_000_000L
        val unplayed = ExpandedSong(
            song = testSong(id = 1L, dateAdded = 100L),
            playCount = 0,
            skipCount = 0,
            lastPlayedAt = 0L,
            isFavorite = false
        )
        val rarelyPlayedOld = ExpandedSong(
            song = testSong(id = 2L, dateAdded = 100L),
            playCount = 1,
            skipCount = 0,
            lastPlayedAt = nowMillis - (30L * 86_400_000L),
            isFavorite = false
        )
        val heavilyPlayedRecent = ExpandedSong(
            song = testSong(id = 3L, dateAdded = 100L),
            playCount = 20,
            skipCount = 0,
            lastPlayedAt = nowMillis - 3_600_000L,
            isFavorite = false
        )
        val heavilySkipped = ExpandedSong(
            song = testSong(id = 4L, dateAdded = 100L),
            playCount = 1,
            skipCount = 8,
            lastPlayedAt = nowMillis - (30L * 86_400_000L),
            isFavorite = false
        )

        val wUnplayed = ShuffleManager.discoveryWeight(unplayed, nowMillis)
        val wRareOld = ShuffleManager.discoveryWeight(rarelyPlayedOld, nowMillis)
        val wHeavyRecent = ShuffleManager.discoveryWeight(heavilyPlayedRecent, nowMillis)
        val wSkipped = ShuffleManager.discoveryWeight(heavilySkipped, nowMillis)

        assertTrue("Expected unplayed ($wUnplayed) > rare old ($wRareOld)", wUnplayed > wRareOld)
        assertTrue("Expected rare old ($wRareOld) > heavy recent ($wHeavyRecent)", wRareOld > wHeavyRecent)
        assertTrue("Expected unskipped ($wRareOld) > heavily skipped ($wSkipped)", wRareOld > wSkipped)
    }

    private fun testSong(
        id: Long,
        dateAdded: Long,
        albumId: Long = 1L,
        albumName: String = "Album",
        trackNumber: Int = 1
    ) = Song(
        id = id,
        data = "/music/$id.mp3",
        title = "Track $id",
        trackNumber = trackNumber,
        year = 2026,
        size = 1024L,
        duration = 180_000L,
        dateAdded = dateAdded,
        rawDateModified = dateAdded,
        albumId = albumId,
        albumName = albumName,
        artistId = 1L,
        artistName = "Artist",
        albumArtistName = "Artist",
        genreName = "Rock"
    )
}
