/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

import android.content.Context
import androidx.room.withTransaction
import com.ttop.audiodeck.core.AudioDeckDatabase
import com.ttop.audiodeck.data.local.library.AudioFormatSupport
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.local.room.HistoryDao
import com.ttop.audiodeck.data.local.room.HistoryEntity
import com.ttop.audiodeck.data.local.room.PlayCountDao
import com.ttop.audiodeck.data.local.room.PlayCountEntity
import com.ttop.audiodeck.data.mapper.toHistoryEntity
import com.ttop.audiodeck.data.mapper.toPlayCount
import com.ttop.audiodeck.data.mapper.toSong
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.ContentType
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface SmartRepository {
    suspend fun topAlbums(): List<Album>
    suspend fun topAlbumArtists(): List<Artist>
    suspend fun recentSongs(): List<Song>
    suspend fun recentSongs(query: String, contentType: ContentType): List<Song>
    suspend fun recentAlbums(): List<Album>
    suspend fun recentAlbumArtists(): List<Artist>
    suspend fun notRecentlyPlayedSongs(): List<Song>
    suspend fun neverPlayedSongs(): List<Song>
    suspend fun mostSkippedSongs(): List<Song>
    suspend fun forgottenFavoriteSongs(): List<Song>
    suspend fun losslessAudioSongs(): List<Song>
    suspend fun playCountSongs(): List<Song>
    fun playCountSongsFlow(): Flow<List<Song>>
    suspend fun playCountSongIds(limit: Int): List<Long>
    suspend fun findSongsInPlayCount(songs: List<Song>): List<PlayCountEntity>
    suspend fun resetPlayCount(song: Song): PlayCountEntity
    suspend fun findSongInPlayCount(songId: Long): PlayCountEntity?
    suspend fun deleteSongInPlayCount(songId: Long)
    suspend fun deleteSongsInPlayCount(songIds: List<Long>)
    suspend fun insetOrIncrementPlayCount(song: Song, timePlayed: Long)
    suspend fun insetOrIncrementSkipCount(song: Song)
    suspend fun clearPlayCount()
    suspend fun historySongs(): List<Song>
    fun historySongsFlow(): Flow<List<Song>>
    suspend fun historySongIds(limit: Int): List<Long>
    suspend fun upsertSongInHistory(currentSong: Song)
    suspend fun deleteSongInHistory(songId: Long)
    suspend fun deleteSongsInHistory(songIds: List<Long>)
    suspend fun clearSongHistory()
}

