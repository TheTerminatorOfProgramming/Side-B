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

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.google.android.material.color.DynamicColors
import com.ttop.audiodeck.R
import com.ttop.audiodeck.appInstance
import com.ttop.audiodeck.preferences.ThemePreference
import com.ttop.audiodeck.util.*

/**
 * @author Christians M. A. (mardous)
 */
class AppearancePreferencesFragment : PreferencesScreenFragment() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_appearance)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        findPreference<ThemePreference>(GENERAL_THEME)?.apply {
            customCallback = object : ThemePreference.Callback {
                override fun onThemeSelected(themeName: String) {
                    Preferences.generalTheme = themeName
                    setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                    restartActivity()
                }
            }
        }

//        findPreference<SwitchPreferenceCompat>(REMEMBER_LAST_PAGE)?.setOnPreferenceChangeListener { _, _ ->
//            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
//            true
//        }

//        findPreference<SwitchPreferenceCompat>(VOICE_SEARCH_IN_HEADER)?.setOnPreferenceChangeListener { _, _ ->
//            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
//            true
//        }
    }
}