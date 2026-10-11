package com.ttop.audiodeck.libraries.fastscroll

import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.util.Consumer
import com.ttop.audiodeck.R

object PopupStyles {

    val DEFAULT: Consumer<TextView> = Consumer { popupView ->
        val resources = popupView.resources
        val minimumSize = resources.getDimensionPixelSize(R.dimen.afs_popup_min_size)
        popupView.minimumWidth = minimumSize
        popupView.minimumHeight = minimumSize
        val layoutParams = popupView.layoutParams as FrameLayout.LayoutParams
        layoutParams.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        layoutParams.marginEnd = resources.getDimensionPixelOffset(R.dimen.afs_popup_margin_end)
        popupView.layoutParams = layoutParams
        val context = popupView.context
        popupView.background = AutoMirrorDrawable(
            Utils.getGradientDrawableWithTintAttr(
                R.drawable.afs_popup_background, android.R.attr.colorControlActivated, context
            )!!
        )
        popupView.ellipsize = TextUtils.TruncateAt.MIDDLE
        popupView.gravity = Gravity.CENTER
        popupView.includeFontPadding = false
        popupView.isSingleLine = true
        popupView.setTextColor(
            Utils.getColorFromAttrRes(com.google.android.material.R.attr.colorSurface, context)
        )
        popupView.setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            resources.getDimensionPixelSize(R.dimen.afs_popup_text_size).toFloat()
        )
    }

    val MD2: Consumer<TextView> = Consumer { popupView ->
        val resources = popupView.resources
        popupView.minimumWidth = resources.getDimensionPixelSize(R.dimen.afs_md2_popup_min_width)
        popupView.minimumHeight = resources.getDimensionPixelSize(R.dimen.afs_md2_popup_min_height)
        val layoutParams = popupView.layoutParams as FrameLayout.LayoutParams
        layoutParams.gravity = Gravity.CENTER_HORIZONTAL or Gravity.TOP
        layoutParams.marginEnd = resources.getDimensionPixelOffset(R.dimen.afs_md2_popup_margin_end)
        popupView.layoutParams = layoutParams
        val context = popupView.context
        popupView.background = Md2PopupBackground(context)
        popupView.elevation = resources.getDimensionPixelOffset(R.dimen.afs_md2_popup_elevation).toFloat()
        popupView.ellipsize = TextUtils.TruncateAt.MIDDLE
        popupView.gravity = Gravity.CENTER
        popupView.includeFontPadding = false
        popupView.isSingleLine = true
        popupView.setTextColor(
            Utils.getColorFromAttrRes(com.google.android.material.R.attr.colorSurface, context)
        )
        popupView.setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            resources.getDimensionPixelSize(R.dimen.afs_md2_popup_text_size).toFloat()
        )
    }
}
