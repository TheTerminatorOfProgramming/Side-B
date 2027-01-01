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

package com.ttop.audiodeck.ui.screen.library.genres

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
import com.ttop.audiodeck.coil.DEFAULT_GENRE_IMAGE
import com.ttop.audiodeck.core.sort.GenreSortMode
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.navigation.genreDetailArgs
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.base.AbsLibraryTabFragment
import com.ttop.audiodeck.ui.component.base.MasterDetailHandoff
import com.ttop.audiodeck.ui.component.compose.LibraryMediaItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.screen.library.albums.AlbumLayoutMode
import com.ttop.audiodeck.ui.screen.library.albums.AlbumLayoutResolver
import com.ttop.audiodeck.ui.screen.library.albums.LibraryLayoutSwitcherBar
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences

class GenresListFragment : AbsLibraryTabFragment() {

    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_genre
    override val tabMenuTitleRes: Int = R.string.genres_label
    override val emptyMessageRes: Int = R.string.no_genres_label
    override val showGridSizeOption: Boolean = false
    override val gridSizePrefKey: String = GRID_SIZE
    override val gridSizeFoldablePrefKey: String = GRID_SIZE_FOLDABLE
    override val masterDetailGridSizeKey: String = MASTER_DETAIL_GRID_SIZE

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

                    val genresState by libraryViewModel.getGenres().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = genresState != null
                    val genres = genresState.orEmpty()
                    val currentSortVersion = sortVersion

                    var genreLayoutMode by remember {
                        mutableStateOf(AlbumLayoutMode.fromKey(Preferences.genreLayoutMode))
                    }

                    val masterDetailActive = isMasterDetailActive
                    val layoutSpec = remember(genreLayoutMode, isTablet, masterDetailActive, isLandscape) {
                        AlbumLayoutResolver.resolve(
                            mode = genreLayoutMode,
                            isTablet = isTablet,
                            isMasterDetailActive = masterDetailActive,
                            isLandscape = isLandscape
                        )
                    }
                    val gridColumns = layoutSpec.columns
                    val itemStyle = layoutSpec.itemStyle

                    LaunchedEffect(genresState, masterDetailActive, detailContainerVersion) {
                        if (masterDetailActive && genresState != null) {
                            val selectedKey = selectedDetailKeyState
                            if (selectedKey != null) {
                                val currentSelected = genres.firstOrNull {
                                    genreDetailKey(it) == selectedKey
                                }
                                if (currentSelected == null) {
                                    clearDetailFragment()
                                } else {
                                    showGenreDetail(currentSelected)
                                }
                            }
                        }
                    }

                    val sectionLabels = remember(genres, currentSortVersion, sortPrefsVersion) {
                        genres.map { genre ->
                            if (genre.id != -1L) genre.name.asSectionName(GenreSortMode.AllGenres) else ""
                        }
                    }

                    var selectedGenreIds by remember { mutableStateOf(emptySet<Long>()) }
                    LaunchedEffect(clearSelectionTrigger) {
                        if (clearSelectionTrigger > 0) selectedGenreIds = emptySet()
                    }
                    LaunchedEffect(genres) {
                        if (selectedGenreIds.isNotEmpty()) {
                            val valid = genres.mapTo(HashSet(genres.size)) { it.id }
                            selectedGenreIds = selectedGenreIds.intersect(valid)
                        }
                    }

                    val inSelectionMode = selectedGenreIds.isNotEmpty()
                    val selectedGenres = remember(genres, selectedGenreIds) {
                        if (selectedGenreIds.isEmpty()) emptyList()
                        else genres.filter { it.id in selectedGenreIds }
                    }
                    val selectionTitle = when (selectedGenres.size) {
                        0 -> ""
                        1 -> selectedGenres.first().name
                        else -> stringResource(R.string.x_selected, selectedGenres.size)
                    }

