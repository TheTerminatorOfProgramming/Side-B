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

package com.ttop.audiodeck.ui.component.menu

import android.content.Intent
import android.view.MenuItem
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.mapper.toSongs
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.getActivityFromContext
import com.ttop.audiodeck.extensions.getShareSongIntent
import com.ttop.audiodeck.extensions.getShareSongsIntent
import com.ttop.audiodeck.extensions.navigation.*
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.toChooser
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.dialogs.playlists.AddToPlaylistDialog
import com.ttop.audiodeck.ui.dialogs.playlists.DeletePlaylistDialog
import com.ttop.audiodeck.ui.dialogs.playlists.EditPlaylistDialog
import com.ttop.audiodeck.ui.screen.info.SongDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.tageditor.AlbumTagEditorActivity
import com.ttop.audiodeck.ui.screen.tageditor.ArtistTagEditorActivity
import com.ttop.audiodeck.ui.screen.tageditor.SongTagEditorActivity
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.m3u.M3UWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.getActivityViewModel

fun Song.onSongMenu(
    fragment: Fragment,
    menuItem: MenuItem,
    isFromPlayer: Boolean,
    sharedElements: Array<Pair<View, String>>? = null
): Boolean {
    return id != -1L && when (menuItem.itemId) {
        R.id.action_play_next -> {
            val playerViewModel = fragment.getActivityViewModel<PlayerViewModel>()
            playerViewModel.queueNext(this)
            fragment.showToast(R.string.added_title_to_playing_queue)
            true
        }

        R.id.action_add_to_playing_queue -> {
            val playerViewModel = fragment.getActivityViewModel<PlayerViewModel>()
            playerViewModel.enqueue(this)
            fragment.showToast(R.string.added_title_to_playing_queue)
            true
        }

        //false
        R.id.action_add_to_playlist -> {
            AddToPlaylistDialog.create(this)
                .show(fragment.childFragmentManager, "ADD_PLAYLIST")
            true
        }

        R.id.action_go_to_album -> {
            val navController = fragment.findActivityNavController(R.id.fragment_container)
            navController.navigate(R.id.nav_album_detail, albumDetailArgs(this.albumId))
            true
        }

        R.id.action_go_to_artist -> {
            val navController = fragment.findActivityNavController(R.id.fragment_container)
            navigateToArtist(fragment.requireContext(), this) { args ->
                navController.navigate(R.id.nav_artist_detail, args)
            }
            true
        }

        R.id.action_go_to_genre -> {
            val libraryViewModel = fragment.getActivityViewModel<LibraryViewModel>()
            libraryViewModel.genresBySong(this).observe(fragment.viewLifecycleOwner) { genres ->
                navigateToGenre(fragment.requireContext(), genres) { selectedGenre ->
                    val navController = fragment.findActivityNavController(R.id.fragment_container)
                    navController.navigate(R.id.nav_genre_detail, genreDetailArgs(selectedGenre))
                }
            }
            true
        }

        R.id.action_share -> {
            fragment.startActivity(
                fragment.requireContext()
                    .getShareSongIntent(this)
                    .toChooser(fragment.getString(R.string.action_share))
            )
            true
        }

        R.id.action_details -> {
            getActivityFromContext(fragment.requireContext())?.let {
                goToDestination(
                    activity = it,
                    destinationId = R.id.nav_song_details,
                    args = SongDetailFragmentArgs.Builder(this)
                        .setFromPlayer(Preferences.isFromPlayer)
                        .build()
                        .toBundle(),
                    hidePlayer = false
                )
            }
            true
        }

        R.id.action_tag_editor -> {
            val tagEditorIntent =
                Intent(fragment.requireContext(), SongTagEditorActivity::class.java)
            tagEditorIntent.putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.song(this))
            fragment.startActivity(tagEditorIntent)
            true
        }

        else -> false
    }
}

