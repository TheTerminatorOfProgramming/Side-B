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

package com.ttop.audiodeck.extensions.navigation

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.NavGraph
import androidx.navigation.contains
import androidx.navigation.findNavController
import androidx.navigation.fragment.FragmentNavigator
import androidx.navigation.fragment.FragmentNavigatorExtras
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.data.SearchFilter
import com.ttop.audiodeck.data.model.*
import com.ttop.audiodeck.extensions.media.artistNames
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.screen.info.PlayInfoFragmentArgs
import com.ttop.audiodeck.ui.screen.info.SongDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.albums.AlbumDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.artists.ArtistDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.folders.FolderDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.genres.GenreDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.playlists.PlaylistDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.search.SearchFragmentArgs
import com.ttop.audiodeck.ui.screen.other.DetailListFragmentArgs
import com.ttop.audiodeck.util.Preferences

fun playInfoArgs(album: Album) =
    PlayInfoFragmentArgs.Builder(false, album.id, null)
        .build()
        .toBundle()

fun playInfoArgs(artist: Artist) =
    when {
        artist.isAlbumArtist -> PlayInfoFragmentArgs.Builder(true, -1, artist.name).build().toBundle()
        artist.customName != null -> PlayInfoFragmentArgs.Builder(true, Artist.MULTI_ARTIST_ID, artist.name).build().toBundle()
        else -> PlayInfoFragmentArgs.Builder(true, artist.id, null).build().toBundle()
    }

fun detailArgs(type: ContentType) =
    DetailListFragmentArgs.Builder(type)
        .build()
        .toBundle()

fun songDetailArgs(song: Song) =
    SongDetailFragmentArgs.Builder(song)
        .build()
        .toBundle()

fun genreDetailArgs(genre: Genre) =
    GenreDetailFragmentArgs.Builder(genre)
        .build()
        .toBundle()

fun folderDetailArgs(folder: Folder) =
    FolderDetailFragmentArgs.Builder(folder.filePath)
        .build()
        .toBundle()

fun playlistDetailArgs(playlistId: Long) =
    PlaylistDetailFragmentArgs.Builder(playlistId)
        .build()
        .toBundle()

fun albumDetailArgs(albumId: Long) =
    AlbumDetailFragmentArgs.Builder(albumId)
        .build()
        .toBundle()

fun artistDetailArgs(artist: Artist) =
    when {
        artist.isAlbumArtist -> artistDetailArgs(-1, artist.name)
        artist.customName != null -> artistDetailArgs(Artist.MULTI_ARTIST_ID, artist.name)
        else -> artistDetailArgs(artist.id, null)
    }

fun artistDetailArgs(album: Album): Bundle {
    val useAlbumArtist = Preferences.onlyAlbumArtists && !album.albumArtistName.isNullOrEmpty()
    if (Preferences.splitMultiArtists) {
        val names = album.artistNames(useAlbumArtist = useAlbumArtist)
        if (names.isNotEmpty()) {
            return artistDetailArgs(if (useAlbumArtist) -1 else Artist.MULTI_ARTIST_ID, names.first())
        }
    }
    return if (useAlbumArtist) artistDetailArgs(-1, album.albumArtistName)
    else artistDetailArgs(album.artistId, null)
}

fun artistDetailArgs(song: Song): Bundle {
    val useAlbumArtist = Preferences.onlyAlbumArtists && !song.albumArtistName.isNullOrEmpty()
    if (Preferences.splitMultiArtists) {
        val names = song.artistNames(useAlbumArtist = useAlbumArtist)
        if (names.isNotEmpty()) {
            return artistDetailArgs(if (useAlbumArtist) -1 else Artist.MULTI_ARTIST_ID, names.first())
        }
    }
    return if (useAlbumArtist) artistDetailArgs(-1, song.albumArtistName)
    else artistDetailArgs(song.artistId, null)
}

