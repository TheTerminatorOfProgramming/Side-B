package com.ttop.audiodeck.core.model.theme

import com.ttop.audiodeck.core.model.PaletteColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class CustomThemeColorOverlayTest {

    @Test
    fun `resolveAlbumArtThemeColors extracts opaque surface primary and highlight colors`() {
        val palette = PaletteColor(
            backgroundColor = 0x80102030.toInt(),
            primaryColor = 0x80F0C040.toInt(),
            primaryTextColor = 0x80F5F5F5.toInt(),
            secondaryTextColor = 0x80CCCCCC.toInt()
        )
        var capturedSurface = 0
        var capturedCandidate = 0
        var capturedPrimaryText = 0
        var capturedSecondaryText = 0

        val resolved = CustomThemeColorOverlay.resolveAlbumArtThemeColors(palette) { surface, candidate, primaryText, secondaryText ->
            capturedSurface = surface
            capturedCandidate = candidate
            capturedPrimaryText = primaryText
            capturedSecondaryText = secondaryText
            candidate
        }

        assertEquals(0xFF102030.toInt(), resolved.surfaceColor)
        assertEquals(0xFFF5F5F5.toInt(), resolved.primaryColor)
        assertEquals(0xFFF0C040.toInt(), resolved.highlightColor)
        assertEquals(0xFF102030.toInt(), capturedSurface)
        assertEquals(0x80F0C040.toInt(), capturedCandidate)
        assertEquals(0xFFF5F5F5.toInt(), capturedPrimaryText)
        assertEquals(0x80CCCCCC.toInt(), capturedSecondaryText)
    }

    @Test
    fun `buildColorResourcesTable produces valid ARSC binary for arbitrary custom colors`() {
        val entries = listOf(
            CustomThemeColorOverlay.ColorOverrideEntry(
                resId = 0x7F060015,
                entryName = "custom_theme_highlight",
                colorInt = 0xFFF38BA8.toInt()
            ),
            CustomThemeColorOverlay.ColorOverrideEntry(
                resId = 0x7F060003,
                entryName = "custom_theme_primary",
                colorInt = 0xFF1E1E2E.toInt()
            ),
            CustomThemeColorOverlay.ColorOverrideEntry(
                resId = 0x7F060009,
                entryName = "custom_theme_surface",
                colorInt = 0xFFA6E3A1.toInt()
            )
        )

        val bytes = CustomThemeColorOverlay.buildColorResourcesTable("com.ttop.audiodeck", entries)
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

        // 1. ResTable_header (12 bytes)
        assertEquals(0x0002.toShort(), buf.short) // RES_TABLE_TYPE
        assertEquals(12.toShort(), buf.short) // headerSize
        assertEquals(bytes.size, buf.int) // total size
        assertEquals(1, buf.int) // packageCount

        // 2. Global empty ResStringPool_header (28 bytes)
        assertEquals(0x0001.toShort(), buf.short) // RES_STRING_POOL_TYPE
        assertEquals(28.toShort(), buf.short)
        val globalPoolSize = buf.int
        assertEquals(28, globalPoolSize)
        assertEquals(0, buf.int) // stringCount
        buf.position(12 + globalPoolSize)

        // 3. ResTable_package header (288 bytes)
        val pkgStart = buf.position()
        assertEquals(0x0200.toShort(), buf.short) // RES_TABLE_PACKAGE_TYPE
        assertEquals(288.toShort(), buf.short) // headerSize
        val pkgSize = buf.int
        assertEquals(bytes.size - pkgStart, pkgSize)
        assertEquals(0x7F, buf.int) // packageId

        // Verify UTF-16LE package name
        val decodedName = buildString {
            repeat(128) {
                val ch = buf.short.toInt().toChar()
                if (ch != '\u0000') append(ch)
            }
        }
        assertEquals("com.ttop.audiodeck", decodedName)

        val typeStringsOffset = buf.int
        assertEquals(288, typeStringsOffset)
        buf.int // lastPublicType
        val keyStringsOffset = buf.int
        buf.int // lastPublicKey
        buf.int // typeIdOffset

        // 4. Type StringPool
        buf.position(pkgStart + typeStringsOffset)
        assertEquals(0x0001.toShort(), buf.short)
        assertEquals(28.toShort(), buf.short)
        val typePoolSize = buf.int
        assertEquals(6, buf.int) // typeId == 6
        assertEquals(pkgStart + typeStringsOffset + typePoolSize, pkgStart + keyStringsOffset)

        // 5. Key StringPool
        buf.position(pkgStart + keyStringsOffset)
        assertEquals(0x0001.toShort(), buf.short)
        assertEquals(28.toShort(), buf.short)
        val keyPoolSize = buf.int
        assertEquals(3, buf.int) // 3 overridden colors

        // 6. ResTable_typeSpec
        val typeSpecStart = pkgStart + keyStringsOffset + keyPoolSize
        buf.position(typeSpecStart)
        assertEquals(0x0202.toShort(), buf.short)
        assertEquals(16.toShort(), buf.short)
        val typeSpecSize = buf.int
        assertEquals(6.toByte(), buf.get()) // typeId
        buf.get() // res0
        buf.short // res1
        val entryCount = buf.int
        assertEquals(0x16, entryCount) // maxEntryId (0x15) + 1
        assertEquals(16 + entryCount * 4, typeSpecSize)

        // 7. ResTable_type
        val typeStart = typeSpecStart + typeSpecSize
        buf.position(typeStart)
        assertEquals(0x0201.toShort(), buf.short)
        assertEquals(84.toShort(), buf.short) // headerSize (20 + 64)
        val typeChunkSize = buf.int
        assertEquals(bytes.size - typeStart, typeChunkSize)
        assertEquals(6.toByte(), buf.get()) // typeId
        buf.get() // flags
        buf.short // reserved
        assertEquals(entryCount, buf.int)
        val entriesStart = buf.int
        assertEquals(84 + entryCount * 4, entriesStart)
        assertEquals(64, buf.int) // ResTable_config.size

        // Verify offset table & entry payloads for sorted entries (0x03, 0x09, 0x15)
        val offsetTablePos = typeStart + 84
        val expectedByEntryId = mapOf(
            0x03 to 0xFF1E1E2E.toInt(),
            0x09 to 0xFFA6E3A1.toInt(),
            0x15 to 0xFFF38BA8.toInt()
        )
        for (id in 0 until entryCount) {
            val offset = buf.getInt(offsetTablePos + id * 4)
            val expectedColor = expectedByEntryId[id]
            if (expectedColor == null) {
                assertEquals(-1, offset)
            } else {
                assertTrue(offset >= 0)
                val entryPos = typeStart + entriesStart + offset
                assertEquals(8.toShort(), buf.getShort(entryPos)) // entry size
                assertEquals(0x0002.toShort(), buf.getShort(entryPos + 2)) // FLAG_PUBLIC
                assertEquals(8.toShort(), buf.getShort(entryPos + 8)) // Res_value size
                assertEquals(0x1C.toByte(), buf.get(entryPos + 11)) // TYPE_INT_COLOR_ARGB8
                assertEquals(expectedColor, buf.getInt(entryPos + 12))
            }
        }
    }
}
