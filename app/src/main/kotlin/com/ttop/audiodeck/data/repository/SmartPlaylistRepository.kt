package com.ttop.audiodeck.data.repository

import com.ttop.audiodeck.data.local.room.LibraryDao
import com.ttop.audiodeck.data.local.room.PlayCountDao
import com.ttop.audiodeck.data.local.room.SmartPlaylistDao
import com.ttop.audiodeck.data.local.room.SmartPlaylistEntity
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistDefinition
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistEvaluator
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistTrackSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SmartPlaylistRepository(
    private val smartPlaylistDao: SmartPlaylistDao,
    private val songRepository: SongRepository,
    private val libraryDao: LibraryDao,
    private val playCountDao: PlayCountDao
) {

    fun observeAll(): Flow<List<SmartPlaylistDefinition>> =
        smartPlaylistDao.observeAll().map { entities -> entities.map { it.toDefinition() } }

    fun observeById(id: Long): Flow<SmartPlaylistDefinition?> =
        smartPlaylistDao.observeById(id).map { it?.toDefinition() }

    suspend fun getById(id: Long): SmartPlaylistDefinition? = withContext(Dispatchers.IO) {
        smartPlaylistDao.getById(id)?.toDefinition()
    }

    suspend fun save(definition: SmartPlaylistDefinition): Long = withContext(Dispatchers.IO) {
        val existingCreatedAt = if (definition.id > 0L) {
            smartPlaylistDao.getById(definition.id)?.createdAt
        } else null
        smartPlaylistDao.upsert(
            SmartPlaylistEntity.fromDefinition(
                definition = definition,
                existingCreatedAt = existingCreatedAt
            )
        )
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        smartPlaylistDao.deleteById(id)
    }

    suspend fun evaluateSongs(definition: SmartPlaylistDefinition): List<Song> =
        withContext(Dispatchers.IO) {
            val songs = songRepository.songs()
            if (songs.isEmpty()) return@withContext emptyList()
            val songById = songs.associateBy { it.id }
            val snapshots = buildSnapshots(songs)
            SmartPlaylistEvaluator.evaluate(definition, snapshots)
                .mapNotNull { songById[it.id] }
        }

    suspend fun countMatchingSongs(definition: SmartPlaylistDefinition): Int =
        withContext(Dispatchers.IO) {
            val songs = songRepository.songs()
            if (songs.isEmpty()) return@withContext 0
            val snapshots = buildSnapshots(songs)
            SmartPlaylistEvaluator.evaluate(definition, snapshots).size
        }

    suspend fun evaluateCounts(definitions: List<SmartPlaylistDefinition>): Map<Long, Int> =
        withContext(Dispatchers.IO) {
            if (definitions.isEmpty()) return@withContext emptyMap()
            val songs = songRepository.songs()
            if (songs.isEmpty()) return@withContext definitions.associate { it.id to 0 }
            val snapshots = buildSnapshots(songs)
            definitions.associate { def ->
                def.id to SmartPlaylistEvaluator.evaluate(def, snapshots).size
            }
        }

    private suspend fun buildSnapshots(songs: List<Song>): List<SmartPlaylistTrackSnapshot> {
        val playCounts = playCountDao.allPlayCountEntities().associateBy { it.id }
        val bitratesById = libraryDao.getAllSongsUnfiltered().associate { it.id to (it.bitrate / 1000) }
        return songs.map { song ->
            val pc = playCounts[song.id]
            SmartPlaylistTrackSnapshot(
                id = song.id,
                title = song.title,
                artistName = song.artistName,
                albumName = song.albumName,
                albumArtistName = song.albumArtistName,
                genreName = song.genreName,
                filePath = song.data,
                year = song.year,
                durationMs = song.duration,
                dateAddedSeconds = song.dateAdded,
                playCount = pc?.playCount ?: 0,
                skipCount = pc?.skipCount ?: 0,
                lastPlayedMs = pc?.timePlayed ?: 0L,
                bitrateKbps = bitratesById[song.id] ?: 0
            )
        }
    }
}
