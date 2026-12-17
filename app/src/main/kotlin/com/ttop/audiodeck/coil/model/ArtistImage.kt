package com.ttop.audiodeck.coil.model

import android.net.Uri
import com.ttop.audiodeck.extensions.media.isArtistNameUnknown

class ArtistImage(
    val id: Long,
    val name: String,
    val coverUri: Uri,
    val isAlbumArtist: Boolean,
    val coverSongId: Long = -1L
) {
    val isNameUnknown = name.isArtistNameUnknown()

    override fun toString(): String {
        return buildString {
            append("ArtistImage{")
            append("id=$id,")
            append("name='$name',")
            append("coverUri=$coverUri,")
            append("coverSongId=$coverSongId,")
            append("isAlbumArtist=$isAlbumArtist")
            append("}")
        }
    }
}
