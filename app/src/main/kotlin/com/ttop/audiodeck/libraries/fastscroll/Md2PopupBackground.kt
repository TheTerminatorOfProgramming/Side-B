package com.ttop.audiodeck.libraries.fastscroll

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import androidx.core.graphics.drawable.DrawableCompat
import com.ttop.audiodeck.R

internal class Md2PopupBackground(context: Context) : Drawable() {

    private val paint: Paint = Paint().apply {
        isAntiAlias = true
        color = Utils.getColorFromAttrRes(android.R.attr.colorControlActivated, context)
        style = Paint.Style.FILL
    }
    private val paddingStart: Int
    private val paddingEnd: Int

    private val path = Path()
    private val tempMatrix = Matrix()

    init {
        val resources = context.resources
        paddingStart = resources.getDimensionPixelOffset(R.dimen.afs_md2_popup_padding_start)
        paddingEnd = resources.getDimensionPixelOffset(R.dimen.afs_md2_popup_padding_end)
    }

    override fun draw(canvas: Canvas) {
        canvas.drawPath(path, paint)
    }

    override fun onLayoutDirectionChanged(layoutDirection: Int): Boolean {
        updatePath()
        return true
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    override fun isAutoMirrored(): Boolean = true

    private fun needMirroring(): Boolean {
        return DrawableCompat.getLayoutDirection(this) == View.LAYOUT_DIRECTION_RTL
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun onBoundsChange(bounds: Rect) {
        updatePath()
    }

    private fun updatePath() {
        path.reset()

        val bounds = bounds
        val widthFloat = bounds.width().toFloat()
        val heightFloat = bounds.height().toFloat()
        val r = heightFloat / 2f
        val sqrt2 = Math.sqrt(2.0).toFloat()
        val adjustedWidth = maxOf(r + sqrt2 * r, widthFloat)
        pathArcTo(path, r, r, r, 90f, 180f)
        val o1X = adjustedWidth - sqrt2 * r
        pathArcTo(path, o1X, r, r, -90f, 45f)
        val r2 = r / 5f
        val o2X = adjustedWidth - sqrt2 * r2
        pathArcTo(path, o2X, r, r2, -45f, 90f)
        pathArcTo(path, o1X, r, r, 45f, 45f)
        path.close()

        if (needMirroring()) {
            tempMatrix.setScale(-1f, 1f, adjustedWidth / 2f, 0f)
        } else {
            tempMatrix.reset()
        }
        tempMatrix.postTranslate(bounds.left.toFloat(), bounds.top.toFloat())
        path.transform(tempMatrix)
    }

    override fun getPadding(padding: Rect): Boolean {
        if (needMirroring()) {
            padding.set(paddingEnd, 0, paddingStart, 0)
        } else {
            padding.set(paddingStart, 0, paddingEnd, 0)
        }
        return true
    }

    override fun getOutline(outline: Outline) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !path.isConvex) {
            super.getOutline(outline)
            return
        }
        outline.setConvexPath(path)
    }

    companion object {
        private fun pathArcTo(path: Path, centerX: Float, centerY: Float, radius: Float, startAngle: Float, sweepAngle: Float) {
            path.arcTo(centerX - radius, centerY - radius, centerX + radius, centerY + radius, startAngle, sweepAngle, false)
        }
    }
}
