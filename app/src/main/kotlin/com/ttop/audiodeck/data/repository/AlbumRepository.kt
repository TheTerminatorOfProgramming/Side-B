/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.data.repository

import android.provider.MediaStore
import android.provider.MediaStore.Audio.AudioColumns
import com.ttop.audiodeck.core.sort.AlbumSortMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.artistNames
import com.ttop.audiodeck.extensions.media.splitArtistNames
import com.ttop.audiodeck.util.Preferences

interface AlbumRepository {
    fun album(albumId: Long): Album
    fun albums(): List<Album>
    fun albums(query: String): List<Album>
    fun similarAlbums(album: Album): List<Album>
}

class RealAlbumRepository(private val songRepository: RealSongRepository) : AlbumRepository {

    override fun album(albumId: Long): Album {
        val cursor = songRepository.makeSongCursor(
            AudioColumns.ALBUM_ID + "=?",
            arrayOf(albumId.toString()),
            DEFAULT_SORT_ORDER
        )
        val songs = with(SongSortMode.AlbumSongs) {
            songRepository.songs(cursor).sorted()
        }
        return getAlbumFromSongs(albumId, songs)
    }

    override fun albums(query: String): List<Album> {
        val songs = songRepository.songs(
            songRepository.makeSongCursor(
                selection = "(${AudioColumns.ALBUM} LIKE ? OR ${AudioColumns.ALBUM_ARTIST} LIKE ?)",
                selectionValues = arrayOf("%$query%", "%$query"),
                sortOrder = DEFAULT_SORT_ORDER
            )
        )
        return splitIntoAlbums(
            with(SongSortMode.AlbumSongs) {
                songs.sorted()
            }
        )
    }

    override fun albums(): List<Album> {
        val songs = songRepository.songs(
            songRepository.makeSongCursor(null, null, DEFAULT_SORT_ORDER)
        )
        val minSongCount = Preferences.minimumSongCountForAlbum
        return splitIntoAlbums(songs).filter {
            it.songCount >= minSongCount
        }
    }

    override fun similarAlbums(album: Album): List<Album> {
        if (Preferences.splitMultiArtists) {
            val useAlbumArtist = !album.albumArtistName.isNullOrEmpty()
            val targetArtists = album.artistNames(useAlbumArtist = useAlbumArtist)
                .map { it.lowercase() }
                .toSet()
            if (targetArtists.isNotEmpty()) {
                val column = if (useAlbumArtist) AudioColumns.ALBUM_ARTIST else AudioColumns.ARTIST
                val likeClause = targetArtists.joinToString(" OR ") { "$column LIKE ?" }
                val args = targetArtists.map { "%$it%" }.toMutableList().apply {
                    add(album.id.toString())
                }
                val cursor = songRepository.makeSongCursor(
                    "($likeClause) AND ${AudioColumns.ALBUM_ID} != ?",
                    args.toTypedArray(),
                    DEFAULT_SORT_ORDER
                )
                val songs = songRepository.songs(cursor).filter { song ->
                    val raw = if (useAlbumArtist) song.albumArtistName else song.artistName
                    raw.splitArtistNames(enabled = true).any { it.lowercase() in targetArtists }
                }
                return splitIntoAlbums(songs, sortMode = AlbumSortMode.SimilarAlbums).filter {
                    it.songCount >= 1
                }
            }
        }
        val songCursor = if (!album.albumArtistName.isNullOrEmpty()) {
            songRepository.makeSongCursor(
                "${AudioColumns.ALBUM_ARTIST} = ? AND ${AudioColumns.ALBUM_ID} != ?",
                arrayOf(album.albumArtistName, album.id.toString()),
                DEFAULT_SORT_ORDER
            )
        } else {
            songRepository.makeSongCursor(
                "${AudioColumns.ARTIST_ID} = ? AND ${AudioColumns.ALBUM_ID} != ?",
                arrayOf(album.artistId.toString(), album.id.toString()),
                DEFAULT_SORT_ORDER
            )
        }
        val songs = songRepository.songs(songCursor)
        return splitIntoAlbums(songs, sortMode = AlbumSortMode.SimilarAlbums).filter {
            it.songCount >= 1
        }
    }

    fun splitIntoAlbums(
        songs: List<Song>,
        sorted: Boolean = true,
        sortMode: AlbumSortMode = AlbumSortMode.AllAlbums
    ): List<Album> {
        val grouped = songs.groupBy { it.albumId }
            .map { getAlbumFromSongs(it.key, it.value) }
        if (!sorted) return grouped
        return with(sortMode) { grouped.sorted() }
    }

    private fun getAlbumFromSongs(id: Long, songs: List<Song>): Album {
        var artistName: String? = null
        var albumArtistName: String? = null
        var minYear = Int.MAX_VALUE
        var minTrackNumber = Int.MAX_VALUE
        var firstSongIndex = 0

        songs.forEachIndexed { index, song ->
            if (artistName == null) {
                artistName = song.artistName
            }

            if (albumArtistName == null && song.albumArtistName != null) {
                albumArtistName = song.albumArtistName
            }

            if (song.year in 1..<minYear) {
                minYear = song.year
            }

            if (song.trackNumber > -1 && song.trackNumber < minTrackNumber) {
                minTrackNumber = song.trackNumber
                firstSongIndex = index
            }
        }

        return Album(
            id = id,
            artistName = artistName ?: Artist.UNKNOWN,
            albumArtistName = albumArtistName,
            year = if (minYear == Int.MAX_VALUE) 0 else minYear,
            firstSongIndex = firstSongIndex.coerceAtLeast(0),
            songs = songs
        )
    }

    companion object {
        const val DEFAULT_SORT_ORDER = "${MediaStore.Audio.Albums.ALBUM}, ${MediaStore.Audio.Media.DEFAULT_SORT_ORDER}"
    }
}