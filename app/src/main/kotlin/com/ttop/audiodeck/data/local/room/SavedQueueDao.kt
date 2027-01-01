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

package com.ttop.audiodeck.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedQueueDao {
    @Query("SELECT * FROM saved_queues ORDER BY created_at DESC")
    fun getAllFlow(): Flow<List<SavedQueueEntity>>

    @Query("SELECT * FROM saved_queues ORDER BY created_at DESC")
    suspend fun getAll(): List<SavedQueueEntity>

    @Query("SELECT * FROM saved_queues WHERE id = :id")
    suspend fun getById(id: Long): SavedQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedQueueEntity): Long

    @Query("DELETE FROM saved_queues WHERE id = :id")
    suspend fun deleteById(id: Long)
}
