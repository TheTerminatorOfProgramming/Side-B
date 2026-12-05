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

package com.ttop.audiodeck.ui.screen.settings

import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothManager
import android.os.ParcelUuid
import android.content.Intent
import android.content.Context
import androidx.core.content.getSystemService
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.annotation.XmlRes
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.NestedScrollView
import androidx.core.widget.doAfterTextChanged
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import com.ttop.audiodeck.ui.component.preferences.dialog.MultiSelectionDialog
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceScreen
import org.xmlpull.v1.XmlPullParser
import androidx.preference.SwitchPreferenceCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import com.ttop.audiodeck.ui.adapters.preference.SafePreferenceAdapter
import coil3.SingletonImageLoader
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.network.ScrobblingService
import com.ttop.audiodeck.databinding.FragmentSettingsBinding
import com.ttop.audiodeck.util.HIDE_SEARCH_BAR
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.dp
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.navigation.findActivityNavController
import com.ttop.audiodeck.extensions.requestContext
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.performHapticFeedbackForSwitch
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.utilities.dateStr
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.preferences.TwoButtonPreference
import com.ttop.audiodeck.ui.component.preferences.ProgressIndicatorPreference
import com.ttop.audiodeck.ui.component.preferences.SeekBarWithButtonPreference
import com.ttop.audiodeck.ui.component.preferences.ThemePreference
import com.ttop.audiodeck.ui.component.preferences.dialog.CategoriesPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.ClearQueueActionPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingExtraInfoPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingScreenPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.SingleSelectionDialog
import com.ttop.audiodeck.ui.dialogs.library.LibraryFoldersDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.ui.screen.backup.BackupActivity
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.scrobbling.ScrobblingServiceLoginFragment
import com.ttop.audiodeck.ui.screen.update.UpdateSearchResult
import com.ttop.audiodeck.ui.screen.update.UpdateViewModel
import com.ttop.audiodeck.util.ALWAYS_SHOW_LYRICS
import com.ttop.audiodeck.util.ARTIST_SEPARATORS
import com.ttop.audiodeck.util.ARTIST_SPLIT_WHITELIST
import com.ttop.audiodeck.util.SPLIT_MULTI_ARTISTS
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE
import com.ttop.audiodeck.util.CHOOSE_LIBRARY_FOLDERS
import com.ttop.audiodeck.util.CLEAR_QUEUE_ON_COMPLETION
import com.ttop.audiodeck.util.CROSSFADE_DURATION
import com.ttop.audiodeck.util.CUSTOM_HIGHLIGHT
import com.ttop.audiodeck.util.CUSTOM_PRIMARY
import com.ttop.audiodeck.util.CUSTOM_SURFACE
import com.ttop.audiodeck.util.DISPLAY_EXTRA_INFO
import com.ttop.audiodeck.util.ENABLE_CROSSFADE
import com.ttop.audiodeck.util.ENABLE_EXPERIMENTAL
import com.ttop.audiodeck.util.ENABLE_PAUSE_FADE
import com.ttop.audiodeck.util.ENABLE_SCROLLING_TEXT
import com.ttop.audiodeck.util.EXTRA_INFO
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.IGNORE_ARTICLES_WHEN_SORTING
import com.ttop.audiodeck.util.IGNORE_MEDIA_STORE
import com.ttop.audiodeck.util.LASTFM_LOGIN
import com.ttop.audiodeck.util.LIBRARY_CATEGORIES
import com.ttop.audiodeck.util.LISTENBRAINZ_LOGIN
import com.ttop.audiodeck.util.MARK_INSTRUMENTAL_TRACKS_BY_TITLE
import com.ttop.audiodeck.util.MINI_PLAYER_ALBUM_COLORS
import com.ttop.audiodeck.util.MP3_INDEX_SEEKING
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN
import com.ttop.audiodeck.util.ON_CLEAR_QUEUE_ACTION
import com.ttop.audiodeck.util.OPEN_PLAYER_ON_LAUNCH
import com.ttop.audiodeck.util.AUTO_LAUNCH_CAR_BT_DEVICE
import com.ttop.audiodeck.util.AUTO_LAUNCH_CAR_MODE
import com.ttop.audiodeck.util.AUTO_LAUNCH_DESK_MODE
import com.ttop.audiodeck.util.PLAY_ON_BLUETOOTH_CONNECT
import com.ttop.audiodeck.util.PREFERRED_BLUETOOTH_DEVICE
import com.ttop.audiodeck.util.PREFERRED_IMAGE_SIZE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.RERUN_ONBOARD_AFTER_UPDATE
import com.ttop.audiodeck.util.ROTATION_LOCK
import com.ttop.audiodeck.util.UNIFIED_NPS
import com.ttop.audiodeck.util.USE_APP_BROWSER
import com.ttop.audiodeck.util.USE_CUSTOM_FONT
import com.ttop.audiodeck.util.USE_FOLDER_ART
import com.ttop.audiodeck.util.VOICE_SEARCH_DEFAULT
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.getValue

/**
 * @author Christians M. A. (mardous)
 */
