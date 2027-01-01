package com.ttop.audiodeck.data.local.room

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartPlaylistDao {

    @Query("SELECT * FROM smart_playlists ORDER BY updated_at DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<SmartPlaylistEntity>>

    @Query("SELECT * FROM smart_playlists ORDER BY updated_at DESC, name COLLATE NOCASE ASC")
    suspend fun getAll(): List<SmartPlaylistEntity>

    @Query("SELECT * FROM smart_playlists WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SmartPlaylistEntity?

    @Query("SELECT * FROM smart_playlists WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<SmartPlaylistEntity?>

    @Upsert
    suspend fun upsert(entity: SmartPlaylistEntity): Long

    @Query("DELETE FROM smart_playlists WHERE id = :id")
    suspend fun deleteById(id: Long)
}
