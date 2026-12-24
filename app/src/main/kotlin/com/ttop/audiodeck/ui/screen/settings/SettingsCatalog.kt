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

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.data.local.LocalMusicVideoResolver
import com.ttop.audiodeck.data.model.network.NetworkFeature
import com.ttop.audiodeck.extensions.utilities.dateStr
import com.ttop.audiodeck.ui.component.preferences.ColorPalette
import com.ttop.audiodeck.ui.screen.update.UpdateInstallState
import com.ttop.audiodeck.ui.screen.update.toMessageRes
import com.ttop.audiodeck.util.ALBUM_SHUFFLE_MODE
import com.ttop.audiodeck.util.ALWAYS_SHOW_LYRICS
import com.ttop.audiodeck.util.ALWAYS_SKIP_TO_FIRST_VOCAL
import com.ttop.audiodeck.util.ARTIST_SHUFFLE_MODE
import com.ttop.audiodeck.util.AUTO_LAUNCH_CAR_BT_DEVICE
import com.ttop.audiodeck.util.AUTO_LAUNCH_CAR_MODE
import com.ttop.audiodeck.util.AUTO_LAUNCH_DESK_MODE
import com.ttop.audiodeck.util.BOTTOM_BUTTONS_ON_TOP
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE
import com.ttop.audiodeck.util.CHOOSE_LIBRARY_FOLDERS
import com.ttop.audiodeck.util.CLEAR_QUEUE_ON_COMPLETION
import com.ttop.audiodeck.util.COMPACT_SEARCH_LAYOUT
import com.ttop.audiodeck.util.CROSSFADE_DURATION
import com.ttop.audiodeck.util.CUSTOM_HIGHLIGHT
import com.ttop.audiodeck.util.CUSTOM_PRIMARY
import com.ttop.audiodeck.util.CUSTOM_SURFACE
import com.ttop.audiodeck.util.DISCOGS_API_ENABLED
import com.ttop.audiodeck.util.DISCOGS_API_KEY
import com.ttop.audiodeck.util.DISPLAY_EXTRA_INFO
import com.ttop.audiodeck.util.ENABLE_CROSSFADE
import com.ttop.audiodeck.util.ENABLE_EXPERIMENTAL
import com.ttop.audiodeck.util.ENABLE_MUSIC_VIDEO
import com.ttop.audiodeck.util.ENABLE_SONG_TRIVIA
import com.ttop.audiodeck.util.ENABLE_PAUSE_FADE
import com.ttop.audiodeck.util.ENABLE_SCROLLING_TEXT
import com.ttop.audiodeck.util.EXPERIENCE_MODE
import com.ttop.audiodeck.util.EXTRA_INFO
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.HIDE_NAV_LABELS
import com.ttop.audiodeck.util.HIDE_SEARCH_BAR
import com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation
import com.ttop.audiodeck.core.model.player.MusicVideoProvider
import com.ttop.audiodeck.util.LASTFM_LOGIN
import com.ttop.audiodeck.util.LIBRARY_CATEGORIES
import com.ttop.audiodeck.util.LISTENBRAINZ_LOGIN
import com.ttop.audiodeck.util.LOCAL_MUSIC_VIDEO_FOLDER_URI
import com.ttop.audiodeck.util.LOCAL_MUSIC_VIDEO_LOCATION
import com.ttop.audiodeck.util.MUSIC_VIDEO_PROVIDER
import com.ttop.audiodeck.util.YOUTUBE_API_KEY
import com.ttop.audiodeck.util.LYRICS_GESTURE_DOUBLE_TAP
import com.ttop.audiodeck.util.LYRICS_PINCH_TO_ZOOM
import com.ttop.audiodeck.util.MARK_INSTRUMENTAL_TRACKS_BY_TITLE
import com.ttop.audiodeck.util.MP3_INDEX_SEEKING
import com.ttop.audiodeck.util.ON_CLEAR_QUEUE_ACTION
import com.ttop.audiodeck.util.OPEN_PLAYER_ON_LAUNCH
import com.ttop.audiodeck.util.PLAY_ALL_SONGS_WHEN_SEARCHING
import com.ttop.audiodeck.util.PLAY_ON_BLUETOOTH_CONNECT
import com.ttop.audiodeck.util.PAUSE_ON_ZERO_VOLUME
import com.ttop.audiodeck.util.PLAY_ON_HEADSET_PLUG
import com.ttop.audiodeck.util.PREFERRED_BLUETOOTH_DEVICE
import com.ttop.audiodeck.util.PREFERRED_IMAGE_SIZE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.QUEUE_NEXT_MODE
import com.ttop.audiodeck.util.RERUN_ONBOARD_AFTER_UPDATE
import com.ttop.audiodeck.core.model.theme.AppExperienceMode
import com.ttop.audiodeck.core.model.theme.CustomThemeColorOverlay
import com.ttop.audiodeck.core.model.theme.UiEffect
import com.ttop.audiodeck.util.ROTATION_LOCK
import com.ttop.audiodeck.util.STARTUP_PAGE
import com.ttop.audiodeck.util.UI_EFFECT
import com.ttop.audiodeck.util.UNIFIED_NPS
import com.ttop.audiodeck.util.USE_APP_BROWSER
import com.ttop.audiodeck.util.USE_CUSTOM_FONT
import com.ttop.audiodeck.util.USE_FOLDER_ART
import com.ttop.audiodeck.util.VOICE_SEARCH_DEFAULT

internal const val KEY_USE_ALBUM_ART_COLORS_FOR_CUSTOM_THEME = "use_album_art_colors_for_custom_theme"
internal const val KEY_FORCE_UTF8_LYRICS = "force_utf8_encoding_for_lyrics"
internal const val KEY_CLEAR_LYRICS = "clear_lyrics"
internal const val KEY_BACKUP_AND_RESTORE = "backup_and_restore"
internal const val KEY_APP_NOTICES = "app_notices"
internal const val KEY_WHATS_NEW = "whats_new"
internal const val KEY_SEARCH_FOR_UPDATE = "search_for_update"
internal const val KEY_ABOUT = "about"
internal const val KEY_GRANT_LOCAL_VIDEO_PERMISSION = "grant_local_video_permission"

internal object SettingsCategoryId {
    const val LIBRARY = "library"
    const val NOW_PLAYING = "now_playing"
    const val PLAYBACK = "playback"
    const val CONNECTIVITY = "connectivity"
    const val LYRICS = "lyrics"
    const val NETWORK = "network"
    const val ADVANCED = "advanced"
    const val EXPERIMENTAL = "experimental"
    const val ABOUT = "about"
}

@Immutable
data class SettingsChoiceOption(
    val label: String,
    val value: String
)

@Immutable
sealed interface SettingsItem {
    val key: String

    @Immutable
    data class SectionHeader(
        override val key: String,
        val title: String?,
        val summary: String? = null
    ) : SettingsItem

    @Immutable
    data class ThemeSelector(
        override val key: String,
        val selectedTheme: String
    ) : SettingsItem

    @Immutable
    data class ColorPicker(
        override val key: String,
        @DrawableRes val iconRes: Int,
        val title: String,
        val colorInt: Int,
        val summary: String
    ) : SettingsItem

    @Immutable
    data class Switch(
        override val key: String,
        @DrawableRes val iconRes: Int,
        val title: String,
        val summary: String,
        val checked: Boolean,
        val enabled: Boolean = true
    ) : SettingsItem

    @Immutable
    data class Slider(
        override val key: String,
        @DrawableRes val iconRes: Int,
        val title: String,
        val summary: String,
        val value: Int,
        val min: Int,
        val max: Int,
        val valueSuffix: String = "",
        val actionButtonLabel: String? = null
    ) : SettingsItem

    @Immutable
    data class TwoButton(
        override val key: String,
        @DrawableRes val iconRes: Int,
        val title: String,
        val summary: String,
        val primaryButtonLabel: String,
        val secondaryButtonLabel: String
    ) : SettingsItem

    @Immutable
    data class Choice(
        override val key: String,
        @DrawableRes val iconRes: Int,
        val title: String,
        val dialogTitle: String,
        val summary: String,
        val selectedValue: String,
        val options: List<SettingsChoiceOption>,
        val enabled: Boolean = true
    ) : SettingsItem

    @Immutable
    data class Action(
        override val key: String,
        @DrawableRes val iconRes: Int,
        val title: String,
        val summary: String,
        val enabled: Boolean = true,
        val isLoading: Boolean = false,
        val previewColors: List<Int> = emptyList()
    ) : SettingsItem
}

@Immutable
data class SettingsSectionSpec(
    val id: String,
    val title: String,
    val summary: String? = null,
    val isPrimarySection: Boolean = true,
    val items: List<SettingsItem>
)

@Immutable
data class SettingsCategorySpec(
    val id: String,
    val title: String,
    @DrawableRes val iconRes: Int,
    val sections: List<SettingsSectionSpec>
)

@Immutable
data class SettingsIndexedRow(
    val categoryId: String,
    val item: SettingsItem
)

