package com.ttop.audiodeck.extensions.media

import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.utilities.collapseSpaces
import org.jaudiotagger.tag.reference.GenreTypes
import java.util.Locale

/**
 * Standard compound genre names that legitimately contain "/" and should not be split
 * into separate genres when parsing slash-delimited tags (includes ID3v1 #62 "Pop/Funk"
 * and common Apple Music / iTunes compound genres).
 */
private val PROTECTED_COMPOUND_GENRES = listOf(
    "R&B/Soul",
    "Hip-Hop/Rap",
    "Hip Hop/Rap",
    "Pop/Funk",
    "Drum/Bass",
    "Stage/Screen",
    "Film/TV",
    "A/V",
    "Lo-Fi/Chill",
    "Neo-Soul/R&B"
)

private val GENRE_SPLIT_REGEX = Regex("""\u0000|\s*[;|,\\/]\s*""")
private val ID3_PREFIX_TOKEN_REGEX = Regex("""^\(([0-9]+|RX|CR)\)""", RegexOption.IGNORE_CASE)

private val UPPERCASE_GENRE_ACRONYMS = setOf(
    "r&b", "edm", "idm", "ost", "ebm", "mpb", "uk", "us", "dj", "aor",
    "asmr", "dnb", "nwobhm", "j-pop", "k-pop", "c-pop", "j-rock", "k-rock",
    "a/v", "tv"
)

private val SPECIAL_CASED_GENRE_WORDS = mapOf(
    "r&b" to "R&B",
    "j-pop" to "J-Pop",
    "k-pop" to "K-Pop",
    "c-pop" to "C-Pop",
    "j-rock" to "J-Rock",
    "k-rock" to "K-Rock",
    "lo-fi" to "Lo-Fi",
    "hi-nrg" to "Hi-NRG",
    "nu-metal" to "Nu-Metal",
    "post-punk" to "Post-Punk",
    "post-rock" to "Post-Rock",
    "synth-pop" to "Synth-Pop",
    "hip-hop" to "Hip-Hop",
    "trip-hop" to "Trip-Hop",
    "d&b" to "D&B",
    "a/v" to "A/V",
    "film/tv" to "Film/TV",
    "r&b/soul" to "R&B/Soul",
    "hip-hop/rap" to "Hip-Hop/Rap",
    "neo-soul/r&b" to "Neo-Soul/R&B"
)

private val LOWERCASE_CONNECTORS = setOf("and", "of", "the", "in", "on", "to", "for", "at", "by", "n")

/**
 * Splits and normalizes a raw genre tag string into individual canonical genre names.
 *
 * Handles:
 * - Multi-genre delimiters (`;`, `,`, `|`, `\`, `/`, and null-byte `\u0000`) while preserving
 *   standard compound genres like `"R&B/Soul"`, `"Hip-Hop/Rap"`, and `"Pop/Funk"`.
 * - ID3v1 numeric codes (`"17"` -> `"Rock"`) and ID3v2.3 `TCON` expressions
 *   (`"(17)"`, `"(17)Rock"`, `"(4)Eurodisco"`, `"(17)(32)"`, `"(RX)"`, `"(CR)"`).
 * - Whitespace collapsing, placeholder filtering (`"<unknown>"`), and case-insensitive deduplication.
 */
fun String?.splitGenreNames(): List<String> {
    if (isNullOrBlank()) return emptyList()
    val cleaned = trim().collapseSpaces()
    if (cleaned.isEmpty() || cleaned.equals("<unknown>", ignoreCase = true)) {
        return emptyList()
    }

    val placeholders = LinkedHashMap<String, String>()
    var working = cleaned
    val sortedProtected = PROTECTED_COMPOUND_GENRES.sortedByDescending { it.length }
    for ((index, protectedName) in sortedProtected.withIndex()) {
        if (working.contains(protectedName, ignoreCase = true)) {
            val regex = Regex("(?i)(?<![\\p{L}\\p{N}])${Regex.escape(protectedName)}(?![\\p{L}\\p{N}])")
            if (regex.containsMatchIn(working)) {
                val token = "\uE000GENRE_${index}\uE001"
                working = regex.replace(working) { match ->
                    placeholders.putIfAbsent(token, match.value)
                    token
                }
            }
        }
    }

    val rawParts = GENRE_SPLIT_REGEX.split(working)
    val seen = LinkedHashSet<String>()
    val result = ArrayList<String>(rawParts.size)

    for (rawPart in rawParts) {
        var restored = rawPart
        for ((token, original) in placeholders) {
            if (restored.contains(token)) {
                restored = restored.replace(token, original)
            }
        }
        val part = restored.trim().collapseSpaces()
        if (part.isEmpty()) continue

        for (decoded in decodeId3GenreToken(part)) {
            val candidate = decoded.trim().collapseSpaces()
            if (candidate.isEmpty() || candidate.equals("<unknown>", ignoreCase = true)) continue
            val key = candidate.lowercase(Locale.ROOT)
            if (seen.add(key)) {
                result.add(candidate)
            }
        }
    }

    return result
}

/**
 * Normalizes an iterable of raw genre tag values (e.g., multiple Vorbis/ID3v2.4 `GENRE` frames)
 * into a deduplicated list of individual genre names.
 */
fun normalizeGenreValues(values: Iterable<String>): List<String> {
    val seen = LinkedHashSet<String>()
    val result = ArrayList<String>()
    for (raw in values) {
        for (genre in raw.splitGenreNames()) {
            val key = genre.lowercase(Locale.ROOT)
            if (seen.add(key)) {
                result.add(genre)
            }
        }
    }
    return result
}

