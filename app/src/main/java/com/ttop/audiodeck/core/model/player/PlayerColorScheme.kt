/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.core.model.player

import android.content.Context
import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.kyant.m3color.hct.Hct
import com.kyant.m3color.scheme.SchemeContent
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.resources.*
import com.ttop.audiodeck.extensions.systemContrast
import com.ttop.audiodeck.ui.component.compose.color.onThis
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.text.toDouble
import androidx.core.graphics.toColorInt

typealias PlayerColorSchemeMode = PlayerColorScheme.Mode

typealias PlayerColorSchemeList = List<PlayerColorSchemeMode>

/**
 * Represents a cohesive set of UI colors tailored for the audio player interface.
 *
 * The color scheme is responsible for harmonizing media-derived colors (e.g. from album art)
 * with the app's current theme to achieve a visually pleasing and accessible appearance.
 * It ensures legibility, proper contrast, and consistency with Material Design principles.
 *
 * @property surfaceColor The background color used for player surfaces.
 * @property emphasisColor A visually prominent color used for highlights and accents.
 * @property primaryTextColor Main color used for text and foreground content.
 * @property secondaryTextColor Subtle color for less prominent text content.
 * @property primaryControlColor Color used for primary control icons and buttons (defaults to [primaryTextColor]).
 * @property secondaryControlColor Color used for secondary control elements (defaults to [secondaryTextColor]).
 *
 * @author Christians Martínez Alvarado (mardous)
 */
