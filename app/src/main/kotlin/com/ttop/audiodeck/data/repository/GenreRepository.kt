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
import com.ttop.audiodeck.extensions.media.chooseCanonicalGenreName
import com.ttop.audiodeck.extensions.media.genreNames

interface GenreRepository {
    suspend fun genres(query: String): List<Genre>
    suspend fun genres(): List<Genre>
    suspend fun genres(song: Song): List<Genre>
    suspend fun genre(song: Song): Genre
    suspend fun songs(genreId: Long): List<Song>
    suspend fun songs(genres: List<Genre>): List<Song>
    suspend fun songs(genreId: Long, query: String): List<Song>
    fun song(genreId: Long): Song
}

class RealGenreRepository(
    private val songRepository: SongRepository
) : GenreRepository {

    override suspend fun genres(query: String): List<Genre> {
        return genres().filter { it.name.contains(query, ignoreCase = true) }
    }

    override suspend fun genres(): List<Genre> {
        val grouped = buildGenreBuckets(songRepository.songsWithGenre())
        val genreList = grouped.map { (id, bucket) ->
            Genre(id, chooseCanonicalGenreName(bucket.variantCounts), bucket.songCount)
        }
        return with(GenreSortMode.AllGenres) { genreList.sorted() }
    }

    override suspend fun genres(song: Song): List<Genre> {
        val songGenres = song.genreNames()
        if (songGenres.isEmpty()) return emptyList()

        val targetIds = songGenres.mapNotNull { name ->
            val id = LibraryIdGenerator.genreId(name)
            if (id > 0L) id to name else null
        }
        if (targetIds.isEmpty()) return emptyList()

        val grouped = buildGenreBuckets(songRepository.songsWithGenre())
        return targetIds.map { (genreId, fallbackName) ->
            val bucket = grouped[genreId]
            if (bucket != null && bucket.songCount > 0) {
                Genre(genreId, chooseCanonicalGenreName(bucket.variantCounts), bucket.songCount)
            } else {
                Genre(genreId, fallbackName, 1)
            }
        }
    }

    override suspend fun genre(song: Song): Genre {
        return genres(song).firstOrNull() ?: Genre.EmptyGenre
    }

    override suspend fun songs(genreId: Long): List<Song> {
        val songs = if (genreId == -1L) {
            songRepository.songsWithoutGenre()
        } else {
            songRepository.songsWithGenre().filter { song ->
                song.genreNames().any { LibraryIdGenerator.genreId(it) == genreId }
            }
        }
        return with(SongSortMode.GenreSongs) { songs.sorted() }
    }

    override suspend fun songs(genres: List<Genre>): List<Song> {
        if (genres.isEmpty()) return emptyList()
        val includeWithoutGenre = genres.any { it.id == -1L }
        val targetIds = genres.mapNotNull { it.id.takeIf { id -> id > 0L } }.toHashSet()

        val matched = LinkedHashMap<Long, Song>()
        if (targetIds.isNotEmpty()) {
            for (song in songRepository.songsWithGenre()) {
                if (song.genreNames().any { LibraryIdGenerator.genreId(it) in targetIds }) {
                    matched.putIfAbsent(song.id, song)
                }
            }
        }
        if (includeWithoutGenre) {
            for (song in songRepository.songsWithoutGenre()) {
                matched.putIfAbsent(song.id, song)
            }
        }
        return with(SongSortMode.GenreSongs) { matched.values.toList().sorted() }
    }

    override suspend fun songs(genreId: Long, query: String): List<Song> {
        return songs(genreId).filter { song ->
            song.title.contains(query, ignoreCase = true) ||
                song.artistName.contains(query, ignoreCase = true) ||
                song.albumName.contains(query, ignoreCase = true)
        }
    }

    override fun song(genreId: Long): Song {
        return if (genreId == -1L) {
            songRepository.songsWithoutGenre().firstOrNull() ?: Song.emptySong
        } else {
            songRepository.songsWithGenre().firstOrNull { song ->
                song.genreNames().any { LibraryIdGenerator.genreId(it) == genreId }
            } ?: Song.emptySong
        }
    }

    private fun buildGenreBuckets(songs: List<Song>): LinkedHashMap<Long, GenreBucket> {
        val buckets = LinkedHashMap<Long, GenreBucket>()
        for (song in songs) {
            val names = song.genreNames()
            if (names.isEmpty()) continue
            val seenForSong = HashSet<Long>(names.size)
            for (genreName in names) {
                val genreId = LibraryIdGenerator.genreId(genreName)
                if (genreId <= 0L || !seenForSong.add(genreId)) continue
                val bucket = buckets.getOrPut(genreId) { GenreBucket() }
                bucket.songCount++
                bucket.variantCounts[genreName] = (bucket.variantCounts[genreName] ?: 0) + 1
            }
        }
        return buckets
    }

    private class GenreBucket {
        var songCount: Int = 0
        val variantCounts: LinkedHashMap<String, Int> = LinkedHashMap()
    }
}
