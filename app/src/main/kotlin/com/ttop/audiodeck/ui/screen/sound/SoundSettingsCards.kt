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
    isFixedPitch: Boolean,
    playerColorScheme: PlayerColorScheme,
    onToggleFixedPitch: () -> Unit,
    onResetTempo: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSpeedChangeFinished: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onPitchChangeFinished: () -> Unit,
    onSelectSpeedPreset: (Float) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val sliderColors = soundSettingsSliderColors(playerColorScheme)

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
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(cardContentPadding)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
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

                    SoundSettingsValueText(
                        text = "%.2fx".format(Locale.US, tempoSpeed),
                        color = playerColorScheme.surface,
                        modifier = Modifier.widthIn(min = 48.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val displayedPitch = if (isFixedPitch) tempoSpeed else tempoPitch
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

                    SoundSettingsValueText(
                        text = "%.2fx".format(Locale.US, displayedPitch),
                        color = if (isFixedPitch) {
                            playerColorScheme.surface.copy(alpha = 0.5f)
                        } else {
                            playerColorScheme.surface
                        },
                        modifier = Modifier.widthIn(min = 48.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SpeedPresetButton(
                        label = stringResource(R.string.speed_0_5x),
                        selected = abs(tempoSpeed - 0.5f) < 0.01f,
                        shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                        playerColorScheme = playerColorScheme,
                        onClick = { onSelectSpeedPreset(0.5f) },
                        modifier = Modifier.weight(1f)
                    )
                    SpeedPresetButton(
                        label = stringResource(R.string.speed_1_0x),
                        selected = abs(tempoSpeed - 1.0f) < 0.01f,
                        shape = ShapeDefaults.Small,
                        playerColorScheme = playerColorScheme,
                        onClick = { onSelectSpeedPreset(1.0f) },
                        modifier = Modifier.weight(1f)
                    )
                    SpeedPresetButton(
                        label = stringResource(R.string.speed_1_5x),
                        selected = abs(tempoSpeed - 1.5f) < 0.01f,
                        shape = ShapeDefaults.Small,
                        playerColorScheme = playerColorScheme,
                        onClick = { onSelectSpeedPreset(1.5f) },
                        modifier = Modifier.weight(1f)
                    )
                    SpeedPresetButton(
                        label = stringResource(R.string.speed_2_0x),
                        selected = abs(tempoSpeed - 2.0f) < 0.01f,
                        shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                        playerColorScheme = playerColorScheme,
                        onClick = { onSelectSpeedPreset(2.0f) },
                        modifier = Modifier.weight(1f)
                    )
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
        contentPadding = PaddingValues(8.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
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
    enableAudioEffects: Boolean,
    playerColorScheme: PlayerColorScheme,
    onBitPerfectChange: (Boolean) -> Unit,
    onAudioOffloadChange: (Boolean) -> Unit,
    onAudioFloatOutputChange: (Boolean) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit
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
