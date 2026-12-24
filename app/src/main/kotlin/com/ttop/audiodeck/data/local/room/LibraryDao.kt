package com.ttop.audiodeck.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class AlbumSongCount(
    @ColumnInfo(name = "album_id")
    val albumId: Long,
    @ColumnInfo(name = "song_count")
    val songCount: Int
)

@Dao
interface LibraryDao {

    // --- Library Folders (SAF tree roots) ---

    @Query("SELECT * FROM library_folders ORDER BY added_at ASC")
    fun getFolders(): List<LibraryFolderEntity>

    @Query("SELECT * FROM library_folders ORDER BY added_at ASC")
    fun getFoldersFlow(): Flow<List<LibraryFolderEntity>>

    @Query("SELECT COUNT(*) FROM library_folders")
    fun getFolderCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: LibraryFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertFolderSync(folder: LibraryFolderEntity)

    @Query("DELETE FROM library_folders WHERE tree_uri = :treeUri")
    suspend fun deleteFolderByUri(treeUri: String)

    @Query("DELETE FROM library_folders")
    suspend fun clearFolders()

    // --- Indexed Songs (Custom MediaStore Replacement) ---

    @Query("SELECT * FROM indexed_songs WHERE duration >= :minDurationMs ORDER BY title COLLATE NOCASE ASC")
    fun getAllSongs(minDurationMs: Long): List<IndexedSongEntity>

    @Query("SELECT * FROM indexed_songs")
    fun getAllSongsUnfiltered(): List<IndexedSongEntity>

    @Query("SELECT * FROM indexed_songs WHERE tree_uri = :treeUri")
    fun getSongsByTreeUri(treeUri: String): List<IndexedSongEntity>

    @Query("SELECT * FROM indexed_songs WHERE id = :id LIMIT 1")
    fun getSongById(id: Long): IndexedSongEntity?

    @Query("SELECT * FROM indexed_songs WHERE id IN (:ids)")
    fun getSongsByIds(ids: List<Long>): List<IndexedSongEntity>

    @Query("SELECT id FROM indexed_songs WHERE id IN (:ids)")
    fun getExistingSongIds(ids: List<Long>): List<Long>

    @Query("SELECT content_uri FROM indexed_songs WHERE content_uri IN (:uris)")
    fun getExistingContentUris(uris: List<String>): List<String>

    @Query("SELECT * FROM indexed_songs WHERE data = :data LIMIT 1")
    fun getSongByData(data: String): IndexedSongEntity?

    @Query("SELECT * FROM indexed_songs WHERE content_uri = :contentUri LIMIT 1")
    fun getSongByContentUri(contentUri: String): IndexedSongEntity?

    @Query("SELECT * FROM indexed_songs WHERE data IN (:paths)")
    fun getSongsByDataList(paths: List<String>): List<IndexedSongEntity>

    @Query("SELECT * FROM indexed_songs WHERE file_name = :fileName AND size = :size LIMIT 1")
    fun getSongByFileNameAndSize(fileName: String, size: Long): IndexedSongEntity?

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs
          AND (
              title LIKE :pattern ESCAPE '\'
              OR artist_name LIKE :pattern ESCAPE '\'
              OR album_name LIKE :pattern ESCAPE '\'
          )
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun searchSongs(pattern: String, minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND album_id = :albumId
        ORDER BY track_number ASC, title COLLATE NOCASE ASC
        """
    )
    fun getSongsByAlbumId(albumId: Long, minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT album_id, COUNT(*) AS song_count
        FROM indexed_songs
        WHERE duration >= :minDurationMs AND album_id IN (:albumIds)
        GROUP BY album_id
        """
    )
    fun getSongCountsByAlbumIds(albumIds: List<Long>, minDurationMs: Long): List<AlbumSongCount>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND artist_id = :artistId
        ORDER BY album_name COLLATE NOCASE ASC, track_number ASC, title COLLATE NOCASE ASC
        """
    )
    fun getSongsByArtistId(artistId: Long, minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND genre_id = :genreId
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun getSongsByGenreId(genreId: Long, minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND genre_name IS NOT NULL AND genre_name != ''
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun getSongsWithGenre(minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND (genre_id <= 0 OR genre_name IS NULL OR genre_name = '')
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun getSongsWithoutGenre(minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND year = :year
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun getSongsByYear(year: Int, minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND year > 0
        ORDER BY year DESC, title COLLATE NOCASE ASC
        """
    )
    fun getSongsWithYear(minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND date_added > :cutoffSeconds
        ORDER BY date_added DESC
        """
    )
    fun getSongsAddedAfter(cutoffSeconds: Long, minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND folder_path = :folderPath
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun getSongsByFolderPath(folderPath: String, minDurationMs: Long): List<IndexedSongEntity>

    @Query(
        """
        SELECT * FROM indexed_songs
        WHERE duration >= :minDurationMs AND lower(data) LIKE :prefix ESCAPE '\'
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun getSongsInFolderPrefix(prefix: String, minDurationMs: Long): List<IndexedSongEntity>

    @Query("SELECT COUNT(*) FROM indexed_songs")
    fun getSongCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSongs(songs: List<IndexedSongEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSong(song: IndexedSongEntity)

    @Query("DELETE FROM indexed_songs WHERE id IN (:ids)")
    suspend fun deleteSongsByIds(ids: List<Long>)

    @Query("DELETE FROM indexed_songs WHERE id IN (:ids)")
    fun deleteSongsByIdsSync(ids: List<Long>)

    @Query("DELETE FROM indexed_songs WHERE tree_uri = :treeUri")
    suspend fun deleteSongsByTreeUri(treeUri: String)

    @Query("DELETE FROM indexed_songs")
    suspend fun clearSongs()
}
