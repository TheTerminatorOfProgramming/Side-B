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

    private fun testSong(id: Long, dateAdded: Long) = Song(
        id = id,
        data = "/music/$id.mp3",
        title = "Track $id",
        trackNumber = 1,
        year = 2026,
        size = 1024L,
        duration = 180_000L,
        dateAdded = dateAdded,
        rawDateModified = dateAdded,
        albumId = 1L,
        albumName = "Album",
        artistId = 1L,
        artistName = "Artist",
        albumArtistName = "Artist",
        genreName = "Rock"
    )
}
