@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.dialogs.compose.sleeptimer

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.SliderTokens
import org.koin.compose.viewmodel.koinActivityViewModel
import kotlin.math.round

enum class SleepTimerMode {
    Time,
    Songs
}

data class SleepTimerUiState(
    val isRunning: Boolean,
    val waitingFor: SleepTimerWaitingFor?,
    val mode: SleepTimerMode = SleepTimerMode.Time,
    val isFinishMusic: Boolean,
    val isFadeOut: Boolean,
    val isShakeToExtend: Boolean = false,
    val fadeOutDuration: Float,
    val timerValue: Float,
    val songCountValue: Int = 3
)

sealed class SleepTimerWaitingFor {
    data class Countdown(
        val formattedTimeUntilFinish: String,
        val remainingMillis: Long = 0L
    ) : SleepTimerWaitingFor()
    data class SongsRemaining(val remainingSongs: Int) : SleepTimerWaitingFor()
    data object PendingQuit : SleepTimerWaitingFor()
}

sealed class SleepTimerEvent {
    data object Set : SleepTimerEvent()
    data object Extended : SleepTimerEvent()
    object Canceled : SleepTimerEvent()
}

@Composable
fun SleepTimerBottomSheet(
    playerViewModel: PlayerViewModel = koinActivityViewModel(),
    viewModel: SleepTimerViewModel
) {
    val hapticFeedback = LocalHapticFeedback.current

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sleepTimerEvent by viewModel.sleepTimerEvent.collectAsStateWithLifecycle(null)

    LaunchedEffect(sleepTimerEvent) {
        sleepTimerEvent?.let { event ->
            when (event) {
                is SleepTimerEvent.Canceled -> {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOff)
                }
                is SleepTimerEvent.Set,
                is SleepTimerEvent.Extended -> {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                }
            }
        }
    }

    val animatedButtonContentColor by animateColorAsState(
        targetValue = playerColorScheme.surface,
        animationSpec = tween(300)
    )
    val animatedButtonColor by animateColorAsState(
        targetValue = playerColorScheme.primary,
        animationSpec = tween(300)
    )
    val animatedButtonRadius by animateDpAsState(
        targetValue = if (uiState.isRunning) 16.dp else 50.dp,
        animationSpec = tween(300)
    )
    val animatedButtonPaddingHorizontal by animateDpAsState(
        targetValue = if (uiState.isRunning) 56.dp else 32.dp
    )
    val animatedButtonPaddingVertical by animateDpAsState(
        targetValue = if (uiState.isRunning) 24.dp else 16.dp
    )

    var sliderPosition by remember(uiState.timerValue) { mutableFloatStateOf(uiState.timerValue) }
    var songSliderPosition by remember(uiState.songCountValue) {
        mutableFloatStateOf(uiState.songCountValue.toFloat())
    }
    var fadeOutDuration by remember(uiState.fadeOutDuration) { mutableFloatStateOf(uiState.fadeOutDuration) }

    val timerSliderState = rememberSliderState(sliderPosition, trackRange = 5f..180f)
    LaunchedEffect(sliderPosition) { timerSliderState.value = sliderPosition }

    val songSliderState = rememberSliderState(songSliderPosition, steps = 28, trackRange = 1f..30f)
    LaunchedEffect(songSliderPosition) { songSliderState.value = songSliderPosition }

    BottomSheetDialogSurface(
        playerColorScheme = playerColorScheme,
        isFromPlayer = true,
        title = {
            Text(
                stringResource(R.string.action_sleep_timer),
                color = playerColorScheme.primary
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode selector: Time vs Songs
            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier.fillMaxWidth()
            ) {
                val timeSelected = uiState.mode == SleepTimerMode.Time
                OutlinedButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                        viewModel.setTimerState(mode = SleepTimerMode.Time)
                    },
                    shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                    enabled = !uiState.isRunning,
                    border = BorderStroke(1.dp, playerColorScheme.primary),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timeSelected) playerColorScheme.primary else Color.Transparent,
                        contentColor = if (timeSelected) playerColorScheme.surface else playerColorScheme.primary,
                        disabledContainerColor = if (timeSelected) playerColorScheme.primary.copy(0.5f) else Color.Transparent,
                        disabledContentColor = if (timeSelected) playerColorScheme.surface else playerColorScheme.primary.copy(0.5f)
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_mode_time),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val songsSelected = uiState.mode == SleepTimerMode.Songs
                OutlinedButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                        viewModel.setTimerState(mode = SleepTimerMode.Songs)
                    },
                    shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                    enabled = !uiState.isRunning,
                    border = BorderStroke(1.dp, playerColorScheme.primary),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (songsSelected) playerColorScheme.primary else Color.Transparent,
                        contentColor = if (songsSelected) playerColorScheme.surface else playerColorScheme.primary,
                        disabledContainerColor = if (songsSelected) playerColorScheme.primary.copy(0.5f) else Color.Transparent,
                        disabledContentColor = if (songsSelected) playerColorScheme.surface else playerColorScheme.primary.copy(0.5f)
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_mode_songs),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SleepTimerText(
                    text = when (val waitingFor = uiState.waitingFor) {
                        is SleepTimerWaitingFor.Countdown -> waitingFor.formattedTimeUntilFinish
                        is SleepTimerWaitingFor.SongsRemaining -> {
                            if (waitingFor.remainingSongs == 1) {
                                stringResource(R.string.sleep_timer_one_song_remaining)
                            } else {
                                stringResource(R.string.sleep_timer_x_songs_remaining, waitingFor.remainingSongs)
                            }
                        }
                        is SleepTimerWaitingFor.PendingQuit -> {
                            stringResource(R.string.sleep_timer_waiting_pending_quit)
                        }
                        else -> when (uiState.mode) {
                            SleepTimerMode.Time -> stringResource(R.string.sleep_timer_x_mins, sliderPosition.toInt())
                            SleepTimerMode.Songs -> {
                                val count = songSliderPosition.toInt()
                                if (count == 1) {
                                    stringResource(R.string.sleep_timer_one_song)
                                } else {
                                    stringResource(R.string.sleep_timer_x_songs, count)
                                }
                            }
                        }
                    },
                    color = playerColorScheme.primary,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .align(Alignment.End)
                )

                val sliderColors = SliderColors(
                    thumbColor = playerColorScheme.primary,
                    activeTrackColor = playerColorScheme.primary,
                    activeTickColor = playerColorScheme.surface,
                    inactiveTrackColor = playerColorScheme.surface,
                    inactiveTickColor = playerColorScheme.surface,
                    disabledThumbColor = playerColorScheme.primary.copy(0.5f),
                    disabledActiveTrackColor = playerColorScheme.primary.copy(0.5f),
                    disabledActiveTickColor = playerColorScheme.surface.copy(0.5f),
                    disabledInactiveTrackColor = playerColorScheme.surface.copy(0.5f),
                    disabledInactiveTickColor = playerColorScheme.surface.copy(0.5f)
                )

                if (uiState.mode == SleepTimerMode.Time) {
                    Slider(
                        state = timerSliderState,
                        onValueChange = { sliderPosition = round(it) },
                        onValueChangeFinished = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            viewModel.setTimerState(value = sliderPosition)
                        },
                        track = { sliderState ->
                            SliderDefaults.Track(
                                sliderState = sliderState,
                                modifier = Modifier.height(SliderTokens.MediumTrackHeight),
                                colors = sliderColors
                            )
                        },
                        colors = sliderColors,
                        enabled = uiState.isRunning.not(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                viewModel.setTimerState(value = 15f)
                            },
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            contentPadding = PaddingValues(8.dp),
                            enabled = uiState.isRunning.not(),
                            border = BorderStroke(0.dp, Color.Transparent),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.primary,
                                contentColor = playerColorScheme.surface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_timer_15_mins),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                viewModel.setTimerState(value = 30f)
                            },
                            shape = ShapeDefaults.Small,
                            enabled = uiState.isRunning.not(),
                            border = BorderStroke(0.dp, Color.Transparent),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.primary,
                                contentColor = playerColorScheme.surface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_timer_30_mins),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                viewModel.setTimerState(value = 45f)
                            },
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            contentPadding = PaddingValues(8.dp),
                            enabled = uiState.isRunning.not(),
                            border = BorderStroke(0.dp, Color.Transparent),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.primary,
                                contentColor = playerColorScheme.surface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_timer_45_mins),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                viewModel.setTimerState(value = 60f)
                            },
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            contentPadding = PaddingValues(8.dp),
                            enabled = uiState.isRunning.not(),
                            border = BorderStroke(0.dp, Color.Transparent),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.primary,
                                contentColor = playerColorScheme.surface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_timer_1_hour),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                viewModel.setTimerState(value = 120f)
                            },
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            contentPadding = PaddingValues(8.dp),
                            enabled = uiState.isRunning.not(),
                            border = BorderStroke(0.dp, Color.Transparent),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.primary,
                                contentColor = playerColorScheme.surface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_timer_2_hour),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Slider(
                        state = songSliderState,
                        onValueChange = { songSliderPosition = round(it) },
                        onValueChangeFinished = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            viewModel.setTimerState(songCount = songSliderPosition.toInt())
                        },
                        track = { sliderState ->
                            SliderDefaults.Track(
                                sliderState = sliderState,
                                modifier = Modifier.height(SliderTokens.MediumTrackHeight),
                                colors = sliderColors
                            )
                        },
                        colors = sliderColors,
                        enabled = uiState.isRunning.not(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val presets = listOf(1, 3, 5, 10)
                        presets.forEachIndexed { idx, preset ->
                            val shape = when (idx) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShape
                                presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShape
                                else -> ShapeDefaults.Small
                            }
                            OutlinedButton(
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    viewModel.setTimerState(songCount = preset)
                                },
                                shape = shape,
                                contentPadding = PaddingValues(8.dp),
                                enabled = uiState.isRunning.not(),
                                border = BorderStroke(0.dp, Color.Transparent),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = playerColorScheme.primary,
                                    contentColor = playerColorScheme.surface
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (preset == 1) {
                                        stringResource(R.string.sleep_timer_one_song)
                                    } else {
                                        stringResource(R.string.sleep_timer_x_songs, preset)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.clip(RoundedCornerShape(16.dp))
            ) {
                if (uiState.mode == SleepTimerMode.Time) {
                    SwitchButton(
                        enabled = uiState.isRunning.not(),
                        checked = uiState.isFinishMusic,
                        text = stringResource(R.string.sleep_timer_finish_current_music),
                        playerColorScheme = playerColorScheme,
                        onValueChange = { isChecked ->
                            hapticFeedback.performHapticFeedback(
                                if (isChecked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                            )
                            viewModel.setTimerState(isFinishMusic = isChecked)
                        }
                    )
                }

                SwitchButton(
                    enabled = uiState.isRunning.not() &&
                        (uiState.mode == SleepTimerMode.Songs || uiState.isFinishMusic.not()),
                    checked = uiState.isFadeOut,
                    text = stringResource(R.string.sleep_timer_music_fades_out),
                    onValueChange = { isChecked ->
                        hapticFeedback.performHapticFeedback(
                            if (isChecked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                        )
                        viewModel.setTimerState(isFadeOut = isChecked)
                    },
                    playerColorScheme = playerColorScheme,
                    expandableContent = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .padding(top = 8.dp, bottom = 16.dp)
                        ) {
                            val sliderState = rememberSliderState(fadeOutDuration, steps = 8, trackRange = 1f..10f)
                            LaunchedEffect(fadeOutDuration) { sliderState.value = fadeOutDuration }

                            Slider(
                                state = sliderState,
                                onValueChange = { fadeOutDuration = it },
                                onValueChangeFinished = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    viewModel.setTimerState(fadeOutDuration = fadeOutDuration)
                                },
                                colors = SliderDefaults.colors(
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
                                ),
                                track = { innerSliderState ->
                                    SliderDefaults.Track(
                                        sliderState = innerSliderState,
                                        colors = SliderDefaults.colors(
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
                                        ),
                                        modifier = Modifier.height(SliderTokens.MediumTrackHeight)
                                    )
                                },
                                enabled = uiState.isRunning.not(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            SleepTimerText(
                                text = stringResource(R.string.sleep_timer_x_secs, fadeOutDuration.toInt()),
                                color = playerColorScheme.surface,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .align(Alignment.End)
                            )
                        }
                    }
                )

                SwitchButton(
                    enabled = uiState.isRunning.not(),
                    checked = uiState.isShakeToExtend,
                    text = stringResource(R.string.sleep_timer_shake_to_extend),
                    playerColorScheme = playerColorScheme,
                    onValueChange = { isChecked ->
                        hapticFeedback.performHapticFeedback(
                            if (isChecked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                        )
                        viewModel.setTimerState(isShakeToExtend = isChecked)
                    }
                )
            }

            // Quick Extend controls while timer is running
            AnimatedVisibility(visible = uiState.isRunning && uiState.waitingFor !is SleepTimerWaitingFor.PendingQuit) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.waitingFor is SleepTimerWaitingFor.SongsRemaining) {
                        OutlinedButton(
                            onClick = { viewModel.extendSongs(1) },
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            border = BorderStroke(1.dp, playerColorScheme.primary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = playerColorScheme.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(R.string.sleep_timer_extend_1_song))
                        }
                        OutlinedButton(
                            onClick = { viewModel.extendSongs(3) },
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            border = BorderStroke(1.dp, playerColorScheme.primary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = playerColorScheme.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "+${stringResource(R.string.sleep_timer_x_songs, 3)}")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { viewModel.extendTimer(5) },
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            border = BorderStroke(1.dp, playerColorScheme.primary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = playerColorScheme.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(R.string.sleep_timer_extend_5_mins))
                        }
                        OutlinedButton(
                            onClick = { viewModel.extendTimer(10) },
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            border = BorderStroke(1.dp, playerColorScheme.primary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = playerColorScheme.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(R.string.sleep_timer_extend_10_mins))
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (uiState.isRunning) {
                        viewModel.cancelTimer()
                    } else {
                        viewModel.startTimer()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = animatedButtonColor,
                    contentColor = animatedButtonContentColor
                ),
                contentPadding = PaddingValues(
                    horizontal = animatedButtonPaddingHorizontal,
                    vertical = animatedButtonPaddingVertical
                ),
                shape = RoundedCornerShape(animatedButtonRadius),
            ) {
                if (uiState.isRunning) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close_24dp),
                        contentDescription = null
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                }
                Text(
                    text = if (uiState.isRunning) {
                        stringResource(R.string.sleep_timer_cancel_current_timer)
                    } else {
                        stringResource(R.string.sleep_timer_set_action)
                    }
                )
            }
        }
    }
}

@Composable
private fun SwitchButton(
    enabled: Boolean,
    checked: Boolean,
    text: String,
    playerColorScheme: PlayerColorScheme,
    onValueChange: (Boolean) -> Unit,
    expandableContent: @Composable () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(playerColorScheme.primary),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    enabled = enabled,
                    value = checked,
                    role = Role.Switch,
                    onValueChange = onValueChange
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                maxLines = 1,
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = playerColorScheme.surface,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Switch(
                enabled = enabled,
                checked = checked,
                colors = SwitchDefaults.colors(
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
                ),
                onCheckedChange = null,
            )
        }

        AnimatedVisibility(enabled && checked) {
            expandableContent()
        }
    }
}

@Composable
private fun SleepTimerText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        maxLines = 1,
        style = MaterialTheme.typography.bodySmallEmphasized,
        color = color,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
    )
}
