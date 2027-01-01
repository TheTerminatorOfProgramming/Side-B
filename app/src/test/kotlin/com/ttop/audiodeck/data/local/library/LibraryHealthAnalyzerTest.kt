package com.ttop.audiodeck.data.local.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryHealthAnalyzerTest {

    private fun track(
        id: Long,
        title: String = "Song $id",
        artist: String = "Artist A",
        album: String = "Album A",
        genre: String? = "Electronic",
        year: Int = 2022,
        trackNumber: Int = 1,
        durationMs: Long = 210_000L + id * 10_000L,
        sizeBytes: Long = 5_000_000L + id * 250_000L,
        filePath: String = "/music/$id.flac",
        bitrateKbps: Int = 900,
        sampleRateHz: Int = 44100,
        hasArtwork: Boolean? = true,
        hasReplayGain: Boolean? = true
    ) = LibraryTrackAuditItem(
        id = id,
        title = title,
        artistName = artist,
        albumName = album,
        genreName = genre,
        year = year,
        trackNumber = trackNumber,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        filePath = filePath,
        bitrateKbps = bitrateKbps,
        sampleRateHz = sampleRateHz,
        hasArtwork = hasArtwork,
        hasReplayGain = hasReplayGain
    )

    @Test
    fun `detects normalized title-artist duplicates and orders highest bitrate first`() {
        val flac = track(
            id = 1L,
            title = "Café del Mar",
            artist = "Energy 52",
            durationMs = 220_000L,
            sizeBytes = 32_000_000L,
            bitrateKbps = 1024
        )
        val mp3 = track(
            id = 2L,
            title = "Cafe del Mar!",
            artist = "energy  52",
            durationMs = 221_800L, // within ±3s
            sizeBytes = 8_500_000L,
            bitrateKbps = 320
        )
        val extendedMix = track(
            id = 3L,
            title = "Cafe del Mar",
            artist = "Energy 52",
            durationMs = 450_000L, // much longer -> NOT a duplicate
            sizeBytes = 15_000_000L,
            bitrateKbps = 320
        )

        val report = LibraryHealthAnalyzer.analyze(listOf(mp3, flac, extendedMix))
        assertEquals(1, report.duplicateGroups.size)
        val group = report.duplicateGroups.first()
        assertEquals(DuplicateMatchReason.SAME_TITLE_ARTIST_DURATION, group.reason)
        assertEquals(listOf(1L, 2L), group.tracks.map { it.id })
        assertEquals(8_500_000L, group.reclaimableBytes)
        assertEquals(1, report.totalDuplicateExtraTracks)
    }

    @Test
    fun `detects differently tagged duplicates with identical file size and duration`() {
        val copy1 = track(id = 10L, title = "Track 01", artist = "Unknown", durationMs = 180_000L, sizeBytes = 4_123_456L)
        val copy2 = track(id = 11L, title = "Final Master", artist = "Daft Punk", durationMs = 180_400L, sizeBytes = 4_123_456L)

        val report = LibraryHealthAnalyzer.analyze(listOf(copy1, copy2))
        assertEquals(1, report.duplicateGroups.size)
        assertEquals(DuplicateMatchReason.SAME_FILE_SIZE_DURATION, report.duplicateGroups.first().reason)
        assertEquals(4_123_456L, report.totalReclaimableBytes)
    }

    @Test
    fun `flags placeholder tags, missing art, and missing replaygain accurately`() {
        val clean = track(id = 1L)
        val messy = track(
            id = 2L,
            artist = "<unknown>",
            album = "   ",
            genre = "Unknown Genre",
            year = 0,
            trackNumber = 0,
            hasArtwork = false,
            hasReplayGain = false
        )
        val unscanned = track(
            id = 3L,
            hasArtwork = null,
            hasReplayGain = null
        )

        val report = LibraryHealthAnalyzer.analyze(listOf(clean, messy, unscanned))
        assertEquals(3, report.totalTracks)
        assertEquals(1, report.missingMetadata.size)
        assertEquals(
            setOf(
                MissingMetadataField.ARTIST,
                MissingMetadataField.ALBUM,
                MissingMetadataField.GENRE,
                MissingMetadataField.YEAR,
                MissingMetadataField.TRACK_NUMBER
            ),
            report.missingMetadata.first().missingFields.toSet()
        )
        assertEquals(listOf(2L), report.missingArtwork.map { it.id })
        assertEquals(listOf(2L), report.missingReplayGain.map { it.id })
        assertEquals(2, report.deepScanInspectedCount)
        assertTrue(report.duplicateGroups.isEmpty())
    }

    @Test
    fun `excludes dismissed duplicate groups from report and tracks dismissed count`() {
        val dupA1 = track(id = 1L, title = "Track A", artist = "Artist A", durationMs = 200_000L, sizeBytes = 10_000_000L, bitrateKbps = 900)
        val dupA2 = track(id = 2L, title = "Track A", artist = "Artist A", durationMs = 200_500L, sizeBytes = 4_000_000L, bitrateKbps = 320)
        val dupB1 = track(id = 3L, title = "Track B", artist = "Artist B", durationMs = 240_000L, sizeBytes = 12_000_000L, bitrateKbps = 900)
        val dupB2 = track(id = 4L, title = "Track B", artist = "Artist B", durationMs = 240_200L, sizeBytes = 5_000_000L, bitrateKbps = 320)

        val tracks = listOf(dupA1, dupA2, dupB1, dupB2)
        val initial = LibraryHealthAnalyzer.analyze(tracks)
        assertEquals(2, initial.duplicateGroups.size)
        assertEquals(0, initial.dismissedDuplicateGroupCount)

        val dismissedKey = initial.duplicateGroups.first().groupKey
        val filtered = LibraryHealthAnalyzer.analyze(tracks, dismissedDuplicateKeys = setOf(dismissedKey))
        assertEquals(1, filtered.duplicateGroups.size)
        assertEquals(1, filtered.dismissedDuplicateGroupCount)
        assertEquals(1, filtered.totalDuplicateExtraTracks)
        assertTrue(filtered.duplicateGroups.none { it.groupKey == dismissedKey })

        val allDismissed = LibraryHealthAnalyzer.analyze(
            tracks,
            dismissedDuplicateKeys = initial.duplicateGroups.map { it.groupKey }.toSet()
        )
        assertTrue(allDismissed.duplicateGroups.isEmpty())
        assertEquals(2, allDismissed.dismissedDuplicateGroupCount)
        assertEquals(0, allDismissed.totalDuplicateExtraTracks)
        assertEquals(0L, allDismissed.totalReclaimableBytes)
    }
}
