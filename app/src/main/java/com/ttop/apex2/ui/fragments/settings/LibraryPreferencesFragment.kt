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

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.ttop.apex2.R
import com.ttop.apex2.database.InclExclDao
import com.ttop.apex2.dialogs.library.BlacklistWhitelistDialog
import com.ttop.apex2.preferences.SwitchWithButtonPreference
import com.ttop.apex2.ui.fragments.LibraryViewModel
import com.ttop.apex2.ui.fragments.ReloadType
import com.ttop.apex2.util.BLACKLIST_ENABLED
import com.ttop.apex2.util.ENABLE_HISTORY
import com.ttop.apex2.util.LAST_ADDED_CUTOFF
import com.ttop.apex2.util.TRASH_MUSIC_FILES
import com.ttop.apex2.util.WHITELIST_ENABLED
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author Christians M. A. (mardous)
 */
class LibraryPreferencesFragment : PreferencesScreenFragment() {

    private val libraryViewModel by activityViewModel<LibraryViewModel>()

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_screen_library)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        findPreference<Preference>(LAST_ADDED_CUTOFF)?.onPreferenceChangeListener =
            Preference.OnPreferenceChangeListener { _, _ ->
                libraryViewModel.forceReload(ReloadType.Suggestions)
                true
            }

        findPreference<SwitchWithButtonPreference>(WHITELIST_ENABLED)?.apply {
            setButtonPressedListener(object : SwitchWithButtonPreference.OnButtonPressedListener {
                override fun onButtonPressed() {
                    showLibraryFolderSelector(InclExclDao.WHITELIST)
                }
            })
        }

        findPreference<SwitchWithButtonPreference>(BLACKLIST_ENABLED)?.apply {
            setButtonPressedListener(object : SwitchWithButtonPreference.OnButtonPressedListener {
                override fun onButtonPressed() {
                    showLibraryFolderSelector(InclExclDao.BLACKLIST)
                }
            })
        }

        findPreference<SwitchPreferenceCompat>(TRASH_MUSIC_FILES)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(ENABLE_HISTORY)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(WHITELIST_ENABLED)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }

        findPreference<SwitchPreferenceCompat>(BLACKLIST_ENABLED)?.setOnPreferenceChangeListener { _, _ ->
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            true
        }
    }

    private fun showLibraryFolderSelector(type: Int) {
        BlacklistWhitelistDialog.newInstance(type).show(childFragmentManager, "LIBRARY_PATHS_PREFERENCE")
    }
}