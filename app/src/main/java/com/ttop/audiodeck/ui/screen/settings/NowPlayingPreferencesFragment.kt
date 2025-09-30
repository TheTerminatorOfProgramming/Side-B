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
import android.os.Bundle
import android.view.View
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.util.ADD_EXTRA_CONTROLS
import com.ttop.audiodeck.util.COVER_DOUBLE_TAP_ACTION
import com.ttop.audiodeck.util.COVER_LONG_PRESS_ACTION
import com.ttop.audiodeck.util.COVER_SINGLE_TAP_ACTION
import com.ttop.audiodeck.util.DISPLAY_ALBUM_TITLE
import com.ttop.audiodeck.util.DISPLAY_EXTRA_INFO
import com.ttop.audiodeck.util.ENABLE_SCROLLING_TEXT
import com.ttop.audiodeck.util.HOLD_TAB_TO_SEARCH
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN
import com.ttop.audiodeck.util.OPEN_ON_PLAY
import com.ttop.audiodeck.util.PREFER_ALBUM_ARTIST_NAME
import com.ttop.audiodeck.util.PREFER_REMAINING_TIME
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.SHOW_DIVIDER
import com.ttop.audiodeck.util.SWIPE_TO_DISMISS

/**
 * @author Christians M. A. (mardous)
 */
class NowPlayingPreferencesFragment : PreferencesScreenFragment(), SharedPreferences.OnSharedPreferenceChangeListener {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_now_playing)
        findPreference<SwitchPreferenceCompat>(SHOW_DIVIDER)?.isVisible = Preferences.nowPlayingScreen == NowPlayingScreen.Peek
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        findPreference<Preference>(ADD_EXTRA_CONTROLS)?.isVisible = !resources.isTablet
        updateNowPlayingScreen()
        updateCoverActions()
        Preferences.registerOnSharedPreferenceChangeListener(this)

        findPreference<SwitchPreferenceCompat>(SWIPE_TO_DISMISS)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(OPEN_ON_PLAY)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(ADD_EXTRA_CONTROLS)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(ENABLE_SCROLLING_TEXT)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(DISPLAY_ALBUM_TITLE)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(DISPLAY_EXTRA_INFO)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(PREFER_REMAINING_TIME)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(PREFER_ALBUM_ARTIST_NAME)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(SHOW_DIVIDER)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }
    }

    private fun updateNowPlayingScreen() {
        findPreference<Preference>(NOW_PLAYING_SCREEN)?.summary =
            getString(Preferences.nowPlayingScreen.titleRes)
    }

    private fun updateCoverActions() {
        findPreference<Preference>(COVER_SINGLE_TAP_ACTION)?.summary =
            getString(Preferences.coverSingleTapAction.titleRes)

        findPreference<Preference>(COVER_DOUBLE_TAP_ACTION)?.summary =
            getString(Preferences.coverDoubleTapAction.titleRes)

        findPreference<Preference>(COVER_LONG_PRESS_ACTION)?.summary =
            getString(Preferences.coverLongPressAction.titleRes)
    }

    override fun onDestroyView() {
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroyView()
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences?, key: String?) {
        when (key) {
            NOW_PLAYING_SCREEN ->{
                updateNowPlayingScreen()
                findPreference<SwitchPreferenceCompat>(SHOW_DIVIDER)?.isVisible = Preferences.nowPlayingScreen == NowPlayingScreen.Peek
            }
            COVER_DOUBLE_TAP_ACTION,
            COVER_LONG_PRESS_ACTION -> updateCoverActions()
        }
    }
}