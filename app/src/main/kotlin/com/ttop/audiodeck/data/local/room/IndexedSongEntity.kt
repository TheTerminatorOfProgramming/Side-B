package com.ttop.audiodeck.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "indexed_songs",
    indices = [
        Index(value = ["content_uri"], unique = true),
        Index(value = ["tree_uri"]),
        Index(value = ["folder_path"]),
        Index(value = ["data"]),
        Index(value = ["album_id"]),
        Index(value = ["artist_id"]),
        Index(value = ["genre_id"]),
        Index(value = ["year"]),
        Index(value = ["date_added"])
    ]
)
data class IndexedSongEntity(
    @PrimaryKey
    val id: Long,
    @ColumnInfo(name = "content_uri")
    val contentUri: String,
    @ColumnInfo(name = "tree_uri")
    val treeUri: String,
    @ColumnInfo(name = "folder_path")
    val folderPath: String,
    val data: String,
    @ColumnInfo(name = "file_name")
    val fileName: String,
    val title: String,
    @ColumnInfo(name = "track_number")
    val trackNumber: Int,
    val year: Int,
    val size: Long,
    val duration: Long,
    @ColumnInfo(name = "date_added")
    val dateAdded: Long,
    @ColumnInfo(name = "date_modified")
    val dateModified: Long,
    @ColumnInfo(name = "album_id")
    val albumId: Long,
    @ColumnInfo(name = "album_name")
    val albumName: String,
    @ColumnInfo(name = "artist_id")
    val artistId: Long,
    @ColumnInfo(name = "artist_name")
    val artistName: String,
    @ColumnInfo(name = "album_artist_name")
    val albumArtistName: String?,
    @ColumnInfo(name = "genre_id")
    val genreId: Long,
    @ColumnInfo(name = "genre_name")
    val genreName: String?,
    @ColumnInfo(name = "folder_art_uri")
    val folderArtUri: String?,
    @ColumnInfo(name = "lyrics_file_uri")
    val lyricsFileUri: String?,
    @ColumnInfo(name = "mime_type")
    val mimeType: String?,
    val bitrate: Int = 0,
    @ColumnInfo(name = "sample_rate")
    val sampleRate: Int = 0,
    val channels: Int = 0
)