fun List<Song>.onSongsMenu(fragment: Fragment, menuItem: MenuItem): Boolean {
    return isNotEmpty() && when (menuItem.itemId) {

        R.id.action_play -> {
            val playerViewModel = fragment.getActivityViewModel<PlayerViewModel>()
            playerViewModel.openQueue(this)
            true
        }

        R.id.action_shuffle_play -> {
            val playerViewModel = fragment.getActivityViewModel<PlayerViewModel>()
            playerViewModel.openAndShuffleQueue(this)
            true
        }

        R.id.action_play_next -> {
            val playerViewModel = fragment.getActivityViewModel<PlayerViewModel>()
            playerViewModel.queueNext(this)
            if (size == 1) {
                fragment.showToast(R.string.added_title_to_playing_queue)
            } else {
                fragment.showToast(fragment.getString(R.string.added_x_titles_to_playing_queue, size))
            }
            true
        }

        R.id.action_add_to_playing_queue -> {
            val playerViewModel = fragment.getActivityViewModel<PlayerViewModel>()
            playerViewModel.enqueue(this)
            if (size == 1) {
                fragment.showToast(R.string.added_title_to_playing_queue)
            } else {
                fragment.showToast(fragment.getString(R.string.added_x_titles_to_playing_queue, size))
            }
            true
        }

        R.id.action_add_to_playlist -> {
            AddToPlaylistDialog.create(this)
                .show(fragment.childFragmentManager, "ADD_PLAYLIST")
            true
        }

        R.id.action_tag_editor -> {
            if (size == 1) {
                val tagEditorIntent =
                    Intent(fragment.requireContext(), SongTagEditorActivity::class.java)
                tagEditorIntent.putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.song(first()))
                fragment.startActivity(tagEditorIntent)
            } else {
                fragment.startActivity(
                    com.ttop.audiodeck.ui.screen.tageditor.BatchTagEditorActivity.createIntent(
                        fragment.requireContext(),
                        this
                    )
                )
            }
            true
        }

        R.id.action_share -> {
            fragment.startActivity(
                fragment.requireContext()
                    .getShareSongsIntent(this)
                    .toChooser(fragment.getString(R.string.action_share))
            )
            true
        }

        else -> false
    }
}

fun Album.onAlbumMenu(fragment: Fragment, menuItem: MenuItem): Boolean {
    return when (menuItem.itemId) {
        R.id.action_go_to_artist -> {
            val navController = fragment.findActivityNavController(R.id.fragment_container)
            navigateToArtist(fragment.requireContext(), this) { args ->
                navController.navigate(R.id.nav_artist_detail, args)
            }
            true
        }

        R.id.action_tag_editor -> {
            val tagEditorIntent =
                Intent(fragment.requireContext(), AlbumTagEditorActivity::class.java)
            tagEditorIntent.putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.album(this))
            fragment.startActivity(tagEditorIntent)
            true
        }

        else -> sortedSongs.onSongsMenu(fragment, menuItem)
    }
}

fun List<Album>.onAlbumsMenu(fragment: Fragment, menuItem: MenuItem): Boolean {
    fragment.lifecycleScope.launch(Dispatchers.IO) {
        val songs = flatMap { it.sortedSongs }
        withContext(Dispatchers.Main) {
            songs.onSongsMenu(fragment, menuItem)
        }
    }
    return true
}

fun Artist.onArtistMenu(fragment: Fragment, menuItem: MenuItem): Boolean {
    return when (menuItem.itemId) {
        R.id.action_tag_editor -> {
            val tagEditorIntent = Intent(fragment.requireContext(), ArtistTagEditorActivity::class.java)
            tagEditorIntent.putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.artist(this))
            fragment.startActivity(tagEditorIntent)
            true
        }

        else -> sortedSongs.onSongsMenu(fragment, menuItem)
    }
}

fun List<Artist>.onArtistsMenu(fragment: Fragment, menuItem: MenuItem): Boolean {
    fragment.lifecycleScope.launch(Dispatchers.IO) {
        val songs = flatMap { it.sortedSongs }
        withContext(Dispatchers.Main) {
            songs.onSongsMenu(fragment, menuItem)
        }
    }
    return true
}

fun PlaylistWithSongs.onPlaylistMenu(fragment: Fragment, menuItem: MenuItem): Boolean {
    if (this == PlaylistWithSongs.Empty)
        return false

    when (menuItem.itemId) {
        // R.id.action_rename_playlist removed as obsolete

        R.id.action_edit_playlist -> {
            EditPlaylistDialog.create(playlistEntity)
                .show(fragment.childFragmentManager, "EDIT_PLAYLIST")
            return true
        }

        R.id.action_delete_playlist -> {
            DeletePlaylistDialog.create(this).show(fragment.childFragmentManager, "DELETE_PLAYLIST")
            return true
        }

        R.id.action_export_playlist -> {
            fragment.lifecycleScope.launch {
                M3UWriter.export(fragment.requireContext(), this@onPlaylistMenu)
            }
            return true
        }
    }
    return songs.toSongs().onSongsMenu(fragment, menuItem)
}

fun List<PlaylistWithSongs>.onPlaylistsMenu(fragment: Fragment, menuItem: MenuItem): Boolean {
    when (menuItem.itemId) {
        R.id.action_delete_playlist -> {
            DeletePlaylistDialog.create(this)
                .show(fragment.childFragmentManager, "DELETE_PLAYLISTS")
            return true
        }

        R.id.action_export_playlist -> {
            if (this.size == 1) {
                fragment.lifecycleScope.launch {
                    M3UWriter.export(fragment.requireContext(), first())
                }
            } else {
                fragment.lifecycleScope.launch {
                    M3UWriter.export(fragment.requireContext(), this@onPlaylistsMenu)
                }
            }
            return true
        }
    }
    return flatMap { it.songs.toSongs() }.onSongsMenu(fragment, menuItem)
}

