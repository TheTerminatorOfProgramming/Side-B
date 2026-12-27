@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.screen.equalizer

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ShareCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.MIME_TYPE_APPLICATION
import com.ttop.audiodeck.extensions.MIME_TYPE_PLAIN_TEXT
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.toChooser
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import com.ttop.audiodeck.ui.component.compose.EmptyView
import com.ttop.audiodeck.ui.component.compose.EmptyViewDefaults
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.ObserveAsEvent
import com.ttop.audiodeck.ui.component.compose.rememberDetailBottomClearance
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import com.ttop.audiodeck.playback.equalizer.ExternalEqualizerLaunchResult
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.Preferences
import org.koin.compose.viewmodel.koinActivityViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EqualizerScreen(
    isFromPlayer: Boolean = false,
    onBackClick: () -> Unit,
    eqViewModel: EqualizerViewModel = koinViewModel(),
    playerViewModel: PlayerViewModel = koinActivityViewModel()
) {
    val context = LocalContext.current

    val themeColorScheme = remember(context) { PlayerColorScheme.themeColorScheme(context) }
    val livePlayerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = themeColorScheme
    )
    val playerColorScheme = if (isFromPlayer) livePlayerColorScheme else themeColorScheme

    val hasSystemEqualizer = remember(context) { eqViewModel.hasSystemEqualizer(context) }

    val importProfileLauncher = rememberLauncherForActivityResult(OpenDocument()) { data: Uri? ->
        eqViewModel.requestImport(data)
    }

    val importAutoEqProfileLauncher = rememberLauncherForActivityResult(OpenDocument()) { data: Uri? ->
        eqViewModel.requestAutoEqImport(data)
    }

    val systemEqualizerLauncher =
        rememberLauncherForActivityResult(StartActivityForResult()) {}

    var exportableContent by rememberSaveable { mutableStateOf<String?>(null) }
    val exportProfileLauncher =
        rememberLauncherForActivityResult(CreateDocument(MIME_TYPE_APPLICATION)) { data: Uri? ->
            eqViewModel.exportConfiguration(data, exportableContent)
        }

    fun importProfiles(autoEq: Boolean) {
        try {
            if (autoEq) {
                importAutoEqProfileLauncher.launch(arrayOf(MIME_TYPE_PLAIN_TEXT))
                context.showToast(R.string.select_a_file_containing_autoeq_params)
            } else {
                importProfileLauncher.launch(arrayOf(MIME_TYPE_APPLICATION))
                context.showToast(R.string.select_a_file_containing_audiodeck_eq_profiles)
            }
        } catch (_: ActivityNotFoundException) {
            context.showToast(R.string.file_picker_not_found)
        }
    }

    fun shareConfiguration(data: Uri, mimeType: String) {
        val shareIntent = ShareCompat.IntentBuilder(context)
            .setStream(data)
            .setType(mimeType)
            .intent
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(
                shareIntent.toChooser(context.getString(R.string.share_eq_profiles))
            )
        } catch (_: ActivityNotFoundException) {
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    val equalizerSettings by eqViewModel.equalizerSettings.collectAsStateWithLifecycle()
    val soundSettings by eqViewModel.soundSettings.collectAsStateWithLifecycle()
    val currentAudioDevice by eqViewModel.audioDevice.collectAsStateWithLifecycle()
    val knownAudioDevices by eqViewModel.knownAudioDevices.collectAsStateWithLifecycle()
    val deviceAudioSettings by eqViewModel.deviceAudioSettings.collectAsStateWithLifecycle()
    val eqProfiles by eqViewModel.eqProfiles.collectAsStateWithLifecycle(emptyList())
    val eqBands by eqViewModel.eqBands.collectAsStateWithLifecycle(emptyList())
    val autoEqSyncState by eqViewModel.autoEqSyncState.collectAsStateWithLifecycle()
    val replayGainScanState by eqViewModel.replayGainScanState.collectAsStateWithLifecycle()

    val replayGainWriteLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        eqViewModel.onReplayGainWritePermissionResult(
            context = context,
            granted = result.resultCode == android.app.Activity.RESULT_OK
        )
    }

    LaunchedEffect(replayGainScanState.pendingWriteUris) {
        val uris = replayGainScanState.pendingWriteUris
            .filter { it.authority == android.provider.MediaStore.AUTHORITY }
        if (uris.isNotEmpty()) {
            eqViewModel.consumeReplayGainPendingWriteUris()
            runCatching {
                val pendingIntent = android.provider.MediaStore.createWriteRequest(context.contentResolver, uris)
                replayGainWriteLauncher.launch(
                    androidx.activity.result.IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            }.onFailure {
                eqViewModel.onReplayGainWritePermissionResult(context, granted = false)
            }
        }
    }

    val availableSpecificDevices = remember(currentAudioDevice, knownAudioDevices, context) {
        val currentKnown = currentAudioDevice.toKnownDevice(context)
        if (currentKnown != null && knownAudioDevices.none { it.key == currentKnown.key }) {
            listOf(currentKnown) + knownAudioDevices
        } else {
            knownAudioDevices
        }
    }

    val eqState = equalizerSettings.eqState
    val eqCurrentProfile = equalizerSettings.currentProfile
    val eqBandCapabilities = equalizerSettings.bandCapabilities
    val autoEqProfiles = equalizerSettings.autoEqProfiles
    val virtualizer = equalizerSettings.virtualizer
    val bassBoost = equalizerSettings.bassBoost
    val loudnessGain = equalizerSettings.loudnessGain
    val compressor = equalizerSettings.compressor
    val limiter = equalizerSettings.limiter
    val replayGain = soundSettings.replayGain

    var activeDialog by rememberSaveable(stateSaver = EqualizerDialog.Saver) {
        mutableStateOf<EqualizerDialog?>(null)
    }

    var shareProfileState by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    LaunchedEffect(shareProfileState) {
        val currentData = shareProfileState ?: return@LaunchedEffect
        val (data, mimeType) = currentData
        val result = snackbarHostState.showSnackbar(
            message = context.getString(R.string.profiles_exported_successfully),
            actionLabel = context.getString(R.string.action_share),
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            shareConfiguration(data, mimeType)
        }
        shareProfileState = null
    }

    val isProfileSelectorOpen = activeDialog is EqualizerDialog.ProfileSelector
    LaunchedEffect(isProfileSelectorOpen) {
        if (!isProfileSelectorOpen) {
            eqViewModel.searchAutoEq("")
        }
    }

    LaunchedEffect(Unit) {
        eqViewModel.syncAutoEqDatabase(fetchRemote = false)
    }

    ObserveAsEvent(eqViewModel.uiEvent) { event ->
        when (event) {
            is EqualizerUiEvent.Action -> {
                if (event.messageRes != 0) context.showToast(event.messageRes)
                if (event.canDismiss) {
                    activeDialog = when (val current = activeDialog) {
                        EqualizerDialog.ProfileSaver,
                        is EqualizerDialog.ImportAutoEqProfile -> null

                        is EqualizerDialog.ProfileSelector -> {
                            if (current.subDialog is ProfileSelectorSubDialog.Edit) {
                                EqualizerDialog.ProfileSelector()
                            } else {
                                current
                            }
                        }

                        else -> current
                    }
                }
            }

            is EqualizerUiEvent.Deletion -> {
                if (event.success) {
                    val message = if (event.isAutoEq) {
                        context.getString(R.string.autoeq_profile_x_deleted, event.profileName)
                    } else {
                        context.getString(R.string.profile_x_deleted, event.profileName)
                    }
                    context.showToast(message)
                }
                activeDialog = when (val current = activeDialog) {
                    is EqualizerDialog.DeleteProfile -> null
                    is EqualizerDialog.ProfileSelector -> {
                        if (current.subDialog is ProfileSelectorSubDialog.Delete) {
                            EqualizerDialog.ProfileSelector()
                        } else {
                            current
                        }
                    }

                    else -> current
                }
            }

            is EqualizerUiEvent.ExportRequest -> {
                if (event.success && event.data != null) {
                    exportableContent = event.data.second
                    try {
                        exportProfileLauncher.launch(event.data.first)
                        context.showToast(R.string.select_a_file_to_save_the_exported_profiles)
                    } catch (_: ActivityNotFoundException) {
                        exportableContent = null
                        context.showToast(R.string.file_picker_not_found)
                    }
                } else if (event.messageRes != 0) {
                    context.showToast(event.messageRes)
                }
            }

            is EqualizerUiEvent.ExportResult -> {
                if (event.success && event.uri != null && event.mimeType != null) {
                    if (event.isShare) {
                        shareConfiguration(event.uri, event.mimeType)
                    } else {
                        shareProfileState = Pair(event.uri, event.mimeType)
                    }
                } else if (event.messageRes != 0) {
                    context.showToast(event.messageRes)
                }
            }

            is EqualizerUiEvent.ImportRequest -> {
                if (event.success) {
                    activeDialog = EqualizerDialog.ImportProfiles(event.profiles)
                } else if (event.messageRes != 0) {
                    context.showToast(event.messageRes)
                }
            }

            is EqualizerUiEvent.ImportResult -> {
                if (event.success && event.count > 0) {
                    context.showToast(context.getString(R.string.imported_x_profiles, event.count))
                } else if (event.messageRes != 0) {
                    context.showToast(event.messageRes)
                }
            }

            is EqualizerUiEvent.AutoEqSyncResult -> {
                if (event.success && event.count > 0) {
                    context.showToast(context.getString(R.string.autoeq_sync_success, event.count))
                } else {
                    context.showToast(R.string.autoeq_sync_failed)
                }
            }

            is EqualizerUiEvent.AutoEqImportRequest -> {
                if (event.success && event.profile != null) {
                    activeDialog = EqualizerDialog.ImportAutoEqProfile(event.profile)
                } else if (event.messageRes != 0) {
                    context.showToast(event.messageRes)
                }
            }

            is EqualizerUiEvent.BandCountChange -> {
                if (event.success) {
                    context.showToast(R.string.band_configuration_changed_successfully)
                } else {
                    context.showToast(R.string.band_configuration_could_not_be_changed)
                }
            }
        }
    }

    EqualizerDialogHost(
        activeDialog = activeDialog,
        onDialogChange = { activeDialog = it },
        eqViewModel = eqViewModel,
        eqState = eqState,
        eqCurrentProfile = eqCurrentProfile,
        eqProfiles = eqProfiles,
        autoEqProfiles = autoEqProfiles,
        autoEqSyncState = autoEqSyncState,
        availableSpecificDevices = availableSpecificDevices,
        connectedDeviceKey = currentAudioDevice.specificDeviceKey,
        playerColorScheme = playerColorScheme,
        onImportProfiles = ::importProfiles,
        hasSystemEqualizer = hasSystemEqualizer,
        onOpenSystemEqualizer = {
            when (val result = eqViewModel.resolveExternalEqualizerLaunch(context)) {
                is ExternalEqualizerLaunchResult.Launch -> {
                    try {
                        systemEqualizerLauncher.launch(result.intent)
                    } catch (_: ActivityNotFoundException) {
                        context.showToast(R.string.no_equalizer)
                    }
                }
                ExternalEqualizerLaunchResult.MissingAudioSession -> {
                    context.showToast(R.string.no_audio_ID)
                }
                ExternalEqualizerLaunchResult.NotAvailable -> {
                    context.showToast(R.string.no_equalizer)
                }
            }
        }
    )

    val buttonsOnTop = Preferences.bottomButtonsOnTop
    val bottomClearance = rememberDetailBottomClearance(isEmbedded = false)
    val effectiveBottomPadding = if (buttonsOnTop) bottomClearance + 16.dp else bottomClearance + 88.dp
    val effectiveTopPadding = if (buttonsOnTop) 88.dp else 12.dp

    Scaffold(
        containerColor = playerColorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top
        ),
        snackbarHost = {
            val snackbarBottomPadding = if (buttonsOnTop) bottomClearance + 16.dp else bottomClearance + 80.dp
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = snackbarBottomPadding)
            )
        }
    ) { contentPadding ->
        val currentDeviceKey = currentAudioDevice.specificDeviceKey
        val boundProfile = remember(currentDeviceKey, equalizerSettings.profiles) {
            currentDeviceKey?.let { key ->
                equalizerSettings.profiles.firstOrNull { key in it.associatedDeviceKeys }
            }
        }

        val enableSwitchCard: @Composable () -> Unit = {
            EnableEqualizerCard(
                eqState = eqState,
                playerColorScheme = playerColorScheme,
                onToggle = { eqViewModel.setEqualizerState(isEnabled = !eqState.enabled) }
            )
        }

        val deviceProfileCard: @Composable () -> Unit = {
            if (currentDeviceKey != null) {
                DeviceProfileCard(
                    currentDeviceKey = currentDeviceKey,
                    currentAudioDevice = currentAudioDevice,
                    boundProfile = boundProfile,
                    eqState = eqState,
                    eqCurrentProfile = eqCurrentProfile,
                    savedDevicePrefs = deviceAudioSettings[currentDeviceKey],
                    playerColorScheme = playerColorScheme,
                    onBindProfile = { profile, device ->
                        eqViewModel.bindProfileToCurrentDevice(profile, device)
                    },
                    onUnbindDevice = { key -> eqViewModel.unbindCurrentDevice(key) },
                    onSetPreferredVolume = { device, enabled ->
                        eqViewModel.setDevicePreferredVolume(device, enabled)
                    },
                    onSetBitPerfect = { device, enabled ->
                        eqViewModel.setDeviceBitPerfect(device, enabled)
                    }
                )
            }
        }

        val eqProfileCard: @Composable () -> Unit = {
            EqProfileCard(
                eqState = eqState,
                eqCurrentProfile = eqCurrentProfile,
                autoEqSyncState = autoEqSyncState,
                playerColorScheme = playerColorScheme,
                onOpenSelector = { activeDialog = EqualizerDialog.ProfileSelector() },
                onDeleteCurrentProfile = {
                    activeDialog = EqualizerDialog.DeleteProfile(eqCurrentProfile)
                },
                onSaveProfile = { activeDialog = EqualizerDialog.ProfileSaver }
            )
        }

        val graphicEqCard: @Composable () -> Unit = {
            GraphicEqualizerCard(
                eqState = eqState,
                eqBands = eqBands,
                eqBandCapabilities = eqBandCapabilities,
                playerColorScheme = playerColorScheme,
                onRequestBandCountChange = { newBandCount ->
                    activeDialog = EqualizerDialog.ChangeBandCount(newBandCount)
                },
                onBandGainChangeFinished = { bandIndex, bandGain ->
                    eqViewModel.setCustomProfileBandGain(bandIndex, bandGain)
                },
                onFlattenBands = { eqViewModel.flattenEqualizerBands() }
            )
        }

        val virtualizerCard: @Composable () -> Unit = {
            VirtualizerCard(
                eqState = eqState,
                virtualizer = virtualizer,
                playerColorScheme = playerColorScheme,
                onSetEnabled = { eqViewModel.setVirtualizer(enabled = it) },
                onSetStrength = { eqViewModel.setVirtualizer(strength = it) }
            )
        }

        val bassBoostCard: @Composable () -> Unit = {
            BassBoostCard(
                eqState = eqState,
                bassBoost = bassBoost,
                playerColorScheme = playerColorScheme,
                onSetEnabled = { eqViewModel.setBassBoost(enabled = it) },
                onSetStrength = { eqViewModel.setBassBoost(strength = it) }
            )
        }

        val loudnessCard: @Composable () -> Unit = {
            LoudnessCard(
                eqState = eqState,
                loudnessGain = loudnessGain,
                playerColorScheme = playerColorScheme,
                onSetEnabled = { eqViewModel.setLoudnessGain(enabled = it) },
                onSetGain = { eqViewModel.setLoudnessGain(gain = it) }
            )
        }

        val compressorCard: @Composable () -> Unit = {
            CompressorCard(
                eqState = eqState,
                compressor = compressor,
                playerColorScheme = playerColorScheme,
                onUpdate = { enabled, threshold, ratio, attack, release, knee, gate, pre, post ->
                    val current = eqViewModel.equalizerSettings.value.compressor
                    eqViewModel.setCompressor(
                        enabled = enabled ?: current.enabled,
                        threshold = threshold ?: current.threshold,
                        ratio = ratio ?: current.ratio,
                        attackTimeMs = attack ?: current.attackTimeMs,
                        releaseTimeMs = release ?: current.releaseTimeMs,
                        kneeWidth = knee ?: current.kneeWidth,
                        noiseGateThreshold = gate ?: current.noiseGateThreshold,
                        preGain = pre ?: current.preGain,
                        postGain = post ?: current.postGain
                    )
                },
                onReset = { eqViewModel.resetCompressor() }
            )
        }

        val limiterCard: @Composable () -> Unit = {
            LimiterCard(
                eqState = eqState,
                limiter = limiter,
                playerColorScheme = playerColorScheme,
                onUpdate = { enabled, threshold, ratio, attack, release, post ->
                    val current = eqViewModel.equalizerSettings.value.limiter
                    eqViewModel.setLimiter(
                        enabled = enabled ?: current.enabled,
                        threshold = threshold ?: current.threshold,
                        ratio = ratio ?: current.ratio,
                        attackTimeMs = attack ?: current.attackTimeMs,
                        releaseTimeMs = release ?: current.releaseTimeMs,
                        postGain = post ?: current.postGain
                    )
                },
                onReset = { eqViewModel.resetLimiter() }
            )
        }

        val replayGainCard: @Composable () -> Unit = {
            ReplayGainCard(
                replayGain = replayGain,
                scanState = replayGainScanState,
                playerColorScheme = playerColorScheme,
                onModeSelected = { eqViewModel.setReplayGain(mode = it) },
                onPreampChanged = { eqViewModel.setReplayGain(preamp = it) },
                onPreampWithoutGainChanged = { eqViewModel.setReplayGain(preampWithoutGain = it) },
                onReset = { eqViewModel.setReplayGain(preamp = 0f, preampWithoutGain = 0f) },
                onStartScan = { eqViewModel.prepareReplayGainScan(context) },
                onCancelScan = { eqViewModel.cancelReplayGainScan(context) }
            )
        }

        val backdropState = rememberUiEffectBackdropState()
        CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(playerColorScheme.surface)
                    .padding(contentPadding)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .uiEffectBackdropSource(backdropState)
                ) {
                    if (eqState.isDisabledByReason) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.equalizer_label),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = playerColorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            eqState.disableReason?.let {
                                EmptyView(
                                    icon = painterResource(R.drawable.ic_equalizer_24dp),
                                    title = stringResource(it.titleRes),
                                    colors = EmptyViewDefaults.defaultColors(
                                        iconColor = playerColorScheme.surface,
                                        iconContainerColor = playerColorScheme.primary,
                                        titleColor = playerColorScheme.primary,
                                        textColor = playerColorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        }
                    } else if (maxWidth >= 720.dp) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 24.dp,
                                        end = 24.dp,
                                        top = effectiveTopPadding,
                                        bottom = 16.dp
                                    )
                            ) {
                                enableSwitchCard()
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 24.dp)
                            ) {
                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        bottom = effectiveBottomPadding
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    if (eqState.supported) {
                                        item(key = "eq_profile", contentType = "profile_card") {
                                            eqProfileCard()
                                        }
                                        item(key = "graphic_eq", contentType = "graphic_eq_card") {
                                            graphicEqCard()
                                        }
                                    }
                                }

                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        bottom = effectiveBottomPadding
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    if (currentDeviceKey != null) {
                                        item(key = "device_profile", contentType = "device_profile_card") {
                                            deviceProfileCard()
                                        }
                                    }
                                    if (eqState.supported) {
                                        if (virtualizer.supported) {
                                            item(key = "virtualizer", contentType = "effect_slider_card") {
                                                virtualizerCard()
                                            }
                                        }
                                        if (bassBoost.supported) {
                                            item(key = "bass_boost", contentType = "effect_slider_card") {
                                                bassBoostCard()
                                            }
                                        }
                                        if (loudnessGain.supported) {
                                            item(key = "loudness", contentType = "effect_slider_card") {
                                                loudnessCard()
                                            }
                                        }
                                        if (eqState.proMode) {
                                            item(key = "compressor", contentType = "dynamics_card") {
                                                compressorCard()
                                            }
                                            item(key = "limiter", contentType = "dynamics_card") {
                                                limiterCard()
                                            }
                                        }
                                    }
                                    item(key = "replay_gain", contentType = "replay_gain_card") {
                                        replayGainCard()
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = effectiveTopPadding,
                                bottom = effectiveBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(key = "enable_switch", contentType = "switch_card") {
                                enableSwitchCard()
                            }
                            if (currentDeviceKey != null) {
                                item(key = "device_profile", contentType = "device_profile_card") {
                                    deviceProfileCard()
                                }
                            }
                            if (eqState.supported) {
                                item(key = "eq_profile", contentType = "profile_card") {
                                    eqProfileCard()
                                }
                                item(key = "graphic_eq", contentType = "graphic_eq_card") {
                                    graphicEqCard()
                                }
                                if (virtualizer.supported) {
                                    item(key = "virtualizer", contentType = "effect_slider_card") {
                                        virtualizerCard()
                                    }
                                }
                                if (bassBoost.supported) {
                                    item(key = "bass_boost", contentType = "effect_slider_card") {
                                        bassBoostCard()
                                    }
                                }
                                if (loudnessGain.supported) {
                                    item(key = "loudness", contentType = "effect_slider_card") {
                                        loudnessCard()
                                    }
                                }
                                if (eqState.proMode) {
                                    item(key = "compressor", contentType = "dynamics_card") {
                                        compressorCard()
                                    }
                                    item(key = "limiter", contentType = "dynamics_card") {
                                        limiterCard()
                                    }
                                }
                            }
                            item(key = "replay_gain", contentType = "replay_gain_card") {
                                replayGainCard()
                            }
                        }
                    }
                }

                DetailFloatingBottomControls(
                    isEmbedded = false,
                    selectedCount = 0,
                    allSelected = false,
                    surfaceColor = playerColorScheme.surface,
                    primaryColor = playerColorScheme.primary,
                    bottomClearance = bottomClearance,
                    onNavigateUp = onBackClick,
                    onClearSelection = {},
                    onToggleSelectAll = {},
                    onSelectionOverflowClick = {},
                    onOverflowClick = { activeDialog = EqualizerDialog.MenuBottomSheet }
                )
            }
        }
    }
}
