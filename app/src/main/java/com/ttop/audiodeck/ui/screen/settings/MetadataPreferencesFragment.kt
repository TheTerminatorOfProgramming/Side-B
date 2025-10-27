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
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import coil3.SingletonImageLoader
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * @author Christians M. A. (mardous)
 */
class MetadataPreferencesFragment : PreferencesScreenFragment(), SharedPreferences.OnSharedPreferenceChangeListener {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_metadata)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Preferences.registerOnSharedPreferenceChangeListener(this)
        findPreference<Preference>(IGNORE_MEDIA_STORE)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearImageLoaderCache()
                true
            }

        findPreference<SwitchPreferenceCompat>(IGNORE_MEDIA_STORE)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<Preference>(PREFERRED_ARTIST_IMAGE_SIZE)?.onPreferenceChangeListener =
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
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(ALLOW_ONLINE_ARTIST_IMAGES)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        findPreference<SwitchPreferenceCompat>(ALLOW_ONLINE_ALBUM_COVERS)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback()
            true
        }

        updateOnlineArtistImagesState()
    }

    private fun updateOnlineArtistImagesState() {
        findPreference<Preference>(ALLOW_ONLINE_ARTIST_IMAGES)?.isEnabled =
            Preferences.autoDownloadMetadataPolicy != AutoDownloadMetadataPolicy.NEVER
    }

    private fun clearImageLoaderCache() = lifecycleScope.launch(Dispatchers.IO) {
        val imageLoader = SingletonImageLoader.get(requireContext())
        imageLoader.memoryCache?.clear()
        imageLoader.diskCache?.clear()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences?, key: String?) {
        when (key) {
            AUTO_DOWNLOAD_METADATA_POLICY -> updateOnlineArtistImagesState()
        }
    }
}