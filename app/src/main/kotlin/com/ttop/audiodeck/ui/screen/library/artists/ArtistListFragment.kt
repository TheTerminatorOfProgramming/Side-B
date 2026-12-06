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
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.GridViewType
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.core.sort.ArtistSortMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.navigation.asFragmentExtras
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.IArtistCallback
import com.ttop.audiodeck.ui.adapters.artist.ArtistAdapter
import com.ttop.audiodeck.ui.component.base.AbsRecyclerViewCustomGridSizeFragment
import com.ttop.audiodeck.ui.component.menu.onArtistMenu
import com.ttop.audiodeck.ui.component.menu.onArtistsMenu
import com.ttop.audiodeck.ui.dialogs.library.ArtistSeparatorsDialog
import com.ttop.audiodeck.ui.dialogs.library.ArtistSplitExceptionsDialog
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.util.Preferences

class ArtistListFragment : AbsRecyclerViewCustomGridSizeFragment<ArtistAdapter, GridLayoutManager>(),
    IArtistCallback {

    override val titleRes: Int = R.string.artists_label
    override val isShuffleVisible: Boolean = true
    override val supportsMasterDetail: Boolean = true
    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_artist
    override val masterDetailGridSizeKey: String = "artists_grid_size_master_detail"
    override val emptyMessageRes: Int
        get() = R.string.no_artists_label

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        libraryViewModel.getArtists().observe(viewLifecycleOwner) { artists ->
            hasObservedData = true
            adapter?.dataSet = artists
            if (isMasterDetailActive) {
                if (artists.isEmpty()) {
                    clearDetailFragment()
                } else {
                    val currentSelected = artists.firstOrNull { artistDetailKey(it) == selectedDetailKey }
                    if (currentSelected == null) {
                        showArtistDetail(artists.first())
                    }
                }
            }
        }

        checkForMargins(recyclerView)
    }

    override fun onShuffleClicked() {
        super.onShuffleClicked()
        adapter?.dataSet?.let {
            playerViewModel.openShuffle(
                providers = it,
                mode = Preferences.artistShuffleMode,
                sortMode = SongSortMode.Dynamic(SortKey.Name)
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
        return GridLayoutManager(activity, effectiveGridSize)
    }

    override fun createAdapter(): ArtistAdapter {
        val itemLayoutRes = itemLayoutRes
        notifyLayoutResChanged(itemLayoutRes)

        val dataSet: List<Artist> = if (adapter == null) ArrayList() else adapter!!.dataSet
        return ArtistAdapter(
            activity = mainActivity,
            dataSet = dataSet,
            itemLayoutRes = itemLayoutRes,
            sortMode = ArtistSortMode.AllArtists,
            callback = this,
            recyclerView = recyclerView,
            margin = 200
        )
    }

    private fun artistDetailKey(artist: Artist) = "artist_${artist.id}_${artist.name}"

    private fun showArtistDetail(artist: Artist) {
        val detailFragment = ArtistDetailFragment().apply {
            arguments = artistDetailArgs(artist)
        }
        showDetailFragment(detailFragment, artistDetailKey(artist))
    }

    override fun artistClick(artist: Artist, sharedElements: Array<Pair<View, String>>?) {
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showArtistDetail(artist)
            return
        }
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

    override fun onMenuItemSelected(item: MenuItem): Boolean {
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
            libraryViewModel.forceReload(ReloadType.Artists)
            return true
        }
        return super.onMenuItemSelected(item)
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
        private const val VIEW_TYPE_FOLDABLE = "artists_view_type_foldable"
        private const val GRID_SIZE = "artists_grid_size"
        private const val GRID_SIZE_FOLDABLE = "artists_grid_size_foldable"
    }
}