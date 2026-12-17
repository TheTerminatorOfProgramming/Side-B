package com.ttop.audiodeck.core.model.theme

import android.content.Context
import android.content.res.Resources
import android.content.res.loader.ResourcesLoader
import android.content.res.loader.ResourcesProvider
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.resources.resolveHighlightColor
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import java.io.ByteArrayOutputStream
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.WeakHashMap

/**
 * Dynamically overrides `@color/custom_theme_primary`, `@color/custom_theme_surface`, and
 * `@color/custom_theme_highlight` in a [Context]'s [Resources] using Android's [ResourcesLoader]
 * API so arbitrary custom colors chosen in the color picker work seamlessly across all XML
 * themes, styles (`?colorPrimary`, `?colorSurface`, `?colorControlHighlight`), drawables,
 * ColorStateLists, and programmatic `resolveColor` lookups.
 */
object CustomThemeColorOverlay {

    private const val TAG = "CustomThemeColorOverlay"

    private const val RES_STRING_POOL_TYPE: Short = 0x0001
    private const val RES_TABLE_TYPE: Short = 0x0002
    private const val RES_TABLE_PACKAGE_TYPE: Short = 0x0200
    private const val RES_TABLE_TYPE_TYPE: Short = 0x0201
    private const val RES_TABLE_TYPE_SPEC_TYPE: Short = 0x0202

    private const val STRING_POOL_UTF8_FLAG = 1 shl 8
    private const val TYPE_SPEC_PUBLIC_FLAG = 0x40000000
    private const val ENTRY_FLAG_PUBLIC: Short = 0x0002
    private const val VALUE_TYPE_INT_COLOR_ARGB8: Byte = 0x1C
    private const val OFFSET_NO_ENTRY = -1
    private const val RES_TABLE_CONFIG_SIZE = 64

    private val activeLoaders = WeakHashMap<Resources, ResourcesLoader>()

    data class ThemeColors(
        @param:ColorInt val surfaceColor: Int,
        @param:ColorInt val primaryColor: Int,
        @param:ColorInt val highlightColor: Int
    )

    internal data class ColorOverrideEntry(
        @ColorRes val resId: Int,
        val entryName: String,
        @ColorInt val colorInt: Int
    ) {
        val packageId: Int get() = (resId ushr 24) and 0xFF
        val typeId: Int get() = (resId ushr 16) and 0xFF
        val entryId: Int get() = resId and 0xFFFF
    }

    /**
     * Resolves the opaque Surface, Primary, and Highlight colors used by the Album Art app theme
     * from a [PaletteColor].
     */
    fun resolveAlbumArtThemeColors(
        palette: PaletteColor,
        highlightResolver: (surfaceColor: Int, candidateColor: Int, primaryTextColor: Int, secondaryTextColor: Int) -> Int = ::resolveHighlightColor
    ): ThemeColors {
        val surface = (0xFF shl 24) or (palette.backgroundColor and 0xFFFFFF)
        val primary = (0xFF shl 24) or (palette.primaryTextColor and 0xFFFFFF)
        val highlight = highlightResolver(
            surface,
            palette.primaryColor,
            primary,
            palette.secondaryTextColor
        )
        return ThemeColors(
            surfaceColor = surface,
            primaryColor = primary,
            highlightColor = (0xFF shl 24) or (highlight and 0xFFFFFF)
        )
    }

    /**
     * Resolves a stored custom color preference value, supporting both raw ARGB color ints
     * and legacy `@ColorRes` integer IDs.
     */
    @ColorInt
    fun resolveStoredColor(context: Context, storedValue: Int): Int {
        val resolved = if (storedValue > 0 && (storedValue ushr 24) == 0) {
            try {
                ContextCompat.getColor(context, storedValue)
            } catch (_: Exception) {
                storedValue
            }
        } else {
            storedValue
        }
        return (0xFF shl 24) or (resolved and 0xFFFFFF)
    }

