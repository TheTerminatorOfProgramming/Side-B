package com.ttop.audiodeck.ui.screen.sound

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.BitPerfectState
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.resources.noRippleClickable
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.IconifiedSliderTrack
import com.ttop.audiodeck.ui.component.compose.ShapedText
import com.ttop.audiodeck.ui.component.compose.TitledCard
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.SliderTokens
import org.koin.compose.viewmodel.koinActivityViewModel
import org.koin.compose.viewmodel.koinViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SoundSettingsSheet(
    viewModel: EqualizerViewModel = koinViewModel(),
    playerViewModel: PlayerViewModel = koinActivityViewModel()
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )

    val outputDevice by viewModel.audioDevice.collectAsState()
    val bitPerfectState by viewModel.bitPerfectState.collectAsState()

    val soundSettings by viewModel.soundSettings.collectAsState()

    val volume = soundSettings.volume
    val bitPerfect = soundSettings.bitPerfect
    val audioOffload = soundSettings.audioOffload
    val audioFloatOutput = soundSettings.audioFloatOutput
    val skipSilence = soundSettings.skipSilence
    val balance = soundSettings.balance
    val tempo = soundSettings.tempo

    val isBitPerfectActuallyActive by remember {
        derivedStateOf { bitPerfect && bitPerfectState.isActive }
    }
    val enableAudioEffects by remember {
        derivedStateOf { audioOffload.not() && isBitPerfectActuallyActive.not() && audioFloatOutput.not() }
    }

    var currentVolume by remember(volume.currentVolume) { mutableFloatStateOf(volume.currentVolume) }
    var centerBalance by remember(balance.center) { mutableFloatStateOf(balance.center) }
    var tempoSpeed by remember(tempo.speed) { mutableFloatStateOf(tempo.speed) }
    var tempoPitch by remember(tempo.actualPitch) { mutableFloatStateOf(tempo.actualPitch) }

    val volumeSliderState = rememberSliderState(currentVolume, trackRange = volume.volumeRange)
    LaunchedEffect(currentVolume) { volumeSliderState.value = currentVolume }

    val balanceSliderState = rememberSliderState(centerBalance, trackRange = balance.range)
    LaunchedEffect(centerBalance) { balanceSliderState.value = centerBalance }

    val tempoSpeedSliderState = rememberSliderState(tempoSpeed, trackRange = tempo.speedRange)
    LaunchedEffect(tempoSpeed) { tempoSpeedSliderState.value = tempoSpeed }

    val tempoPitchSliderState = rememberSliderState(tempoPitch, trackRange = tempo.pitchRange)
    LaunchedEffect(tempoSpeed, tempoPitch) {
        tempoPitchSliderState.value = if (tempo.isFixedPitch) tempoSpeed else tempoPitch
    }

    BottomSheetDialogSurface(
        playerColorScheme =  playerColorScheme,
        isFromPlayer = true,
        title = { Text(
            text = stringResource(R.string.sound_settings),
            color = playerColorScheme.primary) }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            item {
                AudioDeviceInfo(
                    outputDevice = outputDevice,
                    bitPerfectState = bitPerfectState,
                    playerColorScheme = playerColorScheme,
                    onClick = { viewModel.showOutputDeviceSelector(context) }
                )
            }

            item {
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
                            onValueChange = {
                                currentVolume = it
                                viewModel.setVolume(it, apply = false)
                            },
                            onValueChangeFinished = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.SegmentFrequentTick
                                )
                                viewModel.setVolume(currentVolume)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = playerColorScheme.surface,
                                activeTrackColor = playerColorScheme.surface,
                                activeTickColor = playerColorScheme.primary,
                                inactiveTrackColor = playerColorScheme.primary,
                                inactiveTickColor = playerColorScheme.primary,
                                disabledThumbColor = playerColorScheme.surface.copy(0.5f),
                                disabledActiveTrackColor = playerColorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledActiveTickColor = playerColorScheme.primary.copy(
                                    0.5f
                                ),
                                disabledInactiveTrackColor = playerColorScheme.primary.copy(
                                    0.5f
                                ),
                                disabledInactiveTickColor = playerColorScheme.primary.copy(
                                    0.5f
                                )
                            ),
                            track = { sliderState ->
                                IconifiedSliderTrack(
                                    state = sliderState,
                                    colors = SliderDefaults.colors(
                                        thumbColor = playerColorScheme.surface,
                                        activeTrackColor = playerColorScheme.surface,
                                        activeTickColor = playerColorScheme.primary,
                                        inactiveTrackColor = playerColorScheme.primary,
                                        inactiveTickColor = playerColorScheme.primary,
                                        disabledThumbColor = playerColorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTrackColor = playerColorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTickColor = playerColorScheme.primary.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTrackColor = playerColorScheme.primary.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTickColor = playerColorScheme.primary.copy(
                                            0.5f
                                        )
                                    ),
                                    icon = when {
                                        currentVolume > 0.50f -> painterResource(R.drawable.ic_volume_up_24dp)
                                        currentVolume > 0.10f -> painterResource(R.drawable.ic_volume_down_24dp)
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
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Slider(
                                        state = balanceSliderState,
                                        onValueChange = {
                                            centerBalance = it
                                            viewModel.setBalance(it, apply = false)
                                        },
                                        onValueChangeFinished = {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.SegmentFrequentTick
                                            )
                                            viewModel.setBalance(centerBalance)
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = playerColorScheme.surface,
                                            activeTrackColor = playerColorScheme.surface,
                                            activeTickColor = playerColorScheme.primary,
                                            inactiveTrackColor = playerColorScheme.primary,
                                            inactiveTickColor = playerColorScheme.primary,
                                            disabledThumbColor = playerColorScheme.surface.copy(
                                                0.5f
                                            ),
                                            disabledActiveTrackColor = playerColorScheme.surface.copy(
                                                0.5f
                                            ),
                                            disabledActiveTickColor = playerColorScheme.primary.copy(
                                                0.5f
                                            ),
                                            disabledInactiveTrackColor = playerColorScheme.primary.copy(
                                                0.5f
                                            ),
                                            disabledInactiveTickColor = playerColorScheme.primary.copy(
                                                0.5f
                                            )
                                        ),
                                        track = {
                                            SliderDefaults.CenteredTrack(
                                                sliderState = it,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = playerColorScheme.surface,
                                                    activeTrackColor = playerColorScheme.surface,
                                                    activeTickColor = playerColorScheme.primary,
                                                    inactiveTrackColor = playerColorScheme.primary,
                                                    inactiveTickColor = playerColorScheme.primary,
                                                    disabledThumbColor = playerColorScheme.surface.copy(
                                                        0.5f
                                                    ),
                                                    disabledActiveTrackColor = playerColorScheme.surface.copy(
                                                        0.5f
                                                    ),
                                                    disabledActiveTickColor = playerColorScheme.primary.copy(
                                                        0.5f
                                                    ),
                                                    disabledInactiveTrackColor = playerColorScheme.primary.copy(
                                                        0.5f
                                                    ),
                                                    disabledInactiveTickColor = playerColorScheme.primary.copy(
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

            item {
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
                                    tint = playerColorScheme.surface,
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
                                    onValueChange = {
                                        tempoSpeed = it
                                        viewModel.setTempo(speed = it, apply = false)
                                    },
                                    onValueChangeFinished = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.SegmentFrequentTick
                                        )
                                        viewModel.setTempo(speed = tempoSpeed)
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = playerColorScheme.surface,
                                        activeTrackColor = playerColorScheme.surface,
                                        activeTickColor = playerColorScheme.primary,
                                        inactiveTrackColor = playerColorScheme.primary,
                                        inactiveTickColor = playerColorScheme.primary,
                                        disabledThumbColor = playerColorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTrackColor = playerColorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTickColor = playerColorScheme.primary.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTrackColor = playerColorScheme.primary.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTickColor = playerColorScheme.primary.copy(
                                            0.5f
                                        )
                                    ),
                                    track = { sliderState ->
                                        IconifiedSliderTrack(
                                            state = sliderState,
                                            colors = SliderDefaults.colors(
                                                thumbColor = playerColorScheme.surface,
                                                activeTrackColor = playerColorScheme.surface,
                                                activeTickColor = playerColorScheme.primary,
                                                inactiveTrackColor = playerColorScheme.primary,
                                                inactiveTickColor = playerColorScheme.primary,
                                                disabledThumbColor = playerColorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTrackColor = playerColorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTickColor = playerColorScheme.primary.copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTrackColor = playerColorScheme.primary.copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTickColor = playerColorScheme.primary.copy(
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
                                    color = playerColorScheme.surface,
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
                                    state = tempoPitchSliderState,
                                    onValueChange = {
                                        tempoPitch = it
                                        viewModel.setTempo(pitch = it, apply = false)
                                    },
                                    onValueChangeFinished = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.SegmentFrequentTick
                                        )
                                        viewModel.setTempo(pitch = tempoPitch)
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = playerColorScheme.surface,
                                        activeTrackColor = playerColorScheme.surface,
                                        activeTickColor = playerColorScheme.primary,
                                        inactiveTrackColor = playerColorScheme.primary,
                                        inactiveTickColor = playerColorScheme.primary,
                                        disabledThumbColor = playerColorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTrackColor = playerColorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTickColor = playerColorScheme.primary.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTrackColor = playerColorScheme.primary.copy(
                                            0.5f
                                        ),
                                        disabledInactiveTickColor = playerColorScheme.primary.copy(
                                            0.5f
                                        )
                                    ),
                                    track = { sliderState ->
                                        IconifiedSliderTrack(
                                            state = sliderState,
                                            colors = SliderDefaults.colors(
                                                thumbColor = playerColorScheme.surface,
                                                activeTrackColor = playerColorScheme.surface,
                                                activeTickColor = playerColorScheme.primary,
                                                inactiveTrackColor = playerColorScheme.primary,
                                                inactiveTickColor = playerColorScheme.primary,
                                                disabledThumbColor = playerColorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTrackColor = playerColorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTickColor = playerColorScheme.primary.copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTrackColor = playerColorScheme.primary.copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTickColor = playerColorScheme.primary.copy(
                                                    0.5f
                                                )
                                            ),
                                            icon = painterResource(R.drawable.ic_edit_audio_24dp),
                                            modifier = Modifier.height(SliderTokens.LargeTrackHeight)
                                        )
                                    },
                                    enabled = tempo.isFixedPitch.not(),
                                    modifier = Modifier.weight(1f)
                                )

                                SoundSettingsValueText(
                                    text = "%.2fx".format(Locale.US, sliderValue),
                                    color = if (tempo.isFixedPitch) {
                                        playerColorScheme.primary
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
                                OutlinedButton(
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.ContextClick
                                        )
                                        viewModel.setTempo(speed = 0.5f)
                                    },
                                    border = BorderStroke(0.dp, Color.Transparent),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = playerColorScheme.surface,
                                        contentColor = playerColorScheme.primary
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
                                    border = BorderStroke(0.dp, Color.Transparent),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = playerColorScheme.surface,
                                        contentColor = playerColorScheme.primary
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
                                    border = BorderStroke(0.dp, Color.Transparent),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = playerColorScheme.surface,
                                        contentColor = playerColorScheme.primary
                                    ),
                                    shape = ButtonGroupDefaults.connectedTrailingButtonShape,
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
                                        viewModel.setTempo(speed = 2f)
                                    },
                                    border = BorderStroke(0.dp, Color.Transparent),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = playerColorScheme.surface,
                                        contentColor = playerColorScheme.primary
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
            }

            item {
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
                        /*
                                                Bit-perfect is temporarily disabled due to incompatibilities
                                                experienced by some users. While the necessary fixes are being made,
                                                the feature will remain disabled for users.
                                                    LabeledSwitch(
                                                        checked = bitPerfect,
                                                        title = stringResource(R.string.bit_perfect_title),
                                                        description = stringResource(R.string.bit_perfect_description),
                                                        playerColorScheme = playerColorScheme,
                                                        switchColors = SwitchDefaults.colors(
                                                            checkedIconColor = playerColorScheme.surface,
                                                            checkedThumbColor = playerColorScheme.primary,
                                                            checkedTrackColor = playerColorScheme.surface,
                                                            uncheckedIconColor = playerColorScheme.surface,
                                                            uncheckedThumbColor = playerColorScheme.primary,
                                                            uncheckedTrackColor = playerColorScheme.surface,
                                                            disabledCheckedIconColor = playerColorScheme.surface,
                                                            disabledCheckedThumbColor = playerColorScheme.primary.copy(
                                                                0.5f
                                                            ),
                                                            disabledCheckedTrackColor = playerColorScheme.surface.copy(
                                                                0.5f
                                                            ),
                                                            disabledUncheckedIconColor = playerColorScheme.surface,
                                                            disabledUncheckedThumbColor = playerColorScheme.primary.copy(
                                                                0.5f
                                                            ),
                                                            disabledUncheckedTrackColor = playerColorScheme.surface.copy(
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
                                                */

                        LabeledSwitch(
                            checked = audioOffload,
                            title = stringResource(R.string.enable_audio_offload_title),
                            description = stringResource(R.string.enable_audio_offload_description),
                            enabled = bitPerfect.not(),
                            playerColorScheme = playerColorScheme,
                            switchColors = SwitchDefaults.colors(
                                checkedIconColor = playerColorScheme.surface,
                                checkedThumbColor = playerColorScheme.primary,
                                checkedTrackColor = playerColorScheme.surface,
                                uncheckedIconColor = playerColorScheme.surface,
                                uncheckedThumbColor = playerColorScheme.primary,
                                uncheckedTrackColor = playerColorScheme.surface,
                                disabledCheckedIconColor = playerColorScheme.surface,
                                disabledCheckedThumbColor = playerColorScheme.primary.copy(
                                    0.5f
                                ),
                                disabledCheckedTrackColor = playerColorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledUncheckedIconColor = playerColorScheme.surface,
                                disabledUncheckedThumbColor = playerColorScheme.primary.copy(
                                    0.5f
                                ),
                                disabledUncheckedTrackColor = playerColorScheme.surface.copy(
                                    0.5f
                                ),
                                checkedBorderColor = Color.Transparent,
                                uncheckedBorderColor = Color.Transparent,
                                disabledCheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            )
                        ) { checked ->
                            viewModel.setEnableAudioOffload(checked)
                        }

                        LabeledSwitch(
                            checked = audioFloatOutput,
                            title = stringResource(R.string.enable_audio_float_output_title),
                            description = stringResource(R.string.enable_audio_float_output_description),
                            playerColorScheme = playerColorScheme,
                            switchColors = SwitchDefaults.colors(
                                checkedIconColor = playerColorScheme.surface,
                                checkedThumbColor = playerColorScheme.primary,
                                checkedTrackColor = playerColorScheme.surface,
                                uncheckedIconColor = playerColorScheme.surface,
                                uncheckedThumbColor = playerColorScheme.primary,
                                uncheckedTrackColor = playerColorScheme.surface,
                                disabledCheckedIconColor = playerColorScheme.surface,
                                disabledCheckedThumbColor = playerColorScheme.primary.copy(
                                    0.5f
                                ),
                                disabledCheckedTrackColor = playerColorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledUncheckedIconColor = playerColorScheme.surface,
                                disabledUncheckedThumbColor = playerColorScheme.primary.copy(
                                    0.5f
                                ),
                                disabledUncheckedTrackColor = playerColorScheme.surface.copy(
                                    0.5f
                                ),
                                checkedBorderColor = Color.Transparent,
                                uncheckedBorderColor = Color.Transparent,
                                disabledCheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            )
                        ) { checked ->
                            viewModel.setEnableAudioFloatOutput(checked)
                        }

                        LabeledSwitch(
                            checked = skipSilence,
                            enabled = enableAudioEffects,
                            title = stringResource(R.string.skip_silence_title),
                            description = stringResource(R.string.skip_silence_description),
                            playerColorScheme = playerColorScheme,
                            switchColors = SwitchDefaults.colors(
                                checkedIconColor = playerColorScheme.surface,
                                checkedThumbColor = playerColorScheme.primary,
                                checkedTrackColor = playerColorScheme.surface,
                                uncheckedIconColor = playerColorScheme.surface,
                                uncheckedThumbColor = playerColorScheme.primary,
                                uncheckedTrackColor = playerColorScheme.surface,
                                disabledCheckedIconColor = playerColorScheme.surface,
                                disabledCheckedThumbColor = playerColorScheme.primary.copy(
                                    0.5f
                                ),
                                disabledCheckedTrackColor = playerColorScheme.surface.copy(
                                    0.5f
                                ),
                                disabledUncheckedIconColor = playerColorScheme.surface,
                                disabledUncheckedThumbColor = playerColorScheme.primary.copy(
                                    0.5f
                                ),
                                disabledUncheckedTrackColor = playerColorScheme.surface.copy(
                                    0.5f
                                ),
                                checkedBorderColor = Color.Transparent,
                                uncheckedBorderColor = Color.Transparent,
                                disabledCheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            )
                        ) { checked ->
                            viewModel.setEnableSkipSilences(checked)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AudioDeviceInfo(
    outputDevice: AudioDevice,
    bitPerfectState: BitPerfectState,
    playerColorScheme: PlayerColorScheme,
    onClick: () -> Unit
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
            horizontalArrangement = Arrangement.spacedBy(16.dp),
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
        }
    }
}

@Composable
private fun LabeledSwitch(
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
                }else {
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
private fun SoundSettingsValueText(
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