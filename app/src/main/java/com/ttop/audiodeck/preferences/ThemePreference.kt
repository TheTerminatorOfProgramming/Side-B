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

package com.ttop.audiodeck.preferences

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.view.View
import android.widget.CheckedTextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.google.android.material.card.MaterialCardView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.resources.accentColor
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class ThemePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle
) : Preference(context, attrs, defStyleAttr), View.OnClickListener {

    var customCallback: Callback? = null
    private var widgetView: View? = null
    private val selectorIds = hashMapOf(
        GeneralTheme.MD3_FULL to R.id.system_default_md3_full,
        GeneralTheme.MD3_PARTIAL to R.id.system_default_md3_partial,
        GeneralTheme.BLACK to R.id.system_default_black,
        GeneralTheme.AUTO to R.id.system_default
    )

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.itemView.background = null

        val selectedTheme = Preferences.generalTheme
        widgetView = holder.findViewById(android.R.id.widget_frame)
        selectorIds.forEach { (theme, id) ->
            val textView = holder.findViewById(id) as CheckedTextView
            textView.setOnClickListener(this)
            textView.isChecked = (theme == selectedTheme)

            if (textView.isChecked) {
                textView.setTextAppearance(R.style.BoldText)
                textView.checkMarkDrawable = ContextCompat.getDrawable(context, R.drawable.ic_check_24dp)

            }else {
                textView.setTextAppearance(R.style.NormalText)
                textView.checkMarkDrawable = null
            }
        }

        val card = holder.findViewById(R.id.card) as MaterialCardView
        card.strokeColor = context.primaryColor()
    }

    override fun onPrepareForRemoval() {
        super.onPrepareForRemoval()
        customCallback = null
        widgetView = null
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.system_default -> customCallback?.onThemeSelected(GeneralTheme.AUTO)
            R.id.system_default_black -> customCallback?.onThemeSelected(GeneralTheme.BLACK)
            R.id.system_default_md3_partial -> customCallback?.onThemeSelected(GeneralTheme.MD3_PARTIAL)
            R.id.system_default_md3_full -> customCallback?.onThemeSelected(GeneralTheme.MD3_FULL)
        }
    }

    interface Callback {
        fun onThemeSelected(themeName: String)
    }
}
