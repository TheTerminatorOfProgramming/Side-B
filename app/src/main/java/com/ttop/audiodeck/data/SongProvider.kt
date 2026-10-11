package com.ttop.audiodeck.data

import com.ttop.audiodeck.data.model.Song

interface SongProvider {
    val songs: List<Song>
}