                    LibraryTabScaffold(
                        hasObservedData = hasObserved,
                        itemCount = genres.size,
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
                        selectedCount = selectedGenres.size,
                        selectionTitle = selectionTitle,
                        allSelected = genres.isNotEmpty() && selectedGenreIds.size == genres.size,
                        scrollToTopTrigger = scrollToTopTrigger,
                        onClearSelection = { selectedGenreIds = emptySet() },
                        onToggleSelectAll = {
                            selectedGenreIds = if (selectedGenreIds.size == genres.size) {
                                emptySet()
                            } else {
                                genres.mapTo(LinkedHashSet(genres.size)) { it.id }
                            }
                        },
                        onSelectionMenuClick = {
                            showHostSelectionMenu(
                                menuRes = R.menu.menu_media_selection,
                                onMenuItemSelected = { host, item ->
                                    host.libraryViewModel.songsByGenres(selectedGenres)
                                        .observe(host.viewLifecycleOwner) { songs ->
                                            songs.onSongsMenu(host, item)
                                        }
                                    true
                                }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) },
                        headerContent = if (hasObserved && genres.isNotEmpty()) {
                            {
                                LibraryLayoutSwitcherBar(
                                    countText = stringResource(R.string.genre_layout_count, genres.size),
                                    selectedMode = genreLayoutMode,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onModeSelected = { nextMode ->
                                        genreLayoutMode = nextMode
                                        Preferences.genreLayoutMode = nextMode.storageKey
                                    }
                                )
                            }
                        } else {
                            null
                        }
                    ) {
                        items(
                            items = genres,
                            key = { genre -> genreDetailKey(genre) }
                        ) { genre ->
                            val key = genreDetailKey(genre)
                            val isChecked = genre.id in selectedGenreIds
                            val isMasterSelected = masterDetailActive && selectedDetailKeyState == key

                            LibraryMediaItem(
                                cacheKey = key,
                                model = genre,
                                placeholderIcon = DEFAULT_GENRE_IMAGE,
                                title = genre.name,
                                subtitle = genre.songCount.asNumberOfSongs(context),
                                style = itemStyle,
                                isTablet = isTablet,
                                isChecked = isChecked,
                                isMasterSelected = isMasterSelected,
                                showMenuButton = true,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                onClick = {
                                    if (inSelectionMode) {
                                        selectedGenreIds = if (isChecked) {
                                            selectedGenreIds - genre.id
                                        } else {
                                            selectedGenreIds + genre.id
                                        }
                                    } else {
                                        openGenre(genre)
                                    }
                                },
                                onLongClick = {
                                    selectedGenreIds = if (isChecked) {
                                        selectedGenreIds - genre.id
                                    } else {
                                        selectedGenreIds + genre.id
                                    }
                                },
                                onMenuClick = {
                                    showHostItemMenu(
                                        menuRes = R.menu.menu_item_artist,
                                        onPrepareMenu = { _, menu ->
                                            menu.removeItem(R.id.action_tag_editor)
                                        },
                                        onMenuItemSelected = { host, item ->
                                            host.libraryViewModel.songsByGenre(genre.id)
                                                .observe(host.viewLifecycleOwner) { songs ->
                                                    songs.onSongsMenu(host, item)
                                                }
                                            true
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
        if (handoff.detailDestinationId != R.id.nav_genre_detail) return null
        val genre = GenreDetailFragmentArgs.fromBundle(handoff.arguments).extraGenre
        return genreDetailKey(genre)
    }

    private fun genreDetailKey(genre: Genre) = "genre_${genre.id}_${genre.name}"

    private fun showGenreDetail(genre: Genre) {
        val detailFragment = GenreDetailFragment().apply {
            arguments = genreDetailArgs(genre)
        }
        showDetailFragment(detailFragment, genreDetailKey(genre))
    }

    private fun openGenre(genre: Genre) {
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showGenreDetail(genre)
            return
        }
        findNavController().navigate(R.id.nav_genre_detail, genreDetailArgs(genre))
    }

    override fun onPrepareTabMenu(menu: Menu) {
        GenreSortMode.AllGenres.createMenu(menu)
    }

    override fun onTabMenuItemSelected(item: MenuItem): Boolean {
        if (GenreSortMode.AllGenres.sortItemSelected(item)) {
            sortVersion++
            libraryViewModel.forceReload(ReloadType.Genres)
            return true
        }
        return false
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Genres)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Genres)
    }

    companion object {
        private const val GRID_SIZE = "genres_grid_size"
        private const val GRID_SIZE_FOLDABLE = "genres_grid_size_foldable"
        private const val MASTER_DETAIL_GRID_SIZE = "genres_master_detail_grid_size"
    }
}
