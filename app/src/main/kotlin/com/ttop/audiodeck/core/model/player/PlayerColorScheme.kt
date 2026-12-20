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
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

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
 * @property primaryColor A visually prominent color used for highlights and accents.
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
    @param:ColorInt val primaryColor: Int,
    @param:ColorInt val toolbarColor: Int,
    @param:ColorInt val playButtonColor: Int,
) {

    val primary = androidx.compose.ui.graphics.Color(primaryColor)
    val surface = androidx.compose.ui.graphics.Color(surfaceColor)

    enum class Mode(
        @param:StringRes val titleRes: Int,
        @param:StringRes val descriptionRes: Int,
        val preferredAnimDuration: Long = 0
    ) {
        AppTheme(
            R.string.player_color_mode_app_theme_title,
            R.string.player_color_mode_app_theme_description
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

    class AppThemeToken(
        private val isDark: Boolean,
        private val generalTheme: String = GeneralTheme.UNUSED,
        private val customPrimary: Int = 0,
        private val customSurface: Int = 0,
        private val albumArtSurface: Int = 0,
        private val albumArtPrimary: Int = 0
    ) {
        fun isValid(context: Context, palette: PaletteColor? = null): Boolean {
            if (generalTheme == GeneralTheme.UNUSED) return false
            if (context.isNightMode != isDark || Preferences.generalTheme != generalTheme) {
                return false
            }
            return when (generalTheme) {
                GeneralTheme.CUSTOM -> {
                    Preferences.customColorPrimary == customPrimary &&
                        Preferences.customColorSurface == customSurface
                }
                GeneralTheme.ALBUM_ART -> {
                    val activePalette = palette ?: Preferences.lastCachedPalette
                    val expectedSurface = activePalette?.backgroundColor ?: context.surfaceColor()
                    val expectedPrimary = activePalette?.primaryTextColor ?: context.primaryColor()
                    albumArtSurface == expectedSurface && albumArtPrimary == expectedPrimary
                }
                else -> true
            }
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
            primaryColor = Color.TRANSPARENT,
            toolbarColor = Color.TRANSPARENT,
            playButtonColor = Color.TRANSPARENT
        )

        /**
         * Returns a default color scheme based on the current app theme.
         *
         * It retrieves standard theme attributes such as primary color, text color, etc.
         * When [GeneralTheme.ALBUM_ART] is active, resolves directly from [palette] or the
         * last cached album art palette so theme changes take effect immediately.
         *
         * @param context Context used to resolve theme attributes.
         * @param palette Optional active album art palette when using [GeneralTheme.ALBUM_ART].
         * @return A [PlayerColorScheme] derived from theme defaults.
         */
        fun themeColorScheme(
            context: Context,
            palette: PaletteColor? = null
        ): PlayerColorScheme {
            val activePalette = if (Preferences.generalTheme == GeneralTheme.ALBUM_ART) {
                palette ?: Preferences.lastCachedPalette
            } else {
                null
            }
            val resolvedSurface = activePalette?.backgroundColor ?: context.surfaceColor()
            val resolvedPrimary = activePalette?.primaryTextColor ?: context.primaryColor()
            return PlayerColorScheme(
                mode = Mode.AppTheme,
                appThemeToken = AppThemeToken(
                    isDark = context.isNightMode,
                    generalTheme = Preferences.generalTheme,
                    customPrimary = Preferences.customColorPrimary,
                    customSurface = Preferences.customColorSurface,
                    albumArtSurface = resolvedSurface,
                    albumArtPrimary = resolvedPrimary
                ),
                blurToken = BlurToken.None,
                shadowToken = ShadowToken.None,
                surfaceColor = resolvedSurface,
                primaryColor = resolvedPrimary,
                toolbarColor = resolvedPrimary,
                playButtonColor = resolvedSurface,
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
                primaryColor = color.primaryTextColor,
                toolbarColor = color.primaryTextColor,
                playButtonColor = color.backgroundColor,
            )
        }

        private fun vibrantGradientScheme(context: Context, color: PaletteColor): PlayerColorScheme {
            return PlayerColorScheme(
                mode = Mode.VibrantGradient,
                appThemeToken = AppThemeToken.None,
                blurToken = BlurToken.None,
                shadowToken = ShadowToken(true),
                surfaceColor = color.backgroundColor,
                primaryColor = color.primaryTextColor,
                toolbarColor = color.backgroundColor,
                playButtonColor = ContextCompat.getColor(context, R.color.vibrant_shadow_black)
            )
        }

        fun autoColorScheme(
            context: Context,
            color: PaletteColor?,
            mode: PlayerColorSchemeMode
        ): PlayerColorScheme {
            val colorScheme = when (mode) {
                Mode.AppTheme -> themeColorScheme(context, color)
                Mode.VibrantColor -> vibrantColorScheme(color ?: PaletteColor.errorColor(context))
                Mode.VibrantGradient -> vibrantGradientScheme(
                    context,
                    color ?: PaletteColor.errorColor(context)
                )
            }
            check(mode == colorScheme.mode)
            return colorScheme
        }
    }
}