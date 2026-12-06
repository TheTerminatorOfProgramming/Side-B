@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.screen.equalizer

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import com.ttop.audiodeck.core.model.audiodevice.DeviceAudioProfileSettings
import com.ttop.audiodeck.core.model.equalizer.BassBoostState
import com.ttop.audiodeck.core.model.equalizer.CompressorState
import com.ttop.audiodeck.core.model.equalizer.EqBand
import com.ttop.audiodeck.core.model.equalizer.EqBandCapabilities
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.EqState
import com.ttop.audiodeck.core.model.equalizer.LimiterState
import com.ttop.audiodeck.core.model.equalizer.LoudnessGainState
import com.ttop.audiodeck.core.model.equalizer.ReplayGainState
import com.ttop.audiodeck.core.model.equalizer.VirtualizerState
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqSyncState
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.ButtonGroup
import com.ttop.audiodeck.ui.component.compose.EqualizerWaveform
import com.ttop.audiodeck.ui.component.compose.MaterialSwitch
import com.ttop.audiodeck.ui.component.compose.ShapedText
import com.ttop.audiodeck.ui.component.compose.SwitchCard
import com.ttop.audiodeck.ui.component.compose.TitledCard
import java.util.Locale

@Composable
internal fun EnableEqualizerCard(
    eqState: EqState,
    playerColorScheme: PlayerColorScheme,
    onToggle: () -> Unit
) {
    MaterialSwitch(
        title = stringResource(R.string.enable_equalizer),
        subtitle = if (!eqState.supported) stringResource(R.string.not_supported) else null,
        isChecked = eqState.isUsable,
        enabled = eqState.supported,
        switchColors = SwitchDefaults.colors(
            checkedIconColor = playerColorScheme.primary,
            checkedThumbColor = playerColorScheme.surface,
            checkedTrackColor = playerColorScheme.primary,
            uncheckedIconColor = playerColorScheme.primary.copy(alpha = 0.7f),
            uncheckedThumbColor = playerColorScheme.surface.copy(alpha = 0.9f),
            uncheckedTrackColor = playerColorScheme.primary.copy(alpha = 0.45f),
            disabledCheckedIconColor = playerColorScheme.primary,
            disabledCheckedThumbColor = playerColorScheme.surface.copy(0.5f),
            disabledCheckedTrackColor = playerColorScheme.primary.copy(0.5f),
            disabledUncheckedIconColor = playerColorScheme.primary.copy(0.5f),
            disabledUncheckedThumbColor = playerColorScheme.surface.copy(0.5f),
            disabledUncheckedTrackColor = playerColorScheme.primary.copy(0.25f),
            checkedBorderColor = Color.Transparent,
            uncheckedBorderColor = Color.Transparent,
            disabledCheckedBorderColor = Color.Transparent,
            disabledUncheckedBorderColor = Color.Transparent
        ),
        playerColorScheme = playerColorScheme,
        onClick = onToggle
    )
}