class RealSmartRepository(
    private val context: Context,
    private val songRepository: RealSongRepository,
    private val albumRepository: RealAlbumRepository,
    private val artistRepository: RealArtistRepository,
    private val libraryScanner: CustomLibraryScanner,
    private val historyDao: HistoryDao,
    private val playCountDao: PlayCountDao,
    private val database: AudioDeckDatabase,
) : SmartRepository {

    override suspend fun topAlbums(): List<Album> =
        albumRepository.splitIntoAlbums(playCountSongs(), sorted = false)

    override suspend fun topAlbumArtists(): List<Artist> =
        artistRepository.splitIntoAlbumArtists(topAlbums())

    override suspend fun recentSongs(): List<Song> =
        queryLastAddedSongs(null, ContentType.RecentSongs)

    override suspend fun recentSongs(query: String, contentType: ContentType): List<Song> =
        queryLastAddedSongs(query, contentType)

    override suspend fun recentAlbums(): List<Album> =
        albumRepository.splitIntoAlbums(recentSongs(), sorted = false)

    override suspend fun recentAlbumArtists(): List<Artist> =
        artistRepository.splitIntoAlbumArtists(recentAlbums())

    override suspend fun notRecentlyPlayedSongs(): List<Song> {
        return buildList {
            addAll(songRepository.songs())

            val playedSongIds = historyDao.playedSongIds().toHashSet()
            removeAll { it.id in playedSongIds }

            val oldSongIds = historyDao.notPlayedSongIds(
                cutoff = Preferences.getHistoryCutoff(context).interval
            )
            if (oldSongIds.isNotEmpty()) {
                addAll(songRepository.songs(oldSongIds))
            }
        }
    }

    override suspend fun neverPlayedSongs(): List<Song> {
        val playedFromHistory = historyDao.playedSongIds(cutoff = 0, limit = Int.MAX_VALUE).toHashSet()
        val playedFromCount = playCountDao.allPlayedSongIds().toHashSet()
        return songRepository.songs().filter { it.id !in playedFromHistory && it.id !in playedFromCount }
    }

    override suspend fun mostSkippedSongs(): List<Song> =
        playCountDao.mostSkippedSongs().fromPlayCountToSongs()

    override suspend fun forgottenFavoriteSongs(): List<Song> {
        val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        val olderThan30Days = playCountDao.forgottenFavoriteSongs(cutoff = now - thirtyDaysMs)
            .fromPlayCountToSongs()
        if (olderThan30Days.isNotEmpty()) return olderThan30Days
        return playCountDao.forgottenFavoriteSongs(cutoff = now - sevenDaysMs)
            .fromPlayCountToSongs()
    }

    override suspend fun losslessAudioSongs(): List<Song> {
        return songRepository.songs().filter { song ->
            AudioFormatSupport.isLosslessPath(song.data)
        }
    }

    override suspend fun playCountSongs(): List<Song> = playCountDao.playCountSongs()
        .fromPlayCountToSongs()

    override suspend fun playCountSongIds(limit: Int): List<Long> =
        playCountDao.playCountSongIds(limit)

    override fun playCountSongsFlow(): Flow<List<Song>> =
        playCountDao.playCountSongsFlow().map { playCountEntities ->
            playCountEntities.fromPlayCountToSongs()
        }

    override suspend fun findSongsInPlayCount(songs: List<Song>): List<PlayCountEntity> {
        if (songs.isEmpty()) return emptyList()
        return buildList {
            songs.map { it.id }.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunkIds ->
                addAll(playCountDao.findSongsExistInPlayCount(chunkIds))
            }
        }
    }

    override suspend fun findSongInPlayCount(songId: Long): PlayCountEntity? =
        playCountDao.findSongExistInPlayCount(songId)

    override suspend fun resetPlayCount(song: Song): PlayCountEntity {
        val playCountEntity = song.toPlayCount()
        playCountDao.upsertSongInPlayCount(playCountEntity)
        return playCountEntity
    }

    override suspend fun deleteSongInPlayCount(songId: Long) =
        playCountDao.deleteSongInPlayCount(songId)

    override suspend fun deleteSongsInPlayCount(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        songIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunkIds ->
            playCountDao.deleteSongsInPlayCount(chunkIds)
        }
    }

    override suspend fun insetOrIncrementPlayCount(song: Song, timePlayed: Long) {
        database.withTransaction {
            val playCountEntity = playCountDao.findSongExistInPlayCount(song.id)
                ?: song.toPlayCount(timePlayed = timePlayed)

            playCountDao.upsertSongInPlayCount(
                playCountEntity.copy(
                    playCount = playCountEntity.playCount + 1,
                    timePlayed = timePlayed
                )
            )
        }
    }

    override suspend fun insetOrIncrementSkipCount(song: Song) {
        database.withTransaction {
            val playCountEntity = playCountDao.findSongExistInPlayCount(song.id)
                ?: song.toPlayCount()

            playCountDao.upsertSongInPlayCount(playCountEntity.copy(skipCount = playCountEntity.skipCount + 1))
        }
    }

    override suspend fun clearPlayCount() {
        playCountDao.clearPlayCount()
    }

    override suspend fun historySongs(): List<Song> =
        historyDao.historySongs(Preferences.getHistoryCutoff(context).interval)
            .fromHistoryToSongs()

    override fun historySongsFlow(): Flow<List<Song>> =
        historyDao.historySongsFlow(Preferences.getHistoryCutoff(context).interval)
            .map { historyEntities -> historyEntities.fromHistoryToSongs() }

    override suspend fun historySongIds(limit: Int): List<Long> =
        historyDao.playedSongIds(Preferences.getHistoryCutoff(context).interval, limit)

    override suspend fun upsertSongInHistory(currentSong: Song) =
        historyDao.upsertSongInHistory(currentSong.toHistoryEntity(System.currentTimeMillis()))

    override suspend fun deleteSongInHistory(songId: Long) {
        historyDao.deleteSongInHistory(songId)
    }

    override suspend fun deleteSongsInHistory(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        songIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunkIds ->
            historyDao.deleteSongsInHistory(chunkIds)
        }
    }

    override suspend fun clearSongHistory() {
        historyDao.clearHistory()
    }

    private fun queryLastAddedSongs(query: String?, contentType: ContentType): List<Song> {
        val cutoff = Preferences.getLastAddedCutoff(context).interval
        val songs = songRepository.songsAddedAfter(cutoff)
        if (query.isNullOrEmpty()) return songs
        return when (contentType) {
            ContentType.RecentAlbums -> songs.filter { it.albumName.contains(query, ignoreCase = true) }
            ContentType.RecentArtists -> songs.filter {
                (it.albumArtistName ?: it.artistName).contains(query, ignoreCase = true)
            }
            ContentType.RecentSongs -> songs.filter { it.title.contains(query, ignoreCase = true) }
            else -> error("Content type is not valid: $contentType")
        }
    }

    private suspend fun List<PlayCountEntity>.fromPlayCountToSongs(): List<Song> = withContext(IO) {
        if (isEmpty()) return@withContext emptyList()
        if (!libraryScanner.isSafeToPrune()) {
            return@withContext filterNot { it.id == -1L }.map { it.toSong() }
        }
        val (presentIds, presentUris) = libraryScanner.findPresentSongKeys(
            songIds = map { it.id },
            contentUris = mapNotNull { it.contentUri?.takeIf(String::isNotBlank) }
        )
        val (deletedTracks, validTracks) = partition { entry ->
            val uri = entry.contentUri
            entry.id == -1L || (entry.id !in presentIds && (uri.isNullOrBlank() || uri !in presentUris))
        }
        if (deletedTracks.isNotEmpty()) {
            deletedTracks.map { it.id }
                .chunked(MAX_ITEMS_PER_CHUNK)
                .forEach { chunkIds ->
                    deleteSongsInPlayCount(chunkIds)
                }
        }

        validTracks.map { it.toSong() }
    }

    private suspend fun List<HistoryEntity>.fromHistoryToSongs(): List<Song> = withContext(IO) {
        if (isEmpty()) return@withContext emptyList()
        if (!libraryScanner.isSafeToPrune()) {
            return@withContext filterNot { it.id == -1L }.map { it.toSong() }
        }
        val (presentIds, presentUris) = libraryScanner.findPresentSongKeys(
            songIds = map { it.id },
            contentUris = mapNotNull { it.contentUri?.takeIf(String::isNotBlank) }
        )
        val (deletedTracks, validTracks) = partition { entry ->
            val uri = entry.contentUri
            entry.id == -1L || (entry.id !in presentIds && (uri.isNullOrBlank() || uri !in presentUris))
        }
        if (deletedTracks.isNotEmpty()) {
            deletedTracks.map { it.id }
                .chunked(MAX_ITEMS_PER_CHUNK)
                .forEach { chunkIds ->
                    deleteSongsInHistory(chunkIds)
                }
        }

        validTracks.map { it.toSong() }
    }

}
