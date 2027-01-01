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

package com.ttop.audiodeck.data.local.library

import java.util.Locale

enum class RenameTemplatePreset(val template: String) {
    TRACK_TITLE("%track% - %title%"),
    TRACK_ARTIST_TITLE("%track% - %artist% - %title%"),
    ARTIST_TITLE("%artist% - %title%"),
    DISC_TRACK_TITLE("%disc%-%track% - %title%")
}

data class BatchRenameInput(
    val id: Long,
    val currentFileName: String,
    val folderPath: String,
    val title: String,
    val artistName: String,
    val albumName: String,
    val albumArtistName: String? = null,
    val genreName: String? = null,
    val year: Int = 0,
    val trackNumber: Int = 0
)

enum class RenameItemStatus {
    READY,
    UNCHANGED,
    CONFLICT,
    INVALID_TEMPLATE
}

data class BatchRenamePlanItem(
    val input: BatchRenameInput,
    val proposedFileName: String,
    val status: RenameItemStatus
)

data class BatchRenamePlan(
    val items: List<BatchRenamePlanItem>
) {
    val readyItems: List<BatchRenamePlanItem>
        get() = items.filter { it.status == RenameItemStatus.READY }

    val unchangedCount: Int
        get() = items.count { it.status == RenameItemStatus.UNCHANGED }

    val conflictCount: Int
        get() = items.count { it.status == RenameItemStatus.CONFLICT }

    val invalidCount: Int
        get() = items.count { it.status == RenameItemStatus.INVALID_TEMPLATE }
}

object BatchFileRenamer {

    private const val MAX_STEM_LENGTH = 180
    private val ILLEGAL_CHARS_REGEX = Regex("""[\\/:*?"<>|\u0000-\u001F]""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val EMPTY_SEPARATOR_DASH_REGEX = Regex("""(?:\s*-\s*){2,}""")
    private val TOKEN_REGEX = Regex("""%[a-zA-Z]+%""")

    val supportedTokens: List<String> = listOf(
        "%track%",
        "%disc%",
        "%title%",
        "%artist%",
        "%album%",
        "%albumartist%",
        "%year%",
        "%genre%"
    )

    fun extractDiscNumber(rawTrackNumber: Int): Int {
        return if (rawTrackNumber >= 1000) rawTrackNumber / 1000 else 0
    }

    fun extractTrackNumber(rawTrackNumber: Int): Int {
        if (rawTrackNumber <= 0) return 0
        return if (rawTrackNumber >= 1000) rawTrackNumber % 1000 else rawTrackNumber
    }

    fun extractExtension(fileName: String): String {
        val lastDot = fileName.lastIndexOf('.')
        if (lastDot <= 0 || lastDot == fileName.lastIndex) return ""
        val ext = fileName.substring(lastDot)
        return if (ext.length <= 10 && ext.none { it == '/' || it == '\\' }) ext else ""
    }

    fun sanitizeFileNameSegment(raw: String): String {
        return raw
            .replace(ILLEGAL_CHARS_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .trim('.')
            .trim()
    }

    fun formatFileName(input: BatchRenameInput, template: String): String {
        if (template.isBlank()) return ""
        val disc = extractDiscNumber(input.trackNumber)
        val track = extractTrackNumber(input.trackNumber)
        val trackFormatted = if (track > 0) String.format(Locale.US, "%02d", track) else ""
        val discFormatted = if (disc > 0) disc.toString() else ""
        val albumArtist = input.albumArtistName?.takeIf { it.isNotBlank() } ?: input.artistName
        val yearFormatted = if (input.year > 0) input.year.toString() else ""

        val replaced = TOKEN_REGEX.replace(template) { match ->
            when (match.value.lowercase(Locale.US)) {
                "%track%" -> trackFormatted
                "%disc%" -> discFormatted
                "%title%" -> sanitizeFileNameSegment(input.title)
                "%artist%" -> sanitizeFileNameSegment(input.artistName)
                "%album%" -> sanitizeFileNameSegment(input.albumName)
                "%albumartist%" -> sanitizeFileNameSegment(albumArtist)
                "%year%" -> yearFormatted
                "%genre%" -> sanitizeFileNameSegment(input.genreName.orEmpty())
                else -> match.value
            }
        }

        val cleanedStem = replaced
            .replace(ILLEGAL_CHARS_REGEX, " ")
            .replace(EMPTY_SEPARATOR_DASH_REGEX, " - ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .trimStart('-', '_', '.', ' ')
            .trimEnd('-', '_', '.', ' ')
            .trim()
            .take(MAX_STEM_LENGTH)
            .trimEnd('.', ' ')

        if (cleanedStem.isBlank()) return ""
        val extension = extractExtension(input.currentFileName)
        return "$cleanedStem$extension"
    }

    fun planRenames(
        inputs: List<BatchRenameInput>,
        template: String
    ): BatchRenamePlan {
        if (inputs.isEmpty()) return BatchRenamePlan(emptyList())

        val proposals = inputs.map { input ->
            input to formatFileName(input, template)
        }

        // Group by folder (case-insensitive) to detect intra-folder target collisions and
        // collisions against files that remain at their existing names.
        val targetCountsByFolder = HashMap<String, MutableMap<String, Int>>()
        val unchangedNamesByFolder = HashMap<String, MutableSet<String>>()

        for ((input, proposed) in proposals) {
            val folderKey = input.folderPath.trimEnd('/', '\\').lowercase(Locale.US)
            if (proposed.isBlank()) continue
            val currentLower = input.currentFileName.lowercase(Locale.US)
            val proposedLower = proposed.lowercase(Locale.US)

            if (proposed == input.currentFileName) {
                unchangedNamesByFolder.getOrPut(folderKey) { HashSet() }.add(currentLower)
            } else {
                val folderTargets = targetCountsByFolder.getOrPut(folderKey) { HashMap() }
                folderTargets[proposedLower] = (folderTargets[proposedLower] ?: 0) + 1
            }
        }

        val plannedItems = proposals.map { (input, proposed) ->
            val folderKey = input.folderPath.trimEnd('/', '\\').lowercase(Locale.US)
            val proposedLower = proposed.lowercase(Locale.US)
            val status = when {
                proposed.isBlank() -> RenameItemStatus.INVALID_TEMPLATE
                proposed == input.currentFileName -> RenameItemStatus.UNCHANGED
                (targetCountsByFolder[folderKey]?.get(proposedLower) ?: 0) > 1 -> RenameItemStatus.CONFLICT
                unchangedNamesByFolder[folderKey]?.contains(proposedLower) == true -> RenameItemStatus.CONFLICT
                else -> RenameItemStatus.READY
            }
            BatchRenamePlanItem(
                input = input,
                proposedFileName = proposed,
                status = status
            )
        }

        return BatchRenamePlan(plannedItems)
    }
}
