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

package com.ttop.audiodeck.ui.screen.library.artists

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
import com.ttop.audiodeck.coil.DEFAULT_ARTIST_IMAGE
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.core.sort.ArtistSortMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.albumCountStr
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsLibraryTabFragment
import com.ttop.audiodeck.ui.component.base.clearMasterDetailHandoff
import com.ttop.audiodeck.ui.component.base.matchArtistForDetailArgs
import com.ttop.audiodeck.ui.component.base.peekMasterDetailHandoff
import com.ttop.audiodeck.ui.component.compose.LibraryMediaItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.menu.onArtistMenu
import com.ttop.audiodeck.ui.component.menu.onArtistsMenu
import com.ttop.audiodeck.ui.dialogs.library.ArtistSeparatorsDialog
import com.ttop.audiodeck.ui.dialogs.library.ArtistSplitExceptionsDialog
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.screen.library.albums.AlbumLayoutMode
import com.ttop.audiodeck.ui.screen.library.albums.AlbumLayoutResolver
import com.ttop.audiodeck.ui.screen.library.albums.LibraryLayoutSwitcherBar
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences

class ArtistListFragment : AbsLibraryTabFragment() {

    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_artist
    override val tabMenuTitleRes: Int = R.string.artists_label
    override val emptyMessageRes: Int = R.string.no_artists_label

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

                    val artistsState by libraryViewModel.getArtists().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = artistsState != null
                    val artists = artistsState.orEmpty()
                    val currentSortVersion = sortVersion

                    var artistLayoutMode by remember {
                        mutableStateOf(AlbumLayoutMode.fromKey(Preferences.artistLayoutMode))
                    }

                    val masterDetailActive = isMasterDetailActive
                    val layoutSpec = remember(artistLayoutMode, isTablet, masterDetailActive, isLandscape) {
                        AlbumLayoutResolver.resolve(
                            mode = artistLayoutMode,
                            isTablet = isTablet,
                            isMasterDetailActive = masterDetailActive,
                            isLandscape = isLandscape
                        )
                    }
                    val gridColumns = layoutSpec.columns
                    val itemStyle = layoutSpec.itemStyle

                    LaunchedEffect(artistsState, masterDetailActive, detailContainerVersion) {
                        if (masterDetailActive && artistsState != null) {
                            val handoff = peekMasterDetailHandoff(R.id.nav_artist_detail)
                            if (handoff != null) {
                                val args = ArtistDetailFragmentArgs.fromBundle(handoff.arguments)
                                val matched = matchArtistForDetailArgs(
                                    artists = artists,
                                    artistId = args.artistId,
                                    artistName = args.artistName
                                )
                                clearMasterDetailHandoff()
                                if (matched != null) {
                                    showArtistDetail(matched)
                                }
                                return@LaunchedEffect
                            }
                            val selectedKey = selectedDetailKeyState
                            if (selectedKey != null) {
                                val currentSelected = artists.firstOrNull {
                                    artistDetailKey(it) == selectedKey
                                }
                                if (currentSelected == null) {
                                    clearDetailFragment()
                                } else {
                                    showArtistDetail(currentSelected)
                                }
                            }
                        }
                    }

                    val sectionLabels = remember(artists, currentSortVersion, sortPrefsVersion) {
                        artists.map { artist ->
                            artist.displayName().asSectionName(ArtistSortMode.AllArtists)
                        }
                    }

                    var selectedKeys by remember { mutableStateOf(emptySet<String>()) }
                    LaunchedEffect(clearSelectionTrigger) {
                        if (clearSelectionTrigger > 0) selectedKeys = emptySet()
                    }
                    LaunchedEffect(artists) {
                        if (selectedKeys.isNotEmpty()) {
                            val valid = artists.mapTo(HashSet(artists.size)) { artistDetailKey(it) }
                            selectedKeys = selectedKeys.intersect(valid)
                        }
                    }

                    val inSelectionMode = selectedKeys.isNotEmpty()
                    val selectedArtists = remember(artists, selectedKeys) {
                        if (selectedKeys.isEmpty()) emptyList()
                        else artists.filter { artistDetailKey(it) in selectedKeys }
                    }
                    val selectionTitle = when (selectedArtists.size) {
                        0 -> ""
                        1 -> selectedArtists.first().displayName()
                        else -> stringResource(R.string.x_selected, selectedArtists.size)
                    }

