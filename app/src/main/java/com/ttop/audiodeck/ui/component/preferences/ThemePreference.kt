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
import androidx.core.content.ContextCompat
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
        GeneralTheme.MD3_FULL to R.id.system_default_md3_full,
        GeneralTheme.MD3_PARTIAL to R.id.system_default_md3_partial,
        GeneralTheme.BLACK to R.id.system_default_black,
        GeneralTheme.AUTO to R.id.system_default_black,
    )

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        // Disable ripple effect
        holder.itemView.background = null

        widgetView = holder.findViewById(android.R.id.widget_frame)
        val toggleGroup =  widgetView?.findViewById<MaterialButtonToggleGroup>(R.id.buttonGroup)
        toggleGroup?.apply {
            check(Preferences.generalTheme.let { selectorIds[it] ?: R.id.system_default_black })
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

        val blackButton = widgetView?.findViewById<MaterialButton>(R.id.system_default_black)

        blackButton?.text = if (Preferences.isBlackThemeOverriden) {
            ContextCompat.getString(context, R.string.follow_system)
        }else{
            ContextCompat.getString(context, R.string.follow_system_black)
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
                R.id.system_default_black -> customCallback?.onThemeSelected(if (Preferences.isBlackThemeOverriden) {
                    GeneralTheme.AUTO
                }else{
                    GeneralTheme.BLACK
                })
                R.id.system_default_md3_partial -> customCallback?.onThemeSelected(GeneralTheme.MD3_PARTIAL)
                R.id.system_default_md3_full -> customCallback?.onThemeSelected(GeneralTheme.MD3_FULL)
            }
        }
    }

    interface Callback {
        fun onThemeSelected(themeName: String)
    }
}
