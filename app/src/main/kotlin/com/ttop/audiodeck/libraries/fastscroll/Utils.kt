package com.ttop.audiodeck.libraries.fastscroll

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.DrawableCompat

internal object Utils {

    @ColorInt
    fun getColorFromAttrRes(@AttrRes attrRes: Int, context: Context): Int {
        val colorStateList = getColorStateListFromAttrRes(attrRes, context)
        return colorStateList?.defaultColor ?: 0
    }

    fun getColorStateListFromAttrRes(@AttrRes attrRes: Int, context: Context): ColorStateList? {
        val a = context.obtainStyledAttributes(intArrayOf(attrRes))
        try {
            val resId = a.getResourceId(0, 0)
            if (resId != 0) {
                return AppCompatResources.getColorStateList(context, resId)
            }
            return a.getColorStateList(0)
        } finally {
            a.recycle()
        }
    }

    fun getGradientDrawableWithTintAttr(
        @DrawableRes drawableRes: Int,
        @AttrRes tintAttrRes: Int,
        context: Context
    ): Drawable? {
        var drawable = AppCompatResources.getDrawable(context, drawableRes)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1 && drawable is GradientDrawable) {
            drawable = DrawableCompat.wrap(drawable)
            drawable.setTintList(getColorStateListFromAttrRes(tintAttrRes, context))
        }
        return drawable
    }
}