                    LibraryTabScaffold(
                        hasObservedData = hasObserved,
                        itemCount = artists.size,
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
                        selectedCount = selectedArtists.size,
                        selectionTitle = selectionTitle,
                        allSelected = artists.isNotEmpty() && selectedKeys.size == artists.size,
                        scrollToTopTrigger = scrollToTopTrigger,
                        onClearSelection = { selectedKeys = emptySet() },
                        onToggleSelectAll = {
                            selectedKeys = if (selectedKeys.size == artists.size) {
                                emptySet()
                            } else {
                                artists.mapTo(LinkedHashSet(artists.size)) { artistDetailKey(it) }
                            }
                        },
                        onSelectionMenuClick = {
                            showHostSelectionMenu(
                                menuRes = R.menu.menu_media_selection,
                                onMenuItemSelected = { host, item ->
                                    selectedArtists.onArtistsMenu(host, item)
                                }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) },
                        headerContent = if (hasObserved && artists.isNotEmpty()) {
                            {
                                LibraryLayoutSwitcherBar(
                                    countText = stringResource(R.string.artist_layout_count, artists.size),
                                    selectedMode = artistLayoutMode,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onModeSelected = { nextMode ->
                                        artistLayoutMode = nextMode
                                        Preferences.artistLayoutMode = nextMode.storageKey
                                    }
                                )
                            }
                        } else {
                            null
                        }
                    ) {
                        items(
                            items = artists,
                            key = { artist -> artistDetailKey(artist) }
                        ) { artist ->
                            val key = artistDetailKey(artist)
                            val isChecked = key in selectedKeys
                            val isMasterSelected = masterDetailActive && selectedDetailKeyState == key

                            LibraryMediaItem(
                                cacheKey = key,
                                model = artist,
                                placeholderIcon = DEFAULT_ARTIST_IMAGE,
                                title = artist.displayName(),
                                subtitle = artist.albumCountStr(context),
                                subtitle2 = artist.songCountStr(context),
                                style = itemStyle,
                                isTablet = isTablet,
                                isChecked = isChecked,
                                isMasterSelected = isMasterSelected,
                                showMenuButton = true,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                onClick = {
                                    if (inSelectionMode) {
                                        selectedKeys = if (isChecked) {
                                            selectedKeys - key
                                        } else {
                                            selectedKeys + key
                                        }
                                    } else {
                                        openArtist(artist)
                                    }
                                },
                                onLongClick = {
                                    selectedKeys = if (isChecked) {
                                        selectedKeys - key
                                    } else {
                                        selectedKeys + key
                                    }
                                },
                                onMenuClick = {
                                    showHostItemMenu(
                                        menuRes = R.menu.menu_item_artist,
                                        onMenuItemSelected = { host, item ->
                                            artist.onArtistMenu(host, item)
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

    private fun artistDetailKey(artist: Artist) = "artist_${artist.id}_${artist.name}"

    private fun showArtistDetail(artist: Artist) {
        val detailFragment = ArtistDetailFragment().apply {
            arguments = artistDetailArgs(artist)
        }
        showDetailFragment(detailFragment, artistDetailKey(artist))
    }

    fun openArtist(artist: Artist) {
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showArtistDetail(artist)
            return
        }
        findNavController().navigate(R.id.nav_artist_detail, artistDetailArgs(artist))
    }

    override fun onShuffleClicked() {
        val artists = libraryViewModel.getArtists().value ?: return
        playerViewModel.openShuffle(
            providers = artists,
            mode = Preferences.artistShuffleMode,
            sortMode = SongSortMode.Dynamic(SortKey.Name)
        ).observe(viewLifecycleOwner) { success ->
            if (success) {
                showToast(R.string.artists_shuffle)
            }
        }
    }

    override fun onPrepareTabMenu(menu: Menu) {
        ArtistSortMode.AllArtists.createMenu(menu)
        menu.add(0, R.id.action_album_artist, 0, R.string.show_album_artists).apply {
            isCheckable = true
            isChecked = Preferences.onlyAlbumArtists
            setIcon(R.drawable.ic_artist_24dp)
        }
        menu.addSubMenu(0, R.id.action_split_artists_menu, 0, R.string.split_multi_artists_title).apply {
            item.setIcon(R.drawable.ic_arrow_forward_24dp)
            add(0, R.id.action_split_multi_artists, 0, R.string.split_multi_artists_title).apply {
                isCheckable = true
                isChecked = Preferences.splitMultiArtists
                setIcon(R.drawable.ic_artist_24dp)
            }
            add(0, R.id.action_artist_separators, 1, R.string.artist_separators_title).apply {
                isEnabled = Preferences.splitMultiArtists
                setIcon(R.drawable.ic_edit_note_24dp)
            }
            add(0, R.id.action_artist_split_whitelist, 2, R.string.artist_whitelist_title).apply {
                isEnabled = Preferences.splitMultiArtists
                setIcon(R.drawable.ic_edit_24dp)
            }
        }
    }

    override fun onTabMenuItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_album_artist) {
            item.isChecked = !item.isChecked
            Preferences.onlyAlbumArtists = item.isChecked
            libraryViewModel.forceReload(ReloadType.Artists)
            return true
        }
        if (item.itemId == R.id.action_split_multi_artists) {
            item.isChecked = !item.isChecked
            Preferences.splitMultiArtists = item.isChecked
            libraryViewModel.forceReload(ReloadType.Artists)
            return true
        }
        if (item.itemId == R.id.action_artist_separators) {
            ArtistSeparatorsDialog().show(childFragmentManager, "ARTIST_SEPARATORS")
            return true
        }
        if (item.itemId == R.id.action_artist_split_whitelist) {
            ArtistSplitExceptionsDialog().show(childFragmentManager, "ARTIST_SPLIT_EXCEPTIONS")
            return true
        }
        if (ArtistSortMode.AllArtists.sortItemSelected(item)) {
            sortVersion++
            libraryViewModel.forceReload(ReloadType.Artists)
            return true
        }
        return false
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Artists)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Artists)
    }
}
