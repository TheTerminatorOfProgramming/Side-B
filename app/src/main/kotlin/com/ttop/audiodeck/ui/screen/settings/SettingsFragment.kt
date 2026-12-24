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

import android.Manifest
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.ParcelUuid
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.WindowInfoTracker
import coil3.SingletonImageLoader
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.LocalMusicVideoResolver
import com.ttop.audiodeck.data.model.network.ScrobblingService
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.navigation.findActivityNavController
import com.ttop.audiodeck.extensions.openAppDetailsSettings
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.AbsThemeActivity
import com.ttop.audiodeck.ui.component.preferences.ColorPickerBottomSheet
import com.ttop.audiodeck.ui.component.preferences.dialog.CategoriesPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.ClearQueueActionPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingExtraInfoPreferenceDialog
import com.ttop.audiodeck.ui.dialogs.library.LibraryFoldersDialog
import com.ttop.audiodeck.ui.screen.backup.BackupActivity
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.notice.AppNoticeCheckResult
import com.ttop.audiodeck.ui.screen.notice.AppNoticeViewModel
import com.ttop.audiodeck.ui.screen.scrobbling.ScrobblingServiceLoginFragment
import com.ttop.audiodeck.ui.screen.update.UpdateDialog
import com.ttop.audiodeck.ui.screen.update.UpdateSearchResult
import com.ttop.audiodeck.ui.screen.update.UpdateViewModel
import com.ttop.audiodeck.ui.screen.whatsnew.WhatsNewActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.ALWAYS_SHOW_LYRICS
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE
import com.ttop.audiodeck.util.CHOOSE_LIBRARY_FOLDERS
import com.ttop.audiodeck.util.CUSTOM_HIGHLIGHT
import com.ttop.audiodeck.util.CUSTOM_PRIMARY
import com.ttop.audiodeck.playback.MusicVideoPlaybackBridge
import com.ttop.audiodeck.util.CUSTOM_SURFACE
import com.ttop.audiodeck.util.ENABLE_EXPERIMENTAL
import com.ttop.audiodeck.util.ENABLE_MUSIC_VIDEO
import com.ttop.audiodeck.util.EXPERIENCE_MODE
import com.ttop.audiodeck.util.EXTRA_INFO
import com.ttop.audiodeck.ui.component.preferences.dialog.DiscogsTokenDialogFragment
import com.ttop.audiodeck.ui.screen.video.MusicVideoViewModel
import com.ttop.audiodeck.ui.screen.video.YouTubeApiKeyDialogFragment
import com.ttop.audiodeck.util.DISCOGS_API_KEY
import com.ttop.audiodeck.util.LASTFM_LOGIN
import com.ttop.audiodeck.util.LIBRARY_CATEGORIES
import com.ttop.audiodeck.util.LISTENBRAINZ_LOGIN
import com.ttop.audiodeck.util.LOCAL_MUSIC_VIDEO_FOLDER_URI
import com.ttop.audiodeck.util.LOCAL_MUSIC_VIDEO_LOCATION
import com.ttop.audiodeck.util.MUSIC_VIDEO_PROVIDER
import com.ttop.audiodeck.util.YOUTUBE_API_KEY
import com.ttop.audiodeck.util.ON_CLEAR_QUEUE_ACTION
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation
import com.ttop.audiodeck.core.model.player.MusicVideoProvider
import com.ttop.audiodeck.core.model.theme.AppExperienceMode
import com.ttop.audiodeck.core.model.theme.CustomThemeColorOverlay
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.PREFERRED_IMAGE_SIZE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.ROTATION_LOCK
import com.ttop.audiodeck.util.STARTUP_PAGE
import com.ttop.audiodeck.util.USE_CUSTOM_FONT
import com.ttop.audiodeck.util.USE_FOLDER_ART
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * Hosts the Jetpack Compose [SettingsScreen] within the app's navigation graph.
 *
 * @author Christians M. A. (mardous)
 */
class SettingsFragment : AbsMainActivityFragment() {

    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val updateViewModel: UpdateViewModel by activityViewModel()
    private val appNoticeViewModel: AppNoticeViewModel by activityViewModel()
    private val musicVideoViewModel: MusicVideoViewModel by activityViewModel()
    private var permissionRevision by mutableIntStateOf(0)
    private var hadLocalVideoPermissionOnPause: Boolean = false
    private var videoPermRationaleBeforeLaunch: Boolean = false
    private var openAppSettingsIfPermanentlyDenied: Boolean = false

