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

import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SeekBarPreference
import androidx.preference.SwitchPreferenceCompat
import coil3.SingletonImageLoader
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.CoverProvider
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings.Key.Companion.PROGRESSIVE_COLORING
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings.Key.Companion.RESUME_PLAYING
import com.ttop.audiodeck.data.local.room.InclExclDao
import com.ttop.audiodeck.data.model.network.NetworkFeature.Companion.ALLOW_ONLINE_ARTIST_IMAGES
import com.ttop.audiodeck.data.model.network.ScrobblingService
import com.ttop.audiodeck.extensions.*
import com.ttop.audiodeck.extensions.files.getFormattedFileName
import com.ttop.audiodeck.extensions.navigation.findActivityNavController
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.utilities.toEnum
import com.ttop.audiodeck.ui.component.preferences.SwitchWithButtonPreference
import com.ttop.audiodeck.ui.component.preferences.ThemePreference
import com.ttop.audiodeck.ui.component.preferences.dialog.*
import com.ttop.audiodeck.ui.dialogs.MultiCheckDialog
import com.ttop.audiodeck.ui.dialogs.library.BlacklistWhitelistDialog
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.scrobbling.ScrobblingServiceLoginFragment
import com.ttop.audiodeck.util.*
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel


class LibraryPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_library)

        if (Preferences.useFastScroller) {
            findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isVisible = true
            findPreference<SwitchPreferenceCompat>(INDEX_PREVIEW)?.isVisible = false
            findPreference<SeekBarPreference>(ALPHABET_INDEX_FONT_SIZE)?.isVisible = false
        }else {
            findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isChecked = false
            findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isVisible = false
            findPreference<SwitchPreferenceCompat>(INDEX_PREVIEW)?.isVisible = true
            findPreference<SeekBarPreference>(ALPHABET_INDEX_FONT_SIZE)?.isVisible = true
        }
    }
}

class NowPlayingPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_now_playing)
    }
}

class PlaybackPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_playback)
    }
}

class LyricsPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_lyrics)
    }
}
class MetadataPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_metadata)
    }
}

class NetworkPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_network)
    }
}

class AdvancedPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_advanced)
    }
}

class ExperimentalPreferencesFragment : PreferenceScreenFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_experimental)
    }
}

