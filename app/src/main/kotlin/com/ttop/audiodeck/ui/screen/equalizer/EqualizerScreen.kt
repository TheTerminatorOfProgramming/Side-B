@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.screen.equalizer

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.app.ShareCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import com.ttop.audiodeck.core.model.audiodevice.KnownAudioDevice
import com.ttop.audiodeck.core.model.equalizer.EqBand
import com.ttop.audiodeck.core.model.equalizer.EqEngineMode
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.ReplayGainState
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqProfile
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqSyncState
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.local.room.AutoEqEntity
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import com.ttop.audiodeck.extensions.MIME_TYPE_APPLICATION
import com.ttop.audiodeck.extensions.MIME_TYPE_PLAIN_TEXT
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.ButtonGroup
import com.ttop.audiodeck.ui.component.compose.CollapsibleAppBarScaffold
import com.ttop.audiodeck.ui.component.compose.ConfirmDialog
import com.ttop.audiodeck.ui.component.compose.DialogCheckBox
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithCheckBox
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithRadio
import com.ttop.audiodeck.ui.component.compose.EmptyView
import com.ttop.audiodeck.ui.component.compose.EmptyViewColors
import com.ttop.audiodeck.ui.component.compose.EqualizerWaveform
import com.ttop.audiodeck.ui.component.compose.InputDialog
import com.ttop.audiodeck.ui.component.compose.MaterialSwitch
import com.ttop.audiodeck.ui.component.compose.ShapedText
import com.ttop.audiodeck.ui.component.compose.SwitchCard
import com.ttop.audiodeck.ui.component.compose.TipView
import com.ttop.audiodeck.ui.component.compose.TitledCard
import com.ttop.audiodeck.ui.component.compose.menu.MenuColors
import com.ttop.audiodeck.ui.component.compose.menu.MenuItem
import com.ttop.audiodeck.ui.component.compose.menu.TopAppBarMenu
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import org.koin.compose.viewmodel.koinActivityViewModel
import org.koin.compose.viewmodel.koinViewModel
import java.util.Locale

private const val PRESET_NAME_MAX_LENGTH = 48

private enum class ProfilesMode(@StringRes val nameRes: Int) {
    EQ(R.string.eq_profiles_title),
    AutoEq(R.string.autoeq_profiles_title)
}

