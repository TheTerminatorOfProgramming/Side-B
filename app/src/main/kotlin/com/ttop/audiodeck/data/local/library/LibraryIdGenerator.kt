package com.ttop.audiodeck.data.local.library

import com.ttop.audiodeck.extensions.utilities.collapseSpaces
import java.util.Locale

object LibraryIdGenerator {

    private const val FNV_OFFSET_BASIS = -0x340d631b7bdddcdbL
    private const val FNV_PRIME = 0x100000001b3L

    /**
     * Mask to keep generated IDs strictly positive and disjoint from
     * [com.ttop.audiodeck.data.repository.RealArtistRepository.SYNTHETIC_ID_FLAG] (bit 62).
     */
    private const val POSITIVE_62_BIT_MASK = 0x3FFF_FFFF_FFFF_FFFFL

    private val COVER_ART_PRIORITY = listOf(
        "cover.jpg", "album.jpg", "folder.jpg", "front.jpg",
        "cover.png", "album.png", "folder.png", "front.png",
        "cover.jpeg", "album.jpeg", "folder.jpeg", "front.jpeg",
        "cover.webp", "album.webp", "folder.webp", "front.webp"
    )

    private val YEAR_REGEX = Regex("""\b(1[0-9]{3}|2[0-9]{3})\b""")
    private val LEADING_INT_REGEX = Regex("""^\s*(\d+)""")

    fun songId(contentUri: String): Long = stablePositiveId("song:$contentUri")

    fun albumId(albumName: String, disambiguator: String): Long {
        val normAlbum = albumName.trim().lowercase(Locale.ROOT)
        val normKey = disambiguator.trim().lowercase(Locale.ROOT)
        return stablePositiveId("album:$normAlbum\u0000$normKey")
    }

    fun artistId(artistName: String): Long {
        val norm = artistName.trim().lowercase(Locale.ROOT)
        return stablePositiveId("artist:$norm")
    }

    fun genreId(genreName: String?): Long {
        val norm = genreName?.trim()?.collapseSpaces()?.lowercase(Locale.ROOT)
        if (norm.isNullOrEmpty()) return -1L
        return stablePositiveId("genre:$norm")
    }

    internal fun stablePositiveId(input: String): Long {
        var hash = FNV_OFFSET_BASIS
        for (ch in input) {
            hash = hash xor ch.code.toLong()
            hash *= FNV_PRIME
        }
        val masked = hash and POSITIVE_62_BIT_MASK
        return if (masked == 0L) 1L else masked
    }

    fun parseTrackNumber(trackTag: String?, discTag: String?): Int {
        val track = parseLeadingInt(trackTag)
        val disc = parseLeadingInt(discTag)
        if (track <= 0 && disc <= 0) return 0
        val safeTrack = track.coerceAtLeast(0)
        return if (disc > 0) disc * 1000 + safeTrack else safeTrack
    }

    fun parseYear(dateTag: String?): Int {
        if (dateTag.isNullOrBlank()) return 0
        val match = YEAR_REGEX.find(dateTag) ?: return 0
        return match.groupValues[1].toIntOrNull() ?: 0
    }

    private fun parseLeadingInt(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val match = LEADING_INT_REGEX.find(raw) ?: return 0
        return match.groupValues[1].toIntOrNull() ?: 0
    }

    fun isAudioFile(displayName: String, mimeType: String?): Boolean =
        AudioFormatSupport.isAudioFile(displayName, mimeType)

    fun coverArtPriority(displayName: String): Int {
        return COVER_ART_PRIORITY.indexOf(displayName.lowercase(Locale.ROOT))
    }

    fun isLyricsFile(displayName: String): Boolean {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext == "lrc" || ext == "ttml"
    }

    fun findMatchingLyricsUri(
        audioFileName: String,
        artistName: String,
        title: String,
        siblingLyricsFiles: List<Pair<String, String>>
    ): String? {
        if (siblingLyricsFiles.isEmpty()) return null
        val baseFileName = audioFileName.substringBeforeLast('.')
        val artistTitle = "$artistName - $title"

        val candidates = listOf(baseFileName, artistTitle)
            .filter { it.isNotBlank() }
            .map { it.lowercase(Locale.ROOT) }

        // Prefer .lrc over .ttml, exact base name match first, then substring match.
        val sortedSiblings = siblingLyricsFiles.sortedBy { (name, _) ->
            if (name.endsWith(".lrc", ignoreCase = true)) 0 else 1
        }

        for (candidate in candidates) {
            sortedSiblings.firstOrNull { (name, _) ->
                name.substringBeforeLast('.').equals(candidate, ignoreCase = true)
            }?.let { return it.second }
        }

        for (candidate in candidates) {
            sortedSiblings.firstOrNull { (name, _) ->
                name.lowercase(Locale.ROOT).contains(candidate)
            }?.let { return it.second }
        }
        return null
    }

    /**
     * Converts a SAF tree document ID (such as `"primary:Music/Rock"` or `"1234-5678:Audio"`)
     * into a clean, canonical virtual path string suitable for folder browsing, display,
     * backup path matching, and M3U playlists.
     */
    fun resolveVirtualPathFromTreeDocId(authority: String?, treeDocId: String): String {
        val cleaned = treeDocId.trimEnd('/')
        if (cleaned.isEmpty()) return "/SAF/${authority ?: "documents"}"
        val colonIdx = cleaned.indexOf(':')
        if (colonIdx > 0) {
            val volume = cleaned.substring(0, colonIdx)
            val relative = cleaned.substring(colonIdx + 1).trimStart('/')
            val base = when {
                volume.equals("primary", ignoreCase = true) -> "/storage/emulated/0"
                volume.equals("home", ignoreCase = true) -> "/storage/emulated/0/Documents"
                else -> "/storage/$volume"
            }
            return if (relative.isEmpty()) base else "$base/$relative"
        }
        return "/SAF/${authority ?: "documents"}/${cleaned.trimStart('/')}"
    }

    fun resolveDisplayNameFromVirtualPath(virtualPath: String): String {
        val trimmed = virtualPath.trimEnd('/')
        if (trimmed.isEmpty()) return virtualPath
        return when {
            trimmed == "/storage/emulated/0" -> "Internal Storage"
            trimmed.startsWith("/storage/emulated/0/") ->
                trimmed.removePrefix("/storage/emulated/0/")
            trimmed.startsWith("/storage/") ->
                trimmed.removePrefix("/storage/")
            else -> trimmed.substringAfterLast('/')
        }
    }
}
