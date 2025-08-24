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

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.core.graphics.drawable.toDrawable
import androidx.core.os.bundleOf
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.applyBottomWindowInsets
import com.ttop.audiodeck.extensions.getBottomInsets
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.navigation.findActivityNavController
import com.ttop.audiodeck.extensions.utilities.toEnum
import com.ttop.audiodeck.ui.component.preferences.dialog.ActionOnCoverPreference
import com.ttop.audiodeck.ui.component.preferences.dialog.ActionOnCoverPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.CategoriesPreference
import com.ttop.audiodeck.ui.component.preferences.dialog.CategoriesPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingExtraInfoPreference
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingExtraInfoPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingScreenPreference
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingScreenPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.PreAmpPreference
import com.ttop.audiodeck.ui.component.preferences.dialog.PreAmpPreferenceDialog
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel

open class PreferencesScreenFragment : PreferenceFragmentCompat() {

    private val libraryViewModel: LibraryViewModel by activityViewModel()

    private var windowInsets: WindowInsetsCompat? = null

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences)
    }

    override fun onDisplayPreferenceDialog(preference: Preference) {
        val dialogFragment: DialogFragment? = when (preference) {
            is NowPlayingExtraInfoPreference -> NowPlayingExtraInfoPreferenceDialog()
            is CategoriesPreference -> CategoriesPreferenceDialog()
            is NowPlayingScreenPreference -> NowPlayingScreenPreferenceDialog()
            is ActionOnCoverPreference -> ActionOnCoverPreferenceDialog.newInstance(preference.key, preference.title!!)
            is PreAmpPreference -> PreAmpPreferenceDialog()
            else -> null
        }

        if (dialogFragment != null) {
            dialogFragment.show(childFragmentManager, "androidx.preference.PreferenceFragment.DIALOG")
        } else {
            super.onDisplayPreferenceDialog(preference)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setDivider(Color.TRANSPARENT.toDrawable())
        listView.overScrollMode = View.OVER_SCROLL_NEVER

        listView.applyBottomWindowInsets() { _, insets -> this.windowInsets = insets }
        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            listView.updatePadding(bottom = it + windowInsets.getBottomInsets())
        }

        findPreference<Preference>("about")?.summary =
            getString(R.string.about_summary, BuildConfig.VERSION_NAME)


    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        val settingsScreen = preference.key.toEnum<SettingsScreen>()
        if (settingsScreen != null) {
            findNavController().navigate(settingsScreen.navAction, bundleOf(EXTRA_SCREEN to settingsScreen))
        } else if (preference.key == "about") {
            findActivityNavController(R.id.fragment_container).navigate(R.id.nav_about)
        }
        return true
    }

    protected fun restartActivity() {
        activity?.recreate()
    }

    fun autoRotate() {
        activity?.requestedOrientation = if (resources.isTablet) {
            if (Preferences.isAutoRotate) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    companion object {
        private const val EXTRA_SCREEN = "extra_screen"
    }
}