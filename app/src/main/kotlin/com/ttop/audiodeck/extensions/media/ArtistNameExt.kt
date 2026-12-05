package com.ttop.audiodeck.extensions.media

import android.content.Context
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.utilities.collapseSpaces
import com.ttop.audiodeck.util.Preferences
import org.koin.core.context.GlobalContext
import java.util.regex.Pattern

/**
 * A pattern that matches any artist name containing some sequences like "feat.", "ft.", "featuring"
 * and/or other special characters like "/" and ";".
 */
private val artistNamePattern = Pattern.compile("(.*)([(?\\s](feat(uring)?|ft|with)\\.? |\\s?[/;,]\\s?|\\s+x\\s+)(.*)")

/**
 * Well-known artist/band names that legitimately include common multi-artist delimiters
 * (e.g., "/", "&", ",", "+", "and") and should not be split apart.
 */
private val DEFAULT_WHITELISTED_ARTISTS = listOf(
    "Crosby, Stills, Nash & Young",
    "Crosby, Stills & Nash",
    "Earth, Wind & Fire",
    "Emerson, Lake & Palmer",
    "Blood, Sweat & Tears",
    "Peter, Paul and Mary",
    "Peter, Paul & Mary",
    "Daryl Hall & John Oates",
    "Tom Petty and the Heartbreakers",
    "Tom Petty & The Heartbreakers",
    "Bruce Springsteen & The E Street Band",
    "Bob Marley & The Wailers",
    "Florence + The Machine",
    "Florence and the Machine",
    "Nick Cave & The Bad Seeds",
    "Gladys Knight & The Pips",
    "Smokey Robinson & The Miracles",
    "Sly & The Family Stone",
    "Siouxsie and the Banshees",
    "Echo & The Bunnymen",
    "Hootie & The Blowfish",
    "The Mamas & The Papas",
    "Huey Lewis & The News",
    "Huey Lewis and the News",
    "Katrina & The Waves",
    "Katrina and the Waves",
    "Patti LaBelle & The Bluebelles",
    "Martha & The Vandellas",
    "Ike & Tina Turner",
    "Sonny & Cher",
    "Simon & Garfunkel",
    "Simon and Garfunkel",
    "Hall & Oates",
    "Kool & The Gang",
    "Mumford & Sons",
    "Above & Beyond",
    "Of Monsters and Men",
    "Coheed and Cambria",
    "Belle and Sebastian",
    "Tegan and Sara",
    "Angus & Julia Stone",
    "Chase & Status",
    "Iron & Wine",
    "Brooks & Dunn",
    "Dan + Shay",
    "She & Him",
    "KC & The Sunshine Band",
    "KC and the Sunshine Band",
    "Tyler, The Creator",
    "AC/DC",
    "Guns N' Roses",
    "Salt-N-Pepa",
    "Run-D.M.C.",
    "blink-182",
    "alt-J",
    "The xx",
    "X Ambassadors",
    "Lil Nas X",
    "Charli XCX",
    "Static-X",
    "X Japan",
    "R&B",
    "Various Artists",
)

private val parenthesizedFeatureRegex = Regex(
    """[(\[]\s*(?:feat\.?|ft\.?|featuring|with)\s+([^)\]]+)[)\]]""",
    RegexOption.IGNORE_CASE
)

fun String.extractMainArtistName(): String {
    val matcher = artistNamePattern.matcher(lowercase())
    if (matcher.matches()) {
        val goIndex = matcher.start(2)
        return this.substring(0, goIndex).trim()
    }
    return this
}

/**
 * Splits a potentially multi-artist tag string into individual canonical artist names.
 * Preserves whitelisted band names (even when embedded in collaborations), supports ID3v2.4/Vorbis
 * null-byte separators, parenthesized feature clauses, and user-configured delimiters.
 */
