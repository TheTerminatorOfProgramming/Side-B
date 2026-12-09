package com.ttop.audiodeck.core.model.theme

import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode

/**
 * Controls whether AudioDeck presents the streamlined essential experience ([Limited]) or the
 * complete power-user feature set ([Full]).
 *
 * In [Limited] mode:
 * - Only the [NowPlayingScreen.Classic] player is usable.
 * - Only the [com.ttop.audiodeck.core.model.player.PlayerColorScheme.Mode.AppTheme] player color scheme is usable.
 * - Non-essential / advanced / experimental features are hidden and disabled, while viewing lyrics remains available.
 */
enum class AppExperienceMode(val prefValue: String) {
    Full("full"),
    Limited("limited");

    val isLimited: Boolean
        get() = this == Limited

    fun resolveNowPlayingScreen(stored: NowPlayingScreen): NowPlayingScreen =
        if (isLimited) NowPlayingScreen.Classic else stored

    fun resolvePlayerColorScheme(stored: PlayerColorSchemeMode): PlayerColorSchemeMode =
        if (isLimited) PlayerColorSchemeMode.AppTheme else stored

    companion object {
        fun fromPrefValue(value: String?): AppExperienceMode = when {
            value.equals(Limited.prefValue, ignoreCase = true) ||
                value.equals("simple", ignoreCase = true) -> Limited
            else -> Full
        }
    }
}