    /**
     * Applies the user's current custom Primary, Surface, and Highlight colors to [context]'s
     * [Resources] table so `Theme.AudioDeck.Custom` and all style attributes resolve them natively.
     */
    fun applyTo(context: Context, palette: PaletteColor? = null): Boolean {
        if (Preferences.generalTheme == GeneralTheme.ALBUM_ART) {
            val activePalette = palette ?: Preferences.lastCachedPalette
            val colors = if (activePalette != null) {
                resolveAlbumArtThemeColors(activePalette)
            } else {
                val isDark = context.isNightMode
                val fallbackSurface = if (isDark) ContextCompat.getColor(context, android.R.color.black) else ContextCompat.getColor(context, android.R.color.white)
                val fallbackPrimary = if (isDark) ContextCompat.getColor(context, android.R.color.white) else ContextCompat.getColor(context, android.R.color.black)
                ThemeColors(
                    surfaceColor = fallbackSurface,
                    primaryColor = fallbackPrimary,
                    highlightColor = fallbackPrimary
                )
            }

            return applyColors(
                context = context,
                primaryColor = colors.primaryColor,
                surfaceColor = colors.surfaceColor,
                highlightColor = colors.highlightColor
            )
        }
        val primary = resolveStoredColor(context, Preferences.customColorPrimary)
        val surface = resolveStoredColor(context, Preferences.customColorSurface)
        val rawHighlight = resolveStoredColor(context, Preferences.customColorHighlight)
        val highlight = resolveHighlightColor(
            surfaceColor = surface,
            candidateColor = rawHighlight,
            primaryTextColor = primary
        )
        return applyColors(
            context = context,
            primaryColor = primary,
            surfaceColor = surface,
            highlightColor = highlight
        )
    }

