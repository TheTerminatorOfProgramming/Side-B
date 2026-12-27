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

package com.ttop.audiodeck.util

import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.core.model.Cutoff
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.action.QueueClearingBehavior
import com.ttop.audiodeck.ui.screen.other.readCachedMiniPlayerPalette
import com.ttop.audiodeck.ui.screen.other.readLatestCachedMiniPlayerPalette
import com.ttop.audiodeck.ui.screen.other.writeCachedMiniPlayerPalette
import com.ttop.audiodeck.core.model.player.MetadataField
import com.ttop.audiodeck.core.model.shuffle.GroupShuffleMode
import com.ttop.audiodeck.core.model.theme.AppExperienceMode
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.core.model.theme.UiEffect
import com.ttop.audiodeck.extensions.files.getCanonicalPathSafe
import com.ttop.audiodeck.extensions.utilities.*
import com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation
import com.ttop.audiodeck.core.model.player.MusicVideoProvider
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTransition
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.extensions.isTablet
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File

/**
 * @author Christians M. A. (mardous)
 */
object Preferences : KoinComponent {
    private val preferences: SharedPreferences by inject()
    private val context: Context by inject()

    val defaultCategories = listOf(
        CategoryInfo(CategoryInfo.Category.Home, true),
        CategoryInfo(CategoryInfo.Category.Songs, true),
        CategoryInfo(CategoryInfo.Category.Artists, true),
        CategoryInfo(CategoryInfo.Category.Albums, true),
        CategoryInfo(CategoryInfo.Category.Playlists, true),
        CategoryInfo(CategoryInfo.Category.Genres, false),
        CategoryInfo(CategoryInfo.Category.Years, false),
        CategoryInfo(CategoryInfo.Category.Folders, false),
        CategoryInfo(CategoryInfo.Category.Search, true),
        CategoryInfo(CategoryInfo.Category.Settings, true)
    )

    fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) {
        preferences.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) {
        preferences.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun getSharedPrefs(): SharedPreferences = context.getSharedPreferences(context.packageName + "_preferences", MODE_PRIVATE)

    fun checkForKey(key: String): Boolean {
        return getSharedPrefs().contains(key)
    }

    var onboardShown: Boolean
        get() = preferences.getBoolean("onboard_shown", false)
        set(value) = preferences.edit { putBoolean("onboard_shown", value) }

    var requestedPermissions: Set<String>
        get() = preferences.getStringSet("requested_permissions", emptySet()).orEmpty()
        set(value) = preferences.edit { putStringSet("requested_permissions", value) }

    var generalTheme: String
        get() = preferences.requireString(GENERAL_THEME, GeneralTheme.MD3)
        set(value) = preferences.edit { putString(GENERAL_THEME, value) }

    var experienceMode: AppExperienceMode
        get() = AppExperienceMode.fromPrefValue(preferences.getString(EXPERIENCE_MODE, null))
        set(value) = preferences.edit { putString(EXPERIENCE_MODE, value.prefValue) }

    val isLimitedExperience: Boolean
        get() = experienceMode.isLimited

    var libraryCategories: List<CategoryInfo>
        get() = normalizeLibraryCategories(
            preferences.nullString(LIBRARY_CATEGORIES).deserialize(defaultCategories)
        )
        set(categories) = preferences.edit { putString(LIBRARY_CATEGORIES, categories.serialize()) }

    var isHomeScreenEnabled: Boolean
        get() = libraryCategories.firstOrNull { it.category == CategoryInfo.Category.Home }?.visible == true
        set(enabled) {
            val updated = toggleHomeCategory(libraryCategories, enabled)
            libraryCategories = updated
            if (!enabled && startupPage.equals(CategoryInfo.Category.Home.name, ignoreCase = true)) {
                startupPage = updated.firstOrNull { it.visible }?.category?.name
                    ?: CategoryInfo.Category.Songs.name
            }
        }

    internal fun normalizeLibraryCategories(saved: List<CategoryInfo>): List<CategoryInfo> {
        val existingCategories = saved.mapTo(HashSet(saved.size)) { it.category }
        val missing = CategoryInfo.Category.entries.filter { it !in existingCategories }
        if (missing.isEmpty()) return saved

        val result = saved.toMutableList()
        var visibleCount = result.count { it.visible }
        for (category in missing) {
            val defaultVisible = defaultCategories.firstOrNull { it.category == category }?.visible ?: false
            val canShow = defaultVisible && visibleCount < CategoryInfo.MAX_VISIBLE_CATEGORIES
            val info = CategoryInfo(category, canShow)
            if (canShow) visibleCount++
            if (category == CategoryInfo.Category.Home) {
                result.add(0, info)
            } else {
                result.add(info)
            }
        }
        return result
    }

    internal fun enableCategory(
        current: List<CategoryInfo>,
        target: CategoryInfo.Category
    ): List<CategoryInfo> {
        val normalized = normalizeLibraryCategories(current)
            .map { CategoryInfo(it.category, it.visible) }
            .toMutableList()
        val targetIndex = normalized.indexOfFirst { it.category == target }
        if (targetIndex == -1 || normalized[targetIndex].visible) return normalized

        normalized[targetIndex] = CategoryInfo(target, true)
        var visibleCount = normalized.count { it.visible }
        if (visibleCount > CategoryInfo.MAX_VISIBLE_CATEGORIES) {
            val trimPriority = listOf(
                CategoryInfo.Category.Folders,
                CategoryInfo.Category.Years,
                CategoryInfo.Category.Genres,
                CategoryInfo.Category.Search,
                CategoryInfo.Category.Playlists,
                CategoryInfo.Category.Albums,
                CategoryInfo.Category.Artists,
                CategoryInfo.Category.Songs,
                CategoryInfo.Category.Home
            )
            for (candidate in trimPriority) {
                if (visibleCount <= CategoryInfo.MAX_VISIBLE_CATEGORIES) break
                if (candidate == target) continue
                val idx = normalized.indexOfFirst { it.category == candidate && it.visible }
                if (idx != -1) {
                    normalized[idx] = CategoryInfo(candidate, false)
                    visibleCount--
                }
            }
        }
        return normalized
    }

    fun ensureCategoryVisible(target: CategoryInfo.Category) {
        val current = libraryCategories
        val updated = enableCategory(current, target)
        val changed = current.size != updated.size ||
            current.indices.any { i ->
                current[i].category != updated[i].category || current[i].visible != updated[i].visible
            }
        if (changed) {
            libraryCategories = updated
        }
    }

    internal fun toggleHomeCategory(
        current: List<CategoryInfo>,
        enabled: Boolean
    ): List<CategoryInfo> {
        if (enabled) {
            return enableCategory(current, CategoryInfo.Category.Home)
        }
        val normalized = normalizeLibraryCategories(current)
            .map { CategoryInfo(it.category, it.visible) }
            .toMutableList()
        val homeIndex = normalized.indexOfFirst { it.category == CategoryInfo.Category.Home }
        if (homeIndex == -1) return normalized

        normalized[homeIndex] = CategoryInfo(CategoryInfo.Category.Home, false)
        if (normalized.count { it.visible } < 2) {
            val songsIdx = normalized.indexOfFirst { it.category == CategoryInfo.Category.Songs }
            if (songsIdx != -1) {
                normalized[songsIdx] = CategoryInfo(CategoryInfo.Category.Songs, true)
            }
        }
        return normalized
    }

    var startupPage: String
        get() = preferences.getString(STARTUP_PAGE, "").orEmpty()
        set(value) {
            preferences.edit { putString(STARTUP_PAGE, value) }
            CategoryInfo.Category.entries
                .firstOrNull { it.name.equals(value, ignoreCase = true) }
                ?.let { ensureCategoryVisible(it) }
        }

    var lockedPlaylists: Boolean
        get() = preferences.getBoolean(LOCKED_PLAYLISTS, false)
        set(value) = preferences.edit { putBoolean(LOCKED_PLAYLISTS, value) }

    var horizontalArtistAlbums: Boolean
        get() = preferences.getBoolean(HORIZONTAL_ARTIST_ALBUMS, true)
        set(value) = preferences.edit { putBoolean(HORIZONTAL_ARTIST_ALBUMS, value) }

    var compactAlbumSongView: Boolean
        get() = preferences.getBoolean(COMPACT_ALBUM_SONG_VIEW, false)
        set(value) = preferences.edit { putBoolean(COMPACT_ALBUM_SONG_VIEW, value) }

    var compactArtistSongView: Boolean
        get() = preferences.getBoolean(COMPACT_ARTIST_SONG_VIEW, false)
        set(value) = preferences.edit { putBoolean(COMPACT_ARTIST_SONG_VIEW, value) }

    var nowPlayingScreen: NowPlayingScreen
        get() {
            val stored = if (unifiedNps) {
                preferences.enumValue(NOW_PLAYING_SCREEN, NowPlayingScreen.Card)
            } else if (isTablet()) {
                preferences.enumValue(NOW_PLAYING_SCREEN_FOLDABLE, NowPlayingScreen.Card)
            } else {
                preferences.enumValue(NOW_PLAYING_SCREEN, NowPlayingScreen.Card)
            }
            return experienceMode.resolveNowPlayingScreen(stored)
        }
        set(value) {
            val effective = experienceMode.resolveNowPlayingScreen(value)
            if (unifiedNps) {
                preferences.edit { putString(NOW_PLAYING_SCREEN, effective.name) }
            } else {
                if (isTablet()) {
                    preferences.edit { putString(NOW_PLAYING_SCREEN_FOLDABLE, effective.name) }
                } else {
                    preferences.edit { putString(NOW_PLAYING_SCREEN, effective.name) }
                }
            }
        }

    var showLyricsOnCover: Boolean
        get() = alwaysShowLyrics || preferences.getBoolean(LYRICS_ON_COVER, false)
        set(value) {
            if (!alwaysShowLyrics) {
                preferences.edit { putBoolean(LYRICS_ON_COVER, value) }
            }
        }

    var alwaysSkipToFirstVocal: Boolean
        get() = !isLimitedExperience && preferences.getBoolean(ALWAYS_SKIP_TO_FIRST_VOCAL, false)
        set(value) = preferences.edit { putBoolean(ALWAYS_SKIP_TO_FIRST_VOCAL, value) }

    var showSyncedLyricsDelayControls: Boolean
        get() = preferences.getBoolean(SHOW_SYNCED_LYRICS_DELAY_CONTROLS, false)
        set(value) = preferences.edit { putBoolean(SHOW_SYNCED_LYRICS_DELAY_CONTROLS, value) }

    var globalLyricsDelay: Long
        get() = preferences.getLong(GLOBAL_LYRICS_DELAY, 0L)
        set(value) = preferences.edit { putLong(GLOBAL_LYRICS_DELAY, value) }

    var useGlobalLyricsDelay: Boolean
        get() = preferences.getBoolean(USE_GLOBAL_LYRICS_DELAY, false)
        set(value) = preferences.edit { putBoolean(USE_GLOBAL_LYRICS_DELAY, value) }

    var enableCrossfade: Boolean
        get() = preferences.getBoolean(ENABLE_CROSSFADE, false)
        set(value) = preferences.edit { putBoolean(ENABLE_CROSSFADE, value) }

    var crossfadeDuration: Long
        get() {
            val intVal = preferences.getInt(CROSSFADE_DURATION, -1)
            if (intVal != -1) return intVal * 1000L
            val strVal = preferences.getString(CROSSFADE_DURATION, "5")
            val num = strVal?.toLongOrNull() ?: 5L
            return if (num > 10) num else num * 1000L
        }
        set(value) = preferences.edit { putInt(CROSSFADE_DURATION, (value / 1000L).toInt()) }

    var enablePauseFade: Boolean
        get() = preferences.getBoolean(ENABLE_PAUSE_FADE, BuildConfig.ENABLE_PAUSE_FADE)
        set(value) = preferences.edit { putBoolean(ENABLE_PAUSE_FADE, value) }

    var folderPlaylistMappings: Map<String, Long>
        get() = preferences.getString("folder_playlist_mappings", null)?.let { json ->
            try {
                org.json.JSONObject(json).let { obj ->
                    obj.keys().asSequence().associateWith { obj.getLong(it) }
                }
            } catch (_: Exception) { emptyMap() }
        } ?: emptyMap()
        set(value) {
            val obj = org.json.JSONObject()
            value.forEach { (k, v) -> obj.put(k, v) }
            preferences.edit { putString("folder_playlist_mappings", obj.toString()) }
        }

    var dashboardKeepAwake: Boolean
        get() = preferences.getBoolean(DASHBOARD_KEEP_AWAKE, true)
        set(value) = preferences.edit { putBoolean(DASHBOARD_KEEP_AWAKE, value) }

    var dashboardMode: String
        get() = preferences.getString(DASHBOARD_MODE, "car") ?: "car"
        set(value) = preferences.edit { putString(DASHBOARD_MODE, value) }

    var dashboardDeskNightDim: Boolean
        get() = preferences.getBoolean(DASHBOARD_DESK_NIGHT_DIM, false)
        set(value) = preferences.edit { putBoolean(DASHBOARD_DESK_NIGHT_DIM, value) }

    var dashboardDeskShowLyrics: Boolean
        get() = preferences.getBoolean(DASHBOARD_DESK_SHOW_LYRICS, false)
        set(value) = preferences.edit { putBoolean(DASHBOARD_DESK_SHOW_LYRICS, value) }

    var autoLaunchCarMode: Boolean
        get() = !isLimitedExperience && preferences.getBoolean(AUTO_LAUNCH_CAR_MODE, false)
        set(value) = preferences.edit { putBoolean(AUTO_LAUNCH_CAR_MODE, value) }

    var autoLaunchCarBtDevice: String
        get() = preferences.getString(AUTO_LAUNCH_CAR_BT_DEVICE, "").orEmpty()
        set(value) = preferences.edit { putString(AUTO_LAUNCH_CAR_BT_DEVICE, value) }

    var autoLaunchDeskMode: Boolean
        get() = !isLimitedExperience && preferences.getBoolean(AUTO_LAUNCH_DESK_MODE, false)
        set(value) = preferences.edit { putBoolean(AUTO_LAUNCH_DESK_MODE, value) }

    var showSideQueue: Boolean
        get() = preferences.getBoolean(SHOW_SIDE_QUEUE, true)
        set(value) = preferences.edit { putBoolean(SHOW_SIDE_QUEUE, value) }

    var alwaysShowQueueLargeScreen: Boolean
        get() = preferences.getBoolean(ALWAYS_SHOW_QUEUE_LARGE_SCREEN, false)
        set(value) = preferences.edit { putBoolean(ALWAYS_SHOW_QUEUE_LARGE_SCREEN, value) }

    var playOnQueueSelection: Boolean
        get() = preferences.getBoolean(PLAY_ON_QUEUE_SELECTION, false)
        set(value) = preferences.edit { putBoolean(PLAY_ON_QUEUE_SELECTION, value) }

    var queueHeaderAtBottom: Boolean
        get() = preferences.getBoolean(QUEUE_HEADER_AT_BOTTOM, false)
        set(value) = preferences.edit { putBoolean(QUEUE_HEADER_AT_BOTTOM, value) }

    var sideQueuePosition: SideQueuePosition
        get() {
            return preferences.nullString(SIDE_QUEUE_POSITION)?.toEnum<SideQueuePosition>()
                ?: if (preferences.getBoolean(SIDE_QUEUE_ON_LEFT, false)) {
                    SideQueuePosition.Left
                } else {
                    SideQueuePosition.Right
                }
        }
        set(value) = preferences.edit {
            putString(SIDE_QUEUE_POSITION, value.name)
            putBoolean(SIDE_QUEUE_ON_LEFT, value == SideQueuePosition.Left)
        }

    var rotationLock: String?
        get() = preferences.getString(ROTATION_LOCK, "unspecified")
        set(value) = preferences.edit { putString(ROTATION_LOCK, value) }

    var youtubeApiKey: String
        get() = preferences.getString(YOUTUBE_API_KEY, "").orEmpty()
        set(value) = preferences.edit { putString(YOUTUBE_API_KEY, value.trim()) }

    var enableMusicVideo: Boolean
        get() = enableExperimentalSettings && preferences.getBoolean(ENABLE_MUSIC_VIDEO, false)
        set(value) = preferences.edit { putBoolean(ENABLE_MUSIC_VIDEO, value) }

    var showMusicVideo: Boolean
        get() = enableMusicVideo && preferences.getBoolean(SHOW_MUSIC_VIDEO, false)
        set(value) = preferences.edit { putBoolean(SHOW_MUSIC_VIDEO, value) }

    val useLocalMusicVideos: Boolean
        get() = enableMusicVideo && musicVideoProvider.usesLocalVideos

    val localMusicVideosOnly: Boolean
        get() = enableMusicVideo && musicVideoProvider.isLocalOnly

    var musicVideoProvider: MusicVideoProvider
        get() {
            val defaultProvider = MusicVideoProvider.defaultForBuild(BuildConfig.ENABLE_INNERTUBE)
            val stored = MusicVideoProvider.fromPrefValue(
                preferences.getString(MUSIC_VIDEO_PROVIDER, null),
                default = defaultProvider
            )
            // Migrate legacy separate local-video switches if present
            val resolved = if (preferences.getBoolean(USE_LOCAL_MUSIC_VIDEOS, false)) {
                when {
                    preferences.getBoolean(LOCAL_MUSIC_VIDEOS_ONLY, false) ->
                        MusicVideoProvider.LocalOnly
                    stored.usesLocalVideos ->
                        stored
                    stored.usesInnerTube ->
                        MusicVideoProvider.LocalOrInnerTube
                    else ->
                        MusicVideoProvider.LocalOrOfficial
                }
            } else {
                stored
            }
            return resolved.coerceForBuild(BuildConfig.ENABLE_INNERTUBE)
        }
        set(value) {
            val effective = value.coerceForBuild(BuildConfig.ENABLE_INNERTUBE)
            preferences.edit {
                putString(MUSIC_VIDEO_PROVIDER, effective.prefValue)
                remove(USE_LOCAL_MUSIC_VIDEOS)
                remove(LOCAL_MUSIC_VIDEOS_ONLY)
            }
        }

    var localMusicVideoLocation: LocalMusicVideoLocation
        get() = LocalMusicVideoLocation.fromPrefValue(
            preferences.getString(LOCAL_MUSIC_VIDEO_LOCATION, null)
        )
        set(value) = preferences.edit {
            putString(LOCAL_MUSIC_VIDEO_LOCATION, value.prefValue)
        }

    var localMusicVideoFolderUri: String
        get() = preferences.getString(LOCAL_MUSIC_VIDEO_FOLDER_URI, "").orEmpty()
        set(value) = preferences.edit {
            putString(LOCAL_MUSIC_VIDEO_FOLDER_URI, value)
        }

    fun getNowPlayingColorSchemeKey(nps: NowPlayingScreen): String {
        val baseKey = "player_${nps.name.lowercase()}_color_scheme"
        return if (!unifiedNps && isTablet()) {
            "${baseKey}_foldable"
        } else {
            baseKey
        }
    }

    fun getNowPlayingColorSchemeMode(nps: NowPlayingScreen): PlayerColorSchemeMode {
        val defaultScheme = nps.defaultColorScheme
        val schemeName = preferences.nullString(getNowPlayingColorSchemeKey(nps))
            ?: defaultScheme.name
        val stored = if (nps.supportedColorSchemes.any { it.name == schemeName }) {
            schemeName.toEnum<PlayerColorSchemeMode>() ?: defaultScheme
        } else {
            defaultScheme
        }
        return experienceMode.resolvePlayerColorScheme(stored)
    }

    fun setNowPlayingColorSchemeMode(nps: NowPlayingScreen, schemeMode: PlayerColorSchemeMode) {
        val effective = experienceMode.resolvePlayerColorScheme(schemeMode)
        val schemeName = effective.name
        if (nps.supportedColorSchemes.any { it.name == schemeName }) {
            preferences.edit {
                putString(getNowPlayingColorSchemeKey(nps), schemeName)
            }
        }
    }

    fun getNowPlayingTransitionKey(nps: NowPlayingScreen): String {
        val baseKey = "player_${nps.name.lowercase()}_transition"
        return if (!unifiedNps && isTablet()) {
            "${baseKey}_foldable"
        } else {
            baseKey
        }
    }

    fun getNowPlayingTransition(nps: NowPlayingScreen): PlayerTransition {
        val defaultTransition = nps.defaultTransition
        val transitionName = preferences.nullString(getNowPlayingTransitionKey(nps))
            ?: defaultTransition.name
        if (nps.supportedTransitions.any { it.name == transitionName }) {
            return transitionName.toEnum<PlayerTransition>() ?: defaultTransition
        }
        return defaultTransition
    }

    fun setNowPlayingTransition(nps: NowPlayingScreen, transition: PlayerTransition) {
        if (nps.supportedTransitions.contains(transition)) {
            preferences.edit {
                putString(getNowPlayingTransitionKey(nps), transition.name)
            }
        }
    }

    val enableScrollingText: Boolean
        get() = preferences.getBoolean(ENABLE_SCROLLING_TEXT, false)

    val displayExtraInfo: Boolean
        get() = !isLimitedExperience && preferences.getBoolean(DISPLAY_EXTRA_INFO, BuildConfig.DEFAULT_DISPLAY_EXTRA_INFO)

    var nowPlayingExtraInfoList: List<MetadataField>
        get() = preferences.nullString(EXTRA_INFO).deserialize(getDefaultNowPlayingInfo())
        set(value) = preferences.edit { putString(EXTRA_INFO, value.serialize()) }

    fun getExtraInfoContent(key: String, defaultContent: List<MetadataField>) =
        preferences.nullString(key).deserialize(defaultContent)

    fun getDefaultNowPlayingInfo(): List<MetadataField> =
        MetadataField.Content.entries.map { content ->
            MetadataField(
                content,
                content == MetadataField.Content.Extension ||
                        content == MetadataField.Content.Bitrate
            )
        }

    val playAllSongsWhenSearching: Boolean
        get() = preferences.getBoolean(PLAY_ALL_SONGS_WHEN_SEARCHING, false)

    val playOnHeadsetPlug: Boolean
        get() = preferences.getBoolean(PLAY_ON_HEADSET_PLUG, false)

    val playOnBluetoothConnect: Boolean
        get() = preferences.getBoolean(PLAY_ON_BLUETOOTH_CONNECT, false)

    val pauseOnZeroVolume: Boolean
        get() = preferences.getBoolean(PAUSE_ON_ZERO_VOLUME, true)

    val preferredBluetoothDevice: String
        get() = preferences.getString(PREFERRED_BLUETOOTH_DEVICE, "").orEmpty()

    val albumShuffleMode: GroupShuffleMode
        get() = getGroupShuffleMode(ALBUM_SHUFFLE_MODE, SelectedShuffleMode.SHUFFLE_ALBUMS)

    val artistShuffleMode: GroupShuffleMode
        get() = getGroupShuffleMode(ARTIST_SHUFFLE_MODE, SelectedShuffleMode.SHUFFLE_ALL)

    private fun getGroupShuffleMode(key: String, default: String) =
        when(preferences.requireString(key, default)) {
            SelectedShuffleMode.SHUFFLE_ARTISTS,
            SelectedShuffleMode.SHUFFLE_ALBUMS -> GroupShuffleMode.ByGroup
            SelectedShuffleMode.SHUFFLE_SONGS -> GroupShuffleMode.BySong
            else -> GroupShuffleMode.FullRandom
        }

    var onlyAlbumArtists: Boolean
        get() = preferences.getBoolean(ONLY_ALBUM_ARTISTS, true)
        set(value) = preferences.edit { putBoolean(ONLY_ALBUM_ARTISTS, value) }

    var splitMultiArtists: Boolean
        get() = preferences.getBoolean(SPLIT_MULTI_ARTISTS, true)
        set(value) = preferences.edit { putBoolean(SPLIT_MULTI_ARTISTS, value) }

    var artistSeparators: Set<String>
        get() = preferences.getStringSet(ARTIST_SEPARATORS, DEFAULT_ARTIST_SEPARATORS)
            ?: DEFAULT_ARTIST_SEPARATORS
        set(value) = preferences.edit { putStringSet(ARTIST_SEPARATORS, value) }

    var artistSplitWhitelist: Set<String>
        get() = preferences.getStringSet(ARTIST_SPLIT_WHITELIST, emptySet()).orEmpty()
        set(value) = preferences.edit { putStringSet(ARTIST_SPLIT_WHITELIST, value) }

    var recentSearches: List<String>
        get() {
            val raw = preferences.getString(RECENT_SEARCHES, null) ?: return emptyList()
            return try {
                val arr = org.json.JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        set(value) {
            val arr = org.json.JSONArray()
            value.map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .take(MAX_RECENT_SEARCHES)
                .forEach { arr.put(it) }
            preferences.edit { putString(RECENT_SEARCHES, arr.toString()) }
        }

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        val updated = buildList {
            add(trimmed)
            addAll(recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) })
        }
        recentSearches = updated
    }

    fun removeRecentSearch(query: String) {
        recentSearches = recentSearches.filterNot { it.equals(query, ignoreCase = true) }
    }

    fun clearRecentSearches() {
        recentSearches = emptyList()
    }


    fun getLastAddedCutoff(context: Context): Cutoff =
        getCutoff(context, true)

    fun getHistoryCutoff(context: Context): Cutoff =
        getCutoff(context)

    private fun getCutoff(
        context: Context,
        asSeconds: Boolean = false
    ): Cutoff {
        val cutoff = PlaylistCutoff.THIS_MONTH
        val description = context.getString(R.string.this_month)
        val interval = calendarSingleton.getCutoffTimeMillis(cutoff).let { cutoffTimeMillis ->
            if (asSeconds) cutoffTimeMillis / 1000 else cutoffTimeMillis
        }
        return Cutoff(description, interval)
    }

    var ignoreSingles: Boolean
        get() = preferences.getBoolean(IGNORE_SINGLES, false)
        set(value) = preferences.edit { putBoolean(IGNORE_SINGLES, value) }

    var showAlbumDuration: Boolean
        get() = preferences.getBoolean(SHOW_TOTAL_DURATION, false)
        set(value) = preferences.edit { putBoolean(SHOW_TOTAL_DURATION, value) }

    val minimumSongCountForAlbum: Int
        get() = preferences.getInt(ALBUM_MINIMUM_SONGS, 1)

    var hierarchyFolderView: Boolean
        get() = preferences.getBoolean(HIERARCHY_FOLDER_VIEW, false)
        set(value) = preferences.edit { putBoolean(HIERARCHY_FOLDER_VIEW, value) }

    var startDirectory: File
        get() = File(preferences.requireString(START_DIRECTORY, FileUtil.getDefaultStartDirectory().path))
        set(file) = preferences.edit { putString(START_DIRECTORY, file.getCanonicalPathSafe()) }

    var initializedWhitelist: Boolean
        get() = preferences.getBoolean(INITIALIZED_WHITELIST, false)
        set(value) = preferences.edit { putBoolean(INITIALIZED_WHITELIST, value) }

    var voiceSearchAsDefault: Boolean
        get() = preferences.getBoolean(VOICE_SEARCH_DEFAULT, false)
        set(value) = preferences.edit { putBoolean(VOICE_SEARCH_DEFAULT, value) }

    var useCompactSearchLayout: Boolean
        get() = preferences.getBoolean(COMPACT_SEARCH_LAYOUT, false)
        set(value) = preferences.edit { putBoolean(COMPACT_SEARCH_LAYOUT, value) }

    var hideSearchBar: Boolean
        get() = preferences.getBoolean(HIDE_SEARCH_BAR, false)
        set(value) = preferences.edit { putBoolean(HIDE_SEARCH_BAR, value) }

    var miniPlayerAlbumColors: Boolean
        get() = !isLimitedExperience && preferences.getBoolean(MINI_PLAYER_ALBUM_COLORS, false)
        set(value) = preferences.edit { putBoolean(MINI_PLAYER_ALBUM_COLORS, value) }

    fun getCachedMiniPlayerPalette(songId: Long): PaletteColor? =
        readCachedMiniPlayerPalette(preferences, songId)

    val lastCachedPalette: PaletteColor?
        get() = readLatestCachedMiniPlayerPalette(preferences)

    fun saveCachedMiniPlayerPalette(songId: Long, palette: PaletteColor?) {
        writeCachedMiniPlayerPalette(preferences, songId, palette)
    }

    var enableExperimentalSettings: Boolean
        get() = !isLimitedExperience && preferences.getBoolean(ENABLE_EXPERIMENTAL, false)
        set(value) = preferences.edit { putBoolean(ENABLE_EXPERIMENTAL, value) }

    var enableSongTrivia: Boolean
        get() = !isLimitedExperience && preferences.getBoolean(ENABLE_SONG_TRIVIA, false)
        set(value) = preferences.edit { putBoolean(ENABLE_SONG_TRIVIA, value) }

    var showTriviaButton: Boolean
        get() = enableSongTrivia && preferences.getBoolean(SHOW_TRIVIA_BUTTON, true)
        set(value) = preferences.edit { putBoolean(SHOW_TRIVIA_BUTTON, value) }

    var uiEffect: UiEffect
        get() = if (enableExperimentalSettings) {
            UiEffect.fromPrefValue(preferences.getString(UI_EFFECT, UiEffect.None.prefValue))
        } else {
            UiEffect.None
        }
        set(value) = preferences.edit { putString(UI_EFFECT, value.prefValue) }

    var panelState: Int
        get() = preferences.getInt(PANEL_STATE, STATE_COLLAPSED)
        set(value) = preferences.edit { putInt(PANEL_STATE, value) }

    val isCustomFont: Boolean
        get() = !isLimitedExperience && preferences.getBoolean(USE_CUSTOM_FONT, false)

    var ignoreArticlesWhenSorting: Boolean
        get() = preferences.getBoolean(IGNORE_ARTICLES_WHEN_SORTING, false)
        set(value) = preferences.edit { putBoolean(IGNORE_ARTICLES_WHEN_SORTING, value) }

    var isFromPlayer: Boolean
        get() = preferences.getBoolean(IS_FROM_PLAYER, false)
        set(value) = preferences.edit { putBoolean(IS_FROM_PLAYER, value) }

    var bottomSheetCornerRadius: Int
        get() = if (isTablet()) {
            preferences.getInt(BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE, 0)
        } else {
            preferences.getInt(BOTTOM_SHEET_CORNER_RADIUS, 0)
        }
        set(value) {
            val clamped = value.coerceIn(0, 30)
            preferences.edit {
                if (isTablet()) {
                    putInt(BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE, clamped)
                } else {
                    putInt(BOTTOM_SHEET_CORNER_RADIUS, clamped)
                }
            }
        }

    var lastUpdateSearch: Long
        get() = preferences.getLong(LAST_UPDATE_SEARCH, -1)
        set(value) = preferences.edit { putLong(LAST_UPDATE_SEARCH, value) }

    var lastAppNoticeCheck: Long
        get() = preferences.getLong(LAST_APP_NOTICE_CHECK, -1L)
        set(value) = preferences.edit { putLong(LAST_APP_NOTICE_CHECK, value) }

    var dismissedAppNotices: Set<String>
        get() = preferences.getStringSet(DISMISSED_APP_NOTICES, emptySet())?.toSet().orEmpty()
        set(value) = preferences.edit { putStringSet(DISMISSED_APP_NOTICES, value.toSet()) }

    fun markAppNoticesDismissed(keys: Collection<String>) {
        if (keys.isEmpty()) return
        val updated = LinkedHashSet(dismissedAppNotices)
        updated.addAll(keys)
        val trimmed = if (updated.size > 100) {
            updated.toList().takeLast(100).toSet()
        } else {
            updated
        }
        dismissedAppNotices = trimmed
    }

    var cachedTelegramLinksJson: String
        get() = preferences.getString(CACHED_TELEGRAM_LINKS_JSON, "").orEmpty()
        set(value) = preferences.edit { putString(CACHED_TELEGRAM_LINKS_JSON, value) }

    var externalEqualizerPackage: String
        get() = preferences.getString(EXTERNAL_EQUALIZER_PACKAGE, "").orEmpty()
        set(value) = preferences.edit { putString(EXTERNAL_EQUALIZER_PACKAGE, value.trim()) }

    var navRailExpanded: Boolean
        get() = preferences.getBoolean(NAV_RAIL_EXPANDED, false)
        set(value) = preferences.edit { putBoolean(NAV_RAIL_EXPANDED, value) }

    var lastAppVersionMajor: Int
        get() = preferences.getInt(LAST_UPDATE_VERSION_MAJOR, -1)
        set(value) = preferences.edit { putInt(LAST_UPDATE_VERSION_MAJOR, value) }

    var lastAppVersionMinor: Int
        get() = preferences.getInt(LAST_UPDATE_VERSION_MINOR, -1)
        set(value) = preferences.edit { putInt(LAST_UPDATE_VERSION_MINOR, value) }

    var lastAppVersionPatch: Int
        get() = preferences.getInt(LAST_UPDATE_VERSION_PATCH, -1)
        set(value) = preferences.edit { putInt(LAST_UPDATE_VERSION_PATCH, value) }

    var rerunOnboard: Boolean
        get() = preferences.getBoolean(RERUN_ONBOARD_AFTER_UPDATE, true)
        set(value) = preferences.edit { putBoolean(RERUN_ONBOARD_AFTER_UPDATE, value) }

    var useAppBrowser: Boolean
        get() = preferences.getBoolean(USE_APP_BROWSER, true)
        set(value) = preferences.edit { putBoolean(USE_APP_BROWSER, value) }

    var unifiedNps: Boolean
        get() = preferences.getBoolean(UNIFIED_NPS, false)
        set(value) = preferences.edit { putBoolean(UNIFIED_NPS, value) }

    var openPlayerOnLaunch: Boolean
        get() = preferences.getBoolean(OPEN_PLAYER_ON_LAUNCH, false)
        set(value) = preferences.edit { putBoolean(OPEN_PLAYER_ON_LAUNCH, value) }

    var bottomButtonsOnTop: Boolean
        get() = preferences.getBoolean(BOTTOM_BUTTONS_ON_TOP, false)
        set(value) = preferences.edit { putBoolean(BOTTOM_BUTTONS_ON_TOP, value) }

    var hideNavLabels: Boolean
        get() = preferences.getBoolean(HIDE_NAV_LABELS, false)
        set(value) = preferences.edit { putBoolean(HIDE_NAV_LABELS, value) }

    var discogsApiEnabled: Boolean
        get() = preferences.getBoolean(DISCOGS_API_ENABLED, false)
        set(value) = preferences.edit { putBoolean(DISCOGS_API_ENABLED, value) }

    var discogsApiKey: String
        get() = preferences.getString(DISCOGS_API_KEY, "").orEmpty()
        set(value) = preferences.edit { putString(DISCOGS_API_KEY, value.trim()) }

    var customColorPrimary: Int
        get() = preferences.getInt(CUSTOM_PRIMARY, "#DC143C".toColorInt())
        set(value) = preferences.edit { putInt(CUSTOM_PRIMARY, value) }

    var customColorSurface: Int
        get() = preferences.getInt(CUSTOM_SURFACE, "#FFD700".toColorInt())
        set(value) = preferences.edit { putInt(CUSTOM_SURFACE, value) }

    val isMp3IndexSeeking: Boolean
        get() = preferences.getBoolean(MP3_INDEX_SEEKING, false)

    var customColorHighlight: Int
        get() = preferences.getInt(CUSTOM_HIGHLIGHT, "#01796F".toColorInt())
        set(value) = preferences.edit { putInt(CUSTOM_HIGHLIGHT, value) }

    var clearQueueAction: QueueClearingBehavior
        get() = preferences.enumValueByOrdinal(ON_CLEAR_QUEUE_ACTION, QueueClearingBehavior.RemoveAllSongs)
        set(value) = preferences.edit { putInt(ON_CLEAR_QUEUE_ACTION, value.ordinal) }

    var alwaysShowLyrics: Boolean
        get() = preferences.getBoolean(ALWAYS_SHOW_LYRICS, false)
        set(value) = preferences.edit { putBoolean(ALWAYS_SHOW_LYRICS, value) }

    var lyricsGestureDoubleTap: Boolean
        get() = preferences.getBoolean(LYRICS_GESTURE_DOUBLE_TAP, false)
        set(value) = preferences.edit { putBoolean(LYRICS_GESTURE_DOUBLE_TAP, value) }

    var lyricsOverAlbumArt: Boolean
        get() = preferences.getBoolean(LYRICS_OVER_ALBUM_ART, false)
        set(value) = preferences.edit { putBoolean(LYRICS_OVER_ALBUM_ART, value) }

    var lyricsPinchToZoom: Boolean
        get() = preferences.getBoolean(LYRICS_PINCH_TO_ZOOM, false)
        set(value) = preferences.edit { putBoolean(LYRICS_PINCH_TO_ZOOM, value) }

    var roundAlbumCover: Boolean
        get() = preferences.getBoolean(ROUND_ALBUM_COVER, true)
        set(value) = preferences.edit { putBoolean(ROUND_ALBUM_COVER, value) }

    fun SharedPreferences.nullString(key: String): String? = getString(key, null)

    fun SharedPreferences.requireString(key: String, defaultValue: String): String =
        requireNotNull(getString(key, defaultValue))

    inline fun <reified T : Enum<T>> SharedPreferences.enumValue(key: String, defaultValue: T): T =
        nullString(key)?.toEnum<T>() ?: defaultValue

    inline fun <reified T : Enum<T>> SharedPreferences.enumValueByOrdinal(key: String, defaultValue: T): T =
        getInt(key, defaultValue.ordinal).toEnum<T>() ?: defaultValue
}

