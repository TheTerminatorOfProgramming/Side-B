package com.ttop.audiodeck.coil.model

import android.net.Uri

class AudioCover(
    val songId: Long,
    val albumId: Long,
    val uri: Uri,
    val path: String,
    val artistName: String,
    val albumName: String,
    val title: String,
    val lastModified: Long,
    val isUseFolderArt: Boolean,
    val isAlbum: Boolean
) {

    override fun toString(): String {
        return buildString {
            append("AudioCover{")
            append("songId=$songId,")
            append("albumId=$albumId,")
            append("uri=$uri,")
            append("path='$path',")
            append("artistName='$artistName',")
            append("albumName='$albumName',")
            append("title='$title',")
            append("lastModified=$lastModified,")
            append("isUseFolderArt=$isUseFolderArt,")
            append("isAlbum=$isAlbum")
            append("}")
        }
    }
}
