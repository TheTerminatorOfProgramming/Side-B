/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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
import android.widget.SeekBar
import android.widget.TextView
import androidx.preference.PreferenceViewHolder
import androidx.preference.SeekBarPreference
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R

/**
 * A custom [SeekBarPreference] that automatically appends a seconds (" s") suffix to the
 * displayed value TextView as the user adjusts the slider in real-time without causing adapter rebind jumps or scrolling.
 */
class CrossfadeSeekBarPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.seekBarPreferenceStyle,
    defStyleRes: Int = 0
) : SeekBarPreference(context, attrs, defStyleAttr, defStyleRes) {

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)

        // Prevent focus changes from triggering RecyclerView child focus scrolling/jumping
        holder.itemView.isFocusable = false
        holder.itemView.isFocusableInTouchMode = false

        val tv = holder.findViewById(R.id.seekbar_value) as? TextView
        val seekBar = holder.findViewById(androidx.preference.R.id.seekbar) as? SeekBar

        if (tv != null && seekBar != null) {
            val currentVal = value
            tv.text = "$currentVal s"

            seekBar.isClickable = true
            seekBar.isFocusable = false
            seekBar.isFocusableInTouchMode = false

            seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val actualValue = progress + min
                        tv.text = "$actualValue s"
                    }
                }

                override fun onStartTrackingTouch(sb: SeekBar) {
                    sb.disallowAllParentInterception(true)
                }

                override fun onStopTrackingTouch(sb: SeekBar) {
                    sb.disallowAllParentInterception(false)
                    value = sb.progress + min
                }
            })
        }
    }

    private fun android.view.View.disallowAllParentInterception(disallow: Boolean) {
        var p = parent
        while (p != null) {
            p.requestDisallowInterceptTouchEvent(disallow)
            if (p is RecyclerView) {
                p.isNestedScrollingEnabled = !disallow
            }
            p = p.parent
        }
    }
}
