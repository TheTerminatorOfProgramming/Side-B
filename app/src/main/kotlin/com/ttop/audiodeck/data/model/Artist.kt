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

package com.ttop.audiodeck.data.model

import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.SongProvider
import java.util.Objects

/**
 * @author Christians M. A. (mardous)
 */
data class Artist(
    val id: Long,
    val albums: List<Album>,
    val filterSingles: Boolean,
    val isAlbumArtist: Boolean = false,
    val customName: String? = null
) : SongProvider {

    constructor(artistName: String, albums: List<Album>, filterSingles: Boolean, isAlbumArtist: Boolean = true) :
            this(albums.firstOrNull()?.artistId ?: -1, albums, filterSingles, isAlbumArtist, artistName)

    val name: String
        get() = customName?.takeIf { it.isNotBlank() }
            ?: if (isAlbumArtist) getAlbumArtistName() ?: "-" else getArtistName()

    val albumCount: Int
        get() = albums.size

    val fullAlbumCount: Int
        get() = albums.count { !it.isSingle }

    val singleCount: Int
        get() = if (filterSingles) 0 else albums.count { it.isSingle }

    val songCount: Int
        get() = songs.size

    val duration: Long
        get() = albums.sumOf { it.duration }

    val sortedAlbums: List<Album>
        get() = albums

    val fullAlbums: List<Album>
        get() = albums.filterNot { it.isSingle }

    val singles: List<Album>
        get() = if (filterSingles) emptyList() else albums.filter { it.isSingle }

    val sortedSongs: List<Song>
        get() = with(SongSortMode.ArtistSongs) { songs.sorted() }

    override val songs: List<Song>
        get() = albums.flatMap { it.songs }

    fun safeGetFirstAlbum(): Album {
        return albums.firstOrNull() ?: Album.empty
    }

    private fun getArtistName(): String {
        val firstAlbum = safeGetFirstAlbum()
        if (firstAlbum == Album.empty) return UNKNOWN
        val firstSong = firstAlbum.safeGetFirstSong()
        return firstSong.artistName.ifBlank { UNKNOWN }
    }

    private fun getAlbumArtistName(): String? {
        val firstAlbum = safeGetFirstAlbum()
        if (firstAlbum == Album.empty) return null
        val firstSong = firstAlbum.safeGetFirstSong()
        return firstSong.albumArtistName?.ifBlank { null }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        val artist = other as Artist
        return id == artist.id &&
                name == artist.name &&
                albums == artist.albums &&
                songs == artist.songs &&
                isAlbumArtist == artist.isAlbumArtist &&
                filterSingles == artist.filterSingles
    }

    override fun hashCode(): Int {
        return Objects.hash(id, name, albums, songs, isAlbumArtist, filterSingles)
    }

    override fun toString(): String {
        return "Artist{id=$id, name=$name, albums=$albums, isAlbumArtist=$isAlbumArtist, filterSingles=$filterSingles}"
    }

    companion object {
        const val UNKNOWN = "<unknown>"
        const val VARIOUS_ARTISTS_DISPLAY_NAME = "Various Artists"
        const val VARIOUS_ARTISTS_ID: Long = -2
        const val MULTI_ARTIST_ID: Long = -3

        val empty = Artist(-1, arrayListOf(), false)
    }
}
