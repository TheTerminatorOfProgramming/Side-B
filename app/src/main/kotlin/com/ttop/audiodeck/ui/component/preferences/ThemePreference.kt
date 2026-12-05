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
import android.view.ViewGroup
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.ttop.audiodeck.R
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

    private val selectorIds = hashMapOf(
        GeneralTheme.MD3 to R.id.system_default_md3,
        GeneralTheme.AUTO to R.id.system_default,
        GeneralTheme.CUSTOM to R.id.custom
    )

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        // Disable ripple effect
        holder.itemView.background = null

        val generalTheme = Preferences.generalTheme

        widgetView = holder.findViewById(android.R.id.widget_frame)

        val toggleGroup = widgetView?.findViewById<MaterialButtonToggleGroup>(R.id.buttonGroup)
            ?: return

        toggleGroup.isBaselineAligned = false
        toggleGroup.clearOnButtonCheckedListeners()
        toggleGroup.check(generalTheme.let { selectorIds[it] ?: R.id.system_default_md3 })
        toggleGroup.addOnButtonCheckedListener(this@ThemePreference)

        for (i in 0 until toggleGroup.childCount) {
            val child = toggleGroup.getChildAt(i)
            if (child is MaterialButton) {
                // Enforce multi-line capabilities and normalize vertical margins
                child.isSingleLine = false
                child.maxLines = 2
                child.ellipsize = TextUtils.TruncateAt.END
                (child.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
                    if (lp.topMargin != 0 || lp.bottomMargin != 0) {
                        lp.topMargin = 0
                        lp.bottomMargin = 0
                        child.layoutParams = lp
                    }
                }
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
                R.id.custom -> customCallback?.onThemeSelected(GeneralTheme.CUSTOM)
            }
        }
    }

    interface Callback {
        fun onThemeSelected(themeName: String)
    }
}
