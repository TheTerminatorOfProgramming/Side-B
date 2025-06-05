/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.apex2.model.theme

import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import com.ttop.apex2.R
import com.ttop.apex2.ui.fragments.player.PlayerColorSchemeList
import com.ttop.apex2.ui.fragments.player.PlayerColorSchemeMode

enum class NowPlayingScreen(
    @StringRes
    val titleRes: Int,
    @DrawableRes
    val drawableResId: Int,
    @LayoutRes
    val albumCoverLayoutRes: Int,
    val supportsCoverLyrics: Boolean,
    val supportsCarouselEffect: Boolean,
    val supportsCustomCornerRadius: Boolean
) {
    Default(
        R.string.normal,
        R.drawable.np_normal,
        R.layout.fragment_album_cover_default,
        supportsCoverLyrics = true,
        supportsCarouselEffect = true,
        supportsCustomCornerRadius = true
    ),
    Gradient(
        R.string.gradient,
        R.drawable.np_gradient,
        R.layout.fragment_album_cover,
        supportsCoverLyrics = true,
        supportsCarouselEffect = false,
        supportsCustomCornerRadius = false
    ),
    Peek(
        R.string.peek,
        R.drawable.np_peek,
        R.layout.fragment_album_cover_default,
        supportsCoverLyrics = true,
        supportsCarouselEffect = true,
        supportsCustomCornerRadius = false
    );

    val defaultColorScheme: PlayerColorSchemeMode
    get() = when (this) {
        Default -> PlayerColorSchemeMode.AppTheme
        Gradient -> PlayerColorSchemeMode.VibrantColor
        Peek -> PlayerColorSchemeMode.SimpleColor
    }

    val supportedColorSchemes: PlayerColorSchemeList
        get() = when (this) {
            Default -> listOf(
                PlayerColorSchemeMode.AppTheme,
                PlayerColorSchemeMode.SimpleColor,
                PlayerColorSchemeMode.MaterialYou
            )

            Gradient -> listOf(
                PlayerColorSchemeMode.VibrantColor
            )

            Peek -> listOf(
                PlayerColorSchemeMode.AppTheme,
                PlayerColorSchemeMode.MaterialYou

            )
        }
}