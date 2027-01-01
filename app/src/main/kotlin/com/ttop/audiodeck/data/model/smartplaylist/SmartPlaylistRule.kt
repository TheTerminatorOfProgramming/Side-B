package com.ttop.audiodeck.data.model.smartplaylist

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

@Serializable
enum class SmartPlaylistMatchMode {
    @SerialName("all")
    ALL,

    @SerialName("any")
    ANY
}

@Serializable
enum class SmartPlaylistField(val isNumeric: Boolean) {
    @SerialName("title")
    TITLE(isNumeric = false),

    @SerialName("artist")
    ARTIST(isNumeric = false),

    @SerialName("album")
    ALBUM(isNumeric = false),

    @SerialName("album_artist")
    ALBUM_ARTIST(isNumeric = false),

    @SerialName("genre")
    GENRE(isNumeric = false),

    @SerialName("file_path")
    FILE_PATH(isNumeric = false),

    @SerialName("year")
    YEAR(isNumeric = true),

    @SerialName("duration_seconds")
    DURATION_SECONDS(isNumeric = true),

    @SerialName("play_count")
    PLAY_COUNT(isNumeric = true),

    @SerialName("skip_count")
    SKIP_COUNT(isNumeric = true),

    @SerialName("added_days_ago")
    ADDED_DAYS_AGO(isNumeric = true),

    @SerialName("last_played_days_ago")
    LAST_PLAYED_DAYS_AGO(isNumeric = true),

    @SerialName("bitrate_kbps")
    BITRATE_KBPS(isNumeric = true);

    val supportedOperators: List<SmartPlaylistOperator>
        get() = if (isNumeric) {
            listOf(
                SmartPlaylistOperator.EQUALS,
                SmartPlaylistOperator.NOT_EQUALS,
                SmartPlaylistOperator.GREATER_THAN,
                SmartPlaylistOperator.GREATER_OR_EQUAL,
                SmartPlaylistOperator.LESS_THAN,
                SmartPlaylistOperator.LESS_OR_EQUAL
            )
        } else {
            listOf(
                SmartPlaylistOperator.CONTAINS,
                SmartPlaylistOperator.NOT_CONTAINS,
                SmartPlaylistOperator.EQUALS,
                SmartPlaylistOperator.NOT_EQUALS,
                SmartPlaylistOperator.STARTS_WITH
            )
        }
}

@Serializable
enum class SmartPlaylistOperator {
    @SerialName("contains")
    CONTAINS,

    @SerialName("not_contains")
    NOT_CONTAINS,

    @SerialName("equals")
    EQUALS,

    @SerialName("not_equals")
    NOT_EQUALS,

    @SerialName("starts_with")
    STARTS_WITH,

    @SerialName("gt")
    GREATER_THAN,

    @SerialName("gte")
    GREATER_OR_EQUAL,

    @SerialName("lt")
    LESS_THAN,

    @SerialName("lte")
    LESS_OR_EQUAL
}

@Serializable
enum class SmartPlaylistSortBy {
    @SerialName("title_asc")
    TITLE_ASC,

    @SerialName("artist_asc")
    ARTIST_ASC,

    @SerialName("album_asc")
    ALBUM_ASC,

    @SerialName("year_desc")
    YEAR_DESC,

    @SerialName("date_added_desc")
    DATE_ADDED_DESC,

    @SerialName("play_count_desc")
    PLAY_COUNT_DESC,

    @SerialName("last_played_desc")
    LAST_PLAYED_DESC,

    @SerialName("duration_desc")
    DURATION_DESC,

    @SerialName("random")
    RANDOM
}

@Serializable
data class SmartPlaylistRule(
    @SerialName("field")
    val field: SmartPlaylistField,
    @SerialName("operator")
    val operator: SmartPlaylistOperator,
    @SerialName("value")
    val value: String
)

@Serializable
data class SmartPlaylistDefinition(
    val id: Long = 0L,
    val name: String,
    val matchMode: SmartPlaylistMatchMode = SmartPlaylistMatchMode.ALL,
    val rules: List<SmartPlaylistRule> = emptyList(),
    val sortBy: SmartPlaylistSortBy = SmartPlaylistSortBy.DATE_ADDED_DESC,
    val limit: Int = 100
)

/**
 * Pure data snapshot of a track used by [SmartPlaylistEvaluator], decoupled from Android / Room.
 */
