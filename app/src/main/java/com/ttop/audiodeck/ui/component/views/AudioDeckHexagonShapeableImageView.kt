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
import android.graphics.Path
import android.util.AttributeSet
import com.google.android.material.imageview.ShapeableImageView
import kotlin.math.cos
import kotlin.math.sin

class AudioDeckHexagonShapeableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ShapeableImageView(context, attrs, defStyleAttr) {

    private val hexagonPath = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        calculateHexagonPath(w.toFloat(), h.toFloat())
    }

    private fun calculateHexagonPath(width: Float, height: Float) {
        hexagonPath.reset()
        val centerX = width / 2
        val centerY = height / 2
        val radius = width.coerceAtMost(height) / 2

        // Math mapping out the 6 vertices of a flat-topped hexagon
        for (i in 0..5) {
            val angleRad = Math.toRadians((60 * i).toDouble())
            val x = centerX + radius * cos(angleRad).toFloat()
            val y = centerY + radius * sin(angleRad).toFloat()
            if (i == 0) {
                hexagonPath.moveTo(x, y)
            } else {
                hexagonPath.lineTo(x, y)
            }
        }
        hexagonPath.close()
    }

    override fun onDraw(canvas: Canvas) {
        if (!hexagonPath.isEmpty) {
            canvas.clipPath(hexagonPath) // Restrict standard drawing to the hexagon area
        }
        super.onDraw(canvas)
    }
}