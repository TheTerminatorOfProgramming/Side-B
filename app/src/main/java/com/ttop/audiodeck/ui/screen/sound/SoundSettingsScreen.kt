package com.ttop.audiodeck.ui.screen.sound

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.BitPerfectState
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.IconifiedSliderTrack
import com.ttop.audiodeck.ui.component.compose.LabeledSwitch
import com.ttop.audiodeck.ui.component.compose.ShapedText
import com.ttop.audiodeck.ui.component.compose.TitledCard
import com.ttop.audiodeck.ui.theme.CornerRadiusTokens
import com.ttop.audiodeck.ui.theme.SliderTokens
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.SurfaceColorTokens
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SoundSettingsSheet(
    viewModel: EqualizerViewModel,
    playerViewModel: PlayerViewModel
) {
    val hapticFeedback = LocalHapticFeedback.current

    var expandedSoundSettings by remember { mutableStateOf(false) }
    val outputDevice by viewModel.audioDevice.collectAsState()
    val volume by viewModel.volumeState.collectAsState()
    val bitPerfectState by viewModel.bitPerfectState.collectAsState()

    val bitPerfect by viewModel.bitPerfectAudio.collectAsState()
    val audioOffload by viewModel.audioOffload.collectAsState()
    val audioFloatOutput by viewModel.audioFloatOutput.collectAsState()
    val skipSilence by viewModel.skipSilence.collectAsState()

    val isBitPerfectActuallyActive by remember {
        derivedStateOf { bitPerfect && bitPerfectState.isActive }
    }

    val enableAudioEffects by remember {
        derivedStateOf { audioOffload.not() && isBitPerfectActuallyActive.not() && audioFloatOutput.not() }
    }

    val balance by viewModel.balanceState.collectAsState()
    val tempo by viewModel.tempoState.collectAsState()

    var centerBalance by remember(balance.center) { mutableFloatStateOf(balance.center) }
    var tempoSpeed by remember(tempo.speed) { mutableFloatStateOf(tempo.speed) }
    var tempoPitch by remember(tempo.actualPitch) { mutableFloatStateOf(tempo.actualPitch) }

    var showBitPerfectDialog by remember { mutableStateOf(false) }
    var showAudioOffloadDialog by remember { mutableStateOf(false) }
    var showAudioFloatOutputDialog by remember { mutableStateOf(false) }
    var showSkipSilenceDialog by remember { mutableStateOf(false) }

    if (showBitPerfectDialog) {
        SoundOptionDescriptionDialog(
            playerViewModel = playerViewModel,
            title = stringResource(R.string.bit_perfect_title),
            description = stringResource(R.string.bit_perfect_description)
        ) { showBitPerfectDialog = false }
    }

    if (showAudioOffloadDialog) {
        SoundOptionDescriptionDialog(
            playerViewModel = playerViewModel,
            title = stringResource(R.string.enable_audio_offload_title),
            description = stringResource(R.string.enable_audio_offload_description)
        ) { showAudioOffloadDialog = false }
    }

    if (showAudioFloatOutputDialog) {
        SoundOptionDescriptionDialog(
            playerViewModel = playerViewModel,
            title = stringResource(R.string.enable_audio_float_output_title),
            description = stringResource(R.string.enable_audio_float_output_description)
        ) { showAudioFloatOutputDialog = false }
    }

    if (showSkipSilenceDialog) {
        SoundOptionDescriptionDialog(
            playerViewModel = playerViewModel,
            title = stringResource(R.string.skip_silence_title),
            description = stringResource(R.string.skip_silence_description)
        ) { showSkipSilenceDialog = false }
    }

    BottomSheetDialogSurface(playerViewModel = playerViewModel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.sound_settings),
                    color = playerViewModel.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                AudioDeviceInfo(
                    outputDevice = outputDevice,
                    bitPerfectState = bitPerfectState,
                    expanded = expandedSoundSettings,
                    playerViewModel = playerViewModel,
                    onExpandClick = {
                        hapticFeedback.performHapticFeedback(
                            HapticFeedbackType.Confirm
                        )
                        expandedSoundSettings = expandedSoundSettings.not()
                    }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LabeledSwitch(
                            checked = bitPerfect,
                            text = stringResource(R.string.bit_perfect_title),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            playerViewModel = playerViewModel,
                            icon = { SoundOptionInfoIcon { showBitPerfectDialog = true } },
                            switchColors = SwitchDefaults.colors(
                                checkedIconColor = playerViewModel.colorScheme.surface,
                                checkedThumbColor = playerViewModel.colorScheme.onSurface,
                                checkedTrackColor = playerViewModel.colorScheme.surface,
                                uncheckedIconColor = playerViewModel.colorScheme.surface,
                                uncheckedThumbColor = playerViewModel.colorScheme.onSurface,
                                uncheckedTrackColor = playerViewModel.colorScheme.surface,
                                disabledCheckedIconColor = playerViewModel.colorScheme.surface,
                                disabledCheckedThumbColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledCheckedTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledUncheckedIconColor = playerViewModel.colorScheme.surface,
                                disabledUncheckedThumbColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledUncheckedTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                checkedBorderColor = Color.Transparent,
                                uncheckedBorderColor = Color.Transparent,
                                disabledCheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            )
                        ) { checked ->
                            viewModel.setEnableBitPerfect(checked)
                        }
                        LabeledSwitch(
                            checked = audioOffload,
                            enabled = bitPerfect.not(),
                            text = stringResource(R.string.enable_audio_offload_title),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            switchColors = SwitchDefaults.colors(
                                checkedIconColor = playerViewModel.colorScheme.surface,
                                checkedThumbColor = playerViewModel.colorScheme.onSurface,
                                checkedTrackColor = playerViewModel.colorScheme.surface,
                                uncheckedIconColor = playerViewModel.colorScheme.surface,
                                uncheckedThumbColor = playerViewModel.colorScheme.onSurface,
                                uncheckedTrackColor = playerViewModel.colorScheme.surface,
                                disabledCheckedIconColor = playerViewModel.colorScheme.surface,
                                disabledCheckedThumbColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledCheckedTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledUncheckedIconColor = playerViewModel.colorScheme.surface,
                                disabledUncheckedThumbColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledUncheckedTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                checkedBorderColor = Color.Transparent,
                                uncheckedBorderColor = Color.Transparent,
                                disabledCheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            ),
                            playerViewModel = playerViewModel,
                            icon = { SoundOptionInfoIcon { showAudioOffloadDialog = true } }
                        ) { checked ->
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.Confirm
                            )
                            viewModel.setEnableAudioOffload(checked)
                        }

                        LabeledSwitch(
                            checked = audioFloatOutput,
                            text = stringResource(R.string.enable_audio_float_output_title),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            switchColors = SwitchDefaults.colors(
                                checkedIconColor = playerViewModel.colorScheme.surface,
                                checkedThumbColor = playerViewModel.colorScheme.onSurface,
                                checkedTrackColor = playerViewModel.colorScheme.surface,
                                uncheckedIconColor = playerViewModel.colorScheme.surface,
                                uncheckedThumbColor = playerViewModel.colorScheme.onSurface,
                                uncheckedTrackColor = playerViewModel.colorScheme.surface,
                                disabledCheckedIconColor = playerViewModel.colorScheme.surface,
                                disabledCheckedThumbColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledCheckedTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledUncheckedIconColor = playerViewModel.colorScheme.surface,
                                disabledUncheckedThumbColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledUncheckedTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                checkedBorderColor = Color.Transparent,
                                uncheckedBorderColor = Color.Transparent,
                                disabledCheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            ),
                            playerViewModel = playerViewModel,
                            icon = {
                                SoundOptionInfoIcon {
                                    showAudioFloatOutputDialog = true
                                }
                            }
                        ) { checked ->
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.Confirm
                            )
                            viewModel.setEnableAudioFloatOutput(checked)
                        }

                        LabeledSwitch(
                            checked = skipSilence,
                            enabled = enableAudioEffects,
                            text = stringResource(R.string.skip_silence_title),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            switchColors = SwitchDefaults.colors(
                                checkedIconColor = playerViewModel.colorScheme.surface,
                                checkedThumbColor = playerViewModel.colorScheme.onSurface,
                                checkedTrackColor = playerViewModel.colorScheme.surface,
                                uncheckedIconColor = playerViewModel.colorScheme.surface,
                                uncheckedThumbColor = playerViewModel.colorScheme.onSurface,
                                uncheckedTrackColor = playerViewModel.colorScheme.surface,
                                disabledCheckedIconColor = playerViewModel.colorScheme.surface,
                                disabledCheckedThumbColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledCheckedTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledUncheckedIconColor = playerViewModel.colorScheme.surface,
                                disabledUncheckedThumbColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledUncheckedTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                checkedBorderColor = Color.Transparent,
                                uncheckedBorderColor = Color.Transparent,
                                disabledCheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            ),
                            playerViewModel = playerViewModel,
                            icon = { SoundOptionInfoIcon { showSkipSilenceDialog = true } },
                            modifier = Modifier.testTag("skip_silence_switch")
                        ) { checked ->
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.Confirm
                            )
                            viewModel.setEnableSkipSilences(checked)
                        }
                    }
                }

                TitledCard(
                    title = stringResource(R.string.volume_label),
                    titleEndContent = {
                        IconButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.Confirm
                                )
                                viewModel.setVolume(1f)
                                viewModel.setBalance(0f)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_restart_alt_24dp),
                                tint = playerViewModel.colorScheme.surface,
                                contentDescription = stringResource(R.string.reset_balance),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    containerColor = playerViewModel.colorScheme.onSurface,
                    textColor = playerViewModel.colorScheme.surface,
                    fontSize = TextUnit.Unspecified,
                    textAlign = null,
                    modifier = Modifier.fillMaxWidth()
                ) { cardContentPadding ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(cardContentPadding)
                    ) {
                        Slider(
                            value = volume.currentVolume,
                            valueRange = volume.volumeRange,
                            onValueChange = {
                                viewModel.setVolume(it)
                            },
                            onValueChangeFinished = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.SegmentFrequentTick
                                )
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = playerViewModel.colorScheme.surface,
                                activeTrackColor = playerViewModel.colorScheme.surface,
                                activeTickColor = playerViewModel.colorScheme.onSurface,
                                inactiveTrackColor = playerViewModel.colorScheme.onSurface,
                                inactiveTickColor = playerViewModel.colorScheme.onSurface,
                                disabledThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledActiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledInactiveTrackColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                ),
                                disabledInactiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                    0.5f
                                )
                            ),
                            track = { sliderState ->
                                IconifiedSliderTrack(
                                    state = sliderState,
                                    colors = SliderDefaults.colors(
                                        thumbColor = playerViewModel.colorScheme.surface,
                                        activeTrackColor = playerViewModel.colorScheme.surface,
                                        activeTickColor = playerViewModel.colorScheme.onSurface,
                                        inactiveTrackColor = playerViewModel.colorScheme.onSurface,
                                        inactiveTickColor = playerViewModel.colorScheme.onSurface,
                                        disabledThumbColor = playerViewModel.colorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTrackColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        )
                                    ),
                                    icon = when {
                                        volume.volumePercent > 50 -> painterResource(R.drawable.ic_volume_up_24dp)
                                        volume.volumePercent > 10 -> painterResource(R.drawable.ic_volume_down_24dp)
                                        else -> painterResource(R.drawable.ic_volume_mute_24dp)
                                    },
                                    disabledIcon = painterResource(R.drawable.ic_volume_off_24dp),
                                    modifier = Modifier.height(SliderTokens.LargeTrackHeight)
                                )
                            },
                            enabled = !bitPerfectState.isActive || !bitPerfectState.isVolumeFixed,
                            modifier = Modifier.fillMaxWidth()
                        )

                        AnimatedVisibility(visible = enableAudioEffects) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("balance_slider_container")
                                ) {
                                    Slider(
                                        value = centerBalance,
                                        valueRange = balance.range,
                                        onValueChange = { centerBalance = it },
                                        onValueChangeFinished = {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.SegmentFrequentTick
                                            )
                                            viewModel.setBalance(center = centerBalance)
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = playerViewModel.colorScheme.surface,
                                            activeTrackColor = playerViewModel.colorScheme.surface,
                                            activeTickColor = playerViewModel.colorScheme.onSurface,
                                            inactiveTrackColor = playerViewModel.colorScheme.onSurface,
                                            inactiveTickColor = playerViewModel.colorScheme.onSurface,
                                            disabledThumbColor = playerViewModel.colorScheme.surface.copy(
                                                0.5f
                                            ),
                                            disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                                0.5f
                                            ),
                                            disabledActiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                                0.5f
                                            ),
                                            disabledInactiveTrackColor = playerViewModel.colorScheme.onSurface.copy(
                                                0.5f
                                            ),
                                            disabledInactiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                                0.5f
                                            )
                                        ),
                                        track = {
                                            SliderDefaults.CenteredTrack(
                                                sliderState = it,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = playerViewModel.colorScheme.surface,
                                                    activeTrackColor = playerViewModel.colorScheme.surface,
                                                    activeTickColor = playerViewModel.colorScheme.onSurface,
                                                    inactiveTrackColor = playerViewModel.colorScheme.onSurface,
                                                    inactiveTickColor = playerViewModel.colorScheme.onSurface,
                                                    disabledThumbColor = playerViewModel.colorScheme.surface.copy(
                                                        0.5f
                                                    ),
                                                    disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                                        0.5f
                                                    ),
                                                    disabledActiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                                        0.5f
                                                    ),
                                                    disabledInactiveTrackColor = playerViewModel.colorScheme.onSurface.copy(
                                                        0.5f
                                                    ),
                                                    disabledInactiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                                        0.5f
                                                    )
                                                ),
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
                                            color = playerViewModel.colorScheme.surface,
                                            style = MaterialTheme.typography.bodySmall
                                        )

                                        Text(
                                            text = stringResource(R.string.balance_right),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.End,
                                            color = playerViewModel.colorScheme.surface,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isBitPerfectActuallyActive.not()) {
                    TitledCard(
                        title = stringResource(R.string.speed_and_pitch_label),
                        titleEndContent = {
                            IconButton(
                                onClick = {
                                    hapticFeedback.performHapticFeedback(
                                        HapticFeedbackType.Confirm
                                    )
                                    viewModel.setTempo(isFixedPitch = tempo.isFixedPitch.not())
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    painter = if (tempo.isFixedPitch) {
                                        painterResource(R.drawable.ic_lock_24dp)
                                    } else {
                                        painterResource(R.drawable.ic_lock_open_24dp)
                                    },
                                    tint = playerViewModel.colorScheme.surface,
                                    contentDescription = stringResource(R.string.unlock_pitch_adjustment),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    hapticFeedback.performHapticFeedback(
                                        HapticFeedbackType.Confirm
                                    )
                                    viewModel.setTempo(speed = 1f, pitch = 1f)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_restart_alt_24dp),
                                    tint = playerViewModel.colorScheme.surface,
                                    contentDescription = stringResource(R.string.unlock_pitch_adjustment),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        containerColor = playerViewModel.colorScheme.onSurface,
                        textColor = playerViewModel.colorScheme.surface,
                        fontSize = TextUnit.Unspecified,
                        textAlign = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("speed_pitch_card"),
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
                                    value = tempoSpeed,
                                    valueRange = tempo.speedRange,
                                    onValueChange = { tempoSpeed = it },
                                    onValueChangeFinished = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.SegmentFrequentTick
                                        )
                                        viewModel.setTempo(speed = tempoSpeed)
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = playerViewModel.colorScheme.surface,
                                        activeTrackColor = playerViewModel.colorScheme.surface,
                                        activeTickColor = playerViewModel.colorScheme.onSurface,
                                        inactiveTrackColor = playerViewModel.colorScheme.onSurface,
                                        inactiveTickColor = playerViewModel.colorScheme.onSurface,
                                        disabledThumbColor = playerViewModel.colorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTrackColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        )
                                    ),
                                    track = { sliderState ->
                                        IconifiedSliderTrack(
                                            state = sliderState,
                                            colors = SliderDefaults.colors(
                                                thumbColor = playerViewModel.colorScheme.surface,
                                                activeTrackColor = playerViewModel.colorScheme.surface,
                                                activeTickColor = playerViewModel.colorScheme.onSurface,
                                                inactiveTrackColor = playerViewModel.colorScheme.onSurface,
                                                inactiveTickColor = playerViewModel.colorScheme.onSurface,
                                                disabledThumbColor = playerViewModel.colorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTrackColor = playerViewModel.colorScheme.onSurface.copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                                    0.5f
                                                )
                                            ),
                                            icon = painterResource(R.drawable.ic_speed_24dp),
                                            modifier = Modifier.height(SliderTokens.LargeTrackHeight)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                SoundSettingsValueText(
                                    text = "%.2fx".format(Locale.US, tempoSpeed),
                                    color = playerViewModel.colorScheme.surface,
                                    modifier = Modifier.widthIn(min = 48.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val sliderValue = if (tempo.isFixedPitch) tempoSpeed else tempoPitch
                                Slider(
                                    enabled = tempo.isFixedPitch.not(),
                                    value = sliderValue,
                                    valueRange = tempo.pitchRange,
                                    onValueChange = { tempoPitch = it },
                                    onValueChangeFinished = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.SegmentFrequentTick
                                        )
                                        viewModel.setTempo(pitch = tempoPitch)
                                    },

                                    colors = SliderDefaults.colors(
                                        thumbColor = playerViewModel.colorScheme.surface,
                                        activeTrackColor = playerViewModel.colorScheme.surface,
                                        activeTickColor = playerViewModel.colorScheme.onSurface,
                                        inactiveTrackColor = playerViewModel.colorScheme.onSurface,
                                        inactiveTickColor = playerViewModel.colorScheme.onSurface,
                                        disabledThumbColor = playerViewModel.colorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTrackColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                            0.5f
                                        )
                                    ),
                                    track = { sliderState ->
                                        IconifiedSliderTrack(
                                            state = sliderState,
                                            colors = SliderDefaults.colors(
                                                thumbColor = playerViewModel.colorScheme.surface,
                                                activeTrackColor = playerViewModel.colorScheme.surface,
                                                activeTickColor = playerViewModel.colorScheme.onSurface,
                                                inactiveTrackColor = playerViewModel.colorScheme.onSurface,
                                                inactiveTickColor = playerViewModel.colorScheme.onSurface,
                                                disabledThumbColor = playerViewModel.colorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTrackColor = playerViewModel.colorScheme.onSurface.copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTickColor = playerViewModel.colorScheme.onSurface.copy(
                                                    0.5f
                                                )
                                            ),
                                            icon = painterResource(R.drawable.ic_edit_audio_24dp),
                                            modifier = Modifier.height(SliderTokens.LargeTrackHeight)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                SoundSettingsValueText(
                                    text = "%.2fx".format(Locale.US, sliderValue),
                                    color = if (tempo.isFixedPitch) {
                                        playerViewModel.colorScheme.onSurface
                                    } else {
                                        playerViewModel.colorScheme.surface
                                    },
                                    modifier = Modifier.widthIn(min = 48.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.ContextClick
                                        )
                                        viewModel.setTempo(speed = 0.5f)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = playerViewModel.colorScheme.surface,
                                        contentColor = playerViewModel.colorScheme.onSurface
                                    ),
                                    shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                                    contentPadding = PaddingValues(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.speed_0_5x),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.ContextClick
                                        )
                                        viewModel.setTempo(speed = 1.0f)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = playerViewModel.colorScheme.surface,
                                        contentColor = playerViewModel.colorScheme.onSurface
                                    ),
                                    shape = ShapeDefaults.Small,
                                    contentPadding = PaddingValues(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.speed_1_0x),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.ContextClick
                                        )
                                        viewModel.setTempo(speed = 1.5f)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = playerViewModel.colorScheme.surface,
                                        contentColor = playerViewModel.colorScheme.onSurface
                                    ),
                                    shape = ShapeDefaults.Small,
                                    contentPadding = PaddingValues(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.speed_1_5x),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.ContextClick
                                        )
                                        viewModel.setTempo(speed = 2.0f)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = playerViewModel.colorScheme.surface,
                                        contentColor = playerViewModel.colorScheme.onSurface
                                    ),
                                    shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                                    contentPadding = PaddingValues(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.speed_2_0x),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AudioDeviceInfo(
    outputDevice: AudioDevice,
    bitPerfectState: BitPerfectState,
    expanded: Boolean,
    playerViewModel: PlayerViewModel,
    onExpandClick: () -> Unit,
    expandableContent: @Composable () -> Unit
) {
    val shapeCornerRadius by animateDpAsState(
        targetValue = if (expanded) CornerRadiusTokens.SurfaceSmall else CornerRadiusTokens.SurfaceLarge
    )
    val primaryContainerAlpha by animateFloatAsState(
        targetValue = if (bitPerfectState.isActive) 0.5f else 0.2f
    )
    val containerColor  by animateColorAsState(
        targetValue = playerViewModel.colorScheme.onSurface
    )
    val contentColor by animateColorAsState(
        targetValue = playerViewModel.colorScheme.surface
    )
    val expandIconRotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f)
    Card(
        shape = RoundedCornerShape(shapeCornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = true, onClick = onExpandClick)
                .padding(start = 24.dp, end = 16.dp)
                .padding(vertical = 16.dp)
        ) {
            Icon(
                painter = painterResource(outputDevice.type.iconRes),
                tint = contentColor,
                contentDescription = null
            )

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
                    color = contentColor.copy(alpha = 0.75f),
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
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("bit_perfect_badge")
                    )
                }
            }
            CompositionLocalProvider(
                LocalRippleConfiguration provides null
            ) {
                IconButton(onExpandClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_drop_down_24dp),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.rotate(expandIconRotation)
                    )
                }
            }
        }
        AnimatedVisibility(visible = expanded) {
            expandableContent()
        }
    }
}

@Composable
private fun SoundOptionInfoIcon(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(20.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info_24dp),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SoundOptionDescriptionDialog(playerViewModel: PlayerViewModel, title: String, description: String, onClose: () -> Unit) {
    AlertDialog(
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_info_24dp),
                contentDescription = null
            )
        },
        containerColor = playerViewModel.colorScheme.surface,
        titleContentColor = playerViewModel.colorScheme.onSurface,
        iconContentColor = playerViewModel.colorScheme.onSurface,
        textContentColor = playerViewModel.colorScheme.onSurface,
        title = { Text(title) },
        text = { Text(description) },
        confirmButton = {
            Button(
                onClose,
                colors = ButtonDefaults.buttonColors(
                    containerColor = playerViewModel.colorScheme.onSurface,
                    contentColor = playerViewModel.colorScheme.surface,
                )) {
                Text(text = stringResource(R.string.close_action))
            }
        },
        onDismissRequest = onClose,
    )
}

@Composable
private fun SoundSettingsValueText(
    modifier: Modifier = Modifier,
    text: String,
    color: Color = MaterialTheme.colorScheme.secondary,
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

fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier = composed {
    this.clickable(
        indication = null,
        interactionSource = remember { MutableInteractionSource() }) {
        onClick()
    }
}