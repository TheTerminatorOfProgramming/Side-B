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
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_PLAYLIST_IMAGE
import com.ttop.audiodeck.core.model.GridViewType
import com.ttop.audiodeck.core.sort.PlaylistSortMode
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.navigation.playlistDetailArgs
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.base.AbsLibraryTabFragment
import com.ttop.audiodeck.ui.component.compose.LibraryMediaItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.compose.resolveLibraryItemStyle
import com.ttop.audiodeck.ui.component.compose.resolveMaxGridSize
import com.ttop.audiodeck.ui.component.menu.onPlaylistMenu
import com.ttop.audiodeck.ui.component.menu.onPlaylistsMenu
import com.ttop.audiodeck.ui.dialogs.playlists.CreatePlaylistDialog
import com.ttop.audiodeck.ui.dialogs.playlists.ImportPlaylistDialog
import com.ttop.audiodeck.ui.dialogs.playlists.SmartPlaylistsBottomSheet
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

/**
 * @author Christians M. A. (mardous)
 */
class PlaylistListFragment : AbsLibraryTabFragment() {

    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_playlist
    override val masterDetailGridSizeKey: String = "playlists_grid_size_master_detail"
    override val emptyMessageRes: Int = R.string.no_device_playlists
    override val showViewTypeOption: Boolean = false
    override val gridSizePrefKey: String = GRID_SIZE
    override val gridSizeFoldablePrefKey: String = GRID_SIZE_FOLDABLE

    override val maxGridSize: Int
        get() = resolveMaxGridSize(
            isMasterDetailActive = isMasterDetailActive,
            isLandscape = resources.isLandscape,
            defaultMaxColumns = resources.getInteger(R.integer.max_playlist_columns)
        )

    private var sortVersion by mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    val context = LocalContext.current
                    val isTablet = LocalResources.current.isTablet
                    val primaryColor = Color(context.primaryColor())
                    val surfaceColor = Color(context.surfaceColor())

                    val playlistsState by libraryViewModel.getPlaylists().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = playlistsState != null
                    val playlists = playlistsState.orEmpty()
                    val currentSortVersion = sortVersion

                    val masterDetailActive = isMasterDetailActive
                    val gridColumns = currentGridSize
                    val itemStyle = resolveLibraryItemStyle(
                        isGridMode = isGridMode,
                        viewType = GridViewType.Normal,
                        isPlaylistGrid = true
                    )

                    LaunchedEffect(playlistsState, masterDetailActive) {
                        if (masterDetailActive && playlistsState != null) {
                            if (playlists.isEmpty()) {
                                clearDetailFragment()
                            } else {
                                val currentSelected = playlists.firstOrNull {
                                    playlistDetailKey(it) == selectedDetailKeyState
                                }
                                if (currentSelected == null) {
                                    showPlaylistDetail(playlists.first())
                                }
                            }
                        }
                    }

                    val sectionLabels = remember(playlists, currentSortVersion) {
                        playlists.map { it.playlistEntity.playlistName.asSectionName() }
                    }

                    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
                    LaunchedEffect(clearSelectionTrigger) {
                        if (clearSelectionTrigger > 0) selectedIds = emptySet()
                    }
                    LaunchedEffect(playlists) {
                        if (selectedIds.isNotEmpty()) {
                            val valid = playlists.mapTo(HashSet(playlists.size)) {
                                it.playlistEntity.playListId
                            }
                            selectedIds = selectedIds.intersect(valid)
                        }
                    }

                    val inSelectionMode = selectedIds.isNotEmpty()
                    val selectedPlaylists = remember(playlists, selectedIds) {
                        if (selectedIds.isEmpty()) emptyList()
                        else playlists.filter { it.playlistEntity.playListId in selectedIds }
                    }
                    val selectionTitle = when (selectedPlaylists.size) {
                        0 -> ""
                        1 -> selectedPlaylists.first().playlistEntity.playlistName
                        else -> stringResource(R.string.x_selected, selectedPlaylists.size)
                    }

