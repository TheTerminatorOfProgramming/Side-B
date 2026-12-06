package com.ttop.audiodeck.ui.screen.other

import android.content.SharedPreferences
import androidx.core.content.edit
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.util.MINI_PLAYER_CACHE_BG_COLOR
import com.ttop.audiodeck.util.MINI_PLAYER_CACHE_PRIMARY_COLOR
import com.ttop.audiodeck.util.MINI_PLAYER_CACHE_SONG_ID

internal fun shouldHideMiniPlayerUntilColorReady(
    hasQueue: Boolean,
    useAlbumColors: Boolean,
    isColorReady: Boolean,
    isPanelExpanded: Boolean,
): Boolean {
    return hasQueue && useAlbumColors && !isColorReady && !isPanelExpanded
}

internal fun shouldApplyFallbackMiniPlayerColors(
    useAlbumColors: Boolean,
    hasPalette: Boolean,
    isColorReady: Boolean,
): Boolean {
    return !useAlbumColors || hasPalette || isColorReady
}

internal fun resolveMiniPlayerSurfaceColor(
    palette: PaletteColor?,
    useAlbumColors: Boolean,
    defaultSurfaceColor: Int,
): Int {
    return if (useAlbumColors && palette != null) {
        palette.backgroundColor
    } else {
        defaultSurfaceColor
    }
}

internal fun shouldUseCircularMiniPlayerArtwork(
    screen: NowPlayingScreen,
    roundAlbumCover: Boolean,
): Boolean {
    return screen.supportsCustomCornerRadius && roundAlbumCover
}

internal fun readCachedMiniPlayerPalette(
    preferences: SharedPreferences,
    songId: Long,
): PaletteColor? {
    if (songId == -1L || preferences.getLong(MINI_PLAYER_CACHE_SONG_ID, -1L) != songId) {
        return null
    }
    if (!preferences.contains(MINI_PLAYER_CACHE_BG_COLOR) ||
        !preferences.contains(MINI_PLAYER_CACHE_PRIMARY_COLOR)
    ) {
        return null
    }
    val backgroundColor = preferences.getInt(MINI_PLAYER_CACHE_BG_COLOR, 0)
    val primaryColor = preferences.getInt(MINI_PLAYER_CACHE_PRIMARY_COLOR, 0)
    return PaletteColor(
        backgroundColor = backgroundColor,
        primaryColor = primaryColor,
        primaryTextColor = primaryColor,
        secondaryTextColor = primaryColor,
    )
}

internal fun writeCachedMiniPlayerPalette(
    preferences: SharedPreferences,
    songId: Long,
    palette: PaletteColor?,
) {
    preferences.edit {
        if (songId == -1L || palette == null) {
            remove(MINI_PLAYER_CACHE_SONG_ID)
            remove(MINI_PLAYER_CACHE_BG_COLOR)
            remove(MINI_PLAYER_CACHE_PRIMARY_COLOR)
        } else {
            putLong(MINI_PLAYER_CACHE_SONG_ID, songId)
            putInt(MINI_PLAYER_CACHE_BG_COLOR, palette.backgroundColor)
            putInt(MINI_PLAYER_CACHE_PRIMARY_COLOR, palette.primaryTextColor)
        }
    }
}
