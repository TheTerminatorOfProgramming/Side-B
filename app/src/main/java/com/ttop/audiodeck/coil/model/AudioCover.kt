package com.ttop.audiodeck.coil.model

import android.content.ContentResolver
import android.net.Uri
import android.provider.MediaStore.Audio.AudioColumns
import com.ttop.audiodeck.data.local.repository.RealSongRepository

class AudioCover(
    val albumId: Long,
    val uri: Uri,
    val path: String,
    val artistName: String,
    val albumName: String,
    val title: String,
    val lastModified: Long,
    val isIgnoreMediaStore: Boolean,
    val isUseFolderArt: Boolean,
    val isAlbum: Boolean
) {

    override fun toString(): String {
        return buildString {
            append("AudioCover{")
            append("albumId=$albumId,")
            append("uri=$uri,")
            append("path='$path',")
            append("artistName='$artistName',")
            append("albumName='$albumName'")
            append("title='$title',")
            append("lastModified=$lastModified,")
            append("isIgnoreMediaStore=$isIgnoreMediaStore,")
            append("isUseFolderArt=$isUseFolderArt,")
            append("isAlbum=$isAlbum")
            append("}")
        }
    }
}