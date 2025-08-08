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
import android.view.View
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.bumptech.glide.Glide
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.glide.clearCache
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.util.ALLOW_ONLINE_ARTIST_IMAGES
import com.ttop.audiodeck.util.AUTO_DOWNLOAD_METADATA_POLICY
import com.ttop.audiodeck.util.AutoDownloadMetadataPolicy
import com.ttop.audiodeck.util.IGNORE_MEDIA_STORE
import com.ttop.audiodeck.util.PREFERRED_ARTIST_IMAGE_SIZE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.USE_FOLDER_ART
import com.ttop.audiodeck.viewmodels.lyrics.LyricsViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author Christians M. A. (mardous)
 */
class MetadataPreferencesFragment : PreferencesScreenFragment(), SharedPreferences.OnSharedPreferenceChangeListener {

    private val lyricsViewModel: LyricsViewModel by activityViewModel()

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_metadata)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Preferences.registerOnSharedPreferenceChangeListener(this)
        findPreference<Preference>(IGNORE_MEDIA_STORE)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearGlideCache()
                true
            }

        findPreference<Preference>(PREFERRED_ARTIST_IMAGE_SIZE)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearGlideCache()
                true
            }

        findPreference<Preference>(USE_FOLDER_ART)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                clearGlideCache()
                true
            }

        findPreference<Preference>("clear_lyrics")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                lyricsViewModel.deleteLyrics()
                showToast(R.string.lyrics_cleared)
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

        updateOnlineArtistImagesState()
    }

    private fun updateOnlineArtistImagesState() {
        findPreference<Preference>(ALLOW_ONLINE_ARTIST_IMAGES)?.isEnabled =
            Preferences.autoDownloadMetadataPolicy != AutoDownloadMetadataPolicy.NEVER
    }

    private fun clearGlideCache() {
        lifecycleScope.launch {
            Glide.get(requireContext()).clearCache(true)
        }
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