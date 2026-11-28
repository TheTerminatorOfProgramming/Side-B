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
import android.content.res.TypedArray
import android.util.AttributeSet
import android.util.TypedValue
import androidx.annotation.FontRes
import com.google.android.material.textview.MaterialTextView
import com.ttop.audiodeck.R
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import androidx.core.content.withStyledAttributes

class BaselineGridTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle
) : MaterialTextView(context, attrs, defStyleAttr) {
    private val fourDip: Float

    private var extraBottomPadding = 0

    private var extraTopPadding = 0

    @FontRes
    private var fontResId = 0

    private var lineHeightHint = 0f

    private var lineHeightMultiplierHint = 1f

    private var maxLinesByHeight = false

    init {
        context.withStyledAttributes(attrs, R.styleable.BaselineGridTextView, defStyleAttr, 0) {

            // first check TextAppearance for line height & font attributes
            if (hasValue(R.styleable.BaselineGridTextView_android_textAppearance)) {
                val textAppearanceId =
                    getResourceId(
                        R.styleable.BaselineGridTextView_android_textAppearance,
                        android.R.style.TextAppearance
                    )
                context.withStyledAttributes(textAppearanceId, R.styleable.BaselineGridTextView) {
                    parseTextAttrs(this)
                }
            }

            // then check view attrs
            parseTextAttrs(this)
            maxLinesByHeight = getBoolean(R.styleable.BaselineGridTextView_maxLinesByHeight, false)
        }

        fourDip =
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 4f, resources.displayMetrics
            )
        computeLineHeight()
    }

    override fun getCompoundPaddingBottom(): Int {
        // include extra padding to make the height a multiple of 4dp
        return super.getCompoundPaddingBottom() + extraBottomPadding
    }

    override fun getCompoundPaddingTop(): Int {
        // include extra padding to place the first line's baseline on the grid
        return super.getCompoundPaddingTop() + extraTopPadding
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        extraTopPadding = 0
        extraBottomPadding = 0
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        var height = measuredHeight
        height += ensureBaselineOnGrid()
        height += ensureHeightGridAligned(height)
        setMeasuredDimension(measuredWidth, height)
        checkMaxLines(height, MeasureSpec.getMode(heightMeasureSpec))
    }

    /**
     * When measured with an exact height, text can be vertically clipped mid-line. Prevent this by
     * setting the `maxLines` property based on the available space.
     */
    private fun checkMaxLines(height: Int, heightMode: Int) {
        if (!maxLinesByHeight || heightMode != MeasureSpec.EXACTLY) {
            return
        }

        val textHeight = height - compoundPaddingTop - compoundPaddingBottom
        val completeLines = floor(textHeight.toDouble() / lineHeight).toInt()
        setMaxLines(completeLines)
    }

    /**
     * Ensures line height is a multiple of 4dp.
     */
    private fun computeLineHeight() {
        val fm = paint.getFontMetrics()
        val fontHeight = abs(fm.ascent - fm.descent) + fm.leading
        val desiredLineHeight =
            if (lineHeightHint > 0) lineHeightHint else lineHeightMultiplierHint * fontHeight

        val baselineAlignedLineHeight =
            ((fourDip * ceil((desiredLineHeight / fourDip).toDouble()).toFloat()) + 0.5f).toInt()
        setLineSpacing(baselineAlignedLineHeight - fontHeight, 1f)
    }

    /**
     * Ensure that the first line of text sits on the 4dp grid.
     */
    private fun ensureBaselineOnGrid(): Int {
        val baseline = getBaseline().toFloat()
        val gridAlign = baseline % fourDip
        if (gridAlign != 0f) {
            extraTopPadding = (fourDip - ceil(gridAlign.toDouble())).toInt()
        }
        return extraTopPadding
    }

    /**
     * Ensure that height is a multiple of 4dp.
     */
    private fun ensureHeightGridAligned(height: Int): Int {
        val gridOverhang = height % fourDip
        if (gridOverhang != 0f) {
            extraBottomPadding = (fourDip - ceil(gridOverhang.toDouble())).toInt()
        }
        return extraBottomPadding
    }

    private fun parseTextAttrs(a: TypedArray) {
        if (a.hasValue(R.styleable.BaselineGridTextView_lineHeightMultiplierHint)) {
            lineHeightMultiplierHint =
                a.getFloat(R.styleable.BaselineGridTextView_lineHeightMultiplierHint, 1f)
        }
        if (a.hasValue(R.styleable.BaselineGridTextView_lineHeightHint)) {
            lineHeightHint =
                a.getDimensionPixelSize(R.styleable.BaselineGridTextView_lineHeightHint, 0)
                    .toFloat()
        }
        if (a.hasValue(R.styleable.BaselineGridTextView_android_fontFamily)) {
            fontResId = a.getResourceId(R.styleable.BaselineGridTextView_android_fontFamily, 0)
        }
    }
}