@Composable
internal fun DeviceProfileCard(
    currentDeviceKey: String,
    currentAudioDevice: AudioDevice,
    boundProfile: EqProfile?,
    eqState: EqState,
    eqCurrentProfile: EqProfile,
    savedDevicePrefs: DeviceAudioProfileSettings?,
    playerColorScheme: PlayerColorScheme,
    onBindProfile: (EqProfile, AudioDevice) -> Unit,
    onUnbindDevice: (String) -> Unit,
    onSetPreferredVolume: (AudioDevice, Boolean) -> Unit,
    onSetBitPerfect: (AudioDevice, Boolean) -> Unit
) {
    val context = LocalContext.current
    val deviceName = currentAudioDevice.getDeviceName(context)
    val isBoundToCurrent = boundProfile?.name == eqCurrentProfile.name && !eqCurrentProfile.isCustom
    val switchColors = equalizerCardSwitchColors(playerColorScheme)

    TitledCard(
        title = stringResource(R.string.device_profile_title),
        icon = painterResource(currentAudioDevice.type.iconRes),
        color = playerColorScheme.primary,
        fontSize = TextUnit.Unspecified,
        textAlign = null,
        textColor = playerColorScheme.surface,
    ) { cardContentPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(cardContentPadding)
        ) {
            Text(
                text = deviceName,
                style = MaterialTheme.typography.titleMedium,
                color = playerColorScheme.surface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (boundProfile != null) {
                    stringResource(R.string.bound_to_profile_label, boundProfile.getName(context))
                } else {
                    stringResource(R.string.no_bound_profile_label)
                },
                style = MaterialTheme.typography.bodySmall,
                color = playerColorScheme.surface.copy(alpha = 0.85f)
            )

            Button(
                onClick = {
                    if (isBoundToCurrent) {
                        onUnbindDevice(currentDeviceKey)
                        context.showToast(
                            context.getString(R.string.profile_unbound_from_device, deviceName)
                        )
                    } else {
                        onBindProfile(eqCurrentProfile, currentAudioDevice)
                        context.showToast(
                            context.getString(
                                R.string.profile_bound_to_device,
                                eqCurrentProfile.getName(context),
                                deviceName
                            )
                        )
                    }
                },
                enabled = eqState.isUsable && !eqCurrentProfile.isCustom,
                colors = ButtonDefaults.buttonColors(
                    containerColor = playerColorScheme.surface,
                    contentColor = playerColorScheme.primary,
                    disabledContainerColor = playerColorScheme.surface.copy(0.5f),
                    disabledContentColor = playerColorScheme.primary.copy(0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isBoundToCurrent) {
                        stringResource(R.string.unbind_profile_from_device, deviceName)
                    } else {
                        stringResource(R.string.bind_profile_to_device, deviceName)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = savedDevicePrefs?.preferredVolume != null,
                        role = Role.Switch,
                        onValueChange = { enabled ->
                            onSetPreferredVolume(currentAudioDevice, enabled)
                        }
                    )
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.remember_device_volume),
                    style = MaterialTheme.typography.bodyMedium,
                    color = playerColorScheme.surface,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = savedDevicePrefs?.preferredVolume != null,
                    onCheckedChange = null,
                    colors = switchColors
                )
            }

            if (currentAudioDevice.type == AudioDeviceType.UsbDevice ||
                currentAudioDevice.type == AudioDeviceType.UsbHeadset
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = savedDevicePrefs?.bitPerfectEnabled == true,
                            role = Role.Switch,
                            onValueChange = { enabled ->
                                onSetBitPerfect(currentAudioDevice, enabled)
                            }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.auto_bit_perfect_device),
                        style = MaterialTheme.typography.bodyMedium,
                        color = playerColorScheme.surface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = savedDevicePrefs?.bitPerfectEnabled == true,
                        onCheckedChange = null,
                        colors = switchColors
                    )
                }
            }
        }
    }
}

