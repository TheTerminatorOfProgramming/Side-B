/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.ui.component.base

import android.content.SharedPreferences
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.annotation.MenuRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.FragmentTransaction
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.GridViewType
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.ui.component.compose.resolveEffectiveGridSize
import com.ttop.audiodeck.ui.component.compose.resolveIsGridMode
import com.ttop.audiodeck.ui.component.compose.resolveMaxGridSize
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.dialogs.playlists.ImportPlaylistDialog
import com.ttop.audiodeck.ui.screen.other.ShuffleModeFragment
import com.ttop.audiodeck.util.HIGHLIGHT_SELECTED_ITEM
import com.ttop.audiodeck.util.NAV_RAIL_EXPANDED
import com.ttop.audiodeck.util.Preferences
import org.koin.android.ext.android.inject

/**
 * Shared Jetpack Compose base fragment for main library tabs (Songs, Albums, Artists,
 * Playlists, Genres, Years, Folders). Handles grid size & view type persistence,
 * tablet master-detail child fragment hosting, tab overflow bottom sheet, selection menus,
 * scroll-to-top, and live preference observation.
 */
abstract class AbsLibraryTabFragment :
    AbsMainActivityFragment(),
    IScrollHelper,
    MasterDetailHost,
    SharedPreferences.OnSharedPreferenceChangeListener {

    override val registerActivityMenuProvider: Boolean = false

    protected val sharedPreferences: SharedPreferences by inject()

    open val isYearIndexBar: Boolean = false
    open val supportsMasterDetail: Boolean = false
    @get:StringRes
    open val masterDetailEmptyTextRes: Int = 0
    open val masterDetailGridSizeKey: String? = null
    @get:StringRes
    open val emptyMessageRes: Int = R.string.empty_label

    protected open val forceListMode: Boolean = false
    protected open val showViewTypeOption: Boolean = true
    protected open val gridSizePrefKey: String? = null
    protected open val gridSizeFoldablePrefKey: String? = null
    protected open val viewTypePrefKey: String? = null
    protected open val viewTypeFoldablePrefKey: String? = null

    protected var selectedDetailKeyState by mutableStateOf<String?>(null)
    protected var navRailExpandedState by mutableStateOf(Preferences.navRailExpanded)
    protected var highlightSelectedItemState by mutableStateOf(Preferences.highlightSelectedItem)
    protected var scrollToTopTrigger by mutableIntStateOf(0)
    protected var clearSelectionTrigger by mutableIntStateOf(0)
    protected var layoutPrefsVersion by mutableIntStateOf(0)

    private var pendingDetailFragment: Pair<Fragment, String>? = null

    protected val isMasterDetailActive: Boolean
        get() = supportsMasterDetail && resources.isTablet

    protected open val defaultGridSize: Int
        get() = if (isMasterDetailActive) 2 else resources.getInteger(R.integer.default_grid_columns)

    protected open val maxGridSizeForList: Int
        get() = resources.getInteger(R.integer.default_list_columns)

    protected open val maxGridSize: Int
        get() = resolveMaxGridSize(
            isMasterDetailActive = isMasterDetailActive,
            isLandscape = resources.isLandscape,
            defaultMaxColumns = resources.getInteger(R.integer.max_columns)
        )

    protected val currentGridSize: Int
        get() {
            layoutPrefsVersion
            val saved = if (isMasterDetailActive && masterDetailGridSizeKey != null) {
                sharedPreferences.getInt(masterDetailGridSizeKey, defaultGridSize)
            } else {
                getSavedGridSize()
            }
            return resolveEffectiveGridSize(saved, maxGridSize)
        }

    protected val isGridMode: Boolean
        get() = resolveIsGridMode(
            effectiveGridSize = currentGridSize,
            maxGridSizeForList = maxGridSizeForList,
            isMasterDetailActive = isMasterDetailActive,
            forceListMode = forceListMode
        )

    protected val currentViewType: GridViewType
        get() {
            layoutPrefsVersion
            return getSavedViewType()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            selectedDetailKeyState = savedInstanceState.getString(STATE_SELECTED_DETAIL_KEY)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        navRailExpandedState = Preferences.navRailExpanded
        highlightSelectedItemState = Preferences.highlightSelectedItem
        Preferences.registerOnSharedPreferenceChangeListener(this)

        if (!isMasterDetailActive) {
            removeEmbeddedDetailFragment()
            if (!supportsMasterDetail) {
                selectedDetailKeyState = null
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            mediaEventBus.eventFlow.collect { event ->
                if (event == MediaEvent.PlaybackStarted) {
                    whichFragment<DialogFragment>("SHUFFLE_MODE")
                        ?.dismissAllowingStateLoss()
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        clearSelectionTrigger++
    }

    override fun onDestroyView() {
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        pendingDetailFragment = null
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selectedDetailKeyState?.let { outState.putString(STATE_SELECTED_DETAIL_KEY, it) }
    }

    override fun scrollToTop() {
        scrollToTopTrigger++
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            NAV_RAIL_EXPANDED -> navRailExpandedState = Preferences.navRailExpanded
            HIGHLIGHT_SELECTED_ITEM -> highlightSelectedItemState = Preferences.highlightSelectedItem
        }
    }

    protected open fun getSavedGridSize(): Int {
        val normalKey = gridSizePrefKey ?: return defaultGridSize
        val key = if (isDeviceFoldable() && resources.isTablet && gridSizeFoldablePrefKey != null) {
            gridSizeFoldablePrefKey!!
        } else {
            normalKey
        }
        return sharedPreferences.getInt(key, defaultGridSize)
    }

    protected open fun saveGridSize(newGridSize: Int) {
        if (isMasterDetailActive && masterDetailGridSizeKey != null) {
            sharedPreferences.edit { putInt(masterDetailGridSizeKey, newGridSize) }
        } else {
            val normalKey = gridSizePrefKey ?: return
            val key = if (isDeviceFoldable() && resources.isTablet && gridSizeFoldablePrefKey != null) {
                gridSizeFoldablePrefKey!!
            } else {
                normalKey
            }
            sharedPreferences.edit { putInt(key, newGridSize) }
        }
        layoutPrefsVersion++
    }

    protected open fun getSavedViewType(): GridViewType {
        val normalKey = viewTypePrefKey ?: return GridViewType.Normal
        val key = if (isDeviceFoldable() && resources.isTablet && viewTypeFoldablePrefKey != null) {
            viewTypeFoldablePrefKey!!
        } else {
            normalKey
        }
        val stored = sharedPreferences.getString(key, null)
        return GridViewType.entries.firstOrNull { it.name == stored } ?: GridViewType.Normal
    }

    protected open fun saveViewType(viewType: GridViewType) {
        val normalKey = viewTypePrefKey ?: return
        val key = if (isDeviceFoldable() && resources.isTablet && viewTypeFoldablePrefKey != null) {
            viewTypeFoldablePrefKey!!
        } else {
            normalKey
        }
        sharedPreferences.edit { putString(key, viewType.name) }
        layoutPrefsVersion++
    }

    protected open fun onShuffleClicked() {}

    protected open fun onShuffleLongClick(): Boolean {
        var shuffleModeFragment = whichFragment<ShuffleModeFragment>("SHUFFLE_MODE")
        if (shuffleModeFragment == null) {
            shuffleModeFragment = ShuffleModeFragment()
            shuffleModeFragment.show(childFragmentManager, "SHUFFLE_MODE")
            return true
        }
        return false
    }

    protected open fun onPrepareTabMenu(menu: Menu) {}

    protected open fun onTabMenuItemSelected(item: MenuItem): Boolean = false

    protected fun showTabMenu() {
        val fragmentActivity = activity ?: return
        MenuBottomSheetDialog.show(
            fragmentManager = fragmentActivity.supportFragmentManager,
            menuRes = R.menu.menu_library,
            onPrepareMenu = { menu ->
                prepareBaseTabMenu(menu)
                onPrepareTabMenu(menu)
            },
            onMenuItemSelected = { item ->
                handleTabMenuItemSelected(item)
            }
        )
    }

    private fun prepareBaseTabMenu(menu: Menu) {
        val viewTypeItem = menu.findItem(R.id.action_view_type)
        if (viewTypeItem != null) {
            viewTypeItem.isVisible = showViewTypeOption && isGridMode
            viewTypeItem.subMenu?.findItem(currentViewType.itemId)?.isChecked = true
        }
        menu.findItem(R.id.action_grid_size)?.let { gridItem ->
            if (resources.isLandscape) {
                gridItem.setTitle(R.string.action_grid_size_land)
            }
            gridItem.subMenu?.let { subMenu ->
                setUpGridSizeMenu(subMenu)
            }
        }
    }

    private fun setUpGridSizeMenu(gridSizeMenu: Menu) {
        when (currentGridSize) {
            1 -> gridSizeMenu.findItem(R.id.action_grid_size_1)?.isChecked = true
            2 -> gridSizeMenu.findItem(R.id.action_grid_size_2)?.isChecked = true
            3 -> gridSizeMenu.findItem(R.id.action_grid_size_3)?.isChecked = true
            4 -> gridSizeMenu.findItem(R.id.action_grid_size_4)?.isChecked = true
            5 -> gridSizeMenu.findItem(R.id.action_grid_size_5)?.isChecked = true
            6 -> gridSizeMenu.findItem(R.id.action_grid_size_6)?.isChecked = true
            7 -> gridSizeMenu.findItem(R.id.action_grid_size_7)?.isChecked = true
            8 -> gridSizeMenu.findItem(R.id.action_grid_size_8)?.isChecked = true
        }
        val max = maxGridSize
        if (max < 8) gridSizeMenu.findItem(R.id.action_grid_size_8)?.isVisible = false
        if (max < 7) gridSizeMenu.findItem(R.id.action_grid_size_7)?.isVisible = false
        if (max < 6) gridSizeMenu.findItem(R.id.action_grid_size_6)?.isVisible = false
        if (max < 5) gridSizeMenu.findItem(R.id.action_grid_size_5)?.isVisible = false
        if (max < 4) gridSizeMenu.findItem(R.id.action_grid_size_4)?.isVisible = false
        if (max < 3) gridSizeMenu.findItem(R.id.action_grid_size_3)?.isVisible = false
        if (max < 2) gridSizeMenu.findItem(R.id.action_grid_size_2)?.isVisible = false
    }

    private fun handleTabMenuItemSelected(item: MenuItem): Boolean {
        if (onTabMenuItemSelected(item)) return true

        val selectedViewType = GridViewType.entries.firstOrNull { it.itemId == item.itemId }
        if (selectedViewType != null) {
            saveViewType(selectedViewType)
            return true
        }

        val gridSizeSelection = when (item.itemId) {
            R.id.action_grid_size_1 -> 1
            R.id.action_grid_size_2 -> 2
            R.id.action_grid_size_3 -> 3
            R.id.action_grid_size_4 -> 4
            R.id.action_grid_size_5 -> 5
            R.id.action_grid_size_6 -> 6
            R.id.action_grid_size_7 -> 7
            R.id.action_grid_size_8 -> 8
            else -> 0
        }
        if (gridSizeSelection > 0) {
            saveGridSize(gridSizeSelection)
            return true
        }

        return when (item.itemId) {
            R.id.action_shuffle -> {
                onShuffleClicked()
                true
            }
            R.id.action_shuffle_advanced -> {
                onShuffleLongClick()
                true
            }
            R.id.action_import_playlist -> {
                ImportPlaylistDialog().show(childFragmentManager, "IMPORT_PLAYLIST")
                true
            }
            else -> false
        }
    }

    protected fun showItemMenu(
        @MenuRes menuRes: Int,
        onPrepareMenu: ((Menu) -> Unit)? = null,
        onMenuItemSelected: (MenuItem) -> Boolean
    ) {
        val fragmentActivity = activity ?: return
        MenuBottomSheetDialog.show(
            fragmentManager = fragmentActivity.supportFragmentManager,
            menuRes = menuRes,
            onPrepareMenu = onPrepareMenu,
            onMenuItemSelected = onMenuItemSelected
        )
    }

    protected fun showSelectionMenu(
        @MenuRes menuRes: Int = R.menu.menu_media_selection,
        onMenuItemSelected: (MenuItem) -> Boolean,
        onHandled: () -> Unit
    ) {
        val fragmentActivity = activity ?: return
        MenuBottomSheetDialog.show(
            fragmentManager = fragmentActivity.supportFragmentManager,
            menuRes = menuRes,
            onPrepareMenu = { menu ->
                menu.findItem(R.id.action_multi_select_adapter_check_all)?.isVisible = false
            },
            onMenuItemSelected = { item ->
                val handled = onMenuItemSelected(item)
                onHandled()
                handled
            }
        )
    }

    protected fun showDetailFragment(fragment: Fragment, key: String) {
        if (!isMasterDetailActive || !isAdded) return
        val existing = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)
        if (selectedDetailKeyState == key && existing != null) {
            return
        }
        selectedDetailKeyState = key
        fragment.arguments = (fragment.arguments ?: Bundle()).apply {
            putBoolean(MasterDetailHost.EXTRA_EMBEDDED_DETAIL, true)
        }
        val container = view?.findViewById<View>(R.id.detail_fragment_container)
        if (container == null) {
            pendingDetailFragment = fragment to key
            return
        }
        pendingDetailFragment = null
        childFragmentManager.beginTransaction()
            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            .replace(R.id.detail_fragment_container, fragment, DETAIL_FRAGMENT_TAG)
            .commitAllowingStateLoss()
    }

    protected fun onDetailContainerAttached(container: FragmentContainerView) {
        val pending = pendingDetailFragment ?: return
        if (!isAdded || !isMasterDetailActive) return
        if (container.id != R.id.detail_fragment_container) return
        pendingDetailFragment = null
        val (fragment, key) = pending
        selectedDetailKeyState = key
        childFragmentManager.beginTransaction()
            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            .replace(R.id.detail_fragment_container, fragment, DETAIL_FRAGMENT_TAG)
            .commitAllowingStateLoss()
    }

    override fun clearDetailFragment() {
        selectedDetailKeyState = null
        pendingDetailFragment = null
        removeEmbeddedDetailFragment()
    }

    protected fun removeEmbeddedDetailFragment() {
        if (!isAdded) return
        childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { existing ->
            childFragmentManager.beginTransaction()
                .remove(existing)
                .commitAllowingStateLoss()
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    companion object {
        private const val DETAIL_FRAGMENT_TAG = "master_detail_pane"
        private const val STATE_SELECTED_DETAIL_KEY = "state_selected_detail_key"
    }
}
