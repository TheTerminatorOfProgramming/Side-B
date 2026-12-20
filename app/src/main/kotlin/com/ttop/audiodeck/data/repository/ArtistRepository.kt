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

import com.ttop.audiodeck.core.sort.AlbumSortMode
import com.ttop.audiodeck.core.sort.ArtistSortMode
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.genreNames
import com.ttop.audiodeck.extensions.media.splitArtistNames
import com.ttop.audiodeck.extensions.utilities.collapseSpaces
import com.ttop.audiodeck.util.Preferences

interface ArtistRepository {
    fun artists(): List<Artist>
    fun artists(query: String): List<Artist>
    fun artist(artistId: Long): Artist
    fun artistByName(artistName: String): Artist
    fun albumArtists(): List<Artist>
    fun albumArtist(artistName: String): Artist
    fun albumArtists(query: String): List<Artist>
    fun similarAlbumArtists(artist: Artist): List<Artist>
}

class RealArtistRepository(
    private val songRepository: RealSongRepository,
    private val albumRepository: RealAlbumRepository
) : ArtistRepository {

    private val filterSingles: Boolean
        get() = Preferences.ignoreSingles

    private val splitMultiArtists: Boolean
        get() = Preferences.splitMultiArtists

    override fun artists(): List<Artist> {
        val songs = songRepository.songs()
        val artists = if (splitMultiArtists) {
            splitSongsIntoArtists(
                songs = songs,
                isAlbumArtist = false,
                albumSongCounts = songs.groupingBy { it.albumId }.eachCount()
            )
        } else {
            splitIntoArtists(albumRepository.splitIntoAlbums(songs))
        }.filter { it.songCount >= 1 }
        return sortArtists(artists)
    }

    override fun artist(artistId: Long): Artist {
        if (artistId == Artist.VARIOUS_ARTISTS_ID) {
            return variousArtists(isAlbumArtist = false)
        }

        if (splitMultiArtists) {
            if (isSyntheticArtistId(artistId)) {
                return artists().firstOrNull { it.id == artistId } ?: Artist.empty
            }
            val directSongs = songRepository.songsByArtistId(artistId)
            val firstSong = directSongs.firstOrNull()
            if (firstSong != null) {
                val names = firstSong.artistName.splitArtistNames(enabled = true)
                if (names.size == 1) {
                    val merged = artistByName(names[0])
                    if (merged.songCount > 0) return merged
                }
            }
            val albumSongCounts = songRepository.songCountsByAlbumIds(directSongs.map { it.albumId })
            return Artist(
                id = artistId,
                albums = albumRepository.splitIntoAlbums(
                    songs = directSongs,
                    sortMode = AlbumSortMode.ArtistAlbums,
                    albumSongCounts = albumSongCounts
                ),
                filterSingles = filterSingles
            )
        }

        val songs = songRepository.songsByArtistId(artistId)
        val albumSongCounts = songRepository.songCountsByAlbumIds(songs.map { it.albumId })
        return Artist(
            id = artistId,
            albums = albumRepository.splitIntoAlbums(
                songs = songs,
                sortMode = AlbumSortMode.ArtistAlbums,
                albumSongCounts = albumSongCounts
            ),
            filterSingles = filterSingles
        )
    }

    override fun artistByName(artistName: String): Artist {
        val target = artistName.trim().collapseSpaces()
        if (target.isEmpty()) return Artist.empty
        if (Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(target, ignoreCase = true)) {
            return variousArtists(isAlbumArtist = false)
        }

        val allSongs = songRepository.songs()
        val finalSongs = allSongs.filter { song ->
            song.artistName.splitArtistNames(enabled = splitMultiArtists)
                .any { it.equals(target, ignoreCase = true) }
        }
        if (finalSongs.isEmpty()) return Artist.empty

        val albumSongCounts = allSongs.groupingBy { it.albumId }.eachCount()
        val canonicalName = resolveCanonicalName(finalSongs, target, isAlbumArtist = false)
        val resolvedId = resolveArtistId(finalSongs, canonicalName)
        return Artist(
            id = resolvedId,
            albums = albumRepository.splitIntoAlbums(
                songs = finalSongs,
                sortMode = AlbumSortMode.ArtistAlbums,
                albumSongCounts = albumSongCounts
            ),
            filterSingles = filterSingles,
            isAlbumArtist = false,
            customName = canonicalName
        )
    }

    override fun artists(query: String): List<Artist> {
        val allSongs = songRepository.songs()
        val albumSongCounts = allSongs.groupingBy { it.albumId }.eachCount()
        val songs = allSongs.filter {
            it.artistName.contains(query, ignoreCase = true)
        }
        val artists = if (splitMultiArtists) {
            splitSongsIntoArtists(
                songs = songs,
                isAlbumArtist = false,
                albumSongCounts = albumSongCounts
            ).filter { it.name.contains(query, ignoreCase = true) }
        } else {
            splitIntoArtists(
                albumRepository.splitIntoAlbums(
                    songs = songs,
                    albumSongCounts = albumSongCounts
                )
            )
        }
        return sortArtists(artists)
    }

    override fun albumArtists(): List<Artist> {
        val songs = songRepository.songs()
        val albumArtists = if (splitMultiArtists) {
            splitSongsIntoArtists(
                songs = songs,
                isAlbumArtist = true,
                albumSongCounts = songs.groupingBy { it.albumId }.eachCount()
            )
        } else {
            splitIntoAlbumArtists(albumRepository.splitIntoAlbums(songs))
        }.filter { it.songCount >= 1 }
        return sortArtists(albumArtists)
    }

    override fun albumArtist(artistName: String): Artist {
        val target = artistName.trim().collapseSpaces()
        if (target.isEmpty()) return Artist.empty
        if (Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(target, ignoreCase = true)) {
            return variousArtists(isAlbumArtist = true)
        }

        val allSongs = songRepository.songs()
        val albumSongCounts = allSongs.groupingBy { it.albumId }.eachCount()

        if (splitMultiArtists) {
            val matchedSongs = allSongs.filter { song ->
                song.albumArtistName.splitArtistNames(enabled = true)
                    .any { it.equals(target, ignoreCase = true) }
            }
            if (matchedSongs.isEmpty()) return Artist.empty
            val canonicalName = resolveCanonicalName(matchedSongs, target, isAlbumArtist = true)
            val resolvedId = resolveArtistId(matchedSongs, canonicalName)
            return Artist(
                id = resolvedId,
                albums = albumRepository.splitIntoAlbums(
                    songs = matchedSongs,
                    sortMode = AlbumSortMode.ArtistAlbums,
                    albumSongCounts = albumSongCounts
                ),
                filterSingles = filterSingles,
                isAlbumArtist = true,
                customName = canonicalName
            )
        }

        val songs = allSongs.filter {
            it.albumArtistName?.trim()?.collapseSpaces().equals(target, ignoreCase = true)
        }
        return Artist(
            artistName = target,
            albums = albumRepository.splitIntoAlbums(
                songs = songs,
                sortMode = AlbumSortMode.ArtistAlbums,
                albumSongCounts = albumSongCounts
            ),
            filterSingles = filterSingles
        )
    }

    override fun albumArtists(query: String): List<Artist> {
        val allSongs = songRepository.songs()
        val albumSongCounts = allSongs.groupingBy { it.albumId }.eachCount()
        val songs = allSongs.filter {
            it.albumArtistName?.contains(query, ignoreCase = true) == true
        }
        val artists = if (splitMultiArtists) {
            splitSongsIntoArtists(
                songs = songs,
                isAlbumArtist = true,
                albumSongCounts = albumSongCounts
            ).filter { it.name.contains(query, ignoreCase = true) }
        } else {
            splitIntoAlbumArtists(
                albumRepository.splitIntoAlbums(
                    songs = songs,
                    albumSongCounts = albumSongCounts
                )
            )
        }
        return sortArtists(artists)
    }

    override fun similarAlbumArtists(artist: Artist): List<Artist> {
        val genreNames = artist.songs
            .flatMap { it.genreNames() }
            .map { it.lowercase() }
            .toSet()
        if (genreNames.isEmpty()) {
            return arrayListOf()
        }
        val allSongs = songRepository.songs()
        val albumSongCounts = allSongs.groupingBy { it.albumId }.eachCount()
        val songs = allSongs.filter { song ->
            !song.albumArtistName.isNullOrBlank() &&
                !song.albumArtistName.equals(artist.name, ignoreCase = true) &&
                song.genreNames().any { it.lowercase() in genreNames }
        }
        return splitIntoAlbumArtists(
            albumRepository.splitIntoAlbums(
                songs = songs,
                sorted = false,
                albumSongCounts = albumSongCounts
            )
        )
            .filterNot { it.name.equals(artist.name, ignoreCase = true) }
            .take(MAX_SIMILAR_ARTISTS)
    }

    private fun variousArtists(isAlbumArtist: Boolean): Artist {
        val songs = songRepository.songs()
        val albums = with(AlbumSortMode.ArtistAlbums) {
            albumRepository.splitIntoAlbums(songs)
                .filter { Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(it.albumArtistName, ignoreCase = true) }
                .sorted()
        }
        return Artist(
            id = Artist.VARIOUS_ARTISTS_ID,
            albums = albums,
            filterSingles = filterSingles,
            isAlbumArtist = isAlbumArtist,
            customName = Artist.VARIOUS_ARTISTS_DISPLAY_NAME
        )
    }

    private fun splitSongsIntoArtists(
        songs: List<Song>,
        isAlbumArtist: Boolean,
        albumSongCounts: Map<Long, Int>? = null
    ): List<Artist> {
        val filterSingles = this.filterSingles
        val effectiveAlbumSongCounts = albumSongCounts ?: songs.groupingBy { it.albumId }.eachCount()
        val grouped = LinkedHashMap<String, MutableList<Song>>()
        val canonicalNames = HashMap<String, String>()

        for (song in songs) {
            val rawName = if (isAlbumArtist) song.albumArtistName else song.artistName
            if (rawName.isNullOrBlank()) continue
            val names = rawName.splitArtistNames(enabled = true)
            for (name in names) {
                val key = name.lowercase()
                grouped.getOrPut(key) { ArrayList() }.add(song)
                val existing = canonicalNames[key]
                if (existing == null || (names.size == 1 && rawName.trim().equals(name, ignoreCase = true))) {
                    canonicalNames[key] = name
                }
            }
        }

        return grouped.mapNotNull { (key, artistSongs) ->
            if (artistSongs.isEmpty()) return@mapNotNull null
            val displayName = canonicalNames[key] ?: return@mapNotNull null
            val sortedAlbums = albumRepository.splitIntoAlbums(
                songs = artistSongs,
                sortMode = AlbumSortMode.ArtistAlbums,
                albumSongCounts = effectiveAlbumSongCounts
            )
            if (Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(displayName, ignoreCase = true)) {
                Artist(
                    id = Artist.VARIOUS_ARTISTS_ID,
                    albums = sortedAlbums,
                    filterSingles = filterSingles,
                    isAlbumArtist = isAlbumArtist,
                    customName = Artist.VARIOUS_ARTISTS_DISPLAY_NAME
                )
            } else {
                Artist(
                    id = resolveArtistId(artistSongs, displayName),
                    albums = sortedAlbums,
                    filterSingles = filterSingles,
                    isAlbumArtist = isAlbumArtist,
                    customName = displayName
                )
            }
        }
    }

    private fun resolveCanonicalName(songs: List<Song>, fallback: String, isAlbumArtist: Boolean): String {
        for (song in songs) {
            val raw = if (isAlbumArtist) song.albumArtistName else song.artistName
            if (raw != null && raw.trim().equals(fallback, ignoreCase = true)) {
                return raw.trim().collapseSpaces()
            }
        }
        for (song in songs) {
            val raw = if (isAlbumArtist) song.albumArtistName else song.artistName
            val match = raw.splitArtistNames(enabled = splitMultiArtists)
                .firstOrNull { it.equals(fallback, ignoreCase = true) }
            if (match != null) return match
        }
        return fallback
    }

    private fun resolveArtistId(songs: List<Song>, canonicalName: String): Long {
        val soloSong = songs.firstOrNull {
            it.artistName.trim().collapseSpaces().equals(canonicalName, ignoreCase = true)
        }
        if (soloSong != null && soloSong.artistId > 0) {
            return soloSong.artistId
        }
        return syntheticArtistId(canonicalName)
    }

    private fun splitIntoArtists(albums: List<Album>): List<Artist> {
        val filterSingles = this.filterSingles
        return albums.groupBy { it.artistId }
            .map {
                Artist(
                    id = it.key,
                    albums = with(AlbumSortMode.ArtistAlbums) { it.value.sorted() },
                    filterSingles = filterSingles
                )
            }
    }

    fun splitIntoAlbumArtists(albums: List<Album>): List<Artist> {
        if (splitMultiArtists) {
            val albumSongCounts = albums.associate { it.id to maxOf(it.songCount, it.librarySongCount) }
            return splitSongsIntoArtists(
                songs = albums.flatMap { it.songs },
                isAlbumArtist = true,
                albumSongCounts = albumSongCounts
            )
        }
        val filterSingles = this.filterSingles
        return albums.groupBy { it.albumArtistName?.collapseSpaces()?.lowercase() }
            .filterNot {
                it.key.isNullOrEmpty()
            }
            .map { entry ->
                val currentAlbums = entry.value
                if (currentAlbums.isNotEmpty()) {
                    val artistName = currentAlbums[0].albumArtistName?.collapseSpaces()
                    val sortedAlbums = with(AlbumSortMode.ArtistAlbums) { currentAlbums.sorted() }
                    if (Artist.VARIOUS_ARTISTS_DISPLAY_NAME.equals(artistName, ignoreCase = true)) {
                        Artist(Artist.VARIOUS_ARTISTS_ID, sortedAlbums, filterSingles, isAlbumArtist = true)
                    } else {
                        Artist(currentAlbums[0].artistId, sortedAlbums, filterSingles, isAlbumArtist = true)
                    }
                } else {
                    Artist.empty
                }
            }
    }

    private fun sortArtists(artists: List<Artist>): List<Artist> {
        return with(ArtistSortMode.AllArtists) { artists.sorted() }
    }

    companion object {
        private const val MAX_SIMILAR_ARTISTS = 10
        private const val SYNTHETIC_ID_FLAG = 0x4000_0000_0000_0000L

        internal fun syntheticArtistId(artistName: String): Long {
            var hash = -0x340d631b7bdddcdbL
            for (ch in artistName.lowercase()) {
                hash = hash xor ch.code.toLong()
                hash *= 0x100000001b3L
            }
            return (hash and 0x3FFF_FFFF_FFFF_FFFFL) or SYNTHETIC_ID_FLAG
        }

        internal fun isSyntheticArtistId(id: Long): Boolean =
            id > 0 && (id and SYNTHETIC_ID_FLAG) != 0L
    }
}
