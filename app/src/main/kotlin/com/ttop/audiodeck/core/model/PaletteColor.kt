package com.ttop.audiodeck.core.model

import android.content.Context
import com.ttop.audiodeck.core.model.theme.CustomThemeColorOverlay
import com.ttop.audiodeck.extensions.resolveColor
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.resolveHighlightColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.resources.withAlpha
import com.ttop.audiodeck.ui.component.views.PlaceholderDrawable
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

class PaletteColor(
    val backgroundColor: Int,
    val primaryColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int,
    val topEdgeColor: Int = backgroundColor
) {
    val highlightColor: Int
        get() = resolveHighlightColor(backgroundColor, primaryColor, primaryTextColor, secondaryTextColor)

    companion object {
        fun errorColor(context: Context): PaletteColor {
            val (backgroundColor, foregroundColor) = when (Preferences.generalTheme) {
                GeneralTheme.ALBUM_ART -> {
                    val activePalette = Preferences.lastCachedPalette
                    val bg = activePalette?.backgroundColor
                        ?: context.surfaceColor().takeIf { it != 0 }
                        ?: context.resolveColor(PlaceholderDrawable.BACKGROUND_COLOR)
                    val fg = activePalette?.primaryTextColor
                        ?: context.primaryColor().takeIf { it != 0 }
                        ?: context.resolveColor(PlaceholderDrawable.FOREGROUND_COLOR)
                    bg to fg
                }

                GeneralTheme.CUSTOM -> {
                    val bg = CustomThemeColorOverlay.resolveStoredColor(context, Preferences.customColorSurface)
                    val fg = CustomThemeColorOverlay.resolveStoredColor(context, Preferences.customColorPrimary)
                    bg to fg
                }

                else -> {
                    context.resolveColor(PlaceholderDrawable.BACKGROUND_COLOR) to
                        context.resolveColor(PlaceholderDrawable.FOREGROUND_COLOR)
                }
            }
            return PaletteColor(
                backgroundColor = backgroundColor,
                primaryColor = foregroundColor,
                primaryTextColor = foregroundColor,
                secondaryTextColor = foregroundColor.withAlpha(0.75f)
            )
        }
    }
}