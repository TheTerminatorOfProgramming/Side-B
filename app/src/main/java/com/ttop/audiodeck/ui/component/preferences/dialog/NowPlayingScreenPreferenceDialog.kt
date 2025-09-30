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

package com.ttop.audiodeck.ui.component.preferences.dialog

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.preference.SwitchPreferenceCompat
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.PreferenceDialogNowPlayingScreenBinding
import com.ttop.audiodeck.databinding.PreferenceNowPlayingScreenItemBinding
import com.ttop.audiodeck.extensions.dp
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.player.PlayerColorSchemeMode
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.PREFER_REMAINING_TIME
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.SHOW_DIVIDER

class NowPlayingScreenPreferenceDialog : DialogFragment(), ViewPager.OnPageChangeListener {

    private var _binding: PreferenceDialogNowPlayingScreenBinding? = null
    private val binding get() = requireNotNull(_binding)

    private var viewPagerAdapter: NowPlayingScreenAdapter? = null

    private var viewPagerPosition = 0

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = PreferenceDialogNowPlayingScreenBinding.inflate(layoutInflater)

        viewPagerAdapter = NowPlayingScreenAdapter(requireContext())
        binding.nowPlayingScreenViewPager.adapter = viewPagerAdapter
        binding.nowPlayingScreenViewPager.addOnPageChangeListener(this)
        binding.nowPlayingScreenViewPager.pageMargin = 32.dp(resources)
        binding.nowPlayingScreenViewPager.currentItem = Preferences.nowPlayingScreen.ordinal

        binding.pageIndicator.setTextColor(requireContext().primaryColor())

        updateColorScheme()

        binding.schemeSwitch.setOnCheckedChangeListener { _, isChecked ->
            val currentItem = NowPlayingScreen.entries.getOrNull(viewPagerPosition)
            binding.schemeSwitch.performHapticFeedback()
            if (isChecked) {
                Preferences.setNowPlayingColorSchemeMode(currentItem!!, PlayerColorSchemeMode.VibrantColor)
            } else {
                Preferences.setNowPlayingColorSchemeMode(currentItem!!, PlayerColorSchemeMode.AppTheme)
            }
        }

        binding.dividerSwitch.setOnCheckedChangeListener { _, isChecked ->
            binding.dividerSwitch.performHapticFeedback()
            Preferences.showDivider = isChecked
        }

        val dialogTitle = TextView(requireContext())
        dialogTitle.text = ContextCompat.getString(requireContext(), R.string.now_playing_screen_title)
        dialogTitle.setTextColor(requireActivity().primaryColor())
        dialogTitle.setPadding(40, 30,0,0)
        dialogTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)

        val theme = when (Preferences.generalTheme) {
            GeneralTheme.AUTO -> R.style.DialogTheme
            GeneralTheme.MD3_FULL -> R.style.M3Dialog
            GeneralTheme.MD3_PARTIAL,
            GeneralTheme.BLACK -> R.style.BlackDialogTheme
            else -> R.style.DialogTheme
        }

        return MaterialAlertDialogBuilder(requireContext(), theme)
            .setCustomTitle(dialogTitle)
            .setView(binding.root)
            .setPositiveButton(android.R.string.ok) { _: DialogInterface, _: Int ->
                Preferences.nowPlayingScreen = NowPlayingScreen.entries[viewPagerPosition]
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }

    override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {}
    override fun onPageSelected(position: Int) {
        viewPagerPosition = position
        updateColorScheme()
        updateDivider()
    }

    override fun onPageScrollStateChanged(state: Int) {}

    private fun updateColorScheme() {
        val currentItem = NowPlayingScreen.entries.getOrNull(viewPagerPosition)
        if (currentItem != null) {
            val supportedSchemes = currentItem.supportedColorSchemes
            val selectedScheme = Preferences.getNowPlayingColorSchemeMode(currentItem)
            binding.schemeSwitch.isEnabled = supportedSchemes.size > 1
            binding.schemeSwitch.isChecked = selectedScheme != PlayerColorSchemeMode.AppTheme
        }
    }

    private fun updateDivider() {
        val currentItem = NowPlayingScreen.entries.getOrNull(viewPagerPosition)
        if (currentItem != null) {
//            if (currentItem== NowPlayingScreen.Peek)  {
//                binding.dividerSwitch.visibility = View.VISIBLE
//            }else {
//                binding.dividerSwitch.visibility = View.GONE
//            }
            binding.dividerSwitch.isEnabled = currentItem== NowPlayingScreen.Peek
            binding.dividerSwitch.isChecked = Preferences.showDivider
        }
    }

    private class NowPlayingScreenAdapter(private val context: Context) : PagerAdapter() {

        override fun instantiateItem(collection: ViewGroup, position: Int): Any {
            val nowPlayingScreen = NowPlayingScreen.entries[position]
            val inflater = LayoutInflater.from(collection.context)

            val binding = PreferenceNowPlayingScreenItemBinding.inflate(inflater)
            collection.addView(binding.root)

            binding.image.setImageResource(nowPlayingScreen.drawableResId)
            return binding.root
        }

        override fun destroyItem(collection: ViewGroup, position: Int, view: Any) {
            collection.removeView(view as View)
        }

        override fun getCount(): Int {
            return NowPlayingScreen.entries.size
        }

        override fun isViewFromObject(view: View, `object`: Any): Boolean {
            return view === `object`
        }

        override fun getPageTitle(position: Int): CharSequence {
            return context.getString(NowPlayingScreen.entries[position].titleRes)
        }
    }
}