data class SmartPlaylistTrackSnapshot(
    val id: Long,
    val title: String,
    val artistName: String,
    val albumName: String,
    val albumArtistName: String?,
    val genreName: String?,
    val filePath: String,
    val year: Int,
    val durationMs: Long,
    val dateAddedSeconds: Long,
    val playCount: Int = 0,
    val skipCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val bitrateKbps: Int = 0
)

object SmartPlaylistEvaluator {

    private const val MILLIS_PER_DAY = 86_400_000L

    fun evaluate(
        definition: SmartPlaylistDefinition,
        candidates: List<SmartPlaylistTrackSnapshot>,
        nowMillis: Long = System.currentTimeMillis(),
        random: Random = Random.Default
    ): List<SmartPlaylistTrackSnapshot> {
        val activeRules = definition.rules.filter { it.value.isNotBlank() }
        val matched = if (activeRules.isEmpty()) {
            candidates
        } else {
            candidates.filter { track ->
                when (definition.matchMode) {
                    SmartPlaylistMatchMode.ALL -> activeRules.all { rule ->
                        matchesRule(track, rule, nowMillis)
                    }
                    SmartPlaylistMatchMode.ANY -> activeRules.any { rule ->
                        matchesRule(track, rule, nowMillis)
                    }
                }
            }
        }

        val sorted = when (definition.sortBy) {
            SmartPlaylistSortBy.TITLE_ASC -> matched.sortedBy { it.title.lowercase(Locale.ROOT) }
            SmartPlaylistSortBy.ARTIST_ASC -> matched.sortedWith(
                compareBy<SmartPlaylistTrackSnapshot> { it.artistName.lowercase(Locale.ROOT) }
                    .thenBy { it.albumName.lowercase(Locale.ROOT) }
                    .thenBy { it.title.lowercase(Locale.ROOT) }
            )
            SmartPlaylistSortBy.ALBUM_ASC -> matched.sortedWith(
                compareBy<SmartPlaylistTrackSnapshot> { it.albumName.lowercase(Locale.ROOT) }
                    .thenBy { it.title.lowercase(Locale.ROOT) }
            )
            SmartPlaylistSortBy.YEAR_DESC -> matched.sortedWith(
                compareByDescending<SmartPlaylistTrackSnapshot> { it.year }
                    .thenBy { it.title.lowercase(Locale.ROOT) }
            )
            SmartPlaylistSortBy.DATE_ADDED_DESC -> matched.sortedByDescending { it.dateAddedSeconds }
            SmartPlaylistSortBy.PLAY_COUNT_DESC -> matched.sortedWith(
                compareByDescending<SmartPlaylistTrackSnapshot> { it.playCount }
                    .thenByDescending { it.lastPlayedMs }
            )
            SmartPlaylistSortBy.LAST_PLAYED_DESC -> matched.sortedByDescending { it.lastPlayedMs }
            SmartPlaylistSortBy.DURATION_DESC -> matched.sortedByDescending { it.durationMs }
            SmartPlaylistSortBy.RANDOM -> matched.shuffled(random)
        }

        return if (definition.limit > 0) sorted.take(definition.limit) else sorted
    }

    internal fun matchesRule(
        track: SmartPlaylistTrackSnapshot,
        rule: SmartPlaylistRule,
        nowMillis: Long
    ): Boolean {
        val rawValue = rule.value.trim()
        if (rawValue.isEmpty()) return true

        return if (rule.field.isNumeric) {
            val target = rawValue.toDoubleOrNull() ?: return false
            val actual = numericFieldValue(track, rule.field, nowMillis) ?: return false
            when (rule.operator) {
                SmartPlaylistOperator.EQUALS -> actual == target
                SmartPlaylistOperator.NOT_EQUALS -> actual != target
                SmartPlaylistOperator.GREATER_THAN -> actual > target
                SmartPlaylistOperator.GREATER_OR_EQUAL -> actual >= target
                SmartPlaylistOperator.LESS_THAN -> actual < target
                SmartPlaylistOperator.LESS_OR_EQUAL -> actual <= target
                else -> false
            }
        } else {
            val actual = textFieldValue(track, rule.field).trim()
            when (rule.operator) {
                SmartPlaylistOperator.CONTAINS -> actual.contains(rawValue, ignoreCase = true)
                SmartPlaylistOperator.NOT_CONTAINS -> !actual.contains(rawValue, ignoreCase = true)
                SmartPlaylistOperator.EQUALS -> actual.equals(rawValue, ignoreCase = true)
                SmartPlaylistOperator.NOT_EQUALS -> !actual.equals(rawValue, ignoreCase = true)
                SmartPlaylistOperator.STARTS_WITH -> actual.startsWith(rawValue, ignoreCase = true)
                else -> false
            }
        }
    }

