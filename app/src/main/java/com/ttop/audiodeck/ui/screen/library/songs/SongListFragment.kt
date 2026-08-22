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
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.content.edit
import androidx.recyclerview.widget.GridLayoutManager
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.GridViewType
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.ui.ISongCallback
import com.ttop.audiodeck.ui.adapters.song.SongAdapter
import com.ttop.audiodeck.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.screen.library.ReloadType

/**
 * @author Christians M. A. (mardous)
 */
class SongListFragment : AbsRecyclerViewCustomGridSizeFragment<SongAdapter, GridLayoutManager>(), ISongCallback {

    override val titleRes: Int = R.string.songs_label
    override val isShuffleVisible: Boolean = true
    override val emptyMessageRes: Int
        get() = R.string.no_songs_label

    override val defaultGridSize: Int
        get() = if (isLandscape) resources.getInteger(R.integer.default_list_columns_land)
        else resources.getInteger(R.integer.default_list_columns)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getSongs().observe(viewLifecycleOwner) { songs ->
            adapter?.dataSet = songs
        }

        checkForMargins(recyclerView)
    }

    override fun onShuffleClicked() {
        super.onShuffleClicked()
        adapter?.dataSet?.let { songs ->
            playerViewModel.openAndShuffleQueue(songs)
        }
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Songs)

        checkForMargins(recyclerView)
    }

    override fun onPause() {
        super.onPause()
        adapter?.actionMode?.finish()
    }

    override fun createLayoutManager(): GridLayoutManager {
        return GridLayoutManager(activity, gridSize)
    }

    override fun createAdapter(): SongAdapter {
        notifyLayoutResChanged(itemLayoutRes)

        val dataSet = adapter?.dataSet ?: ArrayList()
        return SongAdapter(
            activity = mainActivity,
            dataSet = dataSet,
            itemLayoutRes = itemLayoutRes,
            sortMode = SongSortMode.AllSongs,
            recyclerView = recyclerView,
            margin = 200,
            callback = this
        )
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean {
        return song.onSongMenu(this, menuItem, false, sharedElements)
    }

    override fun songsMenuItemClick(songs: List<Song>, menuItem: MenuItem) {
        songs.onSongsMenu(this, menuItem)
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

    override fun onGridSizeChanged(isLand: Boolean, gridColumns: Int) {
        layoutManager?.spanCount = gridColumns
        adapter?.notifyDataSetChanged()
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateMenu(menu, inflater)
        SongSortMode.AllSongs.createMenu(menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (SongSortMode.AllSongs.sortItemSelected(item)) {
            libraryViewModel.forceReload(ReloadType.Songs)
            return true
        }
        return super.onMenuItemSelected(item)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Songs)
    }

    companion object {
        private const val VIEW_TYPE = "songs_view_type"
        private const val VIEW_TYPE_FOLDABLE = "songs_view_type_foldable"
        private const val GRID_SIZE = "songs_grid_size"
        private const val GRID_SIZE_FOLDABLE = "songs_grid_size_foldable"
    }
}