package com.ttop.audiodeck.core.model

import android.content.Context
import com.ttop.audiodeck.extensions.resolveColor
import com.ttop.audiodeck.extensions.resources.resolveHighlightColor
import com.ttop.audiodeck.extensions.resources.withAlpha
import com.ttop.audiodeck.ui.component.views.PlaceholderDrawable

class PaletteColor(
    val backgroundColor: Int,
    val primaryColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int
) {
    val highlightColor: Int
        get() = resolveHighlightColor(backgroundColor, primaryColor, primaryTextColor, secondaryTextColor)
    companion object {
        fun errorColor(context: Context): PaletteColor {
            val backgroundColor = context.resolveColor(PlaceholderDrawable.BACKGROUND_COLOR)
            val foregroundColor = context.resolveColor(PlaceholderDrawable.FOREGROUND_COLOR)
            return PaletteColor(
                backgroundColor = backgroundColor,
                primaryColor = foregroundColor,
                primaryTextColor = foregroundColor,
                secondaryTextColor = foregroundColor.withAlpha(0.75f)
            )
        }
    }
}