package com.ttop.audiodeck.extensions.utilities

import android.content.res.ColorStateList
import com.google.android.material.button.MaterialButton
import com.ttop.audiodeck.extensions.resources.primaryColor

fun MaterialButton.elevatedAccentColor() {
    rippleColor = ColorStateList.valueOf(context.primaryColor())
    iconTint = ColorStateList.valueOf(context.primaryColor())
    strokeColor = iconTint
}