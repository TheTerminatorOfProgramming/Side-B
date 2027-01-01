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
import com.ttop.audiodeck.ui.component.base.MasterDetailHandoff
import com.ttop.audiodeck.ui.component.compose.LibraryMediaItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.menu.onPlaylistMenu
import com.ttop.audiodeck.ui.component.menu.onPlaylistsMenu
import com.ttop.audiodeck.ui.dialogs.playlists.CreatePlaylistDialog
import com.ttop.audiodeck.ui.dialogs.playlists.ImportPlaylistDialog
import com.ttop.audiodeck.ui.dialogs.playlists.SmartPlaylistsBottomSheet
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.screen.library.albums.AlbumLayoutMode
import com.ttop.audiodeck.ui.screen.library.albums.AlbumLayoutResolver
import com.ttop.audiodeck.ui.screen.library.albums.LibraryLayoutSwitcherBar
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class PlaylistListFragment : AbsLibraryTabFragment() {

    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_playlist
    override val tabMenuTitleRes: Int = R.string.playlists_label
    override val emptyMessageRes: Int = R.string.no_device_playlists

    private var sortVersion by mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SideBTheme {
                    val context = LocalContext.current
                    val isTablet = LocalResources.current.isTablet
                    val isLandscape = LocalResources.current.isLandscape
                    val primaryColor = Color(context.primaryColor())
                    val surfaceColor = Color(context.surfaceColor())

                    val playlistsState by libraryViewModel.getPlaylists().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = playlistsState != null
                    val playlists = playlistsState.orEmpty()
                    val currentSortVersion = sortVersion

                    var playlistLayoutMode by remember {
                        mutableStateOf(AlbumLayoutMode.fromKey(Preferences.playlistLayoutMode))
                    }

                    val masterDetailActive = isMasterDetailActive
                    val layoutSpec = remember(playlistLayoutMode, isTablet, masterDetailActive, isLandscape) {
                        AlbumLayoutResolver.resolve(
                            mode = playlistLayoutMode,
                            isTablet = isTablet,
                            isMasterDetailActive = masterDetailActive,
                            isLandscape = isLandscape
                        )
                    }
                    val gridColumns = layoutSpec.columns
                    val itemStyle = layoutSpec.itemStyle

                    LaunchedEffect(playlistsState, masterDetailActive, detailContainerVersion) {
                        if (masterDetailActive && playlistsState != null) {
                            val selectedKey = selectedDetailKeyState
                            if (selectedKey != null) {
                                val currentSelected = playlists.firstOrNull {
                                    playlistDetailKey(it) == selectedKey
                                }
                                if (currentSelected == null) {
                                    clearDetailFragment()
                                } else {
                                    showPlaylistDetail(currentSelected)
                                }
                            }
                        }
                    }

                    val sectionLabels = remember(playlists, currentSortVersion, sortPrefsVersion) {
                        playlists.map {
                            it.playlistEntity.playlistName.asSectionName(PlaylistSortMode.AllPlaylists)
                        }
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
                            showHostSelectionMenu(
                                menuRes = R.menu.menu_playlists_selection,
                                onMenuItemSelected = { host, item ->
                                    selectedPlaylists.onPlaylistsMenu(host, item)
                                }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) },
                        headerContent = if (hasObserved && playlists.isNotEmpty()) {
                            {
                                LibraryLayoutSwitcherBar(
                                    countText = stringResource(R.string.playlist_layout_count, playlists.size),
                                    selectedMode = playlistLayoutMode,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onModeSelected = { nextMode ->
                                        playlistLayoutMode = nextMode
                                        Preferences.playlistLayoutMode = nextMode.storageKey
                                    }
                                )
                            }
                        } else {
                            null
                        }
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
                                    showHostItemMenu(
                                        menuRes = R.menu.menu_item_playlist,
                                        onMenuItemSelected = { host, item ->
                                            playlist.onPlaylistMenu(host, item)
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

    override fun resolveDetailKeyFromHandoff(handoff: MasterDetailHandoff): String? {
        if (handoff.detailDestinationId != R.id.nav_playlist_detail) return null
        val playlistId = PlaylistDetailFragmentArgs.fromBundle(handoff.arguments).playlistId
        return "playlist_$playlistId"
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
}
