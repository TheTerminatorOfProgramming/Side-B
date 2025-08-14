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

package com.ttop.audiodeck.ui.fragments.playlists

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.content.edit
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
import androidx.core.view.updatePadding
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.ttop.audiodeck.R
import com.ttop.audiodeck.adapters.PlaylistAdapter
import com.ttop.audiodeck.database.PlaylistWithSongs
import com.ttop.audiodeck.dialogs.playlists.CreatePlaylistDialog
import com.ttop.audiodeck.dialogs.playlists.ImportPlaylistDialog
import com.ttop.audiodeck.extensions.dpToPixel
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.navigation.playlistDetailArgs
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.fragments.base.AbsRecyclerViewCustomGridSizeFragment
import com.ttop.audiodeck.helper.menu.onPlaylistMenu
import com.ttop.audiodeck.helper.menu.onPlaylistsMenu
import com.ttop.audiodeck.interfaces.IPlaylistCallback
import com.ttop.audiodeck.model.GridViewType
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.sort.SortOrder
import com.ttop.audiodeck.util.sort.prepareSortOrder
import com.ttop.audiodeck.util.sort.selectedSortOrder
import com.ttop.audiodeck.viewmodels.library.ReloadType

/**
 * @author Christians M. A. (mardous)
 */
class PlaylistListFragment : AbsRecyclerViewCustomGridSizeFragment<PlaylistAdapter, GridLayoutManager>(),
    IPlaylistCallback {

    override val titleRes: Int = R.string.playlists_label
    override val isShuffleVisible: Boolean = false
    override val emptyMessageRes: Int
        get() = R.string.no_device_playlists

    override val maxGridSize: Int
        get() = if (isLandscape) resources.getInteger(R.integer.max_playlist_columns_land)
        else resources.getInteger(R.integer.max_playlist_columns)

    override val itemLayoutRes: Int
        get() = if (isGridMode) R.layout.item_playlist
        else R.layout.item_list

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getPlaylists().observe(viewLifecycleOwner) { playlists ->
            adapter?.dataSet = playlists
        }

        if (Preferences.isIndexVisible) {
            if (resources.isTablet) {
                recyclerView.updatePadding(right = dpToPixel(50f).toInt())
            }else {
                recyclerView.updatePadding(right = dpToPixel(30f).toInt())
            }

            recyclerView.setIndexBarVisibility(true)
        }else {
            recyclerView.updatePadding(right = 0)
            recyclerView.setIndexBarVisibility(false)
        }
    }

    override fun onPrepareMenu(menu: Menu) {
        super.onPrepareMenu(menu)

        val yourdrawable = menu.findItem(R.id.action_toggle_index).icon
        yourdrawable!!.mutate()
        yourdrawable.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
            requireContext().primaryColor(),
            SRC_IN
        )
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    override fun createLayoutManager(): GridLayoutManager {
        return GridLayoutManager(requireContext(), gridSize)
    }

    override fun createAdapter(): PlaylistAdapter {
        notifyLayoutResChanged(itemLayoutRes)
        if (Preferences.isIndexVisible) {
            if (resources.isTablet) {
                recyclerView.updatePadding(right = dpToPixel(50f).toInt())
            }else {
                recyclerView.updatePadding(right = dpToPixel(30f).toInt())
            }

            recyclerView.setIndexBarVisibility(true)
        }else {
            recyclerView.updatePadding(right = 0)
            recyclerView.setIndexBarVisibility(false)
        }
        val dataSet = adapter?.dataSet ?: ArrayList()
        return PlaylistAdapter(mainActivity, dataSet, itemLayoutRes, this)
    }

    override fun playlistClick(playlist: PlaylistWithSongs) {
        findNavController().navigate(R.id.nav_playlist_detail, playlistDetailArgs(playlist.playlistEntity.playListId))
    }

    override fun playlistMenuItemClick(playlist: PlaylistWithSongs, menuItem: MenuItem): Boolean {
        return playlist.onPlaylistMenu(this, menuItem)
    }

    override fun playlistsMenuItemClick(playlists: List<PlaylistWithSongs>, menuItem: MenuItem) {
        playlists.onPlaylistsMenu(this, menuItem)
    }

    override fun onMediaContentChanged() {
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    override fun onFavoriteContentChanged() {
        libraryViewModel.forceReload(ReloadType.Playlists)
    }

    override fun onPause() {
        super.onPause()
        adapter?.actionMode?.finish()
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateMenu(menu, inflater)
        menu.removeItem(R.id.action_view_type)
        menu.add(0, R.id.action_new_playlist, 0, R.string.new_playlist_title)
        menu.add(0, R.id.action_import_playlist, 0, R.string.action_import_playlist)
        val sortOrderSubmenu = menu.findItem(R.id.action_sort_order)?.subMenu
        if (sortOrderSubmenu != null) {
            sortOrderSubmenu.clear()
            sortOrderSubmenu.add(0, R.id.action_sort_order_az, 0, R.string.sort_order_az)
            sortOrderSubmenu.add(0, R.id.action_sort_order_number_of_songs, 1, R.string.sort_order_number_of_songs)
            sortOrderSubmenu.add(1, R.id.action_sort_order_descending, 2, R.string.sort_order_descending)
            sortOrderSubmenu.add(1, R.id.action_sort_order_ignore_articles, 3, R.string.sort_order_ignore_articles)
            sortOrderSubmenu.setGroupCheckable(0, true, true)
            sortOrderSubmenu.prepareSortOrder(SortOrder.playlistSortOrder)
        }
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (item.selectedSortOrder(SortOrder.playlistSortOrder)) {
            libraryViewModel.forceReload(ReloadType.Playlists)
            return true
        }
        return when (item.itemId) {
            R.id.action_new_playlist -> {
                CreatePlaylistDialog()
                    .show(childFragmentManager, "NEW_PLAYLIST")
                true
            }
            R.id.action_import_playlist -> {
                ImportPlaylistDialog().show(childFragmentManager, "IMPORT_PLAYLIST")
                true
            }
            else -> super.onMenuItemSelected(item)
        }
    }

    override fun getSavedViewType(): GridViewType {
        return GridViewType.Normal
    }

    override fun saveViewType(viewType: GridViewType) {}

    override fun getSavedGridSize(): Int {
        return sharedPreferences.getInt(GRID_SIZE, defaultGridSize)
    }

    override fun saveGridSize(newGridSize: Int) {
        sharedPreferences.edit { putInt(GRID_SIZE, newGridSize) }
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun onGridSizeChanged(isLand: Boolean, gridColumns: Int) {
        layoutManager?.spanCount = gridColumns
        adapter?.notifyDataSetChanged()
    }

    companion object {
        private const val GRID_SIZE = "playlists_grid_size"
    }
}