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

package com.ttop.audiodeck.ui.fragments.settings

import android.content.SharedPreferences
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.util.GAPLESS_PLAYBACK
import com.ttop.audiodeck.util.HOLD_TAB_TO_SEARCH
import com.ttop.audiodeck.util.IGNORE_AUDIO_FOCUS
import com.ttop.audiodeck.util.NO_CROSSFADE_ON_ALBUMS
import com.ttop.audiodeck.util.PAUSE_ON_TRANSIENT_FOCUS_LOSS
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.REMEMBER_SHUFFLE_MODE
import com.ttop.audiodeck.util.REPLAYGAIN_PREAMP
import com.ttop.audiodeck.util.REPLAYGAIN_SOURCE_MODE
import com.ttop.audiodeck.util.RESUME_ON_BLUETOOTH_CONNECT
import com.ttop.audiodeck.util.RESUME_ON_CONNECT
import com.ttop.audiodeck.util.ReplayGainSourceMode
import com.ttop.audiodeck.util.SEARCH_AUTO_QUEUE

/**
 * @author Christians M. A. (mardous)
 */
class PlaybackPreferencesFragment : PreferencesScreenFragment(), SharedPreferences.OnSharedPreferenceChangeListener {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_playback)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Preferences.registerOnSharedPreferenceChangeListener(this)
        updatePreAmpState()

        findPreference<SwitchPreferenceCompat>(GAPLESS_PLAYBACK)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(NO_CROSSFADE_ON_ALBUMS)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(SEARCH_AUTO_QUEUE)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(REMEMBER_SHUFFLE_MODE)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(RESUME_ON_CONNECT)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(RESUME_ON_BLUETOOTH_CONNECT)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(IGNORE_AUDIO_FOCUS)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(PAUSE_ON_TRANSIENT_FOCUS_LOSS)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }
    }

    private fun updatePreAmpState() {
        findPreference<Preference>(REPLAYGAIN_PREAMP)?.isEnabled =
            Preferences.replayGainSourceMode != ReplayGainSourceMode.MODE_NONE
    }

    override fun onDestroyView() {
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroyView()
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences?, key: String?) {
        when (key) {
            REPLAYGAIN_SOURCE_MODE -> updatePreAmpState()
        }
    }
}