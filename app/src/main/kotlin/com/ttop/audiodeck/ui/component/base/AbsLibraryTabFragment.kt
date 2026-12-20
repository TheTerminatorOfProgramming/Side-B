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
import android.view.ViewGroup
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
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.ui.component.compose.resolveEffectiveGridSize
import com.ttop.audiodeck.ui.component.compose.resolveMaxGridSize
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.component.menu.MenuSectionSpec
import com.ttop.audiodeck.ui.dialogs.playlists.ImportPlaylistDialog
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.screen.other.ShuffleModeFragment
import com.ttop.audiodeck.util.IGNORE_ARTICLES_WHEN_SORTING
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
    @get:StringRes
    open val tabMenuTitleRes: Int = R.string.menu_label
    open val masterDetailGridSizeKey: String? = null
    @get:StringRes
    open val emptyMessageRes: Int = R.string.empty_label

    protected open val showGridSizeOption: Boolean = false
    protected open val showIgnoreArticlesOption: Boolean = true
    protected open val gridSizePrefKey: String? = null
    protected open val gridSizeFoldablePrefKey: String? = null

    protected var selectedDetailKeyState by mutableStateOf<String?>(null)
    protected var navRailExpandedState by mutableStateOf(Preferences.navRailExpanded)
    protected var scrollToTopTrigger by mutableIntStateOf(0)
    protected var clearSelectionTrigger by mutableIntStateOf(0)
    protected var layoutPrefsVersion by mutableIntStateOf(0)
    protected var sortPrefsVersion by mutableIntStateOf(0)
    protected var detailContainerVersion by mutableIntStateOf(0)

    private var pendingDetailFragment: Pair<Fragment, String>? = null
    private var activeDetailFragment: Fragment? = null

    protected val isMasterDetailActive: Boolean
        get() = supportsMasterDetail && resources.isTablet

    override val handlesEmbeddedDetailMenu: Boolean
        get() = isMasterDetailActive

    protected open val defaultGridSize: Int
        get() = if (isMasterDetailActive) 1 else resources.getInteger(R.integer.default_list_columns)

    protected open val maxGridSize: Int
        get() = resolveMaxGridSize(
            isMasterDetailActive = isMasterDetailActive,
            isLandscape = resources.isLandscape,
            defaultMaxColumns = resources.getInteger(R.integer.max_columns)
        )

    protected val currentGridSize: Int
        get() {
            layoutPrefsVersion
            if (!showGridSizeOption) {
                return resolveEffectiveGridSize(defaultGridSize, maxGridSize)
            }
            val saved = if (isMasterDetailActive && masterDetailGridSizeKey != null) {
                sharedPreferences.getInt(masterDetailGridSizeKey, defaultGridSize)
            } else {
                getSavedGridSize()
            }
            return resolveEffectiveGridSize(saved, maxGridSize)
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
        Preferences.registerOnSharedPreferenceChangeListener(this)

        removeEmbeddedDetailFragment(immediate = true)
        if (!isMasterDetailActive) {
            if (!supportsMasterDetail) {
                selectedDetailKeyState = null
            }
        } else {
            peekMasterDetailHandoff()?.let { handoff ->
                val resolvedKey = resolveDetailKeyFromHandoff(handoff)
                if (resolvedKey != null) {
                    selectedDetailKeyState = resolvedKey
                    clearMasterDetailHandoff()
                }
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
        if (activity?.isChangingConfigurations != true) {
            clearSelectionTrigger++
        }
    }

    override fun onDestroyView() {
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        removeEmbeddedDetailFragment(immediate = true)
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
            IGNORE_ARTICLES_WHEN_SORTING -> sortPrefsVersion++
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

    private fun activeEmbeddedDetailMenuProvider(): EmbeddedDetailMenuProvider? {
        if (!isAdded || !isMasterDetailActive) return null
        val detail = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)
        return if (detail != null && detail.isAdded) detail as? EmbeddedDetailMenuProvider else null
    }

    protected fun showTabMenu() {
        if (!isAdded) return
        if (activeEmbeddedDetailMenuProvider() != null) {
            MenuBottomSheetDialog.showSectionsForHost(
                host = this,
                sections = listOf(
                    MenuSectionSpec(
                        titleProvider = { host ->
                            host.activeEmbeddedDetailMenuProvider()?.detailMenuTitle
                        },
                        menuResProvider = { host ->
                            host.activeEmbeddedDetailMenuProvider()?.detailMenuRes ?: 0
                        },
                        onPrepareMenu = { host, menu ->
                            host.activeEmbeddedDetailMenuProvider()?.prepareDetailMenu(menu)
                        },
                        onMenuItemSelected = { host, item ->
                            host.activeEmbeddedDetailMenuProvider()?.selectDetailMenuItem(item) == true
                        }
                    ),
                    MenuSectionSpec(
                        titleProvider = { host -> host.getString(host.tabMenuTitleRes) },
                        menuResProvider = { R.menu.menu_library },
                        onPrepareMenu = { host, menu ->
                            host.prepareBaseTabMenu(menu)
                            host.onPrepareTabMenu(menu)
                        },
                        onMenuItemSelected = { host, item ->
                            host.handleTabMenuItemSelected(item)
                        }
                    )
                )
            )
            return
        }
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_library,
            onPrepareMenu = { host, menu ->
                host.prepareBaseTabMenu(menu)
                host.onPrepareTabMenu(menu)
            },
            onMenuItemSelected = { host, item ->
                host.handleTabMenuItemSelected(item)
            }
        )
    }

    private fun prepareBaseTabMenu(menu: Menu) {
        if (showGridSizeOption) {
            menu.findItem(R.id.action_grid_size)?.let { gridItem ->
                if (resources.isLandscape) {
                    gridItem.setTitle(R.string.action_grid_size_land)
                }
                gridItem.subMenu?.let { subMenu ->
                    setUpGridSizeMenu(subMenu)
                }
            }
        } else {
            menu.removeItem(R.id.action_grid_size)
        }

        if (showIgnoreArticlesOption) {
            menu.findItem(R.id.action_ignore_articles)?.apply {
                isCheckable = true
                isChecked = Preferences.ignoreArticlesWhenSorting
            }
        } else {
            menu.removeItem(R.id.action_ignore_articles)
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
            if (!showGridSizeOption) {
                return true
            }
            saveGridSize(gridSizeSelection)
            return true
        }

        return when (item.itemId) {
            R.id.action_ignore_articles -> {
                val isChecked = !Preferences.ignoreArticlesWhenSorting
                Preferences.ignoreArticlesWhenSorting = isChecked
                item.isChecked = isChecked
                sortPrefsVersion++
                reloadLibraryForSortPreferenceChange()
                true
            }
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

    private fun reloadLibraryForSortPreferenceChange() {
        libraryViewModel.forceReload(ReloadType.Songs)
        libraryViewModel.forceReload(ReloadType.Albums)
        libraryViewModel.forceReload(ReloadType.Artists)
        libraryViewModel.forceReload(ReloadType.Genres)
        libraryViewModel.forceReload(ReloadType.Playlists)
        libraryViewModel.forceReload(ReloadType.Folders)
    }

    protected fun <T : AbsLibraryTabFragment> T.showHostItemMenu(
        @MenuRes menuRes: Int,
        onPrepareMenu: ((T, Menu) -> Unit)? = null,
        onMenuItemSelected: (T, MenuItem) -> Boolean
    ) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = menuRes,
            onPrepareMenu = onPrepareMenu,
            onMenuItemSelected = onMenuItemSelected
        )
    }

    protected fun <T : AbsLibraryTabFragment> T.showHostSelectionMenu(
        @MenuRes menuRes: Int = R.menu.menu_media_selection,
        onMenuItemSelected: (T, MenuItem) -> Boolean
    ) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = menuRes,
            onPrepareMenu = { _, menu ->
                menu.findItem(R.id.action_multi_select_adapter_check_all)?.isVisible = false
            },
            onMenuItemSelected = { host, item ->
                val handled = onMenuItemSelected(host, item)
                host.clearSelectionTrigger++
                handled
            }
        )
    }

    internal open fun resolveDetailKeyFromHandoff(handoff: MasterDetailHandoff): String? = null

    protected fun showDetailFragment(fragment: Fragment, key: String) {
        if (!isMasterDetailActive || !isAdded) return
        val existing = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)
        val container = view?.findViewById<ViewGroup>(R.id.detail_fragment_container)
        val isAttachedToCurrentContainer = existing != null &&
            container != null &&
            existing.view?.parent === container
        if (selectedDetailKeyState == key && isAttachedToCurrentContainer) {
            return
        }
        selectedDetailKeyState = key
        fragment.arguments = (fragment.arguments ?: Bundle()).apply {
            putBoolean(MasterDetailHost.EXTRA_EMBEDDED_DETAIL, true)
        }
        if (container == null || !container.isAttachedToWindow) {
            pendingDetailFragment = fragment to key
            return
        }
        pendingDetailFragment = null
        commitDetailFragment(container, fragment)
    }

    protected fun onDetailContainerAttached(container: FragmentContainerView) {
        container.post {
            if (!isAdded || !isMasterDetailActive) return@post
            if (container.id != R.id.detail_fragment_container || !container.isAttachedToWindow) {
                return@post
            }
            if (view?.findViewById<ViewGroup>(R.id.detail_fragment_container) !== container) {
                return@post
            }
            val pending = pendingDetailFragment
            if (pending != null) {
                pendingDetailFragment = null
                val (fragment, key) = pending
                selectedDetailKeyState = key
                commitDetailFragment(container, fragment)
                return@post
            }
            val existingView = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.view
            if (existingView != null && existingView.parent !== container) {
                removeEmbeddedDetailFragment()
            }
            detailContainerVersion++
        }
    }

    private fun commitDetailFragment(container: ViewGroup, fragment: Fragment) {
        if (!isAdded || childFragmentManager.isDestroyed) return
        val toRemove = linkedSetOf<Fragment>()
        activeDetailFragment?.let { toRemove += it }
        childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { toRemove += it }
        childFragmentManager.findFragmentById(container.id)?.let { toRemove += it }
        activeDetailFragment = fragment
        childFragmentManager.beginTransaction().apply {
            setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            toRemove.forEach { existing ->
                if (existing !== fragment) {
                    remove(existing)
                }
            }
            add(container, fragment, DETAIL_FRAGMENT_TAG)
        }.commitAllowingStateLoss()
    }

    override fun clearDetailFragment() {
        selectedDetailKeyState = null
        pendingDetailFragment = null
        removeEmbeddedDetailFragment()
    }

    protected fun removeEmbeddedDetailFragment(immediate: Boolean = false) {
        pendingDetailFragment = null
        if (!isAdded || childFragmentManager.isDestroyed) {
            activeDetailFragment = null
            return
        }
        val toRemove = linkedSetOf<Fragment>()
        activeDetailFragment?.let { toRemove += it }
        childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { toRemove += it }
        childFragmentManager.findFragmentById(R.id.detail_fragment_container)?.let { toRemove += it }
        activeDetailFragment = null
        if (toRemove.isEmpty()) return
        val transaction = childFragmentManager.beginTransaction()
        toRemove.forEach { existing ->
            transaction.remove(existing)
        }
        if (immediate) {
            transaction.commitNowAllowingStateLoss()
        } else {
            transaction.commitAllowingStateLoss()
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    companion object {
        private const val DETAIL_FRAGMENT_TAG = "master_detail_pane"
        private const val STATE_SELECTED_DETAIL_KEY = "state_selected_detail_key"
    }
}
