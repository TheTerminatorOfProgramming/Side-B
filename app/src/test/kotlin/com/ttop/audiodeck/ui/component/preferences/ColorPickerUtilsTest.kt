package com.ttop.audiodeck.ui.component.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorPickerUtilsTest {

    @Test
    fun `rgbToHsv and hsvToArgb round-trip primary and custom colors`() {
        val samples = listOf(
            0xFFFF0000.toInt(),
            0xFF00FF00.toInt(),
            0xFF0000FF.toInt(),
            0xFF2196F3.toInt(),
            0xFF8E24AA.toInt(),
            0xFFFFC107.toInt(),
            0xFF000000.toInt(),
            0xFFFFFFFF.toInt()
        )
        for (color in samples) {
            val (h, s, v) = rgbToHsv(color)
            assertEquals(
                "Round-trip mismatch for ${formatHexColor(color)}",
                color,
                hsvToArgb(h, s, v)
            )
        }
    }

    @Test
    fun `isColorLight distinguishes dark and light colors for contrast`() {
        assertTrue(isColorLight(0xFFFFFFFF.toInt()))
        assertTrue(isColorLight(0xFFFFEB3B.toInt()))
        assertFalse(isColorLight(0xFF000000.toInt()))
        assertFalse(isColorLight(0xFF1A237E.toInt()))
    }

    @Test
    fun `parseHexColor and formatHexColor handle valid and invalid inputs`() {
        assertEquals("#2196F3", formatHexColor(0xFF2196F3.toInt()))
        assertEquals("#000A1B", formatHexColor(0x80000A1B.toInt()))

        assertEquals(0xFF2196F3.toInt(), parseHexColor("2196F3"))
        assertEquals(0xFF2196F3.toInt(), parseHexColor("#2196f3"))
        assertEquals(0xFF000000.toInt(), parseHexColor("  #000000 "))
        assertNull(parseHexColor("12345"))
        assertNull(parseHexColor("ZZZZZZ"))
        assertNull(parseHexColor(""))
    }

    @Test
    fun `classifyColorFamily groups hues and neutrals accurately`() {
        assertEquals(ColorFamily.RED, classifyColorFamily(0xFFE53935.toInt()))
        assertEquals(ColorFamily.ORANGE, classifyColorFamily(0xFFFF8C00.toInt()))
        assertEquals(ColorFamily.YELLOW, classifyColorFamily(0xFFFFEE00.toInt()))
        assertEquals(ColorFamily.GREEN, classifyColorFamily(0xFF4CAF50.toInt()))
        assertEquals(ColorFamily.CYAN, classifyColorFamily(0xFF00BCD4.toInt()))
        assertEquals(ColorFamily.BLUE, classifyColorFamily(0xFF2196F3.toInt()))
        assertEquals(ColorFamily.PURPLE, classifyColorFamily(0xFF9C27B0.toInt()))
        assertEquals(ColorFamily.PINK, classifyColorFamily(0xFFFF1493.toInt()))
        assertEquals(ColorFamily.NEUTRAL, classifyColorFamily(0xFF000000.toInt()))
        assertEquals(ColorFamily.NEUTRAL, classifyColorFamily(0xFFFFFFFF.toInt()))
        assertEquals(ColorFamily.NEUTRAL, classifyColorFamily(0xFF808080.toInt()))
    }

    @Test
    fun `filterColorPalette filters by hue family, name, and hex`() {
        val entries = listOf(
            0xFF2196F3.toInt() to "Material Blue",
            0xFFE53935.toInt() to "Crimson Red",
            0xFF4CAF50.toInt() to "Emerald Green",
            0xFF000000.toInt() to "Pure Black"
        )

        assertEquals(4, filterColorPalette(entries, ColorFamily.ALL, "").size)
        assertEquals(
            listOf("Material Blue"),
            filterColorPalette(entries, ColorFamily.BLUE, "").map { it.second }
        )
        assertEquals(
            listOf("Emerald Green"),
            filterColorPalette(entries, ColorFamily.ALL, "emerald").map { it.second }
        )
        assertEquals(
            listOf("Crimson Red"),
            filterColorPalette(entries, ColorFamily.ALL, "#e539").map { it.second }
        )
        assertTrue(filterColorPalette(entries, ColorFamily.GREEN, "crimson").isEmpty())
    }
}