interface GeneralTheme {
    companion object {
        const val AUTO = "auto"
        const val MD3 = "md3"
        const val CUSTOM = "custom"
        const val ALBUM_ART = "album_art"
        const val UNUSED = "unused" //USED TO TRICK THE PLAYER THEME. DO NOT USE OTHERWISE
    }
}

interface SelectedShuffleMode {
    companion object {
        const val SHUFFLE_ARTISTS = "shuffle_artists"
        const val SHUFFLE_ALBUMS = "shuffle_albums"
        const val SHUFFLE_SONGS = "shuffle_songs"
        const val SHUFFLE_ALL = "shuffle_all"
    }
}


interface PlaylistCutoff {
    companion object {
        const val TODAY = "today"
        const val YESTERDAY = "yesterday"
        const val THIS_WEEK = "this_week"
        const val THIS_MONTH = "this_month"
        const val PAST_THREE_MONTHS = "past_three_months"
        const val THIS_YEAR = "this_year"
    }
}

interface ImageSize {
    companion object {
        const val LARGE = "large"
        const val MEDIUM = "medium"
        const val SMALL = "small"
    }
}

interface UpdateSearchMode {
    companion object {
        const val EVERY_DAY = "every_day"
        const val WEEKLY = "weekly"
        const val EVERY_FIFTEEN_DAYS = "every_fifteen_days"
        const val MONTHLY = "monthly"
        const val NEVER = "never"
    }
}
const val GENERAL_THEME = "general_theme"
const val LIBRARY_CATEGORIES = "library_categories"
const val HORIZONTAL_ARTIST_ALBUMS = "horizontal_artist_albums"
const val COMPACT_ALBUM_SONG_VIEW = "compact_album_song_view"
const val COMPACT_ARTIST_SONG_VIEW = "compact_artist_song_view"
const val NOW_PLAYING_SCREEN = "now_playing_screen"
const val NOW_PLAYING_SCREEN_FOLDABLE = "now_playing_screen_foldable"
const val LYRICS_ON_COVER = "lyrics_on_cover"
const val ALWAYS_SKIP_TO_FIRST_VOCAL = "always_skip_to_first_vocal"
const val ENABLE_SCROLLING_TEXT = "enable_scrolling_text"
const val DISPLAY_EXTRA_INFO = "display_extra_info"
const val EXTRA_INFO = "now_playing_extra_info"
const val QUEUE_NEXT_MODE = "queue_next_mode"
const val PLAY_ALL_SONGS_WHEN_SEARCHING = "play_all_songs_when_searching"
const val ALBUM_SHUFFLE_MODE = "album_shuffle_mode"
const val ARTIST_SHUFFLE_MODE = "artist_shuffle_mode"
const val MP3_INDEX_SEEKING = "mp3_index_seeking"
const val PLAY_ON_HEADSET_PLUG = "play_on_headset_plug"
const val PLAY_ON_BLUETOOTH_CONNECT = "play_on_bluetooth_connect"
const val PREFERRED_BLUETOOTH_DEVICE = "preferred_bluetooth_device"
const val IGNORE_MEDIA_STORE = "ignore_media_store"
const val USE_FOLDER_ART = "use_folder_art"
const val PREFERRED_IMAGE_SIZE = "preferred_image_size"
const val ONLY_ALBUM_ARTISTS = "only_album_artists"
const val IGNORE_SINGLES = "ignore_singles"
const val SHOW_TOTAL_DURATION = "show_total_duration"
const val ALBUM_MINIMUM_SONGS = "album_minimum_songs"
const val START_DIRECTORY = "start_directory"
const val HIERARCHY_FOLDER_VIEW = "hierarchy_folder_view"
const val LOCKED_QUEUE = "locked_queue"
const val LOCKED_PLAYLISTS = "locked_playlists"
const val ROTATION_LOCK = "rotation_lock"
const val CLEAR_QUEUE_ON_COMPLETION = "clear_queue_on_completion"
const val VOICE_SEARCH_DEFAULT = "voice_search_default"
const val LASTFM_LOGIN = "lastfm_login"
const val LISTENBRAINZ_LOGIN = "listenbrainz_login"
const val YOUTUBE_API_KEY = "youtube_api_key"
const val ENABLE_MUSIC_VIDEO = "enable_music_video"
const val SHOW_MUSIC_VIDEO = "show_music_video"
const val USE_LOCAL_MUSIC_VIDEOS = "use_local_music_videos"
const val LOCAL_MUSIC_VIDEOS_ONLY = "local_music_videos_only"
const val MUSIC_VIDEO_PROVIDER = "music_video_provider"
const val LOCAL_MUSIC_VIDEO_LOCATION = "local_music_video_location"
const val LOCAL_MUSIC_VIDEO_FOLDER_URI = "local_music_video_folder_uri"
const val ENABLE_EXPERIMENTAL = "enable_experimental"
const val ENABLE_SONG_TRIVIA = "enable_song_trivia"
const val SHOW_TRIVIA_BUTTON = "show_trivia_button"
const val UI_EFFECT = "ui_effect"
const val PANEL_STATE = "panel_state"
const val USE_CUSTOM_FONT = "use_custom_font"
const val IGNORE_ARTICLES_WHEN_SORTING = "ignore_articles_when_sorting"
const val IS_FROM_PLAYER = "is_from_player"
const val BOTTOM_SHEET_CORNER_RADIUS = "bottom_sheet_corner_radius"
const val BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE = "bottom_sheet_corner_radius_foldable"
const val LAST_UPDATE_SEARCH = "last_update_search"
const val LAST_APP_NOTICE_CHECK = "last_app_notice_check"
const val DISMISSED_APP_NOTICES = "dismissed_app_notices"
const val CACHED_TELEGRAM_LINKS_JSON = "cached_telegram_links_json"
const val EXTERNAL_EQUALIZER_PACKAGE = "external_equalizer_package"
const val NAV_RAIL_EXPANDED = "nav_rail_expanded"
const val LAST_UPDATE_VERSION_MAJOR = "last_update_version_major"
const val LAST_UPDATE_VERSION_MINOR = "last_update_version_minor"
const val LAST_UPDATE_VERSION_PATCH = "last_update_version_patch"
const val RERUN_ONBOARD_AFTER_UPDATE = "rerun_onboard_after_update"
const val INITIALIZED_WHITELIST = "initialized_whitelist"
const val USE_APP_BROWSER = "use_app_browser"
const val MARK_INSTRUMENTAL_TRACKS_BY_TITLE = "mark_instrumental_tracks_by_title"
const val UNIFIED_NPS = "unified_nps"
const val SHOW_SYNCED_LYRICS_DELAY_CONTROLS = "show_synced_lyrics_delay_controls"
const val GLOBAL_LYRICS_DELAY = "global_lyrics_delay"
const val USE_GLOBAL_LYRICS_DELAY = "use_global_lyrics_delay"
const val ENABLE_CROSSFADE = "enable_crossfade"
const val CROSSFADE_DURATION = "crossfade_duration"
const val ENABLE_PAUSE_FADE = "enable_pause_fade"
const val PAUSE_ON_ZERO_VOLUME = "pause_on_zero_volume"
const val CUSTOM_PRIMARY = "custom_primary"
const val CUSTOM_SURFACE = "custom_surface"
const val CUSTOM_HIGHLIGHT = "custom_highlight"
const val DASHBOARD_KEEP_AWAKE = "dashboard_keep_awake"
const val DASHBOARD_MODE = "dashboard_mode"
const val DASHBOARD_DESK_NIGHT_DIM = "dashboard_desk_night_dim"
const val DASHBOARD_DESK_SHOW_LYRICS = "dashboard_desk_show_lyrics"
const val AUTO_LAUNCH_CAR_MODE = "auto_launch_car_mode"
const val AUTO_LAUNCH_CAR_BT_DEVICE = "auto_launch_car_bt_device"
const val AUTO_LAUNCH_DESK_MODE = "auto_launch_desk_mode"
const val SHOW_SIDE_QUEUE = "show_side_queue"
const val SIDE_QUEUE_ON_LEFT = "side_queue_on_left"
const val SIDE_QUEUE_POSITION = "side_queue_position"
const val HIDE_SEARCH_BAR = "hide_search_bar"
const val CHOOSE_LIBRARY_FOLDERS = "choose_library_folders"
const val MINI_PLAYER_ALBUM_COLORS = "mini_player_album_colors"
const val MINI_PLAYER_CACHE_SONG_ID = "mini_player_cache_song_id"
const val MINI_PLAYER_CACHE_BG_COLOR = "mini_player_cache_bg_color"
const val MINI_PLAYER_CACHE_PRIMARY_COLOR = "mini_player_cache_primary_color"
const val MINI_PLAYER_CACHE_HIGHLIGHT_COLOR = "mini_player_cache_highlight_color"
const val ON_CLEAR_QUEUE_ACTION = "on_clear_queue_action"
const val OPEN_PLAYER_ON_LAUNCH = "open_player_on_launch"
const val ALWAYS_SHOW_LYRICS = "always_show_lyrics"
const val LYRICS_GESTURE_DOUBLE_TAP = "lyrics_gesture_double_tap"
const val LYRICS_OVER_ALBUM_ART = "lyrics_over_album_art"
const val LYRICS_PINCH_TO_ZOOM = "lyrics_pinch_to_zoom"
const val ROUND_ALBUM_COVER = "round_album_cover"
const val BOTTOM_BUTTONS_ON_TOP = "bottom_buttons_on_top"
const val HIDE_NAV_LABELS = "hide_nav_labels"
const val ALWAYS_SHOW_QUEUE_LARGE_SCREEN = "always_show_queue_large_screen"
const val QUEUE_HEADER_AT_BOTTOM = "queue_header_at_bottom"
const val PLAY_ON_QUEUE_SELECTION = "play_on_queue_selection"
const val DISCOGS_API_ENABLED = "discogs_api_enabled"
const val DISCOGS_API_KEY = "discogs_api_key"
const val SPLIT_MULTI_ARTISTS = "split_multi_artists"
const val ARTIST_SEPARATORS = "artist_separators"
const val ARTIST_SPLIT_WHITELIST = "artist_split_whitelist"
const val RECENT_SEARCHES = "recent_searches"
const val COMPACT_SEARCH_LAYOUT = "compact_search_layout"
const val STARTUP_PAGE = "startup_page"
const val EXPERIENCE_MODE = "experience_mode"
private const val MAX_RECENT_SEARCHES = 10

val DEFAULT_ARTIST_SEPARATORS: Set<String> = setOf(";", "/", ",", "&", "feat", "x", "+", "with")