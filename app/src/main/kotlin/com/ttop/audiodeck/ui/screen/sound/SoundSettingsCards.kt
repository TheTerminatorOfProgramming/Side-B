package com.ttop.audiodeck.ui.screen.sound

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.ui.component.compose.IconifiedSliderTrack
import com.ttop.audiodeck.ui.component.compose.TitledCard
import com.ttop.audiodeck.ui.theme.SliderTokens
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun VolumeAndBalanceCard(
    volumeSliderState: SliderState,
    currentVolume: Float,
    volumeEnabled: Boolean,
    balanceSliderState: SliderState,
    enableAudioEffects: Boolean,
    playerColorScheme: PlayerColorScheme,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit,
    onBalanceChange: (Float) -> Unit,
    onBalanceChangeFinished: () -> Unit,
    onResetClick: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val sliderColors = soundSettingsSliderColors(playerColorScheme)

    TitledCard(
        title = stringResource(R.string.volume_label),
        titleEndContent = {
            IconButton(
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    onResetClick()
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_restart_alt_24dp),
                    tint = playerColorScheme.surface,
                    contentDescription = stringResource(R.string.reset_balance),
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        color = playerColorScheme.primary,
        textColor = playerColorScheme.surface,
        fontSize = TextUnit.Unspecified,
        textAlign = null,
        modifier = Modifier.fillMaxWidth()
    ) { cardContentPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(cardContentPadding)
        ) {
            Slider(
                state = volumeSliderState,
                onValueChange = onVolumeChange,
                onValueChangeFinished = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    onVolumeChangeFinished()
                },
                colors = sliderColors,
                track = { sliderState ->
                    IconifiedSliderTrack(
                        state = sliderState,
                        colors = sliderColors,
                        icon = when {
                            currentVolume > 0.50f -> painterResource(R.drawable.ic_volume_up_24dp)
                            currentVolume > 0.10f -> painterResource(R.drawable.ic_volume_down_24dp)
                            else -> painterResource(R.drawable.ic_volume_mute_24dp)
                        },
                        disabledIcon = painterResource(R.drawable.ic_volume_off_24dp),
                        modifier = Modifier.height(SliderTokens.LargeTrackHeight)
                    )
                },
                enabled = volumeEnabled,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = enableAudioEffects) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Slider(
                            state = balanceSliderState,
                            onValueChange = onBalanceChange,
                            onValueChangeFinished = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.SegmentFrequentTick
                                )
                                onBalanceChangeFinished()
                            },
                            colors = sliderColors,
                            track = {
                                SliderDefaults.CenteredTrack(
                                    sliderState = it,
                                    colors = sliderColors,
                                    trackCornerSize = SliderTokens.TrackCornerSize,
                                    modifier = Modifier.height(SliderTokens.LargeTrackHeight)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.balance_left),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Start,
                                color = playerColorScheme.surface,
                                style = MaterialTheme.typography.bodySmall
                            )

                            Text(
                                text = stringResource(R.string.balance_right),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.End,
                                color = playerColorScheme.surface,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SpeedAndPitchCard(
    visible: Boolean,
    tempoSpeedSliderState: SliderState,
    tempoPitchSliderState: SliderState,
    tempoSpeed: Float,
    tempoPitch: Float,
    speedRange: ClosedFloatingPointRange<Float>,
    pitchRange: ClosedFloatingPointRange<Float>,
    isFixedPitch: Boolean,
    playerColorScheme: PlayerColorScheme,
    onToggleFixedPitch: () -> Unit,
    onResetTempo: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSpeedChangeFinished: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onPitchChangeFinished: () -> Unit,
    onSelectSpeedPreset: (Float) -> Unit,
    onSelectPitchPreset: (Float) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val sliderColors = soundSettingsSliderColors(playerColorScheme)
    val displayedPitch = if (isFixedPitch) tempoSpeed else tempoPitch
    val semitones = com.ttop.audiodeck.core.model.equalizer.TempoState.pitchToSemitones(displayedPitch)
    val tuningHz = com.ttop.audiodeck.core.model.equalizer.TempoState.CONCERT_A_HZ * displayedPitch

    AnimatedVisibility(visible = visible) {
        TitledCard(
            title = stringResource(R.string.speed_and_pitch_label),
            titleEndContent = {
                IconButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onToggleFixedPitch()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        painter = if (isFixedPitch) {
                            painterResource(R.drawable.ic_lock_24dp)
                        } else {
                            painterResource(R.drawable.ic_lock_open_24dp)
                        },
                        tint = playerColorScheme.surface,
                        contentDescription = stringResource(R.string.unlock_pitch_adjustment),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onResetTempo()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_restart_alt_24dp),
                        tint = playerColorScheme.surface,
                        contentDescription = stringResource(R.string.reset_tempo),
                        modifier = Modifier.size(16.dp)
                    )
                }
            },
            color = playerColorScheme.primary,
            textColor = playerColorScheme.surface,
            fontSize = TextUnit.Unspecified,
            textAlign = null,
            modifier = Modifier.fillMaxWidth()
        ) { cardContentPadding ->
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(cardContentPadding)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FineStepChip(
                        label = "-0.01",
                        enabled = tempoSpeed > speedRange.start + 0.001f,
                        playerColorScheme = playerColorScheme,
                        onClick = {
                            val next = (tempoSpeed - 0.01f).coerceIn(speedRange.start, speedRange.endInclusive)
                            onSelectSpeedPreset(next)
                        }
                    )

                    Slider(
                        state = tempoSpeedSliderState,
                        onValueChange = onSpeedChange,
                        onValueChangeFinished = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.SegmentFrequentTick
                            )
                            onSpeedChangeFinished()
                        },
                        colors = sliderColors,
                        track = { sliderState ->
                            IconifiedSliderTrack(
                                state = sliderState,
                                colors = sliderColors,
                                icon = painterResource(R.drawable.ic_speed_24dp),
                                modifier = Modifier.height(SliderTokens.LargeTrackHeight)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    FineStepChip(
                        label = "+0.01",
                        enabled = tempoSpeed < speedRange.endInclusive - 0.001f,
                        playerColorScheme = playerColorScheme,
                        onClick = {
                            val next = (tempoSpeed + 0.01f).coerceIn(speedRange.start, speedRange.endInclusive)
                            onSelectSpeedPreset(next)
                        }
                    )

                    SoundSettingsValueText(
                        text = "%.2fx".format(Locale.US, tempoSpeed),
                        color = playerColorScheme.surface,
                        modifier = Modifier.widthIn(min = 46.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FineStepChip(
                        label = "-½st",
                        enabled = !isFixedPitch && displayedPitch > pitchRange.start + 0.001f,
                        playerColorScheme = playerColorScheme,
                        onClick = {
                            val nextSt = semitones - 0.5f
                            val nextPitch = com.ttop.audiodeck.core.model.equalizer.TempoState
                                .semitonesToPitch(nextSt)
                                .coerceIn(pitchRange.start, pitchRange.endInclusive)
                            onSelectPitchPreset(nextPitch)
                        }
                    )

                    Slider(
                        state = tempoPitchSliderState,
                        onValueChange = onPitchChange,
                        onValueChangeFinished = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.SegmentFrequentTick
                            )
                            onPitchChangeFinished()
                        },
                        colors = sliderColors,
                        track = { sliderState ->
                            IconifiedSliderTrack(
                                state = sliderState,
                                colors = sliderColors,
                                icon = painterResource(R.drawable.ic_edit_audio_24dp),
                                modifier = Modifier.height(SliderTokens.LargeTrackHeight)
                            )
                        },
                        enabled = !isFixedPitch,
                        modifier = Modifier.weight(1f)
                    )

                    FineStepChip(
                        label = "+½st",
                        enabled = !isFixedPitch && displayedPitch < pitchRange.endInclusive - 0.001f,
                        playerColorScheme = playerColorScheme,
                        onClick = {
                            val nextSt = semitones + 0.5f
                            val nextPitch = com.ttop.audiodeck.core.model.equalizer.TempoState
                                .semitonesToPitch(nextSt)
                                .coerceIn(pitchRange.start, pitchRange.endInclusive)
                            onSelectPitchPreset(nextPitch)
                        }
                    )

                    SoundSettingsValueText(
                        text = "%.2fx".format(Locale.US, displayedPitch),
                        color = if (isFixedPitch) {
                            playerColorScheme.surface.copy(alpha = 0.5f)
                        } else {
                            playerColorScheme.surface
                        },
                        modifier = Modifier.widthIn(min = 46.dp)
                    )
                }

                // Musical pitch readout (semitones + concert A reference)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    val semiFormatted = String.format(Locale.US, "%+.1f st", semitones)
                    val hzFormatted = String.format(Locale.US, "A = %.1f Hz", tuningHz)
                    Text(
                        text = stringResource(R.string.pitch_fine_readout, semiFormatted, hzFormatted),
                        style = MaterialTheme.typography.labelSmall,
                        color = playerColorScheme.surface.copy(alpha = if (isFixedPitch) 0.55f else 0.85f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val speedPresets = listOf(
                        0.5f to stringResource(R.string.speed_0_5x),
                        0.75f to "0.75x",
                        1.0f to stringResource(R.string.speed_1_0x),
                        1.25f to "1.25x",
                        1.5f to stringResource(R.string.speed_1_5x),
                        2.0f to stringResource(R.string.speed_2_0x)
                    )
                    speedPresets.forEachIndexed { index, (preset, label) ->
                        SpeedPresetButton(
                            label = label,
                            selected = abs(tempoSpeed - preset) < 0.005f,
                            shape = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShape
                                speedPresets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShape
                                else -> ShapeDefaults.Small
                            },
                            playerColorScheme = playerColorScheme,
                            onClick = { onSelectSpeedPreset(preset) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                AnimatedVisibility(visible = !isFixedPitch) {
                    val pitch432 = com.ttop.audiodeck.core.model.equalizer.TempoState.TUNING_432_HZ_PITCH
                    val pitchPresets = listOf(
                        com.ttop.audiodeck.core.model.equalizer.TempoState.semitonesToPitch(-2f) to "-2st",
                        com.ttop.audiodeck.core.model.equalizer.TempoState.semitonesToPitch(-1f) to "-1st",
                        pitch432 to "432Hz",
                        1.0f to "0st",
                        com.ttop.audiodeck.core.model.equalizer.TempoState.semitonesToPitch(1f) to "+1st",
                        com.ttop.audiodeck.core.model.equalizer.TempoState.semitonesToPitch(2f) to "+2st"
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pitchPresets.forEachIndexed { index, (preset, label) ->
                            SpeedPresetButton(
                                label = label,
                                selected = abs(displayedPitch - preset) < 0.004f,
                                shape = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShape
                                    pitchPresets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShape
                                    else -> ShapeDefaults.Small
                                },
                                playerColorScheme = playerColorScheme,
                                onClick = {
                                    onSelectPitchPreset(
                                        preset.coerceIn(pitchRange.start, pitchRange.endInclusive)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FineStepChip(
    label: String,
    enabled: Boolean,
    playerColorScheme: PlayerColorScheme,
    onClick: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    OutlinedButton(
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        enabled = enabled,
        border = BorderStroke(
            1.dp,
            playerColorScheme.surface.copy(alpha = if (enabled) 0.45f else 0.2f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = playerColorScheme.surface.copy(alpha = 0.14f),
            contentColor = playerColorScheme.surface,
            disabledContainerColor = playerColorScheme.surface.copy(alpha = 0.06f),
            disabledContentColor = playerColorScheme.surface.copy(alpha = 0.4f)
        ),
        shape = ShapeDefaults.Small,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
        modifier = Modifier.height(32.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
internal fun CrossfeedCard(
    visible: Boolean,
    currentMode: com.ttop.audiodeck.core.model.equalizer.CrossfeedMode,
    playerColorScheme: PlayerColorScheme,
    onSelectMode: (com.ttop.audiodeck.core.model.equalizer.CrossfeedMode) -> Unit
) {
    AnimatedVisibility(visible = visible) {
        TitledCard(
            title = stringResource(R.string.crossfeed_title),
            icon = painterResource(R.drawable.ic_headphones_24dp),
            color = playerColorScheme.primary,
            textColor = playerColorScheme.surface,
            fontSize = TextUnit.Unspecified,
            textAlign = null,
            modifier = Modifier.fillMaxWidth()
        ) { cardContentPadding ->
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(cardContentPadding)
            ) {
                Text(
                    text = stringResource(currentMode.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = playerColorScheme.surface.copy(alpha = 0.8f)
                )

                val modes = com.ttop.audiodeck.core.model.equalizer.CrossfeedMode.entries
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    modes.forEachIndexed { index, mode ->
                        SpeedPresetButton(
                            label = stringResource(mode.titleRes),
                            selected = mode == currentMode,
                            shape = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShape
                                modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShape
                                else -> ShapeDefaults.Small
                            },
                            playerColorScheme = playerColorScheme,
                            onClick = { onSelectMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun OutputDeviceAutoProfileCard(
    outputDevice: com.ttop.audiodeck.core.model.audiodevice.AudioDevice,
    autoSwitchEnabled: Boolean,
    savedProfiles: Map<String, com.ttop.audiodeck.core.model.audiodevice.DeviceAudioProfileSettings>,
    playerColorScheme: PlayerColorScheme,
    onToggleAutoSwitch: (Boolean) -> Unit,
    onCaptureCurrentForDevice: () -> Unit,
    onSetVolumeCap: (Float?) -> Unit,
    onClearDeviceProfile: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = LocalHapticFeedback.current
    val switchColors = soundSettingsSwitchColors(playerColorScheme)
    val activeKey = outputDevice.profileKey
    val activeProfile = activeKey?.let { savedProfiles[it] }
    val deviceName = outputDevice.getDeviceName(context)

    TitledCard(
        title = stringResource(R.string.auto_switch_device_profiles_title),
        icon = painterResource(outputDevice.type.iconRes),
        color = playerColorScheme.primary,
        textColor = playerColorScheme.surface,
        fontSize = TextUnit.Unspecified,
        textAlign = null,
        modifier = Modifier.fillMaxWidth()
    ) { cardContentPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(cardContentPadding)
        ) {
            LabeledSwitch(
                checked = autoSwitchEnabled,
                title = stringResource(R.string.auto_switch_device_profiles_toggle),
                description = stringResource(R.string.auto_switch_device_profiles_desc),
                playerColorScheme = playerColorScheme,
                switchColors = switchColors,
                onStateChange = onToggleAutoSwitch,
                modifier = Modifier.fillMaxWidth()
            )

            if (activeKey != null) {
                val crossfeedLabel = activeProfile?.crossfeedMode?.let { stringResource(it.titleRes) }
                Text(
                    text = if (activeProfile != null) {
                        buildString {
                            append(stringResource(R.string.device_profile_active_summary, deviceName))
                            val parts = buildList {
                                activeProfile.preferredVolume?.let { add("Vol ${(it * 100).toInt()}%") }
                                activeProfile.maxVolumeCap?.let { add("Cap ${(it * 100).toInt()}%") }
                                crossfeedLabel?.let { add("BS2B $it") }
                                activeProfile.replayGainMode?.let { add("RG ${it.name}") }
                                activeProfile.balanceCenter?.takeIf { abs(it) > 0.01f }?.let {
                                    add("Bal ${String.format(Locale.US, "%+.0f%%", it * 100)}")
                                }
                                if (activeProfile.bitPerfectEnabled == true) add("Bit-Perfect")
                            }
                            if (parts.isNotEmpty()) {
                                append(" • ")
                                append(parts.joinToString(", "))
                            }
                        }
                    } else {
                        stringResource(R.string.device_profile_none_saved, deviceName)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = playerColorScheme.surface.copy(alpha = 0.85f)
                )

                // Volume cap presets for the active device
                Text(
                    text = stringResource(R.string.device_volume_cap_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = playerColorScheme.surface
                )
                val capOptions = listOf<Pair<Float?, String>>(
                    null to stringResource(R.string.off_label),
                    0.70f to "70%",
                    0.80f to "80%",
                    0.90f to "90%"
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    capOptions.forEachIndexed { index, (cap, label) ->
                        val isSelected = if (cap == null) {
                            activeProfile?.maxVolumeCap == null
                        } else {
                            activeProfile?.maxVolumeCap != null && abs(activeProfile.maxVolumeCap - cap) < 0.02f
                        }
                        SpeedPresetButton(
                            label = label,
                            selected = isSelected,
                            shape = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShape
                                capOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShape
                                else -> ShapeDefaults.Small
                            },
                            playerColorScheme = playerColorScheme,
                            onClick = { onSetVolumeCap(cap) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onCaptureCurrentForDevice()
                        },
                        border = BorderStroke(1.dp, playerColorScheme.surface),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = playerColorScheme.surface,
                            contentColor = playerColorScheme.primary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_save_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.save_current_profile_to_device),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (activeProfile != null) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onClearDeviceProfile(activeKey)
                            },
                            border = BorderStroke(1.dp, playerColorScheme.surface.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = playerColorScheme.surface
                            )
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete_24dp),
                                contentDescription = stringResource(R.string.delete_action),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Other saved device profiles
            val otherProfiles = savedProfiles.values.filter { it.deviceKey != activeKey }
            if (otherProfiles.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.saved_device_profiles_count, otherProfiles.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = playerColorScheme.surface.copy(alpha = 0.75f),
                    modifier = Modifier.padding(top = 4.dp)
                )
                otherProfiles.forEach { saved ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painter = painterResource(saved.deviceType.iconRes),
                            contentDescription = null,
                            tint = playerColorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = saved.deviceName,
                            style = MaterialTheme.typography.bodySmall,
                            color = playerColorScheme.surface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onClearDeviceProfile(saved.deviceKey) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close_24dp),
                                contentDescription = stringResource(R.string.delete_action),
                                tint = playerColorScheme.surface.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedPresetButton(
    label: String,
    selected: Boolean,
    shape: Shape,
    playerColorScheme: PlayerColorScheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = LocalHapticFeedback.current
    OutlinedButton(
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        border = if (selected) {
            BorderStroke(1.5.dp, playerColorScheme.surface)
        } else {
            BorderStroke(1.dp, playerColorScheme.surface.copy(alpha = 0.45f))
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) {
                playerColorScheme.surface
            } else {
                playerColorScheme.surface.copy(alpha = 0.18f)
            },
            contentColor = if (selected) {
                playerColorScheme.primary
            } else {
                playerColorScheme.surface
            }
        ),
        shape = shape,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun AdvancedSoundSettingsCard(
    bitPerfect: Boolean,
    audioOffload: Boolean,
    audioFloatOutput: Boolean,
    skipSilence: Boolean,
    monoDownmix: Boolean,
    clipGuard: Boolean,
    enableAudioEffects: Boolean,
    dspAvailable: Boolean,
    playerColorScheme: PlayerColorScheme,
    onBitPerfectChange: (Boolean) -> Unit,
    onAudioOffloadChange: (Boolean) -> Unit,
    onAudioFloatOutputChange: (Boolean) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onMonoDownmixChange: (Boolean) -> Unit,
    onClipGuardChange: (Boolean) -> Unit
) {
    val switchColors = soundSettingsSwitchColors(playerColorScheme)

    TitledCard(
        title = stringResource(R.string.advanced_settings),
        color = playerColorScheme.primary,
        textColor = playerColorScheme.surface,
        fontSize = TextUnit.Unspecified,
        textAlign = null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            LabeledSwitch(
                checked = monoDownmix,
                enabled = dspAvailable,
                title = stringResource(R.string.mono_downmix_title),
                description = stringResource(R.string.mono_downmix_description),
                playerColorScheme = playerColorScheme,
                switchColors = switchColors,
                onStateChange = onMonoDownmixChange
            )

            LabeledSwitch(
                checked = clipGuard,
                enabled = dspAvailable,
                title = stringResource(R.string.clip_guard_title),
                description = stringResource(R.string.clip_guard_description),
                playerColorScheme = playerColorScheme,
                switchColors = switchColors,
                onStateChange = onClipGuardChange
            )

            LabeledSwitch(
                checked = bitPerfect,
                title = stringResource(R.string.bit_perfect_title),
                description = stringResource(R.string.bit_perfect_description),
                playerColorScheme = playerColorScheme,
                switchColors = switchColors,
                onStateChange = onBitPerfectChange
            )

            LabeledSwitch(
                checked = audioOffload,
                title = stringResource(R.string.enable_audio_offload_title),
                description = stringResource(R.string.enable_audio_offload_description),
                enabled = !bitPerfect,
                playerColorScheme = playerColorScheme,
                switchColors = switchColors,
                onStateChange = onAudioOffloadChange
            )

            LabeledSwitch(
                checked = audioFloatOutput,
                title = stringResource(R.string.enable_audio_float_output_title),
                description = stringResource(R.string.enable_audio_float_output_description),
                playerColorScheme = playerColorScheme,
                switchColors = switchColors,
                onStateChange = onAudioFloatOutputChange
            )

            LabeledSwitch(
                checked = skipSilence,
                enabled = enableAudioEffects,
                title = stringResource(R.string.skip_silence_title),
                description = stringResource(R.string.skip_silence_description),
                playerColorScheme = playerColorScheme,
                switchColors = switchColors,
                onStateChange = onSkipSilenceChange
            )
        }
    }
}
