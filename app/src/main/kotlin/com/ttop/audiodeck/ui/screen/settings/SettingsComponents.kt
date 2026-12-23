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

package com.ttop.audiodeck.ui.screen.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ripple
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.colorControlHighlight
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ApplyDialogWindowUiEffect
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithRadio
import com.ttop.audiodeck.ui.component.compose.UiEffectSurface
import com.ttop.audiodeck.ui.component.compose.rememberHostModalBottomSheetProperties
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import kotlin.math.roundToInt

/**
 * Resolved colors for the Settings screen, mirroring the activity's AppCompat theme attributes
 * (`?attr/colorPrimary`, `?attr/colorSurface`, `?attr/colorControlHighlight`) across MD3, Auto,
 * and Custom themes, with safe fallbacks for Compose Preview inspection mode.
 */
@Immutable
data class SettingsThemeColors(
    val primary: Color,
    val surface: Color,
    val highlight: Color
)

@Composable
fun rememberSettingsThemeColors(): SettingsThemeColors {
    val isPreview = LocalInspectionMode.current
    val scheme = MaterialTheme.colorScheme
    if (isPreview) {
        return SettingsThemeColors(
            primary = scheme.primary,
            surface = scheme.surface,
            highlight = scheme.primary.copy(alpha = 0.14f)
        )
    }
    val context = LocalContext.current
    return remember(context, scheme) {
        SettingsThemeColors(
            primary = Color(context.primaryColor()),
            surface = Color(context.surfaceColor()),
            highlight = Color(context.colorControlHighlight())
        )
    }
}

/**
 * Replaces `preference_category_title.xml` and `preference_category_title_summary.xml`.
 */
@Composable
fun SettingsCategoryHeader(
    title: String?,
    summary: String?,
    colors: SettingsThemeColors,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!title.isNullOrEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!summary.isNullOrEmpty()) {
            Text(
                text = summary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (!title.isNullOrEmpty()) 8.dp else 0.dp)
            )
        }
    }
}

/**
 * Replaces `ThemePreference` (`list_item_view_custom_widget_no_title.xml` + `preference_widget_general_theme.xml`).
 */
