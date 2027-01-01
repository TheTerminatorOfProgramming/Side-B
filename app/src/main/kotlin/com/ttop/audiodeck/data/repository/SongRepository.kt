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

import android.content.ContentResolver
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.media3.common.MediaItem
import com.kyant.taglib.TagLib
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.library.AudioFormatSupport
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.local.room.LibraryDao
import com.ttop.audiodeck.data.mapper.isSupportedAudioFile
import com.ttop.audiodeck.data.mapper.toIndexedSongs
import com.ttop.audiodeck.data.mapper.toSong
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.UnindexedSong
import com.ttop.audiodeck.playback.resolvedFromFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface SongRepository {
    fun song(songId: Long): Song
    fun songs(): List<Song>
    fun songs(songIds: List<Long>): List<Song>
    fun songs(query: String): List<Song>
    fun songsByAlbumId(albumId: Long): List<Song>
    fun songCountsByAlbumIds(albumIds: Collection<Long>): Map<Long, Int>
    fun songsByArtistId(artistId: Long): List<Song>
    fun songsByGenreId(genreId: Long): List<Song>
    fun songsWithGenre(): List<Song>
    fun songsWithoutGenre(): List<Song>
    fun songsByYear(year: Int): List<Song>
    fun songsWithYear(): List<Song>
    fun songsAddedAfter(cutoffSeconds: Long): List<Song>
    fun songsByFolderPath(folderPath: String): List<Song>
    fun songsInFolderPrefix(prefix: String): List<Song>
    fun songsByFilePaths(paths: List<String>): List<Song>
    suspend fun songsByUri(uri: Uri): List<Song>
    suspend fun songsByMediaItems(mediaItems: List<MediaItem>, ignoreLibrarySettings: Boolean): Pair<List<Song>, List<MediaItem>>
    suspend fun songByMediaItem(mediaItem: MediaItem?, ignoreLibrarySettings: Boolean): Song
    fun songByFilePath(filePath: String, ignoreLibrarySettings: Boolean = false): Song
    suspend fun initializeWhitelist()
}

