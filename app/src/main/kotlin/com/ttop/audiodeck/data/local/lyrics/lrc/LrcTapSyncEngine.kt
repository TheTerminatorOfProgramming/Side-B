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

package com.ttop.audiodeck.data.local.lyrics.lrc

import androidx.compose.runtime.Immutable
import java.util.Locale

@Immutable
data class TapSyncLine(
    val id: Int,
    val text: String,
    val timestampMs: Long? = null
)

@Immutable
data class TapSyncSnapshot(
    val lines: List<TapSyncLine>,
    val activeIndex: Int
)

@Immutable
data class TapSyncSession(
    val lines: List<TapSyncLine> = emptyList(),
    val activeIndex: Int = 0,
    val metadataHeaders: List<String> = emptyList(),
    val undoStack: List<TapSyncSnapshot> = emptyList()
) {
    val timedCount: Int
        get() = lines.count { it.timestampMs != null }

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    val isAllTimed: Boolean
        get() = lines.isNotEmpty() && timedCount == lines.size

    val currentLine: TapSyncLine?
        get() = lines.getOrNull(activeIndex)
}

object LrcTapSyncEngine {

    private const val MAX_UNDO_HISTORY = 120
    private val TIMESTAMP_PREFIX_REGEX = Regex("""^\s*\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]\s*(.*)$""")
    private val EXTRA_TIMESTAMP_REGEX = Regex("""^\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]\s*""")
    private val METADATA_TAG_REGEX = Regex("""^\s*\[([a-zA-Z]+):([^]]*)]\s*$""")

    fun parseFromText(rawText: String): TapSyncSession {
        if (rawText.isBlank()) return TapSyncSession()

        val headers = mutableListOf<String>()
        val parsedLines = mutableListOf<TapSyncLine>()
        var nextId = 0

        for (rawLine in rawText.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            val timestampMatch = TIMESTAMP_PREFIX_REGEX.matchEntire(trimmed)
            if (timestampMatch != null) {
                val minutes = timestampMatch.groupValues[1].toLongOrNull() ?: 0L
                val seconds = timestampMatch.groupValues[2].toLongOrNull() ?: 0L
                val fractionStr = timestampMatch.groupValues[3]
                val millis = parseFractionToMillis(fractionStr)
                val timestampMs = (minutes * 60_000L) + (seconds * 1_000L) + millis

                var content = timestampMatch.groupValues[4].trim()
                // Strip additional chained timestamps on the same line if present
                while (true) {
                    val chained = EXTRA_TIMESTAMP_REGEX.find(content) ?: break
                    content = content.removeRange(chained.range).trim()
                }

                if (content.isNotEmpty()) {
                    parsedLines += TapSyncLine(
                        id = nextId++,
                        text = content,
                        timestampMs = timestampMs
                    )
                }
                continue
            }

            val metaMatch = METADATA_TAG_REGEX.matchEntire(trimmed)
            if (metaMatch != null) {
                val tagName = metaMatch.groupValues[1].lowercase(Locale.US)
                // Preserve non-offset LRC metadata tags (ar, ti, al, by, length, etc.)
                if (tagName != "offset") {
                    headers += trimmed
                }
                continue
            }

            parsedLines += TapSyncLine(
                id = nextId++,
                text = trimmed,
                timestampMs = null
            )
        }

        val initialIndex = parsedLines.indexOfFirst { it.timestampMs == null }
            .let { if (it >= 0) it else 0 }

        return TapSyncSession(
            lines = parsedLines,
            activeIndex = initialIndex.coerceIn(0, (parsedLines.size - 1).coerceAtLeast(0)),
            metadataHeaders = headers,
            undoStack = emptyList()
        )
    }

    fun stampCurrentLine(session: TapSyncSession, positionMs: Long): TapSyncSession {
        return stampLineAt(session, session.activeIndex, positionMs)
    }

    fun stampLineAt(
        session: TapSyncSession,
        index: Int,
        positionMs: Long
    ): TapSyncSession {
        if (index !in session.lines.indices) return session
        val clampedMs = positionMs.coerceAtLeast(0L)
        val updatedLines = session.lines.toMutableList()
        updatedLines[index] = updatedLines[index].copy(timestampMs = clampedMs)
        val nextIndex = (index + 1).coerceAtMost(updatedLines.lastIndex)

        return session.copy(
            lines = updatedLines,
            activeIndex = nextIndex,
            undoStack = pushUndo(session)
        )
    }