@Composable
internal fun EqProfileCard(
    eqState: EqState,
    eqCurrentProfile: EqProfile,
    autoEqSyncState: AutoEqSyncState,
    playerColorScheme: PlayerColorScheme,
    onOpenSelector: () -> Unit,
    onDeleteCurrentProfile: () -> Unit,
    onSaveProfile: () -> Unit
) {
    val context = LocalContext.current
    TitledCard(
        title = stringResource(R.string.eq_profile_title),
        titleEndContent = {
            SyncProgressIndicator(
                autoEqSyncState = autoEqSyncState,
                color = playerColorScheme.surface
            )
        },
        icon = painterResource(R.drawable.ic_equalizer_24dp),
        color = playerColorScheme.primary,
        fontSize = TextUnit.Unspecified,
        textAlign = null,
        textColor = playerColorScheme.surface,
    ) { cardContentPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(cardContentPadding)
        ) {
            val containerColor = if (eqState.isUsable) {
                playerColorScheme.surface
            } else {
                playerColorScheme.surface.copy(0.7f)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(containerColor)
                    .clickable(
                        enabled = eqState.isUsable,
                        onClick = onOpenSelector
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = eqCurrentProfile.getName(context),
                    style = MaterialTheme.typography.titleMedium,
                    color = playerColorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    painter = painterResource(R.drawable.ic_arrow_drop_down_24dp),
                    tint = playerColorScheme.primary,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val deleteInteractionSource = remember { MutableInteractionSource() }
                val deleteIsPressed by deleteInteractionSource.collectIsPressedAsState()
                Button(
                    onClick = onDeleteCurrentProfile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = playerColorScheme.surface,
                        contentColor = playerColorScheme.primary,
                        disabledContainerColor = playerColorScheme.surface.copy(0.5f),
                        disabledContentColor = playerColorScheme.primary.copy(0.5f)
                    ),
                    shape = if (deleteIsPressed) {
                        ButtonGroupDefaults.connectedLeadingButtonPressShape
                    } else {
                        ButtonGroupDefaults.connectedLeadingButtonShape
                    },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    enabled = eqState.isUsable && !eqCurrentProfile.isCustom,
                    interactionSource = deleteInteractionSource,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(painterResource(R.drawable.ic_delete_24dp), null)
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.delete_action))
                }

                val saveInteractionSource = remember { MutableInteractionSource() }
                val saveIsPressed by saveInteractionSource.collectIsPressedAsState()
                Button(
                    onClick = onSaveProfile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = playerColorScheme.surface,
                        contentColor = playerColorScheme.primary,
                        disabledContainerColor = playerColorScheme.surface.copy(0.5f),
                        disabledContentColor = playerColorScheme.primary.copy(0.5f)
                    ),
                    shape = if (saveIsPressed) {
                        ButtonGroupDefaults.connectedTrailingButtonPressShape
                    } else {
                        ButtonGroupDefaults.connectedTrailingButtonShape
                    },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    enabled = eqState.isUsable && eqCurrentProfile.isCustom,
                    interactionSource = saveInteractionSource,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(painterResource(R.drawable.ic_save_24dp), null)
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@Composable
internal fun GraphicEqualizerCard(
    eqState: EqState,
    eqBands: List<EqBand>,
    eqBandCapabilities: EqBandCapabilities,
    playerColorScheme: PlayerColorScheme,
    onRequestBandCountChange: (Int) -> Unit,
    onBandGainChangeFinished: (Int, Float) -> Unit,
    onFlattenBands: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    var showBandCountSelector by rememberSaveable(eqState.preferredBandCount) {
        mutableStateOf(false)
    }
    val availableBandCounts = remember(eqBandCapabilities, eqState.proMode) {
        eqBandCapabilities.getAvailableBandCounts(eqState.proMode)
    }
    val bandResponseValues = remember(eqBands) {
        mutableStateListOf<Float>().apply {
            eqBands.forEach { add(it.value) }
        }
    }

    val containerColor = if (eqState.isUsable) {
        playerColorScheme.surface
    } else {
        playerColorScheme.surface.copy(0.5f)
    }
    val contentColor = if (eqState.isUsable) {
        playerColorScheme.primary
    } else {
        playerColorScheme.primary.copy(0.5f)
    }

    TitledCard(
        title = stringResource(R.string.graphic_eq_label),
        icon = painterResource(R.drawable.ic_graphic_eq_24dp),
        fontSize = TextUnit.Unspecified,
        textAlign = null,
        textColor = playerColorScheme.surface,
        titleEndContent = {
            if (eqBandCapabilities.hasMultipleBandConfigurations) {
                ShapedText(
                    text = stringResource(
                        R.string.graphic_eq_band_count,
                        eqState.preferredBandCount
                    ),
                    style = MaterialTheme.typography.bodySmallEmphasized,
                    shape = CircleShape,
                    enabled = eqState.isUsable,
                    containerColor = containerColor,
                    color = contentColor,
                    onClick = { showBandCountSelector = !showBandCountSelector }
                )
            }
        },
        color = playerColorScheme.primary
    ) { cardContentPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(cardContentPadding)
        ) {
            AnimatedVisibility(visible = eqState.enabled && showBandCountSelector) {
                ButtonGroup(
                    onSelected = { newBandCount ->
                        if (newBandCount != eqState.preferredBandCount) {
                            onRequestBandCountChange(newBandCount)
                        }
                    },
                    buttonItems = availableBandCounts,
                    buttonStateResolver = { it == eqState.preferredBandCount },
                    borderColor = playerColorScheme.surface,
                    buttonColors = ToggleButtonDefaults.colors(
                        containerColor = playerColorScheme.surface,
                        contentColor = playerColorScheme.primary,
                        disabledContainerColor = playerColorScheme.primary,
                        disabledContentColor = playerColorScheme.primary,
                        checkedContainerColor = playerColorScheme.primary,
                        checkedContentColor = playerColorScheme.surface,
                    ),
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)
                )
            }

            if (eqBands.isNotEmpty()) {
                EqualizerWaveform(
                    bands = bandResponseValues,
                    valueRange = eqBandCapabilities.bandRange,
                    enabled = eqState.isUsable,
                    color = playerColorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .padding(vertical = 8.dp)
                )
                eqBands.forEachIndexed { index, band ->
                    EQBandSlider(
                        enabled = eqState.isUsable,
                        band = band,
                        playerColorScheme = playerColorScheme,
                        onValueChange = { bandResponseValues[index] = it },
                        onValueChangeFinished = { bandGain ->
                            onBandGainChangeFinished(band.index, bandGain)
                        }
                    )
                }
                val hasNonZeroBand = bandResponseValues.toList().any { it != 0f }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    ResetButton(
                        playerColorScheme = playerColorScheme,
                        enabled = eqState.isUsable && hasNonZeroBand,
                        label = stringResource(R.string.flatten_eq_bands),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                            for (i in bandResponseValues.indices) {
                                bandResponseValues[i] = 0f
                            }
                            onFlattenBands()
                        }
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.eq_empty_bands),
                    style = MaterialTheme.typography.bodyMedium,
                    color = playerColorScheme.surface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
internal fun VirtualizerCard(
    eqState: EqState,
    virtualizer: VirtualizerState,
    playerColorScheme: PlayerColorScheme,
    onSetEnabled: (Boolean) -> Unit,
    onSetStrength: (Float) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val virtualizerActive = eqState.isUsable && virtualizer.enabled
    val sliderState = rememberSyncedSliderState(
        externalValue = virtualizer.strength,
        trackRange = virtualizer.strengthRange
    )
    SwitchCard(
        onCheckedChange = { newValue ->
            hapticFeedback.performHapticFeedback(
                if (newValue) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            )
            onSetEnabled(newValue)
        },
        checked = virtualizer.enabled && eqState.enabled,
        title = stringResource(R.string.virtualizer_label),
        icon = painterResource(R.drawable.ic_headphones_24dp),
        color = playerColorScheme.primary,
        enabled = eqState.isUsable,
        textColor = playerColorScheme.surface,
        switchColors = equalizerCardSwitchColors(playerColorScheme),
        fontSize = TextUnit.Unspecified,
        textAlign = null
    ) { cardContentPadding ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(cardContentPadding)
        ) {
            Slider(
                state = sliderState,
                onValueChange = { sliderState.value = it },
                onValueChangeFinished = { onSetStrength(sliderState.value) },
                enabled = virtualizerActive,
                colors = equalizerSliderColors(playerColorScheme),
                modifier = Modifier.weight(1f)
            )

            val virtualizerPercent = if (virtualizer.strengthRange.endInclusive > 0f) {
                ((sliderState.value * 100f) / virtualizer.strengthRange.endInclusive).toInt()
            } else {
                0
            }
            EQValueText(
                playerColorScheme = playerColorScheme,
                text = "$virtualizerPercent%",
            )
        }
    }
}

@Composable
internal fun BassBoostCard(
    eqState: EqState,
    bassBoost: BassBoostState,
    playerColorScheme: PlayerColorScheme,
    onSetEnabled: (Boolean) -> Unit,
    onSetStrength: (Float) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val bassBoostActive = eqState.isUsable && bassBoost.enabled
    val sliderState = rememberSyncedSliderState(
        externalValue = bassBoost.strength,
        trackRange = bassBoost.strengthRange
    )
    SwitchCard(
        onCheckedChange = { newValue ->
            hapticFeedback.performHapticFeedback(
                if (newValue) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            )
            onSetEnabled(newValue)
        },
        checked = bassBoost.enabled && eqState.enabled,
        title = stringResource(R.string.bassboost_label),
        icon = painterResource(R.drawable.ic_headphones_24dp),
        enabled = eqState.isUsable,
        color = playerColorScheme.primary,
        textColor = playerColorScheme.surface,
        switchColors = equalizerCardSwitchColors(playerColorScheme),
        fontSize = TextUnit.Unspecified,
        textAlign = null
    ) { cardContentPadding ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(cardContentPadding)
        ) {
            Slider(
                state = sliderState,
                onValueChange = { sliderState.value = it },
                onValueChangeFinished = { onSetStrength(sliderState.value) },
                enabled = bassBoostActive,
                colors = equalizerSliderColors(playerColorScheme),
                modifier = Modifier.weight(1f)
            )

            val bassBoostPercent = if (bassBoost.strengthRange.endInclusive > 0f) {
                ((sliderState.value * 100f) / bassBoost.strengthRange.endInclusive).toInt()
            } else {
                0
            }
            EQValueText(
                text = "$bassBoostPercent%",
                playerColorScheme = playerColorScheme
            )
        }
    }
}

