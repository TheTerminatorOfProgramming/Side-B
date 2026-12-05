package com.ttop.audiodeck.ui.component.preferences

import android.app.Dialog
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.setFragmentResult
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.colorControlHighlight
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class ColorPickerBottomSheet : BottomSheetDialogFragment() {

    private val preferenceKey: String by lazy {
        requireArguments().getString(ARG_KEY, "")
    }
    private val initialColor: Int by lazy {
        requireArguments().getInt(ARG_COLOR, AndroidColor.RED)
    }
    private val preferenceTitle: String by lazy {
        requireArguments().getString(ARG_TITLE, "")
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        ColorPickerContent(
                            title = preferenceTitle.ifEmpty {
                                stringResource(R.string.color_picker_choose_color)
                            },
                            initialColor = initialColor,
                            onConfirm = { color ->
                                setFragmentResult(
                                    "color_picker_result_$preferenceKey",
                                    Bundle().apply { putInt(RESULT_COLOR, color) }
                                )
                                dismiss()
                            },
                            onCancel = {
                                dismiss()
                            }
                        )
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext()).also { dialog ->
            dialog.setContentView(view)
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.skipCollapsed = true
        }
    }

    companion object {
        const val ARG_KEY = "arg_key"
        const val ARG_COLOR = "arg_color"
        const val ARG_TITLE = "arg_title"
        const val RESULT_COLOR = "result_color"

        fun newInstance(key: String, color: Int, title: String = ""): ColorPickerBottomSheet {
            return ColorPickerBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_KEY, key)
                    putInt(ARG_COLOR, color)
                    putString(ARG_TITLE, title)
                }
            }
        }
    }
}

internal enum class ColorPickerTab {
    PALETTE,
    CUSTOM
}

internal enum class ColorFamily(
    @StringRes val labelRes: Int,
    val indicatorColorArgb: Long?
) {
    ALL(R.string.color_picker_family_all, null),
    RED(R.string.color_picker_family_red, 0xFFE53935),
    ORANGE(R.string.color_picker_family_orange, 0xFFFB8C00),
    YELLOW(R.string.color_picker_family_yellow, 0xFFFDD835),
    GREEN(R.string.color_picker_family_green, 0xFF43A047),
    CYAN(R.string.color_picker_family_cyan, 0xFF00ACC1),
    BLUE(R.string.color_picker_family_blue, 0xFF1E88E5),
    PURPLE(R.string.color_picker_family_purple, 0xFF8E24AA),
    PINK(R.string.color_picker_family_pink, 0xFFD81B60),
    NEUTRAL(R.string.color_picker_family_neutral, 0xFF9E9E9E)
}

internal fun rgbToHsv(argb: Int): Triple<Float, Float, Float> {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f

    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min

    val h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    val s = if (max == 0f) 0f else delta / max
    return Triple(h, s, max)
}

internal fun hsvToArgb(hue: Float, saturation: Float, value: Float): Int {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)

    val c = v * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = v - c

    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

internal fun isColorLight(argb: Int): Boolean {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
    return luminance > 0.55f
}

internal fun formatHexColor(argb: Int): String =
    String.format(Locale.US, "#%06X", argb and 0xFFFFFF)

internal fun parseHexColor(raw: String): Int? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toIntOrNull(16) ?: return null
    return (0xFF shl 24) or (rgb and 0xFFFFFF)
}

internal fun classifyColorFamily(argb: Int): ColorFamily {
    val (h, s, v) = rgbToHsv(argb)
    if (s < 0.15f || v < 0.12f) return ColorFamily.NEUTRAL
    return when {
        h < 15f || h >= 345f -> ColorFamily.RED
        h < 45f -> ColorFamily.ORANGE
        h < 72f -> ColorFamily.YELLOW
        h < 162f -> ColorFamily.GREEN
        h < 200f -> ColorFamily.CYAN
        h < 258f -> ColorFamily.BLUE
        h < 305f -> ColorFamily.PURPLE
        else -> ColorFamily.PINK
    }
}

internal fun filterColorPalette(
    entries: List<Pair<Int, String>>,
    family: ColorFamily,
    query: String
): List<Pair<Int, String>> {
    val q = query.trim().lowercase(Locale.ROOT)
    val qNoHash = q.removePrefix("#")
    return entries.filter { (colorInt, name) ->
        val matchesFamily = family == ColorFamily.ALL || classifyColorFamily(colorInt) == family
        if (!matchesFamily) return@filter false
        if (q.isEmpty()) return@filter true
        val hex = String.format(Locale.US, "%06x", colorInt and 0xFFFFFF)
        name.lowercase(Locale.ROOT).contains(q) || hex.contains(qNoHash)
    }
}

