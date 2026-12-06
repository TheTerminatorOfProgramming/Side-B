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

package com.ttop.audiodeck.ui.screen.library.years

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
import com.ttop.audiodeck.coil.DEFAULT_YEAR_IMAGE
import com.ttop.audiodeck.core.sort.YearSortMode
import com.ttop.audiodeck.data.model.ReleaseYear
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.base.AbsLibraryTabFragment
import com.ttop.audiodeck.ui.component.compose.LibraryMediaItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.compose.resolveLibraryItemStyle
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

class YearsListFragment : AbsLibraryTabFragment() {

    override val isYearIndexBar: Boolean = true
    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_year
    override val masterDetailGridSizeKey: String = "years_grid_size_master_detail"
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

                    val yearsState by libraryViewModel.getYears().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = yearsState != null
                    val years = yearsState.orEmpty()
                    val currentSortVersion = sortVersion

                    val masterDetailActive = isMasterDetailActive
                    val gridColumns = currentGridSize
                    val itemStyle = resolveLibraryItemStyle(
                        isGridMode = isGridMode,
                        viewType = currentViewType
                    )

                    LaunchedEffect(yearsState, masterDetailActive) {
                        if (masterDetailActive && yearsState != null) {
                            if (years.isEmpty()) {
                                clearDetailFragment()
                            } else {
                                val currentSelected = years.firstOrNull {
                                    yearDetailKey(it) == selectedDetailKeyState
                                }
                                if (currentSelected == null) {
                                    showYearDetail(years.first())
                                }
                            }
                        }
                    }

                    val sectionLabels = remember(years, currentSortVersion) {
                        years.map { it.name }
                    }

                    var selectedYearValues by remember { mutableStateOf(emptySet<Int>()) }
                    LaunchedEffect(clearSelectionTrigger) {
                        if (clearSelectionTrigger > 0) selectedYearValues = emptySet()
                    }
                    LaunchedEffect(years) {
                        if (selectedYearValues.isNotEmpty()) {
                            val valid = years.mapTo(HashSet(years.size)) { it.year }
                            selectedYearValues = selectedYearValues.intersect(valid)
                        }
                    }

                    val inSelectionMode = selectedYearValues.isNotEmpty()
                    val selectedYears = remember(years, selectedYearValues) {
                        if (selectedYearValues.isEmpty()) emptyList()
                        else years.filter { it.year in selectedYearValues }
                    }
                    val selectionTitle = when (selectedYears.size) {
                        0 -> ""
                        1 -> selectedYears.first().name
                        else -> stringResource(R.string.x_selected, selectedYears.size)
                    }

                    LibraryTabScaffold(
                        hasObservedData = hasObserved,
                        itemCount = years.size,
                        sectionLabels = sectionLabels,
                        isYearIndexBar = true,
                        gridColumns = gridColumns,
                        itemStyle = itemStyle,
                        emptyMessage = stringResource(emptyMessageRes),
                        isTablet = isTablet,
                        isMasterDetailActive = masterDetailActive,
                        masterDetailEmptyText = stringResource(masterDetailEmptyTextRes),
                        selectedDetailKey = selectedDetailKeyState,
                        hasQueue = queue.isNotEmpty(),
                        navRailExpanded = navRailExpandedState,
                        selectedCount = selectedYears.size,
                        selectionTitle = selectionTitle,
                        allSelected = years.isNotEmpty() && selectedYearValues.size == years.size,
                        scrollToTopTrigger = scrollToTopTrigger,
                        onClearSelection = { selectedYearValues = emptySet() },
                        onToggleSelectAll = {
                            selectedYearValues = if (selectedYearValues.size == years.size) {
                                emptySet()
                            } else {
                                years.mapTo(LinkedHashSet(years.size)) { it.year }
                            }
                        },
                        onSelectionMenuClick = {
                            showSelectionMenu(
                                menuRes = R.menu.menu_media_selection,
                                onMenuItemSelected = { item ->
                                    libraryViewModel.songs(selectedYears).observe(viewLifecycleOwner) { songs ->
                                        songs.onSongsMenu(this@YearsListFragment, item)
                                    }
                                    true
                                },
                                onHandled = { selectedYearValues = emptySet() }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) }
                    ) {
                        items(
                            items = years,
                            key = { year -> year.year }
                        ) { year ->
                            val isChecked = year.year in selectedYearValues
                            val isMasterSelected = masterDetailActive &&
                                selectedDetailKeyState == yearDetailKey(year)

                            LibraryMediaItem(
                                cacheKey = "year_${year.year}",
                                model = year,
                                placeholderIcon = DEFAULT_YEAR_IMAGE,
                                title = year.name,
                                subtitle = year.songCount.asNumberOfSongs(context),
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
                                        selectedYearValues = if (isChecked) {
                                            selectedYearValues - year.year
                                        } else {
                                            selectedYearValues + year.year
                                        }
                                    } else {
                                        openYear(year)
                                    }
                                },
                                onLongClick = {
                                    selectedYearValues = if (isChecked) {
                                        selectedYearValues - year.year
                                    } else {
                                        selectedYearValues + year.year
                                    }
                                },
                                onMenuClick = {
                                    showItemMenu(
                                        menuRes = R.menu.menu_item_artist,
                                        onPrepareMenu = { menu ->
                                            menu.removeItem(R.id.action_tag_editor)
                                        },
                                        onMenuItemSelected = { item ->
                                            year.songs.onSongsMenu(this@YearsListFragment, item)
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

    private fun yearDetailKey(year: ReleaseYear) = "year_${year.year}"

    private fun showYearDetail(year: ReleaseYear) {
        val detailFragment = YearDetailFragment().apply {
            arguments = YearDetailFragmentArgs.Builder(year.year)
                .build()
                .toBundle()
        }
        showDetailFragment(detailFragment, yearDetailKey(year))
    }

    private fun openYear(year: ReleaseYear) {
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showYearDetail(year)
            return
        }
        findNavController().navigate(
            R.id.nav_year_detail,
            YearDetailFragmentArgs.Builder(year.year)
                .build()
                .toBundle()
        )
    }

    override fun onPrepareTabMenu(menu: Menu) {
        YearSortMode.AllYears.createMenu(menu)
    }

    override fun onTabMenuItemSelected(item: MenuItem): Boolean {
        if (YearSortMode.AllYears.sortItemSelected(item)) {
            sortVersion++
            libraryViewModel.forceReload(ReloadType.Years)
            return true
        }
        return false
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Years)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Years)
    }

    companion object {
        private const val VIEW_TYPE = "years_view_type"
        private const val VIEW_TYPE_FOLDABLE = "years_view_type_foldable"
        private const val GRID_SIZE = "years_grid_size"
        private const val GRID_SIZE_FOLDABLE = "years_grid_size_foldable"
    }
}
