package com.ttop.audiodeck.data.local.library

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

data class LibraryTrackAuditItem(
    val id: Long,
    val title: String,
    val artistName: String,
    val albumName: String,
    val genreName: String?,
    val year: Int,
    val trackNumber: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val filePath: String,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val hasArtwork: Boolean? = null,
    val hasReplayGain: Boolean? = null
)

enum class DuplicateMatchReason {
    SAME_TITLE_ARTIST_DURATION,
    SAME_FILE_SIZE_DURATION
}

data class DuplicateTrackGroup(
    val groupKey: String,
    val reason: DuplicateMatchReason,
    val tracks: List<LibraryTrackAuditItem>
) {
    /** Extra copies beyond the highest-quality primary track. */
    val duplicateCount: Int
        get() = (tracks.size - 1).coerceAtLeast(0)

    val reclaimableBytes: Long
        get() = tracks.drop(1).sumOf { it.sizeBytes.coerceAtLeast(0L) }
}

enum class MissingMetadataField {
    ARTIST,
    ALBUM,
    GENRE,
    YEAR,
    TRACK_NUMBER
}

data class MissingMetadataItem(
    val track: LibraryTrackAuditItem,
    val missingFields: List<MissingMetadataField>
)

data class LibraryHealthReport(
    val totalTracks: Int,
    val duplicateGroups: List<DuplicateTrackGroup>,
    val missingMetadata: List<MissingMetadataItem>,
    val missingArtwork: List<LibraryTrackAuditItem>,
    val missingReplayGain: List<LibraryTrackAuditItem>,
    val deepScanInspectedCount: Int,
    val dismissedDuplicateGroupCount: Int = 0
) {
    val totalDuplicateExtraTracks: Int
        get() = duplicateGroups.sumOf { it.duplicateCount }

    val totalReclaimableBytes: Long
        get() = duplicateGroups.sumOf { it.reclaimableBytes }
}

object LibraryHealthAnalyzer {

    private const val TITLE_ARTIST_DURATION_TOLERANCE_MS = 3_000L
    private const val FILE_SIZE_DURATION_TOLERANCE_MS = 1_000L

    private val PLACEHOLDER_VALUES = setOf(
        "<unknown>",
        "unknown",
        "unknown artist",
        "unknown album",
        "unknown genre",
        "various",
        "none",
        "n/a",
        "null",
        "-"
    )

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")

    fun analyze(
        tracks: List<LibraryTrackAuditItem>,
        dismissedDuplicateKeys: Set<String> = emptySet()
    ): LibraryHealthReport {
        val allDuplicateGroups = findDuplicates(tracks)
        val duplicateGroups = if (dismissedDuplicateKeys.isEmpty()) {
            allDuplicateGroups
        } else {
            allDuplicateGroups.filterNot { it.groupKey in dismissedDuplicateKeys }
        }
        val dismissedCount = allDuplicateGroups.size - duplicateGroups.size
        val missingMetadata = findMissingMetadata(tracks)
        val missingArtwork = tracks
            .filter { it.hasArtwork == false }
            .sortedWith(compareBy<LibraryTrackAuditItem> { it.albumName.lowercase(Locale.ROOT) }.thenBy { it.title.lowercase(Locale.ROOT) })
        val missingReplayGain = tracks
            .filter { it.hasReplayGain == false }
            .sortedWith(compareBy<LibraryTrackAuditItem> { it.artistName.lowercase(Locale.ROOT) }.thenBy { it.title.lowercase(Locale.ROOT) })
        val deepScanned = tracks.count { it.hasArtwork != null && it.hasReplayGain != null }

        return LibraryHealthReport(
            totalTracks = tracks.size,
            duplicateGroups = duplicateGroups,
            missingMetadata = missingMetadata,
            missingArtwork = missingArtwork,
            missingReplayGain = missingReplayGain,
            deepScanInspectedCount = deepScanned,
            dismissedDuplicateGroupCount = dismissedCount
        )
    }

    internal fun normalizeForComparison(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        val withoutAccents = DIACRITICS_REGEX.replace(decomposed, "")
        return NON_ALNUM_REGEX.replace(withoutAccents.lowercase(Locale.ROOT), " ").trim()
    }

    internal fun isMissingOrPlaceholder(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return true
        val trimmed = raw.trim().lowercase(Locale.ROOT)
        return trimmed in PLACEHOLDER_VALUES
    }

