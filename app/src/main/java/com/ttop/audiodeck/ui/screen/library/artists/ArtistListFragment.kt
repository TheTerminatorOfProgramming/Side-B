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
import com.ttop.audiodeck.ui.adapters.artist.ArtistAdapter
import com.ttop.audiodeck.extensions.dpToPixel
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.navigation.asFragmentExtras
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ttop.audiodeck.ui.component.menu.onArtistMenu
import com.ttop.audiodeck.ui.component.menu.onArtistsMenu
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.core.model.GridViewType
import com.ttop.audiodeck.ui.IArtistCallback
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.sort.SortKeys
import com.ttop.audiodeck.util.sort.SortOrder
import com.ttop.audiodeck.util.sort.prepareSortOrder
import com.ttop.audiodeck.util.sort.selectedSortOrder
import com.ttop.audiodeck.ui.screen.library.ReloadType

class ArtistListFragment : AbsRecyclerViewCustomGridSizeFragment<ArtistAdapter, GridLayoutManager>(),
    IArtistCallback {

    override val titleRes: Int = R.string.artists_label
    override val isShuffleVisible: Boolean = true
    override val emptyMessageRes: Int
        get() = R.string.no_artists_label

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getArtists().observe(viewLifecycleOwner) { artists ->
            adapter?.dataSet = artists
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

    override fun onShuffleClicked() {
        super.onShuffleClicked()
        adapter?.dataSet?.let {
            playerViewModel.openShuffle(
                providers = it,
                mode = Preferences.artistShuffleMode,
                sortKey = SortKeys.AZ
            ).observe(viewLifecycleOwner) { success ->
                if (success) {
                    showToast(R.string.artists_shuffle)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Artists)
    }

    override fun createLayoutManager(): GridLayoutManager {
        return GridLayoutManager(activity, gridSize)
    }

    override fun createAdapter(): ArtistAdapter {
        val itemLayoutRes = itemLayoutRes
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
        val dataSet: List<Artist> = if (adapter == null) ArrayList() else adapter!!.dataSet
        return ArtistAdapter(mainActivity, dataSet, itemLayoutRes, SortOrder.artistSortOrder, this)
    }

    override fun artistClick(artist: Artist, sharedElements: Array<Pair<View, String>>?) {
        findNavController().navigate(
            R.id.nav_artist_detail,
            artistDetailArgs(artist),
            null,
            sharedElements.asFragmentExtras()
        )
    }

    override fun artistMenuItemClick(
        artist: Artist,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean {
        return artist.onArtistMenu(this, menuItem)
    }

    override fun artistsMenuItemClick(artists: List<Artist>, menuItem: MenuItem) {
        artists.onArtistsMenu(this, menuItem)
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateMenu(menu, inflater)
        val sortOrderSubmenu = menu.findItem(R.id.action_sort_order)?.subMenu
        if (sortOrderSubmenu != null) {
            sortOrderSubmenu.clear()
            sortOrderSubmenu.add(0, R.id.action_sort_order_az, 0, R.string.sort_order_az)
            sortOrderSubmenu.add(0, R.id.action_sort_order_number_of_songs, 1, R.string.sort_order_number_of_songs)
            sortOrderSubmenu.add(0, R.id.action_sort_order_number_of_albums, 2, R.string.sort_order_number_of_albums)
            sortOrderSubmenu.add(1, R.id.action_sort_order_descending, 3, R.string.sort_order_descending)
            sortOrderSubmenu.add(1, R.id.action_sort_order_ignore_articles, 4, R.string.sort_order_ignore_articles)
            sortOrderSubmenu.setGroupCheckable(0, true, true)
            sortOrderSubmenu.prepareSortOrder(SortOrder.artistSortOrder)
        }
        menu.add(0, R.id.action_album_artist, 0, R.string.show_album_artists).apply {
            isCheckable = true
            isChecked = Preferences.onlyAlbumArtists
        }
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_album_artist) {
            item.isChecked = !item.isChecked
            Preferences.onlyAlbumArtists = item.isChecked
            libraryViewModel.forceReload(ReloadType.Artists)
            return true
        }
        if (item.selectedSortOrder(SortOrder.artistSortOrder)) {
            libraryViewModel.forceReload(ReloadType.Artists)
            return true
        }
        return super.onMenuItemSelected(item)
    }

    override fun getSavedViewType(): GridViewType {
        return GridViewType.entries.firstOrNull {
            it.name == sharedPreferences.getString(VIEW_TYPE, null)
        } ?: GridViewType.Circle
    }

    override fun saveViewType(viewType: GridViewType) {
        sharedPreferences.edit { putString(VIEW_TYPE, viewType.name) }
    }

    override fun getSavedGridSize(): Int {
        return sharedPreferences.getInt(GRID_SIZE, defaultGridSize)
    }

    override fun saveGridSize(newGridSize: Int) {
        sharedPreferences.edit { putInt(GRID_SIZE, newGridSize) }
    }

    override fun onGridSizeChanged(isLand: Boolean, gridColumns: Int) {
        layoutManager?.spanCount = gridColumns
        adapter?.notifyDataSetChanged()
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Artists)
    }

    override fun onPause() {
        super.onPause()
        adapter?.actionMode?.finish()
    }

    companion object {
        private const val VIEW_TYPE = "artists_view_type"
        private const val GRID_SIZE = "artists_grid_size"
    }
}