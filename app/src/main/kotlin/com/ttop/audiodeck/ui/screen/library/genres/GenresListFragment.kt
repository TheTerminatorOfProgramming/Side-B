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
import com.ttop.audiodeck.core.sort.GenreSortMode
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.navigation.genreDetailArgs
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.IGenreCallback
import com.ttop.audiodeck.ui.adapters.GenreAdapter
import com.ttop.audiodeck.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ttop.audiodeck.ui.screen.library.ReloadType

class GenresListFragment : AbsRecyclerViewCustomGridSizeFragment<GenreAdapter, GridLayoutManager>(),
    IGenreCallback {

    override val titleRes: Int = R.string.genres_label
    override val isShuffleVisible: Boolean = false
    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_genre
    override val masterDetailGridSizeKey: String = "genres_grid_size_master_detail"
    override val emptyMessageRes: Int = R.string.no_genres_label

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getGenres().observe(viewLifecycleOwner) { genres ->
            hasObservedData = true
            adapter?.dataSet = genres
            if (isMasterDetailActive) {
                if (genres.isEmpty()) {
                    clearDetailFragment()
                } else {
                    val currentSelected = genres.firstOrNull { genreDetailKey(it) == selectedDetailKey }
                    if (currentSelected == null) {
                        showGenreDetail(genres.first())
                    }
                }
            }
        }

        checkForMargins(recyclerView)
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Genres)
    }

    override fun createLayoutManager(): GridLayoutManager {
        return GridLayoutManager(requireActivity(), effectiveGridSize)
    }

    override fun createAdapter(): GenreAdapter {
        val itemLayoutRes = itemLayoutRes
        notifyLayoutResChanged(itemLayoutRes)
        val dataSet = adapter?.dataSet ?: ArrayList()
        return GenreAdapter(requireActivity(), dataSet, itemLayoutRes, this)
    }

    private fun genreDetailKey(genre: Genre) = "genre_${genre.id}_${genre.name}"

    private fun showGenreDetail(genre: Genre) {
        val detailFragment = GenreDetailFragment().apply {
            arguments = genreDetailArgs(genre)
        }
        showDetailFragment(detailFragment, genreDetailKey(genre))
    }

    override fun genreClick(genre: Genre) {
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showGenreDetail(genre)
            return
        }
        findNavController().navigate(R.id.nav_genre_detail, genreDetailArgs(genre))
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateMenu(menu, inflater)
        if (!isMasterDetailActive) {
            menu.removeItem(R.id.action_view_type)
        }
        GenreSortMode.AllGenres.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (GenreSortMode.AllGenres.sortItemSelected(item)) {
            libraryViewModel.forceReload(ReloadType.Genres)
            return true
        }
        return super.onMenuItemSelected(item)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Genres)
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
        private const val VIEW_TYPE = "genres_view_type"
        private const val VIEW_TYPE_FOLDABLE = "genres_view_type_foldable"
        private const val GRID_SIZE = "genres_grid_size"
        private const val GRID_SIZE_FOLDABLE = "genres_grid_size_foldable"
    }
}