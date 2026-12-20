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

package com.ttop.audiodeck.ui.screen.library.playlists

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.data.local.room.PlaylistEntity
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.mapper.searchFilter
import com.ttop.audiodeck.data.mapper.toSongEntity
import com.ttop.audiodeck.data.mapper.toSongs
import com.ttop.audiodeck.data.mapper.toSongsEntity
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.getCurrentScreenId
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.isFavorites
import com.ttop.audiodeck.extensions.navigation.searchArgs
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.EmbeddedDetailMenuProvider
import com.ttop.audiodeck.ui.component.base.MasterDetailHost
import com.ttop.audiodeck.ui.component.compose.openDetailSong
import com.ttop.audiodeck.ui.component.compose.showDetailOverflowMenu
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.component.menu.onPlaylistMenu
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.dialogs.playlists.RemoveFromPlaylistDialog
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * @author Christians M. A. (mardous)
 */
class PlaylistDetailFragment : AbsMainActivityFragment(), EmbeddedDetailMenuProvider {

    private val arguments by navArgs<PlaylistDetailFragmentArgs>()
    private val detailViewModel by viewModel<PlaylistDetailViewModel> {
        parametersOf(arguments.playlistId)
    }

    private var playlist: PlaylistWithSongs = PlaylistWithSongs.Empty
    private var isLockedState by mutableStateOf(Preferences.lockedPlaylists)
    private var navigatedAway: Boolean = false

    private val isEmbeddedInMasterDetail: Boolean
        get() = parentFragment is MasterDetailHost ||
            getArguments()?.getBoolean(MasterDetailHost.EXTRA_EMBEDDED_DETAIL, false) == true

    private val isDetailMenuHandledByHost: Boolean
        get() = isEmbeddedInMasterDetail &&
            (parentFragment as? MasterDetailHost)?.handlesEmbeddedDetailMenu == true

    override val detailMenuTitle: String
        get() = playlist.playlistEntity.playlistName.ifBlank { getString(R.string.playlist_label) }

    override val detailMenuRes: Int = R.menu.menu_playlist_detail

