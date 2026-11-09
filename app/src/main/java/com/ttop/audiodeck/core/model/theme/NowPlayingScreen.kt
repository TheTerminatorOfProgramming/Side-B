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
    val supportsCustomCornerRadius: Boolean
) {
    Classic(
        R.string.player_traditional_split,
        R.drawable.classic,
        R.layout.fragment_album_cover_default,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = true
    ),
    Compact(
        R.string.player_compact_card,
        R.drawable.compact,
        R.layout.fragment_album_cover_default,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = true
    ),
    Float(
        R.string.player_floating_overlay,
        R.drawable.full,
        R.layout.fragment_album_cover,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = false
    ),
    Full(
        R.string.player_immersive_fullscreen,
        R.drawable.full,
        R.layout.fragment_album_cover,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = false
    ),
    Simple(
        R.string.player_top_controls,
        R.drawable.simple,
        R.layout.fragment_album_cover_default,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = true
    );

    val defaultColorScheme: PlayerColorSchemeMode
        get() = when (this) {
            Float -> PlayerColorSchemeMode.VibrantColor
            else -> PlayerColorSchemeMode.AppTheme
        }

    val supportedColorSchemes: PlayerColorSchemeList
        get() = when (this) {
            Float -> listOf(
                PlayerColorSchemeMode.VibrantColor
            )

            Full -> listOf(
                PlayerColorSchemeMode.AppTheme,
                PlayerColorSchemeMode.VibrantColor
            )

            Classic,
            Compact,
            Simple -> listOf(
                PlayerColorSchemeMode.AppTheme,
                PlayerColorSchemeMode.VibrantColor,
                PlayerColorScheme.Mode.VibrantGradient
            )
        }

    val defaultTransition: PlayerTransition
        get() = when (this) {
            Full -> PlayerTransition.Parallax
            else -> PlayerTransition.Simple
        }

    val supportedTransitions: List<PlayerTransition>
        get() = when (this) {
            Classic,
            Full,
            Float,
            Compact,
            Simple -> listOf(
                PlayerTransition.Carousel,
                PlayerTransition.Cascading,
                PlayerTransition.CoverFlow,
                PlayerTransition.Depth,
                PlayerTransition.Gate,
                PlayerTransition.Hinge,
                PlayerTransition.HorizontalFlip,
                PlayerTransition.Parallax,
                PlayerTransition.Pop,
                PlayerTransition.Simple,
                PlayerTransition.Stack,
                PlayerTransition.VerticalFlip,
                PlayerTransition.ZoomOut,
            )
        }
}