/*
 * Copyright 2019 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.ttop.audiodeck.libraries.fastscroll

import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.util.Consumer
import com.ttop.audiodeck.R
import java.util.Objects

object PopupStyles {
    var DEFAULT: Consumer<TextView?> = Consumer { popupView: TextView? ->
        val resources = popupView!!.getResources()
        val minimumSize = resources.getDimensionPixelSize(R.dimen.afs_popup_min_size)
        popupView.setMinimumWidth(minimumSize)
        popupView.setMinimumHeight(minimumSize)
        val layoutParams = popupView.getLayoutParams() as FrameLayout.LayoutParams
        layoutParams.gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
        layoutParams.setMarginEnd(resources.getDimensionPixelOffset(R.dimen.afs_popup_margin_end))
        popupView.setLayoutParams(layoutParams)
        val context = popupView.getContext()
        popupView.setBackground(
            AutoMirrorDrawable(
                Objects.requireNonNull<Drawable?>(
                    Utils.getGradientDrawableWithTintAttr(
                        R.drawable.afs_popup_background,
                        android.R.attr.colorControlActivated,
                        context
                    )
                )
            )
        )
        popupView.setEllipsize(TextUtils.TruncateAt.MIDDLE)
        popupView.setGravity(Gravity.CENTER)
        popupView.setIncludeFontPadding(false)
        popupView.setSingleLine(true)
        popupView.setTextColor(
            Utils.getColorFromAttrRes(
                com.google.android.material.R.attr.colorSurface,
                context
            )
        )
        popupView.setTextSize(
            TypedValue.COMPLEX_UNIT_PX, resources.getDimensionPixelSize(
                R.dimen.afs_popup_text_size
            ).toFloat()
        )
    }

    var MD2: Consumer<TextView?> = Consumer { popupView: TextView? ->
        val resources = popupView!!.getResources()
        popupView.setMinimumWidth(
            resources.getDimensionPixelSize(
                R.dimen.afs_md2_popup_min_width
            )
        )
        popupView.setMinimumHeight(
            resources.getDimensionPixelSize(
                R.dimen.afs_md2_popup_min_height
            )
        )
        val layoutParams = popupView.getLayoutParams() as FrameLayout.LayoutParams
        layoutParams.gravity = Gravity.CENTER_HORIZONTAL or Gravity.TOP
        layoutParams.setMarginEnd(
            resources.getDimensionPixelOffset(
                R.dimen.afs_md2_popup_margin_end
            )
        )
        popupView.setLayoutParams(layoutParams)
        val context = popupView.getContext()
        popupView.setBackground(Md2PopupBackground(context))
        popupView.setElevation(
            resources.getDimensionPixelOffset(R.dimen.afs_md2_popup_elevation).toFloat()
        )
        popupView.setEllipsize(TextUtils.TruncateAt.MIDDLE)
        popupView.setGravity(Gravity.CENTER)
        popupView.setIncludeFontPadding(false)
        popupView.setSingleLine(true)
        popupView.setTextColor(
            Utils.getColorFromAttrRes(
                com.google.android.material.R.attr.colorSurface,
                context
            )
        )
        popupView.setTextSize(
            TypedValue.COMPLEX_UNIT_PX, resources.getDimensionPixelSize(
                R.dimen.afs_md2_popup_text_size
            ).toFloat()
        )
    }
}
