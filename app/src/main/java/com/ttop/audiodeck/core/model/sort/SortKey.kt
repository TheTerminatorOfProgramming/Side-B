package com.ttop.audiodeck.core.model.sort

enum class SortKey(val value: String) {
    AZ("az_key"),
    Album("album_key"),
    Artist("artist_key"),
    Track("track_key"),
    Year("year_key"),
    SongCount("songs_key"),
    AlbumCount("albums_key"),
    FileName("file_name_key")
}