class RealSongRepository(
    private val context: Context,
    private val libraryDao: LibraryDao,
    private val libraryScanner: CustomLibraryScanner
) : SongRepository {

    private val nonIndexedFiles = ConcurrentHashMap<String, UnindexedSong>()
    private val nextUnindexedSongId = AtomicLong(-2L)

    override fun song(songId: Long): Song {
        return resolveSongById(songId)
    }

    override fun songs(): List<Song> {
        val songs = libraryDao.getAllSongs(MIN_DURATION_MS).toIndexedSongs()
        return with(SongSortMode.AllSongs) { songs.sorted() }
    }

    override fun songs(songIds: List<Long>): List<Song> {
        if (songIds.isEmpty()) return emptyList()
        return buildList {
            songIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunk ->
                addAll(libraryDao.getSongsByIds(chunk).toIndexedSongs())
            }
        }
    }

    override fun songs(query: String): List<Song> {
        if (query.isBlank()) return songs()
        val pattern = "%${CustomLibraryScanner.escapeSqlLikePattern(query)}%"
        return libraryDao.searchSongs(pattern, MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsByAlbumId(albumId: Long): List<Song> {
        return libraryDao.getSongsByAlbumId(albumId, MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songCountsByAlbumIds(albumIds: Collection<Long>): Map<Long, Int> {
        if (albumIds.isEmpty()) return emptyMap()
        val uniqueIds = albumIds.distinct()
        val counts = HashMap<Long, Int>(uniqueIds.size)
        uniqueIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunk ->
            libraryDao.getSongCountsByAlbumIds(chunk, MIN_DURATION_MS).forEach { entry ->
                counts[entry.albumId] = entry.songCount
            }
        }
        return counts
    }

    override fun songsByArtistId(artistId: Long): List<Song> {
        return libraryDao.getSongsByArtistId(artistId, MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsByGenreId(genreId: Long): List<Song> {
        return libraryDao.getSongsByGenreId(genreId, MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsWithGenre(): List<Song> {
        return libraryDao.getSongsWithGenre(MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsWithoutGenre(): List<Song> {
        return libraryDao.getSongsWithoutGenre(MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsByYear(year: Int): List<Song> {
        return libraryDao.getSongsByYear(year, MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsWithYear(): List<Song> {
        return libraryDao.getSongsWithYear(MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsAddedAfter(cutoffSeconds: Long): List<Song> {
        return libraryDao.getSongsAddedAfter(cutoffSeconds, MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsByFolderPath(folderPath: String): List<Song> {
        return libraryDao.getSongsByFolderPath(folderPath, MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsInFolderPrefix(prefix: String): List<Song> {
        val normalized = prefix.trimEnd('/').lowercase()
        val escaped = CustomLibraryScanner.escapeSqlLikePattern(normalized)
        return libraryDao.getSongsInFolderPrefix("$escaped/%", MIN_DURATION_MS).toIndexedSongs()
    }

    override fun songsByFilePaths(paths: List<String>): List<Song> {
        if (paths.isEmpty()) return emptyList()
        return buildList {
            paths.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunk ->
                addAll(libraryDao.getSongsByDataList(chunk).toIndexedSongs())
            }
        }
    }

    override suspend fun songsByUri(uri: Uri): List<Song> = withContext(Dispatchers.IO) {
        try {
            var songs: List<Song> = emptyList()
            if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
                val indexed = libraryDao.getSongByContentUri(uri.toString())
                if (indexed != null && indexed.isSupportedAudioFile()) {
                    songs = listOf(indexed.toSong(resolvedFromFile = true))
                }
            } else if (uri.scheme == ContentResolver.SCHEME_FILE) {
                val path = uri.path
                if (path != null) {
                    songs = listOf(songByFilePath(path, ignoreLibrarySettings = true))
                }
            }

            if (songs.isEmpty() && uri.scheme == ContentResolver.SCHEME_CONTENT) {
                songs = listOfNotNull(findSongFromExternalUri(uri))
            }

            if (songs.isEmpty()) {
                Log.e(TAG, "Couldn't resolve songs from Uri: $uri")
            }

            songs.filter { it != Song.emptySong }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to resolve songs from Uri: $uri", t)
            emptyList()
        }
    }

    override suspend fun songsByMediaItems(
        mediaItems: List<MediaItem>,
        ignoreLibrarySettings: Boolean
    ): Pair<List<Song>, List<MediaItem>> = withContext(Dispatchers.IO) {
        if (mediaItems.isEmpty()) return@withContext (emptyList<Song>() to mediaItems)

        val numericIds = mediaItems.mapNotNull { it.mediaId.toLongOrNull() }
        val allSongs = buildList {
            numericIds.chunked(MAX_ITEMS_PER_CHUNK).forEach { chunk ->
                val entities = libraryDao.getSongsByIds(chunk)
                val filtered = if (ignoreLibrarySettings) {
                    entities
                } else {
                    entities.filter { it.duration >= MIN_DURATION_MS }
                }
                addAll(filtered.toIndexedSongs())
            }
        }

        val songMap = allSongs.associateBy { it.id.toString() }
        val resultSongs = ArrayList<Song>(mediaItems.size)
        val missing = ArrayList<MediaItem>()

        for (item in mediaItems) {
            val song = songMap[item.mediaId]
            val resolvedFromFile = item.resolvedFromFile
            if (song != null && song != Song.emptySong) {
                resultSongs.add(if (resolvedFromFile) song.copy(resolvedFromFile = true) else song)
            } else {
                val nonIndexedFile = nonIndexedFiles[item.mediaId]
                if (nonIndexedFile != null) {
                    resultSongs.add(nonIndexedFile)
                } else {
                    missing.add(item)
                }
            }
        }

        resultSongs to missing
    }

    override suspend fun songByMediaItem(
        mediaItem: MediaItem?,
        ignoreLibrarySettings: Boolean
    ): Song = withContext(Dispatchers.IO) {
        if (mediaItem != null) {
            val resolvedFromFile = mediaItem.resolvedFromFile
            val id = mediaItem.mediaId.toLongOrNull()
            if (id != null) {
                val entity = libraryDao.getSongById(id)
                if (entity != null &&
                    entity.isSupportedAudioFile() &&
                    (ignoreLibrarySettings || entity.duration >= MIN_DURATION_MS)
                ) {
                    return@withContext entity.toSong(resolvedFromFile = resolvedFromFile)
                }
            }
            val nonIndexedFile = nonIndexedFiles[mediaItem.mediaId]
            if (nonIndexedFile != null) return@withContext nonIndexedFile
        }
        Song.emptySong
    }

    override fun songByFilePath(filePath: String, ignoreLibrarySettings: Boolean): Song {
        val entity = libraryDao.getSongByData(filePath)
            ?: libraryDao.getSongByContentUri(filePath)
            ?: return Song.emptySong
        if (!entity.isSupportedAudioFile()) {
            return Song.emptySong
        }
        if (!ignoreLibrarySettings && entity.duration < MIN_DURATION_MS) {
            return Song.emptySong
        }
        return entity.toSong(resolvedFromFile = ignoreLibrarySettings)
    }

    override suspend fun initializeWhitelist() = withContext(Dispatchers.IO) {
        libraryScanner.ensureDefaultMusicFolder()
        libraryScanner.warmUriCache()
        if (libraryDao.getSongCount() == 0 && libraryScanner.hasAccessibleFolders()) {
            libraryScanner.scanLibrary(forceFullRescan = false)
        }
    }

    private fun resolveSongById(songId: Long): Song {
        if (songId <= 0L) return Song.emptySong
        val entity = libraryDao.getSongById(songId) ?: return Song.emptySong
        if (!entity.isSupportedAudioFile()) return Song.emptySong
        return entity.toSong(resolvedFromFile = false)
    }

    private fun findSongFromExternalUri(uri: Uri): Song? {
        var song: Song? = null
        var fileName: String? = null
        var fileSize = 0L

        try {
            val columns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
            context.contentResolver.query(uri, columns, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) fileSize = cursor.getLong(sizeIdx)

                    val resolvedName = fileName
                    if (!resolvedName.isNullOrEmpty() && fileSize > 0L) {
                        val matched = libraryDao.getSongByFileNameAndSize(resolvedName, fileSize)
                        if (matched != null && matched.isSupportedAudioFile()) {
                            song = matched.toSong(resolvedFromFile = true)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to retrieve file info from Uri: $uri", e)
        }

        val uriKey = uri.toString()
        if (song == null) {
            val dataMimeType = context.contentResolver.getType(uri)
            val fallbackName = fileName?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "Audio"
            val isExplicitlyNonAudio = AudioFormatSupport.isNonAudioFile(fallbackName, dataMimeType)
            val looksLikeAudio = !isExplicitlyNonAudio && (
                dataMimeType == null ||
                    dataMimeType.equals("application/octet-stream", ignoreCase = true) ||
                    AudioFormatSupport.isAudioFile(fallbackName, dataMimeType)
                )

            if (looksLikeAudio) {
                var title: String? = null
                var artist: String? = null
                var album: String? = null
                var duration = 0L
                var extractedAny = false

                runCatching {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        val metadata = TagLib.getMetadata(pfd.dup().detachFd(), readPictures = false)
                        val props = TagLib.getAudioProperties(pfd.dup().detachFd())
                        val map = metadata?.propertyMap
                        if (map != null) {
                            extractedAny = true
                            title = map[MetadataReader.TITLE]?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
                            artist = map[MetadataReader.ARTIST]?.filter { it.isNotBlank() }
                                ?.joinToString("; ")?.trim()?.takeIf { it.isNotEmpty() }
                            album = map[MetadataReader.ALBUM]?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
                        }
                        if (props != null && props.length > 0) {
                            extractedAny = true
                            duration = props.length.toLong()
                        }
                    }
                }

                if (duration <= 0L || (title == null && artist == null && album == null)) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        extractedAny = true
                        if (title == null) {
                            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                                ?.trim()?.takeIf { it.isNotEmpty() }
                        }
                        if (artist == null) {
                            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                                ?.trim()?.takeIf { it.isNotEmpty() }
                        }
                        if (album == null) {
                            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                                ?.trim()?.takeIf { it.isNotEmpty() }
                        }
                        if (duration <= 0L) {
                            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                                ?.toLongOrNull() ?: 0L
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "MediaMetadataRetriever failed for external uri: $uri", e)
                    } finally {
                        runCatching { retriever.release() }
                    }
                }

                if (extractedAny || AudioFormatSupport.isAudioFile(fallbackName, dataMimeType)) {
                    val resolvedTitle = title ?: fallbackName.substringBeforeLast('.').ifBlank { fallbackName }
                    val resolvedArtist = artist ?: Artist.UNKNOWN
                    val resolvedAlbum = album ?: Album.UNKNOWN_ALBUM_DISPLAY_NAME
                    val existing = nonIndexedFiles[uriKey]
                    val id = existing?.id ?: nextUnindexedSongId.getAndDecrement()
                    song = UnindexedSong(
                        uri,
                        id,
                        uriKey,
                        resolvedTitle,
                        fileSize,
                        duration,
                        resolvedAlbum,
                        resolvedArtist
                    ).also { nonIndexedFiles[uriKey] = it }
                }
            }
        }

        return song
    }

    companion object {
        private val TAG = RealSongRepository::class.java.simpleName
        const val MIN_DURATION_MS = 120 * 1000L
    }
}