@Composable
internal fun LoudnessCard(
    eqState: EqState,
    loudnessGain: LoudnessGainState,
    playerColorScheme: PlayerColorScheme,
    onSetEnabled: (Boolean) -> Unit,
    onSetGain: (Float) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val loudnessActive = eqState.isUsable && loudnessGain.enabled
    val sliderState = rememberSyncedSliderState(
        externalValue = loudnessGain.gainInDb,
        trackRange = loudnessGain.gainRange
    )
    SwitchCard(
        onCheckedChange = { newValue ->
            hapticFeedback.performHapticFeedback(
                if (newValue) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            )
            onSetEnabled(newValue)
        },
        checked = loudnessGain.enabled && eqState.enabled,
        title = stringResource(R.string.loudness_enhancer),
        icon = painterResource(R.drawable.ic_volume_up_24dp),
        enabled = eqState.isUsable,
        color = playerColorScheme.primary,
        textColor = playerColorScheme.surface,
        switchColors = equalizerCardSwitchColors(playerColorScheme),
        fontSize = TextUnit.Unspecified,
        textAlign = null
    ) { cardContentPadding ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(cardContentPadding)
        ) {
            Slider(
                state = sliderState,
                onValueChange = { sliderState.value = it },
                onValueChangeFinished = { onSetGain(sliderState.value) },
                enabled = loudnessActive,
                colors = equalizerSliderColors(playerColorScheme),
                modifier = Modifier.weight(1f)
            )

            EQValueText(
                text = "%.1f dB".format(Locale.ROOT, sliderState.value),
                playerColorScheme = playerColorScheme
            )
        }
    }
}

