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

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import kotlin.random.Random

/**
 * A native Drawable progress representation of audio amplitude bars,
 * designed to work identically to SquigglyProgress inside a standard Android SeekBar.
 */
class WaveformProgress : Drawable() {

    private val playedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    var progressColor: Int = Color.WHITE
        set(value) {
            field = value
            playedPaint.color = value
            invalidateSelf()
        }

    var waveColor: Int = Color.argb(100, 255, 255, 255)
        set(value) {
            field = value
            wavePaint.color = value
            invalidateSelf()
        }

    private val samples = List(45) { Random.nextFloat() * 0.8f + 0.2f }

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        if (width <= 0f || height <= 0f) return

        val progress = level.toFloat() / 10000f
        val progressX = width * progress.coerceIn(0f, 1f)

        val totalBars = samples.size
        val density = canvas.density.toFloat() / 160f
        val barWidth = 4f * density
        val barGap = 3f * density
        val barRadius = 2f * density

        val computedBarWidth = ((width - (barGap * (totalBars - 1))) / totalBars).coerceAtLeast(barWidth)

        samples.forEachIndexed { index, amplitude ->
            val barX = index * (computedBarWidth + barGap)
            if (barX > width) return@forEachIndexed

            val barHeight = (amplitude.coerceIn(0.05f, 1f) * height).coerceAtLeast(6f)
            val barY = (height - barHeight) / 2f

            val isPlayed = barX <= progressX
            val paint = if (isPlayed) playedPaint else wavePaint

            canvas.drawRoundRect(
                RectF(barX, barY, barX + computedBarWidth, barY + barHeight),
                barRadius,
                barRadius,
                paint
            )
        }
    }

    override fun onLevelChange(level: Int): Boolean {
        invalidateSelf()
        return true
    }

    override fun setAlpha(alpha: Int) {
        playedPaint.alpha = alpha
        wavePaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        playedPaint.colorFilter = colorFilter
        wavePaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