@Composable
fun SettingsThemeSelectorRow(
    selectedTheme: String,
    onThemeSelected: (String) -> Unit,
    colors: SettingsThemeColors,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val options = listOf(
        Triple(GeneralTheme.MD3, stringResource(R.string.follow_system_md3), R.drawable.ic_style_24dp),
        Triple(GeneralTheme.AUTO, stringResource(R.string.follow_system), R.drawable.ic_contrast_24dp),
        Triple(GeneralTheme.CUSTOM, stringResource(R.string.custom_theme), R.drawable.ic_brush_24dp),
        Triple(GeneralTheme.ALBUM_ART, stringResource(R.string.theme_album_art), R.drawable.ic_wallpaper_24dp)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val rows = options.chunked(2)
        rows.forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowOptions.forEach { (themeValue, label, iconRes) ->
                    val isSelected = selectedTheme == themeValue ||
                        (selectedTheme !in listOf(GeneralTheme.MD3, GeneralTheme.AUTO, GeneralTheme.CUSTOM, GeneralTheme.ALBUM_ART) &&
                            themeValue == GeneralTheme.MD3)

                    val containerColor = if (isSelected) colors.primary else colors.surface
                    val contentColor = if (isSelected) colors.surface else colors.primary

                    Surface(
                        onClick = {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onThemeSelected(themeValue)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = containerColor,
                        contentColor = contentColor,
                        border = BorderStroke(1.5.dp, colors.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Replaces `list_item_view_switch.xml` (`SwitchPreferenceCompat`).
 */
@Composable
fun SettingsSwitchRow(
    @DrawableRes iconRes: Int,
    title: String,
    summary: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    colors: SettingsThemeColors,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onValueChange = { newValue ->
                    haptic.performHapticFeedback(
                        if (newValue) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                    )
                    onCheckedChange(newValue)
                }
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(24.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp, end = 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
            if (summary.isNotEmpty()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.primary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            interactionSource = interactionSource,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.surface,
                checkedTrackColor = colors.primary,
                checkedBorderColor = colors.primary,
                uncheckedThumbColor = colors.primary,
                uncheckedTrackColor = colors.surface,
                uncheckedBorderColor = colors.primary,
                disabledCheckedThumbColor = colors.surface.copy(alpha = 0.5f),
                disabledCheckedTrackColor = colors.primary.copy(alpha = 0.5f),
                disabledCheckedBorderColor = colors.primary.copy(alpha = 0.5f),
                disabledUncheckedThumbColor = colors.primary.copy(alpha = 0.5f),
                disabledUncheckedTrackColor = colors.surface.copy(alpha = 0.5f),
                disabledUncheckedBorderColor = colors.primary.copy(alpha = 0.5f)
            )
        )
    }
}

/**
 * Replaces `list_item_view.xml`, `ModernColorPreferenceCompat`, and `ProgressIndicatorPreference`.
 */
@Composable
fun SettingsActionRow(
    @DrawableRes iconRes: Int,
    title: String,
    summary: String,
    enabled: Boolean,
    colors: SettingsThemeColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(24.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp, end = if (trailingContent != null) 12.dp else 0.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
            if (summary.isNotEmpty()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.primary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        if (trailingContent != null) {
            Box(contentAlignment = Alignment.Center) {
                trailingContent()
            }
        }
    }
}

@Composable
fun SettingsColorPickerRow(
    item: SettingsItem.ColorPicker,
    colors: SettingsThemeColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsActionRow(
        iconRes = item.iconRes,
        title = item.title,
        summary = item.summary,
        enabled = true,
        colors = colors,
        onClick = onClick,
        modifier = modifier,
        trailingContent = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(item.colorInt))
                    .border(1.5.dp, Color.Gray, CircleShape)
            )
        }
    )
}

@Composable
fun SettingsColorSwatches(
    colorInts: List<Int>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        colorInts.forEach { colorInt ->
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(colorInt))
                    .border(1.dp, Color.Gray, CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsLoadingIndicator(colors: SettingsThemeColors) {
    CircularWavyProgressIndicator(
        modifier = Modifier.size(24.dp),
        color = colors.primary,
        trackColor = colors.primary.copy(alpha = 0.2f),
        amplitude = 0.5f,
        wavelength = 10.dp
    )
}

/**
 * Replaces `list_item_view_seekbar.xml`, `list_item_view_seekbar_alt.xml`,
 * `SeekBarWithButtonPreference`, and `CrossfadeSeekBarPreference`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSliderRow(
    item: SettingsItem.Slider,
    colors: SettingsThemeColors,
    onValueCommitted: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onActionButtonClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val steps = (item.max - item.min - 1).coerceAtLeast(0)
    val sliderState = rememberSliderState(
        value = item.value.toFloat(),
        steps = steps,
        trackRange = item.min.toFloat()..item.max.toFloat()
    )
    var sliderPosition by remember(item.key, item.value) { mutableFloatStateOf(item.value.toFloat()) }
    LaunchedEffect(item.value) {
        sliderPosition = item.value.toFloat()
        sliderState.value = item.value.toFloat()
    }
    val displayInt = sliderPosition.roundToInt().coerceIn(item.min, item.max)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = if (item.actionButtonLabel != null) 0.dp else 16.dp
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(item.iconRes),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                if (item.summary.isNotEmpty()) {
                    Text(
                        text = item.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 40.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Slider(
                state = sliderState,
                onValueChange = { newVal ->
                    val rounded = newVal.roundToInt().coerceIn(item.min, item.max)
                    if (rounded != displayInt) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    }
                    sliderPosition = newVal
                    sliderState.value = newVal
                },
                onValueChangeFinished = {
                    val committed = sliderPosition.roundToInt().coerceIn(item.min, item.max)
                    sliderPosition = committed.toFloat()
                    sliderState.value = committed.toFloat()
                    onValueCommitted(committed)
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                colors = SliderDefaults.colors(
                    thumbColor = colors.primary,
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.primary.copy(alpha = 0.25f),
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                )
            )

            Text(
                text = "$displayInt${item.valueSuffix}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
                modifier = Modifier.padding(end = 8.dp)
            )
        }

        if (item.actionButtonLabel != null && onActionButtonClick != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp, top = 8.dp, bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onActionButtonClick()
                    },
                    border = BorderStroke(2.dp, colors.primary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.actionButtonLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

/**
 * Replaces `TwoButtonPreference` (`list_item_view_two_buttons.xml`).
 */
@Composable
fun SettingsTwoButtonRow(
    item: SettingsItem.TwoButton,
    colors: SettingsThemeColors,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(item.iconRes),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                if (item.summary.isNotEmpty()) {
                    Text(
                        text = item.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 16.dp)
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onPrimaryClick()
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(2.dp, colors.primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary)
            ) {
                Text(
                    text = item.primaryButtonLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.primary
                )
            }

            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onSecondaryClick()
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(2.dp, colors.primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary)
            ) {
                Text(
                    text = item.secondaryButtonLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.primary
                )
            }
        }
    }
}

/**
 * Replaces `item_settings_category.xml` + `bg_settings_category_item.xml` for the tablet/foldable
 * two-pane left category rail.
 */
@Composable
fun SettingsCategoryRailItem(
    category: SettingsCategorySpec,
    isSelected: Boolean,
    isSearching: Boolean,
    matchCount: Int,
    colors: SettingsThemeColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hasMatch = !isSearching || matchCount > 0
    val itemShape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .alpha(if (hasMatch) 1f else 0.35f)
            .clip(itemShape)
            .background(Color.Transparent)
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, colors.highlight, itemShape)
                } else {
                    Modifier
                }
            )
            .semantics {
                role = Role.Tab
                selected = isSelected
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.highlight)
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(category.iconRes),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = category.title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (isSearching && matchCount > 0) {
            Text(
                text = matchCount.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .alpha(0.8f)
            )
        }
    }
}

