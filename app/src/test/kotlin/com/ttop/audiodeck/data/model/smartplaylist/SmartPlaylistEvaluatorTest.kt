package com.ttop.audiodeck.data.model.smartplaylist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartPlaylistEvaluatorTest {

    private val nowMs = 1_700_000_000_000L
    private val dayMs = 86_400_000L
    private val nowSec = nowMs / 1000L
    private val daySec = 86_400L

    private val tracks = listOf(
        SmartPlaylistTrackSnapshot(
            id = 1L,
            title = "Midnight City",
            artistName = "M83",
            albumName = "Hurry Up, We're Dreaming",
            albumArtistName = "M83",
            genreName = "Synthpop",
            filePath = "/music/flac/m83/midnight.flac",
            year = 2011,
            durationMs = 243_000L,
            dateAddedSeconds = nowSec - 5 * daySec,
            playCount = 12,
            skipCount = 0,
            lastPlayedMs = nowMs - 2 * dayMs,
            bitrateKbps = 980
        ),
        SmartPlaylistTrackSnapshot(
            id = 2L,
            title = "Bohemian Rhapsody",
            artistName = "Queen",
            albumName = "A Night at the Opera",
            albumArtistName = "Queen",
            genreName = "Classic Rock",
            filePath = "/music/mp3/queen/bohemian.mp3",
            year = 1975,
            durationMs = 354_000L,
            dateAddedSeconds = nowSec - 90 * daySec,
            playCount = 25,
            skipCount = 1,
            lastPlayedMs = nowMs - 45 * dayMs,
            bitrateKbps = 320
        ),
        SmartPlaylistTrackSnapshot(
            id = 3L,
            title = "Hidden Gem",
            artistName = "Unknown Indie",
            albumName = "Basement Sessions",
            albumArtistName = null,
            genreName = "Indie Rock",
            filePath = "/music/flac/indie/hidden.flac",
            year = 2024,
            durationMs = 195_000L,
            dateAddedSeconds = nowSec - 10 * daySec,
            playCount = 0,
            skipCount = 0,
            lastPlayedMs = 0L,
            bitrateKbps = 1050
        ),
        SmartPlaylistTrackSnapshot(
            id = 4L,
            title = "Short Interlude",
            artistName = "M83",
            albumName = "Hurry Up, We're Dreaming",
            albumArtistName = "M83",
            genreName = "Ambient",
            filePath = "/music/mp3/m83/interlude.mp3",
            year = 2011,
            durationMs = 45_000L,
            dateAddedSeconds = nowSec - 5 * daySec,
            playCount = 1,
            skipCount = 5,
            lastPlayedMs = nowMs - 1 * dayMs,
            bitrateKbps = 192
        )
    )

    @Test
    fun `match ALL requires every rule to succeed`() {
        val definition = SmartPlaylistDefinition(
            name = "M83 Long Tracks",
            matchMode = SmartPlaylistMatchMode.ALL,
            rules = listOf(
                SmartPlaylistRule(SmartPlaylistField.ARTIST, SmartPlaylistOperator.EQUALS, "m83"),
                SmartPlaylistRule(SmartPlaylistField.DURATION_SECONDS, SmartPlaylistOperator.GREATER_OR_EQUAL, "120")
            ),
            sortBy = SmartPlaylistSortBy.TITLE_ASC
        )

        val matched = SmartPlaylistEvaluator.evaluate(definition, tracks, nowMs)
        assertEquals(listOf(1L), matched.map { it.id })
    }

    @Test
    fun `match ANY accepts tracks satisfying at least one rule`() {
        val definition = SmartPlaylistDefinition(
            name = "Rock or High Bitrate",
            matchMode = SmartPlaylistMatchMode.ANY,
            rules = listOf(
                SmartPlaylistRule(SmartPlaylistField.GENRE, SmartPlaylistOperator.CONTAINS, "rock"),
                SmartPlaylistRule(SmartPlaylistField.BITRATE_KBPS, SmartPlaylistOperator.GREATER_THAN, "900")
            ),
            sortBy = SmartPlaylistSortBy.YEAR_DESC
        )

        val matched = SmartPlaylistEvaluator.evaluate(definition, tracks, nowMs)
        assertEquals(listOf(3L, 1L, 2L), matched.map { it.id })
    }

    @Test
    fun `never played tracks do not match last played days ago numeric rules`() {
        val definition = SmartPlaylistDefinition(
            name = "Played Recently",
            matchMode = SmartPlaylistMatchMode.ALL,
            rules = listOf(
                SmartPlaylistRule(SmartPlaylistField.LAST_PLAYED_DAYS_AGO, SmartPlaylistOperator.LESS_OR_EQUAL, "7")
            )
        )

        val matched = SmartPlaylistEvaluator.evaluate(definition, tracks, nowMs)
        assertEquals(setOf(1L, 4L), matched.map { it.id }.toSet())
    }

    @Test
    fun `track limit caps sorted results accurately`() {
        val definition = SmartPlaylistDefinition(
            name = "Top 2 Most Played",
            matchMode = SmartPlaylistMatchMode.ALL,
            rules = listOf(
                SmartPlaylistRule(SmartPlaylistField.PLAY_COUNT, SmartPlaylistOperator.GREATER_OR_EQUAL, "1")
            ),
            sortBy = SmartPlaylistSortBy.PLAY_COUNT_DESC,
            limit = 2
        )

        val matched = SmartPlaylistEvaluator.evaluate(definition, tracks, nowMs)
        assertEquals(listOf(2L, 1L), matched.map { it.id })
    }

    @Test
    fun `starter templates evaluate cleanly without errors`() {
        assertTrue(SmartPlaylistEvaluator.starterTemplates.size >= 4)
        SmartPlaylistEvaluator.starterTemplates.forEach { template ->
            val result = SmartPlaylistEvaluator.evaluate(template, tracks, nowMs)
            assertTrue(result.size <= tracks.size)
        }
    }
}