    fun selectLine(session: TapSyncSession, index: Int): TapSyncSession {
        if (index !in session.lines.indices || index == session.activeIndex) return session
        return session.copy(activeIndex = index)
    }

    fun clearLineTimestamp(session: TapSyncSession, index: Int): TapSyncSession {
        if (index !in session.lines.indices) return session
        if (session.lines[index].timestampMs == null) {
            return session.copy(activeIndex = index)
        }
        val updatedLines = session.lines.toMutableList()
        updatedLines[index] = updatedLines[index].copy(timestampMs = null)
        return session.copy(
            lines = updatedLines,
            activeIndex = index,
            undoStack = pushUndo(session)
        )
    }

    fun nudgeLine(session: TapSyncSession, index: Int, deltaMs: Long): TapSyncSession {
        if (index !in session.lines.indices || deltaMs == 0L) return session
        val currentTs = session.lines[index].timestampMs ?: return session
        val updatedLines = session.lines.toMutableList()
        updatedLines[index] = updatedLines[index].copy(
            timestampMs = (currentTs + deltaMs).coerceAtLeast(0L)
        )
        return session.copy(
            lines = updatedLines,
            undoStack = pushUndo(session)
        )
    }

    fun nudgeAllTimedLines(session: TapSyncSession, deltaMs: Long): TapSyncSession {
        if (deltaMs == 0L || session.timedCount == 0) return session
        val updatedLines = session.lines.map { line ->
            val ts = line.timestampMs
            if (ts != null) {
                line.copy(timestampMs = (ts + deltaMs).coerceAtLeast(0L))
            } else {
                line
            }
        }
        return session.copy(
            lines = updatedLines,
            undoStack = pushUndo(session)
        )
    }

    fun clearAllTimestamps(session: TapSyncSession): TapSyncSession {
        if (session.timedCount == 0) return session
        return session.copy(
            lines = session.lines.map { it.copy(timestampMs = null) },
            activeIndex = 0,
            undoStack = pushUndo(session)
        )
    }

    fun undo(session: TapSyncSession): TapSyncSession {
        val last = session.undoStack.lastOrNull() ?: return session
        return session.copy(
            lines = last.lines,
            activeIndex = last.activeIndex.coerceIn(0, (last.lines.size - 1).coerceAtLeast(0)),
            undoStack = session.undoStack.dropLast(1)
        )
    }

    fun activePlayingLineIndex(session: TapSyncSession, positionMs: Long): Int {
        var matchedIndex = -1
        var matchedTimestamp = Long.MIN_VALUE
        session.lines.forEachIndexed { index, line ->
            val ts = line.timestampMs
            if (ts != null && ts <= positionMs && ts >= matchedTimestamp) {
                matchedTimestamp = ts
                matchedIndex = index
            }
        }
        return matchedIndex
    }

    fun formatTimestamp(positionMs: Long): String {
        val totalCentis = (positionMs.coerceAtLeast(0L) + 5L) / 10L
        val minutes = totalCentis / 6_000L
        val seconds = (totalCentis % 6_000L) / 100L
        val centis = totalCentis % 100L
        return String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, centis)
    }

    fun formatClock(positionMs: Long): String {
        val totalCentis = (positionMs.coerceAtLeast(0L) + 5L) / 10L
        val minutes = totalCentis / 6_000L
        val seconds = (totalCentis % 6_000L) / 100L
        val centis = totalCentis % 100L
        return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
    }

    fun exportLrc(session: TapSyncSession): String {
        if (session.lines.isEmpty() && session.metadataHeaders.isEmpty()) return ""
        return buildString {
            session.metadataHeaders.forEach { header ->
                appendLine(header)
            }
            session.lines.forEach { line ->
                val ts = line.timestampMs
                if (ts != null) {
                    append(formatTimestamp(ts))
                    append(' ')
                }
                appendLine(line.text)
            }
        }.trimEnd()
    }

    private fun pushUndo(session: TapSyncSession): List<TapSyncSnapshot> {
        val snapshot = TapSyncSnapshot(lines = session.lines, activeIndex = session.activeIndex)
        val combined = session.undoStack + snapshot
        return if (combined.size > MAX_UNDO_HISTORY) {
            combined.drop(combined.size - MAX_UNDO_HISTORY)
        } else {
            combined
        }
    }

    private fun parseFractionToMillis(fraction: String): Long {
        if (fraction.isEmpty()) return 0L
        val value = fraction.toLongOrNull() ?: return 0L
        return when (fraction.length) {
            1 -> value * 100L
            2 -> value * 10L
            else -> value.coerceAtMost(999L)
        }
    }
}
