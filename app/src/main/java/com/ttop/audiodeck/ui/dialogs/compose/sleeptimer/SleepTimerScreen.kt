@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.dialogs.compose.sleeptimer

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.SliderTokens
import kotlin.math.round

data class SleepTimerUiState(
    val isRunning: Boolean,
    val waitingFor: SleepTimerWaitingFor?,
    val isFinishMusic: Boolean,
    val isFadeOut: Boolean,
    val fadeOutDuration: Float,
    val timerValue: Float
)

sealed class SleepTimerWaitingFor {
    class Countdown(val formattedTimeUntilFinish: String) : SleepTimerWaitingFor()
    object PendingQuit : SleepTimerWaitingFor()
}

sealed class SleepTimerEvent {
    class Set(val minutes: Long) : SleepTimerEvent()
    object Canceled : SleepTimerEvent()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SleepTimerBottomSheet(
    viewModel: SleepTimerViewModel,
    playerViewModel: PlayerViewModel
) {
    val hapticFeedback = LocalHapticFeedback.current

    val uiState by viewModel.uiState.collectAsState()
    val sleepTimerEvent by viewModel.sleepTimerEvent.collectAsState(null)

    LaunchedEffect(sleepTimerEvent) {
        sleepTimerEvent?.let { event ->
            when (event) {
                is SleepTimerEvent.Canceled -> {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOff)
                }
                is SleepTimerEvent.Set -> {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                }
            }
        }
    }