    override val registerActivityMenuProvider: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    val isTablet = LocalResources.current.isTablet
                    val playlistState by detailViewModel.getPlaylist().observeAsState()
                    val songEntities by detailViewModel.getSongs().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )
                    val currentSong by playerViewModel.currentSongFlow.collectAsState()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsState()

                    val currentPlaylist = playlistState ?: PlaylistWithSongs.Empty
                    val songs = remember(songEntities) { songEntities?.toSongs() }
                    val miniPlayerBottomDp = if (queue.isNotEmpty()) {
                        dimensionResource(R.dimen.mini_player_height)
                    } else {
                        0.dp
                    }

                    PlaylistDetailScreen(
                        playlist = currentPlaylist,
                        songs = songs,
                        isLocked = isLockedState,
                        currentSongId = currentSong.id,
                        isPlaying = isPlaying,
                        isTablet = isTablet,
                        isEmbedded = isEmbeddedInMasterDetail,
                        miniPlayerBottomPadding = miniPlayerBottomDp,
                        onNavigateUp = { findNavController().navigateUp() },
                        onPlayAll = { activeSongs ->
                            playerViewModel.openQueue(activeSongs, shuffleMode = OpenShuffleMode.Off)
                        },
                        onShuffleAll = { activeSongs ->
                            playerViewModel.openAndShuffleQueue(activeSongs)
                        },
                        onSearchClick = { goToSearch() },
                        onOverflowClick = if (isDetailMenuHandledByHost) {
                            null
                        } else {
                            { showPlaylistOverflowMenu() }
                        },
                        onSongClick = { activeSongs, index, _ ->
                            openDetailSong(activeSongs, index)
                        },
                        onSongMenuClick = { activeSongs, index, song ->
                            showPlaylistSongMenu(activeSongs, index, song)
                        },
                        onSongsSelectionMenuClick = { selectedSongs, clearSelection ->
                            showPlaylistSongsSelectionMenu(selectedSongs, clearSelection)
                        },
                        onSongsReordered = { reorderedSongs ->
                            persistReorderedSongs(currentPlaylist.playlistEntity, reorderedSongs)
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!isEmbeddedInMasterDetail) {
            materialSharedAxis(view)
        }

        detailViewModel.getPlaylist().observe(viewLifecycleOwner) { playlistWithSongs ->
            playlist = playlistWithSongs
        }

        detailViewModel.playlistExists().observe(viewLifecycleOwner) { exists ->
            if (!exists && !navigatedAway) {
                navigatedAway = true
                if (isEmbeddedInMasterDetail) {
                    (parentFragment as? MasterDetailHost)?.clearDetailFragment()
                } else {
                    findNavController().navigateUp()
                }
            }
        }
    }

    private fun togglePlaylistLock() {
        val lockedPlaylists = !Preferences.lockedPlaylists
        Preferences.lockedPlaylists = lockedPlaylists
        isLockedState = lockedPlaylists
        showToast(if (lockedPlaylists) R.string.playlist_locked else R.string.playlist_unlocked)
    }

    private fun persistReorderedSongs(playlistEntity: PlaylistEntity, songs: List<Song>) {
        if (playlistEntity == PlaylistEntity.Empty) return
        val hostActivity = activity ?: return
        hostActivity.lifecycleScope.launch(Dispatchers.IO) {
            libraryViewModel.insertSongs(songs.toSongsEntity(playlistEntity))
        }
    }

    override fun prepareDetailMenu(menu: Menu) {
        menu.findItem(R.id.action_search)?.isVisible = false
        menu.findItem(R.id.action_lock)?.apply {
            isCheckable = true
            isChecked = isLockedState
            setIcon(if (isLockedState) R.drawable.ic_lock_24dp else R.drawable.ic_lock_open_24dp)
        }
        if (playlist.playlistEntity.isFavorites(requireContext())) {
            menu.removeItem(R.id.action_delete_playlist)
        }
    }

    override fun selectDetailMenuItem(item: MenuItem): Boolean = onMenuItemSelected(item)

    private fun showPlaylistOverflowMenu() {
        showDetailOverflowMenu(
            menuRes = detailMenuRes,
            onPrepareMenu = { host, menu -> host.prepareDetailMenu(menu) },
            onMenuItemSelected = { host, item -> host.selectDetailMenuItem(item) }
        )
    }

    private fun showPlaylistSongMenu(songs: List<Song>, index: Int, song: Song) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_item_playlist_song,
            onPrepareMenu = { _, menu ->
                menu.findItem(R.id.action_play)?.isVisible = !SongClickBehavior.PlayWholeList.isAbleToPlay
            },
            onMenuItemSelected = { host, item ->
                when (item.itemId) {
                    R.id.action_play -> {
                        host.playerViewModel.openSongs(
                            position = index,
                            songs = songs,
                            behavior = SongClickBehavior.PlayOnlyThisSong,
                            sourceScreen = host.requireActivity().getCurrentScreenId()
                        )
                        true
                    }

                    R.id.action_remove_from_playlist -> {
                        RemoveFromPlaylistDialog.create(
                            song.toSongEntity(playlist.playlistEntity.playListId)
                        ).show(host.childFragmentManager, "REMOVE_FROM_PLAYLIST")
                        true
                    }

                    else -> song.onSongMenu(host, item, false)
                }
            }
        )
    }

    private fun showPlaylistSongsSelectionMenu(
        selectedSongs: List<Song>,
        onHandled: () -> Unit
    ) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_playlist_songs_selection,
            onPrepareMenu = { _, menu ->
                menu.findItem(R.id.action_multi_select_adapter_check_all)?.isVisible = false
            },
            onMenuItemSelected = { host, item ->
                val handled = when (item.itemId) {
                    R.id.action_remove_from_playlist -> {
                        RemoveFromPlaylistDialog.create(
                            selectedSongs.toSongsEntity(playlist.playlistEntity)
                        ).show(host.childFragmentManager, "REMOVE_FROM_PLAYLIST")
                        true
                    }

                    else -> selectedSongs.onSongsMenu(host, item)
                }
                onHandled()
                handled
            }
        )
    }

    private fun goToSearch() {
        findNavController().navigate(
            R.id.nav_search,
            searchArgs(playlist.playlistEntity.searchFilter(requireContext()))
        )
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return when (menuItem.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            R.id.action_search -> {
                goToSearch()
                true
            }

            R.id.action_lock -> {
                togglePlaylistLock()
                true
            }

            else -> playlist.onPlaylistMenu(this, menuItem)
        }
    }

    companion object {
        const val TAG = "PlaylistDetail"
    }
}
