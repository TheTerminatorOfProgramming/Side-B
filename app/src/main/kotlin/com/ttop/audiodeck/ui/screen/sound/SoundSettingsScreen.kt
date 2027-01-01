package com.ttop.audiodeck.ui.screen.sound

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.audio.AudioSignalPathBuilder
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import org.koin.compose.viewmodel.koinActivityViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SoundSettingsSheet(
    viewModel: EqualizerViewModel = koinViewModel(),
    playerViewModel: PlayerViewModel = koinActivityViewModel()
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(context)
    )

    val outputDevice by viewModel.audioDevice.collectAsStateWithLifecycle()
    val bitPerfectState by viewModel.bitPerfectState.collectAsStateWithLifecycle()
    val activeAudioFormat by viewModel.activeAudioFormat.collectAsStateWithLifecycle()
    val soundSettings by viewModel.soundSettings.collectAsStateWithLifecycle()
    val equalizerSettings by viewModel.equalizerSettings.collectAsStateWithLifecycle()
    val deviceAudioSettings by viewModel.deviceAudioSettings.collectAsStateWithLifecycle()
    val autoSwitchDeviceProfiles by viewModel.autoSwitchDeviceProfiles.collectAsStateWithLifecycle()

    var showSignalPathDialog by remember { mutableStateOf(false) }

    val volume = soundSettings.volume
    val bitPerfect = soundSettings.bitPerfect
    val audioOffload = soundSettings.audioOffload
    val audioFloatOutput = soundSettings.audioFloatOutput
    val skipSilence = soundSettings.skipSilence
    val monoDownmix = soundSettings.monoDownmix
    val clipGuard = soundSettings.clipGuard
    val balance = soundSettings.balance
    val tempo = soundSettings.tempo
    val crossfeed = soundSettings.crossfeed

    val isBitPerfectActuallyActive = bitPerfect && bitPerfectState.isActive
    val enableAudioEffects = !audioOffload && !isBitPerfectActuallyActive && !audioFloatOutput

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
    LaunchedEffect(tempoSpeed, tempoPitch, tempo.isFixedPitch) {
        tempoPitchSliderState.value = if (tempo.isFixedPitch) tempoSpeed else tempoPitch
    }

    if (showSignalPathDialog) {
        val deviceKey = outputDevice.profileKey
        val snapshot = remember(
            activeAudioFormat,
            soundSettings,
            equalizerSettings,
            outputDevice,
            bitPerfectState,
            deviceAudioSettings
        ) {
            AudioSignalPathBuilder.build(
                format = activeAudioFormat,
                soundSettings = soundSettings,
                equalizerSettings = equalizerSettings,
                outputDevice = outputDevice,
                outputDeviceName = outputDevice.getDeviceName(context),
                bitPerfectState = bitPerfectState,
                currentReplayGainDb = viewModel.currentReplayGainDb,
                eqProfileName = equalizerSettings.currentProfile.getName(context),
                hasSavedDeviceProfile = deviceKey != null && deviceAudioSettings.containsKey(deviceKey)
            )
        }
        AudioSignalPathDialog(
            snapshot = snapshot,
            playerColorScheme = playerColorScheme,
            onDismiss = { showSignalPathDialog = false }
        )
    }

    BottomSheetDialogSurface(
        playerColorScheme = playerColorScheme,
        isFromPlayer = true,
        title = {
            Text(
                text = stringResource(R.string.sound_settings),
                color = playerColorScheme.primary
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            item(key = "audio_device", contentType = "device") {
                AudioDeviceInfo(
                    outputDevice = outputDevice,
                    bitPerfectState = bitPerfectState,
                    playerColorScheme = playerColorScheme,
                    onClick = { viewModel.showOutputDeviceSelector(context) },
                    onInspectSignalPath = { showSignalPathDialog = true }
                )
            }

            item(key = "volume_balance", contentType = "volume") {
                VolumeAndBalanceCard(
                    volumeSliderState = volumeSliderState,
                    currentVolume = currentVolume,
                    volumeEnabled = !bitPerfectState.isActive || !bitPerfectState.isVolumeFixed,
                    balanceSliderState = balanceSliderState,
                    enableAudioEffects = enableAudioEffects,
                    playerColorScheme = playerColorScheme,
                    onVolumeChange = {
                        currentVolume = it
                        viewModel.setVolume(it, apply = false)
                    },
                    onVolumeChangeFinished = { viewModel.setVolume(currentVolume) },
                    onBalanceChange = {
                        centerBalance = it
                        viewModel.setBalance(it, apply = false)
                    },
                    onBalanceChangeFinished = { viewModel.setBalance(centerBalance) },
                    onResetClick = {
                        viewModel.setVolume(1f)
                        viewModel.setBalance(0f)
                    }
                )
            }

            item(key = "crossfeed", contentType = "crossfeed") {
                CrossfeedCard(
                    visible = !isBitPerfectActuallyActive && !audioOffload,
                    currentMode = crossfeed,
                    playerColorScheme = playerColorScheme,
                    onSelectMode = viewModel::setCrossfeedMode
                )
            }

            item(key = "speed_pitch", contentType = "tempo") {
                SpeedAndPitchCard(
                    visible = !isBitPerfectActuallyActive,
                    tempoSpeedSliderState = tempoSpeedSliderState,
                    tempoPitchSliderState = tempoPitchSliderState,
                    tempoSpeed = tempoSpeed,
                    tempoPitch = tempoPitch,
                    speedRange = tempo.speedRange,
                    pitchRange = tempo.pitchRange,
                    isFixedPitch = tempo.isFixedPitch,
                    playerColorScheme = playerColorScheme,
                    onToggleFixedPitch = { viewModel.setTempo(isFixedPitch = !tempo.isFixedPitch) },
                    onResetTempo = { viewModel.setTempo(speed = 1f, pitch = 1f) },
                    onSpeedChange = {
                        tempoSpeed = it
                        viewModel.setTempo(speed = it, apply = false)
                    },
                    onSpeedChangeFinished = { viewModel.setTempo(speed = tempoSpeed) },
                    onPitchChange = {
                        tempoPitch = it
                        viewModel.setTempo(pitch = it, apply = false)
                    },
                    onPitchChangeFinished = { viewModel.setTempo(pitch = tempoPitch) },
                    onSelectSpeedPreset = { preset ->
                        tempoSpeed = preset
                        viewModel.setTempo(speed = preset)
                    },
                    onSelectPitchPreset = { preset ->
                        tempoPitch = preset
                        viewModel.setTempo(pitch = preset)
                    }
                )
            }

            item(key = "output_device_profiles", contentType = "device_profiles") {
                OutputDeviceAutoProfileCard(
                    outputDevice = outputDevice,
                    autoSwitchEnabled = autoSwitchDeviceProfiles,
                    savedProfiles = deviceAudioSettings,
                    playerColorScheme = playerColorScheme,
                    onToggleAutoSwitch = viewModel::setAutoSwitchDeviceProfiles,
                    onCaptureCurrentForDevice = {
                        viewModel.captureCurrentSoundProfileForDevice(outputDevice)
                        context.showToast(
                            resources.getString(
                                R.string.device_profile_saved_toast,
                                outputDevice.getDeviceName(context)
                            )
                        )
                    },
                    onSetVolumeCap = { cap ->
                        viewModel.setDeviceVolumeCap(context, outputDevice, cap)
                    },
                    onClearDeviceProfile = { key ->
                        viewModel.clearDeviceAudioSettings(key)
                    }
                )
            }

            item(key = "advanced_settings", contentType = "advanced") {
                AdvancedSoundSettingsCard(
                    bitPerfect = bitPerfect,
                    audioOffload = audioOffload,
                    audioFloatOutput = audioFloatOutput,
                    skipSilence = skipSilence,
                    monoDownmix = monoDownmix,
                    clipGuard = clipGuard,
                    enableAudioEffects = enableAudioEffects,
                    dspAvailable = !isBitPerfectActuallyActive && !audioOffload,
                    playerColorScheme = playerColorScheme,
                    onBitPerfectChange = viewModel::setEnableBitPerfect,
                    onAudioOffloadChange = viewModel::setEnableAudioOffload,
                    onAudioFloatOutputChange = viewModel::setEnableAudioFloatOutput,
                    onSkipSilenceChange = viewModel::setEnableSkipSilences,
                    onMonoDownmixChange = viewModel::setEnableMonoDownmix,
                    onClipGuardChange = viewModel::setEnableClipGuard
                )
            }
        }
    }
}
