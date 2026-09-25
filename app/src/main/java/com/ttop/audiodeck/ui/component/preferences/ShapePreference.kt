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

package com.ttop.audiodeck.ui.component.preferences

import android.content.Context
import android.text.TextUtils
import android.util.AttributeSet
import android.view.View
import android.widget.HorizontalScrollView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.theme.ShapeTheme
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.adapters.ShapeAdapter
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class ShapePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle
) : Preference(context, attrs, defStyleAttr) {

    init {
        // Set your custom layout resource
        layoutResource = R.layout.preference_shape
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)

        // Find the ViewPager inside the holder items
        val viewPager = holder.findViewById(R.id.viewPager) as? ViewPager

        val saveButton = holder.findViewById(R.id.save_button) as? MaterialButton

        saveButton?.setOnClickListener {
            saveButton.performHapticFeedback()
            Preferences.artworkShape = ShapeTheme.entries[viewPager?.currentItem!!]
            context.showToast(ContextCompat.getString(context, R.string.artwork_shape_saved))
        }

        viewPager?.apply {
            // 1. Clear any existing listeners to prevent recursion bugs during view recycling
            clearOnPageChangeListeners()

            // 2. Set the adapter
            adapter = ShapeAdapter(context)

            // 3. Read the saved page index from SharedPreferences (Default to 0 if not found)
            val savedPage = Preferences.artworkShape.ordinal

            // 4. Restore the position if the index is valid
            if (savedPage in ShapeTheme.entries.indices) {
                currentItem = savedPage
            }

            // 5. Save the new position to SharedPreferences whenever the user swipes
            addOnPageChangeListener(object : ViewPager.OnPageChangeListener {
                override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {}

                override fun onPageSelected(position: Int) {
                    viewPager.performHapticFeedback()
                }

                override fun onPageScrollStateChanged(state: Int) {}
            })
        }
    }
}