@Immutable
data class PlayerColorScheme(
    val mode: Mode,
    val appThemeToken: AppThemeToken,
    val blurToken: BlurToken,
    val shadowToken: ShadowToken,
    @param:ColorInt val surfaceColor: Int,
    @param:ColorInt val emphasisColor: Int,
    @param:ColorInt val primaryTextColor: Int,
    @param:ColorInt val secondaryTextColor: Int,
    @param:ColorInt val toolbarColor: Int,
    @param:ColorInt val playButtonColor: Int,
    @param:ColorInt val primaryControlColor: Int = primaryTextColor,
    @param:ColorInt val secondaryControlColor: Int = secondaryTextColor
) {

    val primary = androidx.compose.ui.graphics.Color(emphasisColor)
    val onPrimary = androidx.compose.ui.graphics.Color(emphasisColor).onThis()
    val surface = androidx.compose.ui.graphics.Color(surfaceColor)
    val onSurface = androidx.compose.ui.graphics.Color(primaryTextColor)
    val onSurfaceVariant = androidx.compose.ui.graphics.Color(secondaryTextColor)

    enum class Mode(
        @param:StringRes val titleRes: Int,
        @param:StringRes val descriptionRes: Int,
        val preferredAnimDuration: Long = 0
    ) {
        AppTheme(
            R.string.player_color_mode_app_theme_title,
            R.string.player_color_mode_app_theme_description
        ),
        Blur(
            R.string.player_color_mode_blur_title,
            R.string.player_color_mode_blur_description
        ),
        VibrantColor(
            R.string.player_color_mode_vibrant_color_title,
            R.string.player_color_mode_vibrant_color_description
        ),
        VibrantGradient(
            R.string.player_color_mode_vibrant_gradient_title,
            R.string.player_color_mode_vibrant_gradient_description
        )
    }

    class BlurToken(val isBlur: Boolean, val blurRadius: Float) {
        companion object {
            val None = BlurToken(isBlur = false, blurRadius = 0f)
        }
    }

    class ShadowToken(val isShadow: Boolean) {
        companion object {
            val None = ShadowToken(isShadow = false)
        }
    }

    class AppThemeToken(private val isDark: Boolean) {
        fun isValid(context: Context): Boolean {
            return context.isNightMode == isDark  && Preferences.generalTheme == GeneralTheme.UNUSED
        }

        companion object {
            val None = AppThemeToken(isDark = false)
        }
    }

    companion object {

        val Unspecified = PlayerColorScheme(
            mode = Mode.VibrantColor,
            appThemeToken = AppThemeToken.None,
            blurToken = BlurToken.None,
            shadowToken = ShadowToken.None,
            surfaceColor = Color.TRANSPARENT,
            emphasisColor = Color.TRANSPARENT,
            toolbarColor = Color.TRANSPARENT,
            playButtonColor = Color.TRANSPARENT,
            primaryTextColor = Color.TRANSPARENT,
            secondaryTextColor = Color.TRANSPARENT
        )

        /**
         * Returns a default color scheme based on the current app theme.
         *
         * It retrieves standard theme attributes such as primary color, text color, etc.
         *
         * @param context Context used to resolve theme attributes.
         * @return A [PlayerColorScheme] derived from theme defaults.
         */
        fun themeColorScheme(context: Context, mode: Mode = Mode.AppTheme): PlayerColorScheme {
            val primaryTextColor = context.textColorPrimary()
            val controlColor = context.onSurfaceColor().takeUnless { it == Color.TRANSPARENT }
                ?: primaryTextColor
            val secondaryControlColor = controlColor.withAlpha(0.2f)
            return PlayerColorScheme(
                mode = mode,
                appThemeToken = AppThemeToken(
                    isDark = context.isNightMode
                ),
                blurToken = BlurToken.None,
                shadowToken = ShadowToken.None,
                surfaceColor = context.surfaceColor(),
                emphasisColor = context.primaryColor(),
                primaryTextColor = context.textColorPrimary(),
                secondaryTextColor = primaryTextColor,
                toolbarColor = primaryTextColor,
                playButtonColor = context.surfaceColor(),
                primaryControlColor = controlColor,
                secondaryControlColor = secondaryControlColor
            )
        }

        /**
         * Creates a color scheme using the raw colors extracted from media (album art, etc).
         *
         * @param color A [PaletteColor] with extracted media colors.
         * @return A raw [PlayerColorScheme] using unmodified colors.
         */
        private fun vibrantColorScheme(color: PaletteColor): PlayerColorScheme {
            return PlayerColorScheme(
                mode = Mode.VibrantColor,
                appThemeToken = AppThemeToken.None,
                blurToken = BlurToken.None,
                shadowToken = ShadowToken.None,
                surfaceColor = color.backgroundColor,
                emphasisColor = color.backgroundColor,
                primaryTextColor = color.primaryTextColor,
                secondaryTextColor = color.secondaryTextColor,
                toolbarColor = color.secondaryTextColor,
                playButtonColor = color.backgroundColor,
                secondaryControlColor = color.secondaryTextColor.withAlpha(0.45f)
            )
        }

        private suspend fun blurColorScheme(
            baseContext: Context,
            colorBackground: Int
        ) = withContext(Dispatchers.IO) {
            val sourceHct = Hct.fromInt(colorBackground)
            val colorScheme = SchemeContent(
                sourceHct,
                baseContext.isNightMode,
                baseContext.systemContrast.toDouble()
            )

            val color = if (baseContext.isNightMode) {
                ContextCompat.getColor(baseContext, android.R.color.white)
            }else {
                ContextCompat.getColor(baseContext, android.R.color.black)
            }

            PlayerColorScheme(
                mode = Mode.Blur,
                appThemeToken = AppThemeToken.None,
                blurToken = BlurToken(isBlur = true, blurRadius = 25f),
                shadowToken = ShadowToken.None,
                surfaceColor = colorScheme.surface,
                emphasisColor = color,
                primaryTextColor = color,
                secondaryTextColor = color,
                toolbarColor = color,
                playButtonColor = colorScheme.surface,
                primaryControlColor = color,
                secondaryControlColor = color.withAlpha(0.7f),
            )
        }

        private fun vibrantGradientScheme(context: Context, color: PaletteColor): PlayerColorScheme {
            return PlayerColorScheme(
                mode = Mode.VibrantGradient,
                appThemeToken = AppThemeToken.None,
                blurToken = BlurToken.None,
                shadowToken = ShadowToken(true),
                surfaceColor = color.backgroundColor,
                emphasisColor = color.backgroundColor,
                primaryTextColor = color.primaryTextColor,
                secondaryTextColor = color.secondaryTextColor,
                toolbarColor = Color.WHITE,
                playButtonColor = ContextCompat.getColor(context, R.color.vibrant_shadow_black),
                secondaryControlColor = Color.WHITE.withAlpha(0.45f)
            )
        }

        suspend fun autoColorScheme(
            context: Context,
            color: PaletteColor,
            mode: PlayerColorSchemeMode
        ): PlayerColorScheme {
            val colorScheme = when (mode) {
                Mode.AppTheme -> themeColorScheme(context)
                Mode.Blur -> blurColorScheme(context, color.backgroundColor)
                Mode.VibrantColor -> vibrantColorScheme(color)
                Mode.VibrantGradient -> vibrantGradientScheme(context, color)
            }
            check(mode == colorScheme.mode)
            return colorScheme
        }
    }
}