    private val localVideoPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            permissionRevision++
            val shouldOpenSettingsOnPermanentDenial = openAppSettingsIfPermanentlyDenied
            openAppSettingsIfPermanentlyDenied = false
            if (granted) {
                if (Preferences.showMusicVideo && Preferences.useLocalMusicVideos) {
                    musicVideoViewModel.refresh()
                }
            } else {
                val canShowRationaleAfter =
                    shouldShowRequestPermissionRationale(Manifest.permission.READ_MEDIA_VIDEO)
                showToast(R.string.music_video_permission_denied)
                if (shouldOpenSettingsOnPermanentDenial &&
                    !videoPermRationaleBeforeLaunch &&
                    !canShowRationaleAfter
                ) {
                    requireContext().openAppDetailsSettings()
                }
            }
        }

    private val localVideoFolderLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
            if (treeUri != null) {
                runCatching {
                    requireContext().contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }.onFailure { t ->
                    Log.w("SettingsFragment", "Failed to persist video folder URI permission: ${t.message}")
                }
                Preferences.localMusicVideoFolderUri = treeUri.toString()
                permissionRevision++
                showToast(R.string.local_music_video_folder_selected)
                if (Preferences.showMusicVideo && Preferences.useLocalMusicVideos) {
                    musicVideoViewModel.refresh()
                }
            }
        }

    override fun onResume() {
        super.onResume()
        val hasPermNow = LocalMusicVideoResolver.hasVideoReadPermission(requireContext())
        permissionRevision++
        if (hasPermNow && !hadLocalVideoPermissionOnPause &&
            Preferences.showMusicVideo && Preferences.useLocalMusicVideos
        ) {
            musicVideoViewModel.refresh()
        }
        hadLocalVideoPermissionOnPause = hasPermNow
    }

    override fun onPause() {
        super.onPause()
        hadLocalVideoPermissionOnPause =
            LocalMusicVideoResolver.hasVideoReadPermission(requireContext())
    }

    private fun requestLocalVideoPermission(openSettingsIfPermanentlyDenied: Boolean) {
        if (LocalMusicVideoResolver.hasVideoReadPermission(requireContext())) {
            permissionRevision++
            return
        }
        videoPermRationaleBeforeLaunch =
            shouldShowRequestPermissionRationale(Manifest.permission.READ_MEDIA_VIDEO)
        this.openAppSettingsIfPermanentlyDenied = openSettingsIfPermanentlyDenied
        localVideoPermissionLauncher.launch(Manifest.permission.READ_MEDIA_VIDEO)
    }

    private fun launchLocalVideoFolderPicker() {
        val initialUri = LocalMusicVideoResolver.buildInitialVideoTreeUri(
            Preferences.localMusicVideoFolderUri
        )
        localVideoFolderLauncher.launch(initialUri)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val themeActivity = activity as? AbsThemeActivity
        if (themeActivity?.isThemeFadePending == true) {
            themeActivity.deferThemeFadeReveal()
        }
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    val context = LocalContext.current
                    val hostView = LocalView.current
                    val isTablet = LocalResources.current.isTablet
                    val isFoldable = remember { isDeviceFoldable() }
                    var hasSignaledThemeReady by remember { mutableStateOf(false) }

                    var prefsRevision by remember { mutableIntStateOf(0) }
                    DisposableEffect(preferences) {
                        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
                            prefsRevision++
                        }
                        preferences.registerOnSharedPreferenceChangeListener(listener)
                        onDispose {
                            preferences.unregisterOnSharedPreferenceChangeListener(listener)
                        }
                    }

                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(initialValue = playerViewModel.queue)
                    val hasQueue = queue.isNotEmpty()
                    val rootBottomMargin = if (isTablet) {
                        if (hasQueue) dimensionResource(R.dimen.mini_player_height) else 0.dp
                    } else {
                        if (hasQueue) {
                            dimensionResource(R.dimen.bottom_nav_mini_player_height)
                        } else {
                            dimensionResource(R.dimen.bottom_nav_height)
                        }
                    }

                    val windowLayoutInfo by remember(activity) {
                        WindowInfoTracker.getOrCreate(requireActivity())
                            .windowLayoutInfo(requireActivity())
                    }.collectAsStateWithLifecycle(initialValue = null)

                    val updateEvent by updateViewModel.updateEventObservable.observeAsState()
                    val updateInstallState by updateViewModel.downloadState.collectAsStateWithLifecycle()
                    val updateResult = updateEvent?.peekContent()
                    val isSearchingForUpdate = updateResult?.state == UpdateSearchResult.State.Searching
                    val lastUpdateSearchMillis = when (updateResult?.state) {
                        UpdateSearchResult.State.Completed,
                        UpdateSearchResult.State.Failed -> updateResult.executedAtMillis
                        else -> Preferences.lastUpdateSearch
                    }

                    val noticeEvent by appNoticeViewModel.noticeEventObservable.observeAsState()
                    val isCheckingAppNotices =
                        noticeEvent?.peekContent()?.state == AppNoticeCheckResult.State.Checking

                    val currentMiniPlayerPalette by playerViewModel.miniPlayerPaletteFlow.collectAsStateWithLifecycle()
                    val activeAlbumArtColors = remember(currentMiniPlayerPalette, prefsRevision) {
                        (currentMiniPlayerPalette ?: Preferences.lastCachedPalette)
                            ?.let(CustomThemeColorOverlay::resolveAlbumArtThemeColors)
                    }

                    val bluetoothDevices = remember(prefsRevision) {
                        loadBondedAudioBluetoothDevices(context)
                    }

                    val snapshot = remember(
                        prefsRevision,
                        permissionRevision,
                        isTablet,
                        isFoldable,
                        bluetoothDevices,
                        isSearchingForUpdate,
                        lastUpdateSearchMillis,
                        updateInstallState,
                        isCheckingAppNotices,
                        activeAlbumArtColors
                    ) {
                        readSettingsSnapshot(
                            context = context,
                            preferences = preferences,
                            isTablet = isTablet,
                            isFoldable = isFoldable,
                            bluetoothDevices = bluetoothDevices,
                            isSearchingForUpdate = isSearchingForUpdate,
                            lastUpdateSearchMillis = lastUpdateSearchMillis,
                            updateInstallState = updateInstallState,
                            isCheckingAppNotices = isCheckingAppNotices,
                            albumArtThemeColors = activeAlbumArtColors
                        )
                    }

                    val categories = remember(snapshot) {
                        buildSettingsCategories(context, snapshot)
                    }

                    val callbacks = remember {
                        SettingsCallbacks(
                            onThemeSelected = ::handleThemeSelected,
                            onColorClick = ::handleColorClick,
                            onSwitchChanged = ::handleSwitchChanged,
                            onSliderChanged = ::handleSliderChanged,
                            onChoiceSelected = ::handleChoiceSelected,
                            onActionClick = ::handleActionClick,
                            onTwoButtonPrimaryClick = ::handleTwoButtonPrimaryClick,
                            onTwoButtonSecondaryClick = ::handleTwoButtonSecondaryClick,
                            onSliderActionClick = ::handleSliderActionClick
                        )
                    }

                    SettingsScreen(
                        categories = categories,
                        isTwoPane = isTablet,
                        hideSearchBar = snapshot.hideSearchBar,
                        rootBottomMargin = rootBottomMargin,
                        windowLayoutInfo = windowLayoutInfo,
                        callbacks = callbacks,
                        modifier = Modifier.drawWithContent {
                            drawContent()
                            if (!hasSignaledThemeReady &&
                                size.width > 0f &&
                                size.height > 0f &&
                                themeActivity?.isThemeFadePending == true
                            ) {
                                hasSignaledThemeReady = true
                                hostView.postOnAnimation {
                                    hostView.postOnAnimation {
                                        themeActivity.notifyThemeFadeContentReady()
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val isThemeFade = (activity as? AbsThemeActivity)?.isThemeFadePending == true
        if (savedInstanceState == null && !isThemeFade) {
            materialSharedAxis(view)
        } else {
            materialSharedAxis(view, prepareTransition = false)
            enterTransition = null
        }
        registerColorPickerResultListeners()
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    private fun registerColorPickerResultListeners() {
        val colorKeys = listOf(CUSTOM_SURFACE, CUSTOM_PRIMARY, CUSTOM_HIGHLIGHT)
        for (key in colorKeys) {
            childFragmentManager.setFragmentResultListener(
                "color_picker_result_$key",
                viewLifecycleOwner
            ) { _, bundle ->
                val color = bundle.getInt(ColorPickerBottomSheet.RESULT_COLOR)
                val themeActivity = activity as? AbsThemeActivity
                if (themeActivity != null) {
                    themeActivity.recreateWithFade {
                        preferences.edit { putInt(key, color) }
                    }
                } else {
                    preferences.edit { putInt(key, color) }
                }
            }
        }
    }

    private fun handleThemeSelected(themeName: String) {
        if (Preferences.generalTheme == themeName) return
        val themeActivity = activity as? AbsThemeActivity
        if (themeActivity != null) {
            themeActivity.recreateWithFade {
                Preferences.generalTheme = themeName
                if (AppCompatDelegate.getDefaultNightMode() != AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) {
                    setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                }
            }
        } else {
            Preferences.generalTheme = themeName
            if (AppCompatDelegate.getDefaultNightMode() != AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) {
                setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
            activity?.recreate()
        }
    }

    private fun handleColorClick(key: String, title: String, currentColor: Int) {
        ColorPickerBottomSheet.newInstance(key, currentColor, title)
            .show(childFragmentManager, "ColorPickerBottomSheet_$key")
    }

    private fun handleSwitchChanged(key: String, checked: Boolean) {
        when (key) {
            USE_CUSTOM_FONT, ENABLE_EXPERIMENTAL -> {
                val themeActivity = activity as? AbsThemeActivity
                if (themeActivity != null) {
                    themeActivity.recreateWithFade {
                        preferences.edit { putBoolean(key, checked) }
                    }
                } else {
                    preferences.edit { putBoolean(key, checked) }
                    activity?.recreate()
                }
            }
            else -> {
                preferences.edit { putBoolean(key, checked) }
                when (key) {
                    USE_FOLDER_ART -> clearImageLoaderCache()
                    ALWAYS_SHOW_LYRICS -> {
                        if (checked) {
                            Preferences.showLyricsOnCover = true
                        }
                    }
                    ENABLE_MUSIC_VIDEO -> {
                        if (!checked) {
                            Preferences.showMusicVideo = false
                            MusicVideoPlaybackBridge.updatePlayback(
                                isActive = false,
                                isPlaying = false,
                                isBuffering = false
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleSliderChanged(key: String, value: Int) {
        preferences.edit { putInt(key, value) }
    }

    private fun handleChoiceSelected(key: String, value: String) {
        if (key == EXPERIENCE_MODE) {
            if (Preferences.experienceMode.prefValue == value) return
            val targetMode = AppExperienceMode.fromPrefValue(value)
            val themeActivity = activity as? AbsThemeActivity
            val applyChange = {
                preferences.edit { putString(key, targetMode.prefValue) }
                if (targetMode.isLimited) {
                    Preferences.showMusicVideo = false
                    MusicVideoPlaybackBridge.updatePlayback(
                        isActive = false,
                        isPlaying = false,
                        isBuffering = false
                    )
                }
            }
            if (themeActivity != null) {
                themeActivity.recreateWithFade(applyChange)
            } else {
                applyChange()
                activity?.recreate()
            }
            return
        }
        if (key == MUSIC_VIDEO_PROVIDER) {
            val selected = MusicVideoProvider.fromPrefValue(value, default = Preferences.musicVideoProvider)
            Preferences.musicVideoProvider = selected
            if (selected.usesLocalVideos &&
                Preferences.localMusicVideoLocation == LocalMusicVideoLocation.SameAsSong
            ) {
                requestLocalVideoPermission(openSettingsIfPermanentlyDenied = false)
            }
            return
        }
        if (key == LOCAL_MUSIC_VIDEO_LOCATION) {
            val selected = LocalMusicVideoLocation.fromPrefValue(value)
            Preferences.localMusicVideoLocation = selected
            when (selected) {
                LocalMusicVideoLocation.SameAsSong -> {
                    requestLocalVideoPermission(openSettingsIfPermanentlyDenied = false)
                }
                LocalMusicVideoLocation.CustomFolder -> {
                    val currentUri = Preferences.localMusicVideoFolderUri
                    if (currentUri.isBlank() ||
                        !LocalMusicVideoResolver.hasPersistedReadAccess(requireContext(), currentUri)
                    ) {
                        launchLocalVideoFolderPicker()
                    }
                }
            }
            if (Preferences.showMusicVideo && Preferences.useLocalMusicVideos) {
                musicVideoViewModel.refresh()
            }
            return
        }
        preferences.edit { putString(key, value) }
        when (key) {
            PREFERRED_IMAGE_SIZE -> clearImageLoaderCache()
            ROTATION_LOCK -> applyRotationLock()
            STARTUP_PAGE -> {
                CategoryInfo.Category.entries
                    .firstOrNull { it.name.equals(value, ignoreCase = true) }
                    ?.let { Preferences.ensureCategoryVisible(it) }
            }
        }
    }

    private fun handleActionClick(key: String) {
        when (key) {
            KEY_USE_ALBUM_ART_COLORS_FOR_CUSTOM_THEME -> {
                handleUseAlbumArtColorsForCustomTheme()
            }
            LIBRARY_CATEGORIES -> {
                CategoriesPreferenceDialog().show(childFragmentManager, "LIBRARY_CATEGORIES")
            }
            EXTRA_INFO -> {
                NowPlayingExtraInfoPreferenceDialog().show(childFragmentManager, "NOW_PLAYING_EXTRA_INFO")
            }
            ON_CLEAR_QUEUE_ACTION -> {
                ClearQueueActionPreferenceDialog().show(childFragmentManager, "ON_CLEAR_QUEUE_ACTION")
            }
            KEY_CLEAR_LYRICS -> {
                lyricsViewModel.deleteLyrics()
                showToast(R.string.lyrics_cleared)
            }
            LASTFM_LOGIN -> {
                ScrobblingServiceLoginFragment.create(ScrobblingService.Lastfm)
                    .show(childFragmentManager, "LASTFM_LOGIN")
            }
            LISTENBRAINZ_LOGIN -> {
                ScrobblingServiceLoginFragment.create(ScrobblingService.ListenBrainz)
                    .show(childFragmentManager, "LISTENBRAINZ_LOGIN")
            }
            YOUTUBE_API_KEY -> {
                YouTubeApiKeyDialogFragment()
                    .show(childFragmentManager, "YOUTUBE_API_KEY")
            }
            KEY_GRANT_LOCAL_VIDEO_PERMISSION -> {
                requestLocalVideoPermission(openSettingsIfPermanentlyDenied = true)
            }
            LOCAL_MUSIC_VIDEO_FOLDER_URI -> {
                launchLocalVideoFolderPicker()
            }
            DISCOGS_API_KEY -> {
                DiscogsTokenDialogFragment()
                    .show(childFragmentManager, DiscogsTokenDialogFragment.TAG)
            }
            KEY_BACKUP_AND_RESTORE -> {
                startActivity(Intent(requireContext(), BackupActivity::class.java))
            }
            KEY_APP_NOTICES -> {
                appNoticeViewModel.checkForNotices(fromUser = true)
            }
            KEY_WHATS_NEW -> {
                startActivity(
                    WhatsNewActivity.createIntent(
                        context = requireContext(),
                        fromSettings = true
                    )
                )
            }
            KEY_SEARCH_FOR_UPDATE -> {
                if (hasActiveUpdateDialogState(updateViewModel.downloadState.value) &&
                    updateViewModel.latestRelease != null
                ) {
                    val fragmentManager = requireActivity().supportFragmentManager
                    if (!fragmentManager.isStateSaved &&
                        fragmentManager.findFragmentByTag(UpdateDialog.TAG) == null
                    ) {
                        UpdateDialog().show(fragmentManager, UpdateDialog.TAG)
                    }
                } else {
                    updateViewModel.searchForUpdate(fromUser = true)
                }
            }
            KEY_ABOUT -> {
                findActivityNavController(R.id.fragment_container).navigate(R.id.nav_about)
            }
            BOTTOM_SHEET_CORNER_RADIUS,
            BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE -> {
                findActivityNavController(R.id.fragment_container).navigate(R.id.nav_radius_test)
            }
            com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings.Key.SYNCED_FONT_SIZE -> {
                com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize.LyricsFontSizeFragment
                    .newInstance(
                        initialTab = com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize.LyricsFontSizeFragment.TAB_SYNCED,
                        isTabletLayout = false
                    )
                    .show(childFragmentManager, "LYRICS_FONT_SIZE")
            }
            com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings.Key.UNSYNCED_FONT_SIZE -> {
                com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize.LyricsFontSizeFragment
                    .newInstance(
                        initialTab = com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize.LyricsFontSizeFragment.TAB_UNSYNCED,
                        isTabletLayout = false
                    )
                    .show(childFragmentManager, "LYRICS_FONT_SIZE")
            }
            com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings.Key.SYNCED_FONT_SIZE_FOLDABLE -> {
                com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize.LyricsFontSizeFragment
                    .newInstance(
                        initialTab = com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize.LyricsFontSizeFragment.TAB_SYNCED,
                        isTabletLayout = true
                    )
                    .show(childFragmentManager, "LYRICS_FONT_SIZE")
            }
            com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings.Key.UNSYNCED_FONT_SIZE_FOLDABLE -> {
                com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize.LyricsFontSizeFragment
                    .newInstance(
                        initialTab = com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize.LyricsFontSizeFragment.TAB_UNSYNCED,
                        isTabletLayout = true
                    )
                    .show(childFragmentManager, "LYRICS_FONT_SIZE")
            }
        }
    }

    private fun handleUseAlbumArtColorsForCustomTheme() {
        val activePalette = playerViewModel.miniPlayerPaletteFlow.value ?: Preferences.lastCachedPalette
        if (activePalette == null) {
            showToast(R.string.use_album_art_colors_unavailable_summary)
            return
        }
        val colors = CustomThemeColorOverlay.resolveAlbumArtThemeColors(activePalette)
        val applyChange = {
            preferences.edit {
                putInt(CUSTOM_SURFACE, colors.surfaceColor)
                putInt(CUSTOM_PRIMARY, colors.primaryColor)
                putInt(CUSTOM_HIGHLIGHT, colors.highlightColor)
                putString(GENERAL_THEME, GeneralTheme.CUSTOM)
            }
            if (AppCompatDelegate.getDefaultNightMode() != AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) {
                setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
        }
        context?.applicationContext?.showToast(R.string.album_art_colors_applied_to_custom_theme)
        val themeActivity = activity as? AbsThemeActivity
        if (themeActivity != null) {
            themeActivity.recreateWithFade(applyChange)
        } else {
            applyChange()
            activity?.recreate()
        }
    }

    private fun handleTwoButtonPrimaryClick(key: String) {
        if (key == CHOOSE_LIBRARY_FOLDERS) {
            LibraryFoldersDialog().show(childFragmentManager, "LIBRARY_PATHS_PREFERENCE")
        }
    }

    private fun handleTwoButtonSecondaryClick(key: String) {
        if (key == CHOOSE_LIBRARY_FOLDERS) {
            libraryViewModel.scanAllPaths(requireContext()).observe(requireActivity()) {
                showToast(R.string.scan_finished)
            }
        }
    }

    private fun handleSliderActionClick(key: String) {
        if (key == BOTTOM_SHEET_CORNER_RADIUS || key == BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE) {
            findActivityNavController(R.id.fragment_container).navigate(R.id.nav_radius_test)
        }
    }

    private fun clearImageLoaderCache() = lifecycleScope.launch(Dispatchers.IO) {
        try {
            val imageLoader = SingletonImageLoader.get(requireContext())
            imageLoader.memoryCache?.clear()
            imageLoader.diskCache?.clear()
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Failed to clear image loader cache", e)
        }
    }

    private fun applyRotationLock() {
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

    private fun loadBondedAudioBluetoothDevices(context: Context): List<SettingsChoiceOption> {
        val options = mutableListOf(SettingsChoiceOption(label = "Any device", value = ""))
        try {
            val bluetoothManager = context.getSystemService<BluetoothManager>()
            val bondedDevices = try {
                bluetoothManager?.adapter?.bondedDevices.orEmpty()
            } catch (_: SecurityException) {
                emptySet()
            }

            val hfpUuid = ParcelUuid.fromString("0000111e-0000-1000-8000-00805f9b34fb")
            val hspUuid = ParcelUuid.fromString("00001108-0000-1000-8000-00805f9b34fb")
            val a2dpUuid = ParcelUuid.fromString("0000110b-0000-1000-8000-00805f9b34fb")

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
                    options.add(SettingsChoiceOption(label = "$name ($address)", value = address))
                }
            }
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error loading bluetooth devices", e)
        }
        return options
    }
}