@Composable
fun ColorPickerContent(
    title: String,
    initialColor: Int,
    onConfirm: (Int) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isInPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current

    val primaryColor = if (isInPreview) {
        MaterialTheme.colorScheme.primary
    } else {
        Color(context.primaryColor())
    }
    val surfaceColor = if (isInPreview) {
        MaterialTheme.colorScheme.surface
    } else {
        Color(context.surfaceColor())
    }
    val highlightColor = if (isInPreview) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        Color(context.colorControlHighlight())
    }

    val isTablet = !isInPreview && resources.isTablet
    val columns = if (isTablet) 6 else 5

    val paletteEntries = remember { ColorPalette.sortedColorPairs.toList() }
    val normalizedInitial = (0xFF shl 24) or (initialColor and 0xFFFFFF)

    var selectedColor by remember { mutableIntStateOf(normalizedInitial) }
    val initialInPalette = remember(normalizedInitial, paletteEntries) {
        paletteEntries.any { (it.first and 0xFFFFFF) == (normalizedInitial and 0xFFFFFF) }
    }
    var activeTab by remember {
        mutableStateOf(if (initialInPalette) ColorPickerTab.PALETTE else ColorPickerTab.CUSTOM)
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFamily by remember { mutableStateOf(ColorFamily.ALL) }

    val initialHsv = remember(normalizedInitial) { rgbToHsv(normalizedInitial) }
    var hue by remember { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember { mutableFloatStateOf(initialHsv.second) }
    var brightness by remember { mutableFloatStateOf(initialHsv.third) }
    var hexInput by remember { mutableStateOf(formatHexColor(normalizedInitial).removePrefix("#")) }

    fun applyColorFromPalette(colorInt: Int) {
        val opaque = (0xFF shl 24) or (colorInt and 0xFFFFFF)
        selectedColor = opaque
        val (h, s, v) = rgbToHsv(opaque)
        hue = h
        saturation = s
        brightness = v
        hexInput = formatHexColor(opaque).removePrefix("#")
    }

    fun applyColorFromHsv(newH: Float, newS: Float, newV: Float) {
        hue = ((newH % 360f) + 360f) % 360f
        saturation = newS.coerceIn(0f, 1f)
        brightness = newV.coerceIn(0f, 1f)
        val argb = hsvToArgb(hue, saturation, brightness)
        selectedColor = argb
        hexInput = formatHexColor(argb).removePrefix("#")
    }

    val selectedName = remember(selectedColor, paletteEntries) {
        paletteEntries.firstOrNull { (it.first and 0xFFFFFF) == (selectedColor and 0xFFFFFF) }?.second
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title
        Text(
            text = title,
            color = primaryColor,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Live Color Preview Card
        ColorPreviewCard(
            selectedColor = selectedColor,
            initialColor = normalizedInitial,
            colorName = selectedName ?: stringResource(R.string.color_picker_custom_color),
            primaryColor = primaryColor,
            onReset = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                applyColorFromPalette(normalizedInitial)
            }
        )

        // Palette / Custom Mode Toggle
        ColorPickerModeToggle(
            activeTab = activeTab,
            primaryColor = primaryColor,
            surfaceColor = surfaceColor,
            onTabSelected = { tab ->
                if (tab != activeTab) {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    activeTab = tab
                }
            }
        )

        // Tab Body (consistent height so switching tabs doesn't jump the sheet)
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "color_picker_tab"
        ) { tab ->
            when (tab) {
                ColorPickerTab.PALETTE -> {
                    PalettePickerBody(
                        entries = paletteEntries,
                        selectedColor = selectedColor,
                        selectedFamily = selectedFamily,
                        searchQuery = searchQuery,
                        columns = columns,
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        highlightColor = highlightColor,
                        onFamilySelected = { family ->
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            selectedFamily = family
                        },
                        onSearchQueryChange = { searchQuery = it },
                        onSwatchSelected = { color ->
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            applyColorFromPalette(color)
                        }
                    )
                }

                ColorPickerTab.CUSTOM -> {
                    CustomHsvPickerBody(
                        hue = hue,
                        saturation = saturation,
                        brightness = brightness,
                        selectedColor = selectedColor,
                        hexInput = hexInput,
                        primaryColor = primaryColor,
                        onSvChanged = { newS, newV ->
                            applyColorFromHsv(hue, newS, newV)
                        },
                        onHueChanged = { newH ->
                            applyColorFromHsv(newH, saturation, brightness)
                        },
                        onHexInputChange = { raw ->
                            val filtered = raw
                                .removePrefix("#")
                                .uppercase(Locale.US)
                                .filter { it in '0'..'9' || it in 'A'..'F' }
                                .take(6)
                            hexInput = filtered
                            parseHexColor(filtered)?.let { parsed ->
                                selectedColor = parsed
                                val (h, s, v) = rgbToHsv(parsed)
                                hue = h
                                saturation = s
                                brightness = v
                            }
                        }
                    )
                }
            }
        }

        // Action Footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onCancel()
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(2.dp, primaryColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor)
            ) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = primaryColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onConfirm(selectedColor)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                )
            ) {
                Text(
                    text = stringResource(R.string.color_picker_apply),
                    color = surfaceColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ColorPreviewCard(
    selectedColor: Int,
    initialColor: Int,
    colorName: String,
    primaryColor: Color,
    onReset: () -> Unit
) {
    val hasChanged = (selectedColor and 0xFFFFFF) != (initialColor and 0xFFFFFF)
    val swatchBorder = if (isColorLight(selectedColor)) {
        Color.Black.copy(alpha = 0.2f)
    } else {
        Color.White.copy(alpha = 0.25f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = primaryColor.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(selectedColor))
                    .border(1.5.dp, swatchBorder, RoundedCornerShape(14.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = colorName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatHexColor(selectedColor),
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    color = primaryColor.copy(alpha = 0.8f)
                )
            }

            if (hasChanged) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onReset)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(initialColor))
                                .border(1.dp, primaryColor.copy(alpha = 0.35f), CircleShape)
                        )
                        Text(
                            text = stringResource(R.string.reset_action),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorPickerModeToggle(
    activeTab: ColorPickerTab,
    primaryColor: Color,
    surfaceColor: Color,
    onTabSelected: (ColorPickerTab) -> Unit
) {
    val tabs = listOf(
        Triple(ColorPickerTab.PALETTE, R.string.color_picker_tab_palette, R.drawable.ic_palette_24dp),
        Triple(ColorPickerTab.CUSTOM, R.string.color_picker_tab_custom, R.drawable.ic_tune_24dp)
    )
    val pillShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = pillShape,
        color = Color.Transparent,
        border = BorderStroke(2.dp, primaryColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEach { (tab, labelRes, iconRes) ->
                val isSelected = activeTab == tab
                val label = stringResource(labelRes)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) primaryColor else Color.Transparent)
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clickable { onTabSelected(tab) }
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = if (isSelected) surfaceColor else primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) surfaceColor else primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PalettePickerBody(
    entries: List<Pair<Int, String>>,
    selectedColor: Int,
    selectedFamily: ColorFamily,
    searchQuery: String,
    columns: Int,
    primaryColor: Color,
    surfaceColor: Color,
    highlightColor: Color,
    onFamilySelected: (ColorFamily) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSwatchSelected: (Int) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val filteredEntries = remember(entries, selectedFamily, searchQuery) {
        filterColorPalette(entries, selectedFamily, searchQuery)
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(Unit) {
        val initialIdx = filteredEntries.indexOfFirst { (it.first and 0xFFFFFF) == (selectedColor and 0xFFFFFF) }
        if (initialIdx >= 0) {
            gridState.scrollToItem(initialIdx)
        }
    }
    LaunchedEffect(selectedFamily, searchQuery) {
        gridState.scrollToItem(0)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search Input
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = surfaceColor,
            border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search_24dp),
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(18.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.color_picker_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryColor.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = primaryColor),
                        cursorBrush = SolidColor(primaryColor),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = stringResource(android.R.string.cancel),
                            tint = primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Hue Family Chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(ColorFamily.entries, key = { it.name }) { family ->
                val isSelected = family == selectedFamily
                val chipShape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .clip(chipShape)
                        .background(Color.Transparent)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) highlightColor else primaryColor.copy(alpha = 0.3f),
                            shape = chipShape
                        )
                        .clickable { onFamilySelected(family) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    family.indicatorColorArgb?.let { dotArgb ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(dotArgb))
                        )
                    }
                    Text(
                        text = stringResource(family.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = primaryColor
                    )
                }
            }
        }

        // Swatch Grid
        if (filteredEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.color_picker_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryColor.copy(alpha = 0.65f)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(
                    items = filteredEntries,
                    key = { "${it.first}_${it.second}" }
                ) { (colorInt, name) ->
                    val isSelected = (colorInt and 0xFFFFFF) == (selectedColor and 0xFFFFFF)
                    val outerShape = RoundedCornerShape(16.dp)
                    val innerShape = RoundedCornerShape(12.dp)
                    val checkTint = if (isColorLight(colorInt)) Color.Black else Color.White

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(outerShape)
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .border(2.5.dp, primaryColor, outerShape)
                                        .padding(4.dp)
                                } else {
                                    Modifier
                                }
                            )
                            .clip(if (isSelected) innerShape else outerShape)
                            .background(Color(colorInt))
                            .border(
                                width = 1.dp,
                                color = if (isColorLight(colorInt)) {
                                    Color.Black.copy(alpha = 0.16f)
                                } else {
                                    Color.White.copy(alpha = 0.18f)
                                },
                                shape = if (isSelected) innerShape else outerShape
                            )
                            .semantics {
                                contentDescription = name
                                selected = isSelected
                            }
                            .clickable { onSwatchSelected(colorInt) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check_24dp),
                                contentDescription = null,
                                tint = checkTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomHsvPickerBody(
    hue: Float,
    saturation: Float,
    brightness: Float,
    selectedColor: Int,
    hexInput: String,
    primaryColor: Color,
    onSvChanged: (Float, Float) -> Unit,
    onHueChanged: (Float) -> Unit,
    onHexInputChange: (String) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val r = (selectedColor shr 16) and 0xFF
    val g = (selectedColor shr 8) and 0xFF
    val b = selectedColor and 0xFF

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(348.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 2D Saturation / Brightness Canvas
        SaturationValuePad(
            hue = hue,
            saturation = saturation,
            brightness = brightness,
            selectedColor = selectedColor,
            borderColor = primaryColor.copy(alpha = 0.35f),
            onSvChanged = onSvChanged,
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
        )

        // Rainbow Hue Bar
        HueSpectrumBar(
            hue = hue,
            borderColor = primaryColor.copy(alpha = 0.35f),
            onHueChanged = onHueChanged,
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        )

        // Hex Input + RGB Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    BasicTextField(
                        value = hexInput,
                        onValueChange = onHexInputChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = primaryColor,
                            fontSize = MaterialTheme.typography.titleMedium.fontSize,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(primaryColor),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            RgbBadge(label = "R", value = r, primaryColor = primaryColor)
            RgbBadge(label = "G", value = g, primaryColor = primaryColor)
            RgbBadge(label = "B", value = b, primaryColor = primaryColor)
        }
    }
}