@Composable
internal fun CompressorCard(
    eqState: EqState,
    compressor: CompressorState,
    playerColorScheme: PlayerColorScheme,
    onUpdate: (
        enabled: Boolean?,
        threshold: Float?,
        ratio: Float?,
        attackTimeMs: Float?,
        releaseTimeMs: Float?,
        kneeWidth: Float?,
        noiseGateThreshold: Float?,
        preGain: Float?,
        postGain: Float?
    ) -> Unit,
    onReset: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val compressorActive = eqState.isUsable && compressor.enabled
    SwitchCard(
        onCheckedChange = { newValue ->
            hapticFeedback.performHapticFeedback(
                if (newValue) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            )
            onUpdate(newValue, null, null, null, null, null, null, null, null)
        },
        checked = compressor.enabled && eqState.enabled,
        title = stringResource(R.string.compressor_label),
        icon = painterResource(R.drawable.ic_instant_mix_24dp),
        enabled = eqState.isUsable,
        color = playerColorScheme.primary,
        textColor = playerColorScheme.surface,
        switchColors = equalizerCardSwitchColors(playerColorScheme),
        fontSize = TextUnit.Unspecified,
        textAlign = null
    ) { cardContentPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(cardContentPadding)
        ) {
            ParameterSlider(
                label = stringResource(R.string.eq_threshold),
                value = compressor.threshold,
                range = compressor.thresholdRange,
                onValueChangeFinished = { onUpdate(null, it, null, null, null, null, null, null, null) },
                unit = " dB",
                playerColorScheme = playerColorScheme,
                enabled = compressorActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_ratio),
                value = compressor.ratio,
                range = compressor.ratioRange,
                onValueChangeFinished = { onUpdate(null, null, it, null, null, null, null, null, null) },
                format = "%.1f:1",
                playerColorScheme = playerColorScheme,
                enabled = compressorActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_attack_time),
                value = compressor.attackTimeMs,
                range = compressor.attackTimeRange,
                onValueChangeFinished = { onUpdate(null, null, null, it, null, null, null, null, null) },
                unit = " ms",
                playerColorScheme = playerColorScheme,
                enabled = compressorActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_release_time),
                value = compressor.releaseTimeMs,
                range = compressor.releaseTimeRange,
                onValueChangeFinished = { onUpdate(null, null, null, null, it, null, null, null, null) },
                unit = " ms",
                playerColorScheme = playerColorScheme,
                enabled = compressorActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_knee_width),
                value = compressor.kneeWidth,
                range = compressor.kneeWidthRange,
                onValueChangeFinished = { onUpdate(null, null, null, null, null, it, null, null, null) },
                unit = " dB",
                playerColorScheme = playerColorScheme,
                enabled = compressorActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_noise_gate),
                value = compressor.noiseGateThreshold,
                range = compressor.noiseGateThresholdRange,
                onValueChangeFinished = { onUpdate(null, null, null, null, null, null, it, null, null) },
                unit = " dB",
                playerColorScheme = playerColorScheme,
                enabled = compressorActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_pre_gain),
                value = compressor.preGain,
                range = compressor.preGainRange,
                onValueChangeFinished = { onUpdate(null, null, null, null, null, null, null, it, null) },
                unit = " dB",
                playerColorScheme = playerColorScheme,
                enabled = compressorActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_post_gain),
                value = compressor.postGain,
                range = compressor.postGainRange,
                onValueChangeFinished = { onUpdate(null, null, null, null, null, null, null, null, it) },
                unit = " dB",
                playerColorScheme = playerColorScheme,
                enabled = compressorActive
            )
            Spacer(Modifier.height(4.dp))
            ResetButton(
                playerColorScheme = playerColorScheme,
                enabled = compressorActive,
                onClick = onReset
            )
        }
    }
}

