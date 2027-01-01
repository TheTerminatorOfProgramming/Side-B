/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.data.remote.youtube

import com.ttop.audiodeck.data.remote.youtube.model.MusicVideoCandidate
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Pure matching, query-building, and ranking helpers for selecting the best YouTube music video
 * for a local song.
 */
object YouTubeVideoMatcher {

    private val BRACKET_NOISE_REGEX = Regex(
        pattern = """[({\[]\s*[^)\]}]*(remaster(ed)?|bonus\s*track|deluxe|explicit|clean|album\s*version|single\s*version|radio\s*edit|original\s*mix|digital\s*master|\d{4}\s*mix)[^)\]}]*[)}\]]""",
        option = RegexOption.IGNORE_CASE
    )
    private val FEAT_SUFFIX_REGEX = Regex(
        pattern = """\s*[({\[]?\b(?:feat\.?|ft\.?|featuring)\b[^)\]}]*[)}\]]?""",
        option = RegexOption.IGNORE_CASE
    )
    private val FILE_EXTENSION_REGEX = Regex(
        pattern = """\.(mp3|mp2|mp1|mpga|flac|m4a|m4b|m4p|mp4|ogg|oga|ogx|opus|spx|wav|wave|aiff|aif|aifc|alac|aac|adts|wma|mka|weba|webm|ape|wv|mpc|dsf|dff|ac3|eac3|dts|amr|awb|3gp|3ga|caf|tta|tak|mid|midi)$""",
        option = RegexOption.IGNORE_CASE
    )
    private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}\s]+""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val ISO_DURATION_REGEX = Regex("""^PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?$""")
    private val NUMERIC_ENTITY_REGEX = Regex("""&#(\d+);""")
    private val HEX_ENTITY_REGEX = Regex("""&#x([0-9a-fA-F]+);""")

    private val UNWANTED_VARIANT_PENALTIES = listOf(
        "karaoke" to -45,
        "instrumental" to -40,
        "nightcore" to -45,
        "sped up" to -40,
        "slowed" to -40,
        "8d audio" to -45,
        "reaction" to -50,
        "tutorial" to -50,
        "guitar lesson" to -50,
        "piano cover" to -45,
        "cover" to -35,
        "remix" to -25,
        "live" to -22,
        "concert" to -22,
        "acoustic" to -18,
        "lyric video" to -16,
        "lyrics" to -14,
        "official audio" to -12,
        "audio only" to -15,
        "shorts" to -35,
        "1 hour" to -50,
        "loop" to -40
    )

    private val UNKNOWN_ARTIST_MARKERS = setOf(
        "",
        "<unknown>",
        "unknown",
        "unknown artist",
        "various artists"
    )

    fun cleanTitleForSearch(rawTitle: String): String {
        return rawTitle
            .replace(FILE_EXTENSION_REGEX, "")
            .replace(BRACKET_NOISE_REGEX, " ")
            .replace(FEAT_SUFFIX_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .ifEmpty { rawTitle.trim() }
    }

    fun cleanArtistForSearch(rawArtist: String): String {
        val trimmed = rawArtist.trim()
        if (trimmed.lowercase() in UNKNOWN_ARTIST_MARKERS) return ""
        return trimmed
            .replace(FEAT_SUFFIX_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    fun buildSearchQuery(songTitle: String, songArtist: String): String {
        val cleanTitle = cleanTitleForSearch(songTitle)
        val cleanArtist = cleanArtistForSearch(songArtist)
        return buildString {
            if (cleanArtist.isNotEmpty()) {
                append(cleanArtist)
                append(' ')
            }
            append(cleanTitle)
            append(" official music video")
        }.trim()
    }

    fun buildCacheKey(songTitle: String, songArtist: String): String {
        val artist = normalizeForMatch(cleanArtistForSearch(songArtist))
        val title = normalizeForMatch(cleanTitleForSearch(songTitle))
        return "$artist::$title"
    }

    fun parseIso8601DurationMs(isoDuration: String?): Long? {
        if (isoDuration.isNullOrBlank()) return null
        val match = ISO_DURATION_REGEX.matchEntire(isoDuration.trim()) ?: return null
        val hours = match.groupValues[1].toLongOrNull() ?: 0L
        val minutes = match.groupValues[2].toLongOrNull() ?: 0L
        val seconds = match.groupValues[3].toLongOrNull() ?: 0L
        val totalSeconds = hours * 3600L + minutes * 60L + seconds
        return if (totalSeconds > 0L) totalSeconds * 1000L else null
    }

    /**
     * Parses clock-formatted durations such as `"3:45"` or `"1:02:10"` returned by InnerTube.
     */
    fun parseClockDurationMs(text: String?): Long? {
        if (text.isNullOrBlank()) return null
        val parts = text.trim().split(':')
        if (parts.size !in 2..3) return null
        val numbers = parts.map { it.trim().toLongOrNull() ?: return null }
        val totalSeconds = when (numbers.size) {
            2 -> numbers[0] * 60L + numbers[1]
            3 -> numbers[0] * 3600L + numbers[1] * 60L + numbers[2]
            else -> return null
        }
        return if (totalSeconds > 0L) totalSeconds * 1000L else null
    }

    /**
     * Parses view count labels such as `"123,456,789 views"`, `"1.4M views"`, or `"850K views"`.
     */
    fun parseViewCount(text: String?): Long? {
        if (text.isNullOrBlank()) return null
        val normalized = text.lowercase().trim()
        val abbreviated = Regex("""(\d+(?:\.\d+)?)\s*([kmb])\b""").find(normalized)
        if (abbreviated != null) {
            val number = abbreviated.groupValues[1].toDoubleOrNull() ?: return null
            val multiplier = when (abbreviated.groupValues[2]) {
                "k" -> 1_000.0
                "m" -> 1_000_000.0
                "b" -> 1_000_000_000.0
                else -> 1.0
            }
            return (number * multiplier).toLong().takeIf { it > 0L }
        }
        val digits = normalized.filter { it.isDigit() }
        return digits.toLongOrNull()?.takeIf { it > 0L }
    }

    fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        var decoded = input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        decoded = NUMERIC_ENTITY_REGEX.replace(decoded) { match ->
            val cp = match.groupValues[1].toIntOrNull()
            if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else match.value
        }
        decoded = HEX_ENTITY_REGEX.replace(decoded) { match ->
            val cp = match.groupValues[1].toIntOrNull(16)
            if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else match.value
        }
        return decoded
    }

    fun rankCandidates(
        songTitle: String,
        songArtist: String,
        songDurationMs: Long,
        candidates: List<MusicVideoCandidate>
    ): List<MusicVideoCandidate> {
        return candidates
            .asSequence()
            .filter { it.videoId.isNotBlank() }
            .distinctBy { it.videoId }
            .map { candidate ->
                candidate.copy(
                    title = decodeHtmlEntities(candidate.title),
                    channelTitle = decodeHtmlEntities(candidate.channelTitle),
                    score = scoreCandidate(songTitle, songArtist, songDurationMs, candidate)
                )
            }
            .sortedByDescending { it.score }
            .toList()
    }

    fun scoreCandidate(
        songTitle: String,
        songArtist: String,
        songDurationMs: Long,
        candidate: MusicVideoCandidate
    ): Int {
        var score = 0

        val rawSongTitleLower = songTitle.lowercase()
        val cleanTitle = cleanTitleForSearch(songTitle)
        val cleanArtist = cleanArtistForSearch(songArtist)

        val normSongTitle = normalizeForMatch(cleanTitle)
        val normSongArtist = normalizeForMatch(cleanArtist)
        val normVideoTitle = normalizeForMatch(decodeHtmlEntities(candidate.title))
        val normChannel = normalizeForMatch(decodeHtmlEntities(candidate.channelTitle))

        // 1. Song title match
        if (normSongTitle.isNotEmpty()) {
            if (normVideoTitle.contains(normSongTitle)) {
                score += 45
            } else {
                val titleTokens = tokenize(normSongTitle)
                if (titleTokens.isNotEmpty()) {
                    val matched = titleTokens.count { normVideoTitle.contains(it) }
                    score += ((matched.toFloat() / titleTokens.size) * 35f).roundToInt()
                    if (matched == 0) {
                        score -= 30
                    }
                }
            }
        }

        // 2. Artist match in title or channel name
        if (normSongArtist.isNotEmpty()) {
            val artistTokens = tokenize(normSongArtist)
            val titleHasArtist = normVideoTitle.contains(normSongArtist) ||
                (artistTokens.isNotEmpty() && artistTokens.all { normVideoTitle.contains(it) })
            val channelHasArtist = normChannel.contains(normSongArtist) ||
                (artistTokens.isNotEmpty() && artistTokens.all { normChannel.contains(it) })

            if (titleHasArtist) score += 25
            if (channelHasArtist) score += 25
            if (!titleHasArtist && !channelHasArtist) {
                val partialMatches = artistTokens.count { normVideoTitle.contains(it) || normChannel.contains(it) }
                score += if (partialMatches > 0) 8 else -20
            }
        }

        // 3. Official music video & official channel signals
        val lowerVideoTitle = decodeHtmlEntities(candidate.title).lowercase()
        val lowerChannel = decodeHtmlEntities(candidate.channelTitle).lowercase()
        when {
            lowerVideoTitle.contains("official music video") ||
                lowerVideoTitle.contains("official mv") -> score += 35
            lowerVideoTitle.contains("official video") -> score += 28
            lowerVideoTitle.contains("music video") -> score += 18
            lowerVideoTitle.contains("m/v") || lowerVideoTitle.contains("(mv)") || lowerVideoTitle.contains("[mv]") -> score += 20
        }
        if (lowerChannel.contains("vevo")) {
            score += 18
        }
        if (lowerChannel.endsWith(" - topic")) {
            // Auto-generated audio topic channel is accurate, though less preferred than a real music video.
            score -= 8
        }

        // 4. Penalize non-music-video variants unless explicitly part of the song's own title
        for ((keyword, penalty) in UNWANTED_VARIANT_PENALTIES) {
            if (lowerVideoTitle.contains(keyword) && !rawSongTitleLower.contains(keyword)) {
                score += penalty
            }
        }

        // 5. Duration proximity (official videos often have 15-75s of intro/outro)
        val videoDurationMs = candidate.durationMs
        if (songDurationMs > 0L && videoDurationMs != null && videoDurationMs > 0L) {
            val diffMs = videoDurationMs - songDurationMs
            val absDiffMs = abs(diffMs)
            score += when {
                videoDurationMs < 45_000L && songDurationMs > 90_000L -> -40 // Short teaser/clip
                videoDurationMs > songDurationMs * 2.5 && videoDurationMs > 10 * 60_000L -> -40 // Full album/loop
                absDiffMs <= 20_000L -> 18
                diffMs in 20_001L..90_000L -> 12 // Intro/outro padding on official MV
                absDiffMs <= 60_000L -> 8
                absDiffMs <= 120_000L -> 0
                else -> -20
            }
        }

        // 6. Subtle popularity tie-breaker (up to +10)
        val views = candidate.viewCount
        if (views != null && views > 0L) {
            score += (ln(views.toDouble() + 1.0) / ln(10.0)).roundToInt().coerceIn(0, 10)
        }

        // 7. Mild preference for directly embeddable videos when otherwise equal,
        // while keeping embed-restricted official music videos eligible for watch-page playback.
        if (!candidate.embeddable) {
            score -= 8
        }

        return score
    }

    internal fun normalizeForMatch(text: String): String {
        return NON_ALNUM_REGEX
            .replace(text.lowercase(), " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun tokenize(normalized: String): List<String> {
        return normalized
            .split(' ')
            .filter { it.length >= 2 }
            .distinct()
    }
}
