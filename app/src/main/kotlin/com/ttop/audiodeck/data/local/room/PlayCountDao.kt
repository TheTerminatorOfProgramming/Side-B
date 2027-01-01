/*
 * Copyright (c) 2020 Hemanth Savarla.
 *
 * Licensed under the GNU General Public License v3
 *
 * This is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 */
package com.ttop.audiodeck.data.local.room

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayCountDao {
    companion object {
        private const val PLAY_COUNT_LIMIT = 100
    }

    @Upsert
    suspend fun upsertSongInPlayCount(playCountEntity: PlayCountEntity)

    @Upsert
    suspend fun upsertSongsInPlayCount(playCountEntities: List<PlayCountEntity>)

    @Query("DELETE FROM PlayCountEntity WHERE id = :songId")
    suspend fun deleteSongInPlayCount(songId: Long)

    @Query("DELETE FROM PlayCountEntity WHERE id IN(:songIds)")
    suspend fun deleteSongsInPlayCount(songIds: List<Long>)

    @Query("SELECT * FROM PlayCountEntity WHERE id IN (:songIds)")
    suspend fun findSongsExistInPlayCount(songIds: List<Long>): List<PlayCountEntity>

    @Query("SELECT * FROM PlayCountEntity WHERE id =:songId LIMIT 1")
    suspend fun findSongExistInPlayCount(songId: Long): PlayCountEntity?



    @Query("SELECT * FROM PlayCountEntity")
    suspend fun allPlayCountEntities(): List<PlayCountEntity>

    @Query("SELECT * FROM PlayCountEntity WHERE play_count > 0 ORDER BY play_count DESC LIMIT :limit")
    suspend fun playCountSongs(limit: Int = PLAY_COUNT_LIMIT): List<PlayCountEntity>

    @Query("SELECT * FROM PlayCountEntity WHERE play_count > 0 ORDER BY play_count DESC LIMIT :limit")
    fun playCountSongsFlow(limit: Int = PLAY_COUNT_LIMIT): Flow<List<PlayCountEntity>>

    @Query("SELECT id FROM PlayCountEntity WHERE play_count > 0 ORDER BY play_count DESC LIMIT :limit")
    suspend fun playCountSongIds(limit: Int = PLAY_COUNT_LIMIT): List<Long>

    @Query("SELECT id FROM PlayCountEntity WHERE play_count > 0")
    suspend fun allPlayedSongIds(): List<Long>

    @Query("SELECT * FROM PlayCountEntity WHERE skip_count > 0 ORDER BY skip_count DESC LIMIT :limit")
    suspend fun mostSkippedSongs(limit: Int = PLAY_COUNT_LIMIT): List<PlayCountEntity>

    @Query("SELECT * FROM PlayCountEntity WHERE play_count >= 3 AND time_played < :cutoff ORDER BY play_count DESC, time_played ASC LIMIT :limit")
    suspend fun forgottenFavoriteSongs(cutoff: Long, limit: Int = PLAY_COUNT_LIMIT): List<PlayCountEntity>

    @Query("DELETE FROM PlayCountEntity")
    suspend fun clearPlayCount()
}