fun Song.genreNames(): List<String> = genreName.splitGenreNames()

/**
 * Chooses the best display casing among case-variant spellings of the same genre
 * (e.g., `"Rock"` vs `"rock"` vs `"ROCK"`).
 *
 * Picks the most frequent spelling; on ties, prefers mixed-case over all-uppercase
 * over all-lowercase, then lexicographical order for determinism.
 */
fun chooseCanonicalGenreName(variantCounts: Map<String, Int>): String {
    if (variantCounts.isEmpty()) return ""
    return variantCounts.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }
                .thenByDescending { casingScore(it.key) }
                .thenBy { it.key }
        )
        .first()
        .key
}

private fun casingScore(name: String): Int {
    val hasUpper = name.any { it.isUpperCase() }
    val hasLower = name.any { it.isLowerCase() }
    return when {
        hasUpper && hasLower -> 3
        hasUpper -> 2
        else -> 1
    }
}

/**
 * Appends [genreToAdd] to an existing tag editor genre string using consistent `"; "`
 * separation while preventing case-insensitive duplicates.
 */
fun appendGenreTag(existing: String, genreToAdd: String): String {
    val additions = genreToAdd.splitGenreNames()
    if (additions.isEmpty()) return existing
    val current = existing.splitGenreNames().toMutableList()
    val seen = current.mapTo(HashSet(current.size)) { it.lowercase(Locale.ROOT) }
    for (addition in additions) {
        if (seen.add(addition.lowercase(Locale.ROOT))) {
            current.add(addition)
        }
    }
    return current.joinToString("; ")
}

/**
 * Properly title-cases a genre string (such as lowercase MusicBrainz genre names),
 * preserving known acronyms (`R&B`, `EDM`, `Lo-Fi`, `J-Pop`, etc.) and hyphen/slash boundaries.
 */
fun String.titleCaseGenre(): String {
    val cleaned = trim().collapseSpaces()
    if (cleaned.isEmpty()) return ""
    val lowerWhole = cleaned.lowercase(Locale.ROOT)
    SPECIAL_CASED_GENRE_WORDS[lowerWhole]?.let { return it }

    val words = cleaned.split(" ")
    return words.mapIndexed { index, word ->
        titleCaseGenreWord(word, isFirstWord = index == 0)
    }.joinToString(" ")
}

private fun titleCaseGenreWord(word: String, isFirstWord: Boolean): String {
    if (word.isEmpty()) return word
    val lower = word.lowercase(Locale.ROOT)
    SPECIAL_CASED_GENRE_WORDS[lower]?.let { return it }
    if (lower in UPPERCASE_GENRE_ACRONYMS) {
        return lower.uppercase(Locale.ROOT)
    }
    if (!isFirstWord && lower in LOWERCASE_CONNECTORS) {
        return lower
    }
    if (word.contains('-')) {
        return word.split('-').joinToString("-") { segment ->
            titleCaseGenreWord(segment, isFirstWord = true)
        }
    }
    if (word.contains('/')) {
        return word.split('/').joinToString("/") { segment ->
            titleCaseGenreWord(segment, isFirstWord = true)
        }
    }
    return lower.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
    }
}

private fun decodeId3GenreToken(token: String): List<String> {
    if (token.isEmpty()) return emptyList()

    // ID3v2.3 escaped literal parenthesis "((" -> "("
    if (token.startsWith("((")) {
        val unescaped = token.removePrefix("(").trim()
        return if (unescaped.isNotEmpty()) listOf(unescaped) else emptyList()
    }

    var remaining = token
    val prefixGenres = ArrayList<String>()
    var matchedPrefixCount = 0

    while (true) {
        val match = ID3_PREFIX_TOKEN_REGEX.find(remaining) ?: break
        matchedPrefixCount++
        val code = match.groupValues[1]
        remaining = remaining.substring(match.range.last + 1).trimStart()
        val resolved = resolveId3Code(code)
        if (!resolved.isNullOrBlank()) {
            prefixGenres.add(resolved)
        }
    }

    if (matchedPrefixCount > 0) {
        // Unescape any leading "((" in the refinement text
        val refined = if (remaining.startsWith("((")) {
            remaining.removePrefix("(").trim()
        } else {
            remaining.trim()
        }
        // Single ID3v2.3 prefix followed by refinement text, e.g. "(17)Rock" or "(4)Eurodisco"
        if (matchedPrefixCount == 1 && refined.isNotEmpty()) {
            return listOf(refined)
        }
        val out = ArrayList<String>(prefixGenres.size + 1)
        out.addAll(prefixGenres)
        if (refined.isNotEmpty()) {
            out.add(refined)
        }
        return out
    }

    // Pure numeric ID3v1 code (without parentheses), e.g. "17" -> "Rock"
    val numericId = token.toIntOrNull()
    if (numericId != null) {
        if (numericId == 255) return emptyList()
        val mapped = lookupId3GenreById(numericId)
        return if (!mapped.isNullOrBlank()) listOf(mapped) else listOf(token)
    }

    return listOf(token)
}

private fun resolveId3Code(code: String): String? {
    return when {
        code.equals("RX", ignoreCase = true) -> "Remix"
        code.equals("CR", ignoreCase = true) -> "Cover"
        else -> {
            val id = code.toIntOrNull() ?: return null
            if (id == 255) return null
            lookupId3GenreById(id)
        }
    }
}

private fun lookupId3GenreById(id: Int): String? {
    return runCatching { GenreTypes.getInstanceOf().getValueForId(id) }.getOrNull()
}
