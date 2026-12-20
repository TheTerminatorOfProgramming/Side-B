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

import android.net.Uri
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.SongProvider
import java.util.Objects

data class Album(
    val id: Long,
    val artistName: String,
    val albumArtistName: String?,
    val year: Int,
    val firstSongIndex: Int,
    override val songs: List<Song>,
    val librarySongCount: Int = songs.size
) : SongProvider {

    val name: String
        get() = safeGetFirstSong().albumName

    val artistId: Long
        get() = safeGetFirstSong().artistId

    val songCount: Int
        get() = songs.size

    val duration: Long
        get() = songs.sumOf { it.duration }

    val sortedSongs: List<Song>
        get() = with(SongSortMode.AlbumSongs) { songs.sorted() }

    val isSingle: Boolean
        get() = maxOf(songCount, librarySongCount) == 1

    val albumCover: Uri
        get() = safeGetFirstSong().uri

    fun safeGetFirstSong(): Song {
        return songs.getOrNull(firstSongIndex) ?: Song.emptySong
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        val album = other as Album
        return id == album.id &&
            songs == album.songs &&
            librarySongCount == album.librarySongCount
    }

    override fun hashCode(): Int {
        return Objects.hash(id, songs, librarySongCount)
    }

    override fun toString(): String {
        return "Album{id=$id, songs=$songs, librarySongCount=$librarySongCount}"
    }

    companion object {
        const val UNKNOWN_ALBUM_DISPLAY_NAME = "Unknown Album"

        val empty = Album(-1, "", "", -1, -1, arrayListOf())
    }
}