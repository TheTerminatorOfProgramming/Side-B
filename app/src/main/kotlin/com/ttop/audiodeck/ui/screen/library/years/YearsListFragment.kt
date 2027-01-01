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
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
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

class YearsListFragment : AbsLibraryTabFragment() {

    override val isYearIndexBar: Boolean = true
    override val supportsMasterDetail: Boolean = true
    override val showIgnoreArticlesOption: Boolean = false
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_year
    override val tabMenuTitleRes: Int = R.string.release_years_label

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

                    val yearsState by libraryViewModel.getYears().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = yearsState != null
                    val years = yearsState.orEmpty()
                    val currentSortVersion = sortVersion

                    var yearLayoutMode by remember {
                        mutableStateOf(AlbumLayoutMode.fromKey(Preferences.yearLayoutMode))
                    }

                    val masterDetailActive = isMasterDetailActive
                    val layoutSpec = remember(yearLayoutMode, isTablet, masterDetailActive, isLandscape) {
                        AlbumLayoutResolver.resolve(
                            mode = yearLayoutMode,
                            isTablet = isTablet,
                            isMasterDetailActive = masterDetailActive,
                            isLandscape = isLandscape
                        )
                    }
                    val gridColumns = layoutSpec.columns
                    val itemStyle = layoutSpec.itemStyle

                    LaunchedEffect(yearsState, masterDetailActive, detailContainerVersion) {
                        if (masterDetailActive && yearsState != null) {
                            val selectedKey = selectedDetailKeyState
                            if (selectedKey != null) {
                                val currentSelected = years.firstOrNull {
                                    yearDetailKey(it) == selectedKey
                                }
                                if (currentSelected == null) {
                                    clearDetailFragment()
                                } else {
                                    showYearDetail(currentSelected)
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
                            showHostSelectionMenu(
                                menuRes = R.menu.menu_media_selection,
                                onMenuItemSelected = { host, item ->
                                    host.libraryViewModel.songs(selectedYears).observe(host.viewLifecycleOwner) { songs ->
                                        songs.onSongsMenu(host, item)
                                    }
                                    true
                                }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) },
                        headerContent = if (hasObserved && years.isNotEmpty()) {
                            {
                                LibraryLayoutSwitcherBar(
                                    countText = stringResource(R.string.year_layout_count, years.size),
                                    selectedMode = yearLayoutMode,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onModeSelected = { nextMode ->
                                        yearLayoutMode = nextMode
                                        Preferences.yearLayoutMode = nextMode.storageKey
                                    }
                                )
                            }
                        } else {
                            null
                        }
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
                                    showHostItemMenu(
                                        menuRes = R.menu.menu_item_artist,
                                        onPrepareMenu = { _, menu ->
                                            menu.removeItem(R.id.action_tag_editor)
                                        },
                                        onMenuItemSelected = { host, item ->
                                            year.songs.onSongsMenu(host, item)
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
        if (handoff.detailDestinationId != R.id.nav_year_detail) return null
        val year = YearDetailFragmentArgs.fromBundle(handoff.arguments).extraYear
        return "year_$year"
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
}