    private fun textFieldValue(track: SmartPlaylistTrackSnapshot, field: SmartPlaylistField): String =
        when (field) {
            SmartPlaylistField.TITLE -> track.title
            SmartPlaylistField.ARTIST -> track.artistName
            SmartPlaylistField.ALBUM -> track.albumName
            SmartPlaylistField.ALBUM_ARTIST -> track.albumArtistName.orEmpty()
            SmartPlaylistField.GENRE -> track.genreName.orEmpty()
            SmartPlaylistField.FILE_PATH -> track.filePath
            else -> ""
        }

    private fun numericFieldValue(
        track: SmartPlaylistTrackSnapshot,
        field: SmartPlaylistField,
        nowMillis: Long
    ): Double? = when (field) {
        SmartPlaylistField.YEAR -> track.year.takeIf { it > 0 }?.toDouble()
        SmartPlaylistField.DURATION_SECONDS -> (track.durationMs / 1000.0)
        SmartPlaylistField.PLAY_COUNT -> track.playCount.toDouble()
        SmartPlaylistField.SKIP_COUNT -> track.skipCount.toDouble()
        SmartPlaylistField.ADDED_DAYS_AGO -> {
            if (track.dateAddedSeconds <= 0L) null
            else {
                val addedMs = if (track.dateAddedSeconds > 10_000_000_000L) {
                    track.dateAddedSeconds
                } else {
                    track.dateAddedSeconds * 1000L
                }
                max(0L, (nowMillis - addedMs) / MILLIS_PER_DAY).toDouble()
            }
        }
        SmartPlaylistField.LAST_PLAYED_DAYS_AGO -> {
            if (track.lastPlayedMs <= 0L) null
            else max(0L, (nowMillis - track.lastPlayedMs) / MILLIS_PER_DAY).toDouble()
        }
        SmartPlaylistField.BITRATE_KBPS -> track.bitrateKbps.takeIf { it > 0 }?.toDouble()
        else -> null
    }

    val starterTemplates: List<SmartPlaylistDefinition> = listOf(
        SmartPlaylistDefinition(
            name = "Fresh & Unplayed",
            matchMode = SmartPlaylistMatchMode.ALL,
            rules = listOf(
                SmartPlaylistRule(SmartPlaylistField.ADDED_DAYS_AGO, SmartPlaylistOperator.LESS_OR_EQUAL, "30"),
                SmartPlaylistRule(SmartPlaylistField.PLAY_COUNT, SmartPlaylistOperator.EQUALS, "0")
            ),
            sortBy = SmartPlaylistSortBy.DATE_ADDED_DESC,
            limit = 50
        ),
        SmartPlaylistDefinition(
            name = "High-Bitrate Deep Cuts",
            matchMode = SmartPlaylistMatchMode.ALL,
            rules = listOf(
                SmartPlaylistRule(SmartPlaylistField.BITRATE_KBPS, SmartPlaylistOperator.GREATER_OR_EQUAL, "320"),
                SmartPlaylistRule(SmartPlaylistField.DURATION_SECONDS, SmartPlaylistOperator.GREATER_OR_EQUAL, "240")
            ),
            sortBy = SmartPlaylistSortBy.DURATION_DESC,
            limit = 100
        ),
        SmartPlaylistDefinition(
            name = "2000s & Earlier",
            matchMode = SmartPlaylistMatchMode.ALL,
            rules = listOf(
                SmartPlaylistRule(SmartPlaylistField.YEAR, SmartPlaylistOperator.GREATER_OR_EQUAL, "1980"),
                SmartPlaylistRule(SmartPlaylistField.YEAR, SmartPlaylistOperator.LESS_OR_EQUAL, "2009")
            ),
            sortBy = SmartPlaylistSortBy.YEAR_DESC,
            limit = 100
        ),
        SmartPlaylistDefinition(
            name = "Heavy Rotation",
            matchMode = SmartPlaylistMatchMode.ALL,
            rules = listOf(
                SmartPlaylistRule(SmartPlaylistField.PLAY_COUNT, SmartPlaylistOperator.GREATER_OR_EQUAL, "5"),
                SmartPlaylistRule(SmartPlaylistField.SKIP_COUNT, SmartPlaylistOperator.LESS_OR_EQUAL, "2")
            ),
            sortBy = SmartPlaylistSortBy.PLAY_COUNT_DESC,
            limit = 50
        )
    )
}
