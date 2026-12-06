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

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.content.edit
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.GridViewType
import com.ttop.audiodeck.core.sort.YearSortMode
import com.ttop.audiodeck.data.model.ReleaseYear
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.IYearCallback
import com.ttop.audiodeck.ui.adapters.YearAdapter
import com.ttop.audiodeck.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.screen.library.ReloadType

class YearsListFragment : AbsRecyclerViewCustomGridSizeFragment<YearAdapter, GridLayoutManager>(),
    IYearCallback {

    override val isYearIndexBar: Boolean = true
    override val titleRes: Int = R.string.release_years_label
    override val isShuffleVisible: Boolean = false
    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_year
    override val masterDetailGridSizeKey: String = "years_grid_size_master_detail"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getYears().observe(viewLifecycleOwner) { releaseYears ->
            hasObservedData = true
            adapter?.dataSet = releaseYears
            if (isMasterDetailActive) {
                if (releaseYears.isEmpty()) {
                    clearDetailFragment()
                } else {
                    val currentSelected = releaseYears.firstOrNull { yearDetailKey(it) == selectedDetailKey }
                    if (currentSelected == null) {
                        showYearDetail(releaseYears.first())
                    }
                }
            }
        }

        checkForMargins(recyclerView)
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Years)
    }

    override fun createLayoutManager(): GridLayoutManager {
        return GridLayoutManager(requireActivity(), effectiveGridSize)
    }

    override fun createAdapter(): YearAdapter {
        notifyLayoutResChanged(itemLayoutRes)
        val dataSet = adapter?.dataSet ?: ArrayList()
        return YearAdapter(mainActivity, dataSet, recyclerView, 200, itemLayoutRes, this)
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

    override fun yearClick(year: ReleaseYear) {
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showYearDetail(year)
            return
        }
        findNavController().navigate(R.id.nav_year_detail,
            YearDetailFragmentArgs.Builder(year.year)
                .build()
                .toBundle()
        )
    }

    override fun yearMenuItemClick(year: ReleaseYear, menuItem: MenuItem): Boolean {
        return year.songs.onSongsMenu(this, menuItem)
    }

    override fun yearsMenuItemClick(selection: List<ReleaseYear>, menuItem: MenuItem): Boolean {
        libraryViewModel.songs(selection).observe(viewLifecycleOwner) { songs ->
            songs.onSongsMenu(this@YearsListFragment, menuItem)
        }
        return true
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateMenu(menu, inflater)
        YearSortMode.AllYears.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (YearSortMode.AllYears.sortItemSelected(item)) {
            libraryViewModel.forceReload(ReloadType.Years)
            return true
        }
        return super.onMenuItemSelected(item)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Years)
    }

    override fun onPause() {
        super.onPause()
        adapter?.actionMode?.finish()
    }

    override fun getSavedViewType(): GridViewType {
        return if (isDeviceFoldable()) {
            if (resources.isTablet) {
                GridViewType.entries.firstOrNull {
                    it.name == sharedPreferences.getString(VIEW_TYPE_FOLDABLE, null)
                } ?: GridViewType.Normal
            } else {
                GridViewType.entries.firstOrNull {
                    it.name == sharedPreferences.getString(VIEW_TYPE, null)
                } ?: GridViewType.Normal
            }
        } else {
            GridViewType.entries.firstOrNull {
                it.name == sharedPreferences.getString(VIEW_TYPE, null)
            } ?: GridViewType.Normal
        }
    }

    override fun saveViewType(viewType: GridViewType) {
        if (isDeviceFoldable()) {
            if (resources.isTablet) {
                sharedPreferences.edit { putString(VIEW_TYPE_FOLDABLE, viewType.name) }
            }else {
                sharedPreferences.edit { putString(VIEW_TYPE, viewType.name) }
            }
        }else {
            sharedPreferences.edit { putString(VIEW_TYPE, viewType.name) }
        }
    }

    override fun getSavedGridSize(): Int {
        return if (isDeviceFoldable()) {
            if (resources.isTablet) {
                sharedPreferences.getInt(GRID_SIZE_FOLDABLE, defaultGridSize)
            }else {
                sharedPreferences.getInt(GRID_SIZE, defaultGridSize)
            }
        }else {
            sharedPreferences.getInt(GRID_SIZE, defaultGridSize)
        }
    }

    override fun saveGridSize(newGridSize: Int) {
        if (isDeviceFoldable()) {
            if (resources.isTablet) {
                sharedPreferences.edit {
                    putInt(GRID_SIZE_FOLDABLE, newGridSize)
                }
            }else {
                sharedPreferences.edit {
                    putInt(GRID_SIZE, newGridSize)
                }
            }
        }else {
            sharedPreferences.edit {
                putInt(GRID_SIZE, newGridSize)
            }
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun onGridSizeChanged(isLand: Boolean, gridColumns: Int) {
        layoutManager?.spanCount = gridColumns
        adapter?.notifyDataSetChanged()
    }

    companion object {
        private const val VIEW_TYPE = "years_view_type"
        private const val VIEW_TYPE_FOLDABLE = "years_view_type_foldable"
        private const val GRID_SIZE = "years_grid_size"
        private const val GRID_SIZE_FOLDABLE = "years_grid_size_foldable"
    }
}