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
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.navigation.genreDetailArgs
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.base.AbsLibraryTabFragment
import com.ttop.audiodeck.ui.component.compose.LibraryMediaItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.compose.resolveLibraryItemStyle
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

class GenresListFragment : AbsLibraryTabFragment() {

    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_genre
    override val masterDetailGridSizeKey: String = "genres_grid_size_master_detail"
    override val emptyMessageRes: Int = R.string.no_genres_label
    override val showViewTypeOption: Boolean
        get() = isMasterDetailActive
    override val gridSizePrefKey: String = GRID_SIZE
    override val gridSizeFoldablePrefKey: String = GRID_SIZE_FOLDABLE
    override val viewTypePrefKey: String = VIEW_TYPE
    override val viewTypeFoldablePrefKey: String = VIEW_TYPE_FOLDABLE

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

                    val genresState by libraryViewModel.getGenres().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = genresState != null
                    val genres = genresState.orEmpty()
                    val currentSortVersion = sortVersion

                    val masterDetailActive = isMasterDetailActive
                    val gridColumns = currentGridSize
                    val itemStyle = resolveLibraryItemStyle(
                        isGridMode = isGridMode,
                        viewType = currentViewType
                    )

                    LaunchedEffect(genresState, masterDetailActive) {
                        if (masterDetailActive && genresState != null) {
                            if (genres.isEmpty()) {
                                clearDetailFragment()
                            } else {
                                val currentSelected = genres.firstOrNull {
                                    genreDetailKey(it) == selectedDetailKeyState
                                }
                                if (currentSelected == null) {
                                    showGenreDetail(genres.first())
                                }
                            }
                        }
                    }

                    val sectionLabels = remember(genres, currentSortVersion) {
                        genres.map { genre ->
                            if (genre.id != -1L) genre.name.asSectionName() else ""
                        }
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
                        selectedCount = 0,
                        selectionTitle = "",
                        allSelected = false,
                        scrollToTopTrigger = scrollToTopTrigger,
                        onClearSelection = {},
                        onToggleSelectAll = {},
                        onSelectionMenuClick = {},
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) }
                    ) {
                        items(
                            items = genres,
                            key = { genre -> genreDetailKey(genre) }
                        ) { genre ->
                            val key = genreDetailKey(genre)
                            val isMasterSelected = masterDetailActive && selectedDetailKeyState == key

                            LibraryMediaItem(
                                cacheKey = key,
                                model = genre,
                                placeholderIcon = DEFAULT_GENRE_IMAGE,
                                title = genre.name,
                                subtitle = genre.songCount.asNumberOfSongs(context),
                                style = itemStyle,
                                isTablet = isTablet,
                                isChecked = false,
                                isMasterSelected = isMasterSelected,
                                highlightSelectedItem = highlightSelectedItemState,
                                showMenuButton = false,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                onClick = { openGenre(genre) }
                            )
                        }
                    }
                }
            }
        }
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
        if (!isMasterDetailActive) {
            menu.removeItem(R.id.action_view_type)
        }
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
        private const val VIEW_TYPE = "genres_view_type"
        private const val VIEW_TYPE_FOLDABLE = "genres_view_type_foldable"
        private const val GRID_SIZE = "genres_grid_size"
        private const val GRID_SIZE_FOLDABLE = "genres_grid_size_foldable"
    }
}
