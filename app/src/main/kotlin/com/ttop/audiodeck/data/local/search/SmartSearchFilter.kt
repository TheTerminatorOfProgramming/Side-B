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

package com.ttop.audiodeck.data.local.search

import android.os.Parcelable
import com.ttop.audiodeck.data.SearchFilter
import com.ttop.audiodeck.data.model.search.FilterSelection
import com.ttop.audiodeck.data.model.search.SearchQuery
import com.ttop.audiodeck.data.repository.RealAlbumRepository
import com.ttop.audiodeck.data.repository.RealSongRepository
import kotlinx.parcelize.Parcelize
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

@Parcelize
class SmartSearchFilter internal constructor(
    private val name: String,
    private vararg val selections: FilterSelection,
) : SearchFilter, Parcelable, KoinComponent {

    override fun getName(): CharSequence = name

    override fun getCompatibleModes(): List<SearchQuery.FilterMode> =
        selections.map { it.mode }

    override suspend fun getResults(searchMode: SearchQuery.FilterMode, query: String): List<Any> {
        val selectingWith = selections.firstOrNull { it.mode == searchMode }
        checkNotNull(selectingWith) { "Unsupported search mode: $searchMode" }

        val songRepository: RealSongRepository = get()
        val arg = selectingWith.arguments.firstOrNull().orEmpty()

        val baseSongs = when (selectingWith.selection) {
            SELECTION_ALBUM_ID -> arg.toLongOrNull()?.let { songRepository.songsByAlbumId(it) }.orEmpty()
            SELECTION_ARTIST_ID -> arg.toLongOrNull()?.let { songRepository.songsByArtistId(it) }.orEmpty()
            SELECTION_ALBUM_ARTIST -> songRepository.songs().filter {
                it.albumArtistName.equals(arg, ignoreCase = true) ||
                    (it.albumArtistName.isNullOrBlank() && it.artistName.equals(arg, ignoreCase = true))
            }
            else -> songRepository.songs()
        }

        val filteredSongs = if (query.isBlank()) {
            baseSongs
        } else {
            baseSongs.filter { song ->
                when (selectingWith.column) {
                    COLUMN_TITLE -> song.title.contains(query, ignoreCase = true)
                    COLUMN_ALBUM -> song.albumName.contains(query, ignoreCase = true)
                    else -> song.title.contains(query, ignoreCase = true) ||
                        song.albumName.contains(query, ignoreCase = true)
                }
            }
        }

        return when (selectingWith.mode) {
            SearchQuery.FilterMode.Albums -> get<RealAlbumRepository>().splitIntoAlbums(filteredSongs, false)
            else -> filteredSongs
        }
    }

    companion object {
        const val COLUMN_TITLE = "title"
        const val COLUMN_ALBUM = "album"
        const val SELECTION_ALBUM_ID = "album_id"
        const val SELECTION_ARTIST_ID = "artist_id"
        const val SELECTION_ALBUM_ARTIST = "album_artist"
    }
}
