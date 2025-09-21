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
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewSettings.Key.Companion.BLUR_EFFECT
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewSettings.Key.Companion.GRADIENT_BACKGROUND
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewSettings.Key.Companion.PROGRESSIVE_COLORING
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewSettings.Key.Companion.SHADOW_EFFECT
import com.ttop.audiodeck.util.GAPLESS_PLAYBACK
import com.ttop.audiodeck.util.IGNORE_AUDIO_FOCUS
import com.ttop.audiodeck.util.PAUSE_ON_TRANSIENT_FOCUS_LOSS
import com.ttop.audiodeck.util.PREVENT_ACCIDENTAL_REPLAY
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.REMEMBER_SHUFFLE_MODE
import com.ttop.audiodeck.util.REPLAYGAIN_PREAMP
import com.ttop.audiodeck.util.REPLAYGAIN_SOURCE_MODE
import com.ttop.audiodeck.util.RESUME_ON_BLUETOOTH_CONNECT
import com.ttop.audiodeck.util.RESUME_ON_CONNECT
import com.ttop.audiodeck.util.ReplayGainSourceMode
import com.ttop.audiodeck.util.SEARCH_AUTO_QUEUE
import com.ttop.audiodeck.util.SWIPE_TO_DISMISS
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.getValue

/**
 * @author Christians M. A. (mardous)
 */
class LyricsPreferencesFragment : PreferencesScreenFragment(){

    private val lyricsViewModel: LyricsViewModel by activityViewModel()

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_lyrics)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        findPreference<SwitchPreferenceCompat>(PROGRESSIVE_COLORING)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(GRADIENT_BACKGROUND)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(BLUR_EFFECT)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(SHADOW_EFFECT)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<Preference>("clear_lyrics")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                lyricsViewModel.deleteLyrics()
                showToast(R.string.lyrics_cleared)
                true
            }
    }
}