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

package com.ttop.audiodeck.ui.screen.library.songs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_SONG_IMAGE
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.getCurrentScreenId
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.songDurationStr
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsLibraryTabFragment
import com.ttop.audiodeck.ui.component.compose.LibraryMediaItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.screen.library.albums.AlbumLayoutMode
import com.ttop.audiodeck.ui.screen.library.albums.AlbumLayoutResolver
import com.ttop.audiodeck.ui.screen.library.albums.LibraryLayoutSwitcherBar
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class SongListFragment : AbsLibraryTabFragment() {

    override val emptyMessageRes: Int = R.string.no_songs_label
    override val showGridSizeOption: Boolean = false
    override val maxGridSize: Int
        get() = if (resources.isTablet) MAX_TABLET_GRID_SIZE else super.maxGridSize
    override val gridSizePrefKey: String = GRID_SIZE
    override val gridSizeFoldablePrefKey: String = GRID_SIZE_FOLDABLE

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

                    val songsState by libraryViewModel.getSongs().observeAsState()
                    val currentSong by playerViewModel.currentSongFlow.collectAsState()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = songsState != null
                    val songs = songsState.orEmpty()
                    val currentSortVersion = sortVersion

                    var songLayoutMode by remember {
                        mutableStateOf(AlbumLayoutMode.fromKey(Preferences.songLayoutMode))
                    }
                    val layoutSpec = remember(songLayoutMode, isTablet, isLandscape) {
                        AlbumLayoutResolver.resolve(
                            mode = songLayoutMode,
                            isTablet = isTablet,
                            isMasterDetailActive = false,
                            isLandscape = isLandscape
                        )
                    }
                    val gridColumns = layoutSpec.columns
                    val itemStyle = layoutSpec.itemStyle

                    val sortKey = remember(currentSortVersion) { SongSortMode.AllSongs.selectedKey }
                    val sectionLabels = remember(songs, sortKey, sortPrefsVersion) {
                        songs.map { song ->
                            when (sortKey) {
                                SortKey.Album -> song.albumName.asSectionName(SongSortMode.AllSongs)
                                SortKey.Artist -> song.displayArtistName().asSectionName(SongSortMode.AllSongs)
                                SortKey.Name -> song.title.asSectionName(SongSortMode.AllSongs)
                                SortKey.Year -> ""
                                SortKey.FileName -> song.fileName.asSectionName(SongSortMode.AllSongs)
                                else -> song.title.asSectionName(SongSortMode.AllSongs)
                            }
                        }
                    }

                    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
                    LaunchedEffect(clearSelectionTrigger) {
                        if (clearSelectionTrigger > 0) selectedIds = emptySet()
                    }
                    LaunchedEffect(songs) {
                        if (selectedIds.isNotEmpty()) {
                            val valid = songs.mapTo(HashSet(songs.size)) { it.id }
                            selectedIds = selectedIds.intersect(valid)
                        }
                    }

                    val inSelectionMode = selectedIds.isNotEmpty()
                    val selectedSongs = remember(songs, selectedIds) {
                        if (selectedIds.isEmpty()) emptyList() else songs.filter { it.id in selectedIds }
                    }
                    val selectionTitle = when (selectedSongs.size) {
                        0 -> ""
                        1 -> selectedSongs.first().title
                        else -> stringResource(R.string.x_selected, selectedSongs.size)
                    }

                    LibraryTabScaffold(
                        hasObservedData = hasObserved,
                        itemCount = songs.size,
                        sectionLabels = sectionLabels,
                        isYearIndexBar = false,
                        gridColumns = gridColumns,
                        itemStyle = itemStyle,
                        emptyMessage = stringResource(emptyMessageRes),
                        isTablet = isTablet,
                        isMasterDetailActive = false,
                        masterDetailEmptyText = "",
                        selectedDetailKey = null,
                        hasQueue = queue.isNotEmpty(),
                        navRailExpanded = navRailExpandedState,
                        selectedCount = selectedSongs.size,
                        selectionTitle = selectionTitle,
                        allSelected = songs.isNotEmpty() && selectedIds.size == songs.size,
                        scrollToTopTrigger = scrollToTopTrigger,
                        onClearSelection = { selectedIds = emptySet() },
                        onToggleSelectAll = {
                            selectedIds = if (selectedIds.size == songs.size) {
                                emptySet()
                            } else {
                                songs.mapTo(LinkedHashSet(songs.size)) { it.id }
                            }
                        },
                        onSelectionMenuClick = {
                            showHostSelectionMenu(
                                menuRes = R.menu.menu_media_selection,
                                onMenuItemSelected = { host, item ->
                                    selectedSongs.onSongsMenu(host, item)
                                }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = {},
                        headerContent = if (hasObserved && songs.isNotEmpty()) {
                            {
                                LibraryLayoutSwitcherBar(
                                    countText = stringResource(R.string.song_layout_count, songs.size),
                                    selectedMode = songLayoutMode,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onModeSelected = { nextMode ->
                                        songLayoutMode = nextMode
                                        Preferences.songLayoutMode = nextMode.storageKey
                                    }
                                )
                            }
                        } else {
                            null
                        }
                    ) {
                        itemsIndexed(
                            items = songs,
                            key = { _, song -> song.id }
                        ) { index, song ->
                            val isChecked = song.id in selectedIds
                            val isCurrentPlaying = isPlaying &&
                                song.id == currentSong.id &&
                                song.id != -1L
                            val title = if (sortKey == SortKey.FileName) song.fileName else song.title

                            LibraryMediaItem(
                                cacheKey = "song_${song.id}",
                                model = song,
                                placeholderIcon = DEFAULT_SONG_IMAGE,
                                title = title,
                                subtitle = song.displayArtistName(),
                                subtitle2 = song.songDurationStr(),
                                style = itemStyle,
                                isTablet = isTablet,
                                isChecked = isChecked,
                                isMasterSelected = false,
                                isPlayingIndicatorVisible = isCurrentPlaying,
                                showMenuButton = true,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                onClick = {
                                    if (inSelectionMode) {
                                        selectedIds = if (isChecked) {
                                            selectedIds - song.id
                                        } else {
                                            selectedIds + song.id
                                        }
                                    } else {
                                        openSong(songs, index)
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isChecked) {
                                        selectedIds - song.id
                                    } else {
                                        selectedIds + song.id
                                    }
                                },
                                onMenuClick = { showSongItemMenu(songs, index, song) }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openSong(songs: List<Song>, position: Int) {
        playerViewModel.openSongs(
            position = position,
            songs = songs,
            behavior = SongClickBehavior.PlayWholeList,
            sourceScreen = mainActivity.getCurrentScreenId()
        )
        if (!SongClickBehavior.PlayWholeList.isAbleToPlay) {
            showToast(R.string.added_title_to_playing_queue)
        }
    }

    private fun showSongItemMenu(songs: List<Song>, position: Int, song: Song) {
        showHostItemMenu(
            menuRes = R.menu.menu_item_song,
            onPrepareMenu = { _, menu ->
                menu.findItem(R.id.action_play)?.isVisible = !SongClickBehavior.PlayWholeList.isAbleToPlay
            },
            onMenuItemSelected = { host, item ->
                if (item.itemId == R.id.action_play) {
                    host.playerViewModel.openSongs(
                        position = position,
                        songs = songs,
                        behavior = SongClickBehavior.PlayOnlyThisSong,
                        sourceScreen = host.mainActivity.getCurrentScreenId()
                    )
                    true
                } else {
                    song.onSongMenu(host, item, false)
                }
            }
        )
    }

    override fun onShuffleClicked() {
        val songs = libraryViewModel.getSongs().value
        if (!songs.isNullOrEmpty()) {
            playerViewModel.openAndShuffleQueue(songs)
        }
    }

    override fun onPrepareTabMenu(menu: Menu) {
        SongSortMode.AllSongs.createMenu(menu)
    }

    override fun onTabMenuItemSelected(item: MenuItem): Boolean {
        if (SongSortMode.AllSongs.sortItemSelected(item)) {
            sortVersion++
            libraryViewModel.forceReload(ReloadType.Songs)
            return true
        }
        return false
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Songs)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Songs)
    }

    companion object {
        private const val MAX_TABLET_GRID_SIZE = 3
        private const val GRID_SIZE = "songs_grid_size"
        private const val GRID_SIZE_FOLDABLE = "songs_grid_size_foldable"
    }
}
