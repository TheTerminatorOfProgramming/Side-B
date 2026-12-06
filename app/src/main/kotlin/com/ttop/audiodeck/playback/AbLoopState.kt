/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.playback

/**
 * Immutable state for A-B section repeat on the currently playing track.
 */
data class AbLoopState(
    val songId: Long = -1L,
    val startMs: Long? = null,
    val endMs: Long? = null
) {
    val hasStart: Boolean
        get() = startMs != null

    val isActive: Boolean
        get() = startMs != null && endMs != null && endMs > startMs

    fun matchesSong(currentSongId: Long): Boolean =
        currentSongId > 0L && songId == currentSongId

    fun shouldLoopBack(currentSongId: Long, positionMs: Long): Boolean {
        val end = endMs ?: return false
        return matchesSong(currentSongId) && isActive && positionMs >= end
    }

    /**
     * Cycles through A-B loop stages:
     * 1. Idle (or different song) -> Set A at [positionMs]
     * 2. Has A only -> Set B at [positionMs] (swapping if B < A; resets if closer than 500 ms)
     * 3. Active A-B -> Clear loop
     */
    fun nextState(currentSongId: Long, positionMs: Long): AbLoopState {
        if (currentSongId <= 0L) return Empty
        val safePos = positionMs.coerceAtLeast(0L)
        return when {
            songId != currentSongId || startMs == null -> {
                AbLoopState(songId = currentSongId, startMs = safePos, endMs = null)
            }

            endMs == null -> {
                val a = startMs
                when {
                    safePos >= a + MIN_LOOP_DURATION_MS -> copy(endMs = safePos)
                    a >= safePos + MIN_LOOP_DURATION_MS -> AbLoopState(
                        songId = currentSongId,
                        startMs = safePos,
                        endMs = a
                    )
                    else -> Empty
                }
            }

            else -> Empty
        }
    }

    companion object {
        const val MIN_LOOP_DURATION_MS = 500L
        val Empty = AbLoopState()
    }
}