@Immutable
data class SettingsSnapshot(
    val isTablet: Boolean,
    val isFoldable: Boolean,
    val experienceMode: String = AppExperienceMode.Full.prefValue,
    val isLimitedExperience: Boolean = false,
    val generalTheme: String,
    val customSurface: Int,
    val customPrimary: Int,
    val customHighlight: Int,
    val albumArtThemeColors: CustomThemeColorOverlay.ThemeColors? = null,
    val useFolderArt: Boolean,
    val hideSearchBar: Boolean,
    val bottomButtonsOnTop: Boolean = false,
    val hideNavLabels: Boolean = false,
    val startupPage: String = "",
    val startupPageCategories: List<CategoryInfo.Category> = emptyList(),
    val defaultStartupPage: String = "",
    val bottomSheetCornerRadius: Int,
    val bottomSheetCornerRadiusFoldable: Int,
    val openPlayerOnLaunch: Boolean,
    val unifiedNps: Boolean,
    val enableScrollingText: Boolean,
    val displayExtraInfo: Boolean,
    val enablePauseFade: Boolean,
    val mp3IndexSeeking: Boolean,
    val playAllSongsWhenSearching: Boolean,
    val queueNextMode: String,
    val clearQueueActionLabel: String,
    val clearQueueOnCompletion: Boolean,
    val albumShuffleMode: String,
    val artistShuffleMode: String,
    val playOnHeadsetPlug: Boolean,
    val playOnBluetoothConnect: Boolean,
    val pauseOnZeroVolume: Boolean = true,
    val preferredBluetoothDevice: String,
    val autoLaunchCarMode: Boolean,
    val autoLaunchCarBtDevice: String,
    val autoLaunchDeskMode: Boolean,
    val bluetoothDevices: List<SettingsChoiceOption>,
    val lyricsGestureDoubleTap: Boolean,
    val alwaysShowLyrics: Boolean,
    val lyricsPinchToZoom: Boolean = false,
    val syncedLyricsFontSize: Int,
    val unsyncedLyricsFontSize: Int,
    val syncedLyricsFontSizeFoldable: Int,
    val unsyncedLyricsFontSizeFoldable: Int,
    val markInstrumentalTracksByTitle: Boolean,
    val forceUtf8EncodingForLyrics: Boolean,
    val alwaysSkipToFirstVocal: Boolean,
    val lrclibEnabled: Boolean,
    val betterLyricsEnabled: Boolean,
    val lyricallyEnabled: Boolean,
    val allowOnlineAlbumCovers: Boolean,
    val allowOnlineArtistImages: Boolean,
    val preferredImageSize: String,
    val lastfmScrobblingEnabled: Boolean,
    val lastfmNowPlayingEnabled: Boolean,
    val listenBrainzScrobblingEnabled: Boolean,
    val listenBrainzNowPlayingEnabled: Boolean,
    val enableMusicVideo: Boolean,
    val hasLocalVideoPermission: Boolean,
    val musicVideoProvider: String,
    val localMusicVideoLocation: String,
    val localMusicVideoFolderUri: String,
    val hasLocalVideoFolderAccess: Boolean,
    val youtubeApiKeyConfigured: Boolean,
    val discogsApiEnabled: Boolean,
    val discogsApiKeyConfigured: Boolean,
    val rotationLock: String,
    val useAppBrowser: Boolean,
    val voiceSearchDefault: Boolean,
    val compactSearchLayout: Boolean,
    val useCustomFont: Boolean,
    val enableExperimental: Boolean,
    val enableSongTrivia: Boolean,
    val uiEffect: String,
    val enableCrossfade: Boolean,
    val crossfadeDurationSeconds: Int,
    val updateSearchMode: String,
    val isSearchingForUpdate: Boolean,
    val lastUpdateSearchMillis: Long,
    val updateInstallState: UpdateInstallState = UpdateInstallState.Idle,
    val isCheckingAppNotices: Boolean = false,
    val rerunOnboardAfterUpdate: Boolean,
    val versionDisplayName: String,
    val showInAppUpdates: Boolean = !BuildConfig.BUILD_TYPE.equals("playRelease", ignoreCase = true)
)

@Immutable
data class SettingsCallbacks(
    val onThemeSelected: (String) -> Unit = {},
    val onColorClick: (key: String, title: String, currentColor: Int) -> Unit = { _, _, _ -> },
    val onSwitchChanged: (key: String, checked: Boolean) -> Unit = { _, _ -> },
    val onSliderChanged: (key: String, value: Int) -> Unit = { _, _ -> },
    val onChoiceSelected: (key: String, value: String) -> Unit = { _, _ -> },
    val onActionClick: (key: String) -> Unit = {},
    val onTwoButtonPrimaryClick: (key: String) -> Unit = {},
    val onTwoButtonSecondaryClick: (key: String) -> Unit = {},
    val onSliderActionClick: (key: String) -> Unit = {}
)

@Immutable
data class TwoPaneGeometry(
    val leftPaneWidthPx: Int,
    val dividerWidthPx: Int
)

fun readSettingsSnapshot(
    context: Context,
    preferences: SharedPreferences,
    isTablet: Boolean,
    isFoldable: Boolean,
    bluetoothDevices: List<SettingsChoiceOption>,
    isSearchingForUpdate: Boolean,
    lastUpdateSearchMillis: Long,
    updateInstallState: UpdateInstallState = UpdateInstallState.Idle,
    isCheckingAppNotices: Boolean = false,
    albumArtThemeColors: CustomThemeColorOverlay.ThemeColors? = null
): SettingsSnapshot {
    val crossfadeSeconds = (Preferences.crossfadeDuration / 1000L).toInt().coerceIn(1, 10)
    val experienceMode = Preferences.experienceMode
    return SettingsSnapshot(
        isTablet = isTablet,
        isFoldable = isFoldable,
        experienceMode = experienceMode.prefValue,
        isLimitedExperience = experienceMode.isLimited,
        generalTheme = Preferences.generalTheme,
        customSurface = Preferences.customColorSurface,
        customPrimary = Preferences.customColorPrimary,
        customHighlight = Preferences.customColorHighlight,
        albumArtThemeColors = albumArtThemeColors,
        useFolderArt = preferences.getBoolean(USE_FOLDER_ART, false),
        hideSearchBar = preferences.getBoolean(HIDE_SEARCH_BAR, false),
        bottomButtonsOnTop = preferences.getBoolean(BOTTOM_BUTTONS_ON_TOP, false),
        hideNavLabels = preferences.getBoolean(HIDE_NAV_LABELS, false),
        startupPage = Preferences.startupPage,
        startupPageCategories = Preferences.libraryCategories.map { it.category },
        defaultStartupPage = Preferences.libraryCategories.firstOrNull { it.visible }?.category?.name
            ?: CategoryInfo.Category.Home.name,
        bottomSheetCornerRadius = preferences.getInt(BOTTOM_SHEET_CORNER_RADIUS, 0),
        bottomSheetCornerRadiusFoldable = preferences.getInt(BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE, 0),
        openPlayerOnLaunch = preferences.getBoolean(OPEN_PLAYER_ON_LAUNCH, false),
        unifiedNps = preferences.getBoolean(UNIFIED_NPS, false),
        enableScrollingText = preferences.getBoolean(ENABLE_SCROLLING_TEXT, false),
        displayExtraInfo = preferences.getBoolean(DISPLAY_EXTRA_INFO, BuildConfig.DEFAULT_DISPLAY_EXTRA_INFO),
        enablePauseFade = preferences.getBoolean(ENABLE_PAUSE_FADE, BuildConfig.ENABLE_PAUSE_FADE),
        mp3IndexSeeking = preferences.getBoolean(MP3_INDEX_SEEKING, false),
        playAllSongsWhenSearching = preferences.getBoolean(PLAY_ALL_SONGS_WHEN_SEARCHING, false),
        queueNextMode = preferences.getString(QUEUE_NEXT_MODE, "1") ?: "1",
        clearQueueActionLabel = context.getString(Preferences.clearQueueAction.titleRes),
        clearQueueOnCompletion = preferences.getBoolean(CLEAR_QUEUE_ON_COMPLETION, false),
        albumShuffleMode = preferences.getString(ALBUM_SHUFFLE_MODE, "shuffle_albums") ?: "shuffle_albums",
        artistShuffleMode = preferences.getString(ARTIST_SHUFFLE_MODE, "shuffle_all") ?: "shuffle_all",
        playOnHeadsetPlug = preferences.getBoolean(PLAY_ON_HEADSET_PLUG, false),
        playOnBluetoothConnect = preferences.getBoolean(PLAY_ON_BLUETOOTH_CONNECT, false),
        pauseOnZeroVolume = preferences.getBoolean(PAUSE_ON_ZERO_VOLUME, true),
        preferredBluetoothDevice = preferences.getString(PREFERRED_BLUETOOTH_DEVICE, "").orEmpty(),
        autoLaunchCarMode = preferences.getBoolean(AUTO_LAUNCH_CAR_MODE, false),
        autoLaunchCarBtDevice = preferences.getString(AUTO_LAUNCH_CAR_BT_DEVICE, "").orEmpty(),
        autoLaunchDeskMode = preferences.getBoolean(AUTO_LAUNCH_DESK_MODE, false),
        bluetoothDevices = bluetoothDevices,
        lyricsGestureDoubleTap = preferences.getBoolean(LYRICS_GESTURE_DOUBLE_TAP, false),
        alwaysShowLyrics = preferences.getBoolean(ALWAYS_SHOW_LYRICS, false),
        lyricsPinchToZoom = preferences.getBoolean(LYRICS_PINCH_TO_ZOOM, false),
        syncedLyricsFontSize = preferences.getInt(LyricsViewSettings.Key.SYNCED_FONT_SIZE, LyricsViewSettings.DEFAULT_PHONE_FONT_SIZE),
        unsyncedLyricsFontSize = preferences.getInt(LyricsViewSettings.Key.UNSYNCED_FONT_SIZE, LyricsViewSettings.DEFAULT_PHONE_FONT_SIZE),
        syncedLyricsFontSizeFoldable = preferences.getInt(LyricsViewSettings.Key.SYNCED_FONT_SIZE_FOLDABLE, LyricsViewSettings.DEFAULT_TABLET_FONT_SIZE),
        unsyncedLyricsFontSizeFoldable = preferences.getInt(LyricsViewSettings.Key.UNSYNCED_FONT_SIZE_FOLDABLE, LyricsViewSettings.DEFAULT_TABLET_FONT_SIZE),
        markInstrumentalTracksByTitle = preferences.getBoolean(MARK_INSTRUMENTAL_TRACKS_BY_TITLE, false),
        forceUtf8EncodingForLyrics = preferences.getBoolean(KEY_FORCE_UTF8_LYRICS, true),
        alwaysSkipToFirstVocal = preferences.getBoolean(ALWAYS_SKIP_TO_FIRST_VOCAL, false),
        lrclibEnabled = preferences.getBoolean(NetworkFeature.LRCLIB_ENABLED_KEY, false),
        betterLyricsEnabled = preferences.getBoolean(NetworkFeature.BETTERLYRICS_ENABLED_KEY, false),
        lyricallyEnabled = preferences.getBoolean(NetworkFeature.LYRICALLY_ENABLED_KEY, false),
        allowOnlineAlbumCovers = preferences.getBoolean(NetworkFeature.ALLOW_ONLINE_ALBUM_COVERS_KEY, false),
        allowOnlineArtistImages = preferences.getBoolean(NetworkFeature.ALLOW_ONLINE_ARTIST_IMAGES_KEY, true),
        preferredImageSize = preferences.getString(PREFERRED_IMAGE_SIZE, "medium") ?: "medium",
        lastfmScrobblingEnabled = preferences.getBoolean(NetworkFeature.LASTFM_SCROBBLING_ENABLED_KEY, false),
        lastfmNowPlayingEnabled = preferences.getBoolean(NetworkFeature.LASTFM_NOW_PLAYING_ENABLED_KEY, false),
        listenBrainzScrobblingEnabled = preferences.getBoolean(NetworkFeature.LISTENBRAINZ_SCROBBLING_ENABLED_KEY, false),
        listenBrainzNowPlayingEnabled = preferences.getBoolean(NetworkFeature.LISTENBRAINZ_NOW_PLAYING_ENABLED_KEY, false),
        enableMusicVideo = preferences.getBoolean(ENABLE_MUSIC_VIDEO, false),
        hasLocalVideoPermission = LocalMusicVideoResolver.hasVideoReadPermission(context),
        musicVideoProvider = Preferences.musicVideoProvider.prefValue,
        localMusicVideoLocation = Preferences.localMusicVideoLocation.prefValue,
        localMusicVideoFolderUri = Preferences.localMusicVideoFolderUri,
        hasLocalVideoFolderAccess = LocalMusicVideoResolver.hasPersistedReadAccess(
            context = context,
            treeUriString = Preferences.localMusicVideoFolderUri
        ),
        youtubeApiKeyConfigured = preferences.getString(YOUTUBE_API_KEY, "").orEmpty().isNotBlank(),
        discogsApiEnabled = preferences.getBoolean(DISCOGS_API_ENABLED, false),
        discogsApiKeyConfigured = preferences.getString(DISCOGS_API_KEY, "").orEmpty().isNotBlank(),
        rotationLock = preferences.getString(ROTATION_LOCK, "unspecified") ?: "unspecified",
        useAppBrowser = preferences.getBoolean(USE_APP_BROWSER, true),
        voiceSearchDefault = preferences.getBoolean(VOICE_SEARCH_DEFAULT, false),
        compactSearchLayout = preferences.getBoolean(COMPACT_SEARCH_LAYOUT, false),
        useCustomFont = preferences.getBoolean(USE_CUSTOM_FONT, false),
        enableExperimental = preferences.getBoolean(ENABLE_EXPERIMENTAL, false),
        enableSongTrivia = preferences.getBoolean(ENABLE_SONG_TRIVIA, false),
        uiEffect = UiEffect.fromPrefValue(preferences.getString(UI_EFFECT, UiEffect.None.prefValue)).prefValue,
        enableCrossfade = preferences.getBoolean(ENABLE_CROSSFADE, false),
        crossfadeDurationSeconds = crossfadeSeconds,
        updateSearchMode = preferences.getString(NetworkFeature.UPDATE_SEARCH_MODE_KEY, "never") ?: "never",
        isSearchingForUpdate = isSearchingForUpdate,
        lastUpdateSearchMillis = lastUpdateSearchMillis,
        updateInstallState = updateInstallState,
        isCheckingAppNotices = isCheckingAppNotices,
        rerunOnboardAfterUpdate = preferences.getBoolean(RERUN_ONBOARD_AFTER_UPDATE, true),
        versionDisplayName = BuildConfig.VERSION_NAME.replace("DEBUG", "ALPHA")
    )
}