    /**
     * Applies explicit ARGB colors to the `custom_theme_*` color resource slots in [context].
     */
    fun applyColors(
        context: Context,
        @ColorInt primaryColor: Int,
        @ColorInt surfaceColor: Int,
        @ColorInt highlightColor: Int
    ): Boolean {
        val resources = context.resources
        val entries = listOf(
            ColorOverrideEntry(
                resId = R.color.custom_theme_primary,
                entryName = resources.getResourceEntryName(R.color.custom_theme_primary),
                colorInt = (0xFF shl 24) or (primaryColor and 0xFFFFFF)
            ),
            ColorOverrideEntry(
                resId = R.color.custom_theme_surface,
                entryName = resources.getResourceEntryName(R.color.custom_theme_surface),
                colorInt = (0xFF shl 24) or (surfaceColor and 0xFFFFFF)
            ),
            ColorOverrideEntry(
                resId = R.color.custom_theme_highlight,
                entryName = resources.getResourceEntryName(R.color.custom_theme_highlight),
                colorInt = (0xFF shl 24) or (highlightColor and 0xFFFFFF)
            )
        )

        val tableBytes = try {
            buildColorResourcesTable(context.packageName, entries)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to build custom color resource table", e)
            return false
        }

        var memfd: FileDescriptor? = null
        return try {
            memfd = Os.memfd_create("custom_theme_colors.arsc", 0)
            FileOutputStream(memfd).use { output ->
                output.write(tableBytes)
                output.flush()
            }
            Os.lseek(memfd, 0L, OsConstants.SEEK_SET)
            val provider = ParcelFileDescriptor.dup(memfd).use { pfd ->
                ResourcesProvider.loadFromTable(pfd, null)
            }
            synchronized(activeLoaders) {
                val loader = activeLoaders.getOrPut(resources) {
                    ResourcesLoader().also { resources.addLoaders(it) }
                }
                loader.setProviders(listOf(provider))
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply custom color ResourcesLoader", e)
            false
        } finally {
            if (memfd != null) {
                try {
                    Os.close(memfd)
                } catch (_: Exception) {
                }
            }
        }
    }

    /**
     * Constructs an Android binary `RES_TABLE_TYPE` (`.arsc`) table containing ARGB8 color
     * overrides for [entries] belonging to a single package and resource type (`color`).
     */
    internal fun buildColorResourcesTable(
        packageName: String,
        entries: List<ColorOverrideEntry>
    ): ByteArray {
        require(entries.isNotEmpty()) { "At least one color override entry is required." }

        val sorted = entries.sortedBy { it.entryId }
        val packageId = sorted.first().packageId
        val typeId = sorted.first().typeId
        require(sorted.all { it.packageId == packageId && it.typeId == typeId }) {
            "All color overrides must share the same packageId and typeId."
        }
        require(typeId > 0) { "Resource typeId must be positive." }

        val globalStringPool = buildStringPoolChunk(emptyList())
        val typeStrings = List(typeId) { index ->
            if (index == typeId - 1) "color" else "?${index + 1}"
        }
        val typeStringPool = buildStringPoolChunk(typeStrings)
        val keyStringPool = buildStringPoolChunk(sorted.map { it.entryName })
        val typeSpecChunk = buildTypeSpecChunk(typeId, sorted)
        val typeChunk = buildTypeChunk(typeId, sorted)

        val packageHeaderSize = 288
        val packageChunkSize =
            packageHeaderSize + typeStringPool.size + keyStringPool.size + typeSpecChunk.size + typeChunk.size
        val totalTableSize = 12 + globalStringPool.size + packageChunkSize

        val buffer = ByteBuffer.allocate(totalTableSize).order(ByteOrder.LITTLE_ENDIAN)

        // ResTable_header (12 bytes)
        buffer.putShort(RES_TABLE_TYPE)
        buffer.putShort(12)
        buffer.putInt(totalTableSize)
        buffer.putInt(1) // packageCount

        // Global StringPool (empty)
        buffer.put(globalStringPool)

        // ResTable_package header (288 bytes)
        buffer.putShort(RES_TABLE_PACKAGE_TYPE)
        buffer.putShort(packageHeaderSize.toShort())
        buffer.putInt(packageChunkSize)
        buffer.putInt(packageId)

        // char16_t name[128] (256 bytes, UTF-16LE null-padded)
        val nameChars = packageName.take(127)
        for (i in 0 until 128) {
            val ch = if (i < nameChars.length) nameChars[i].code else 0
            buffer.putShort(ch.toShort())
        }

        buffer.putInt(packageHeaderSize) // typeStrings offset
        buffer.putInt(0) // lastPublicType
        buffer.putInt(packageHeaderSize + typeStringPool.size) // keyStrings offset
        buffer.putInt(0) // lastPublicKey
        buffer.putInt(0) // typeIdOffset

        // Package child chunks
        buffer.put(typeStringPool)
        buffer.put(keyStringPool)
        buffer.put(typeSpecChunk)
        buffer.put(typeChunk)

        return buffer.array()
    }

    private fun buildStringPoolChunk(strings: List<String>): ByteArray {
        val headerSize = 28
        if (strings.isEmpty()) {
            return ByteBuffer.allocate(headerSize)
                .order(ByteOrder.LITTLE_ENDIAN)
                .apply {
                    putShort(RES_STRING_POOL_TYPE)
                    putShort(headerSize.toShort())
                    putInt(headerSize)
                    putInt(0) // stringCount
                    putInt(0) // styleCount
                    putInt(STRING_POOL_UTF8_FLAG)
                    putInt(0) // stringsStart
                    putInt(0) // stylesStart
                }
                .array()
        }

        val offsets = IntArray(strings.size)
        val stringData = ByteArrayOutputStream()
        for (i in strings.indices) {
            offsets[i] = stringData.size()
            val str = strings[i]
            val utf8 = str.toByteArray(Charsets.UTF_8)
            writeUtf8Length(stringData, str.length)
            writeUtf8Length(stringData, utf8.size)
            stringData.write(utf8)
            stringData.write(0)
        }
        while (stringData.size() % 4 != 0) {
            stringData.write(0)
        }

        val dataBytes = stringData.toByteArray()
        val stringsStart = headerSize + strings.size * 4
        val chunkSize = stringsStart + dataBytes.size

        return ByteBuffer.allocate(chunkSize)
            .order(ByteOrder.LITTLE_ENDIAN)
            .apply {
                putShort(RES_STRING_POOL_TYPE)
                putShort(headerSize.toShort())
                putInt(chunkSize)
                putInt(strings.size)
                putInt(0) // styleCount
                putInt(STRING_POOL_UTF8_FLAG)
                putInt(stringsStart)
                putInt(0) // stylesStart
                offsets.forEach { putInt(it) }
                put(dataBytes)
            }
            .array()
    }

    private fun writeUtf8Length(out: ByteArrayOutputStream, length: Int) {
        if (length > 0x7F) {
            out.write(((length shr 8) and 0x7F) or 0x80)
            out.write(length and 0xFF)
        } else {
            out.write(length and 0x7F)
        }
    }

    private fun buildTypeSpecChunk(
        typeId: Int,
        sortedEntries: List<ColorOverrideEntry>
    ): ByteArray {
        val headerSize = 16
        val entryCount = sortedEntries.last().entryId + 1
        val overrideIds = sortedEntries.mapTo(HashSet()) { it.entryId }
        val chunkSize = headerSize + entryCount * 4

        return ByteBuffer.allocate(chunkSize)
            .order(ByteOrder.LITTLE_ENDIAN)
            .apply {
                putShort(RES_TABLE_TYPE_SPEC_TYPE)
                putShort(headerSize.toShort())
                putInt(chunkSize)
                put(typeId.toByte())
                put(0) // res0
                putShort(0) // res1
                putInt(entryCount)
                for (entryId in 0 until entryCount) {
                    putInt(if (entryId in overrideIds) TYPE_SPEC_PUBLIC_FLAG else 0)
                }
            }
            .array()
    }

    private fun buildTypeChunk(
        typeId: Int,
        sortedEntries: List<ColorOverrideEntry>
    ): ByteArray {
        val headerSize = 20 + RES_TABLE_CONFIG_SIZE // 84 bytes
        val entryCount = sortedEntries.last().entryId + 1
        val entriesStart = headerSize + entryCount * 4
        val entriesSize = sortedEntries.size * 16
        val chunkSize = entriesStart + entriesSize

        val entryIndexById = HashMap<Int, Int>(sortedEntries.size)
        sortedEntries.forEachIndexed { index, entry ->
            entryIndexById[entry.entryId] = index
        }

        return ByteBuffer.allocate(chunkSize)
            .order(ByteOrder.LITTLE_ENDIAN)
            .apply {
                // ResTable_type header (20 bytes)
                putShort(RES_TABLE_TYPE_TYPE)
                putShort(headerSize.toShort())
                putInt(chunkSize)
                put(typeId.toByte())
                put(0) // flags
                putShort(0) // reserved
                putInt(entryCount)
                putInt(entriesStart)

                // ResTable_config (64 bytes: size = 64, remaining 60 zero bytes = default config)
                putInt(RES_TABLE_CONFIG_SIZE)
                repeat(RES_TABLE_CONFIG_SIZE - 4) { put(0) }

                // Entry offsets table
                for (entryId in 0 until entryCount) {
                    val idx = entryIndexById[entryId]
                    putInt(if (idx != null) idx * 16 else OFFSET_NO_ENTRY)
                }

                // Entries: ResTable_entry (8 bytes) + Res_value (8 bytes)
                sortedEntries.forEachIndexed { keyIndex, entry ->
                    // ResTable_entry
                    putShort(8) // size
                    putShort(ENTRY_FLAG_PUBLIC) // flags
                    putInt(keyIndex) // key string pool index
                    // Res_value
                    putShort(8) // size
                    put(0) // res0
                    put(VALUE_TYPE_INT_COLOR_ARGB8) // dataType
                    putInt(entry.colorInt) // data
                }
            }
            .array()
    }
}