fun String?.splitArtistNames(
    enabled: Boolean = Preferences.splitMultiArtists,
    separators: Set<String> = Preferences.artistSeparators,
    extraWhitelist: Set<String> = Preferences.artistSplitWhitelist,
): List<String> {
    if (isNullOrBlank()) return emptyList()
    val cleaned = trim().collapseSpaces()
    if (cleaned.isEmpty()) return emptyList()
    if (cleaned.isArtistNameUnknown() || cleaned.isVariousArtists()) return listOf(cleaned)
    if (!enabled) return listOf(cleaned)

    // Protect whitelisted artist names with placeholders before splitting so collaborations like
    // "Tyler, The Creator; Kali Uchis" or "AC/DC & Metallica" preserve the band name intact.
    val allWhitelist = buildList {
        extraWhitelist.forEach { entry ->
            val trimmed = entry.trim()
            if (trimmed.isNotEmpty()) add(trimmed)
        }
        addAll(DEFAULT_WHITELISTED_ARTISTS)
    }.distinctBy { it.lowercase() }
        .sortedByDescending { it.length }

    val placeholders = LinkedHashMap<String, String>()
    var working = cleaned
    for ((index, protectedName) in allWhitelist.withIndex()) {
        if (working.contains(protectedName, ignoreCase = true)) {
            val regex = Regex("(?i)(?<![\\p{L}\\p{N}])${Regex.escape(protectedName)}(?![\\p{L}\\p{N}])")
            if (regex.containsMatchIn(working)) {
                val token = "\uE000ARTIST_${index}\uE001"
                working = regex.replace(working) { match ->
                    placeholders.putIfAbsent(token, match.value)
                    token
                }
            }
        }
    }

    // Extract parenthesized/bracketed feature clauses like "Artist A (feat. Artist B & Artist C)"
    if ("feat" in separators || "with" in separators) {
        working = parenthesizedFeatureRegex.replace(working) { match ->
            "\u0000${match.groupValues[1]}\u0000"
        }
    }

    val delimiterParts = buildList {
        // Always split on null byte (standard ID3v2.4 / Vorbis multi-value separator)
        add("\u0000")
        if (";" in separators) add("""\s*;\s*""")
        if ("/" in separators) add("""\s*/\s*""")
        if ("," in separators) add("""\s*,\s*""")
        if ("&" in separators) add("""\s+&\s+""")
        if ("+" in separators) add("""\s+\+\s+""")
        if ("feat" in separators) add("""(?i)\s+(?:feat\.?|ft\.?|featuring)\s+""")
        if ("with" in separators) add("""(?i)\s+with\s+""")
        if ("x" in separators) add("""(?i)\s+x\s+""")
        if ("and" in separators) add("""(?i)\s+and\s+""")
    }

    val splitRegex = Regex(delimiterParts.joinToString("|"))
    val rawParts = splitRegex.split(working)

    val seen = LinkedHashSet<String>()
    val result = ArrayList<String>(rawParts.size)
    for (raw in rawParts) {
        var restored = raw
        for ((token, original) in placeholders) {
            if (restored.contains(token)) {
                restored = restored.replace(token, original)
            }
        }
        val candidate = restored
            .trim()
            .trimStart('(', '[')
            .let { s ->
                // Strip stray unmatched trailing ')' or ']' left over from non-standard feature tags
                var out = s
                while (out.endsWith(")") && out.count { it == '(' } < out.count { it == ')' }) {
                    out = out.dropLast(1).trimEnd()
                }
                while (out.endsWith("]") && out.count { it == '[' } < out.count { it == ']' }) {
                    out = out.dropLast(1).trimEnd()
                }
                out
            }
            .collapseSpaces()
        if (candidate.isNotEmpty()) {
            val key = candidate.lowercase()
            if (seen.add(key)) {
                result.add(candidate)
            }
        }
    }

    return if (result.isEmpty()) listOf(cleaned) else result
}

fun Song.artistNames(useAlbumArtist: Boolean = Preferences.onlyAlbumArtists): List<String> {
    val raw = if (useAlbumArtist && !albumArtistName.isNullOrBlank()) albumArtistName else artistName
    return raw.splitArtistNames()
}

fun Album.artistNames(useAlbumArtist: Boolean = Preferences.onlyAlbumArtists): List<String> {
    val raw = if (useAlbumArtist && !albumArtistName.isNullOrBlank()) albumArtistName else artistName
    return raw.splitArtistNames()
}

fun String.displayArtistName(): String {
    val context = GlobalContext.get().get<Context>()
    return when {
        isArtistNameUnknown() -> context.getString(R.string.unknown_artist)
        isVariousArtists() -> context.getString(R.string.various_artists)
        else -> this
    }
}

internal fun String?.isVariousArtists(): Boolean {
    if (isNullOrBlank())
        return false
    if (this.equals(Artist.VARIOUS_ARTISTS_DISPLAY_NAME, ignoreCase = true))
        return true
    return false
}

internal fun String?.isArtistNameUnknown(): Boolean =
    !isNullOrBlank() && trim().let { it.equals("unknown", true) || it.equals("<unknown>", true) }