fun buildSettingsCategories(
    context: Context,
    snapshot: SettingsSnapshot
): List<SettingsCategorySpec> {
    val lyricsFontMin = LyricsViewSettings.MIN_FONT_SIZE
    val lyricsFontMax = LyricsViewSettings.MAX_FONT_SIZE

    fun readOptions(@ArrayRes entriesRes: Int, @ArrayRes valuesRes: Int): List<SettingsChoiceOption> {
        val entries = context.resources.getStringArray(entriesRes)
        val values = context.resources.getStringArray(valuesRes)
        return entries.indices.mapNotNull { index ->
            val value = values.getOrNull(index) ?: return@mapNotNull null
            SettingsChoiceOption(label = entries[index], value = value)
        }
    }

    fun selectedLabel(
        options: List<SettingsChoiceOption>,
        selectedValue: String,
        fallback: String = ""
    ): String {
        return options.firstOrNull { it.value == selectedValue }?.label ?: fallback
    }

    val queueNextOptions = readOptions(R.array.queue_next_mode_entries, R.array.queue_next_mode_values)
    val albumShuffleOptions = readOptions(R.array.pref_album_shuffle_mode_entries, R.array.pref_album_shuffle_mode_values)
    val artistShuffleOptions = readOptions(R.array.pref_artist_shuffle_mode_entries, R.array.pref_artist_shuffle_mode_values)
    val imageSizeOptions = readOptions(R.array.pref_image_size_entries, R.array.pref_image_size_values)
    val rotationLockOptions = readOptions(R.array.pref_rotation_lock_entries, R.array.pref_rotation_lock_values)
    val updateModeOptions = readOptions(R.array.pref_update_mode_titles, R.array.pref_update_mode_values)
    val experienceModeOptions = listOf(
        SettingsChoiceOption(
            label = context.getString(R.string.experience_mode_limited_title),
            value = AppExperienceMode.Limited.prefValue
        ),
        SettingsChoiceOption(
            label = context.getString(R.string.experience_mode_full_title),
            value = AppExperienceMode.Full.prefValue
        )
    )
    val isLimited = snapshot.isLimitedExperience

    return buildList {
        // 1. Library
        add(
            SettingsCategorySpec(
                id = SettingsCategoryId.LIBRARY,
                title = context.getString(R.string.library_title),
                iconRes = R.drawable.ic_library_music_24dp,
                sections = listOf(
                    SettingsSectionSpec(
                        id = "section_library",
                        title = context.getString(R.string.library_title),
                        items = buildList {
                            add(SettingsItem.ThemeSelector(GENERAL_THEME, snapshot.generalTheme))
                            val albumArtColors = snapshot.albumArtThemeColors
                            val albumArtSwatches = albumArtColors?.let {
                                listOf(it.surfaceColor, it.primaryColor, it.highlightColor)
                            }.orEmpty()
                            if (snapshot.generalTheme == GeneralTheme.CUSTOM) {
                                add(
                                    SettingsItem.ColorPicker(
                                        key = CUSTOM_SURFACE,
                                        iconRes = R.drawable.ic_format_color_fill_24dp,
                                        title = context.getString(R.string.custom_surface_title),
                                        colorInt = snapshot.customSurface,
                                        summary = formatColorSummary(
                                            snapshot.customSurface,
                                            ColorPalette.colorChoices,
                                            ColorPalette.colorNames
                                        )
                                    )
                                )
                                add(
                                    SettingsItem.ColorPicker(
                                        key = CUSTOM_PRIMARY,
                                        iconRes = R.drawable.ic_palette_24dp,
                                        title = context.getString(R.string.custom_primary_title),
                                        colorInt = snapshot.customPrimary,
                                        summary = formatColorSummary(
                                            snapshot.customPrimary,
                                            ColorPalette.colorChoices,
                                            ColorPalette.colorNames
                                        )
                                    )
                                )
                                add(
                                    SettingsItem.ColorPicker(
                                        key = CUSTOM_HIGHLIGHT,
                                        iconRes = R.drawable.ic_invert_colors_24dp,
                                        title = context.getString(R.string.custom_highlight_title),
                                        colorInt = snapshot.customHighlight,
                                        summary = formatColorSummary(
                                            snapshot.customHighlight,
                                            ColorPalette.colorChoices,
                                            ColorPalette.colorNames
                                        )
                                    )
                                )
                            }
                            if (snapshot.generalTheme == GeneralTheme.CUSTOM ||
                                snapshot.generalTheme == GeneralTheme.ALBUM_ART
                            ) {
                                add(
                                    SettingsItem.Action(
                                        key = KEY_USE_ALBUM_ART_COLORS_FOR_CUSTOM_THEME,
                                        iconRes = R.drawable.ic_colorize_24dp,
                                        title = context.getString(R.string.use_album_art_colors_for_custom_theme_title),
                                        summary = context.getString(
                                            if (albumArtColors != null) {
                                                R.string.use_album_art_colors_for_custom_theme_summary
                                            } else {
                                                R.string.use_album_art_colors_unavailable_summary
                                            }
                                        ),
                                        enabled = albumArtColors != null,
                                        previewColors = albumArtSwatches
                                    )
                                )
                            }
                            add(
                                SettingsItem.Action(
                                    key = LIBRARY_CATEGORIES,
                                    iconRes = R.drawable.ic_grid_24dp,
                                    title = context.getString(R.string.library_categories_title),
                                    summary = context.getString(R.string.library_categories_summary)
                                )
                            )
                            if (!snapshot.isTablet) {
                                add(
                                    SettingsItem.Switch(
                                        key = HIDE_NAV_LABELS,
                                        iconRes = R.drawable.ic_visibility_off_24dp,
                                        title = context.getString(R.string.hide_nav_labels_title),
                                        summary = context.getString(R.string.hide_nav_labels_summary),
                                        checked = snapshot.hideNavLabels
                                    )
                                )
                            }
                            val startupPageOptions = snapshot.startupPageCategories.map { category ->
                                SettingsChoiceOption(
                                    label = context.getString(category.titleRes),
                                    value = category.name
                                )
                            }
                            val effectiveStartupPage = startupPageOptions
                                .firstOrNull { it.value.equals(snapshot.startupPage, ignoreCase = true) }
                                ?.value
                                ?: startupPageOptions
                                    .firstOrNull { it.value.equals(snapshot.defaultStartupPage, ignoreCase = true) }
                                    ?.value
                                ?: startupPageOptions.firstOrNull()?.value.orEmpty()
                            add(
                                SettingsItem.Choice(
                                    key = STARTUP_PAGE,
                                    iconRes = R.drawable.ic_home_24dp,
                                    title = context.getString(R.string.startup_tab_title),
                                    dialogTitle = context.getString(R.string.startup_tab_title),
                                    summary = selectedLabel(startupPageOptions, effectiveStartupPage),
                                    selectedValue = effectiveStartupPage,
                                    options = startupPageOptions
                                )
                            )
                            add(
                                SettingsItem.TwoButton(
                                    key = CHOOSE_LIBRARY_FOLDERS,
                                    iconRes = R.drawable.ic_folder_24dp,
                                    title = context.getString(R.string.choose_library_folders_title),
                                    summary = context.getString(R.string.choose_library_folders_summary),
                                    primaryButtonLabel = context.getString(R.string.configure_action),
                                    secondaryButtonLabel = context.getString(R.string.action_scan)
                                )
                            )
                            if (!isLimited) {
                                add(
                                    SettingsItem.Switch(
                                        key = USE_FOLDER_ART,
                                        iconRes = R.drawable.ic_image_24dp,
                                        title = context.getString(R.string.use_folder_album_cover_title),
                                        summary = context.getString(R.string.use_folder_album_cover_summary),
                                        checked = snapshot.useFolderArt
                                    )
                                )
                                add(
                                    SettingsItem.Switch(
                                        key = HIDE_SEARCH_BAR,
                                        iconRes = R.drawable.ic_search_off_24dp,
                                        title = context.getString(R.string.hide_search_bar_title),
                                        summary = context.getString(R.string.hide_search_bar_summary),
                                        checked = snapshot.hideSearchBar
                                    )
                                )
                                add(
                                    SettingsItem.Switch(
                                        key = BOTTOM_BUTTONS_ON_TOP,
                                        iconRes = R.drawable.ic_dock_top_24dp,
                                        title = context.getString(R.string.bottom_buttons_on_top_title),
                                        summary = context.getString(R.string.bottom_buttons_on_top_summary),
                                        checked = snapshot.bottomButtonsOnTop
                                    )
                                )
                                val cornerRadiusKey = if (!snapshot.isTablet) {
                                    BOTTOM_SHEET_CORNER_RADIUS
                                } else {
                                    BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE
                                }
                                val cornerRadiusValue = (if (!snapshot.isTablet) {
                                    snapshot.bottomSheetCornerRadius
                                } else {
                                    snapshot.bottomSheetCornerRadiusFoldable
                                }).coerceIn(0, 30)
                                add(
                                    SettingsItem.Action(
                                        key = cornerRadiusKey,
                                        iconRes = if (!snapshot.isTablet) {
                                            R.drawable.ic_rounded_corner_24dp
                                        } else {
                                            R.drawable.ic_crop_square_24dp
                                        },
                                        title = context.getString(R.string.dialog_bottom_radius_title),
                                        summary = "${context.getString(R.string.dialog_bottom_radius_summary)} • $cornerRadiusValue dp"
                                    )
                                )
                            }
                        }
                    )
                )
            )
        )

        // 2. Now Playing
        if (!isLimited) {
            add(
            SettingsCategorySpec(
                id = SettingsCategoryId.NOW_PLAYING,
                title = context.getString(R.string.now_playing_title),
                iconRes = R.drawable.ic_play_24dp,
                sections = listOf(
                    SettingsSectionSpec(
                        id = "section_now_playing",
                        title = context.getString(R.string.now_playing_title),
                        items = buildList {
                            add(
                                SettingsItem.Switch(
                                    key = OPEN_PLAYER_ON_LAUNCH,
                                    iconRes = R.drawable.ic_rocket_launch_24dp,
                                    title = context.getString(R.string.open_player_on_launch_title),
                                    summary = context.getString(R.string.open_player_on_launch_summary),
                                    checked = snapshot.openPlayerOnLaunch
                                )
                            )
                            if (snapshot.isFoldable) {
                                add(
                                    SettingsItem.Switch(
                                        key = UNIFIED_NPS,
                                        iconRes = R.drawable.ic_devices_fold_24dp,
                                        title = context.getString(R.string.unified_nps_title),
                                        summary = context.getString(R.string.unified_nps_summary),
                                        checked = snapshot.unifiedNps
                                    )
                                )
                            }
                            add(
                                SettingsItem.Switch(
                                    key = ENABLE_SCROLLING_TEXT,
                                    iconRes = R.drawable.ic_text_rotation_none_24dp,
                                    title = context.getString(R.string.scrolling_text_title),
                                    summary = context.getString(R.string.scrolling_text_summary),
                                    checked = snapshot.enableScrollingText
                                )
                            )
                            if (snapshot.isTablet) {
                                add(
                                    SettingsItem.Switch(
                                        key = DISPLAY_EXTRA_INFO,
                                        iconRes = R.drawable.ic_visibility_24dp,
                                        title = context.getString(R.string.display_extra_info_title),
                                        summary = context.getString(R.string.display_extra_info_summary),
                                        checked = snapshot.displayExtraInfo
                                    )
                                )
                            }
                            if (snapshot.displayExtraInfo) {
                                add(
                                    SettingsItem.Action(
                                        key = EXTRA_INFO,
                                        iconRes = R.drawable.ic_recenter_24dp,
                                        title = context.getString(R.string.select_extra_info_title),
                                        summary = context.getString(R.string.select_extra_info_summary)
                                    )
                                )
                            }
                        }
                    )
                )
            )
            )
        }

        // 3. Playback
        add(
            SettingsCategorySpec(
                id = SettingsCategoryId.PLAYBACK,
                title = context.getString(R.string.playback_title),
                iconRes = R.drawable.ic_music_note_24dp,
                sections = listOf(
                    SettingsSectionSpec(
                        id = "section_playback",
                        title = context.getString(R.string.playback_title),
                        items = buildList {
                            add(
                                SettingsItem.Switch(
                                    key = ENABLE_PAUSE_FADE,
                                    iconRes = R.drawable.ic_volume_down_24dp,
                                    title = context.getString(R.string.pause_fade_title),
                                    summary = context.getString(R.string.pause_fade_summary),
                                    checked = snapshot.enablePauseFade
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = ENABLE_CROSSFADE,
                                    iconRes = R.drawable.ic_instant_mix_24dp,
                                    title = context.getString(R.string.crossfade_title),
                                    summary = context.getString(R.string.crossfade_summary),
                                    checked = snapshot.enableCrossfade
                                )
                            )
                            if (snapshot.enableCrossfade) {
                                add(
                                    SettingsItem.Slider(
                                        key = CROSSFADE_DURATION,
                                        iconRes = R.drawable.ic_timer_24dp,
                                        title = context.getString(R.string.crossfade_duration_title),
                                        summary = context.getString(R.string.crossfade_duration_summary),
                                        value = snapshot.crossfadeDurationSeconds,
                                        min = 1,
                                        max = 10,
                                        valueSuffix = " s"
                                    )
                                )
                            }
                            add(
                                SettingsItem.Switch(
                                    key = PAUSE_ON_ZERO_VOLUME,
                                    iconRes = R.drawable.ic_volume_off_24dp,
                                    title = context.getString(R.string.pause_on_zero_volume_title),
                                    summary = context.getString(R.string.pause_on_zero_volume_summary),
                                    checked = snapshot.pauseOnZeroVolume
                                )
                            )
                            if (!isLimited) {
                                add(
                                    SettingsItem.Switch(
                                        key = MP3_INDEX_SEEKING,
                                        iconRes = R.drawable.ic_fast_forward_24dp,
                                        title = context.getString(R.string.mp3_index_seeking_title),
                                        summary = context.getString(R.string.mp3_index_seeking_summary),
                                        checked = snapshot.mp3IndexSeeking
                                    )
                                )
                                add(
                                    SettingsItem.Switch(
                                        key = PLAY_ALL_SONGS_WHEN_SEARCHING,
                                        iconRes = R.drawable.ic_playlist_play_24dp,
                                        title = context.getString(R.string.play_all_songs_when_searching_title),
                                        summary = context.getString(R.string.play_all_songs_when_searching_summary),
                                        checked = snapshot.playAllSongsWhenSearching
                                    )
                                )
                                add(
                                    SettingsItem.Choice(
                                        key = QUEUE_NEXT_MODE,
                                        iconRes = R.drawable.ic_queue_play_next_24dp,
                                        title = context.getString(R.string.queue_next_mode_title),
                                        dialogTitle = context.getString(R.string.queue_next_mode_title),
                                        summary = selectedLabel(queueNextOptions, snapshot.queueNextMode),
                                        selectedValue = snapshot.queueNextMode,
                                        options = queueNextOptions
                                    )
                                )
                            }
                            add(
                                SettingsItem.Action(
                                    key = ON_CLEAR_QUEUE_ACTION,
                                    iconRes = R.drawable.ic_clear_all_24dp,
                                    title = context.getString(R.string.on_clear_queue_title),
                                    summary = snapshot.clearQueueActionLabel
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = CLEAR_QUEUE_ON_COMPLETION,
                                    iconRes = R.drawable.ic_remove_from_queue_24dp,
                                    title = context.getString(R.string.clear_queue_on_completion_title),
                                    summary = context.getString(R.string.clear_queue_on_completion_summary),
                                    checked = snapshot.clearQueueOnCompletion
                                )
                            )
                            if (!isLimited) {
                                add(
                                    SettingsItem.Choice(
                                        key = ALBUM_SHUFFLE_MODE,
                                        iconRes = R.drawable.ic_shuffle_24dp,
                                        title = context.getString(R.string.album_shuffle_mode_title),
                                        dialogTitle = context.getString(R.string.album_shuffle_mode_title),
                                        summary = selectedLabel(albumShuffleOptions, snapshot.albumShuffleMode),
                                        selectedValue = snapshot.albumShuffleMode,
                                        options = albumShuffleOptions
                                    )
                                )
                                add(
                                    SettingsItem.Choice(
                                        key = ARTIST_SHUFFLE_MODE,
                                        iconRes = R.drawable.ic_shuffle_on_24dp,
                                        title = context.getString(R.string.artist_shuffle_mode_title),
                                        dialogTitle = context.getString(R.string.artist_shuffle_mode_title),
                                        summary = selectedLabel(artistShuffleOptions, snapshot.artistShuffleMode),
                                        selectedValue = snapshot.artistShuffleMode,
                                        options = artistShuffleOptions
                                    )
                                )
                            }
                        }
                    )
                )
            )
        )

        // 4. Connectivity
        add(
            SettingsCategorySpec(
                id = SettingsCategoryId.CONNECTIVITY,
                title = context.getString(R.string.connectivity_title),
                iconRes = R.drawable.ic_media_output_24dp,
                sections = listOf(
                    SettingsSectionSpec(
                        id = "section_connectivity",
                        title = context.getString(R.string.connectivity_title),
                        items = buildList {
                            add(
                                SettingsItem.Switch(
                                    key = PLAY_ON_HEADSET_PLUG,
                                    iconRes = R.drawable.ic_headphones_24dp,
                                    title = context.getString(R.string.play_on_headset_plug_title),
                                    summary = context.getString(R.string.play_on_headset_plug_summary),
                                    checked = snapshot.playOnHeadsetPlug
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = PLAY_ON_BLUETOOTH_CONNECT,
                                    iconRes = R.drawable.ic_bluetooth_connected_24dp,
                                    title = context.getString(R.string.play_on_bluetooth_connect_title),
                                    summary = context.getString(R.string.play_on_bluetooth_connect_summary),
                                    checked = snapshot.playOnBluetoothConnect
                                )
                            )
                            if (snapshot.playOnBluetoothConnect) {
                                add(
                                    SettingsItem.Choice(
                                        key = PREFERRED_BLUETOOTH_DEVICE,
                                        iconRes = R.drawable.ic_media_bluetooth_on_24dp,
                                        title = context.getString(R.string.preferred_bluetooth_device_title),
                                        dialogTitle = context.getString(R.string.preferred_bluetooth_device_title),
                                        summary = selectedLabel(
                                            snapshot.bluetoothDevices,
                                            snapshot.preferredBluetoothDevice,
                                            context.getString(R.string.preferred_bluetooth_device_summary)
                                        ),
                                        selectedValue = snapshot.preferredBluetoothDevice,
                                        options = snapshot.bluetoothDevices
                                    )
                                )
                            }
                            if (!isLimited) {
                                add(
                                    SettingsItem.Switch(
                                        key = AUTO_LAUNCH_CAR_MODE,
                                        iconRes = R.drawable.ic_directions_car_24dp,
                                        title = context.getString(R.string.auto_launch_car_mode_title),
                                        summary = context.getString(R.string.auto_launch_car_mode_summary),
                                        checked = snapshot.autoLaunchCarMode
                                    )
                                )
                                if (snapshot.autoLaunchCarMode) {
                                    add(
                                        SettingsItem.Choice(
                                            key = AUTO_LAUNCH_CAR_BT_DEVICE,
                                            iconRes = R.drawable.ic_bluetooth_drive_24dp,
                                            title = context.getString(R.string.auto_launch_car_bt_device_title),
                                            dialogTitle = context.getString(R.string.auto_launch_car_bt_device_title),
                                            summary = selectedLabel(
                                                snapshot.bluetoothDevices,
                                                snapshot.autoLaunchCarBtDevice,
                                                context.getString(R.string.auto_launch_car_bt_device_summary)
                                            ),
                                            selectedValue = snapshot.autoLaunchCarBtDevice,
                                            options = snapshot.bluetoothDevices
                                        )
                                    )
                                }
                                add(
                                    SettingsItem.Switch(
                                        key = AUTO_LAUNCH_DESK_MODE,
                                        iconRes = R.drawable.ic_dock_24dp,
                                        title = context.getString(R.string.auto_launch_desk_mode_title),
                                        summary = context.getString(R.string.auto_launch_desk_mode_summary),
                                        checked = snapshot.autoLaunchDeskMode
                                    )
                                )
                            }
                        }
                    )
                )
            )
        )

        if (!isLimited) {
        // 5. Lyrics + Lyrics Providers
        add(
            SettingsCategorySpec(
                id = SettingsCategoryId.LYRICS,
                title = context.getString(R.string.lyrics_preferences_title),
                iconRes = R.drawable.ic_lyrics_outline_24dp,
                sections = listOf(
                    SettingsSectionSpec(
                        id = "section_lyrics",
                        title = context.getString(R.string.lyrics_preferences_title),
                        isPrimarySection = true,
                        items = buildList {
                            add(
                                SettingsItem.Switch(
                                    key = LYRICS_GESTURE_DOUBLE_TAP,
                                    iconRes = R.drawable.ic_touch_app_24dp,
                                    title = context.getString(R.string.lyrics_gesture_switch_title),
                                    summary = context.getString(R.string.lyrics_gesture_switch_summary),
                                    checked = snapshot.lyricsGestureDoubleTap
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = ALWAYS_SHOW_LYRICS,
                                    iconRes = R.drawable.ic_closed_caption_outline_24dp,
                                    title = context.getString(R.string.always_show_lyrics_title),
                                    summary = context.getString(R.string.always_show_lyrics_summary),
                                    checked = snapshot.alwaysShowLyrics
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = LYRICS_PINCH_TO_ZOOM,
                                    iconRes = R.drawable.ic_pinch_zoom_24dp,
                                    title = context.getString(R.string.lyrics_pinch_to_zoom_title),
                                    summary = context.getString(R.string.lyrics_pinch_to_zoom_summary),
                                    checked = snapshot.lyricsPinchToZoom
                                )
                            )
                            if (!snapshot.lyricsPinchToZoom) {
                                if (!snapshot.isTablet) {
                                    add(
                                        SettingsItem.Action(
                                            key = LyricsViewSettings.Key.SYNCED_FONT_SIZE,
                                            iconRes = R.drawable.ic_format_size_24dp,
                                            title = context.getString(R.string.synced_font_size_title),
                                            summary = "${context.getString(R.string.lyrics_font_size_sp_value, snapshot.syncedLyricsFontSize.coerceIn(lyricsFontMin, lyricsFontMax))} • ${context.getString(R.string.synced_font_size_summary)}"
                                        )
                                    )
                                    add(
                                        SettingsItem.Action(
                                            key = LyricsViewSettings.Key.UNSYNCED_FONT_SIZE,
                                            iconRes = R.drawable.ic_subject_24dp,
                                            title = context.getString(R.string.unsynced_font_size_title),
                                            summary = "${context.getString(R.string.lyrics_font_size_sp_value, snapshot.unsyncedLyricsFontSize.coerceIn(lyricsFontMin, lyricsFontMax))} • ${context.getString(R.string.unsynced_font_size_summary)}"
                                        )
                                    )
                                } else {
                                    add(
                                        SettingsItem.Action(
                                            key = LyricsViewSettings.Key.SYNCED_FONT_SIZE_FOLDABLE,
                                            iconRes = R.drawable.ic_text_increase_24dp,
                                            title = context.getString(R.string.synced_font_size_title),
                                            summary = "${context.getString(R.string.lyrics_font_size_sp_value, snapshot.syncedLyricsFontSizeFoldable.coerceIn(lyricsFontMin, lyricsFontMax))} • ${context.getString(R.string.synced_font_size_summary)}"
                                        )
                                    )
                                    add(
                                        SettingsItem.Action(
                                            key = LyricsViewSettings.Key.UNSYNCED_FONT_SIZE_FOLDABLE,
                                            iconRes = R.drawable.ic_format_align_left_24dp,
                                            title = context.getString(R.string.unsynced_font_size_title),
                                            summary = "${context.getString(R.string.lyrics_font_size_sp_value, snapshot.unsyncedLyricsFontSizeFoldable.coerceIn(lyricsFontMin, lyricsFontMax))} • ${context.getString(R.string.unsynced_font_size_summary)}"
                                        )
                                    )
                                }
                            }
                            add(
                                SettingsItem.Switch(
                                    key = MARK_INSTRUMENTAL_TRACKS_BY_TITLE,
                                    iconRes = R.drawable.ic_piano_24dp,
                                    title = context.getString(R.string.detect_instrumental_tracks_title),
                                    summary = context.getString(R.string.detect_instrumental_tracks_summary),
                                    checked = snapshot.markInstrumentalTracksByTitle
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = KEY_FORCE_UTF8_LYRICS,
                                    iconRes = R.drawable.ic_translate_24dp,
                                    title = context.getString(R.string.treat_all_lyrics_files_as_utf8_title),
                                    summary = context.getString(R.string.treat_all_lyrics_files_as_utf8_summary),
                                    checked = snapshot.forceUtf8EncodingForLyrics
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = ALWAYS_SKIP_TO_FIRST_VOCAL,
                                    iconRes = R.drawable.ic_next_24dp,
                                    title = context.getString(R.string.always_skip_to_first_vocal_title),
                                    summary = context.getString(R.string.always_skip_to_first_vocal_summary),
                                    checked = snapshot.alwaysSkipToFirstVocal
                                )
                            )
                        }
                    ),
                    SettingsSectionSpec(
                        id = "section_lyrics_providers",
                        title = context.getString(R.string.lyrics_providers_title),
                        isPrimarySection = false,
                        items = listOf(
                            SettingsItem.Switch(
                                key = NetworkFeature.LRCLIB_ENABLED_KEY,
                                iconRes = R.drawable.ic_cloud_download_24dp,
                                title = context.getString(R.string.use_lrclib_provider_title),
                                summary = context.getString(R.string.use_lrclib_provider_summary),
                                checked = snapshot.lrclibEnabled
                            ),
                            SettingsItem.Switch(
                                key = NetworkFeature.BETTERLYRICS_ENABLED_KEY,
                                iconRes = R.drawable.ic_cloud_sync_24dp,
                                title = context.getString(R.string.use_betterlyrics_provider_title),
                                summary = context.getString(R.string.use_betterlyrics_provider_summary),
                                checked = snapshot.betterLyricsEnabled
                            ),
                            SettingsItem.Switch(
                                key = NetworkFeature.LYRICALLY_ENABLED_KEY,
                                iconRes = R.drawable.ic_cloud_queue_24dp,
                                title = context.getString(R.string.use_lyrically_provider_title),
                                summary = context.getString(R.string.use_lyrically_provider_summary),
                                checked = snapshot.lyricallyEnabled
                            ),
                            SettingsItem.Action(
                                key = KEY_CLEAR_LYRICS,
                                iconRes = R.drawable.ic_delete_24dp,
                                title = context.getString(R.string.delete_downloaded_lyrics_title),
                                summary = context.getString(R.string.delete_downloaded_lyrics_summary)
                            )
                        )
                    )
                )
            )
        )

        // 6. Network
        add(
            SettingsCategorySpec(
                id = SettingsCategoryId.NETWORK,
                title = context.getString(R.string.network_title),
                iconRes = R.drawable.ic_language_24dp,
                sections = listOf(
                    SettingsSectionSpec(
                        id = "section_network",
                        title = context.getString(R.string.network_title),
                        items = buildList {
                            add(
                                SettingsItem.Switch(
                                    key = NetworkFeature.ALLOW_ONLINE_ALBUM_COVERS_KEY,
                                    iconRes = R.drawable.ic_album_24dp,
                                    title = context.getString(R.string.online_album_covers_title),
                                    summary = context.getString(R.string.online_album_covers_summary),
                                    checked = snapshot.allowOnlineAlbumCovers
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = NetworkFeature.ALLOW_ONLINE_ARTIST_IMAGES_KEY,
                                    iconRes = R.drawable.ic_artist_24dp,
                                    title = context.getString(R.string.online_artist_images_title),
                                    summary = context.getString(R.string.online_artist_images_summary),
                                    checked = snapshot.allowOnlineArtistImages
                                )
                            )
                            add(
                                SettingsItem.Choice(
                                    key = PREFERRED_IMAGE_SIZE,
                                    iconRes = R.drawable.ic_photo_size_select_large_24dp,
                                    title = context.getString(R.string.preferred_image_size_title),
                                    dialogTitle = context.getString(R.string.preferred_image_size_title),
                                    summary = selectedLabel(imageSizeOptions, snapshot.preferredImageSize),
                                    selectedValue = snapshot.preferredImageSize,
                                    options = imageSizeOptions,
                                    enabled = snapshot.allowOnlineAlbumCovers || snapshot.allowOnlineArtistImages
                                )
                            )
                            add(
                                SettingsItem.Action(
                                    key = LASTFM_LOGIN,
                                    iconRes = R.drawable.ic_person_24dp,
                                    title = context.getString(R.string.lastfm_login_title),
                                    summary = context.getString(R.string.lastfm_login_summary)
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = NetworkFeature.LASTFM_SCROBBLING_ENABLED_KEY,
                                    iconRes = R.drawable.ic_radio_24dp,
                                    title = context.getString(R.string.lastfm_scrobbling_title),
                                    summary = context.getString(R.string.lastfm_scrobbling_summary),
                                    checked = snapshot.lastfmScrobblingEnabled
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = NetworkFeature.LASTFM_NOW_PLAYING_ENABLED_KEY,
                                    iconRes = R.drawable.ic_podcasts_24dp,
                                    title = context.getString(R.string.lastfm_now_playing_title),
                                    summary = context.getString(R.string.lastfm_now_playing_summary),
                                    checked = snapshot.lastfmNowPlayingEnabled
                                )
                            )
                            add(
                                SettingsItem.Action(
                                    key = LISTENBRAINZ_LOGIN,
                                    iconRes = R.drawable.ic_account_circle_24dp,
                                    title = context.getString(R.string.listenbrainz_login_title),
                                    summary = context.getString(R.string.listenbrainz_login_summary)
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = NetworkFeature.LISTENBRAINZ_SCROBBLING_ENABLED_KEY,
                                    iconRes = R.drawable.ic_hub_24dp,
                                    title = context.getString(R.string.listenbrainz_scrobbling_title),
                                    summary = context.getString(R.string.listenbrainz_scrobbling_summary),
                                    checked = snapshot.listenBrainzScrobblingEnabled
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = NetworkFeature.LISTENBRAINZ_NOW_PLAYING_ENABLED_KEY,
                                    iconRes = R.drawable.ic_sensors_24dp,
                                    title = context.getString(R.string.listenbrainz_now_playing_title),
                                    summary = context.getString(R.string.listenbrainz_now_playing_summary),
                                    checked = snapshot.listenBrainzNowPlayingEnabled
                                )
                            )
                            add(
                                SettingsItem.Switch(
                                    key = DISCOGS_API_ENABLED,
                                    iconRes = R.drawable.ic_library_add_24dp,
                                    title = context.getString(R.string.enable_discogs_api_title),
                                    summary = context.getString(R.string.enable_discogs_api_summary),
                                    checked = snapshot.discogsApiEnabled
                                )
                            )
                            if (snapshot.discogsApiEnabled) {
                                add(
                                    SettingsItem.Action(
                                        key = DISCOGS_API_KEY,
                                        iconRes = R.drawable.ic_lock_24dp,
                                        title = context.getString(R.string.discogs_api_key_title),
                                        summary = if (snapshot.discogsApiKeyConfigured) {
                                            context.getString(R.string.discogs_api_key_summary_configured)
                                        } else {
                                            context.getString(R.string.discogs_api_key_summary_unset)
                                        }
                                    )
                                )
                            }
                        }
                    )
                )
            )
        )
        }

        // 7. Advanced
        add(
            SettingsCategorySpec(
                id = SettingsCategoryId.ADVANCED,
                title = context.getString(R.string.advanced_title),
                iconRes = R.drawable.ic_settings_applications_24dp,
                sections = listOf(
                    SettingsSectionSpec(
                        id = "section_advanced",
                        title = context.getString(R.string.advanced_title),
                        items = buildList {
                            add(
                                SettingsItem.Choice(
                                    key = EXPERIENCE_MODE,
                                    iconRes = R.drawable.ic_tune_24dp,
                                    title = context.getString(R.string.experience_mode_title),
                                    dialogTitle = context.getString(R.string.experience_mode_title),
                                    summary = selectedLabel(
                                        experienceModeOptions,
                                        snapshot.experienceMode,
                                        context.getString(R.string.experience_mode_full_title)
                                    ),
                                    selectedValue = snapshot.experienceMode,
                                    options = experienceModeOptions
                                )
                            )
                            if (!isLimited) {
                                add(
                                    SettingsItem.Choice(
                                        key = ROTATION_LOCK,
                                        iconRes = R.drawable.ic_screen_rotation_24dp,
                                        title = context.getString(R.string.rotation_lock_title),
                                        dialogTitle = context.getString(R.string.rotation_lock_title),
                                        summary = selectedLabel(rotationLockOptions, snapshot.rotationLock),
                                        selectedValue = snapshot.rotationLock,
                                        options = rotationLockOptions
                                    )
                                )
                                add(
                                    SettingsItem.Switch(
                                        key = USE_APP_BROWSER,
                                        iconRes = R.drawable.ic_open_in_new_24dp,
                                        title = context.getString(R.string.use_app_browser_title),
                                        summary = context.getString(R.string.use_app_browser_summary),
                                        checked = snapshot.useAppBrowser
                                    )
                                )
                                add(
                                    SettingsItem.Switch(
                                        key = VOICE_SEARCH_DEFAULT,
                                        iconRes = R.drawable.ic_mic_24dp,
                                        title = context.getString(R.string.voice_search_title),
                                        summary = context.getString(R.string.voice_search_summary),
                                        checked = snapshot.voiceSearchDefault
                                    )
                                )
                                if (snapshot.isTablet) {
                                    add(
                                        SettingsItem.Switch(
                                            key = COMPACT_SEARCH_LAYOUT,
                                            iconRes = R.drawable.ic_phone_android_24dp,
                                            title = context.getString(R.string.compact_search_layout_title),
                                            summary = context.getString(R.string.compact_search_layout_summary),
                                            checked = snapshot.compactSearchLayout
                                        )
                                    )
                                }
                                add(
                                    SettingsItem.Switch(
                                        key = USE_CUSTOM_FONT,
                                        iconRes = R.drawable.ic_font_download_24dp,
                                        title = context.getString(R.string.custom_font_title),
                                        summary = context.getString(R.string.custom_font_summary),
                                        checked = snapshot.useCustomFont
                                    )
                                )
                                add(
                                    SettingsItem.Switch(
                                        key = ENABLE_EXPERIMENTAL,
                                        iconRes = R.drawable.ic_science_24dp,
                                        title = context.getString(R.string.enable_experimental_title),
                                        summary = context.getString(R.string.enable_experimental_summary),
                                        checked = snapshot.enableExperimental
                                    )
                                )
                            }
                        }
                    )
                )
            )
        )

        // 8. Experimental
        if (!isLimited && snapshot.enableExperimental) {
            val uiEffectOptions = listOf(
                SettingsChoiceOption(
                    context.getString(R.string.ui_effect_none),
                    UiEffect.None.prefValue
                ),
                SettingsChoiceOption(
                    context.getString(R.string.ui_effect_frosted_glass),
                    UiEffect.FrostedGlass.prefValue
                ),
                SettingsChoiceOption(
                    context.getString(R.string.ui_effect_liquid_glass),
                    UiEffect.LiquidGlass.prefValue
                ),
                SettingsChoiceOption(
                    context.getString(R.string.ui_effect_ambient_glow),
                    UiEffect.AmbientGlow.prefValue
                ),
                SettingsChoiceOption(
                    context.getString(R.string.ui_effect_soft_depth),
                    UiEffect.SoftDepth.prefValue
                ),
                SettingsChoiceOption(
                    context.getString(R.string.ui_effect_brushed_metal),
                    UiEffect.BrushedMetal.prefValue
                )
            )
            val musicVideoProviderOptions = MusicVideoProvider
                .availableProviders(BuildConfig.ENABLE_INNERTUBE)
                .map { provider ->
                    SettingsChoiceOption(
                        label = context.getString(provider.titleRes),
                        value = provider.prefValue
                    )
                }
            val selectedMusicVideoProvider = MusicVideoProvider.fromPrefValue(
                snapshot.musicVideoProvider,
                default = if (BuildConfig.ENABLE_INNERTUBE) {
                    MusicVideoProvider.InnerTube
                } else {
                    MusicVideoProvider.Official
                }
            ).coerceForBuild(BuildConfig.ENABLE_INNERTUBE)
            val localVideoLocationOptions = LocalMusicVideoLocation.entries.map { location ->
                SettingsChoiceOption(
                    label = context.getString(location.titleRes),
                    value = location.prefValue
                )
            }
            val selectedLocalVideoLocation = LocalMusicVideoLocation.fromPrefValue(
                snapshot.localMusicVideoLocation
            )
            add(
                SettingsCategorySpec(
                    id = SettingsCategoryId.EXPERIMENTAL,
                    title = context.getString(R.string.experimental_title),
                    iconRes = R.drawable.ic_auto_awesome_24dp,
                    sections = listOf(
                        SettingsSectionSpec(
                            id = "section_experimental",
                            title = context.getString(R.string.experimental_title),
                            summary = context.getString(R.string.experimental_summary),
                            items = buildList {
                                add(
                                    SettingsItem.Choice(
                                        key = UI_EFFECT,
                                        iconRes = R.drawable.ic_sound_sampler_24dp,
                                        title = context.getString(R.string.ui_effect_title),
                                        dialogTitle = context.getString(R.string.ui_effect_title),
                                        summary = selectedLabel(uiEffectOptions, snapshot.uiEffect),
                                        selectedValue = snapshot.uiEffect,
                                        options = uiEffectOptions
                                    )
                                )
                                add(
                                    SettingsItem.Switch(
                                        key = ENABLE_SONG_TRIVIA,
                                        iconRes = R.drawable.ic_lightbulb_24dp,
                                        title = context.getString(R.string.song_trivia_setting_title),
                                        summary = context.getString(R.string.song_trivia_setting_summary),
                                        checked = snapshot.enableSongTrivia
                                    )
                                )
                                add(
                                    SettingsItem.Switch(
                                        key = ENABLE_MUSIC_VIDEO,
                                        iconRes = R.drawable.ic_music_video_24dp,
                                        title = context.getString(R.string.music_video_setting_title),
                                        summary = context.getString(R.string.music_video_setting_summary),
                                        checked = snapshot.enableMusicVideo
                                    )
                                )
                                if (snapshot.enableMusicVideo) {
                                    add(
                                        SettingsItem.Choice(
                                            key = MUSIC_VIDEO_PROVIDER,
                                            iconRes = R.drawable.ic_hdmi_24dp,
                                            title = context.getString(R.string.music_video_provider_title),
                                            dialogTitle = context.getString(R.string.music_video_provider_title),
                                            summary = selectedLabel(
                                                musicVideoProviderOptions,
                                                selectedMusicVideoProvider.prefValue
                                            ),
                                            selectedValue = selectedMusicVideoProvider.prefValue,
                                            options = musicVideoProviderOptions
                                        )
                                    )
                                    if (selectedMusicVideoProvider.usesLocalVideos) {
                                        add(
                                            SettingsItem.Choice(
                                                key = LOCAL_MUSIC_VIDEO_LOCATION,
                                                iconRes = R.drawable.ic_folder_24dp,
                                                title = context.getString(R.string.local_music_video_location_title),
                                                dialogTitle = context.getString(R.string.local_music_video_location_title),
                                                summary = selectedLabel(
                                                    localVideoLocationOptions,
                                                    selectedLocalVideoLocation.prefValue
                                                ),
                                                selectedValue = selectedLocalVideoLocation.prefValue,
                                                options = localVideoLocationOptions
                                            )
                                        )
                                        if (selectedLocalVideoLocation == LocalMusicVideoLocation.CustomFolder) {
                                            val folderDisplay = snapshot.localMusicVideoFolderUri
                                                .takeIf { it.isNotBlank() && snapshot.hasLocalVideoFolderAccess }
                                                ?.let { LocalMusicVideoResolver.formatFolderDisplayPath(it) }
                                                ?.takeIf { it.isNotBlank() }
                                            add(
                                                SettingsItem.Action(
                                                    key = LOCAL_MUSIC_VIDEO_FOLDER_URI,
                                                    iconRes = R.drawable.ic_folder_24dp,
                                                    title = context.getString(R.string.local_music_video_folder_title),
                                                    summary = folderDisplay
                                                        ?: context.getString(R.string.local_music_video_folder_unset)
                                                )
                                            )
                                        } else if (!snapshot.hasLocalVideoPermission) {
                                            add(
                                                SettingsItem.Action(
                                                    key = KEY_GRANT_LOCAL_VIDEO_PERMISSION,
                                                    iconRes = R.drawable.ic_lock_open_24dp,
                                                    title = context.getString(R.string.music_video_grant_permission_title),
                                                    summary = context.getString(R.string.music_video_grant_permission_summary)
                                                )
                                            )
                                        }
                                    }
                                    if (selectedMusicVideoProvider.usesOfficialApi) {
                                        add(
                                            SettingsItem.Action(
                                                key = YOUTUBE_API_KEY,
                                                iconRes = R.drawable.ic_vpn_key_24dp,
                                                title = context.getString(R.string.youtube_api_key_title),
                                                summary = when {
                                                    snapshot.youtubeApiKeyConfigured ->
                                                        context.getString(R.string.youtube_api_key_summary_custom)
                                                    BuildConfig.YOUTUBE_API_KEY.isNotBlank() ->
                                                        context.getString(R.string.youtube_api_key_summary_builtin)
                                                    else ->
                                                        context.getString(R.string.youtube_api_key_summary_unset)
                                                }
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    )
                )
            )
        }

        // 9. Help & Updates
        val updateInstallState = snapshot.updateInstallState
        val isUpdateInProgress = updateInstallState is UpdateInstallState.Downloading ||
            updateInstallState is UpdateInstallState.Installing
        val updateSummary = when (updateInstallState) {
            is UpdateInstallState.Downloading -> {
                val percent = updateInstallState.progressPercent
                if (percent != null) {
                    context.getString(R.string.update_downloading_progress, percent)
                } else {
                    context.getString(R.string.downloading_update)
                }
            }
            is UpdateInstallState.Installing -> context.getString(R.string.update_settings_installing)
            is UpdateInstallState.ReadyToInstall -> context.getString(R.string.update_settings_ready_to_install)
            is UpdateInstallState.PermissionRequired -> context.getString(R.string.update_settings_permission_required)
            is UpdateInstallState.Failed -> context.getString(updateInstallState.reason.toMessageRes())
            is UpdateInstallState.Idle,
            is UpdateInstallState.Installed -> if (snapshot.isSearchingForUpdate) {
                context.getString(R.string.checking_please_wait)
            } else {
                context.getString(R.string.last_update_search_x, context.dateStr(snapshot.lastUpdateSearchMillis))
            }
        }
        val updateActionEnabled = !snapshot.isSearchingForUpdate || hasActiveUpdateDialogState(updateInstallState)
        val updateActionLoading = snapshot.isSearchingForUpdate || isUpdateInProgress
        add(
            SettingsCategorySpec(
                id = SettingsCategoryId.ABOUT,
                title = context.getString(R.string.help_header),
                iconRes = R.drawable.ic_info_24dp,
                sections = listOf(
                    SettingsSectionSpec(
                        id = "section_about",
                        title = context.getString(R.string.help_header),
                        items = buildList {
                            add(
                                SettingsItem.Action(
                                    key = KEY_BACKUP_AND_RESTORE,
                                    iconRes = R.drawable.ic_settings_backup_restore_24dp,
                                    title = context.getString(R.string.backup_restore_title),
                                    summary = context.getString(R.string.backup_restore_summary)
                                )
                            )
                            add(
                                SettingsItem.Action(
                                    key = KEY_APP_NOTICES,
                                    iconRes = R.drawable.ic_notifications_24dp,
                                    title = context.getString(R.string.app_notices_title),
                                    summary = if (snapshot.isCheckingAppNotices) {
                                        context.getString(R.string.app_notices_checking)
                                    } else {
                                        context.getString(R.string.app_notices_summary)
                                    },
                                    enabled = !snapshot.isCheckingAppNotices,
                                    isLoading = snapshot.isCheckingAppNotices
                                )
                            )
                            add(
                                SettingsItem.Action(
                                    key = KEY_WHATS_NEW,
                                    iconRes = R.drawable.ic_auto_awesome_24dp,
                                    title = context.getString(R.string.whats_new_title),
                                    summary = context.getString(
                                        R.string.whats_new_description,
                                        snapshot.versionDisplayName
                                    )
                                )
                            )
                            if (snapshot.showInAppUpdates) {
                                add(
                                    SettingsItem.Choice(
                                        key = NetworkFeature.UPDATE_SEARCH_MODE_KEY,
                                        iconRes = R.drawable.ic_update_24dp,
                                        title = context.getString(R.string.auto_update_title),
                                        dialogTitle = context.getString(R.string.auto_update_title),
                                        summary = selectedLabel(updateModeOptions, snapshot.updateSearchMode),
                                        selectedValue = snapshot.updateSearchMode,
                                        options = updateModeOptions
                                    )
                                )
                                add(
                                    SettingsItem.Action(
                                        key = KEY_SEARCH_FOR_UPDATE,
                                        iconRes = R.drawable.ic_download_24dp,
                                        title = context.getString(R.string.search_for_update_title),
                                        summary = updateSummary,
                                        enabled = updateActionEnabled,
                                        isLoading = updateActionLoading
                                    )
                                )
                            }
                            add(
                                SettingsItem.Switch(
                                    key = RERUN_ONBOARD_AFTER_UPDATE,
                                    iconRes = R.drawable.ic_restart_alt_24dp,
                                    title = context.getString(R.string.rerun_onboard_title),
                                    summary = context.getString(R.string.rerun_onboard_summary),
                                    checked = snapshot.rerunOnboardAfterUpdate
                                )
                            )
                            add(
                                SettingsItem.Action(
                                    key = KEY_ABOUT,
                                    iconRes = R.drawable.ic_verified_24dp,
                                    title = context.getString(R.string.about_title),
                                    summary = context.getString(R.string.about_summary, snapshot.versionDisplayName)
                                )
                            )
                        }
                    )
                )
            )
        )
    }
}

internal fun formatColorSummary(
    colorInt: Int,
    colorChoices: IntArray,
    colorNames: Array<String>
): String {
    val hex = String.format("%06X", 0xFFFFFF and colorInt)
    val index = colorChoices.indexOfFirst { it == colorInt }
    return if (index in colorNames.indices) {
        "${colorNames[index]} (#$hex)"
    } else {
        "#$hex"
    }
}

internal fun SettingsItem.matchesQuery(normalizedQuery: String): Boolean {
    if (normalizedQuery.isEmpty()) return true
    return when (this) {
        is SettingsItem.SectionHeader -> false
        is SettingsItem.ThemeSelector -> false
        is SettingsItem.ColorPicker ->
            title.lowercase().contains(normalizedQuery) || summary.lowercase().contains(normalizedQuery)
        is SettingsItem.Switch ->
            title.lowercase().contains(normalizedQuery) || summary.lowercase().contains(normalizedQuery)
        is SettingsItem.Slider ->
            title.lowercase().contains(normalizedQuery) || summary.lowercase().contains(normalizedQuery)
        is SettingsItem.TwoButton ->
            title.lowercase().contains(normalizedQuery) || summary.lowercase().contains(normalizedQuery)
        is SettingsItem.Choice ->
            title.lowercase().contains(normalizedQuery) || summary.lowercase().contains(normalizedQuery)
        is SettingsItem.Action ->
            title.lowercase().contains(normalizedQuery) || summary.lowercase().contains(normalizedQuery)
    }
}

/**
 * Counts how many individual preference items in [category] match [query].
 */
internal fun countCategoryMatches(category: SettingsCategorySpec, query: String): Int {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return 0
    val topCategoryMatches = category.title.lowercase().contains(q)
    var count = 0
    for (section in category.sections) {
        val sectionMatches = topCategoryMatches || section.title.lowercase().contains(q)
        for (item in section.items) {
            if (sectionMatches || item.matchesQuery(q)) {
                count++
            }
        }
    }
    return count
}

/**
 * Flattens a [SettingsCategorySpec] into visible [SettingsItem] rows matching [query].
 * When [unwrapPrimaryHeader] is true (two-pane detail view), the primary section's title is
 * omitted because the left category rail already displays it, while preserving any section
 * summary (e.g., Experimental warning) and all secondary sub-section headers (e.g., Lyrics Providers).
 */
internal fun filterCategoryItems(
    category: SettingsCategorySpec,
    query: String,
    unwrapPrimaryHeader: Boolean
): List<SettingsItem> {
    val q = query.trim().lowercase()
    val topCategoryMatches = q.isNotEmpty() && category.title.lowercase().contains(q)
    return buildList {
        for (section in category.sections) {
            val sectionMatches = q.isEmpty() || topCategoryMatches || section.title.lowercase().contains(q)
            val visibleItems = if (sectionMatches) {
                section.items
            } else {
                section.items.filter { it.matchesQuery(q) }
            }
            if (visibleItems.isEmpty()) continue

            if (unwrapPrimaryHeader && section.isPrimarySection) {
                if (!section.summary.isNullOrEmpty()) {
                    add(
                        SettingsItem.SectionHeader(
                            key = "header_${section.id}",
                            title = null,
                            summary = section.summary
                        )
                    )
                }
            } else {
                add(
                    SettingsItem.SectionHeader(
                        key = "header_${section.id}",
                        title = section.title,
                        summary = section.summary
                    )
                )
            }
            addAll(visibleItems)
        }
    }
}

/**
 * Builds the flattened single-pane list of all matching rows across all [categories], tagging each
 * row with its owning category ID so scroll position can be preserved across layout changes.
 */
internal fun buildSinglePaneItems(
    categories: List<SettingsCategorySpec>,
    query: String
): List<SettingsIndexedRow> {
    return buildList {
        for (category in categories) {
            val rows = filterCategoryItems(category, query, unwrapPrimaryHeader = false)
            for (row in rows) {
                add(SettingsIndexedRow(categoryId = category.id, item = row))
            }
        }
    }
}

/**
 * Resolves the active category ID in two-pane mode, automatically switching to the first matching
 * category when a search query yields zero matches in the currently selected category.
 */
internal fun resolveTwoPaneSelectedCategoryId(
    categories: List<SettingsCategorySpec>,
    currentSelectedId: String?,
    query: String
): String? {
    if (categories.isEmpty()) return null
    val fallbackId = categories.firstOrNull { it.id == currentSelectedId }?.id ?: categories.first().id
    val q = query.trim().lowercase()
    if (q.isEmpty()) return fallbackId

    val matchingIds = categories.filter { countCategoryMatches(it, q) > 0 }.map { it.id }
    return if (matchingIds.isNotEmpty() && fallbackId !in matchingIds) {
        matchingIds.first()
    } else {
        fallbackId
    }
}

/**
 * Computes two-pane left category rail and divider widths in pixels, aligning to a vertical
 * foldable hinge when separating or half-opened and falling back to a responsive 30% split.
 */
internal fun computeTwoPaneGeometry(
    containerWidthPx: Int,
    containerLeftInWindowPx: Int,
    isRtl: Boolean,
    minLeftPanePx: Int,
    maxFlatLeftPanePx: Int,
    minRightPanePx: Int,
    defaultDividerWidthPx: Int,
    verticalFoldLeftPx: Int? = null,
    verticalFoldRightPx: Int? = null
): TwoPaneGeometry {
    if (containerWidthPx <= 0) {
        return TwoPaneGeometry(minLeftPanePx, defaultDividerWidthPx)
    }

    if (verticalFoldLeftPx != null && verticalFoldRightPx != null) {
        val startPaneToFold = if (isRtl) {
            (containerLeftInWindowPx + containerWidthPx) - verticalFoldRightPx
        } else {
            verticalFoldLeftPx - containerLeftInWindowPx
        }
        val foldWidth = (verticalFoldRightPx - verticalFoldLeftPx).coerceAtLeast(defaultDividerWidthPx)
        val remainingEndPane = containerWidthPx - startPaneToFold - foldWidth
        if (startPaneToFold >= minLeftPanePx && remainingEndPane >= minRightPanePx) {
            return TwoPaneGeometry(
                leftPaneWidthPx = startPaneToFold,
                dividerWidthPx = foldWidth
            )
        }
    }

    val safeMax = minOf(maxFlatLeftPanePx, (containerWidthPx - minRightPanePx).coerceAtLeast(minLeftPanePx))
    val responsiveLeft = (containerWidthPx * 0.30f).toInt().coerceIn(minLeftPanePx, safeMax)
    return TwoPaneGeometry(
        leftPaneWidthPx = responsiveLeft,
        dividerWidthPx = defaultDividerWidthPx
    )
}

internal fun hasActiveUpdateDialogState(state: UpdateInstallState): Boolean = when (state) {
    is UpdateInstallState.Downloading,
    is UpdateInstallState.Installing,
    is UpdateInstallState.ReadyToInstall,
    is UpdateInstallState.PermissionRequired,
    is UpdateInstallState.Failed -> true
    is UpdateInstallState.Idle,
    is UpdateInstallState.Installed -> false
}