class SettingsFragment : AbsMainActivityFragment(R.layout.fragment_settings),
    SharedPreferences.OnSharedPreferenceChangeListener {

    companion object {
        private const val KEY_SELECTED_CATEGORY_ID = "key_selected_category_id"
        private const val KEY_SEARCH_QUERY = "key_search_query"
    }

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private var currentSelectedIndex = 0
    private var selectedCategoryId: String? = null
    private var currentSearchQuery: String = ""
    private var currentRootBottomMargin: Int = -1
    private var latestWindowLayoutInfo: WindowLayoutInfo? = null
    private var isUpdatingSearchField = false

    private val isTwoPaneLayout: Boolean
        get() = _binding?.settingsCategoryList != null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSettingsBinding.bind(view)
        preferences.registerOnSharedPreferenceChangeListener(this)

        if (savedInstanceState != null) {
            selectedCategoryId = savedInstanceState.getString(KEY_SELECTED_CATEGORY_ID)
            currentSearchQuery = savedInstanceState.getString(KEY_SEARCH_QUERY).orEmpty()
        }

        binding.bottomSearchCard.isVisible = !Preferences.hideSearchBar

        isUpdatingSearchField = true
        if (binding.searchEditText.text?.toString().orEmpty() != currentSearchQuery) {
            binding.searchEditText.setText(currentSearchQuery)
        }
        isUpdatingSearchField = false
        binding.clearSearchButton.isVisible = currentSearchQuery.isNotEmpty()

        binding.clearSearchButton.setOnClickListener {
            it.performHapticFeedback()
            binding.searchEditText.text?.clear()
        }

        binding.searchEditText.doAfterTextChanged { text ->
            if (isUpdatingSearchField) return@doAfterTextChanged
            val rawText = text?.toString().orEmpty()
            binding.clearSearchButton.isVisible = rawText.isNotEmpty()
            val q = rawText.trim().lowercase()
            currentSearchQuery = q
            applySearchQuery(q)
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomSearchCard) { v, windowInsets ->
            val imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            val systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val baseMargin = 16.dp(requireContext())
            val appliedRootMargin = currentRootBottomMargin.coerceAtLeast(0)
            val targetBottom = maxOf(imeInsets.bottom - appliedRootMargin, systemBars.bottom) + baseMargin
            v.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = targetBottom
            }
            windowInsets
        }

        materialSharedAxis(view)

        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val statusBars = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
            val horiz = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val isRtl = v.layoutDirection == View.LAYOUT_DIRECTION_RTL
            val leftPad = if (resources.isTablet && !isRtl) 0 else horiz.left
            val rightPad = if (resources.isTablet && isRtl) 0 else horiz.right
            v.updatePadding(top = statusBars.top, left = leftPad, right = rightPad)
            windowInsets
        }

        if (isTwoPaneLayout) {
            setupTwoPaneSettings()
            observeFoldablePosture()
        } else {
            setupSinglePaneSettings()
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect {
                val targetMargin = if (resources.isTablet) {
                    if (playerViewModel.queue.isNotEmpty()) dip(R.dimen.mini_player_height) else 0
                } else {
                    if (playerViewModel.queue.isNotEmpty()) {
                        dip(R.dimen.bottom_nav_mini_player_height)
                    } else {
                        dip(R.dimen.bottom_nav_height)
                    }
                }
                if (currentRootBottomMargin != targetMargin) {
                    currentRootBottomMargin = targetMargin
                    view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                        bottomMargin = targetMargin
                    }
                    ViewCompat.requestApplyInsets(binding.bottomSearchCard)
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!isTwoPaneLayout) {
            val currentFragment = childFragmentManager.findFragmentById(R.id.contentFrame)
            if (currentFragment is PreferenceScreenFragment) {
                currentFragment.getVisibleCategoryId(getCategoriesList())?.let { visibleId ->
                    selectedCategoryId = visibleId
                }
            }
        }
        outState.putString(KEY_SELECTED_CATEGORY_ID, selectedCategoryId)
        outState.putString(KEY_SEARCH_QUERY, currentSearchQuery)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            ENABLE_EXPERIMENTAL -> requireActivity().recreate()
            HIDE_SEARCH_BAR -> {
                _binding?.bottomSearchCard?.isVisible = !Preferences.hideSearchBar
                val currentFragment = childFragmentManager.findFragmentById(R.id.contentFrame)
                if (currentFragment is PreferenceScreenFragment) {
                    currentFragment.updateListPadding()
                }
            }
        }
    }

    private fun getCategoriesList(): List<SettingsCategory> {
        return buildList {
            add(SettingsCategory("library", R.string.library_title, R.xml.preferences_screen_library))
            add(SettingsCategory("artists", R.string.artists_title, R.xml.preferences_screen_artists))
            add(SettingsCategory("now_playing", R.string.now_playing_title, R.xml.preferences_screen_now_playing))
            add(SettingsCategory("playback", R.string.playback_title, R.xml.preferences_screen_playback))
            add(SettingsCategory("connectivity", R.string.connectivity_title, R.xml.preferences_screen_connectivity))
            add(SettingsCategory("lyrics", R.string.lyrics_preferences_title, R.xml.preferences_screen_lyrics))
            add(SettingsCategory("metadata", R.string.images_header, R.xml.preferences_screen_metadata))
            add(SettingsCategory("network", R.string.network_title, R.xml.preferences_screen_network))
            add(SettingsCategory("advanced", R.string.advanced_title, R.xml.preferences_screen_advanced))
            if (Preferences.enableExperimentalSettings) {
                add(SettingsCategory("experimental", R.string.experimental_title, R.xml.preferences_screen_experimental))
            }
            add(SettingsCategory("update", R.string.update_title, R.xml.preferences_screen_update))
            add(SettingsCategory("about", R.string.help_header, R.xml.preferences_screen_about))
        }
    }

    private fun setupSinglePaneSettings() {
        val currentFragment = childFragmentManager.findFragmentById(R.id.contentFrame)
        val scrollToTitleRes = selectedCategoryId?.let { id ->
            getCategoriesList().firstOrNull { it.id == id }?.titleRes ?: 0
        } ?: 0

        if (currentFragment !is PreferenceScreenFragment || currentFragment.isSingleCategoryMode) {
            childFragmentManager.beginTransaction()
                .replace(
                    R.id.contentFrame,
                    PreferenceScreenFragment.newSinglePaneInstance(
                        scrollToCategoryTitleRes = scrollToTitleRes,
                        initialSearchQuery = currentSearchQuery
                    )
                )
                .commit()
        } else if (currentSearchQuery.isNotEmpty()) {
            currentFragment.filterPreferences(currentSearchQuery)
        }
    }

    private fun setupTwoPaneSettings() {
        val categoryContainer = _binding?.settingsCategoryList ?: return
        categoryContainer.removeAllViews()

        val categories = getCategoriesList()
        if (categories.isEmpty()) return

        val restoredIndex = selectedCategoryId?.let { id ->
            categories.indexOfFirst { it.id == id }
        } ?: -1
        currentSelectedIndex = if (restoredIndex in categories.indices) restoredIndex else 0
        val selectedCategory = categories[currentSelectedIndex]
        selectedCategoryId = selectedCategory.id

        val inflater = LayoutInflater.from(requireContext())
        categories.forEachIndexed { index, category ->
            val itemView = inflater.inflate(R.layout.item_settings_category, categoryContainer, false) as TextView
            itemView.text = getString(category.titleRes)
            itemView.isActivated = (index == currentSelectedIndex)

            itemView.setOnClickListener {
                itemView.performHapticFeedback()
                if (currentSelectedIndex != index) {
                    selectCategory(index, categories, currentSearchQuery)
                }
            }
            categoryContainer.addView(itemView)
        }

        scrollCategoryIntoView(currentSelectedIndex)
        updateCategoryMatchStates(categories, currentSearchQuery)

        val currentFragment = childFragmentManager.findFragmentById(R.id.contentFrame)
        if (currentFragment !is PreferenceScreenFragment ||
            currentFragment.preferenceXmlRes != selectedCategory.xmlRes
        ) {
            loadPreferenceFragment(selectedCategory.xmlRes, currentSearchQuery)
        } else if (currentSearchQuery.isNotEmpty()) {
            currentFragment.filterPreferences(currentSearchQuery)
        }
    }

    private fun selectCategory(index: Int, categories: List<SettingsCategory>, query: String) {
        val categoryContainer = _binding?.settingsCategoryList ?: return
        if (index !in categories.indices) return

        val prevView = categoryContainer.getChildAt(currentSelectedIndex)
        prevView?.isActivated = false

        currentSelectedIndex = index
        val selectedCategory = categories[index]
        selectedCategoryId = selectedCategory.id

        val newView = categoryContainer.getChildAt(index)
        newView?.isActivated = true
        scrollCategoryIntoView(index)
        loadPreferenceFragment(selectedCategory.xmlRes, query)
    }

    private fun scrollCategoryIntoView(index: Int) {
        val categoryPane: NestedScrollView = _binding?.categoryPane ?: return
        val categoryContainer = _binding?.settingsCategoryList ?: return
        val targetView = categoryContainer.getChildAt(index) ?: return
        categoryPane.post {
            val viewTop = targetView.top
            val viewBottom = targetView.bottom
            val scrollY = categoryPane.scrollY
            val visibleHeight = categoryPane.height
            if (visibleHeight > 0 && (viewTop < scrollY || viewBottom > scrollY + visibleHeight)) {
                categoryPane.smoothScrollTo(0, (viewTop - visibleHeight / 3).coerceAtLeast(0))
            }
        }
    }

    private fun applySearchQuery(q: String) {
        if (isTwoPaneLayout) {
            val categories = getCategoriesList()
            val matchingIndices = updateCategoryMatchStates(categories, q)

            if (q.isNotEmpty() && currentSelectedIndex !in matchingIndices && matchingIndices.isNotEmpty()) {
                selectCategory(matchingIndices.first(), categories, q)
                return
            }
        }

        val currentFragment = childFragmentManager.findFragmentById(R.id.contentFrame)
        if (currentFragment is PreferenceScreenFragment) {
            currentFragment.filterPreferences(q)
        }
    }

    private fun updateCategoryMatchStates(categories: List<SettingsCategory>, q: String): Set<Int> {
        val categoryContainer = _binding?.settingsCategoryList ?: return emptySet()
        val ctx = context ?: return emptySet()
        val matchingIndices = linkedSetOf<Int>()

        categories.forEachIndexed { index, category ->
            val matches = q.isEmpty() ||
                getString(category.titleRes).lowercase().contains(q) ||
                categoryContainsQuery(ctx, category.xmlRes, q)
            if (matches) {
                matchingIndices.add(index)
            }
            categoryContainer.getChildAt(index)?.alpha = if (q.isEmpty() || matches) 1f else 0.35f
        }
        return matchingIndices
    }

    private fun observeFoldablePosture() {
        val twoPaneContainer = _binding?.twoPaneContainer ?: return
        twoPaneContainer.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if ((right - left) != (oldRight - oldLeft)) {
                updateTwoPaneGeometry()
            }
        }
        twoPaneContainer.post { updateTwoPaneGeometry() }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            WindowInfoTracker.getOrCreate(requireActivity())
                .windowLayoutInfo(requireActivity())
                .collect { layoutInfo ->
                    latestWindowLayoutInfo = layoutInfo
                    updateTwoPaneGeometry()
                }
        }
    }

    private fun updateTwoPaneGeometry() {
        val container = _binding?.twoPaneContainer ?: return
        val categoryPane = _binding?.categoryPane ?: return
        val dividerContainer = _binding?.paneDividerContainer ?: return
        val containerWidth = container.width
        if (containerWidth <= 0) return

        val ctx = context ?: return
        val minLeftPane = 176.dp(ctx)
        val maxFlatLeftPane = 260.dp(ctx)
        val minRightPane = 240.dp(ctx)
        val defaultDividerWidth = 2.dp(ctx)

        val verticalFold = latestWindowLayoutInfo?.displayFeatures
            ?.filterIsInstance<FoldingFeature>()
            ?.firstOrNull { it.orientation == FoldingFeature.Orientation.VERTICAL }

        val targetLeftWidth: Int
        val targetDividerWidth: Int

        if (verticalFold != null &&
            (verticalFold.isSeparating || verticalFold.state == FoldingFeature.State.HALF_OPENED)
        ) {
            val location = IntArray(2)
            container.getLocationInWindow(location)
            val containerLeftInWindow = location[0]
            val isRtl = container.layoutDirection == View.LAYOUT_DIRECTION_RTL
            val startPaneToFold = if (isRtl) {
                (containerLeftInWindow + containerWidth) - verticalFold.bounds.right
            } else {
                verticalFold.bounds.left - containerLeftInWindow
            }
            val foldWidth = verticalFold.bounds.width().coerceAtLeast(defaultDividerWidth)
            val remainingEndPane = containerWidth - startPaneToFold - foldWidth

            if (startPaneToFold >= minLeftPane && remainingEndPane >= minRightPane) {
                targetLeftWidth = startPaneToFold
                targetDividerWidth = foldWidth
            } else {
                targetLeftWidth = computeResponsiveLeftPaneWidth(
                    containerWidth,
                    minLeftPane,
                    maxFlatLeftPane,
                    minRightPane
                )
                targetDividerWidth = defaultDividerWidth
            }
        } else {
            targetLeftWidth = computeResponsiveLeftPaneWidth(
                containerWidth,
                minLeftPane,
                maxFlatLeftPane,
                minRightPane
            )
            targetDividerWidth = defaultDividerWidth
        }

        if (categoryPane.layoutParams.width != targetLeftWidth) {
            categoryPane.updateLayoutParams { width = targetLeftWidth }
        }
        if (dividerContainer.layoutParams.width != targetDividerWidth) {
            dividerContainer.updateLayoutParams { width = targetDividerWidth }
        }
    }

    private fun computeResponsiveLeftPaneWidth(
        containerWidth: Int,
        minLeftPane: Int,
        maxFlatLeftPane: Int,
        minRightPane: Int
    ): Int {
        val safeMax = minOf(maxFlatLeftPane, (containerWidth - minRightPane).coerceAtLeast(minLeftPane))
        return (containerWidth * 0.30f).toInt().coerceIn(minLeftPane, safeMax)
    }

    private fun categoryContainsQuery(context: Context, @XmlRes xmlRes: Int, q: String): Boolean {
        val parser = context.resources.getXml(xmlRes)
        try {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    for (i in 0 until parser.attributeCount) {
                        val attrName = parser.getAttributeName(i)
                        if (attrName == "title" || attrName == "summary") {
                            val attrValue = parser.getAttributeValue(i)
                            val resolvedText = if (attrValue.startsWith("@")) {
                                try {
                                    context.getString(attrValue.substring(1).toInt())
                                } catch (_: Exception) {
                                    attrValue
                                }
                            } else {
                                attrValue
                            }
                            if (resolvedText.lowercase().contains(q)) {
                                return true
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
        } finally {
            parser.close()
        }
        return false
    }

    private fun loadPreferenceFragment(@XmlRes xmlRes: Int, query: String = "") {
        childFragmentManager.beginTransaction()
            .replace(R.id.contentFrame, PreferenceScreenFragment.newInstance(xmlRes, query))
            .commit()
    }
}

data class SettingsCategory(
    val id: String,
    @StringRes val titleRes: Int,
    @XmlRes val xmlRes: Int
)

open class PreferenceScreenFragment : PreferenceFragmentCompat(),
    SharedPreferences.OnSharedPreferenceChangeListener {

    companion object {
        const val ARG_XML_RES = "arg_xml_res"
        const val ARG_SEARCH_QUERY = "arg_search_query"
        const val ARG_SCROLL_TO_CATEGORY_TITLE = "arg_scroll_to_category_title"

        fun newInstance(@XmlRes xmlRes: Int, initialSearchQuery: String = ""): PreferenceScreenFragment {
            return PreferenceScreenFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_XML_RES, xmlRes)
                    if (initialSearchQuery.isNotEmpty()) {
                        putString(ARG_SEARCH_QUERY, initialSearchQuery)
                    }
                }
            }
        }

        fun newSinglePaneInstance(
            @StringRes scrollToCategoryTitleRes: Int = 0,
            initialSearchQuery: String = ""
        ): PreferenceScreenFragment {
            return PreferenceScreenFragment().apply {
                arguments = Bundle().apply {
                    if (scrollToCategoryTitleRes != 0) {
                        putInt(ARG_SCROLL_TO_CATEGORY_TITLE, scrollToCategoryTitleRes)
                    }
                    if (initialSearchQuery.isNotEmpty()) {
                        putString(ARG_SEARCH_QUERY, initialSearchQuery)
                    }
                }
            }
        }
    }

    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val updateViewModel: UpdateViewModel by activityViewModel()

    private val preferences: SharedPreferences by inject()

    val preferenceXmlRes: Int by lazy {
        arguments?.getInt(ARG_XML_RES, 0) ?: 0
    }

    val isSingleCategoryMode: Boolean
        get() = preferenceXmlRes != 0

    @Suppress("UNCHECKED_CAST")
    override fun onCreateLayoutManager(): RecyclerView.LayoutManager {
        return LinearLayoutManager(requireContext())
    }

    override fun onCreateAdapter(preferenceScreen: PreferenceScreen): RecyclerView.Adapter<*> {
        val adapter = super.onCreateAdapter(preferenceScreen) as RecyclerView.Adapter<RecyclerView.ViewHolder>
        return SafePreferenceAdapter(adapter)
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        if (preferenceXmlRes != 0) {
            addPreferencesFromResource(preferenceXmlRes)
        } else {
            addPreferencesFromResource(R.xml.preferences_screen_library)
            addPreferencesFromResource(R.xml.preferences_screen_artists)
            addPreferencesFromResource(R.xml.preferences_screen_now_playing)
            addPreferencesFromResource(R.xml.preferences_screen_playback)
            addPreferencesFromResource(R.xml.preferences_screen_connectivity)
            addPreferencesFromResource(R.xml.preferences_screen_lyrics)
            addPreferencesFromResource(R.xml.preferences_screen_metadata)
            addPreferencesFromResource(R.xml.preferences_screen_network)
            addPreferencesFromResource(R.xml.preferences_screen_advanced)
            addPreferencesFromResource(R.xml.preferences_screen_experimental)
            addPreferencesFromResource(R.xml.preferences_screen_update)
            addPreferencesFromResource(R.xml.preferences_screen_about)
        }

        initiallyHiddenInXml.clear()
        recordStaticHiddenPreferences(preferenceScreen)
        applyConditionalVisibility()

        allPreferences.clear()
        cacheAllPreferences(preferenceScreen)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        preferences.registerOnSharedPreferenceChangeListener(this)
        setDivider(Color.TRANSPARENT.toDrawable())
        materialSharedAxis(view)
        preparePreferences()

        onUpdateNowPlayingScreen()
        onUpdateQueuePreferences()

        val parentView = parentFragment?.view
        val searchCard = parentView?.findViewById<View>(R.id.bottomSearchCard)
        searchCard?.animate()?.cancel()
        searchCard?.translationY = 0f

        updateListPadding()

        val initialQuery = arguments?.getString(ARG_SEARCH_QUERY).orEmpty()
        if (initialQuery.isNotEmpty()) {
            filterPreferences(initialQuery)
        } else if (savedInstanceState == null && !isSingleCategoryMode) {
            val scrollToTitleRes = arguments?.getInt(ARG_SCROLL_TO_CATEGORY_TITLE, 0) ?: 0
            if (scrollToTitleRes != 0) {
                scrollToCategoryTitle(getString(scrollToTitleRes))
            }
        }
    }

    fun getVisibleCategoryId(categories: List<SettingsCategory>): String? {
        if (isSingleCategoryMode) return null
        val recyclerView = listView ?: return null
        val layoutManager = recyclerView.layoutManager as? LinearLayoutManager ?: return null
        val firstVisiblePos = layoutManager.findFirstVisibleItemPosition()
        if (firstVisiblePos == RecyclerView.NO_POSITION) return null

        val positionCallback = recyclerView.adapter as? androidx.preference.PreferenceGroup.PreferencePositionCallback
            ?: return null

        var matchedCategoryTitle: String? = null
        var bestPos = -1
        for (i in 0 until preferenceScreen.preferenceCount) {
            val pref = preferenceScreen.getPreference(i)
            if (pref is PreferenceCategory && pref.isVisible) {
                val pos = positionCallback.getPreferenceAdapterPosition(pref)
                if (pos != RecyclerView.NO_POSITION && pos <= firstVisiblePos && pos >= bestPos) {
                    bestPos = pos
                    matchedCategoryTitle = pref.title?.toString()
                }
            }
        }
        if (matchedCategoryTitle == null) return null
        return categories.firstOrNull { getString(it.titleRes) == matchedCategoryTitle }?.id
    }

    private fun scrollToCategoryTitle(targetTitle: String) {
        val recyclerView = listView ?: return
        recyclerView.post {
            val positionCallback =
                recyclerView.adapter as? androidx.preference.PreferenceGroup.PreferencePositionCallback
                    ?: return@post
            for (i in 0 until preferenceScreen.preferenceCount) {
                val pref = preferenceScreen.getPreference(i)
                if (pref is PreferenceCategory && pref.isVisible && pref.title?.toString() == targetTitle) {
                    val pos = positionCallback.getPreferenceAdapterPosition(pref)
                    if (pos != RecyclerView.NO_POSITION) {
                        (recyclerView.layoutManager as? LinearLayoutManager)
                            ?.scrollToPositionWithOffset(pos, 0)
                    }
                    break
                }
            }
        }
    }

    fun updateListPadding() {
        val recyclerView = listView ?: return
        recyclerView.isVerticalScrollBarEnabled = false
        recyclerView.clipToPadding = false
        val isTwoPane = parentFragment?.view?.findViewById<View>(R.id.settingsCategoryList) != null ||
            resources.isTablet
        if (!isTwoPane) {
            recyclerView.updatePadding(
                bottom = if (Preferences.hideSearchBar) 16.dp(requireContext()) else 88.dp(requireContext())
            )
        } else {
            recyclerView.updatePadding(bottom = 16.dp(requireContext()))
        }
    }

    fun preparePreferences() {
        //LIBRARY
        findPreference<ThemePreference>(GENERAL_THEME)?.apply {
            customCallback = object : ThemePreference.Callback {
                override fun onThemeSelected(themeName: String) {
                    Preferences.generalTheme = themeName
                    view?.performHapticFeedback()
                    setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                    findPreference<Preference>(CUSTOM_PRIMARY)?.isVisible = themeName == GeneralTheme.CUSTOM
                    findPreference<Preference>(CUSTOM_SURFACE)?.isVisible = themeName == GeneralTheme.CUSTOM
                    findPreference<Preference>(CUSTOM_HIGHLIGHT)?.isVisible = themeName == GeneralTheme.CUSTOM
                    restartActivity()
                }
            }
        }

        findPreference<Preference>(CUSTOM_PRIMARY)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<Preference>(CUSTOM_SURFACE)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<Preference>(CUSTOM_HIGHLIGHT)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(IGNORE_ARTICLES_WHEN_SORTING)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(HIDE_SEARCH_BAR)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SeekBarWithButtonPreference>(BOTTOM_SHEET_CORNER_RADIUS)?.apply {
            setButtonPressedListener(object : SeekBarWithButtonPreference.OnButtonPressedListener {
                override fun onButtonPressed() {
                    view?.performHapticFeedback()
                    findActivityNavController(R.id.fragment_container)
                        .navigate(R.id.nav_radius_test)
                }
            })
        }

        findPreference<SeekBarWithButtonPreference>(BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE)?.apply {
            setButtonPressedListener(object : SeekBarWithButtonPreference.OnButtonPressedListener {
                override fun onButtonPressed() {
                    view?.performHapticFeedback()
                    findActivityNavController(R.id.fragment_container)
                        .navigate(R.id.nav_radius_test)
                }
            })
        }

        findPreference<TwoButtonPreference>(CHOOSE_LIBRARY_FOLDERS)?.apply {
            setButton0PressedListener(object : TwoButtonPreference.OnButtonPressedListener {
                override fun onButtonPressed() {
                    view?.performHapticFeedback()
                    showLibraryFolderSelector()
                }
            })
            setButton1PressedListener(object : TwoButtonPreference.OnButtonPressedListener {
                override fun onButtonPressed() {
                    view?.performHapticFeedback()
                    libraryViewModel.scanAllPaths(requireContext()).observe(requireActivity()) {
                        showToast(R.string.scan_finished)
                    }
                }
            })
        }

        //ARTISTS
        findPreference<SwitchPreferenceCompat>(SPLIT_MULTI_ARTISTS)?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue as Boolean
            view?.performHapticFeedbackForSwitch(enabled)
            findPreference<Preference>(ARTIST_SEPARATORS)?.isVisible = enabled
            findPreference<Preference>(ARTIST_SPLIT_WHITELIST)?.isVisible = enabled
            true
        }

        findPreference<MultiSelectListPreference>(ARTIST_SEPARATORS)?.apply {
            values = Preferences.artistSeparators
        }

        findPreference<Preference>(ARTIST_SPLIT_WHITELIST)?.setOnPreferenceClickListener {
            view?.performHapticFeedback()
            val editText = android.widget.EditText(requireContext()).apply {
                minLines = 4
                maxLines = 8
                hint = getString(R.string.artist_whitelist_hint)
                setText(Preferences.artistSplitWhitelist.sorted().joinToString("\n"))
                val pad = 20.dp(requireContext())
                setPadding(pad, pad / 2, pad, pad / 2)
            }
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.artist_whitelist_title)
                .setMessage(R.string.artist_whitelist_summary)
                .setView(editText)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    val entries = editText.text?.toString()
                        .orEmpty()
                        .lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toSet()
                    Preferences.artistSplitWhitelist = entries
                    libraryViewModel.forceReload(ReloadType.Artists)
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            true
        }

        findPreference<SwitchPreferenceCompat>("allow_online_artist_images")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        //NOW PLAYING
        findPreference<SwitchPreferenceCompat>(OPEN_PLAYER_ON_LAUNCH)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(UNIFIED_NPS)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(ALWAYS_SHOW_LYRICS)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            if (newValue as Boolean) {
                Preferences.showLyricsOnCover = true
            }
            true
        }

        findPreference<SwitchPreferenceCompat>(MINI_PLAYER_ALBUM_COLORS)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(ENABLE_SCROLLING_TEXT)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(DISPLAY_EXTRA_INFO)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)

            view?.post {
                findPreference<Preference>(EXTRA_INFO)?.isVisible = newValue as Boolean
            }
            true
        }

        //PLAYBACK
        findPreference<SwitchPreferenceCompat>(MP3_INDEX_SEEKING)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(CLEAR_QUEUE_ON_COMPLETION)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        val populateBluetoothDeviceList: (ListPreference) -> Unit = { listPref ->
            try {
                val bluetoothManager = requireContext().getSystemService<BluetoothManager>()
                val bluetoothAdapter = bluetoothManager?.adapter
                val bondedDevices = try {
                    bluetoothAdapter?.bondedDevices.orEmpty()
                } catch (_: SecurityException) {
                    emptySet()
                }

                val hfpUuid = ParcelUuid.fromString("0000111e-0000-1000-8000-00805f9b34fb")
                val hspUuid = ParcelUuid.fromString("00001108-0000-1000-8000-00805f9b34fb")
                val a2dpUuid = ParcelUuid.fromString("0000110b-0000-1000-8000-00805f9b34fb")

                val entryList = mutableListOf<CharSequence>("Any device")
                val valueList = mutableListOf<CharSequence>("")

                for (device in bondedDevices) {
                    val uuids = try { device.uuids } catch (_: SecurityException) { null }
                    val btClass = try { device.bluetoothClass } catch (_: SecurityException) { null }
                    val isAudioDevice = (uuids != null && (uuids.contains(hfpUuid) || uuids.contains(hspUuid) || uuids.contains(a2dpUuid))) ||
                            (btClass != null && (
                                    btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE ||
                                            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO ||
                                            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET ||
                                            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES ||
                                            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER
                                    ))

                    if (isAudioDevice) {
                        val name = try { device.name ?: "Unknown Device" } catch (_: SecurityException) { "Unknown Device" }
                        val address = device.address
                        entryList.add("$name ($address)")
                        valueList.add(address)
                    }
                }

                listPref.entries = entryList.toTypedArray()
                listPref.entryValues = valueList.toTypedArray()
            } catch (e: Exception) {
                Log.e("SettingsFragment", "Error loading bluetooth devices", e)
            }
        }

        findPreference<ListPreference>(PREFERRED_BLUETOOTH_DEVICE)?.let(populateBluetoothDeviceList)
        findPreference<ListPreference>(AUTO_LAUNCH_CAR_BT_DEVICE)?.let(populateBluetoothDeviceList)

        findPreference<SwitchPreferenceCompat>(PLAY_ON_BLUETOOTH_CONNECT)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)

            findPreference<Preference>(PREFERRED_BLUETOOTH_DEVICE)?.isVisible = newValue as Boolean

            true
        }

        findPreference<SwitchPreferenceCompat>(AUTO_LAUNCH_CAR_MODE)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            findPreference<Preference>(AUTO_LAUNCH_CAR_BT_DEVICE)?.isVisible = newValue as Boolean
            true
        }

        findPreference<SwitchPreferenceCompat>(AUTO_LAUNCH_DESK_MODE)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(ENABLE_PAUSE_FADE)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        //LYRICS
        findPreference<SwitchPreferenceCompat>(MARK_INSTRUMENTAL_TRACKS_BY_TITLE)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>("force_utf8_encoding_for_lyrics")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>("lrclib_enabled")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>("betterlyrics_enabled")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>("lyrically_enabled")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<Preference>("clear_lyrics")?.setOnPreferenceClickListener {
            view?.performHapticFeedback()
            lyricsViewModel.deleteLyrics()
            showToast(R.string.lyrics_cleared)
            true
        }

        //METADATA
        findPreference<SwitchPreferenceCompat>(IGNORE_MEDIA_STORE)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            clearImageLoaderCache()
            true
        }

        findPreference<SwitchPreferenceCompat>(USE_FOLDER_ART)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            clearImageLoaderCache()
            true
        }

        //NETWORK
        findPreference<SwitchPreferenceCompat>("allow_online_album_covers")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<ListPreference>(PREFERRED_IMAGE_SIZE)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            clearImageLoaderCache()
            true
        }

        findPreference<SwitchPreferenceCompat>("lastfm_scrobbling_enabled")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>("lastfm_now_playing_enabled")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>("listenbrainz_scrobbling_enabled")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>("listenbrainz_now_playing_enabled")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        //ADVANCED
        findPreference<SwitchPreferenceCompat>(USE_APP_BROWSER)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(VOICE_SEARCH_DEFAULT)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        findPreference<SwitchPreferenceCompat>(USE_CUSTOM_FONT)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            requireActivity().recreate()
            true
        }

        findPreference<SwitchPreferenceCompat>(ENABLE_EXPERIMENTAL)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        //EXPERIMENTAL

        findPreference<SwitchPreferenceCompat>(ENABLE_CROSSFADE)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)

            findPreference<Preference>(CROSSFADE_DURATION)?.isVisible = newValue as Boolean

            true
        }

        //UPDATE
        findPreference<SwitchPreferenceCompat>(RERUN_ONBOARD_AFTER_UPDATE)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

        //ABOUT
        findPreference<Preference>("backup_and_restore")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), BackupActivity::class.java))
            true
        }

        val updateSearchPreference =
            findPreference<ProgressIndicatorPreference>("search_for_update")
        if (updateSearchPreference != null) {
            updateSearchPreference.onPreferenceClickListener =
                Preference.OnPreferenceClickListener {
                    updateViewModel.searchForUpdate(true)
                    true
                }

            updateViewModel.updateEventObservable.observe(viewLifecycleOwner) {
                val result = it.peekContent()
                view?.post {
                    when (result.state) {
                        UpdateSearchResult.State.Searching -> {
                            updateSearchPreference.showProgressIndicator()
                            updateSearchPreference.isEnabled = false
                            updateSearchPreference.summary = getString(R.string.checking_please_wait)
                        }

                        UpdateSearchResult.State.Completed,
                        UpdateSearchResult.State.Failed -> {
                            updateSearchState(updateSearchPreference, result.executedAtMillis)
                        }

                        else -> {
                            updateSearchState(updateSearchPreference, Preferences.lastUpdateSearch)
                        }
                    }
                }
            }
        }

        findPreference<Preference>("about")?.apply {
            setOnPreferenceClickListener {
                view?.performHapticFeedback()
                findActivityNavController(R.id.fragment_container).navigate(R.id.nav_about)
                true
            }

            summary = getString(
                R.string.about_summary,
                BuildConfig.VERSION_NAME.replace("DEBUG", "ALPHA")
            )
        }
    }

    @Suppress("DEPRECATION")
    override fun onDisplayPreferenceDialog(preference: Preference) {
        if (preference is ListPreference) {
            val dialogFragment = SingleSelectionDialog.newInstance(preference.key)
            dialogFragment.setTargetFragment(this, 0)
            dialogFragment.show(
                parentFragmentManager,
                "androidx.preference.PreferenceFragment.DIALOG"
            )
        } else if (preference is MultiSelectListPreference) {
            val dialogFragment = MultiSelectionDialog.newInstance(preference.key)
            dialogFragment.setTargetFragment(this, 0)
            dialogFragment.show(
                parentFragmentManager,
                "androidx.preference.PreferenceFragment.DIALOG"
            )
        } else {
            val dialogFragment: DialogFragment? = when (preference.key) {
                LIBRARY_CATEGORIES -> CategoriesPreferenceDialog()
                NOW_PLAYING_SCREEN -> NowPlayingScreenPreferenceDialog()
                EXTRA_INFO -> NowPlayingExtraInfoPreferenceDialog()
                LASTFM_LOGIN -> ScrobblingServiceLoginFragment.create(ScrobblingService.Lastfm)
                LISTENBRAINZ_LOGIN -> ScrobblingServiceLoginFragment.create(ScrobblingService.ListenBrainz)
                ON_CLEAR_QUEUE_ACTION -> ClearQueueActionPreferenceDialog()
                else -> null
            }
            if (dialogFragment != null) {
                dialogFragment.show(
                    childFragmentManager,
                    "androidx.preference.PreferenceFragment.DIALOG"
                )
            } else {
                super.onDisplayPreferenceDialog(preference)
            }
        }
    }

    private fun onUpdateNowPlayingScreen() {
        findPreference<Preference>(NOW_PLAYING_SCREEN)?.summary =
            getString(Preferences.nowPlayingScreen.titleRes)
    }

    private fun showLibraryFolderSelector() {
        LibraryFoldersDialog().show(childFragmentManager, "LIBRARY_PATHS_PREFERENCE")
    }

    private fun clearImageLoaderCache() = lifecycleScope.launch(Dispatchers.IO) {
        try {
            val imageLoader = SingletonImageLoader.get(requireContext())
            imageLoader.memoryCache?.clear()
            imageLoader.diskCache?.clear()
        } catch (e: Exception) {
            Log.e("LibraryPreferencesFragment", "Failed to clear image loader cache", e)
        }
    }

    private fun onUpdateQueuePreferences() {
        findPreference<Preference>(ON_CLEAR_QUEUE_ACTION)
            ?.summary = getString(Preferences.clearQueueAction.titleRes)
    }

    private fun updateSearchState(
        preference: ProgressIndicatorPreference?,
        lastUpdateSearch: Long
    ) {
        requestContext {
            preference?.hideProgressIndicator()
            preference?.isEnabled = true
            preference?.summary =
                getString(R.string.last_update_search_x, it.dateStr(lastUpdateSearch))
        }
    }

    private fun restartActivity() {
        activity?.recreate()
    }

    fun autoRotate() {
        activity?.requestedOrientation = when (Preferences.rotationLock) {
            "disabled" -> {
                if (resources.isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }

            "sensor" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
            "unspecified" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            else -> {
                if (resources.isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
        }
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            NOW_PLAYING_SCREEN -> view?.post { onUpdateNowPlayingScreen() }
            ROTATION_LOCK -> autoRotate()
            ON_CLEAR_QUEUE_ACTION -> onUpdateQueuePreferences()
            SPLIT_MULTI_ARTISTS,
            ARTIST_SEPARATORS,
            ARTIST_SPLIT_WHITELIST -> {
                applyConditionalVisibility()
                libraryViewModel.forceReload(ReloadType.Artists)
            }
        }
    }

    private val allPreferences = mutableListOf<Preference>()
    private val initiallyHiddenInXml = hashSetOf<Preference>()

    private fun cacheAllPreferences(group: androidx.preference.PreferenceGroup) {
        for (i in 0 until group.preferenceCount) {
            val pref = group.getPreference(i)
            allPreferences.add(pref)
            if (pref is androidx.preference.PreferenceGroup) {
                cacheAllPreferences(pref)
            }
        }
    }

    private fun isDynamicallyControlledKey(key: String?): Boolean {
        return when (key) {
            "experimental",
            UNIFIED_NPS,
            EXTRA_INFO,
            CUSTOM_PRIMARY,
            CUSTOM_SURFACE,
            CUSTOM_HIGHLIGHT,
            PREFERRED_BLUETOOTH_DEVICE,
            AUTO_LAUNCH_CAR_BT_DEVICE,
            CROSSFADE_DURATION,
            ARTIST_SEPARATORS,
            ARTIST_SPLIT_WHITELIST,
            BOTTOM_SHEET_CORNER_RADIUS,
            BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE,
            "synced_lyrics_font_size",
            "unsynced_lyrics_font_size",
            "synced_lyrics_font_size_foldable",
            "unsynced_lyrics_font_size_foldable",
            "navigation_rail_gravity" -> true
            else -> false
        }
    }

    private fun recordStaticHiddenPreferences(group: androidx.preference.PreferenceGroup) {
        for (i in 0 until group.preferenceCount) {
            val pref = group.getPreference(i)
            if (!pref.isVisible && !isDynamicallyControlledKey(pref.key)) {
                initiallyHiddenInXml.add(pref)
            }
            if (pref is androidx.preference.PreferenceGroup) {
                recordStaticHiddenPreferences(pref)
            }
        }
    }

    private fun isPreferenceEligible(pref: Preference): Boolean {
        if (pref in initiallyHiddenInXml) return false
        val isLargeScreen = resources.isTablet
        return when (pref.key) {
            "experimental" -> Preferences.enableExperimentalSettings
            UNIFIED_NPS -> isDeviceFoldable()
            EXTRA_INFO -> Preferences.displayExtraInfo
            CUSTOM_PRIMARY, CUSTOM_SURFACE, CUSTOM_HIGHLIGHT -> Preferences.generalTheme == GeneralTheme.CUSTOM
            PREFERRED_BLUETOOTH_DEVICE -> Preferences.playOnBluetoothConnect
            AUTO_LAUNCH_CAR_BT_DEVICE -> Preferences.autoLaunchCarMode
            CROSSFADE_DURATION -> Preferences.enableCrossfade && Preferences.enableExperimentalSettings
            ARTIST_SEPARATORS, ARTIST_SPLIT_WHITELIST -> Preferences.splitMultiArtists
            BOTTOM_SHEET_CORNER_RADIUS,
            "synced_lyrics_font_size",
            "unsynced_lyrics_font_size" -> !isLargeScreen
            BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE,
            "synced_lyrics_font_size_foldable",
            "unsynced_lyrics_font_size_foldable" -> isLargeScreen
            "navigation_rail_gravity" -> isLargeScreen
            else -> true
        }
    }

    private fun applyConditionalVisibility() {
        applyVisibilityRecursive(preferenceScreen)
    }

    private fun applyVisibilityRecursive(group: androidx.preference.PreferenceGroup) {
        for (i in 0 until group.preferenceCount) {
            val pref = group.getPreference(i)
            val eligible = isPreferenceEligible(pref)
            pref.isVisible = eligible
            if (eligible && pref is androidx.preference.PreferenceGroup) {
                applyVisibilityRecursive(pref)
            }
        }
    }

    fun filterPreferences(query: String?) {
        val q = query?.trim().orEmpty().lowercase()
        if (q.isEmpty()) {
            applyConditionalVisibility()
        } else {
            filterGroup(preferenceScreen, q)
        }
    }

    private fun filterGroup(group: androidx.preference.PreferenceGroup, q: String): Boolean {
        var hasVisibleChild = false
        for (i in 0 until group.preferenceCount) {
            val pref = group.getPreference(i)
            if (!isPreferenceEligible(pref)) {
                pref.isVisible = false
                continue
            }
            if (pref is androidx.preference.PreferenceGroup) {
                val categoryMatches = pref.title?.toString()?.lowercase().orEmpty().contains(q)
                val groupVisible = if (categoryMatches) {
                    applyVisibilityRecursive(pref)
                    true
                } else {
                    filterGroup(pref, q)
                }
                pref.isVisible = groupVisible
                if (groupVisible) {
                    hasVisibleChild = true
                }
            } else {
                val title = pref.title?.toString()?.lowercase().orEmpty()
                val summary = pref.summary?.toString()?.lowercase().orEmpty()
                val matches = title.contains(q) || summary.contains(q)
                pref.isVisible = matches
                if (matches) {
                    hasVisibleChild = true
                }
            }
        }
        return hasVisibleChild
    }

    override fun onDestroyView() {
        super.onDestroyView()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
    }
}