                    LibraryTabScaffold(
                        hasObservedData = hasObserved,
                        itemCount = playlists.size,
                        sectionLabels = sectionLabels,
                        isYearIndexBar = false,
                        gridColumns = gridColumns,
                        itemStyle = itemStyle,
                        emptyMessage = stringResource(emptyMessageRes),
                        isTablet = isTablet,
                        isMasterDetailActive = masterDetailActive,
                        masterDetailEmptyText = stringResource(masterDetailEmptyTextRes),
                        selectedDetailKey = selectedDetailKeyState,
                        hasQueue = queue.isNotEmpty(),
                        navRailExpanded = navRailExpandedState,
                        selectedCount = selectedPlaylists.size,
                        selectionTitle = selectionTitle,
                        allSelected = playlists.isNotEmpty() && selectedIds.size == playlists.size,
                        scrollToTopTrigger = scrollToTopTrigger,
                        onClearSelection = { selectedIds = emptySet() },
                        onToggleSelectAll = {
                            selectedIds = if (selectedIds.size == playlists.size) {
                                emptySet()
                            } else {
                                playlists.mapTo(LinkedHashSet(playlists.size)) {
                                    it.playlistEntity.playListId
                                }
                            }
                        },
                        onSelectionMenuClick = {
                            showSelectionMenu(
                                menuRes = R.menu.menu_playlists_selection,
                                onMenuItemSelected = { item ->
                                    selectedPlaylists.onPlaylistsMenu(this@PlaylistListFragment, item)
                                },
                                onHandled = { selectedIds = emptySet() }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) }
                    ) {
                        items(
                            items = playlists,
                            key = { playlist -> playlist.playlistEntity.playListId }
                        ) { playlist ->
                            val id = playlist.playlistEntity.playListId
                            val isChecked = id in selectedIds
                            val isMasterSelected = masterDetailActive &&
                                selectedDetailKeyState == playlistDetailKey(playlist)

                            LibraryMediaItem(
                                cacheKey = "playlist_$id",
                                model = playlist,
                                placeholderIcon = DEFAULT_PLAYLIST_IMAGE,
                                title = playlist.playlistEntity.playlistName,
                                subtitle = playlist.songCount.asNumberOfSongs(context),
                                style = itemStyle,
                                isTablet = isTablet,
                                isChecked = isChecked,
                                isMasterSelected = isMasterSelected,
                                highlightSelectedItem = highlightSelectedItemState,
                                showMenuButton = true,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                onClick = {
                                    if (inSelectionMode) {
                                        selectedIds = if (isChecked) {
                                            selectedIds - id
                                        } else {
                                            selectedIds + id
                                        }
                                    } else {
                                        openPlaylist(playlist)
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isChecked) {
                                        selectedIds - id
                                    } else {
                                        selectedIds + id
                                    }
                                },
                                onMenuClick = {
                                    showItemMenu(
                                        menuRes = R.menu.menu_item_playlist,
                                        onMenuItemSelected = { item ->
                                            playlist.onPlaylistMenu(this@PlaylistListFragment, item)
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun playlistDetailKey(playlist: PlaylistWithSongs) =
        "playlist_${playlist.playlistEntity.playListId}"

    private fun showPlaylistDetail(playlist: PlaylistWithSongs) {
        val detailFragment = PlaylistDetailFragment().apply {
            arguments = playlistDetailArgs(playlist.playlistEntity.playListId)
        }
        showDetailFragment(detailFragment, playlistDetailKey(playlist))
    }

    private fun openPlaylist(playlist: PlaylistWithSongs) {
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showPlaylistDetail(playlist)
            return
        }
        findNavController().navigate(
            R.id.nav_playlist_detail,
            playlistDetailArgs(playlist.playlistEntity.playListId)
        )
    }

    override fun onPrepareTabMenu(menu: Menu) {
        menu.removeItem(R.id.action_view_type)
        menu.add(0, R.id.action_smart_playlists, 0, R.string.smart_playlists_title)
        menu.add(0, R.id.action_new_playlist, 0, R.string.new_playlist_title)
        menu.add(0, R.id.action_import_playlist, 0, R.string.action_import_playlist)
        PlaylistSortMode.AllPlaylists.createMenu(menu)
    }

    override fun onTabMenuItemSelected(item: MenuItem): Boolean {
        if (PlaylistSortMode.AllPlaylists.sortItemSelected(item)) {
            sortVersion++
            libraryViewModel.forceReload(ReloadType.Playlists)
            return true
        }
        return when (item.itemId) {
            R.id.action_smart_playlists -> {
                SmartPlaylistsBottomSheet().show(childFragmentManager, "SMART_PLAYLISTS")
                true
            }
            R.id.action_new_playlist -> {
                CreatePlaylistDialog().show(childFragmentManager, "NEW_PLAYLIST")
                true
            }
            R.id.action_import_playlist -> {
                ImportPlaylistDialog().show(childFragmentManager, "IMPORT_PLAYLIST")
                true
            }
            else -> false
        }
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    override fun onFavoriteContentChanged() {
        super.onFavoriteContentChanged()
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    companion object {
        private const val GRID_SIZE = "playlists_grid_size"
        private const val GRID_SIZE_FOLDABLE = "playlists_grid_size_foldable"
    }
}