@Composable
internal fun LimiterCard(
    eqState: EqState,
    limiter: LimiterState,
    playerColorScheme: PlayerColorScheme,
    onUpdate: (
        enabled: Boolean?,
        threshold: Float?,
        ratio: Float?,
        attackTimeMs: Float?,
        releaseTimeMs: Float?,
        postGain: Float?
    ) -> Unit,
    onReset: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val limiterActive = eqState.isUsable && limiter.enabled
    SwitchCard(
        onCheckedChange = { newValue ->
            hapticFeedback.performHapticFeedback(
                if (newValue) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            )
            onUpdate(newValue, null, null, null, null, null)
        },
        checked = limiter.enabled && eqState.enabled,
        title = stringResource(R.string.limiter_label),
        icon = painterResource(R.drawable.ic_instant_mix_24dp),
        enabled = eqState.isUsable,
        color = playerColorScheme.primary,
        textColor = playerColorScheme.surface,
        switchColors = equalizerCardSwitchColors(playerColorScheme),
        fontSize = TextUnit.Unspecified,
        textAlign = null
    ) { cardContentPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(cardContentPadding)
        ) {
            ParameterSlider(
                label = stringResource(R.string.eq_threshold),
                value = limiter.threshold,
                range = limiter.thresholdRange,
                onValueChangeFinished = { onUpdate(null, it, null, null, null, null) },
                unit = " dB",
                playerColorScheme = playerColorScheme,
                enabled = limiterActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_ratio),
                value = limiter.ratio,
                range = limiter.ratioRange,
                onValueChangeFinished = { onUpdate(null, null, it, null, null, null) },
                format = "%.1f:1",
                playerColorScheme = playerColorScheme,
                enabled = limiterActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_attack_time),
                value = limiter.attackTimeMs,
                range = limiter.attackTimeRange,
                onValueChangeFinished = { onUpdate(null, null, null, it, null, null) },
                unit = " ms",
                playerColorScheme = playerColorScheme,
                enabled = limiterActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_release_time),
                value = limiter.releaseTimeMs,
                range = limiter.releaseTimeRange,
                onValueChangeFinished = { onUpdate(null, null, null, null, it, null) },
                unit = " ms",
                playerColorScheme = playerColorScheme,
                enabled = limiterActive
            )
            ParameterSlider(
                label = stringResource(R.string.eq_post_gain),
                value = limiter.postGain,
                range = limiter.postGainRange,
                onValueChangeFinished = { onUpdate(null, null, null, null, null, it) },
                unit = " dB",
                playerColorScheme = playerColorScheme,
                enabled = limiterActive
            )
            Spacer(Modifier.height(4.dp))
            ResetButton(
                playerColorScheme = playerColorScheme,
                enabled = limiterActive,
                onClick = onReset
            )
        }
    }
}

