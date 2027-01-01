package com.ttop.audiodeck.core.appwidgets

import android.content.Context
import android.graphics.Bitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import com.ttop.audiodeck.core.appwidgets.config.SongSource
import com.ttop.audiodeck.core.appwidgets.state.PlaybackState
import com.ttop.audiodeck.core.appwidgets.widget.LibraryWidget
import com.ttop.audiodeck.core.palette.PaletteProcessor
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.playback.library.LibraryProvider
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Everything a placed widget shows that comes from the library rather than the player */
internal object WidgetDataSource : KoinComponent {

    private const val ARTWORK_SIZE = 256

    private val repository: Repository by inject()
    private val library by lazy { LibraryProvider(repository) }

    // Widget updates happen far more often than the track changes
    @Volatile
    private var cachedSong: Song? = null

    @Volatile
    private var cachedSeed: Pair<Long, Int?>? = null

    @Volatile
    private var cachedAllSongIds: List<Long>? = null

    @Volatile
    private var cachedSongTitles: Map<Long, String>? = null

    @Volatile
    private var cachedSongArtists: Map<Long, String>? = null

    @Volatile
    private var cachedSongAlbums: Map<Long, String>? = null

    fun invalidate() {
        cachedSong = null
        cachedSeed = null
        cachedAllSongIds = null
        cachedSongTitles = null
        cachedSongArtists = null
        cachedSongAlbums = null
    }

    /** Carries the data that [needs] demands */
    suspend fun enrich(context: Context, base: PlaybackState, needs: Set<WidgetData>): PlaybackState {
        val songIds = SongSource.entries
            .filter { it.requires in needs }
            .associateWith { library.getPlayableSongIds(it.mediaId, LibraryWidget.POOL) }

        val needsAllSongs = WidgetData.AllSongs in needs
        val allSongIds = if (needsAllSongs) {
            cachedAllSongIds ?: run {
                try {
                    val allSongs = repository.allSongs()
                        .sortedBy { it.title.lowercase() }
                    val ids = allSongs.map { it.id }
                    val titles = allSongs.associate { it.id to it.title }
                    val artists = allSongs.associate { it.id to it.artistName }
                    val albums = allSongs.associate { it.id to it.albumName }
                    cachedAllSongIds = ids
                    cachedSongTitles = titles
                    cachedSongArtists = artists
                    cachedSongAlbums = albums
                    ids
                } catch (_: Exception) {
                    emptyList()
                }
            }
        } else {
            emptyList()
        }

        val songTitles = if (needsAllSongs) cachedSongTitles.orEmpty() else emptyMap()
        val songArtists = if (needsAllSongs) cachedSongArtists.orEmpty() else emptyMap()
        val songAlbums = if (needsAllSongs) cachedSongAlbums.orEmpty() else emptyMap()

        val songId = base.songId
            ?: return base.copy(seedColor = null, isFavorite = false, songIds = songIds, allSongIds = allSongIds, songTitles = songTitles, songArtists = songArtists, songAlbums = songAlbums)

        val song = try { songFor(songId) } catch (_: Exception) { Song.emptySong }
        return base.copy(
            currentTitle = song.title,
            currentArtist = song.artistName,
            seedColor = if (WidgetData.Palette in needs && song != Song.emptySong) seedColorFor(context, song) else null,
            isFavorite = WidgetData.Favourite in needs && song != Song.emptySong && repository.isSongFavorite(songId),
            songIds = songIds,
            allSongIds = allSongIds,
            songTitles = songTitles,
            songArtists = songArtists,
            songAlbums = songAlbums
        )
    }

    // Avoid repeated MediaStore reads
    private suspend fun songFor(id: Long): Song =
        cachedSong?.takeIf { it.id == id } ?: repository.songById(id).also { cachedSong = it }

    private suspend fun seedColorFor(context: Context, song: Song): Int? {
        cachedSeed?.takeIf { it.first == song.id }?.let { return it.second }
        val seed = coverOf(context, song, ARTWORK_SIZE)
            ?.let { PaletteProcessor.getPaletteColor(context, it) }
            ?.backgroundColor
        cachedSeed = song.id to seed
        return seed
    }

    private suspend fun coverOf(context: Context, song: Song, size: Int): Bitmap? {
        val result = SingletonImageLoader.get(context).execute(
            ImageRequest.Builder(context)
                .data(song)
                .allowHardware(false)
                .scale(Scale.FILL)
                .size(size)
                .build()
        )
        return result.image?.toBitmap(size, size)
    }
}
