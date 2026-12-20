package com.ttop.audiodeck.ui.screen.equalizer

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.equalizer.EqBand
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.ReplayGainState
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqProfile
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqSyncState
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.local.room.AutoEqEntity
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import com.ttop.audiodeck.ui.component.compose.ButtonGroup
import java.util.Locale

internal const val PRESET_NAME_MAX_LENGTH = 48

private class FloatRef(var value: Float)

@Composable
internal fun rememberSyncedSliderState(
    externalValue: Float,
    trackRange: ClosedFloatingPointRange<Float>
): SliderState {
    val sliderState = rememberSliderState(
        value = externalValue,
        trackRange = trackRange
    )
    val lastExternalValue = remember { FloatRef(externalValue) }
    SideEffect {
        if (lastExternalValue.value != externalValue) {
            lastExternalValue.value = externalValue
            sliderState.value = externalValue
        }
    }
    return sliderState
}

@Composable
internal fun EQBandSlider(
    enabled: Boolean,
    band: EqBand,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme
) {
    val hapticFeedback = LocalHapticFeedback.current
    val bandSliderState = rememberSyncedSliderState(
        externalValue = band.value,
        trackRange = band.valueRange
    )
    val bandLevel = bandSliderState.value

    val resetBandToZero = {
        if (enabled && bandSliderState.value != 0f) {
            bandSliderState.value = 0f
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            onValueChange(0f)
            onValueChangeFinished(0f)
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = band.readableFrequency,
            style = MaterialTheme.typography.bodySmall,
            color = playerColorScheme.surface,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .width(48.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(
                    enabled = enabled && bandLevel != 0f,
                    onClick = resetBandToZero
                )
                .padding(vertical = 4.dp)
        )

        Slider(
            state = bandSliderState,
            onValueChange = { newValue ->
                val previousValue = bandSliderState.value
                val crossedZero = (previousValue < 0f && newValue >= 0f) ||
                    (previousValue > 0f && newValue <= 0f)
                if (crossedZero) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                }
                bandSliderState.value = newValue
                onValueChange(newValue)
            },
            onValueChangeFinished = { onValueChangeFinished(bandSliderState.value) },
            enabled = enabled,
            colors = equalizerSliderColors(playerColorScheme),
            modifier = Modifier.weight(1f)
        )

        EQValueText(
            playerColorScheme = playerColorScheme,
            text = "%+.1f dB".format(Locale.ROOT, bandLevel),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(
                    enabled = enabled && bandLevel != 0f,
                    onClick = resetBandToZero
                )
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
internal fun ParameterSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChangeFinished: (Float) -> Unit,
    format: String = "%.1f",
    unit: String = "",
    playerColorScheme: PlayerColorScheme,
    enabled: Boolean = true
) {
    val paramSliderState = rememberSyncedSliderState(
        externalValue = value,
        trackRange = range
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = playerColorScheme.surface,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Slider(
                state = paramSliderState,
                onValueChange = { paramSliderState.value = it },
                onValueChangeFinished = { onValueChangeFinished(paramSliderState.value) },
                enabled = enabled,
                colors = equalizerSliderColors(playerColorScheme),
                modifier = Modifier.weight(1f)
            )

            EQValueText(
                text = (format + unit).format(Locale.ROOT, paramSliderState.value),
                playerColorScheme = playerColorScheme
            )
        }
    }
}

@Composable
internal fun ReplayGainModeSelector(
    playerColorScheme: PlayerColorScheme,
    replayGain: ReplayGainState,
    onModeSelected: (ReplayGainMode) -> Unit
) {
    ButtonGroup(
        onSelected = onModeSelected,
        buttonItems = replayGain.availableModes.toList(),
        borderColor = playerColorScheme.surface,
        buttonColors = ToggleButtonDefaults.colors(
            containerColor = playerColorScheme.surface,
            contentColor = playerColorScheme.primary,
            disabledContainerColor = playerColorScheme.primary,
            disabledContentColor = playerColorScheme.primary,
            checkedContainerColor = playerColorScheme.primary,
            checkedContentColor = playerColorScheme.surface,
        ),
        buttonStateResolver = { mode -> mode == replayGain.mode },
        buttonIconResolver = { mode, isChecked ->
            if (isChecked) when (mode) {
                ReplayGainMode.Album -> painterResource(R.drawable.ic_album_24dp)
                ReplayGainMode.Track -> painterResource(R.drawable.ic_music_note_24dp)
                else -> null
            } else {
                null
            }
        },
        buttonTextResolver = { mode ->
            when (mode) {
                ReplayGainMode.Album -> stringResource(R.string.album)
                ReplayGainMode.Track -> stringResource(R.string.track)
                else -> stringResource(R.string.label_none)
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun EqualizerProfileItem(
    profile: EqProfile,
    shapes: ListItemShapes,
    isCurrentProfile: Boolean,
    context: Context,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme
) {
    val profileName = profile.getName(context)
    SegmentedListItem(
        onClick = onClick,
        selected = isCurrentProfile,
        shapes = flatListItemShapes(shapes),
        colors = ListItemDefaults.segmentedColors(
            containerColor = playerColorScheme.primary.copy(alpha = 0.82f),
            selectedContainerColor = playerColorScheme.primary
        ),
        leadingContent = {
            Icon(
                painter = painterResource(
                    if (isCurrentProfile) R.drawable.ic_check_24dp else R.drawable.ic_equalizer_24dp
                ),
                tint = playerColorScheme.surface,
                contentDescription = null
            )
        },
        trailingContent = {
            if (!profile.isCustom) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_24dp),
                            tint = playerColorScheme.surface,
                            contentDescription = stringResource(
                                R.string.edit_profile_content_description,
                                profileName
                            )
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_24dp),
                            tint = playerColorScheme.surface,
                            contentDescription = stringResource(
                                R.string.delete_profile_content_description,
                                profileName
                            )
                        )
                    }
                }
            }
        },
        supportingContent = {
            Text(
                text = profile.getDescription(context),
                style = MaterialTheme.typography.bodySmall,
                color = playerColorScheme.surface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
    ) {
        Text(
            text = profileName,
            color = playerColorScheme.surface,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isCurrentProfile) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun AutoEqProfileItem(
    profile: AutoEqProfile,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = flatListItemShapes(shapes),
        colors = ListItemDefaults.segmentedColors(
            containerColor = playerColorScheme.primary,
            contentColor = playerColorScheme.surface,
            selectedContainerColor = playerColorScheme.primary
        ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = playerColorScheme.surface,
                contentDescription = null
            )
        },
        trailingContent = {
            IconButton(onClick = onDeleteClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete_24dp),
                    tint = playerColorScheme.surface,
                    contentDescription = stringResource(
                        R.string.delete_profile_content_description,
                        profile.name
                    )
                )
            }
        },
        modifier = modifier
    ) {
        Text(
            text = profile.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun RemoteAutoEqProfileItem(
    entity: AutoEqEntity,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = flatListItemShapes(shapes),
        colors = ListItemDefaults.segmentedColors(
            containerColor = playerColorScheme.primary,
            selectedContainerColor = playerColorScheme.primary
        ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = playerColorScheme.surface,
                contentDescription = null
            )
        },
        supportingContent = {
            Text(
                text = "${entity.source} • ${entity.rig} • ${entity.form}",
                style = MaterialTheme.typography.bodySmall,
                color = playerColorScheme.surface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
    ) {
        Text(
            text = entity.label,
            style = MaterialTheme.typography.bodyLarge,
            color = playerColorScheme.surface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun flatListItemShapes(shapes: ListItemShapes): ListItemShapes = shapes.copy(
    shape = shapes.shape,
    selectedShape = shapes.shape,
    pressedShape = shapes.shape,
    focusedShape = shapes.shape,
    hoveredShape = shapes.shape,
    draggedShape = shapes.shape
)

@Composable
internal fun equalizerSliderColors(playerColorScheme: PlayerColorScheme) = SliderDefaults.colors(
    thumbColor = playerColorScheme.surface,
    activeTrackColor = playerColorScheme.surface,
    inactiveTrackColor = playerColorScheme.surface.copy(alpha = 0.3f),
    activeTickColor = playerColorScheme.surface,
    inactiveTickColor = playerColorScheme.surface.copy(alpha = 0.4f),
    disabledThumbColor = playerColorScheme.surface.copy(alpha = 0.45f),
    disabledActiveTrackColor = playerColorScheme.surface.copy(alpha = 0.45f),
    disabledInactiveTrackColor = playerColorScheme.surface.copy(alpha = 0.18f),
    disabledActiveTickColor = playerColorScheme.surface.copy(alpha = 0.3f),
    disabledInactiveTickColor = playerColorScheme.surface.copy(alpha = 0.2f)
)

@Composable
internal fun equalizerCardSwitchColors(playerColorScheme: PlayerColorScheme) = SwitchDefaults.colors(
    checkedIconColor = playerColorScheme.surface,
    checkedThumbColor = playerColorScheme.primary,
    checkedTrackColor = playerColorScheme.surface,
    uncheckedIconColor = playerColorScheme.surface.copy(alpha = 0.8f),
    uncheckedThumbColor = playerColorScheme.primary,
    uncheckedTrackColor = playerColorScheme.surface.copy(alpha = 0.45f),
    disabledCheckedIconColor = playerColorScheme.surface.copy(alpha = 0.5f),
    disabledCheckedThumbColor = playerColorScheme.primary.copy(alpha = 0.5f),
    disabledCheckedTrackColor = playerColorScheme.surface.copy(alpha = 0.35f),
    disabledUncheckedIconColor = playerColorScheme.surface.copy(alpha = 0.5f),
    disabledUncheckedThumbColor = playerColorScheme.primary.copy(alpha = 0.5f),
    disabledUncheckedTrackColor = playerColorScheme.surface.copy(alpha = 0.25f),
    checkedBorderColor = Color.Transparent,
    uncheckedBorderColor = Color.Transparent,
    disabledCheckedBorderColor = Color.Transparent,
    disabledUncheckedBorderColor = Color.Transparent
)

@Composable
internal fun EQValueText(
    text: String,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = playerColorScheme.surface,
        maxLines = 1,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier.width(56.dp)
    )
}

@Composable
internal fun ResetButton(
    playerColorScheme: PlayerColorScheme,
    enabled: Boolean = true,
    label: String = stringResource(R.string.reset_action),
    onClick: () -> Unit
) {
    val contentColor = playerColorScheme.surface.copy(alpha = if (enabled) 1f else 0.5f)
    TextButton(
        onClick = onClick,
        enabled = enabled
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_restart_alt_24dp),
            tint = contentColor,
            contentDescription = null
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(
            text = label,
            color = contentColor
        )
    }
}

@Composable
internal fun SyncProgressIndicator(
    autoEqSyncState: AutoEqSyncState,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (autoEqSyncState is AutoEqSyncState.Syncing) {
        if (autoEqSyncState.isIndeterminate) {
            CircularProgressIndicator(
                color = color,
                trackColor = color.copy(alpha = 0.25f),
                strokeWidth = 3.dp,
                modifier = modifier.size(24.dp)
            )
        } else {
            CircularProgressIndicator(
                progress = { autoEqSyncState.fraction },
                color = color,
                trackColor = color.copy(alpha = 0.25f),
                strokeWidth = 3.dp,
                modifier = modifier.size(24.dp)
            )
        }
    }
}
