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

package com.ttop.audiodeck.data.repository

import com.ttop.audiodeck.data.local.room.SavedQueueDao
import com.ttop.audiodeck.data.local.room.SavedQueueEntity
import com.ttop.audiodeck.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class SavedQueueSession(
    val id: Long,
    val name: String,
    val songIds: List<Long>,
    val currentIndex: Int,
    val positionMs: Long,
    val trackCount: Int,
    val totalDurationMs: Long,
    val currentSongTitle: String,
    val createdAt: Long
)

object QueueSnapshotCodec {

    data class ResolvedQueueRestore<T>(
        val items: List<T>,
        val resolvedIndex: Int,
        val resolvedPositionMs: Long,
        val missingCount: Int
    )

    fun encodeSongIds(songIds: List<Long>): String {
        return songIds.joinToString(separator = ",", prefix = "[", postfix = "]")
    }

    fun decodeSongIds(raw: String): List<Long> {
        val trimmed = raw.trim().removePrefix("[").removeSuffix("]").trim()
        if (trimmed.isEmpty()) return emptyList()
        return trimmed.split(",")
            .mapNotNull { token -> token.trim().toLongOrNull() }
    }

    fun <T> resolveRestoredQueue(
        savedIds: List<Long>,
        savedIndex: Int,
        savedPositionMs: Long,
        availableById: Map<Long, T>
    ): ResolvedQueueRestore<T> {
        if (savedIds.isEmpty() || availableById.isEmpty()) {
            return ResolvedQueueRestore(
                items = emptyList(),
                resolvedIndex = 0,
                resolvedPositionMs = 0L,
                missingCount = savedIds.size
            )
        }

        val clampedSavedIndex = savedIndex.coerceIn(0, savedIds.lastIndex)
        val resolvedItems = ArrayList<T>(savedIds.size)
        var resolvedIndex = -1
        var exactTrackFound = false
        var missingCount = 0

        savedIds.forEachIndexed { originalIndex, songId ->
            val item = availableById[songId]
            if (item != null) {
                if (originalIndex == clampedSavedIndex) {
                    resolvedIndex = resolvedItems.size
                    exactTrackFound = true
                } else if (resolvedIndex == -1 && originalIndex > clampedSavedIndex) {
                    resolvedIndex = resolvedItems.size
                }
                resolvedItems.add(item)
            } else {
                missingCount++
            }
        }

        if (resolvedItems.isEmpty()) {
            return ResolvedQueueRestore(
                items = emptyList(),
                resolvedIndex = 0,
                resolvedPositionMs = 0L,
                missingCount = missingCount
            )
        }

        val finalIndex = when {
            resolvedIndex in resolvedItems.indices -> resolvedIndex
            else -> resolvedItems.lastIndex
        }
        val finalPositionMs = if (exactTrackFound) savedPositionMs.coerceAtLeast(0L) else 0L

        return ResolvedQueueRestore(
            items = resolvedItems,
            resolvedIndex = finalIndex,
            resolvedPositionMs = finalPositionMs,
            missingCount = missingCount
        )
    }
}

class SavedQueueRepository(
    private val savedQueueDao: SavedQueueDao,
    private val songRepository: SongRepository
) {

    fun observeSnapshots(): Flow<List<SavedQueueSession>> {
        return savedQueueDao.getAllFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun saveSnapshot(
        name: String,
        songs: List<Song>,
        currentIndex: Int,
        positionMs: Long
    ): Long = withContext(Dispatchers.IO) {
        if (songs.isEmpty()) return@withContext -1L
        val safeIndex = currentIndex.coerceIn(0, songs.lastIndex)
        val activeSong = songs[safeIndex]
        val totalDuration = songs.sumOf { it.duration.coerceAtLeast(0L) }
        val trimmedName = name.trim().ifEmpty { activeSong.title.ifBlank { "Queue" } }

        val entity = SavedQueueEntity(
            name = trimmedName,
            songIdsJson = QueueSnapshotCodec.encodeSongIds(songs.map { it.id }),
            currentIndex = safeIndex,
            positionMs = positionMs.coerceAtLeast(0L),
            trackCount = songs.size,
            totalDurationMs = totalDuration,
            currentSongTitle = activeSong.title,
            createdAt = System.currentTimeMillis()
        )
        savedQueueDao.insert(entity)
    }

    suspend fun resolveSnapshot(
        snapshot: SavedQueueSession
    ): QueueSnapshotCodec.ResolvedQueueRestore<Song> = withContext(Dispatchers.IO) {
        val librarySongs = songRepository.songs().associateBy { it.id }
        QueueSnapshotCodec.resolveRestoredQueue(
            savedIds = snapshot.songIds,
            savedIndex = snapshot.currentIndex,
            savedPositionMs = snapshot.positionMs,
            availableById = librarySongs
        )
    }

    suspend fun deleteSnapshot(id: Long) = withContext(Dispatchers.IO) {
        savedQueueDao.deleteById(id)
    }

    private fun SavedQueueEntity.toDomain(): SavedQueueSession = SavedQueueSession(
        id = id,
        name = name,
        songIds = QueueSnapshotCodec.decodeSongIds(songIdsJson),
        currentIndex = currentIndex,
        positionMs = positionMs,
        trackCount = trackCount,
        totalDurationMs = totalDurationMs,
        currentSongTitle = currentSongTitle,
        createdAt = createdAt
    )
}
