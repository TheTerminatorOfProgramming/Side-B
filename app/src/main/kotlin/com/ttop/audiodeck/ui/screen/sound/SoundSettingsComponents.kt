package com.ttop.audiodeck.ui.screen.sound

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.BitPerfectState
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.resources.noRippleClickable
import com.ttop.audiodeck.ui.component.compose.ShapedText

@Composable
internal fun soundSettingsSliderColors(playerColorScheme: PlayerColorScheme): SliderColors =
    SliderDefaults.colors(
        thumbColor = playerColorScheme.surface,
        activeTrackColor = playerColorScheme.surface,
        activeTickColor = playerColorScheme.primary,
        inactiveTrackColor = playerColorScheme.primary,
        inactiveTickColor = playerColorScheme.primary,
        disabledThumbColor = playerColorScheme.surface.copy(0.5f),
        disabledActiveTrackColor = playerColorScheme.surface.copy(0.5f),
        disabledActiveTickColor = playerColorScheme.primary.copy(0.5f),
        disabledInactiveTrackColor = playerColorScheme.primary.copy(0.5f),
        disabledInactiveTickColor = playerColorScheme.primary.copy(0.5f)
    )

@Composable
internal fun soundSettingsSwitchColors(playerColorScheme: PlayerColorScheme): SwitchColors =
    SwitchDefaults.colors(
        checkedIconColor = playerColorScheme.surface,
        checkedThumbColor = playerColorScheme.primary,
        checkedTrackColor = playerColorScheme.surface,
        uncheckedIconColor = playerColorScheme.surface,
        uncheckedThumbColor = playerColorScheme.primary,
        uncheckedTrackColor = playerColorScheme.surface,
        disabledCheckedIconColor = playerColorScheme.surface,
        disabledCheckedThumbColor = playerColorScheme.primary.copy(0.5f),
        disabledCheckedTrackColor = playerColorScheme.surface.copy(0.5f),
        disabledUncheckedIconColor = playerColorScheme.surface,
        disabledUncheckedThumbColor = playerColorScheme.primary.copy(0.5f),
        disabledUncheckedTrackColor = playerColorScheme.surface.copy(0.5f),
        checkedBorderColor = Color.Transparent,
        uncheckedBorderColor = Color.Transparent,
        disabledCheckedBorderColor = Color.Transparent,
        disabledUncheckedBorderColor = Color.Transparent
    )

@Composable
internal fun AudioDeviceInfo(
    outputDevice: AudioDevice,
    bitPerfectState: BitPerfectState,
    playerColorScheme: PlayerColorScheme,
    onClick: () -> Unit,
    onInspectSignalPath: (() -> Unit)? = null
) {
    val containerColor = playerColorScheme.primary
    val contentColor = playerColorScheme.surface

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .noRippleClickable(onClick = onClick)
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(outputDevice.type.iconRes),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(R.string.listening_on),
                    color = contentColor,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = outputDevice.getDeviceName(LocalContext.current),
                    style = MaterialTheme.typography.bodyLargeEmphasized,
                    color = contentColor.copy(0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                AnimatedVisibility(
                    visible = bitPerfectState.isActive,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    ShapedText(
                        text = stringResource(
                            R.string.bit_perfect_info,
                            bitPerfectState.encodingLabel,
                            bitPerfectState.sampleRateLabel
                        ),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (onInspectSignalPath != null) {
                androidx.compose.material3.FilledTonalIconButton(
                    onClick = onInspectSignalPath,
                    colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = contentColor.copy(alpha = 0.18f),
                        contentColor = contentColor
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_hub_24dp),
                        contentDescription = stringResource(R.string.signal_path_title),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun LabeledSwitch(
    checked: Boolean,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    playerColorScheme: PlayerColorScheme,
    switchColors: SwitchColors,
    onStateChange: (Boolean) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = {
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.LongPress
                    )
                    onStateChange(!checked)
                }
            )
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                maxLines = 1,
                color = playerColorScheme.surface,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = description,
                color = playerColorScheme.surface.copy(0.75f),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Switch(
            checked = checked,
            enabled = enabled,
            colors = switchColors,
            onCheckedChange = { newValue ->
                if (newValue) {
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.ToggleOn
                    )
                } else {
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.ToggleOff
                    )
                }
                onStateChange(newValue)
            },
            thumbContent = {
                if (checked) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        tint = playerColorScheme.surface,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            }
        )
    }
}

@Composable
internal fun SoundSettingsValueText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary
) {
    Text(
        text = text,
        color = color,
        maxLines = 1,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}