/**
 * Replaces `bottomSearchCard` in `fragment_settings.xml` and `layout-sw600dp/fragment_settings.xml`.
 */
@Composable
fun SettingsBottomSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    colors: SettingsThemeColors,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current

    UiEffectSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        baseColor = colors.surface,
        accentColor = colors.primary,
        defaultBorder = BorderStroke(2.dp, colors.primary),
        cornerRadiusHintDp = 28.dp,
        useBackdrop = true
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search_24dp),
                contentDescription = stringResource(R.string.search_title),
                tint = colors.primary,
                modifier = Modifier.size(24.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_title),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        color = colors.primary
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { keyboardController?.hide() }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onQueryChange("")
                    },
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(24.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close_24dp),
                        contentDescription = stringResource(R.string.clear_action),
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Native Compose single-choice bottom sheet matching the app's `ShuffleBottomSheetDialogSurface`
 * and `SingleSelectionDialog` styling, removing any dependency on `androidx.preference.ListPreference`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSingleChoiceBottomSheet(
    choice: SettingsItem.Choice,
    colors: SettingsThemeColors,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val bottomCorner = if (isPreview || context.isTablet()) 0.dp else Preferences.bottomSheetCornerRadius.dp
    val selectedIndex = remember(choice.options, choice.selectedValue) {
        choice.options.indexOfFirst { it.value == choice.selectedValue }.coerceAtLeast(0)
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        tonalElevation = 0.dp,
        properties = rememberHostModalBottomSheetProperties()
    ) {
        ApplyDialogWindowUiEffect()

        UiEffectSurface(
            modifier = Modifier.fillMaxWidth(),
            baseColor = colors.surface,
            accentColor = colors.primary,
            defaultBorder = BorderStroke(4.dp, colors.primary),
            cornerRadiusHintDp = 28.dp,
            isBottomSheet = true,
            shape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = bottomCorner,
                bottomEnd = bottomCorner
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BottomSheetDefaults.DragHandle(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = colors.primary
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (choice.dialogTitle.isNotEmpty()) {
                        Text(
                            text = choice.dialogTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }

                    LazyColumn(
                        state = rememberLazyListState(selectedIndex),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(choice.options) { _, option ->
                            DialogListItemWithRadio(
                                color = colors.primary,
                                title = option.label,
                                isSelected = option.value == choice.selectedValue,
                                onClick = {
                                    onSelect(option.value)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
