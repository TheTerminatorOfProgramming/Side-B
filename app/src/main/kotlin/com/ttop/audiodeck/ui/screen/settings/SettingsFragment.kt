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
import android.widget.LinearLayout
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
import androidx.core.widget.doAfterTextChanged
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import com.ttop.audiodeck.ui.component.preferences.dialog.MultiSelectionDialog
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceScreen
import org.xmlpull.v1.XmlPullParser
import androidx.preference.SeekBarPreference
import androidx.preference.SwitchPreferenceCompat
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.ui.adapters.preference.SafePreferenceAdapter
import coil3.SingletonImageLoader
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.network.ScrobblingService
import com.ttop.audiodeck.databinding.FragmentSettingsBinding
import com.ttop.audiodeck.util.HIDE_SEARCH_BAR
import com.ttop.audiodeck.extensions.applyHorizontalWindowInsets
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
import com.ttop.audiodeck.ui.screen.backup.BackupActivity
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.scrobbling.ScrobblingServiceLoginFragment
import com.ttop.audiodeck.ui.screen.update.UpdateSearchResult
import com.ttop.audiodeck.ui.screen.update.UpdateViewModel
import com.ttop.audiodeck.util.ALWAYS_SHOW_LYRICS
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

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSettingsBinding.bind(view)
        preferences.registerOnSharedPreferenceChangeListener(this)
        binding.bottomSearchCard.isVisible = !Preferences.hideSearchBar

        binding.searchEditText.doAfterTextChanged { text ->
            val q = text?.toString()?.trim().orEmpty().lowercase()
            val categoryContainer = view.findViewById<View>(R.id.settingsCategoryList)
            val isTabletLayout = categoryContainer != null

            if (isTabletLayout && q.isNotEmpty()) {
                val categories = getCategoriesList()
                for ((index, category) in categories.withIndex()) {
                    if (categoryContainsQuery(requireContext(), category.xmlRes, q)) {
                        selectCategory(index, category.xmlRes)
                        break
                    }
                }
            }

            val currentFragment = childFragmentManager.findFragmentById(R.id.contentFrame)
            if (currentFragment is PreferenceScreenFragment) {
                currentFragment.filterPreferences(q)
            }
        }

        binding.bottomSearchCard?.let { card ->
            ViewCompat.setOnApplyWindowInsetsListener(card) { v, windowInsets ->
                val imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
                val systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    bottomMargin = if (imeInsets.bottom > 0) {
                        imeInsets.bottom + 16.dp(requireContext())
                    } else {
                        16.dp(requireContext()) + systemBars.bottom
                    }
                }
                windowInsets
            }
        }

        materialSharedAxis(view)
        view.applyHorizontalWindowInsets()

        val categoryContainer = view.findViewById<View>(R.id.settingsCategoryList)
        if (categoryContainer != null) {
            setupTwoPaneSettings(savedInstanceState)
        } else {
            val currentFragment = childFragmentManager.findFragmentById(R.id.contentFrame)
            if (savedInstanceState == null || currentFragment !is PreferenceScreenFragment || currentFragment.arguments?.containsKey(PreferenceScreenFragment.ARG_XML_RES) == true) {
                childFragmentManager.beginTransaction()
                    .replace(R.id.contentFrame, PreferenceScreenFragment())
                    .commit()
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect {
                if (resources.isTablet) {
                    if (playerViewModel.queue.isNotEmpty()) {
                        view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.mini_player_height)
                        }
                    } else {
                        view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = 0
                        }
                    }
                } else {
                    if (playerViewModel.queue.isNotEmpty()) {
                        view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.bottom_nav_mini_player_height)
                        }
                    } else {
                        view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.bottom_nav_height)
                        }
                    }
                }
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = insets.top)
            windowInsets
        }
    }

    override fun onResume() {
        super.onResume()
        launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect {
                if (resources.isTablet) {
                    if (playerViewModel.queue.isNotEmpty()) {
                        requireView().updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.mini_player_height)
                        }
                    } else {
                        requireView().updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = 0
                        }
                    }
                } else {
                    if (playerViewModel.queue.isNotEmpty()) {
                        requireView().updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.bottom_nav_mini_player_height)
                        }
                    } else {
                        requireView().updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.bottom_nav_height)
                        }
                    }
                }
            }
        }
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
                binding.bottomSearchCard?.isVisible = !Preferences.hideSearchBar
                val currentFragment = childFragmentManager.findFragmentById(R.id.contentFrame)
                if (currentFragment is PreferenceScreenFragment) {
                    currentFragment.updateListPadding()
                }
            }
        }
    }

    private var currentSelectedIndex = 0

    private fun getCategoriesList(): List<SettingsCategory> {
        return buildList {
            add(SettingsCategory(R.string.library_title, R.xml.preferences_screen_library))
            add(SettingsCategory(R.string.now_playing_title, R.xml.preferences_screen_now_playing))
            add(SettingsCategory(R.string.playback_title, R.xml.preferences_screen_playback))
            add(SettingsCategory(R.string.lyrics_preferences_title, R.xml.preferences_screen_lyrics))
            add(SettingsCategory(R.string.images_header, R.xml.preferences_screen_metadata))
            add(SettingsCategory(R.string.network_title, R.xml.preferences_screen_network))
            add(SettingsCategory(R.string.advanced_title, R.xml.preferences_screen_advanced))
            if (Preferences.enableExperimentalSettings) {
                add(SettingsCategory(R.string.experimental_title, R.xml.preferences_screen_experimental))
            }
            add(SettingsCategory(R.string.update_title, R.xml.preferences_screen_update))
            add(SettingsCategory(R.string.help_header, R.xml.preferences_screen_about))
        }
    }

    private fun selectCategory(index: Int, @XmlRes xmlRes: Int) {
        val categoryContainer = view?.findViewById<LinearLayout>(R.id.settingsCategoryList)
        if (categoryContainer != null && currentSelectedIndex != index) {
            val prevView = categoryContainer.getChildAt(currentSelectedIndex)
            prevView?.isActivated = false
            currentSelectedIndex = index
            val newView = categoryContainer.getChildAt(index)
            newView?.isActivated = true
            loadPreferenceFragment(xmlRes)
        }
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

    private fun setupTwoPaneSettings(savedInstanceState: Bundle?) {
        val categoryContainer = view?.findViewById<LinearLayout>(R.id.settingsCategoryList) ?: return
        categoryContainer.removeAllViews()

        val categories = getCategoriesList()
        currentSelectedIndex = 0

        val inflater = LayoutInflater.from(requireContext())
        categories.forEachIndexed { index, category ->
            val itemView = inflater.inflate(R.layout.item_settings_category, categoryContainer, false) as TextView
            itemView.text = getString(category.titleRes)
            itemView.isActivated = (index == currentSelectedIndex)

            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            itemView.layoutParams = params

            itemView.setOnClickListener {
                if (currentSelectedIndex != index) {
                    val prevView = categoryContainer.getChildAt(currentSelectedIndex)
                    prevView?.isActivated = false
                    currentSelectedIndex = index
                    itemView.isActivated = true
                    loadPreferenceFragment(category.xmlRes)
                }
                itemView.performHapticFeedback()
            }
            categoryContainer.addView(itemView)
        }

        if (savedInstanceState == null && categories.isNotEmpty()) {
            loadPreferenceFragment(categories[0].xmlRes)
        }
    }

    private fun loadPreferenceFragment(@XmlRes xmlRes: Int) {
        childFragmentManager.beginTransaction()
            .replace(R.id.contentFrame, PreferenceScreenFragment.newInstance(xmlRes))
            .commit()
    }
}

