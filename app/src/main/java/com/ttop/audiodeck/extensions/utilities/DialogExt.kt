package com.ttop.audiodeck.extensions.utilities

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.resources.accentColor
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

fun Fragment.materialDialog(title: Int): MaterialAlertDialogBuilder {
    return if (BuildConfig.DEBUG) {
        MaterialAlertDialogBuilder(
            requireContext(),
            R.style.MaterialAlertDialogTheme
        )
    } else {
        MaterialAlertDialogBuilder(
            requireContext()
        )
    }.setTitle(title)
}

fun AlertDialog.centeredColorButtons(): AlertDialog {
    setOnShowListener {
        getButton(AlertDialog.BUTTON_POSITIVE).accentTextColor()
        getButton(AlertDialog.BUTTON_NEGATIVE).accentTextColor()
        getButton(AlertDialog.BUTTON_NEUTRAL).accentTextColor()
        withCenteredButtons()
    }
    return this
}

fun AlertDialog.withCenteredButtons() {
    val positive = getButton(AlertDialog.BUTTON_POSITIVE)
    val negative = getButton(AlertDialog.BUTTON_NEGATIVE)

    //Disable the material spacer view in case there is one
    val parent = positive.parent as? LinearLayout
    parent?.gravity = Gravity.CENTER_HORIZONTAL
    val leftSpacer = parent?.getChildAt(1)
    leftSpacer?.visibility = View.GONE

    //Force the default buttons to center
    val layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    layoutParams.weight = 1f
    layoutParams.gravity = Gravity.CENTER

    positive.layoutParams = layoutParams
    negative.layoutParams = layoutParams
}

fun Button.accentTextColor() {
    setTextColor(ContextCompat.getColor(context, R.color.m3_accent_color))
}

fun MaterialButton.elevatedAccentColor() {
    rippleColor = when (Preferences.generalTheme) {
        GeneralTheme.BLACK,
        GeneralTheme.AUTO-> {
            if (context.isNightMode) {
                ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.white))
            }else {
                ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.black))
            }
        }
        GeneralTheme.MD3 -> {
            ColorStateList.valueOf(context.accentColor())
        }
        else -> ColorStateList.valueOf(context.accentColor())
    }

    iconTint = when (Preferences.generalTheme) {
        GeneralTheme.BLACK,
        GeneralTheme.AUTO -> {
            if (context.isNightMode) {
                ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.white))
            }else {
                ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.black))
            }
        }
        GeneralTheme.MD3 -> {
            ColorStateList.valueOf(context.accentColor())
        }
        else -> ColorStateList.valueOf(context.accentColor())
    }

    strokeColor = iconTint
}