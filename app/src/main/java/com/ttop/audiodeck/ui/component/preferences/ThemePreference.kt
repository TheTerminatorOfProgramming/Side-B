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
import androidx.core.view.doOnLayout
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class ThemePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle
) : Preference(context, attrs, defStyleAttr), MaterialButtonToggleGroup.OnButtonCheckedListener {



    var customCallback: Callback? = null

    private var widgetView: View? = null

    private var main: HorizontalScrollView? = null

    private val selectorIds = hashMapOf(
        GeneralTheme.MD3 to R.id.system_default_md3,
        GeneralTheme.AUTO to R.id.system_default,
        GeneralTheme.WHITEPURPLE to R.id.custom_white_purple,
        GeneralTheme.YELLOWBLUE to R.id.custom_yellow_blue,
        GeneralTheme.REDBLUE to R.id.custom_red_blue,
        GeneralTheme.GREENPURPLE to R.id.custom_green_purple,
        GeneralTheme.REDBLACK to R.id.custom_red_black
    )

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        // Disable ripple effect
        holder.itemView.background = null

        val generalTheme = Preferences.generalTheme

        widgetView = holder.findViewById(android.R.id.widget_frame)

        if (!context.isTablet()) {
            main = widgetView?.findViewById(R.id.main)
        }

        val toggleGroup = widgetView?.findViewById<MaterialButtonToggleGroup>(R.id.buttonGroup)

        toggleGroup?.apply {
            check(generalTheme.let { selectorIds[it] ?: R.id.system_default_md3 })
            addOnButtonCheckedListener(this@ThemePreference)
        }

        for (i in 0 until toggleGroup!!.childCount) {
            val child = toggleGroup.getChildAt(i)
            if (child is MaterialButton) {
                // Enforce multi-line capabilities
                child.isSingleLine = false
                child.maxLines = 2
                child.ellipsize = TextUtils.TruncateAt.END
            }
        }

        if (!context.resources.isTablet) {
            main?.setOnScrollChangeListener { _, scrollX, _, _, _ ->
                Preferences.themeScrollX = scrollX
            }

            main?.doOnLayout {
                it.scrollTo(Preferences.themeScrollX, 0)
            }
        }
    }

    override fun onPrepareForRemoval() {
        super.onPrepareForRemoval()
        customCallback = null
        widgetView = null
    }

    override fun onButtonChecked(group: MaterialButtonToggleGroup, checkedId: Int, isChecked: Boolean) {
        if (isChecked) {
            when (checkedId) {
                R.id.system_default -> customCallback?.onThemeSelected(GeneralTheme.AUTO)
                R.id.system_default_md3 -> customCallback?.onThemeSelected(GeneralTheme.MD3)
                R.id.custom_white_purple -> customCallback?.onThemeSelected(GeneralTheme.WHITEPURPLE)
                R.id.custom_yellow_blue -> customCallback?.onThemeSelected(GeneralTheme.YELLOWBLUE)
                R.id.custom_red_blue -> customCallback?.onThemeSelected(GeneralTheme.REDBLUE)
                R.id.custom_green_purple -> customCallback?.onThemeSelected(GeneralTheme.GREENPURPLE)
                R.id.custom_red_black -> customCallback?.onThemeSelected(GeneralTheme.REDBLACK)
            }
        }
    }

    interface Callback {
        fun onThemeSelected(themeName: String)
    }
}
