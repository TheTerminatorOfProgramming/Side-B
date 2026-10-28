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
import android.util.AttributeSet
import android.widget.Button
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.ttop.audiodeck.R

/**
 * @author Christians M. A. (mardous)
 */
class TwoButtonPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle,
    defStyleRes: Int = 0
) : Preference(context, attrs, defStyleAttr, defStyleRes) {

    interface OnButtonPressedListener {
        fun onButtonPressed()
    }

    private var button0: Button? = null
    private var button1: Button? = null
    private var listener0: OnButtonPressedListener? = null
    private var listener1: OnButtonPressedListener? = null

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        button0 = holder.findViewById(R.id.button0) as? Button
        button0?.setOnClickListener {
            listener0?.onButtonPressed()
        }

        button1 = holder.findViewById(R.id.button1) as? Button
        button1?.setOnClickListener {
            listener1?.onButtonPressed()
        }
    }

    override fun onDetached() {
        super.onDetached()
        button0 = null
        listener0 = null
        button1 = null
        listener1 = null
    }

    fun setButton0PressedListener(listener: OnButtonPressedListener) {
        this.listener0 = listener
    }

    fun setButton1PressedListener(listener: OnButtonPressedListener) {
        this.listener1 = listener
    }
}