@Composable
private fun SaturationValuePad(
    hue: Float,
    saturation: Float,
    brightness: Float,
    selectedColor: Int,
    borderColor: Color,
    onSvChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val pureHueColor = remember(hue) { Color(hsvToArgb(hue, 1f, 1f)) }
    val currentOnSvChanged by rememberUpdatedState(onSvChanged)
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .border(1.5.dp, borderColor, shape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val s = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val v = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    currentOnSvChanged(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val s = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val v = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        currentOnSvChanged(s, v)
                    }
                ) { change, _ ->
                    change.consume()
                    val s = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val v = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    currentOnSvChanged(s, v)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, pureHueColor)
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black)
                )
            )

            val cx = (saturation.coerceIn(0f, 1f) * size.width)
            val cy = ((1f - brightness.coerceIn(0f, 1f)) * size.height)
            val center = Offset(cx, cy)
            val outerRing = if (isColorLight(selectedColor)) Color.Black else Color.White

            drawCircle(
                color = Color(selectedColor),
                radius = 12.dp.toPx(),
                center = center
            )
            drawCircle(
                color = outerRing,
                radius = 12.dp.toPx(),
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = outerRing.copy(alpha = 0.35f),
                radius = 15.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    borderColor: Color,
    onHueChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val rainbowColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }
    val shape = RoundedCornerShape(16.dp)
    val thumbColor = remember(hue) { Color(hsvToArgb(hue, 1f, 1f)) }
    val currentOnHueChanged by rememberUpdatedState(onHueChanged)

    Box(
        modifier = modifier
            .clip(shape)
            .border(1.5.dp, borderColor, shape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val newHue = (offset.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                    currentOnHueChanged(newHue)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val newHue = (offset.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                        currentOnHueChanged(newHue)
                    }
                ) { change, _ ->
                    change.consume()
                    val newHue = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                    currentOnHueChanged(newHue)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                brush = Brush.horizontalGradient(colors = rainbowColors),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
            )

            val thumbRadius = (size.height / 2f) - 2.dp.toPx()
            val clampedX = ((hue / 360f) * size.width)
                .coerceIn(thumbRadius + 3.dp.toPx(), size.width - thumbRadius - 3.dp.toPx())
            val center = Offset(clampedX, size.height / 2f)

            drawCircle(
                color = thumbColor,
                radius = thumbRadius,
                center = center
            )
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = thumbRadius + 1.5.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
private fun RgbBadge(
    label: String,
    value: Int,
    primaryColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = primaryColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = primaryColor.copy(alpha = 0.7f),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = primaryColor
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ColorPickerPreview() {
    MaterialTheme {
        ColorPickerContent(
            title = "Primary Color",
            initialColor = 0xFF2196F3.toInt(),
            onConfirm = {},
            onCancel = {}
        )
    }
}
