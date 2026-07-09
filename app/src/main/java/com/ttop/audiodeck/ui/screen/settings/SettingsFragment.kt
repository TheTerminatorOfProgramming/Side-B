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
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.fragment.app.commit
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentSettingsBinding
import com.ttop.audiodeck.extensions.applyHorizontalWindowInsets
import com.ttop.audiodeck.extensions.getOnBackPressedDispatcher
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.util.ENABLE_EXPERIMENTAL
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN
import com.ttop.audiodeck.util.ROTATION_LOCK

/**
 * @author Christians M. A. (mardous)
 */
class SettingsFragment : AbsMainActivityFragment(R.layout.fragment_settings),
    SharedPreferences.OnSharedPreferenceChangeListener {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        preferences.registerOnSharedPreferenceChangeListener(this)
        _binding = FragmentSettingsBinding.bind(view)
        with(binding.appBarLayout.toolbar) {
            setNavigationIcon(R.drawable.ic_back_24dp)
            setNavigationOnClickListener {
                getOnBackPressedDispatcher().onBackPressed()
            }
        }

        binding.appBarLayout.title = getString(R.string.settings_title)

        materialSharedAxis(view)
        view.applyHorizontalWindowInsets()


        if (savedInstanceState == null) {
            parentFragmentManager.beginTransaction()
                .replace(R.id.contentFrame, PreferenceScreenFragment())
                .commit()
        } else {
            val frag = parentFragmentManager.findFragmentById(R.id.contentFrame) as PreferenceScreenFragment?
            frag?.preparePreferences()
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    override fun onResume() {
        super.onResume()
        val frag = parentFragmentManager.findFragmentById(R.id.contentFrame) as PreferenceScreenFragment?
        frag?.preparePreferences()
    }

    override fun onDestroy() {
        _binding = null
        super.onDestroy()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    fun reloadFragment() {
        parentFragmentManager.beginTransaction()
            .replace(R.id.contentFrame, PreferenceScreenFragment())
            .commit()
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            ENABLE_EXPERIMENTAL -> {
                reloadFragment()
            }
        }
    }
}