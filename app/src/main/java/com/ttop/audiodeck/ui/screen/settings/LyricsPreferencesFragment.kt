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

import android.os.Bundle
import android.view.View
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.screen.lyrics.Key.Companion.PROGRESSIVE_COLORING
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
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

        findPreference<Preference>("clear_lyrics")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                lyricsViewModel.deleteLyrics()
                showToast(R.string.lyrics_cleared)
                true
            }
    }
}