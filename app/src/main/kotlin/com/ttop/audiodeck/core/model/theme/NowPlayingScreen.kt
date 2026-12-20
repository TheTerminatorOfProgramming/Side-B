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

import androidx.annotation.StringRes
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeList
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTransition

enum class NowPlayingScreen(
    @param:StringRes
    val titleRes: Int,
    val supportsCoverLyrics: Boolean,
    val supportsCustomCornerRadius: Boolean,
    val isFullBleedArtwork: Boolean = false
) {
    Card(
        titleRes = R.string.card,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = false,
        isFullBleedArtwork = true
    ),
    Classic(
        titleRes = R.string.classic,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = true
    ),
    Fade(
        titleRes = R.string.fade,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = false,
        isFullBleedArtwork = true
    ),
    Bento(
        titleRes = R.string.bento,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = true
    ),
    Dock(
        titleRes = R.string.dock,
        supportsCoverLyrics = true,
        supportsCustomCornerRadius = true
    );

    val defaultColorScheme: PlayerColorSchemeMode
        get() = when (this) {
            Card,
            Fade -> PlayerColorSchemeMode.VibrantColor
            Classic,
            Bento,
            Dock -> PlayerColorSchemeMode.AppTheme
        }

    val supportedColorSchemes: PlayerColorSchemeList
        get() = when (this) {
            Card -> listOf(
                PlayerColorSchemeMode.VibrantColor
            )

            Classic,
            Fade,
            Bento,
            Dock -> listOf(
                PlayerColorSchemeMode.AppTheme,
                PlayerColorSchemeMode.VibrantColor,
                PlayerColorScheme.Mode.VibrantGradient
            )
        }

    val defaultTransition: PlayerTransition
        get() = when (this) {
            Fade -> PlayerTransition.Parallax
            else -> PlayerTransition.Simple
        }

    val supportedTransitions: List<PlayerTransition>
        get() = PlayerTransition.entries
}
