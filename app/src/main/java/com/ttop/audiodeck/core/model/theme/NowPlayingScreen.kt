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

package com.ttop.audiodeck.core.model.theme

import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeList
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTransition

enum class NowPlayingScreen(
    @param:StringRes
    val titleRes: Int,
    @param:DrawableRes
    val drawableResId: Int,
    @param:LayoutRes
    val albumCoverLayoutRes: Int,
    val supportsCoverLyrics: Boolean,
    val supportsCarouselEffect: Boolean,
    val supportsCustomCornerRadius: Boolean
) {
    Default(
        R.string.classic,
        R.drawable.classic,
        R.layout.fragment_album_cover_default,
        supportsCoverLyrics = true,
        supportsCarouselEffect = true,
        supportsCustomCornerRadius = true
    ),
    Compact(
        R.string.compact,
        R.drawable.compact,
        R.layout.fragment_album_cover_compact,
        supportsCoverLyrics = true,
        supportsCarouselEffect = true,
        supportsCustomCornerRadius = true
    ),
    Full(
        R.string.full,
        R.drawable.full,
        R.layout.fragment_album_cover,
        supportsCoverLyrics = true,
        supportsCarouselEffect = false,
        supportsCustomCornerRadius = false
    ),
    Simple(
        R.string.simple,
        R.drawable.simple,
        R.layout.fragment_album_cover_compact,
        supportsCoverLyrics = true,
        supportsCarouselEffect = true,
        supportsCustomCornerRadius = true
    );

    val defaultColorScheme: PlayerColorSchemeMode
        get() = PlayerColorSchemeMode.AppTheme

    val supportedColorSchemes: PlayerColorSchemeList
        get() = when (this) {
            Full -> listOf(
                PlayerColorSchemeMode.AppTheme,
                PlayerColorSchemeMode.VibrantColor
            )

            Default,
            Compact -> listOf(
                PlayerColorSchemeMode.AppTheme,
                PlayerColorSchemeMode.Blur,
                PlayerColorSchemeMode.VibrantColor,
                PlayerColorScheme.Mode.VibrantGradient
            )

            Simple -> listOf(
                PlayerColorSchemeMode.AppTheme,
                PlayerColorSchemeMode.Blur,
                PlayerColorSchemeMode.VibrantColor
            )
        }

    val defaultTransition: PlayerTransition
        get() = when (this) {
            Full -> PlayerTransition.Parallax
            else -> PlayerTransition.Simple
        }

    val supportedTransitions: List<PlayerTransition>
        get() = when (this) {
            Default,
            Full,
            Compact,
            Simple -> listOf(
                PlayerTransition.Simple,
                PlayerTransition.Cascading,
                PlayerTransition.Depth,
                PlayerTransition.ZoomOut,
                PlayerTransition.Stack,
                PlayerTransition.HorizontalFlip,
                PlayerTransition.VerticalFlip,
                PlayerTransition.Hinge,
                PlayerTransition.Parallax
            )
        }
}