@Composable
fun EqualizerScreen(
    onBackClick: () -> Unit,
    eqViewModel: EqualizerViewModel = koinViewModel(),
    playerViewModel: PlayerViewModel = koinActivityViewModel()
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    val hapticFeedback = LocalHapticFeedback.current

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )

    val hasSystemEqualizer = remember { eqViewModel.hasSystemEqualizer(context) }

    val importProfileLauncher = rememberLauncherForActivityResult(OpenDocument()) { data: Uri? ->
        eqViewModel.requestImport(data)
    }

    val importAutoEqProfileLauncher = rememberLauncherForActivityResult(OpenDocument()) { data: Uri? ->
        eqViewModel.requestAutoEqImport(data)
    }

    var exportableContent by remember { mutableStateOf<String?>(null) }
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
            context.showToast("File picker not found")
        }
    }

    fun shareConfiguration(data: Uri, mimeType: String) {
        val builder = ShareCompat.IntentBuilder(context)
            .setChooserTitle(R.string.share_eq_profiles)
            .setStream(data)
            .setType(mimeType)
        try {
            builder.startChooser()
        } catch (_: ActivityNotFoundException) {
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    val equalizerSettings by eqViewModel.equalizerSettings.collectAsState()
    val soundSettings by eqViewModel.soundSettings.collectAsState()
    val currentAudioDevice by eqViewModel.audioDevice.collectAsState()
    val knownAudioDevices by eqViewModel.knownAudioDevices.collectAsState()
    val deviceAudioSettings by eqViewModel.deviceAudioSettings.collectAsState()

    val availableSpecificDevices = remember(currentAudioDevice, knownAudioDevices) {
        val currentKnown = currentAudioDevice.toKnownDevice(context)
        if (currentKnown != null && knownAudioDevices.none { it.key == currentKnown.key }) {
            listOf(currentKnown) + knownAudioDevices
        } else {
            knownAudioDevices
        }
    }

    val eqState = equalizerSettings.eqState
    val eqCurrentProfile = equalizerSettings.currentProfile
    val eqProfiles by eqViewModel.eqProfiles.collectAsState(emptyList())
    val eqBandCapabilities = equalizerSettings.bandCapabilities
    val eqBands by eqViewModel.eqBands.collectAsState(emptyList())
    val autoEqProfiles = equalizerSettings.autoEqProfiles

    val virtualizer = equalizerSettings.virtualizer
    val bassBoost = equalizerSettings.bassBoost
    val loudnessGain = equalizerSettings.loudnessGain
    val compressor = equalizerSettings.compressor
    val limiter = equalizerSettings.limiter
    val replayGain = soundSettings.replayGain

    val autoEqSyncState by eqViewModel.autoEqSyncState.collectAsState()

    val availableBandCounts = remember(eqBandCapabilities, eqState.proMode) {
        eqBandCapabilities.getAvailableBandCounts(eqState.proMode)
    }

    val bandResponseValues = remember(eqBands) {
        mutableStateListOf<Float>().also { values ->
            eqBands.forEach { band ->
                values.add(band.value)
            }
        }
    }

    var editProfileState by remember { mutableStateOf<Pair<EqProfile, Boolean>?>(null) }
    var deleteProfileState by remember { mutableStateOf<Pair<EqProfile, Boolean>?>(null) }

    var shareProfileState by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    LaunchedEffect(shareProfileState) {
        val currentData = shareProfileState
        if (currentData != null) {
            val (data, mimeType) = currentData
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.profiles_exported_successfully),
                actionLabel = context.getString(R.string.action_share),
                duration = SnackbarDuration.Long
            )
            when (result) {
                SnackbarResult.Dismissed -> shareProfileState = null
                SnackbarResult.ActionPerformed -> {
                    shareConfiguration(data, mimeType)
                    shareProfileState = null
                }
            }
        }
    }

    var showBandCountSelector by remember { mutableStateOf(false) }
    var showShareProfileDialog by remember { mutableStateOf(false) }
    var showProfileSaverDialog by remember { mutableStateOf(false) }
    var showProfileSelectorDialog by remember { mutableStateOf(false) }
    var showSetEngineDialog by remember { mutableStateOf(false) }
    var showResetEqDialog by remember { mutableStateOf(false) }

    LaunchedEffect(showProfileSelectorDialog) {
        if (!showProfileSelectorDialog)
            eqViewModel.searchAutoEq("")
    }

    var showImportDialog by remember { mutableStateOf(false) }
    var profilesToImport by remember { mutableStateOf<List<EqProfile>>(emptyList()) }
    var importAutoEqProfileState by remember { mutableStateOf<Pair<AutoEqProfile, Boolean>?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var changeBandCountState by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }

    val uiEvent by eqViewModel.uiEvent.collectAsState(null)
    LaunchedEffect(uiEvent) {
        when (val event = uiEvent) {
            is EqualizerUiEvent.Action -> {
                if (event.messageRes != 0) context.showToast(event.messageRes)
                if (event.canDismiss) {
                    showProfileSaverDialog = false
                    editProfileState = null
                    importAutoEqProfileState = null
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
                deleteProfileState = null
            }
            is EqualizerUiEvent.ExportRequest -> {
                if (event.success && event.data != null) {
                    exportableContent = event.data.second
                    try {
                        exportProfileLauncher.launch(event.data.first)
                        context.showToast(R.string.select_a_file_to_save_the_exported_profiles)
                    } catch (_: ActivityNotFoundException) {
                        exportableContent = null
                        context.showToast("File picker not found")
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
                    profilesToImport = event.profiles
                    showImportDialog = true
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
                    importAutoEqProfileState = Pair(event.profile, true)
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
            null -> {}
        }
    }

    if (showImportDialog && profilesToImport.isNotEmpty()) {
        ProfileCheckDialog(
            playerColorScheme = playerColorScheme,
            icon = painterResource(R.drawable.ic_file_save_24dp),
            title = stringResource(R.string.import_profiles),
            message = stringResource(R.string.select_profiles_to_import),
            confirmButton = stringResource(R.string.import_action),
            profiles = profilesToImport,
            onDismiss = { showImportDialog = false },
            onConfirm = { selectedProfiles ->
                eqViewModel.importProfiles(selectedProfiles)
                showImportDialog = false
            }
        )
    }

    importAutoEqProfileState?.let { (profile, showDialog) ->
        if (showDialog) {
            InputDialog(
                icon = painterResource(R.drawable.ic_file_save_24dp),
                message = stringResource(R.string.please_enter_a_name_for_this_profile),
                inputHint = stringResource(R.string.profile_name),
                inputPrefill = profile.name,
                inputMaxLength = PRESET_NAME_MAX_LENGTH,
                checkBoxPrompt = stringResource(R.string.replace_profile_with_same_name),
                confirmButton = stringResource(R.string.action_save),
                playerColorScheme = playerColorScheme,
                onConfirm = { name, isChecked ->
                    eqViewModel.importAutoEqProfile(profile, name, isChecked)
                },
                onDismiss = { importAutoEqProfileState = null }
            )
        }
    }

    if (showExportDialog && eqProfiles.isNotEmpty()) {
        ProfileCheckDialog(
            playerColorScheme = playerColorScheme,
            icon = painterResource(R.drawable.ic_file_export_24dp),
            title = stringResource(R.string.export_profiles),
            message = stringResource(R.string.select_profiles_to_export),
            confirmButton = stringResource(android.R.string.ok),
            profiles = eqProfiles,
            onDismiss = { showExportDialog = false },
            onConfirm = { selectedProfiles ->
                eqViewModel.generateExportData(selectedProfiles)
                showExportDialog = false
            }
        )
    }

    if (showShareProfileDialog && eqProfiles.isNotEmpty()) {
        ProfileCheckDialog(
            playerColorScheme = playerColorScheme,
            icon = painterResource(R.drawable.ic_share_24dp),
            title = stringResource(R.string.share_profiles),
            message = stringResource(R.string.select_profiles_to_share),
            confirmButton = stringResource(R.string.action_share),
            profiles = eqProfiles,
            onDismiss = { showShareProfileDialog = false },
            onConfirm = { selectedProfiles ->
                eqViewModel.shareProfiles(context, selectedProfiles)
                showShareProfileDialog = false
            }
        )
    }

    if (showProfileSaverDialog) {
        ProfileSaverDialog(
            playerColorScheme = playerColorScheme,
            specificDevices = availableSpecificDevices,
            connectedDeviceKey = currentAudioDevice.specificDeviceKey,
            onConfirm = { profileName: String, allowReplace: Boolean, associatedDevices: Set<AudioDeviceType>, associatedDeviceKeys: Set<String> ->
                eqViewModel.saveProfile(profileName, allowReplace, associatedDevices, associatedDeviceKeys)
            },
            onDismiss = { showProfileSaverDialog = false }
        )
    }

    editProfileState?.let { (targetProfile, showDialog) ->
        if (showDialog) {
            ProfileEditorDialog(
                playerColorScheme = playerColorScheme,
                profile = targetProfile,
                specificDevices = availableSpecificDevices,
                connectedDeviceKey = currentAudioDevice.specificDeviceKey,
                onConfirm = { newName, newAssociations, newDeviceKeys ->
                    eqViewModel.editProfile(targetProfile, newName, newAssociations, newDeviceKeys)
                },
                onDismiss = { editProfileState = null }
            )
        }
    }

    deleteProfileState?.let { (targetProfile, showDialog) ->
        if (showDialog) {
            ConfirmDialog(
                icon = painterResource(R.drawable.ic_delete_24dp),
                title = stringResource(R.string.delete_profile_label),
                message = stringResource(R.string.delete_profile_x, targetProfile.name),
                confirmButton = stringResource(R.string.delete_action),
                dismissButton = stringResource(R.string.no),
                onConfirm = { eqViewModel.deleteProfile(context, targetProfile) },
                playerColorScheme = playerColorScheme,
                onDismiss = { deleteProfileState = null }
            )
        }
    }

    changeBandCountState?.let { (bandCount, showDialog) ->
        if (showDialog) {
            ConfirmDialog(
                icon = painterResource(R.drawable.ic_graphic_eq_24dp),
                title = stringResource(R.string.change_band_count_title),
                message = stringResource(R.string.change_band_count_message),
                confirmButton = stringResource(R.string.continue_action),
                dismissButton = stringResource(R.string.no),
                onConfirm = {
                    eqViewModel.setBandCount(bandCount)
                    showBandCountSelector = false
                    changeBandCountState = null
                },
                playerColorScheme = playerColorScheme,
                onDismiss = { changeBandCountState = null }
            )
        }
    }

    if (showProfileSelectorDialog) {
        val autoEqSearchResults by eqViewModel.autoEqSearchState.collectAsState(emptyList())
        ProfileSelectorDialog(
            playerColorScheme = playerColorScheme,
            profiles = eqProfiles,
            autoEqProfiles = autoEqProfiles,
            autoEqSearchResults = autoEqSearchResults,
            autoEqSyncState = autoEqSyncState,
            selectedProfile = eqCurrentProfile,
            onSelectEqProfile = { profile ->
                eqViewModel.setEqualizerProfile(profile)
                showProfileSelectorDialog = false
            },
            onSelectAutoEqProfile = { profile ->
                eqViewModel.setAutoEqProfile(profile)
                showProfileSelectorDialog = false
            },
            onSelectRemoteAutoEqProfile = { entity ->
                eqViewModel.setRemoteAutoEqProfile(entity)
                showProfileSelectorDialog = false
            },
            onSearchAutoEq = { eqViewModel.searchAutoEq(it) },
            onEditEqProfile = { profile -> editProfileState = Pair(profile, true) },
            onDeleteEqProfile = { profile -> deleteProfileState = Pair(profile, true) },
            onDeleteAutoEqProfile = { eqViewModel.deleteAutoEqProfile(it) },
            onImportAutoEqProfile = { importProfiles(autoEq = true) },
            onSyncAutoEq = { eqViewModel.syncAutoEqDatabase() },
            onDismiss = { showProfileSelectorDialog = false }
        )
    }

    if (showSetEngineDialog) {
        EngineSelectorDialog(
            playerColorScheme = playerColorScheme,
            currentEngine = eqState.engineMode,
            onConfirm = {
                eqViewModel.setEngineMode(it)
                showSetEngineDialog = false
            },
            onDismiss = {
                showSetEngineDialog = false
            }
        )
    }

    if (showResetEqDialog) {
        ConfirmDialog(
            icon = painterResource(R.drawable.ic_restart_alt_24dp),
            title = stringResource(R.string.reset_equalizer),
            message = stringResource(R.string.are_you_sure_you_want_to_reset_the_equalizer),
            confirmButton = stringResource(R.string.reset_action),
            onConfirm = {
                eqViewModel.resetEqualizer()
                showResetEqDialog = false
            },
            playerColorScheme = playerColorScheme,
            onDismiss = { showResetEqDialog = false }
        )
    }

    LaunchedEffect(Unit) {
        eqViewModel.syncAutoEqDatabase(fetchRemote = false)
    }

    CollapsibleAppBarScaffold(
        title = stringResource(R.string.equalizer_label),
        actions = {
            TopAppBarMenu(
                items = listOf(
                    MenuItem.Button.Action(
                        text = stringResource(R.string.action_external_eq),
                        icon = painterResource(R.drawable.ic_equalizer_24dp),
                        onClick = { eqViewModel.openSystemEqualizer(context) },
                        visible = !eqState.isDisabledByReason && hasSystemEqualizer
                    ),
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.share_profiles),
                        icon = painterResource(R.drawable.ic_share_24dp),
                        onClick = { showShareProfileDialog = true },
                        enabled = eqState.isUsable && eqProfiles.isNotEmpty()
                    ),
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.export_profiles),
                        icon = painterResource(R.drawable.ic_file_export_24dp),
                        onClick = { showExportDialog = true },
                        enabled = eqState.isUsable && eqProfiles.isNotEmpty()
                    ),
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.import_profiles),
                        icon = painterResource(R.drawable.ic_file_open_24dp),
                        onClick = { importProfiles(autoEq = false) },
                        enabled = eqState.isUsable
                    ),
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.import_autoeq_profile),
                        icon = painterResource(R.drawable.ic_graphic_eq_24dp),
                        onClick = { importProfiles(autoEq = true) },
                        enabled = eqState.isUsable
                    ),
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.sync_autoeq_database),
                        icon = painterResource(R.drawable.ic_restart_alt_24dp),
                        onClick = { eqViewModel.syncAutoEqDatabase() },
                        enabled = eqState.isUsable && autoEqSyncState !is AutoEqSyncState.Syncing
                    ),
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.set_eq_engine_title),
                        icon = painterResource(R.drawable.ic_equalizer_24dp),
                        onClick = { showSetEngineDialog = true },
                        enabled = !eqState.isDisabledByReason,
                        visible = EqEngineMode.isSwitchingSupported()
                    ),
                    MenuItem.Button.Checkable(
                        text = stringResource(R.string.eq_pro_mode),
                        icon = painterResource(R.drawable.ic_instant_mix_24dp),
                        onCheckedChange = { eqViewModel.setProMode(it) },
                        isChecked = eqState.proMode,
                        enabled = eqState.isUsable,
                        visible = eqState.engineMode.supportsProMode
                    ),
                    MenuItem.Button.DropDown(
                        text = stringResource(R.string.reset_equalizer),
                        icon = painterResource(R.drawable.ic_restart_alt_24dp),
                        onClick = { showResetEqDialog = true },
                        dangerous = true,
                        enabled = eqState.isUsable
                    )
                ),
                surfaceColor = playerColorScheme.surface,
                primaryColor = playerColorScheme.primary,
                colors = MenuColors(
                    containerColor = playerColorScheme.primary,
                    actionContainerColor = playerColorScheme.surface,
                    actionContentColor = playerColorScheme.primary,
                    overflowContainerColor = playerColorScheme.surface,
                    overflowIconColor = playerColorScheme.primary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        miniPlayerMargin = 0,
        colors = TopAppBarColors(
            containerColor = playerColorScheme.surface,
            scrolledContainerColor = playerColorScheme.surface,
            navigationIconContentColor = playerColorScheme.primary,
            titleContentColor = playerColorScheme.primary,
            actionIconContentColor = playerColorScheme.primary,
            subtitleContentColor = playerColorScheme.primary,
        ),
        onBackClick = onBackClick
    ) { contentPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                horizontal = if (configuration.isLandscape) 64.dp else 16.dp,
                vertical = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(playerColorScheme.surface)
                .padding(contentPadding)
        ) {
            if (eqState.isDisabledByReason) {
                eqState.disableReason?.let {
                    item {
                        EmptyView(
                            icon = painterResource(R.drawable.ic_equalizer_24dp),
                            title = stringResource(it.titleRes),
                            modifier = Modifier.fillParentMaxSize()
                        )
                    }
                }
            } else {
                item {
                    MaterialSwitch(
                        title = stringResource(R.string.enable_equalizer),
                        subtitle = if (!eqState.supported) stringResource(R.string.not_supported) else null,
                        isChecked = eqState.isUsable,
                        enabled = eqState.supported,
                        switchColors = SwitchDefaults.colors(
                            checkedIconColor = playerColorScheme.primary,
                            checkedThumbColor =playerColorScheme.surface,
                            checkedTrackColor = playerColorScheme.primary,
                            uncheckedIconColor = playerColorScheme.primary,
                            uncheckedThumbColor = playerColorScheme.surface,
                            uncheckedTrackColor = playerColorScheme.primary,
                            disabledCheckedIconColor = playerColorScheme.primary,
                            disabledCheckedThumbColor = playerColorScheme.surface.copy(0.5f),
                            disabledCheckedTrackColor = playerColorScheme.primary.copy(0.5f),
                            disabledUncheckedIconColor = playerColorScheme.primary,
                            disabledUncheckedThumbColor = playerColorScheme.surface.copy(0.5f),
                            disabledUncheckedTrackColor = playerColorScheme.primary.copy(0.5f),
                            checkedBorderColor = Color.Transparent,
                            uncheckedBorderColor = Color.Transparent,
                            disabledCheckedBorderColor = Color.Transparent,
                            disabledUncheckedBorderColor = Color.Transparent
                        ),
                        playerColorScheme = playerColorScheme,
                        onClick = { eqViewModel.setEqualizerState(isEnabled = eqState.enabled.not()) }
                    )
                }

                val currentDeviceKey = currentAudioDevice.specificDeviceKey
                if (currentDeviceKey != null) {
                    item {
                        val deviceName = currentAudioDevice.getDeviceName(context)
                        val boundProfile = equalizerSettings.profiles.firstOrNull {
                            currentDeviceKey in it.associatedDeviceKeys
                        }
                        val isBoundToCurrent = boundProfile?.name == eqCurrentProfile.name && !eqCurrentProfile.isCustom
                        val savedDevicePrefs = deviceAudioSettings[currentDeviceKey]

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
                                            eqViewModel.unbindCurrentDevice(currentDeviceKey)
                                            context.showToast(
                                                context.getString(R.string.profile_unbound_from_device, deviceName)
                                            )
                                        } else {
                                            eqViewModel.bindProfileToCurrentDevice(eqCurrentProfile, currentAudioDevice)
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
                                                eqViewModel.setDevicePreferredVolume(currentAudioDevice, enabled)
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
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = playerColorScheme.primary,
                                            checkedTrackColor = playerColorScheme.surface,
                                            uncheckedThumbColor = playerColorScheme.primary,
                                            uncheckedTrackColor = playerColorScheme.surface.copy(alpha = 0.6f),
                                            checkedBorderColor = Color.Transparent,
                                            uncheckedBorderColor = Color.Transparent
                                        )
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
                                                    eqViewModel.setDeviceBitPerfect(currentAudioDevice, enabled)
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
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = playerColorScheme.primary,
                                                checkedTrackColor = playerColorScheme.surface,
                                                uncheckedThumbColor = playerColorScheme.primary,
                                                uncheckedTrackColor = playerColorScheme.surface.copy(alpha = 0.6f),
                                                checkedBorderColor = Color.Transparent,
                                                uncheckedBorderColor = Color.Transparent
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (eqState.supported) {
                    item {
                        TitledCard(
                            title = stringResource(R.string.eq_profile_title),
                            titleEndContent = {
                               SyncProgressIndicator(
                                    autoEqSyncState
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
                                val contentColor = playerColorScheme.primary

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(containerColor)
                                        .clickable(
                                            enabled = eqState.isUsable,
                                            onClick = { showProfileSelectorDialog = true }
                                        )
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = eqCurrentProfile.getName(context),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = contentColor,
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
                                        onClick = { deleteProfileState = Pair(eqCurrentProfile, true) },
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
                                        onClick = { showProfileSaverDialog = true },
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

                    item {
                        val containerColor = if(eqState.isUsable) {
                            playerColorScheme.surface
                        }else {
                            playerColorScheme.surface.copy(0.5f)
                        }

                        val contentColor = if(eqState.isUsable) {
                            playerColorScheme.primary
                        }else {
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
                                        onClick = {
                                            showBandCountSelector = showBandCountSelector.not()
                                        }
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
                                AnimatedVisibility(
                                    visible = eqState.enabled && showBandCountSelector
                                ) {
                                    ButtonGroup(
                                        onSelected = { newBandCount ->
                                            if (newBandCount != eqState.preferredBandCount) {
                                                changeBandCountState = Pair(newBandCount, true)
                                            }
                                        },
                                        buttonItems = availableBandCounts,
                                        buttonStateResolver = { it == eqState.preferredBandCount },
                                        borderColor =  playerColorScheme.surface,
                                        buttonColors = ToggleButtonDefaults.colors(
                                            containerColor = playerColorScheme.surface,
                                            contentColor = playerColorScheme.primary,
                                            disabledContainerColor = playerColorScheme.primary,
                                            disabledContentColor = playerColorScheme.primary,
                                            checkedContainerColor = playerColorScheme.primary,
                                            checkedContentColor = playerColorScheme.surface,
                                        ),
                                        modifier = Modifier.padding(
                                            vertical = 8.dp,
                                            horizontal = 16.dp
                                        )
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
                                                eqViewModel.setCustomProfileBandGain(
                                                    band.index,
                                                    bandGain
                                                )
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

                    if (virtualizer.supported) {
                        item {
                            var virtualizerStrength by remember(virtualizer.strength) {
                                mutableFloatStateOf(virtualizer.strength)
                            }
                            SwitchCard(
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

                                    eqViewModel.setVirtualizer(enabled = newValue)
                                },
                                checked = virtualizer.enabled && eqState.enabled,
                                title = stringResource(R.string.virtualizer_label),
                                icon = painterResource(R.drawable.ic_headphones_24dp),
                                color = playerColorScheme.primary,
                                enabled = eqState.isUsable,
                                textColor = playerColorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerColorScheme.surface,
                                    checkedThumbColor =playerColorScheme.primary,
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
                                fontSize = TextUnit.Unspecified,
                                textAlign = null
                            ) { cardContentPadding ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(cardContentPadding)
                                ) {
                                    val virtualizerSliderState = rememberSliderState(
                                        virtualizerStrength,
                                        trackRange = virtualizer.strengthRange.start..virtualizer.strengthRange.endInclusive
                                    )
                                    LaunchedEffect(virtualizerStrength) {
                                        virtualizerSliderState.value = virtualizerStrength
                                    }
                                    Slider(
                                        state = virtualizerSliderState,
                                        onValueChange = { virtualizerStrength = it },
                                        onValueChangeFinished = {
                                            eqViewModel.setVirtualizer(strength = virtualizerStrength)
                                        },
                                        enabled = eqState.isUsable,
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
                                        modifier = Modifier.weight(1f)
                                    )

                                    EQValueText(
                                        playerColorScheme = playerColorScheme,
                                        text = "${((virtualizerStrength * 100) / virtualizer.strengthRange.endInclusive).toInt()}%",
                                    )
                                }
                            }
                        }
                    }

                    if (bassBoost.supported) {
                        item {
                            var bassBoostStrength by remember(bassBoost.strength) {
                                mutableFloatStateOf(bassBoost.strength)
                            }
                            SwitchCard(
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
                                    eqViewModel.setBassBoost(enabled = newValue)
                                },
                                checked = bassBoost.enabled && eqState.enabled,
                                title = stringResource(R.string.bassboost_label),
                                icon = painterResource(R.drawable.ic_headphones_24dp),
                                enabled = eqState.isUsable,
                                color = playerColorScheme.primary,
                                textColor = playerColorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerColorScheme.surface,
                                    checkedThumbColor =playerColorScheme.primary,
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
                                fontSize = TextUnit.Unspecified,
                                textAlign = null
                            ) { cardContentPadding ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(cardContentPadding)
                                ) {
                                    val bassBoostSliderState = rememberSliderState(
                                        bassBoostStrength,
                                        trackRange = bassBoost.strengthRange.start..bassBoost.strengthRange.endInclusive
                                    )
                                    LaunchedEffect(bassBoostStrength) {
                                        bassBoostSliderState.value = bassBoostStrength
                                    }
                                    Slider(
                                        state = bassBoostSliderState,
                                        onValueChange = { bassBoostStrength = it },
                                        onValueChangeFinished = {
                                            eqViewModel.setBassBoost(strength = bassBoostStrength)
                                        },
                                        enabled = eqState.isUsable,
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
                                        modifier = Modifier.weight(1f)
                                    )

                                    EQValueText(
                                        text = "${((bassBoostStrength * 100) / bassBoost.strengthRange.endInclusive).toInt()}%",
                                        playerColorScheme = playerColorScheme
                                    )
                                }
                            }
                        }
                    }

                    if (loudnessGain.supported) {
                        item {
                            var loudnessGainValue by remember(loudnessGain.gainInDb) {
                                mutableFloatStateOf(loudnessGain.gainInDb)
                            }
                            SwitchCard(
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
                                    eqViewModel.setLoudnessGain(enabled = newValue)
                                },
                                checked = loudnessGain.enabled && eqState.enabled,
                                title = stringResource(R.string.loudness_enhancer),
                                icon = painterResource(R.drawable.ic_volume_up_24dp),
                                enabled = eqState.isUsable,
                                color = playerColorScheme.primary,
                                textColor = playerColorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerColorScheme.surface,
                                    checkedThumbColor =playerColorScheme.primary,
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
                                fontSize = TextUnit.Unspecified,
                                textAlign = null
                            ) { cardContentPadding ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(cardContentPadding)
                                ) {
                                    val loudnessSliderState = rememberSliderState(
                                        loudnessGainValue,
                                        trackRange = loudnessGain.gainRange.start..loudnessGain.gainRange.endInclusive
                                    )
                                    LaunchedEffect(loudnessGainValue) {
                                        loudnessSliderState.value = loudnessGainValue
                                    }
                                    Slider(
                                        state = loudnessSliderState,
                                        onValueChange = {
                                            loudnessGainValue = it
                                        },
                                        onValueChangeFinished = {
                                            eqViewModel.setLoudnessGain(gain = loudnessGainValue)
                                        },
                                        enabled = eqState.isUsable,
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
                                        modifier = Modifier.weight(1f)
                                    )

                                    EQValueText(
                                        text = "%.1f dB".format(Locale.ROOT, loudnessGainValue),
                                        playerColorScheme = playerColorScheme
                                    )
                                }
                            }
                        }
                    }

                    if (eqState.proMode) {
                        item {
                            SwitchCard(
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
                                    eqViewModel.setCompressor(enabled = newValue)
                                },
                                checked = compressor.enabled && eqState.enabled,
                                title = stringResource(R.string.compressor_label),
                                icon = painterResource(R.drawable.ic_instant_mix_24dp),
                                enabled = eqState.isUsable,
                                color = playerColorScheme.primary,
                                textColor = playerColorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerColorScheme.surface,
                                    checkedThumbColor =playerColorScheme.primary,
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
                                        onValueChangeFinished = { eqViewModel.setCompressor(threshold = it) },
                                        unit = " dB",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_ratio),
                                        value = compressor.ratio,
                                        range = compressor.ratioRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(ratio = it) },
                                        format = "%.1f:1",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_attack_time),
                                        value = compressor.attackTimeMs,
                                        range = compressor.attackTimeRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(attackTimeMs = it) },
                                        unit = " ms",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_release_time),
                                        value = compressor.releaseTimeMs,
                                        range = compressor.releaseTimeRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(releaseTimeMs = it) },
                                        unit = " ms",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_knee_width),
                                        value = compressor.kneeWidth,
                                        range = compressor.kneeWidthRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(kneeWidth = it) },
                                        unit = " dB",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_noise_gate),
                                        value = compressor.noiseGateThreshold,
                                        range = compressor.noiseGateThresholdRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(noiseGateThreshold = it) },
                                        unit = " dB",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_pre_gain),
                                        value = compressor.preGain,
                                        range = compressor.preGainRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(preGain = it) },
                                        unit = " dB",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_post_gain),
                                        value = compressor.postGain,
                                        range = compressor.postGainRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(postGain = it) },
                                        unit = " dB",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    ResetButton(
                                        playerColorScheme = playerColorScheme,
                                        onClick = {
                                            eqViewModel.resetCompressor()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (eqState.proMode) {
                        item {
                            SwitchCard(
                                onCheckedChange = { newValue ->
                                    if (newValue) {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.ToggleOn
                                        )
                                    } else {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.ToggleOff
                                        )
                                    }

                                    eqViewModel.setLimiter(enabled = newValue)
                                },
                                checked = limiter.enabled && eqState.enabled,
                                title = stringResource(R.string.limiter_label),
                                icon = painterResource(R.drawable.ic_instant_mix_24dp),
                                enabled = eqState.isUsable,
                                color = playerColorScheme.primary,
                                textColor = playerColorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerColorScheme.surface,
                                    checkedThumbColor =playerColorScheme.primary,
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
                                        onValueChangeFinished = { eqViewModel.setLimiter(threshold = it) },
                                        unit = " dB",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_ratio),
                                        value = limiter.ratio,
                                        range = limiter.ratioRange,
                                        onValueChangeFinished = { eqViewModel.setLimiter(ratio = it) },
                                        format = "%.1f:1",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_attack_time),
                                        value = limiter.attackTimeMs,
                                        range = limiter.attackTimeRange,
                                        onValueChangeFinished = { eqViewModel.setLimiter(attackTimeMs = it) },
                                        unit = " ms",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_release_time),
                                        value = limiter.releaseTimeMs,
                                        range = limiter.releaseTimeRange,
                                        onValueChangeFinished = { eqViewModel.setLimiter(releaseTimeMs = it) },
                                        unit = " ms",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_post_gain),
                                        value = limiter.postGain,
                                        range = limiter.postGainRange,
                                        onValueChangeFinished = { eqViewModel.setLimiter(postGain = it) },
                                        unit = " dB",
                                        playerColorScheme = playerColorScheme,
                                        enabled = eqState.isUsable
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    ResetButton(
                                        playerColorScheme,
                                        onClick = {
                                            eqViewModel.resetLimiter()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    TitledCard(
                        title = stringResource(R.string.replay_gain),
                        icon = painterResource(R.drawable.ic_sound_sampler_24dp),
                        color = playerColorScheme.primary,
                        textColor = playerColorScheme.surface,
                        fontSize = TextUnit.Unspecified,
                        textAlign = null,
                        modifier = Modifier.fillMaxWidth()
                    ) { cardContentPadding ->
                        Column(
                            modifier = Modifier.padding(cardContentPadding)
                        ) {
                            ReplayGainModeSelector(playerColorScheme, replayGain) {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.SegmentFrequentTick
                                )
                                eqViewModel.setReplayGain(mode = it)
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
                                        onValueChangeFinished = {
                                            eqViewModel.setReplayGain(preamp = it)
                                        },
                                        playerColorScheme = playerColorScheme,
                                        format = "%+.1f",
                                        unit = " dB"
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.rg_without_tag),
                                        value = replayGain.preampWithoutGain,
                                        range = -15f..15f,
                                        onValueChangeFinished = {
                                            eqViewModel.setReplayGain(preampWithoutGain = it)
                                        },
                                        playerColorScheme = playerColorScheme,
                                        format = "%+.1f",
                                        unit = " dB"
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    ResetButton(
                                        playerColorScheme,
                                        onClick = {
                                            eqViewModel.setReplayGain(
                                                preamp = 0f,
                                                preampWithoutGain = 0f
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EQBandSlider(
    enabled: Boolean,
    band: EqBand,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme
) {
    var bandLevel by remember(band.value) {
        mutableFloatStateOf(band.value)
    }
    val bandSliderState = rememberSliderState(bandLevel, trackRange = band.valueRange)
    LaunchedEffect(band.value) {
        bandLevel = band.value
        bandSliderState.value = band.value
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = band.readableFrequency,
            style = MaterialTheme.typography.bodySmall,
            color = playerColorScheme.surface,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(48.dp)
        )

        Slider(
            state = bandSliderState,
            onValueChange = {
                bandLevel = it
                onValueChange(it)
            },
            onValueChangeFinished = { onValueChangeFinished(bandLevel) },
            enabled = enabled,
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
            modifier = Modifier.weight(1f)
        )

        EQValueText(
            playerColorScheme = playerColorScheme,
            text = "%+.1f dB".format(Locale.ROOT, bandLevel)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileSelectorDialog(
    profiles: List<EqProfile>,
    autoEqProfiles: List<AutoEqProfile>,
    autoEqSearchResults: List<AutoEqEntity>,
    autoEqSyncState: AutoEqSyncState,
    selectedProfile: EqProfile,
    onSelectEqProfile: (EqProfile) -> Unit,
    onSelectAutoEqProfile: (AutoEqProfile) -> Unit,
    onSelectRemoteAutoEqProfile: (AutoEqEntity) -> Unit,
    onSearchAutoEq: (String) -> Unit,
    onEditEqProfile: (EqProfile) -> Unit,
    onDeleteEqProfile: (EqProfile) -> Unit,
    onDeleteAutoEqProfile: (AutoEqProfile) -> Unit,
    onImportAutoEqProfile: () -> Unit,
    onSyncAutoEq: () -> Unit,
    playerColorScheme: PlayerColorScheme,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    var profilesMode by remember { mutableStateOf(ProfilesMode.EQ) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = playerColorScheme.surface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = playerColorScheme.primary
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(500.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.select_profile),
                color = playerColorScheme.primary,
                style = MaterialTheme.typography.headlineSmallEmphasized
            )

            Spacer(Modifier.height(16.dp))

            ButtonGroup(
                onSelected = { profilesMode = it },
                buttonItems = ProfilesMode.entries,
                buttonTextResolver = { stringResource(it.nameRes) },
                borderColor =  playerColorScheme.primary,
                buttonColors = ToggleButtonDefaults.colors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.surface,
                    disabledContentColor = playerColorScheme.surface,
                    checkedContainerColor = playerColorScheme.surface,
                    checkedContentColor = playerColorScheme.primary,
                ),
                buttonStateResolver = { it == profilesMode }
            )

            Spacer(Modifier.height(8.dp))

            when (profilesMode) {
                ProfilesMode.EQ -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        itemsIndexed(profiles) { index, profile ->
                            EqualizerProfileItem(
                                shapes = ListItemDefaults.segmentedShapes(index, profiles.size),
                                profile = profile,
                                isCurrentProfile = profile == selectedProfile,
                                onClick = { onSelectEqProfile(profile) },
                                onEditClick = { onEditEqProfile(profile) },
                                playerColorScheme = playerColorScheme,
                                onDeleteClick = { onDeleteEqProfile(profile) }
                            )
                        }
                    }
                }

                ProfilesMode.AutoEq -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        var searchQuery by remember { mutableStateOf("") }
                        val focusRequester = remember { FocusRequester() }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                onSearchAutoEq(it)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = playerColorScheme.primary,
                                focusedTextColor = playerColorScheme.primary,
                                focusedLabelColor = playerColorScheme.primary,
                                focusedPrefixColor = playerColorScheme.primary,
                                focusedSuffixColor = playerColorScheme.primary,
                                unfocusedBorderColor = playerColorScheme.primary,
                                unfocusedTextColor = playerColorScheme.primary,
                                unfocusedLabelColor = playerColorScheme.primary,
                                unfocusedPrefixColor = playerColorScheme.primary,
                                unfocusedSuffixColor = playerColorScheme.primary,
                            ),
                            placeholder = { Text(
                                stringResource(R.string.search_autoeq_placeholder),
                                color = playerColorScheme.primary) },
                            trailingIcon = {
                                Icon(
                                    painterResource(R.drawable.ic_search_24dp),
                                    tint = playerColorScheme.primary,
                                    contentDescription = null
                                ) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )

                        if (autoEqProfiles.isEmpty() && autoEqSearchResults.isEmpty() && searchQuery.isEmpty()) {
                            when (autoEqSyncState) {
                                is AutoEqSyncState.Syncing -> {
                                    Box(Modifier.fillMaxSize()) {
                                        if (autoEqSyncState.isIndeterminate) {
                                            CircularWavyProgressIndicator(Modifier.align(Alignment.Center))
                                        } else {
                                            CircularWavyProgressIndicator(
                                                progress = { autoEqSyncState.fraction },
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    EmptyView(
                                        icon = painterResource(R.drawable.ic_equalizer_24dp),
                                        title = stringResource(R.string.no_autoeq_profiles),
                                        subtitle = when (autoEqSyncState) {
                                            is AutoEqSyncState.Success -> {
                                                stringResource(
                                                    R.string.import_or_type_to_search_autoeq_profiles,
                                                    autoEqSyncState.count
                                                )
                                            }

                                            else -> stringResource(R.string.import_or_sync_autoeq_database)
                                        },
                                        button = {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(onClick = onImportAutoEqProfile,
                                                    colors = ButtonColors(
                                                        containerColor = playerColorScheme.primary,
                                                        contentColor = playerColorScheme.surface,
                                                        disabledContainerColor = playerColorScheme.primary,
                                                        disabledContentColor = playerColorScheme.surface,
                                                    )
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_file_open_24dp),
                                                        tint = playerColorScheme.surface,
                                                        contentDescription = null
                                                    )
                                                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                                    Text(
                                                        text = stringResource(R.string.import_autoeq_profile),
                                                        color = playerColorScheme.surface)
                                                }
                                                when (autoEqSyncState) {
                                                    is AutoEqSyncState.Success -> {
                                                        TextButton(onClick = { focusRequester.requestFocus() }) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.ic_search_24dp),
                                                                tint = playerColorScheme.surface,
                                                                contentDescription = null
                                                            )
                                                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                                            Text(
                                                                text = stringResource(R.string.autoeq_search_device_name),
                                                                color = playerColorScheme.surface)
                                                        }
                                                    }

                                                    else -> {
                                                        TextButton(onClick = onSyncAutoEq) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.ic_restart_alt_24dp),
                                                                tint = playerColorScheme.surface,
                                                                contentDescription = null
                                                            )
                                                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                                            Text(
                                                                text = stringResource(R.string.sync_autoeq_database),
                                                                color = playerColorScheme.surface)
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        colors = EmptyViewColors(
                                            iconColor = playerColorScheme.surface,
                                            iconContainerColor = playerColorScheme.primary,
                                            titleColor = playerColorScheme.primary,
                                            textColor = playerColorScheme.primary
                                        ),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                                modifier = Modifier.padding(top = 12.dp)
                            ) {
                                if (autoEqSearchResults.isNotEmpty()) {
                                    itemsIndexed(autoEqSearchResults) { index, entity ->
                                        RemoteAutoEqProfileItem(
                                            shapes = ListItemDefaults.segmentedShapes(index, autoEqSearchResults.size),
                                            entity = entity,
                                            playerColorScheme = playerColorScheme,
                                            onClick = { onSelectRemoteAutoEqProfile(entity) }
                                        )
                                    }
                                } else {
                                    itemsIndexed(autoEqProfiles) { index, profile ->
                                        AutoEqProfileItem(
                                            shapes = ListItemDefaults.segmentedShapes(index, autoEqProfiles.size),
                                            profile = profile,
                                            onClick = { onSelectAutoEqProfile(profile) },
                                            playerColorScheme = playerColorScheme,
                                            onDeleteClick = { onDeleteAutoEqProfile(profile) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSaverDialog(
    playerColorScheme: PlayerColorScheme,
    specificDevices: List<KnownAudioDevice>,
    connectedDeviceKey: String?,
    onConfirm: (profileName: String, allowReplace: Boolean, associatedDevices: Set<AudioDeviceType>, associatedDeviceKeys: Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var allowReplace by remember { mutableStateOf(true) }
    val associatedDevices = remember { mutableStateSetOf<AudioDeviceType>() }
    val associatedDeviceKeys = remember { mutableStateSetOf<String>() }

    InputDialog(
        icon = painterResource(R.drawable.ic_save_24dp),
        title = stringResource(R.string.save_profile_label),
        message = stringResource(R.string.please_enter_a_name_for_this_profile),
        inputHint = stringResource(R.string.profile_name),
        inputMaxLength = PRESET_NAME_MAX_LENGTH,
        playerColorScheme = playerColorScheme,
        additionalContent = {
            DialogCheckBox(
                text = stringResource(R.string.replace_profile_with_same_name),
                isChecked = allowReplace,
                playerColorScheme = playerColorScheme,
                onValueChange = { allowReplace = it }
            )

            Spacer(Modifier.height(4.dp))

            ProfileAssociationView(
                playerColorScheme = playerColorScheme,
                specificDevices = specificDevices,
                connectedDeviceKey = connectedDeviceKey,
                isSpecificDeviceChecked = { associatedDeviceKeys.contains(it) },
                onSpecificDeviceStateChange = { key, isChecked ->
                    if (isChecked) associatedDeviceKeys.add(key)
                    else associatedDeviceKeys.remove(key)
                },
                isChecked = { associatedDevices.contains(it) },
                onDeviceStateChange = { device, isChecked ->
                    if (isChecked)
                        associatedDevices.add(device)
                    else associatedDevices.remove(device)
                }
            )
        },
        confirmButton = stringResource(R.string.action_save),
        onConfirm = { profileName ->
            onConfirm(profileName, allowReplace, associatedDevices, associatedDeviceKeys)
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun ProfileEditorDialog(
    playerColorScheme: PlayerColorScheme,
    profile: EqProfile,
    specificDevices: List<KnownAudioDevice>,
    connectedDeviceKey: String?,
    onConfirm: (String, Set<AudioDeviceType>, Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val mutableAssociations = remember { mutableStateSetOf(*profile.associations.toTypedArray()) }
    val mutableDeviceKeys = remember { mutableStateSetOf(*profile.associatedDeviceKeys.toTypedArray()) }

    InputDialog(
        icon = painterResource(R.drawable.ic_edit_24dp),
        title = stringResource(R.string.edit_profile_label),
        message = stringResource(R.string.please_enter_a_name_for_this_profile),
        inputHint = stringResource(R.string.profile_name),
        inputPrefill = profile.name,
        inputMaxLength = PRESET_NAME_MAX_LENGTH,
        playerColorScheme = playerColorScheme,
        additionalContent = {
            ProfileAssociationView(
                specificDevices = specificDevices,
                connectedDeviceKey = connectedDeviceKey,
                isSpecificDeviceChecked = { mutableDeviceKeys.contains(it) },
                onSpecificDeviceStateChange = { key, isChecked ->
                    if (isChecked) mutableDeviceKeys.add(key)
                    else mutableDeviceKeys.remove(key)
                },
                isChecked = { mutableAssociations.contains(it) },
                playerColorScheme = playerColorScheme,
                onDeviceStateChange = { device, isChecked ->
                    if (isChecked)
                        mutableAssociations.add(device)
                    else mutableAssociations.remove(device)
                }
            )
        },
        confirmButton = stringResource(R.string.action_save),
        onConfirm = { input -> onConfirm(input, mutableAssociations, mutableDeviceKeys) },
        onDismiss = onDismiss
    )
}

@Composable
private fun ProfileCheckDialog(
    playerColorScheme: PlayerColorScheme,
    icon: Painter,
    title: String,
    message: String,
    confirmButton: String,
    profiles: List<EqProfile>,
    onDismiss: () -> Unit,
    onConfirm: (List<EqProfile>) -> Unit
) {
    val selectedProfiles = remember {
        mutableStateListOf<EqProfile>()
            .apply { addAll(profiles.filterNot { it.isCustom }) }
    }

    AlertDialog(
        containerColor = playerColorScheme.surface,
        icon = {
            Icon(
                painter = icon,
                tint = playerColorScheme.primary,
                contentDescription = null
            )
        },
        title = {
            Text(
                text = title,
                color = playerColorScheme.primary
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = message,
                    color = playerColorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )

                LazyColumn {
                    items(profiles) { profile ->
                        if (profile.isCustom.not()) {
                            val isChecked = selectedProfiles.contains(profile)
                            DialogListItemWithCheckBox(
                                title = profile.name,
                                onClick = {
                                    if (isChecked) {
                                        selectedProfiles.remove(profile)
                                    } else {
                                        selectedProfiles.add(profile)
                                    }
                                },
                                textColor = playerColorScheme.primary,
                                colors = CheckboxColors(
                                    checkedCheckmarkColor = playerColorScheme.surface,
                                    uncheckedCheckmarkColor = Color.Transparent,
                                    disabledCheckmarkColor = playerColorScheme.surface.copy(0.5f),
                                    checkedBoxColor = playerColorScheme.primary,
                                    uncheckedBoxColor = Color.Transparent,
                                    disabledCheckedBoxColor = playerColorScheme.surface.copy(0.5f),
                                    disabledUncheckedBoxColor = Color.Transparent,
                                    disabledIndeterminateBoxColor = playerColorScheme.primary,
                                    checkedBorderColor = playerColorScheme.primary,
                                    uncheckedBorderColor = playerColorScheme.primary,
                                    disabledBorderColor = playerColorScheme.primary,
                                    disabledUncheckedBorderColor = playerColorScheme.primary,
                                    disabledIndeterminateBorderColor = playerColorScheme.primary,
                                ),
                                isSelected = isChecked,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedProfiles) },
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary.copy(0.5f),
                    disabledContentColor = playerColorScheme.surface.copy(0.5f),
                ),
                enabled = selectedProfiles.isNotEmpty()
            ) {
                Text(confirmButton, color = playerColorScheme.surface)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = playerColorScheme.primary
                )
            }
        },
        onDismissRequest = onDismiss
    )
}

@Composable
private fun ProfileAssociationView(
    specificDevices: List<KnownAudioDevice>,
    connectedDeviceKey: String?,
    isSpecificDeviceChecked: (String) -> Boolean,
    onSpecificDeviceStateChange: (String, Boolean) -> Unit,
    isChecked: (AudioDeviceType) -> Boolean,
    onDeviceStateChange: (AudioDeviceType, Boolean) -> Unit,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = playerColorScheme.primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        if (specificDevices.isNotEmpty()) {
            Text(
                text = stringResource(R.string.specific_devices_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = playerColorScheme.surface,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(top = 12.dp)
            )

            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp)
            )

            specificDevices.forEach { knownDevice ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = isSpecificDeviceChecked(knownDevice.key),
                            onValueChange = { checked ->
                                onSpecificDeviceStateChange(knownDevice.key, checked)
                            },
                            role = Role.Checkbox
                        )
                        .padding(12.dp)
                ) {
                    Icon(
                        painter = painterResource(knownDevice.type.iconRes),
                        contentDescription = null,
                        tint = playerColorScheme.surface,
                        modifier = Modifier.size(20.dp)
                    )

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = knownDevice.name,
                            color = playerColorScheme.surface,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (knownDevice.key == connectedDeviceKey) {
                            Text(
                                text = stringResource(R.string.connected_device_badge),
                                color = playerColorScheme.surface.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }

                    Checkbox(
                        checked = isSpecificDeviceChecked(knownDevice.key),
                        colors = CheckboxDefaults.colors(
                            checkedColor = playerColorScheme.surface,
                            uncheckedColor = playerColorScheme.surface,
                            checkmarkColor = playerColorScheme.primary,
                        ),
                        onCheckedChange = null
                    )
                }
            }

            HorizontalDivider()
        }

        Text(
            text = stringResource(R.string.use_with_devices_title),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = playerColorScheme.surface,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .padding(top = 12.dp)
        )

        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp)
        )

        AudioDeviceType.entries
            .filterNot { it == AudioDeviceType.Unknown }
            .forEach { device ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = isChecked(device),
                            onValueChange = { isChecked ->
                                onDeviceStateChange(device, isChecked)
                            },
                            role = Role.Checkbox
                        )
                        .padding(12.dp)
                ) {
                    Icon(
                        painter = painterResource(device.iconRes),
                        contentDescription = null,
                        tint = playerColorScheme.surface,
                        modifier = Modifier.size(20.dp)
                    )

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(device.nameRes),
                            color = playerColorScheme.surface,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1
                        )
                    }

                    Checkbox(
                        checked = isChecked(device),
                        colors = CheckboxDefaults.colors(
                            checkedColor = playerColorScheme.surface,
                            uncheckedColor = playerColorScheme.surface,
                            checkmarkColor = playerColorScheme.primary,
                        ),
                        onCheckedChange = null
                    )
                }
            }
    }
}

@Composable
private fun EqualizerProfileItem(
    profile: EqProfile,
    shapes: ListItemShapes,
    isCurrentProfile: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme
) {
    val resolvedShapes = shapes.copy(
        shape = shapes.shape,
        selectedShape = shapes.shape,
        pressedShape = shapes.shape,
        focusedShape = shapes.shape,
        hoveredShape = shapes.shape,
        draggedShape = shapes.shape
    )
    SegmentedListItem(
        onClick = onClick,
        selected = isCurrentProfile,
        shapes = resolvedShapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = playerColorScheme.primary,
            selectedContainerColor = playerColorScheme.primary
        ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = playerColorScheme.surface,
                contentDescription = null
            )
        },
        trailingContent = {
            if (!profile.isCustom) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_24dp),
                            tint = playerColorScheme.surface,
                            contentDescription = "Edit profile ${profile.getName(LocalContext.current)}"
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_24dp),
                            tint = playerColorScheme.surface,
                            contentDescription = "Delete profile ${profile.getName(LocalContext.current)}"
                        )
                    }
                }
            }
        },
        supportingContent = {
            Text(
                text = profile.getDescription(LocalContext.current),
                style = MaterialTheme.typography.bodySmall,
                color = playerColorScheme.surface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
    ) {
        Text(
            text = profile.getName(LocalContext.current),
            color = playerColorScheme.surface,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AutoEqProfileItem(
    profile: AutoEqProfile,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier,
) {
    val resolvedShapes = shapes.copy(
        shape = shapes.shape,
        selectedShape = shapes.shape,
        pressedShape = shapes.shape,
        focusedShape = shapes.shape,
        hoveredShape = shapes.shape,
        draggedShape = shapes.shape
    )
    SegmentedListItem(
        onClick = onClick,
        shapes = resolvedShapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = playerColorScheme.primary,
            contentColor = playerColorScheme.surface,
            selectedContainerColor = playerColorScheme.primary
        ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = playerColorScheme.surface,
                contentDescription = null
            )
        },
        trailingContent = {
            IconButton(onClick = onDeleteClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete_24dp),
                    tint = playerColorScheme.surface,
                    contentDescription = "Delete profile ${profile.name}"
                )
            }
        },
        modifier = modifier
    ) {
        Text(
            text = profile.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RemoteAutoEqProfileItem(
    entity: AutoEqEntity,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier,
) {
    val resolvedShapes = shapes.copy(
        shape = shapes.shape,
        selectedShape = shapes.shape,
        pressedShape = shapes.shape,
        focusedShape = shapes.shape,
        hoveredShape = shapes.shape,
        draggedShape = shapes.shape
    )
    SegmentedListItem(
        onClick = onClick,
        shapes = resolvedShapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = playerColorScheme.primary,
            selectedContainerColor = playerColorScheme.primary
        ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = playerColorScheme.surface,
                contentDescription = null
            )
        },
        supportingContent = {
            Text(
                text = "${entity.source} • ${entity.rig} • ${entity.form}",
                style = MaterialTheme.typography.bodySmall,
                color = playerColorScheme.surface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
    ) {
        Text(
            text = entity.label,
            style = MaterialTheme.typography.bodyLarge,
            color = playerColorScheme.surface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EngineSelectorDialog(
    playerColorScheme: PlayerColorScheme,
    currentEngine: EqEngineMode,
    onConfirm: (EqEngineMode) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(currentEngine) }

    AlertDialog(
        containerColor = playerColorScheme.surface,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = playerColorScheme.primary,
                contentDescription = null
            )
        },
        title = { Text(
            text = stringResource(R.string.set_eq_engine_title),
            color = playerColorScheme.primary) },
        text = {
            LazyColumn {
                items(EqEngineMode.entries) { mode ->
                    DialogListItemWithRadio(
                        color = playerColorScheme.primary,
                        onClick = { selectedMode = mode },
                        isSelected = mode == selectedMode,
                        title = stringResource(mode.titleRes),
                        subtitle = stringResource(mode.descriptionRes),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    )
                }

                item {
                    Spacer(Modifier.height(16.dp))
                }

                item {
                    TipView(
                        text = stringResource(R.string.set_eq_engine_reset_warning),
                        containerColor = playerColorScheme.primary,
                        contentColor = playerColorScheme.surface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMode) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface
                )
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = playerColorScheme.primary
                )
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        onDismissRequest = onDismiss
    )
}

@Composable
private fun ReplayGainModeSelector(
    playerColorScheme: PlayerColorScheme,
    replayGain: ReplayGainState,
    onModeSelected: (ReplayGainMode) -> Unit
) {
    ButtonGroup(
        onSelected = onModeSelected,
        buttonItems = replayGain.availableModes.toList(),
        borderColor =  playerColorScheme.surface,
        buttonColors = ToggleButtonDefaults.colors(
            containerColor = playerColorScheme.surface,
            contentColor = playerColorScheme.primary,
            disabledContainerColor = playerColorScheme.primary,
            disabledContentColor = playerColorScheme.primary,
            checkedContainerColor = playerColorScheme.primary,
            checkedContentColor = playerColorScheme.surface,
        ),
        buttonStateResolver = { mode -> mode == replayGain.mode },
        buttonIconResolver = { mode, isChecked ->
            if (isChecked) when (mode) {
                ReplayGainMode.Album -> painterResource(R.drawable.ic_album_24dp)
                ReplayGainMode.Track -> painterResource(R.drawable.ic_music_note_24dp)
                else -> null
            } else {
                null
            }
        },
        buttonTextResolver = { mode ->
            when (mode) {
                ReplayGainMode.Album -> stringResource(R.string.album)
                ReplayGainMode.Track -> stringResource(R.string.track)
                else -> stringResource(R.string.label_none)
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ParameterSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChangeFinished: (Float) -> Unit,
    format: String = "%.1f",
    unit: String = "",
    playerColorScheme: PlayerColorScheme,
    enabled: Boolean = true
) {
    var paramLevel by remember(value) {
        mutableFloatStateOf(value)
    }
    val paramSliderState = rememberSliderState(paramLevel, trackRange = range)
    LaunchedEffect(value) {
        paramLevel = value
        paramSliderState.value = value
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = playerColorScheme.surface,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Slider(
                state = paramSliderState,
                onValueChange = { paramLevel = it },
                onValueChangeFinished = { onValueChangeFinished(paramLevel) },
                enabled = enabled,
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
                modifier = Modifier.weight(1f)
            )

            EQValueText(
                text = (format + unit).format(Locale.ROOT, paramLevel),
                playerColorScheme = playerColorScheme
            )
        }
    }
}

@Composable
private fun EQValueText(
    text: String,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = playerColorScheme.surface,
        maxLines = 1,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier.width(56.dp)
    )
}

@Composable
private fun ResetButton(
    playerColorScheme: PlayerColorScheme,
    onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_restart_alt_24dp),
            tint = playerColorScheme.surface,
            contentDescription = null
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(
            stringResource(R.string.reset_action),
            color = playerColorScheme.surface
        )
    }
}

@Composable
private fun SyncProgressIndicator(
    autoEqSyncState: AutoEqSyncState,
    modifier: Modifier = Modifier
) {
    if (autoEqSyncState is AutoEqSyncState.Syncing) {
        if (autoEqSyncState.isIndeterminate) {
            CircularProgressIndicator(
                strokeWidth = 3.dp,
                modifier = modifier.size(24.dp)
            )
        } else {
            CircularProgressIndicator(
                progress = { autoEqSyncState.fraction },
                strokeWidth = 3.dp,
                modifier = modifier.size(24.dp)
            )
        }
    }
}