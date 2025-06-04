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

package com.ttop.apex2.ui.fragments.settings

import android.content.SharedPreferences
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.preference.SwitchPreferenceCompat
import com.ttop.apex2.R
import com.ttop.apex2.appwidgets.AppWidgetSimple
import com.ttop.apex2.appwidgets.AppWidgetSmall
import com.ttop.apex2.service.MusicPlayer
import com.ttop.apex2.service.MusicService
import com.ttop.apex2.util.Preferences
import com.ttop.apex2.util.ROUNDED_ART
import com.ttop.apex2.util.WIDGET_STYLE

/**
 * @author Christians M. A. (mardous)
 */
class NotificationPreferencesFragment : PreferencesScreenFragment(), SharedPreferences.OnSharedPreferenceChangeListener {
    private val musicService: MusicService? = MusicPlayer.musicService
    private val appWidgetSmall: AppWidgetSmall = AppWidgetSmall.instance
    private val appWidgetSimple: AppWidgetSimple = AppWidgetSimple.instance

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_notification)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        findPreference<SwitchPreferenceCompat>(WIDGET_STYLE)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(ROUNDED_ART)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }
    }

    override fun onResume() {
        super.onResume()
        Preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        when (key) {
            WIDGET_STYLE, ROUNDED_ART -> {
                appWidgetSimple.notifyThemeChange(musicService)
                appWidgetSmall.notifyThemeChange(musicService)
            }
        }
    }
}