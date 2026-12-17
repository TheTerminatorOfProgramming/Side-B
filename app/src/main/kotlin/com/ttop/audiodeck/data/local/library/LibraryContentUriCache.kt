package com.ttop.audiodeck.data.local.library

import android.net.Uri
import androidx.core.net.toUri
import com.ttop.audiodeck.data.local.room.IndexedSongEntity
import java.util.concurrent.ConcurrentHashMap

/**
 * Fast thread-safe in-memory lookup from deterministic song IDs to their SAF
 * document URIs and optional sibling folder-art / lyrics document URIs.
 */
object LibraryContentUriCache {

    private val songUris = ConcurrentHashMap<Long, Uri>()
    private val folderArtUris = ConcurrentHashMap<Long, Uri>()
    private val lyricsFileUris = ConcurrentHashMap<Long, Uri>()

    fun put(entity: IndexedSongEntity) {
        if (entity.contentUri.isNotBlank()) {
            songUris[entity.id] = entity.contentUri.toUri()
        }
        val art = entity.folderArtUri?.takeIf { it.isNotBlank() }
        if (art != null) {
            folderArtUris[entity.id] = art.toUri()
        } else {
            folderArtUris.remove(entity.id)
        }
        val lyrics = entity.lyricsFileUri?.takeIf { it.isNotBlank() }
        if (lyrics != null) {
            lyricsFileUris[entity.id] = lyrics.toUri()
        } else {
            lyricsFileUris.remove(entity.id)
        }
    }

    fun putAll(entities: Collection<IndexedSongEntity>) {
        for (entity in entities) {
            put(entity)
        }
    }

    fun putUri(songId: Long, uri: Uri) {
        if (songId > 0L && uri != Uri.EMPTY) {
            songUris[songId] = uri
        }
    }

    fun getUri(songId: Long): Uri? = songUris[songId]

    fun getFolderArtUri(songId: Long): Uri? = folderArtUris[songId]

    fun getLyricsFileUri(songId: Long): Uri? = lyricsFileUris[songId]

    fun removeIds(ids: Collection<Long>) {
        for (id in ids) {
            songUris.remove(id)
            folderArtUris.remove(id)
            lyricsFileUris.remove(id)
        }
    }

    fun clear() {
        songUris.clear()
        folderArtUris.clear()
        lyricsFileUris.clear()
    }
}