data class SettingsCategory(
    @StringRes val titleRes: Int,
    @XmlRes val xmlRes: Int
)

open class PreferenceScreenFragment : PreferenceFragmentCompat(),
    SharedPreferences.OnSharedPreferenceChangeListener {

    companion object {
        const val ARG_XML_RES = "arg_xml_res"
        fun newInstance(@XmlRes xmlRes: Int): PreferenceScreenFragment {
            return PreferenceScreenFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_XML_RES, xmlRes)
                }
            }
        }
    }

    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val updateViewModel: UpdateViewModel by activityViewModel()

    private val preferences: SharedPreferences by inject()

    private val preferenceXmlRes: Int by lazy {
        arguments?.getInt(ARG_XML_RES, 0) ?: 0
    }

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
            addPreferencesFromResource(R.xml.preferences_screen_now_playing)
            addPreferencesFromResource(R.xml.preferences_screen_playback)
            addPreferencesFromResource(R.xml.preferences_screen_lyrics)
            addPreferencesFromResource(R.xml.preferences_screen_metadata)
            addPreferencesFromResource(R.xml.preferences_screen_network)
            addPreferencesFromResource(R.xml.preferences_screen_advanced)
            addPreferencesFromResource(R.xml.preferences_screen_experimental)
            addPreferencesFromResource(R.xml.preferences_screen_update)
            addPreferencesFromResource(R.xml.preferences_screen_about)
        }

        findPreference<Preference>("experimental")?.isVisible = Preferences.enableExperimentalSettings

        findPreference<Preference>(UNIFIED_NPS)?.isVisible = isDeviceFoldable()

        findPreference<Preference>(EXTRA_INFO)?.isVisible = Preferences.displayExtraInfo

        findPreference<Preference>(CUSTOM_PRIMARY)?.isVisible = Preferences.generalTheme == GeneralTheme.CUSTOM
        findPreference<Preference>(CUSTOM_SURFACE)?.isVisible = Preferences.generalTheme == GeneralTheme.CUSTOM
        findPreference<Preference>(CUSTOM_HIGHLIGHT)?.isVisible = Preferences.generalTheme == GeneralTheme.CUSTOM

        findPreference<Preference>(PREFERRED_BLUETOOTH_DEVICE)?.isVisible = Preferences.playOnBluetoothConnect

        findPreference<Preference>(CROSSFADE_DURATION)?.isVisible = Preferences.enableCrossfade && Preferences.enableExperimentalSettings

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
    }

    fun updateListPadding() {
        if (listView != null) {
            listView.isVerticalScrollBarEnabled = false
            if (!isTablet()) {
                listView.clipToPadding = false
                listView.updatePadding(bottom = if (Preferences.hideSearchBar) 0 else 80.dp(requireContext()))
            } else {
                listView.updatePadding(bottom = 0)
            }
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

        findPreference<ListPreference>(PREFERRED_BLUETOOTH_DEVICE)?.apply {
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

                val entryList = mutableListOf<CharSequence>("Any device")
                val valueList = mutableListOf<CharSequence>("")

                for (device in bondedDevices) {
                    val uuids = try { device.uuids } catch (_: SecurityException) { null }
                    val btClass = try { device.bluetoothClass } catch (_: SecurityException) { null }
                    val hasHfpOrHsp = (uuids != null && (uuids.contains(hfpUuid) || uuids.contains(hspUuid))) ||
                            (btClass != null && (
                                    btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE ||
                                            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET ||
                                            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES
                                    ))

                    if (hasHfpOrHsp) {
                        val name = try { device.name ?: "Unknown Device" } catch (_: SecurityException) { "Unknown Device" }
                        val address = device.address
                        entryList.add("$name ($address)")
                        valueList.add(address)
                    }
                }

                entries = entryList.toTypedArray()
                entryValues = valueList.toTypedArray()
            } catch (e: Exception) {
                Log.e("SettingsFragment", "Error loading bluetooth devices", e)
            }
        }

        findPreference<SwitchPreferenceCompat>(PLAY_ON_BLUETOOTH_CONNECT)?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)

            findPreference<Preference>(PREFERRED_BLUETOOTH_DEVICE)?.isVisible = newValue as Boolean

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
        findPreference<SwitchPreferenceCompat>("allow_online_artist_images")?.setOnPreferenceChangeListener { _, newValue ->
            view?.performHapticFeedbackForSwitch(newValue as Boolean)
            true
        }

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
        }
    }

    private val allPreferences = mutableListOf<Preference>()

    private fun cacheAllPreferences(group: androidx.preference.PreferenceGroup) {
        for (i in 0 until group.preferenceCount) {
            val pref = group.getPreference(i)
            allPreferences.add(pref)
            if (pref is androidx.preference.PreferenceGroup) {
                cacheAllPreferences(pref)
            }
        }
    }

    private fun applyConditionalVisibility() {
        findPreference<Preference>("experimental")?.isVisible = Preferences.enableExperimentalSettings
        findPreference<Preference>(UNIFIED_NPS)?.isVisible = isDeviceFoldable()
        findPreference<Preference>(EXTRA_INFO)?.isVisible = Preferences.displayExtraInfo
        findPreference<Preference>(CUSTOM_PRIMARY)?.isVisible = Preferences.generalTheme == GeneralTheme.CUSTOM
        findPreference<Preference>(CUSTOM_SURFACE)?.isVisible = Preferences.generalTheme == GeneralTheme.CUSTOM
        findPreference<Preference>(CUSTOM_HIGHLIGHT)?.isVisible = Preferences.generalTheme == GeneralTheme.CUSTOM
        findPreference<Preference>(PREFERRED_BLUETOOTH_DEVICE)?.isVisible = Preferences.playOnBluetoothConnect
        findPreference<Preference>(CROSSFADE_DURATION)?.isVisible = Preferences.enableCrossfade && Preferences.enableExperimentalSettings

        if (resources.isTablet) {
            findPreference<SeekBarWithButtonPreference>(BOTTOM_SHEET_CORNER_RADIUS)?.isVisible = false
            findPreference<SeekBarWithButtonPreference>(BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE)?.isVisible = true

            findPreference<SeekBarPreference>("synced_lyrics_font_size")?.isVisible = false
            findPreference<SeekBarPreference>("synced_lyrics_font_size_foldable")?.isVisible = true

            findPreference<SeekBarPreference>("unsynced_lyrics_font_size")?.isVisible = false
            findPreference<SeekBarPreference>("unsynced_lyrics_font_size_foldable")?.isVisible = true

        } else {
            findPreference<SeekBarWithButtonPreference>(BOTTOM_SHEET_CORNER_RADIUS)?.isVisible = true
            findPreference<SeekBarWithButtonPreference>(BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE)?.isVisible = false

            findPreference<SeekBarPreference>("synced_lyrics_font_size")?.isVisible = true
            findPreference<SeekBarPreference>("synced_lyrics_font_size_foldable")?.isVisible = false

            findPreference<SeekBarPreference>("unsynced_lyrics_font_size")?.isVisible = true
            findPreference<SeekBarPreference>("unsynced_lyrics_font_size_foldable")?.isVisible = false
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
            if (pref is androidx.preference.PreferenceGroup) {
                val groupVisible = filterGroup(pref, q)
                val categoryMatches = pref.title?.toString()?.lowercase().orEmpty().contains(q)
                val isVisible = groupVisible || categoryMatches
                pref.isVisible = isVisible
                if (isVisible) {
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