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

package com.ttop.audiodeck.ui.screen.library.albums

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
import com.ttop.audiodeck.coil.DEFAULT_ALBUM_IMAGE
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.core.sort.AlbumSortMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsLibraryTabFragment
import com.ttop.audiodeck.ui.component.base.MasterDetailHandoff
import com.ttop.audiodeck.ui.component.compose.LibraryMediaItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.menu.onAlbumMenu
import com.ttop.audiodeck.ui.component.menu.onAlbumsMenu
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences

class AlbumListFragment : AbsLibraryTabFragment() {

    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_album
    override val tabMenuTitleRes: Int = R.string.albums_label
    override val emptyMessageRes: Int = R.string.no_albums_label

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

                    val albumsState by libraryViewModel.getAlbums().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = albumsState != null
                    val albums = albumsState.orEmpty()
                    val currentSortVersion = sortVersion

                    var albumLayoutMode by remember {
                        mutableStateOf(AlbumLayoutMode.fromKey(Preferences.albumLayoutMode))
                    }

                    val masterDetailActive = isMasterDetailActive
                    val layoutSpec = remember(albumLayoutMode, isTablet, masterDetailActive, isLandscape) {
                        AlbumLayoutResolver.resolve(
                            mode = albumLayoutMode,
                            isTablet = isTablet,
                            isMasterDetailActive = masterDetailActive,
                            isLandscape = isLandscape
                        )
                    }
                    val gridColumns = layoutSpec.columns
                    val itemStyle = layoutSpec.itemStyle

                    LaunchedEffect(albumsState, masterDetailActive, detailContainerVersion) {
                        if (masterDetailActive && albumsState != null) {
                            val selectedKey = selectedDetailKeyState
                            if (selectedKey != null) {
                                val currentSelected = albums.firstOrNull {
                                    albumDetailKey(it) == selectedKey
                                }
                                if (currentSelected == null) {
                                    clearDetailFragment()
                                } else {
                                    showAlbumDetail(currentSelected)
                                }
                            }
                        }
                    }

                    val sortKey = remember(currentSortVersion) { AlbumSortMode.AllAlbums.selectedKey }
                    val sectionLabels = remember(albums, sortKey, sortPrefsVersion) {
                        albums.map { album ->
                            when (sortKey) {
                                SortKey.Artist -> album.displayArtistName().asSectionName(AlbumSortMode.AllAlbums)
                                else -> album.name.asSectionName(AlbumSortMode.AllAlbums)
                            }
                        }
                    }

                    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
                    LaunchedEffect(clearSelectionTrigger) {
                        if (clearSelectionTrigger > 0) selectedIds = emptySet()
                    }
                    LaunchedEffect(albums) {
                        if (selectedIds.isNotEmpty()) {
                            val valid = albums.mapTo(HashSet(albums.size)) { it.id }
                            selectedIds = selectedIds.intersect(valid)
                        }
                    }

                    val inSelectionMode = selectedIds.isNotEmpty()
                    val selectedAlbums = remember(albums, selectedIds) {
                        if (selectedIds.isEmpty()) emptyList() else albums.filter { it.id in selectedIds }
                    }
                    val selectionTitle = when (selectedAlbums.size) {
                        0 -> ""
                        1 -> selectedAlbums.first().name
                        else -> stringResource(R.string.x_selected, selectedAlbums.size)
                    }

                    LibraryTabScaffold(
                        hasObservedData = hasObserved,
                        itemCount = albums.size,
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
                        selectedCount = selectedAlbums.size,
                        selectionTitle = selectionTitle,
                        allSelected = albums.isNotEmpty() && selectedIds.size == albums.size,
                        scrollToTopTrigger = scrollToTopTrigger,
                        onClearSelection = { selectedIds = emptySet() },
                        onToggleSelectAll = {
                            selectedIds = if (selectedIds.size == albums.size) {
                                emptySet()
                            } else {
                                albums.mapTo(LinkedHashSet(albums.size)) { it.id }
                            }
                        },
                        onSelectionMenuClick = {
                            showHostSelectionMenu(
                                menuRes = R.menu.menu_media_selection,
                                onMenuItemSelected = { host, item ->
                                    selectedAlbums.onAlbumsMenu(host, item)
                                }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) },
                        headerContent = if (hasObserved && albums.isNotEmpty()) {
                            {
                                AlbumLayoutSwitcherBar(
                                    albumCount = albums.size,
                                    selectedMode = albumLayoutMode,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onModeSelected = { nextMode ->
                                        albumLayoutMode = nextMode
                                        Preferences.albumLayoutMode = nextMode.storageKey
                                    }
                                )
                            }
                        } else {
                            null
                        }
                    ) {
                        items(
                            items = albums,
                            key = { album -> album.id }
                        ) { album ->
                            val isChecked = album.id in selectedIds
                            val isMasterSelected = masterDetailActive &&
                                selectedDetailKeyState == albumDetailKey(album)

                            LibraryMediaItem(
                                cacheKey = "album_${album.id}",
                                model = album,
                                placeholderIcon = DEFAULT_ALBUM_IMAGE,
                                title = album.name,
                                subtitle = album.displayArtistName(),
                                subtitle2 = album.songCountStr(context),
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
                                            selectedIds - album.id
                                        } else {
                                            selectedIds + album.id
                                        }
                                    } else {
                                        openAlbum(album)
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isChecked) {
                                        selectedIds - album.id
                                    } else {
                                        selectedIds + album.id
                                    }
                                },
                                onMenuClick = {
                                    showHostItemMenu(
                                        menuRes = R.menu.menu_item_album,
                                        onMenuItemSelected = { host, item ->
                                            album.onAlbumMenu(host, item)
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
        if (handoff.detailDestinationId != R.id.nav_album_detail) return null
        val albumId = AlbumDetailFragmentArgs.fromBundle(handoff.arguments).albumId
        return "album_$albumId"
    }

    private fun albumDetailKey(album: Album) = "album_${album.id}"

    private fun showAlbumDetail(album: Album) {
        val detailFragment = AlbumDetailFragment().apply {
            arguments = albumDetailArgs(album.id)
        }
        showDetailFragment(detailFragment, albumDetailKey(album))
    }

    fun openAlbum(album: Album) {
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showAlbumDetail(album)
            return
        }
        findNavController().navigate(R.id.nav_album_detail, albumDetailArgs(album.id))
    }

    override fun onShuffleClicked() {
        val albums = libraryViewModel.getAlbums().value ?: return
        playerViewModel.openShuffle(
            providers = albums,
            mode = Preferences.albumShuffleMode,
            sortMode = SongSortMode.Dynamic(SortKey.Track)
        ).observe(viewLifecycleOwner) { success ->
            if (success) {
                showToast(R.string.albums_shuffle)
            }
        }
    }

    override fun onPrepareTabMenu(menu: Menu) {
        AlbumSortMode.AllAlbums.createMenu(menu)
    }

    override fun onTabMenuItemSelected(item: MenuItem): Boolean {
        if (AlbumSortMode.AllAlbums.sortItemSelected(item)) {
            sortVersion++
            libraryViewModel.forceReload(ReloadType.Albums)
            return true
        }
        return false
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Albums)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Albums)
    }
}
