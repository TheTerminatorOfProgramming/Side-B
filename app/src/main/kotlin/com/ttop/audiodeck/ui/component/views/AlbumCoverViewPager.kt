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
package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.viewpager.widget.ViewPager

/**
 * @author Christians M. A. (mardous)
 */
class AlbumCoverViewPager @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    ViewPager(context, attrs) {
    private var allowSwiping = false

    init {
        setAllowSwiping(true)
    }

    fun setAllowSwiping(allowSwiping: Boolean) {
        this.allowSwiping = allowSwiping
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (allowSwiping) {
            if (ev.action == MotionEvent.ACTION_UP) {
                performClick()
            }
            return super.onTouchEvent(ev)
        }
        if (ev.action == MotionEvent.ACTION_UP) {
            performClick()
        }
        return true
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }
}
