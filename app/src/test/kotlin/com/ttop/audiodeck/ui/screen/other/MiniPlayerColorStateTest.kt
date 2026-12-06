package com.ttop.audiodeck.ui.screen.other

import android.content.SharedPreferences
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniPlayerColorStateTest {

    @Test
    fun hidesMiniPlayerOnLaunchWhenAlbumColorsEnabledAndPaletteNotReady() {
        assertTrue(
            shouldHideMiniPlayerUntilColorReady(
                hasQueue = true,
                useAlbumColors = true,
                isColorReady = false,
                isPanelExpanded = false,
            )
        )
    }

    @Test
    fun revealsMiniPlayerOnceColorIsReadyOrAlbumColorsDisabledOrPanelExpanded() {
        assertFalse(
            shouldHideMiniPlayerUntilColorReady(
                hasQueue = true,
                useAlbumColors = true,
                isColorReady = true,
                isPanelExpanded = false,
            )
        )
        assertFalse(
            shouldHideMiniPlayerUntilColorReady(
                hasQueue = true,
                useAlbumColors = false,
                isColorReady = false,
                isPanelExpanded = false,
            )
        )
        assertFalse(
            shouldHideMiniPlayerUntilColorReady(
                hasQueue = true,
                useAlbumColors = true,
                isColorReady = false,
                isPanelExpanded = true,
            )
        )
        assertFalse(
            shouldHideMiniPlayerUntilColorReady(
                hasQueue = false,
                useAlbumColors = true,
                isColorReady = false,
                isPanelExpanded = false,
            )
        )
    }

    @Test
    fun avoidsApplyingFallbackColorsWhileInitialAlbumPaletteIsLoading() {
        assertFalse(
            shouldApplyFallbackMiniPlayerColors(
                useAlbumColors = true,
                hasPalette = false,
                isColorReady = false,
            )
        )
        assertTrue(
            shouldApplyFallbackMiniPlayerColors(
                useAlbumColors = true,
                hasPalette = true,
                isColorReady = false,
            )
        )
        assertTrue(
            shouldApplyFallbackMiniPlayerColors(
                useAlbumColors = true,
                hasPalette = false,
                isColorReady = true,
            )
        )
        assertTrue(
            shouldApplyFallbackMiniPlayerColors(
                useAlbumColors = false,
                hasPalette = false,
                isColorReady = false,
            )
        )
    }

    @Test
    fun cachesAndReadsPaletteOnlyForMatchingSongId() {
        val prefs = InMemorySharedPreferences()
        val palette = PaletteColor(
            backgroundColor = 0xFF1A2B3C.toInt(),
            primaryColor = 0xFFF1E2D3.toInt(),
            primaryTextColor = 0xFFF1E2D3.toInt(),
            secondaryTextColor = 0xFFF1E2D3.toInt(),
        )

        writeCachedMiniPlayerPalette(prefs, songId = 42L, palette = palette)

        val cached = readCachedMiniPlayerPalette(prefs, songId = 42L)
        assertNotNull(cached)
        assertEquals(palette.backgroundColor, cached!!.backgroundColor)
        assertEquals(palette.primaryTextColor, cached.primaryTextColor)

        assertNull(readCachedMiniPlayerPalette(prefs, songId = 99L))
        assertNull(readCachedMiniPlayerPalette(prefs, songId = -1L))

        writeCachedMiniPlayerPalette(prefs, songId = 42L, palette = null)
        assertNull(readCachedMiniPlayerPalette(prefs, songId = 42L))
    }

    @Test
    fun resolvesMiniPlayerSurfaceColorConsistentlyForPanelAndMiniPlayer() {
        val defaultSurface = 0xFF101010.toInt()
        val albumBg = 0xFF2A3B4C.toInt()
        val palette = PaletteColor(
            backgroundColor = albumBg,
            primaryColor = 0xFFFFFFFF.toInt(),
            primaryTextColor = 0xFFFFFFFF.toInt(),
            secondaryTextColor = 0xFFFFFFFF.toInt(),
        )

        assertEquals(
            albumBg,
            resolveMiniPlayerSurfaceColor(
                palette = palette,
                useAlbumColors = true,
                defaultSurfaceColor = defaultSurface,
            )
        )
        assertEquals(
            defaultSurface,
            resolveMiniPlayerSurfaceColor(
                palette = palette,
                useAlbumColors = false,
                defaultSurfaceColor = defaultSurface,
            )
        )
        assertEquals(
            defaultSurface,
            resolveMiniPlayerSurfaceColor(
                palette = null,
                useAlbumColors = true,
                defaultSurfaceColor = defaultSurface,
            )
        )
    }

    @Test
    fun circularArtworkMatchesPlayerStyleAndRoundCoverSetting() {
        assertTrue(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Classic, roundAlbumCover = true))
        assertTrue(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Bento, roundAlbumCover = true))
        assertTrue(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Dock, roundAlbumCover = true))

        assertFalse(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Classic, roundAlbumCover = false))
        assertFalse(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Bento, roundAlbumCover = false))
        assertFalse(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Dock, roundAlbumCover = false))

        assertFalse(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Card, roundAlbumCover = true))
        assertFalse(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Fade, roundAlbumCover = true))
        assertFalse(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Card, roundAlbumCover = false))
        assertFalse(shouldUseCircularMiniPlayerArtwork(NowPlayingScreen.Fade, roundAlbumCover = false))
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val map = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = map.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            @Suppress("UNCHECKED_CAST") (map[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private val removals = linkedSetOf<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) removals.add(key) }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) map.clear()
                removals.forEach { map.remove(it) }
                map.putAll(pending)
            }
        }
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    }
}
