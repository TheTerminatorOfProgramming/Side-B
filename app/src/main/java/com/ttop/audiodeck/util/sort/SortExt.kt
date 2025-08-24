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

package com.ttop.audiodeck.util.sort

import android.view.Menu
import android.view.MenuItem
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.extensions.media.albumArtistName
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Folder
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.ReleaseYear
import com.ttop.audiodeck.data.model.Song
import java.text.Collator
import java.util.Locale

private val collator: Collator by lazy {
    Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
}

fun String.stripLeadingArticles(): String {
    val articles = listOf("the", "a", "an")
    val regex = Regex("^(${articles.joinToString("|")})\\s+", RegexOption.IGNORE_CASE)
    return trim().replace(regex, "")
}

private fun String.normalizeForSorting(ignoreArticles: Boolean): String {
    return if (ignoreArticles) stripLeadingArticles() else this
}

private fun <T> List<T>.applyOrder(descending: Boolean): List<T> =
    if (descending) this.reversed() else this

fun List<Song>.sortedSongs(sortOrder: SortOrder): List<Song> {
    return sortedSongs(sortOrder.value, sortOrder.isDescending, sortOrder.ignoreArticles)
}

fun List<Song>.sortedSongs(
    sortOrder: String,
    descending: Boolean,
    ignoreArticles: Boolean
): List<Song> {
    val songs = when (sortOrder) {
        SortKeys.AZ -> sortedWith(compareBy(collator) {
            it.title.normalizeForSorting(ignoreArticles)
        })

        SortKeys.ARTIST -> sortedWith(compareBy(collator) {
            it.artistName.normalizeForSorting(ignoreArticles)
        })

        SortKeys.ALBUM -> sortedWith(
            Comparator.comparing<Song, String>(
                { it.albumName.normalizeForSorting(ignoreArticles) },
                collator
            ).thenComparingInt { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
        )

        SortKeys.TRACK_NUMBER -> sortedWith(compareBy { it.trackNumber })
        SortKeys.YEAR -> sortedWith(compareBy { it.year })
        else -> this
    }
    return songs.applyOrder(descending)
}

fun List<Artist>.sortedArtists(sortOrder: SortOrder): List<Artist> {
    val artists = when (sortOrder.value) {
        SortKeys.AZ -> sortedWith(compareBy(collator) {
            it.name.normalizeForSorting(sortOrder.ignoreArticles)
        })

        SortKeys.NUMBER_OF_SONGS -> sortedWith(compareBy { it.songCount })
        SortKeys.NUMBER_OF_ALBUMS -> sortedWith(compareBy { it.albumCount })
        else -> this
    }
    return artists.applyOrder(sortOrder.isDescending)
}

fun List<Album>.sortedAlbums(sortOrder: SortOrder): List<Album> {
    val albums = when (sortOrder.value) {
        SortKeys.AZ -> sortedWith(compareBy(collator) {
            it.name.normalizeForSorting(sortOrder.ignoreArticles)
        })

        SortKeys.ARTIST -> sortedWith(compareBy(collator) {
            it.albumArtistName().normalizeForSorting(sortOrder.ignoreArticles)
        })

        SortKeys.YEAR -> sortedWith(compareBy { it.year })
        SortKeys.NUMBER_OF_SONGS -> sortedWith(compareBy { it.songCount })
        else -> this
    }
    return albums.applyOrder(sortOrder.isDescending)
}

fun List<Genre>.sortedGenres(sortOrder: SortOrder): List<Genre> {
    val genres = when (sortOrder.value) {
        SortKeys.AZ -> sortedWith(compareBy(collator) {
            it.name.normalizeForSorting(sortOrder.ignoreArticles)
        })

        SortKeys.NUMBER_OF_SONGS -> sortedWith(compareBy { it.songCount })
        else -> this
    }
    return genres.applyOrder(sortOrder.isDescending)
}

fun List<ReleaseYear>.sortedYears(sortOrder: SortOrder): List<ReleaseYear> {
    val years = when (sortOrder.value) {
        SortKeys.YEAR -> sortedWith(compareBy { it.year })
        SortKeys.NUMBER_OF_SONGS -> sortedWith(compareBy { it.songCount })
        else -> this
    }
    return years.applyOrder(sortOrder.isDescending)
}

fun List<Folder>.sortedFolders(sortOrder: SortOrder): List<Folder> {
    val folders = when (sortOrder.value) {
        SortKeys.AZ -> sortedWith(compareBy { it.fileName })
        SortKeys.NUMBER_OF_SONGS -> sortedWith(compareBy { it.songCount })
        else -> this
    }
    return folders.applyOrder(sortOrder.isDescending)
}

fun List<PlaylistWithSongs>.sortedPlaylists(sortOrder: SortOrder): List<PlaylistWithSongs> {
    val playlists = when (sortOrder.value) {
        SortKeys.AZ -> sortedWith(compareBy { it.playlistEntity.playlistName })
        SortKeys.NUMBER_OF_SONGS -> sortedWith(compareBy { it.songCount })
        // TODO SortKeys.DATE_MODIFIED
        else -> this
    }
    return playlists.applyOrder(sortOrder.isDescending)
}

fun Menu.prepareSortOrder(sortOrder: SortOrder) {
    val menu = findItem(R.id.action_sort_order)?.subMenu ?: this
    menu.findItem(R.id.action_sort_order_descending)?.apply {
        isCheckable = true
        isChecked = sortOrder.isDescending
    }
    menu.findItem(R.id.action_sort_order_ignore_articles)?.apply {
        isCheckable = true
        isChecked = sortOrder.ignoreArticles
    }
    when (sortOrder.value) {
        SortKeys.AZ -> menu.findItem(R.id.action_sort_order_az)?.isChecked = true
        SortKeys.ARTIST -> menu.findItem(R.id.action_sort_order_artist)?.isChecked = true
        SortKeys.ALBUM -> menu.findItem(R.id.action_sort_order_album)?.isChecked = true
        SortKeys.TRACK_NUMBER -> menu.findItem(R.id.action_sort_order_track_list)?.isChecked = true
        SortKeys.YEAR -> menu.findItem(R.id.action_sort_order_year)?.isChecked = true
        SortKeys.NUMBER_OF_SONGS -> menu.findItem(R.id.action_sort_order_number_of_songs)?.isChecked = true
        SortKeys.NUMBER_OF_ALBUMS -> menu.findItem(R.id.action_sort_order_number_of_albums)?.isChecked = true
    }
}

fun MenuItem.selectedSortOrder(sortOrder: SortOrder): Boolean {
    val handled = when (this.itemId) {
        R.id.action_sort_order_az -> {
            sortOrder.value = SortKeys.AZ
            isChecked = true
            true
        }

        R.id.action_sort_order_artist -> {
            sortOrder.value = SortKeys.ARTIST
            isChecked = true
            true
        }

        R.id.action_sort_order_album -> {
            sortOrder.value = SortKeys.ALBUM
            isChecked = true
            true
        }

        R.id.action_sort_order_track_list -> {
            sortOrder.value = SortKeys.TRACK_NUMBER
            isChecked = true
            true
        }

        R.id.action_sort_order_year -> {
            sortOrder.value = SortKeys.YEAR
            isChecked = true
            true
        }

        R.id.action_sort_order_number_of_songs -> {
            sortOrder.value = SortKeys.NUMBER_OF_SONGS
            isChecked = true
            true
        }

        R.id.action_sort_order_number_of_albums -> {
            sortOrder.value = SortKeys.NUMBER_OF_ALBUMS
            isChecked = true
            true
        }

        R.id.action_sort_order_descending -> {
            sortOrder.isDescending = !isChecked
            isChecked = !isChecked
            true
        }

        R.id.action_sort_order_ignore_articles -> {
            sortOrder.ignoreArticles = !isChecked
            isChecked = !isChecked
            true
        }

        else -> false
    }
    return handled
}