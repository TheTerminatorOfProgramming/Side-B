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
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import androidx.core.content.res.ResourcesCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resolveColor
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.util.Preferences

class AlphabetIndexBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val allLetters = arrayOf(
        "#", "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
        "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z"
    )

    private var activeLetters: List<String> = allLetters.toList()

    private val normalTextSize: Float = if (resources.isTablet) 20f else 15f

    private val selectedTextSize: Float = if (resources.isTablet) 25f else 20f

    fun setAvailableLetters(letters: Set<String>) {
        activeLetters = allLetters.filter { it in letters }
        invalidate()
    }

    fun setAvailableItems(items: List<String>) {
        activeLetters = items
        invalidate()
    }

    fun setSelectedLetter(letter: String) {
        val index = activeLetters.indexOf(letter)
        if (selectedIndex != index) {
            selectedIndex = index
            invalidate()
        }
    }

    private val normalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, normalTextSize, context.resources.displayMetrics)
        textAlign = Paint.Align.CENTER
        color = context.resolveColor(androidx.appcompat.R.attr.colorControlHighlight)
        typeface = if (Preferences.isCustomFont) {
            try {
                ResourcesCompat.getFont(context, R.font.googlesansflex) ?: Typeface.DEFAULT
            } catch (_: Exception) {
                Typeface.DEFAULT
            }
        } else {
            Typeface.DEFAULT
        }
    }

    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, selectedTextSize, context.resources.displayMetrics)
        textAlign = Paint.Align.CENTER
        color = context.resolveColor(androidx.appcompat.R.attr.colorPrimary)
        typeface = if (Preferences.isCustomFont) {
            try {
                ResourcesCompat.getFont(context, R.font.googlesansflex_bold) ?: Typeface.DEFAULT_BOLD
            } catch (_: Exception) {
                Typeface.DEFAULT_BOLD
            }
        } else {
            Typeface.DEFAULT_BOLD
        }
        isFakeBoldText = true
    }

    private var selectedIndex = -1
    var onIndexChangedListener: ((String, Int) -> Unit)? = null
    var onTouchInteractionListener: ((Boolean) -> Unit)? = null

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (activeLetters.isEmpty()) return
        val height = height.toFloat()
        val width = width.toFloat()
        val singleHeight = height / activeLetters.size

        for (i in activeLetters.indices) {
            val text = activeLetters[i]
            val x = width / 2f
            val basePaint = if (i == selectedIndex) selectedPaint else normalPaint
            val textSizeSp = if (text.length > 2) {
                if (i == selectedIndex) selectedTextSize * 0.7f else normalTextSize * 0.7f
            } else {
                if (i == selectedIndex) selectedTextSize else normalTextSize
            }
            basePaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, textSizeSp, context.resources.displayMetrics)

            val y = singleHeight * (i + 1) - (singleHeight / 2f) - ((basePaint.descent() + basePaint.ascent()) / 2f)

            canvas.drawText(text, x, y, basePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (activeLetters.isEmpty()) return super.onTouchEvent(event)
        val y = event.y
        val singleHeight = height.toFloat() / activeLetters.size
        val index = (y / singleHeight).toInt().coerceIn(0, activeLetters.size - 1)

        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                isPressed = true
                if (selectedIndex != index) {
                    selectedIndex = index
                    invalidate()
                    performHapticFeedback()
                    onIndexChangedListener?.invoke(activeLetters[index], index)
                }
                onTouchInteractionListener?.invoke(true)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isPressed = false
                invalidate()
                onTouchInteractionListener?.invoke(false)
                performClick()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
