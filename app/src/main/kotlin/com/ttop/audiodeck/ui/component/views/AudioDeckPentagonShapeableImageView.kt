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
import android.util.AttributeSet
import android.graphics.Path
import com.google.android.material.imageview.ShapeableImageView
import androidx.core.graphics.withClip


class AudioDeckPentagonShapeableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ShapeableImageView(context, attrs, defStyleAttr) {

    private val clipPath = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        val width = w.toFloat()
        val height = h.toFloat()

        clipPath.reset()

        // Define the 5 vertices of the pentagon (Flat side on the bottom)
        // Top Point
        clipPath.moveTo(width / 2f, 0f)
        // Top Right Point
        clipPath.lineTo(width, height * 0.382f)
        // Bottom Right Point
        clipPath.lineTo(width * 0.812f, height)
        // Bottom Left Point (Flat bottom edge connects this and previous point)
        clipPath.lineTo(width * 0.188f, height)
        // Top Left Point
        clipPath.lineTo(0f, height * 0.382f)

        clipPath.close()
    }

    override fun onDraw(canvas: Canvas) {
        // Clip the canvas to the pentagon path before drawing the image
        canvas.withClip(clipPath) {
            super.onDraw(canvas)
        }
    }
}