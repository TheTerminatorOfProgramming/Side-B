package com.ttop.audiodeck.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemeColorSchemeTest {

    @Test
    fun `light album art theme maps surfaceContainerLow to actual surface color instead of default white`() {
        val albumSurface = Color(0xFF6ACDEC)
        val albumPrimary = Color(0xFF0A2430)
        val albumHighlight = Color(0xFF1F5D75)

        val scheme = ThemedColorSchemeFactory.build(
            surface = albumSurface,
            primary = albumPrimary,
            highlight = albumHighlight,
            isLightSurface = true
        )

        assertEquals(albumSurface, scheme.surface)
        assertEquals(albumSurface, scheme.background)
        assertEquals(albumSurface, scheme.surfaceContainerLowest)
        assertEquals(albumSurface, scheme.surfaceContainerLow)
        assertNotEquals(Color(0xFFF7F2FA), scheme.surfaceContainerLow)
        assertNotEquals(Color(0xFFECE6F0), scheme.surfaceContainerHigh)
        assertNotEquals(Color(0xFFE6E0E9), scheme.surfaceContainerHighest)
    }

    @Test
    fun `dark album art theme maps surfaceContainerLow to actual surface color instead of default gray`() {
        val albumSurface = Color(0xFF1A2B3C)
        val albumPrimary = Color(0xFFE2F1FF)
        val albumHighlight = Color(0xFF5D8AA8)

        val scheme = ThemedColorSchemeFactory.build(
            surface = albumSurface,
            primary = albumPrimary,
            highlight = albumHighlight,
            isLightSurface = false
        )

        assertEquals(albumSurface, scheme.surface)
        assertEquals(albumSurface, scheme.background)
        assertEquals(albumSurface, scheme.surfaceContainerLowest)
        assertEquals(albumSurface, scheme.surfaceContainerLow)
        assertNotEquals(Color(0xFF1D1B20), scheme.surfaceContainerLow)
        assertNotEquals(Color(0xFF2B2930), scheme.surfaceContainerHigh)
    }
}
