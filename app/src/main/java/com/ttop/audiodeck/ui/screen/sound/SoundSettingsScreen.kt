package com.ttop.audiodeck.ui.screen.sound

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.equalizer.ReplayGainState
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import com.ttop.audiodeck.ui.component.compose.LabeledSwitch
import com.ttop.audiodeck.ui.component.compose.ShapedText
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.withAlpha
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.TitleShapedText
import com.ttop.audiodeck.ui.component.compose.TitledSurface
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import java.util.Locale
import kotlin.math.roundToInt

private val LocalCardColor = compositionLocalOf {
    Color.White
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundSettingsSheet(
    viewModel: SoundSettingsViewModel,
    playerViewModel: PlayerViewModel
) {
    val context = LocalContext.current

    var expandedSoundSettings by remember { mutableStateOf(false) }
    val outputDevice by viewModel.audioDeviceFlow.collectAsState()
    val volume by viewModel.volumeStateFlow.collectAsState()

    val audioOffload by viewModel.audioOffloadFlow.collectAsState()
    val audioFloatOutput by viewModel.audioFloatOutputFlow.collectAsState()
    val skipSilence by viewModel.skipSilenceFlow.collectAsState()

    val enableAudioEffects by remember {
        derivedStateOf { audioOffload.not() && audioFloatOutput.not() }
    }

    val balanceState by viewModel.balanceFlow.collectAsState()
    val balance = balanceState.value

    val tempoState by viewModel.tempoFlow.collectAsState()
    val tempo = tempoState.value

    val replayGainState by viewModel.replayGainStateFlow.collectAsState()
    val replayGain = replayGainState.value

    var showAudioOffloadDialog by remember { mutableStateOf(false) }
    var showAudioFloatOutputDialog by remember { mutableStateOf(false) }
    var showSkipSilenceDialog by remember { mutableStateOf(false) }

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

    BottomSheetDialogSurface(playerViewModel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.sound_settings),
                    color = Color(playerViewModel.colorScheme.primaryTextColor),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                AudioDeviceInfo(
                    playerViewModel =  playerViewModel,
                    outputDevice = outputDevice,
                    expanded = expandedSoundSettings,
                    onExpandClick = {
                        expandedSoundSettings = expandedSoundSettings.not()
                    }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LabeledSwitch(
                            checked = audioOffload,
                            text = stringResource(R.string.enable_audio_offload_title),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            thumbColor = Color (playerViewModel.colorScheme.surfaceColor),
                            trackColor = Color (playerViewModel.colorScheme.primaryTextColor),
                            disabledThumbColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                            disabledTrackColor = Color (playerViewModel.colorScheme.primaryTextColor.withAlpha(0.5f)),
                            icon = { SoundOptionInfoIcon(playerViewModel) { showAudioOffloadDialog = true } }
                        ) { checked ->
                            viewModel.setEnableAudioOffload(checked)
                        }

                        LabeledSwitch(
                            checked = audioFloatOutput,
                            text = stringResource(R.string.enable_audio_float_output_title),
                            thumbColor = Color (playerViewModel.colorScheme.surfaceColor),
                            trackColor = Color (playerViewModel.colorScheme.primaryTextColor),
                            disabledThumbColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                            disabledTrackColor = Color (playerViewModel.colorScheme.primaryTextColor.withAlpha(0.5f)),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            icon = {
                                SoundOptionInfoIcon(playerViewModel) {
                                    showAudioFloatOutputDialog = true
                                }
                            }
                        ) { checked ->
                            viewModel.setEnableAudioFloatOutput(checked)
                        }

                        LabeledSwitch(
                            checked = skipSilence,
                            enabled = enableAudioEffects,
                            text = stringResource(R.string.skip_silence_title),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            thumbColor = Color (playerViewModel.colorScheme.surfaceColor),
                            trackColor = Color (playerViewModel.colorScheme.primaryTextColor),
                            disabledThumbColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                            disabledTrackColor = Color (playerViewModel.colorScheme.primaryTextColor.withAlpha(0.5f)),
                            icon = { SoundOptionInfoIcon(playerViewModel) { showSkipSilenceDialog = true } }
                        ) { checked ->
                            viewModel.setEnableSkipSilences(checked)
                        }
                    }
                }

                TitledSurface(
                    playerViewModel,
                    title = stringResource(R.string.volume_label),
                    iconRes = R.drawable.ic_volume_up_24dp,
                    titleEndContent = { TitleShapedText(playerViewModel, "${volume.volumePercent.roundToInt()}%") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(
                            enabled = !volume.isFixed,
                            value = volume.currentVolume.toFloat(),
                            valueRange = volume.range,
                            onValueChange = {
                                viewModel.setVolume(it.toInt())
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                activeTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                activeTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                inactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor),
                                inactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                disabledThumbColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                disabledActiveTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                disabledActiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                disabledInactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                disabledInactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f))
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        AnimatedVisibility(visible = enableAudioEffects) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ShapedText(
                                        text = "L",
                                        textColor = Color (playerViewModel.colorScheme.surfaceColor),
                                        shapeColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                        shape = RoundedCornerShape(4.dp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Slider(
                                        value = balance.left,
                                        valueRange = balance.range,
                                        onValueChange = {
                                            viewModel.setBalance(left = it, apply = false)
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                            activeTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                            activeTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            inactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            inactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            disabledThumbColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                            disabledActiveTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                            disabledActiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                            disabledInactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                            disabledInactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f))
                                        ),
                                        onValueChangeFinished = {
                                            viewModel.applyPendingState()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ShapedText(
                                        text = "R",
                                        textColor = Color (playerViewModel.colorScheme.surfaceColor),
                                        shapeColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                        shape = RoundedCornerShape(4.dp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Slider(
                                        value = balance.right,
                                        valueRange = balance.range,
                                        onValueChange = {
                                            viewModel.setBalance(right = it, apply = false)
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                            activeTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                            activeTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            inactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            inactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            disabledThumbColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                            disabledActiveTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                            disabledActiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                            disabledInactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                            disabledInactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f))
                                        ),
                                        onValueChangeFinished = {
                                            viewModel.applyPendingState()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                TitledSurface(
                    playerViewModel,
                    title = stringResource(R.string.tempo_label),
                    iconRes = R.drawable.ic_graphic_eq_24dp,
                    titleEndContent = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TitleShapedText(playerViewModel, tempo.formattedSpeed) {
                                viewModel.setTempo(isFixedPitch = tempo.isFixedPitch.not())
                            }

                            AnimatedVisibility(visible = tempo.isFixedPitch.not()) {
                                TitleShapedText(playerViewModel, tempo.formattedPitch) {
                                    viewModel.setTempo(isFixedPitch = true)
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { viewModel.setTempo(speed = 1f) }) {
                                Icon(
                                    tint = Color(playerViewModel.colorScheme.primaryTextColor),
                                    painter = painterResource(R.drawable.ic_speed_24dp),
                                    contentDescription = null
                                )
                            }

                            Slider(
                                value = tempo.speed,
                                valueRange = tempo.speedRange,
                                onValueChange = {
                                    viewModel.setTempo(speed = it, apply = false)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                    activeTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                    activeTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                    inactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor),
                                    inactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                    disabledThumbColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                    disabledActiveTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                    disabledActiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                    disabledInactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                    disabledInactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f))
                                ),
                                onValueChangeFinished = {
                                    viewModel.applyPendingState()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            IconButton(
                                enabled = tempo.isFixedPitch.not(),
                                onClick = { viewModel.setTempo(pitch = 1f) }
                            ) {
                                Icon(
                                    tint = Color(playerViewModel.colorScheme.primaryTextColor),
                                    painter = painterResource(R.drawable.ic_graphic_eq_24dp),
                                    contentDescription = null
                                )
                            }

                            Slider(
                                enabled = tempo.isFixedPitch.not(),
                                value = tempo.actualPitch,
                                valueRange = tempo.pitchRange,
                                onValueChange = {
                                    viewModel.setTempo(pitch = it, apply = false)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                    activeTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                    activeTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                    inactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor),
                                    inactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                    disabledThumbColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                    disabledActiveTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                    disabledActiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                    disabledInactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                    disabledInactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f))
                                ),
                                onValueChangeFinished = {
                                    viewModel.applyPendingState()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = enableAudioEffects) {
                    var preamp by mutableFloatStateOf(replayGain.preamp)

                    TitledSurface(
                        playerViewModel,
                        title = stringResource(R.string.replay_gain),
                        iconRes = R.drawable.ic_sound_sampler_24dp,
                        titleEndContent = {
                            AnimatedVisibility(visible = replayGain.mode.isOn) {
                                TitleShapedText(playerViewModel, "%+.1f dB".format(Locale.ROOT, preamp))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            ReplayGainModeSelector(replayGain, playerViewModel) {
                                viewModel.setReplayGain(mode = it, apply = true)
                            }

                            AnimatedVisibility(
                                visible = replayGainState.isEnabled,
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { viewModel.setReplayGain(preamp = 0f) }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_restart_alt_24dp),
                                            tint = Color (playerViewModel.colorScheme.secondaryTextColor),
                                            contentDescription = null
                                        )
                                    }

                                    Slider(
                                        value = preamp,
                                        onValueChange = {
                                            preamp = it
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                            activeTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor),
                                            activeTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            inactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            inactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor),
                                            disabledThumbColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                            disabledActiveTrackColor = Color (playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.5f)),
                                            disabledActiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                            disabledInactiveTrackColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f)),
                                            disabledInactiveTickColor = Color (playerViewModel.colorScheme.surfaceColor.withAlpha(0.5f))
                                        ),
                                        onValueChangeFinished = {
                                            viewModel.setReplayGain(
                                                preamp = (preamp / 0.2f).roundToInt() * 0.2f
                                            )
                                        },
                                        valueRange = -15f..15f,
                                        steps = 30 - 1,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AudioDeviceInfo(
    playerViewModel: PlayerViewModel,
    outputDevice: AudioDevice,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onExpandClick: () -> Unit,
    expandableContent: @Composable () -> Unit

) {
    val colorScheme = playerViewModel.colorScheme
    val shapeCornerRadius by animateDpAsState(targetValue = if (expanded) 12.dp else 16.dp)
    val shapeColor by animateColorAsState(
        targetValue =Color (playerViewModel.colorScheme.primaryTextColor).copy(alpha = 0.25f)
    )
    val contentColor by animateColorAsState(
        targetValue = Color(colorScheme.primaryTextColor)
    )
    val expandIconRotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(shapeCornerRadius))
            .background(shapeColor)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(enabled = true, onClick = onExpandClick)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = contentColor.copy(alpha = .1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(outputDevice.type.iconRes),
                        tint = contentColor,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .weight(1f)
            ) {
                Text(
                    text = outputDevice.getDeviceName(LocalContext.current).toString(),
                    color = contentColor,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(outputDevice.type.nameRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onExpandClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_drop_down_24dp),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.rotate(expandIconRotation)
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            expandableContent()
        }
    }
}

@Composable
private fun ReplayGainModeText(color: Color, mode: ReplayGainMode) {
    Text(
        text = when (mode) {
            ReplayGainMode.Album -> stringResource(R.string.album)
            ReplayGainMode.Track -> stringResource(R.string.track)
            else -> stringResource(R.string.label_none)
        },
        color = color
    )
}

@Composable
private fun ReplayGainModeIcon(color: Color, mode: ReplayGainMode) {
    Icon(
        painter = when (mode) {
            ReplayGainMode.Album -> painterResource(R.drawable.ic_album_24dp)
            ReplayGainMode.Track -> painterResource(R.drawable.ic_music_note_24dp)
            else -> painterResource(R.drawable.ic_clear_24dp)
        },
        contentDescription = null,
        tint = color
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReplayGainModeSelector(
    replayGain: ReplayGainState,
    playerViewModel: PlayerViewModel,
    onModeSelected: (ReplayGainMode) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        replayGain.availableModes.forEach { mode ->
            FilterChip(
                selected = mode == replayGain.mode,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected =  mode == replayGain.mode,
                    borderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent
                ),
                onClick = {
                    onModeSelected(mode)
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color(playerViewModel.colorScheme.surfaceColor),
                    selectedContainerColor = Color(playerViewModel.colorScheme.secondaryTextColor),
                ),
                label = {
                    ReplayGainModeText(
                        if (mode == replayGain.mode) {
                            Color(playerViewModel.colorScheme.surfaceColor)
                        } else {
                            Color(playerViewModel.colorScheme.secondaryTextColor)
                        }, mode
                    )
                },
                leadingIcon = {
                    ReplayGainModeIcon(
                        if (mode == replayGain.mode) {
                            Color(playerViewModel.colorScheme.surfaceColor)
                        } else {
                            Color(playerViewModel.colorScheme.secondaryTextColor)
                        }, mode
                    )
                }
            )
        }
    }
}

@Composable
private fun SoundOptionInfoIcon(playerViewModel: PlayerViewModel, onClick: () -> Unit ) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(20.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info_24dp),
            contentDescription = null,
            tint = Color(playerViewModel.colorScheme.primaryTextColor),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SoundOptionDescriptionDialog(playerViewModel: PlayerViewModel, title: String, description: String, onClose: () -> Unit) {
    AlertDialog(
        icon = {
            Icon(
                tint = Color(playerViewModel.colorScheme.surfaceColor),
                painter = painterResource(R.drawable.ic_info_24dp),
                contentDescription = null
            )
        },
        title = { Text(title, color = Color(playerViewModel.colorScheme.primaryTextColor)) },
        text = { Text(description, color = Color(playerViewModel.colorScheme.primaryTextColor)) },
        confirmButton = {
            Button(onClose) {
                Text(text = stringResource(R.string.close_action), color = Color(playerViewModel.colorScheme.surfaceColor))
            }
        },
        onDismissRequest = onClose,
    )
}