    private fun findDuplicates(tracks: List<LibraryTrackAuditItem>): List<DuplicateTrackGroup> {
        val groups = mutableListOf<DuplicateTrackGroup>()
        val groupedIds = HashSet<Long>()

        // Pass 1: Same normalized title + artist + duration within ±3s
        val titleArtistBuckets = tracks
            .filter {
                !isMissingOrPlaceholder(it.title) &&
                    !isMissingOrPlaceholder(it.artistName) &&
                    normalizeForComparison(it.title).isNotEmpty() &&
                    normalizeForComparison(it.artistName).isNotEmpty()
            }
            .groupBy {
                "${normalizeForComparison(it.title)}|${normalizeForComparison(it.artistName)}"
            }

        for ((bucketKey, candidates) in titleArtistBuckets) {
            if (candidates.size < 2) continue
            val clusters = clusterByDuration(candidates, TITLE_ARTIST_DURATION_TOLERANCE_MS)
            clusters.forEachIndexed { index, cluster ->
                if (cluster.size >= 2) {
                    val ordered = orderBestQualityFirst(cluster)
                    groups += DuplicateTrackGroup(
                        groupKey = "ta:$bucketKey#$index",
                        reason = DuplicateMatchReason.SAME_TITLE_ARTIST_DURATION,
                        tracks = ordered
                    )
                    ordered.forEach { groupedIds += it.id }
                }
            }
        }

        // Pass 2: Identical non-zero file size + duration within ±1s (catches untagged/renamed duplicates)
        val remainingBySize = tracks
            .filter { it.id !in groupedIds && it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }

        for ((sizeBytes, candidates) in remainingBySize) {
            if (candidates.size < 2) continue
            val clusters = clusterByDuration(candidates, FILE_SIZE_DURATION_TOLERANCE_MS)
            clusters.forEachIndexed { index, cluster ->
                if (cluster.size >= 2) {
                    val ordered = orderBestQualityFirst(cluster)
                    groups += DuplicateTrackGroup(
                        groupKey = "sz:$sizeBytes#$index",
                        reason = DuplicateMatchReason.SAME_FILE_SIZE_DURATION,
                        tracks = ordered
                    )
                }
            }
        }

        return groups.sortedWith(
            compareByDescending<DuplicateTrackGroup> { it.reclaimableBytes }
                .thenByDescending { it.tracks.size }
                .thenBy { it.tracks.first().title.lowercase(Locale.ROOT) }
        )
    }

    private fun clusterByDuration(
        items: List<LibraryTrackAuditItem>,
        toleranceMs: Long
    ): List<List<LibraryTrackAuditItem>> {
        val sorted = items.sortedBy { it.durationMs }
        val clusters = mutableListOf<MutableList<LibraryTrackAuditItem>>()
        for (item in sorted) {
            val current = clusters.lastOrNull()
            if (current != null && abs(item.durationMs - current.first().durationMs) <= toleranceMs) {
                current += item
            } else {
                clusters += mutableListOf(item)
            }
        }
        return clusters
    }

    private fun orderBestQualityFirst(items: List<LibraryTrackAuditItem>): List<LibraryTrackAuditItem> {
        return items.sortedWith(
            compareByDescending<LibraryTrackAuditItem> { it.bitrateKbps }
                .thenByDescending { it.sampleRateHz }
                .thenByDescending { it.sizeBytes }
                .thenBy { it.id }
        )
    }

    private fun findMissingMetadata(tracks: List<LibraryTrackAuditItem>): List<MissingMetadataItem> {
        val results = mutableListOf<MissingMetadataItem>()
        for (track in tracks) {
            val missing = buildList {
                if (isMissingOrPlaceholder(track.artistName)) add(MissingMetadataField.ARTIST)
                if (isMissingOrPlaceholder(track.albumName)) add(MissingMetadataField.ALBUM)
                if (isMissingOrPlaceholder(track.genreName)) add(MissingMetadataField.GENRE)
                if (track.year <= 0) add(MissingMetadataField.YEAR)
                if (track.trackNumber <= 0) add(MissingMetadataField.TRACK_NUMBER)
            }
            if (missing.isNotEmpty()) {
                results += MissingMetadataItem(track = track, missingFields = missing)
            }
        }
        return results.sortedWith(
            compareByDescending<MissingMetadataItem> { it.missingFields.size }
                .thenBy { it.track.title.lowercase(Locale.ROOT) }
        )
    }
}