open class PreferenceScreenFragment: PreferenceFragmentCompat(),
    SharedPreferences.OnSharedPreferenceChangeListener {

    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val lyricsViewModel: LyricsViewModel by activityViewModel()

    @OptIn(DelicateCoroutinesApi::class)
    private val createBackupLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/*")) { uri ->
            if (uri != null) {
                GlobalScope.launch {
                    BackupHelper.createBackup(requireContext(), uri)
                }
            }
        }

    @OptIn(DelicateCoroutinesApi::class)
    private val selectBackupLauncher: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { selection ->
            if (selection != null) {
                val items = BackupContent.entries.map {
                    getString(it.titleRes)
                }
                val multiCheckDialog = MultiCheckDialog.Builder(requireContext())
                    .title(R.string.select_content_to_restore)
                    .items(items)
                    .createDialog { _, whichPos, _ ->
                        val content = BackupContent.entries.filterIndexed { i, _ ->
                            whichPos.contains(i)
                        }
                        GlobalScope.launch {
                            BackupHelper.restoreBackup(requireContext(), selection, content)
                        }
                        true
                    }
                multiCheckDialog.show(childFragmentManager, "RESTORE_DIALOG")
            }
        }

    private val preferences: SharedPreferences by inject()
    private var mToast: Toast? = null
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences)

        findPreference<Preference>("experimental")?.isVisible = Preferences.enableExperimentalSettings

        if (Preferences.useFastScroller) {
            findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isVisible = true
            findPreference<SwitchPreferenceCompat>(INDEX_PREVIEW)?.isVisible = false
            findPreference<SeekBarPreference>(ALPHABET_INDEX_FONT_SIZE)?.isVisible = false
        }else {
            findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isChecked = false
            findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isVisible = false
            findPreference<SwitchPreferenceCompat>(INDEX_PREVIEW)?.isVisible = true
            findPreference<SeekBarPreference>(ALPHABET_INDEX_FONT_SIZE)?.isVisible = true
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        preferences.registerOnSharedPreferenceChangeListener(this)
        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            listView.updatePadding(bottom = it.getWithSpace())
        }
        setDivider(Color.TRANSPARENT.toDrawable())
        materialSharedAxis(view)
        preparePreferences()

        onUpdateNowPlayingScreen()
        onUpdateQueuePreferences()

        if (listView != null) {
            listView.isVerticalScrollBarEnabled = false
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
                    restartActivity()
                }
            }
        }

        findPreference<Preference>(LAST_ADDED_CUTOFF)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                libraryViewModel.forceReload(ReloadType.Suggestions)
                true
            }

        findPreference<SwitchWithButtonPreference>(WHITELIST_ENABLED)?.apply {
            setButtonPressedListener(object : SwitchWithButtonPreference.OnButtonPressedListener {
                override fun onButtonPressed() {
                    showLibraryFolderSelector(InclExclDao.WHITELIST)
                }
            })
        }

        findPreference<SwitchWithButtonPreference>(BLACKLIST_ENABLED)?.apply {
            setButtonPressedListener(object : SwitchWithButtonPreference.OnButtonPressedListener {
                override fun onButtonPressed() {
                    showLibraryFolderSelector(InclExclDao.BLACKLIST)
                }
            })
        }

        findPreference<SwitchPreferenceCompat>(TRASH_MUSIC_FILES)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(ENABLE_HISTORY)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(WHITELIST_ENABLED)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(BLACKLIST_ENABLED)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        //NOW PLAYING
        findPreference<SwitchPreferenceCompat>(SWIPE_DOWN_TO_DISMISS)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(OPEN_ON_PLAY)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(ENABLE_SCROLLING_TEXT)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(DISPLAY_ALBUM_TITLE)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(DISPLAY_EXTRA_INFO)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(PREFER_REMAINING_TIME)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(PREFER_ALBUM_ARTIST_NAME)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        //PLAYBACK
        findPreference<SwitchPreferenceCompat>(PLAY_OPTION_ALWAYS_VISIBLE)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(PLAY_OPTION_PLAYS_WHOLE_LIST)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(CLEAR_QUEUE_ON_COMPLETION)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        //LYRICS
        findPreference<SwitchPreferenceCompat>(PROGRESSIVE_COLORING)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<Preference>("clear_lyrics")
            ?.onPreferenceClickListener = Preference.OnPreferenceClickListener {
            lyricsViewModel.deleteLyrics()
            showToast(R.string.lyrics_cleared)
            true
        }

        findPreference<SwitchPreferenceCompat>("mark_instrumental_tracks_by_title")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("ignore_blank_lines_in_lyrics")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("force_utf8_encoding_for_lyrics")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(RESUME_PLAYING)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(MP3_INDEX_SEEKING)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        //METADATA
        findPreference<Preference>(IGNORE_MEDIA_STORE)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearImageLoaderCache()
                true
            }

        findPreference<SwitchPreferenceCompat>(IGNORE_MEDIA_STORE)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<Preference>(PREFERRED_IMAGE_SIZE)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearImageLoaderCache()
                true
            }

        findPreference<Preference>(USE_FOLDER_ART)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearImageLoaderCache()
                true
            }

        findPreference<SwitchPreferenceCompat>(USE_FOLDER_ART)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(ALLOW_ONLINE_ARTIST_IMAGES)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        //NETWORK
        findPreference<SwitchPreferenceCompat>("network_features")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("wifi_only_network")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("allow_online_artist_images")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("allow_online_album_covers")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("lastfm_scrobbling_enabled")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("lastfm_now_playing_enabled")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("lastfm_info_enabled")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("lrclib_enabled")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("betterlyrics_enabled")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>("simpmusic_enabled")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        //ADVANCED
        findPreference<Preference>(BACKUP_DATA)?.setOnPreferenceClickListener {
            createBackupLauncher.launch(
                getFormattedFileName(
                    "Backup",
                    BackupHelper.BACKUP_EXTENSION
                )
            )
            true
        }

        findPreference<Preference>(RESTORE_DATA)?.setOnPreferenceClickListener {
            selectBackupLauncher.launch(arrayOf("application/*"))
            true
        }

        findPreference<SwitchPreferenceCompat>(INDEX_PREVIEW)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(VOICE_SEARCH_DEFAULT)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SeekBarPreference>(NUMBER_OF_LIBRARY_ITEMS_ALLOWED)?.setOnPreferenceChangeListener { _, newValue ->
            val selectedCategories = Preferences.libraryCategories.filter { it.visible }
            val newLimit = newValue as Int

            if (newLimit < selectedCategories.size) {
                // 3. Initialize or update and show
                if (mToast == null) {
                    mToast = Toast.makeText(context, "Unable to set library categories limit due to current number of categories!", Toast.LENGTH_SHORT)
                } else {
                    mToast?.setText("Unable to set library categories limit due to current number of categories!")
                }
                mToast?.show()
                false // Reject the value
            } else {
                true // Accept the value
            }
        }

        findPreference<SwitchPreferenceCompat>(ENABLE_EXPERIMENTAL)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(SWIPE_DOWN_TO_DISMISS)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        //EXPERIMENTAL

        findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(USE_FAST_SCROLLER)?.setOnPreferenceChangeListener { _, _ ->
            view?.performHapticFeedback()
            true
        }

        //ABOUT
        findPreference<Preference>("about")?.summary =
            getString(R.string.about_summary, BuildConfig.VERSION_NAME)
    }

    @Suppress("DEPRECATION")
    override fun onDisplayPreferenceDialog(preference: Preference) {
        if (preference is ListPreference) {
            val dialogFragment = SingleSelectionDialog.newInstance(preference.key)
            dialogFragment.setTargetFragment(this, 0)
            dialogFragment.show(parentFragmentManager, "androidx.preference.PreferenceFragment.DIALOG")
        } else {
        val dialogFragment: DialogFragment? = when (preference.key) {
            LIBRARY_CATEGORIES -> CategoriesPreferenceDialog()
            NOW_PLAYING_SCREEN -> NowPlayingScreenPreferenceDialog()
            EXTRA_INFO -> NowPlayingExtraInfoPreferenceDialog()
            ON_SONG_CLICK_ACTION -> SongClickActionPreferenceDialog(this)
            ON_CLEAR_QUEUE_ACTION -> ClearQueueActionPreferenceDialog(this)
            LASTFM_LOGIN -> ScrobblingServiceLoginFragment.create(ScrobblingService.Lastfm)
            LISTENBRAINZ_LOGIN -> ScrobblingServiceLoginFragment.create(ScrobblingService.ListenBrainz)
            else -> null
        }
            if (dialogFragment != null) {
                dialogFragment.show(childFragmentManager, "androidx.preference.PreferenceFragment.DIALOG")
            } else {
                super.onDisplayPreferenceDialog(preference)
            }
        }
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        val settingsScreen = preference.key.toEnum<SettingsScreen>()
        return when {
            settingsScreen != null -> {
                findNavController().navigate(settingsScreen.navAction)
                true
            }

            preference.key == "about" -> {
                findActivityNavController(R.id.fragment_container).navigate(R.id.nav_about)
                true
            }

            else -> super.onPreferenceTreeClick(preference)
        }
    }

    private fun onUpdateNowPlayingScreen() {
        findPreference<Preference>(NOW_PLAYING_SCREEN)?.summary =
            getString(Preferences.nowPlayingScreen.titleRes)
    }

    private fun showLibraryFolderSelector(type: Int) {
        BlacklistWhitelistDialog.newInstance(type)
            .show(childFragmentManager, "LIBRARY_PATHS_PREFERENCE")
    }

    private fun clearImageLoaderCache() = lifecycleScope.launch(Dispatchers.IO) {
        try {
            CoverProvider.clearCache(requireContext())

            val imageLoader = SingletonImageLoader.get(requireContext())
            imageLoader.memoryCache?.clear()
            imageLoader.diskCache?.clear()
        } catch (e: Exception) {
            Log.e("LibraryPreferencesFragment", "Failed to clear image loader cache", e)
        }
    }

    private fun restartActivity() {
        activity?.recreate()
    }

    fun autoRotate() {
        activity?.requestedOrientation = when(Preferences.rotationLock) {
            "disabled" -> {
                if (resources.isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                }else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
            "sensor" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            "unspecified" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
            else -> {
                if (resources.isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                }else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
        }
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            NOW_PLAYING_SCREEN -> onUpdateNowPlayingScreen()
            ROTATION_LOCK -> autoRotate()
            ON_SONG_CLICK_ACTION,
            ON_CLEAR_QUEUE_ACTION -> onUpdateQueuePreferences()
            ENABLE_EXPERIMENTAL -> restartActivity()
            USE_FAST_SCROLLER -> {
                if (Preferences.useFastScroller) {
                    findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isVisible = true
                    findPreference<SwitchPreferenceCompat>(INDEX_PREVIEW)?.isVisible = false
                    findPreference<SeekBarPreference>(ALPHABET_INDEX_FONT_SIZE)?.isVisible = false
                }else {
                    findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isChecked = false
                    findPreference<SwitchPreferenceCompat>("ignore_articles_when_sorting")?.isVisible = false
                    findPreference<SwitchPreferenceCompat>(INDEX_PREVIEW)?.isVisible = true
                    findPreference<SeekBarPreference>(ALPHABET_INDEX_FONT_SIZE)?.isVisible = true
                }
            }
        }
    }

    private fun onUpdateQueuePreferences() {
        findPreference<Preference>(ON_SONG_CLICK_ACTION)
            ?.summary = getString(Preferences.songClickAction.titleRes)
        findPreference<Preference>(ON_CLEAR_QUEUE_ACTION)
            ?.summary = getString(Preferences.clearQueueAction.titleRes)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
    }
}