    val animatedButtonContentColor by animateColorAsState(
        targetValue = playerViewModel.colorScheme.surface,
        animationSpec = tween(300)
    )
    val animatedButtonColor by animateColorAsState(
        targetValue = Color(playerViewModel.colorScheme.primaryColor),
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
    var fadeOutDuration by remember(uiState.fadeOutDuration) { mutableFloatStateOf(uiState.fadeOutDuration) }

    BottomSheetDialogSurface(playerViewModel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.action_sleep_timer),
                color = Color(playerViewModel.colorScheme.primaryColor),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SleepTimerText(
                        text = when (val waitingFor = uiState.waitingFor) {
                            is SleepTimerWaitingFor.Countdown -> {
                                waitingFor.formattedTimeUntilFinish
                            }
                            is SleepTimerWaitingFor.PendingQuit -> {
                                stringResource(R.string.sleep_timer_waiting_pending_quit)
                            }
                            else -> {
                                stringResource(R.string.sleep_timer_x_mins, sliderPosition.toInt())
                            }
                        },
                        color = Color(playerViewModel.colorScheme.primaryColor),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .align(Alignment.End)
                    )

                    Slider(
                        value = sliderPosition,
                        onValueChange = { sliderPosition = round(it) },
                        onValueChangeFinished = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.SegmentFrequentTick
                            )
                            viewModel.setTimerState(value = sliderPosition)
                        },
                        valueRange = 5f..180f,
                        track = { sliderState ->
                            SliderDefaults.Track(
                                sliderState = sliderState,
                                modifier = Modifier.height(SliderTokens.MediumTrackHeight),
                                colors = SliderColors(
                                    thumbColor = Color(playerViewModel.colorScheme.primaryColor),
                                    activeTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                                    activeTickColor = playerViewModel.colorScheme.surface,
                                    inactiveTrackColor = playerViewModel.colorScheme.surface,
                                    inactiveTickColor = playerViewModel.colorScheme.surface,
                                    disabledThumbColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                                    disabledActiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                                    disabledActiveTickColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                    disabledInactiveTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                    disabledInactiveTickColor = playerViewModel.colorScheme.surface.copy(0.5f)
                                )
                            )
                        },
                        colors = SliderColors(
                            thumbColor = Color(playerViewModel.colorScheme.primaryColor),
                            activeTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                            activeTickColor = playerViewModel.colorScheme.surface,
                            inactiveTrackColor = playerViewModel.colorScheme.surface,
                            inactiveTickColor = playerViewModel.colorScheme.surface,
                            disabledThumbColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                            disabledActiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                            disabledActiveTickColor = playerViewModel.colorScheme.surface.copy(0.5f),
                            disabledInactiveTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
                            disabledInactiveTickColor = playerViewModel.colorScheme.surface.copy(0.5f)
                        ),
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
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ContextClick
                                )
                                viewModel.setTimerState(value = 15f)
                            },
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            contentPadding = PaddingValues(8.dp),
                            enabled = uiState.isRunning.not(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                contentColor = playerViewModel.colorScheme.surface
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
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ContextClick
                                )
                                viewModel.setTimerState(value = 30f)
                            },
                            shape = ShapeDefaults.Small,
                            enabled = uiState.isRunning.not(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                contentColor = playerViewModel.colorScheme.surface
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
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ContextClick
                                )
                                viewModel.setTimerState(value = 45f)
                            },
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            contentPadding = PaddingValues(8.dp),
                            enabled = uiState.isRunning.not(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                contentColor = playerViewModel.colorScheme.surface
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
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ContextClick
                                )
                                viewModel.setTimerState(value = 60f)
                            },
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            contentPadding = PaddingValues(8.dp),
                            enabled = uiState.isRunning.not(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                contentColor = playerViewModel.colorScheme.surface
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
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ContextClick
                                )
                                viewModel.setTimerState(value = 120f)
                            },
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            contentPadding = PaddingValues(8.dp),
                            enabled = uiState.isRunning.not(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                contentColor = playerViewModel.colorScheme.surface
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
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.clip(RoundedCornerShape(16.dp))
                ) {
                    SwitchButton(
                        enabled = uiState.isRunning.not(),
                        checked = uiState.isFinishMusic,
                        text = stringResource(R.string.sleep_timer_finish_current_music),
                        playerViewModel = playerViewModel,
                        onValueChange = { isChecked ->
                            if (isChecked) {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ToggleOn
                                )
                            } else {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ToggleOff
                                )
                            }
                            viewModel.setTimerState(isFinishMusic = isChecked)
                        }
                    )

                    SwitchButton(
                        enabled = uiState.isRunning.not() && uiState.isFinishMusic.not(),
                        checked = uiState.isFadeOut,
                        text = stringResource(R.string.sleep_timer_music_fades_out),
                        playerViewModel = playerViewModel,
                        onValueChange = { isChecked ->
                            if (isChecked) {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ToggleOn
                                )
                            } else {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ToggleOff
                                )
                            }
                            viewModel.setTimerState(isFadeOut = isChecked)
                        },
                        expandableContent = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 8.dp, bottom = 16.dp)
                            ) {
                                Slider(
                                    value = fadeOutDuration,
                                    onValueChange = { fadeOutDuration = it },
                                    onValueChangeFinished = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.SegmentFrequentTick
                                        )
                                        viewModel.setTimerState(fadeOutDuration = fadeOutDuration)
                                    },
                                    valueRange = 1f..10f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = playerViewModel.colorScheme.surface,
                                        activeTrackColor = playerViewModel.colorScheme.surface,
                                        activeTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                        inactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                                        inactiveTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                        disabledThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                        disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                            0.5f
                                        ),
                                        disabledActiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(
                                            0.5f
                                        ),
                                        disabledInactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(
                                            0.5f
                                        ),
                                        disabledInactiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(
                                            0.5f
                                        )
                                    ),
                                    track = { sliderState ->
                                        SliderDefaults.Track(
                                            sliderState = sliderState,
                                            colors = SliderDefaults.colors(
                                                thumbColor = playerViewModel.colorScheme.surface,
                                                activeTrackColor = playerViewModel.colorScheme.surface,
                                                activeTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                                inactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                                                inactiveTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                                disabledThumbColor = playerViewModel.colorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(
                                                    0.5f
                                                ),
                                                disabledActiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(
                                                    0.5f
                                                ),
                                                disabledInactiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(
                                                    0.5f
                                                )
                                            ),
                                            modifier = Modifier.height(SliderTokens.MediumTrackHeight)
                                        )
                                    },
                                    steps = 8,
                                    enabled = uiState.isRunning.not(),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                SleepTimerText(
                                    text = stringResource(R.string.sleep_timer_x_secs, fadeOutDuration.toInt()),
                                    color = playerViewModel.colorScheme.surface,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .align(Alignment.End)
                                )
                            }
                        }
                    )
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
                        contentColor = animatedButtonContentColor,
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
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchButton(
    enabled: Boolean,
    checked: Boolean,
    text: String,
    playerViewModel: PlayerViewModel,
    onValueChange: (Boolean) -> Unit,
    expandableContent: @Composable () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(playerViewModel.colorScheme.primaryColor)),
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
                color = playerViewModel.colorScheme.surface,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Switch(
                enabled = enabled,
                checked = checked,
                colors = SwitchDefaults.colors(
                    checkedIconColor = playerViewModel.colorScheme.surface,
                    checkedThumbColor = Color(playerViewModel.colorScheme.primaryColor),
                    checkedTrackColor = playerViewModel.colorScheme.surface,
                    uncheckedIconColor = playerViewModel.colorScheme.surface,
                    uncheckedThumbColor = Color(playerViewModel.colorScheme.primaryColor),
                    uncheckedTrackColor = playerViewModel.colorScheme.surface,
                    disabledCheckedIconColor = playerViewModel.colorScheme.surface,
                    disabledCheckedThumbColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                    disabledCheckedTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
                    disabledUncheckedIconColor = playerViewModel.colorScheme.surface,
                    disabledUncheckedThumbColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                    disabledUncheckedTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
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