fun artistDetailArgs(artistId: Long, artistName: String? = null) =
    ArtistDetailFragmentArgs.Builder(artistId, artistName)
        .build()
        .toBundle()

/**
 * Navigates to the artist detail page for [song]. When multi-artist splitting is enabled and the
 * track credits multiple artists, prompts the user to choose which artist to open.
 */
fun navigateToArtist(
    context: Context,
    song: Song,
    onNavigate: (Bundle) -> Unit
) {
    val useAlbumArtist = Preferences.onlyAlbumArtists && !song.albumArtistName.isNullOrEmpty()
    if (Preferences.splitMultiArtists) {
        val names = song.artistNames(useAlbumArtist = useAlbumArtist)
        if (names.size > 1) {
            showArtistPickerDialog(context, names) { selectedName ->
                onNavigate(artistDetailArgs(if (useAlbumArtist) -1 else Artist.MULTI_ARTIST_ID, selectedName))
            }
            return
        }
    }
    onNavigate(artistDetailArgs(song))
}

/**
 * Navigates to the artist detail page for [album]. When multi-artist splitting is enabled and the
 * album credits multiple artists, prompts the user to choose which artist to open.
 */
fun navigateToArtist(
    context: Context,
    album: Album,
    onNavigate: (Bundle) -> Unit
) {
    val useAlbumArtist = Preferences.onlyAlbumArtists && !album.albumArtistName.isNullOrEmpty()
    if (Preferences.splitMultiArtists) {
        val names = album.artistNames(useAlbumArtist = useAlbumArtist)
        if (names.size > 1) {
            showArtistPickerDialog(context, names) { selectedName ->
                onNavigate(artistDetailArgs(if (useAlbumArtist) -1 else Artist.MULTI_ARTIST_ID, selectedName))
            }
            return
        }
    }
    onNavigate(artistDetailArgs(album))
}

private fun showArtistPickerDialog(
    context: Context,
    artistNames: List<String>,
    onSelected: (String) -> Unit
) {
    val displayNames = artistNames.map { it.displayArtistName() }.toTypedArray()
    MaterialAlertDialogBuilder(context)
        .setTitle(R.string.choose_artist_title)
        .setItems(displayNames) { _, which ->
            artistNames.getOrNull(which)?.let(onSelected)
        }
        .show()
}

/**
 * Navigates to the genre detail page for the given [genres].
 * - If empty (untagged track), shows a toast and does not navigate to an empty screen.
 * - If a single genre, navigates immediately.
 * - If multiple genres, prompts the user to choose which genre to open.
 */
fun navigateToGenre(
    context: Context,
    genres: List<Genre>,
    onNavigate: (Genre) -> Unit
) {
    val validGenres = genres.filter { it.id > 0L && it.name.isNotBlank() }
    when (validGenres.size) {
        0 -> context.showToast(R.string.no_genre_for_song)
        1 -> onNavigate(validGenres.first())
        else -> {
            val displayNames = validGenres.map { it.name }.toTypedArray()
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.choose_genre_title)
                .setItems(displayNames) { _, which ->
                    validGenres.getOrNull(which)?.let(onNavigate)
                }
                .show()
        }
    }
}

fun searchArgs(filter: SearchFilter? = null, query: String? = null) =
    SearchFragmentArgs.Builder(query, filter)
        .build()
        .toBundle()

fun Fragment.findActivityNavController(@IdRes id: Int): NavController {
    return requireActivity().findNavController(id)
}

fun NavGraph.isValidCategory(id: Int): Boolean {
    return CategoryInfo.Category.entries.any { it.id == id } && this.contains(id)
}

fun <T : View> Array<Pair<T, String>>?.asFragmentExtras(): FragmentNavigator.Extras {
    if (isNullOrEmpty()) {
        return FragmentNavigator.Extras.Builder().build()
    }
    return FragmentNavigatorExtras(*this)
}
