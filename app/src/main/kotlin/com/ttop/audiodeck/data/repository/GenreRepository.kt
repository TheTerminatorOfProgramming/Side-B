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

import com.ttop.audiodeck.core.sort.GenreSortMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.local.library.LibraryIdGenerator
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song

interface GenreRepository {
    suspend fun genres(query: String): List<Genre>
    suspend fun genres(): List<Genre>
    suspend fun genre(song: Song): Genre
    suspend fun songs(genreId: Long): List<Song>
    suspend fun songs(genreId: Long, query: String): List<Song>
    fun song(genreId: Long): Song
}

class RealGenreRepository(
    private val songRepository: RealSongRepository
) : GenreRepository {

    override suspend fun genres(query: String): List<Genre> {
        return genres().filter { it.name.contains(query, ignoreCase = true) }
    }

    override suspend fun genres(): List<Genre> {
        val grouped = LinkedHashMap<Long, Pair<String, Int>>()
        for (song in songRepository.songs()) {
            val genreName = song.genreName?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val genreId = LibraryIdGenerator.genreId(genreName)
            if (genreId <= 0L) continue
            val current = grouped[genreId]
            if (current == null) {
                grouped[genreId] = genreName to 1
            } else {
                grouped[genreId] = current.first to (current.second + 1)
            }
        }
        val genreList = grouped.map { (id, info) -> Genre(id, info.first, info.second) }
        return with(GenreSortMode.AllGenres) { genreList.sorted() }
    }

    override suspend fun genre(song: Song): Genre {
        val genreName = song.genreName?.trim()?.takeIf { it.isNotEmpty() } ?: return Genre.EmptyGenre
        val genreId = LibraryIdGenerator.genreId(genreName)
        if (genreId <= 0L) return Genre.EmptyGenre
        val count = songRepository.songsByGenreId(genreId).size
        return if (count > 0) Genre(genreId, genreName, count) else Genre.EmptyGenre
    }

    override suspend fun songs(genreId: Long): List<Song> {
        val songs = if (genreId == -1L) {
            songRepository.songsWithoutGenre()
        } else {
            songRepository.songsByGenreId(genreId)
        }
        return with(SongSortMode.GenreSongs) { songs.sorted() }
    }

    override suspend fun songs(genreId: Long, query: String): List<Song> {
        if (genreId == -1L) return emptyList()
        return songRepository.songsByGenreId(genreId).filter { song ->
            song.title.contains(query, ignoreCase = true) ||
                song.artistName.contains(query, ignoreCase = true) ||
                song.albumName.contains(query, ignoreCase = true)
        }
    }

    override fun song(genreId: Long): Song {
        return if (genreId == -1L) {
            songRepository.songsWithoutGenre().firstOrNull() ?: Song.emptySong
        } else {
            songRepository.songsByGenreId(genreId).firstOrNull() ?: Song.emptySong
        }
    }
}