@Composable
internal fun ReplayGainCard(
    replayGain: ReplayGainState,
    scanState: com.ttop.audiodeck.playback.ReplayGainScanState,
    playerColorScheme: PlayerColorScheme,
    onModeSelected: (ReplayGainMode) -> Unit,
    onPreampChanged: (Float) -> Unit,
    onPreampWithoutGainChanged: (Float) -> Unit,
    onReset: () -> Unit,
    onStartScan: () -> Unit,
    onCancelScan: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    TitledCard(
        title = stringResource(R.string.replay_gain),
        icon = painterResource(R.drawable.ic_sound_sampler_24dp),
        color = playerColorScheme.primary,
        textColor = playerColorScheme.surface,
        fontSize = TextUnit.Unspecified,
        textAlign = null,
        modifier = Modifier.fillMaxWidth()
    ) { cardContentPadding ->
        Column(modifier = Modifier.padding(cardContentPadding)) {
            ReplayGainModeSelector(playerColorScheme, replayGain) { mode ->
                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                onModeSelected(mode)
            }

            AnimatedVisibility(
                visible = replayGain.mode.isOn,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ParameterSlider(
                        label = stringResource(R.string.rg_with_tag),
                        value = replayGain.preamp,
                        range = -15f..15f,
                        onValueChangeFinished = onPreampChanged,
                        playerColorScheme = playerColorScheme,
                        format = "%+.1f",
                        unit = " dB"
                    )
                    ParameterSlider(
                        label = stringResource(R.string.rg_without_tag),
                        value = replayGain.preampWithoutGain,
                        range = -15f..15f,
                        onValueChangeFinished = onPreampWithoutGainChanged,
                        playerColorScheme = playerColorScheme,
                        format = "%+.1f",
                        unit = " dB"
                    )
                    Spacer(Modifier.height(4.dp))
                    ResetButton(
                        playerColorScheme = playerColorScheme,
                        onClick = onReset
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = playerColorScheme.surface.copy(alpha = 0.16f))
            Spacer(Modifier.height(12.dp))

            if (scanState.isScanning || scanState.isPreparing) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (scanState.isPreparing) {
                            stringResource(R.string.rg_scan_preparing)
                        } else {
                            stringResource(
                                R.string.rg_scan_scanning,
                                scanState.currentIndex,
                                scanState.totalCount,
                                scanState.currentTitle
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = playerColorScheme.surface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (scanState.isPreparing) {
                        LinearProgressIndicator(
                            color = playerColorScheme.surface,
                            trackColor = playerColorScheme.surface.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = { scanState.progress },
                            color = playerColorScheme.surface,
                            trackColor = playerColorScheme.surface.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onCancelScan()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = playerColorScheme.surface
                        ),
                        border = BorderStroke(1.dp, playerColorScheme.surface.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = stringResource(R.string.rg_scan_cancel))
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onStartScan()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = playerColorScheme.surface
                        ),
                        border = BorderStroke(1.dp, playerColorScheme.surface.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sound_sampler_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = stringResource(R.string.rg_scan_library))
                    }
                    scanState.statusMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = playerColorScheme.surface.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
