package com.ttop.audiodeck.coil.model

import com.ttop.audiodeck.data.local.room.PlaylistEntity
import com.ttop.audiodeck.data.model.Song

class PlaylistImage(val playlistEntity: PlaylistEntity, val songs: List<Song>) {
    override fun toString(): String {
        return buildString {
            append("PlaylistImage{")
            append("playlistEntity=$playlistEntity,")
            append("songs=$songs")
            append("}")
        }
    }
}