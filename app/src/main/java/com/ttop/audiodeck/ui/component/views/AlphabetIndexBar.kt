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
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.ttop.audiodeck.extensions.resolveColor
import com.ttop.audiodeck.extensions.resources.performHapticFeedback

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

    fun setAvailableLetters(letters: Set<String>) {
        activeLetters = allLetters.filter { it in letters }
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
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 15f, context.resources.displayMetrics)
        textAlign = Paint.Align.CENTER
        color = context.resolveColor(android.R.attr.textColorSecondary, ContextCompat.getColor(context, android.R.color.darker_gray))
        typeface = Typeface.DEFAULT
    }

    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 20f, context.resources.displayMetrics)
        textAlign = Paint.Align.CENTER
        color = context.resolveColor(androidx.appcompat.R.attr.colorPrimary, ContextCompat.getColor(context, android.R.color.holo_blue_dark))
        typeface = Typeface.DEFAULT_BOLD
        isFakeBoldText = true
    }

    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 24f, context.resources.displayMetrics)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = context.resolveColor(com.google.android.material.R.attr.colorSurface, Color.DKGRAY)
    }

    private val bubbleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = context.resolveColor(androidx.appcompat.R.attr.colorPrimary, Color.BLUE)
    }

    private val bubbleRect = RectF()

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
            val x = width / 2f
            val paintToUse = if (i == selectedIndex) selectedPaint else normalPaint
            val y = singleHeight * (i + 1) - (singleHeight / 2f) - ((paintToUse.descent() + paintToUse.ascent()) / 2f)

            canvas.drawText(activeLetters[i], x, y, paintToUse)
        }

        // Draw popup bubble if touching or scrolling and showPopupText is true
        if (selectedIndex in activeLetters.indices && (isPressed)) {
            val letter = activeLetters[selectedIndex]
            val centerY = singleHeight * (selectedIndex + 1) - (singleHeight / 2f)

            val bubbleSize = 100f
            val bubbleLeft = width - 120f - bubbleSize
            val bubbleTop = (centerY - bubbleSize / 2f).coerceIn(0f, height - bubbleSize)
            bubbleRect.set(bubbleLeft, bubbleTop, bubbleLeft + bubbleSize, bubbleTop + bubbleSize)

            canvas.drawRoundRect(bubbleRect, 20f, 20f, bubblePaint)
            canvas.drawRoundRect(bubbleRect, 20f, 20f, bubbleStrokePaint)

            val textY = bubbleRect.top + (bubbleRect.height() / 2f) - ((popupPaint.descent() + popupPaint.ascent()) / 2f)
            popupPaint.color = context.resolveColor(androidx.appcompat.R.attr.colorPrimary, Color.WHITE)
            canvas.drawText(letter, bubbleRect.centerX(), textY, popupPaint)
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
