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

import android.animation.Animator
import android.content.Context
import android.util.AttributeSet
import com.google.android.material.slider.Slider
/**
 * @author Christians M. A. (mardous)
 */
class AnimSlider @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = com.google.android.material.R.attr.sliderStyle) :
    Slider(context, attrs, defStyleAttr) {

    private var progressAnimator: Animator? = null

    var isDragging: Boolean = false
        private set

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        addOnSliderTouchListener(onSliderTouchListener)
    }

    override fun onDetachedFromWindow() {
        removeOnSliderTouchListener(onSliderTouchListener)
        super.onDetachedFromWindow()
    }

    override fun setValueFrom(valueFrom: Float) {
        cancelAnimation()
        super.setValueFrom(valueFrom)
    }

    override fun setValueTo(valueTo: Float) {
        cancelAnimation()
        super.setValueTo(valueTo)
    }

    private fun cancelAnimation() {
        progressAnimator?.cancel()
        progressAnimator = null
    }

    private val onSliderTouchListener = object : OnSliderTouchListener {
        override fun onStartTrackingTouch(slider: Slider) {
            isDragging = true
            cancelAnimation()
        }

        override fun onStopTrackingTouch(slider: Slider) {
            isDragging = false
        }
    }
}