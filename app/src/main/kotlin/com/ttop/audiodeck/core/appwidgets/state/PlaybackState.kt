package com.ttop.audiodeck.core.appwidgets.state

import com.ttop.audiodeck.core.appwidgets.config.SongSource
import kotlinx.serialization.Serializable

@Serializable
data class PlaybackState(
    val isPlaying: Boolean = false,
    val currentTitle: String? = null,
    val currentArtist: String? = null,
    /** id avoids resending a bitmap in every RemoteViews update */
    val songId: Long? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val seedColor: Int? = null,
    val isFavorite: Boolean = false,
    val isShuffleMode: Boolean = false,
    val repeatMode: Int = 0,
    /** Only the sources a placed widget actually shows, so an unused list costs no query. */
    val songIds: Map<SongSource, List<Long>> = emptyMap(),
    val allSongIds: List<Long> = emptyList(),
    val songTitles: Map<Long, String> = emptyMap(),
    val songArtists: Map<Long, String> = emptyMap(),
    val songAlbums: Map<Long, String> = emptyMap()
) {

    val progress: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)

    fun songIdsFor(source: SongSource): List<Long> = songIds[source].orEmpty()

    fun songTitleFor(songId: Long): String = songTitles[songId] ?: "Song #$songId"
    fun songArtistFor(songId: Long): String = songArtists[songId] ?: ""
    fun songAlbumFor(songId: Long): String = songAlbums[songId] ?: ""
}
