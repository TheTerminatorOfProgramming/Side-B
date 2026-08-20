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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ttop.audiodeck.core.model.LibraryMargin
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import com.ttop.audiodeck.core.model.equalizer.EqBand
import com.ttop.audiodeck.core.model.equalizer.EqEngineMode
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.ReplayGainState
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqProfile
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
import com.ttop.audiodeck.ui.component.compose.EqualizerWaveform
import com.ttop.audiodeck.ui.component.compose.InputDialog
import com.ttop.audiodeck.ui.component.compose.MaterialSwitch
import com.ttop.audiodeck.ui.component.compose.ShapedText
import com.ttop.audiodeck.ui.component.compose.SwitchCard
import com.ttop.audiodeck.ui.component.compose.TipView
import com.ttop.audiodeck.ui.component.compose.TitledCard
import com.ttop.audiodeck.ui.component.compose.menu.MenuItem
import com.ttop.audiodeck.ui.component.compose.menu.TopAppBarMenu
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import java.util.Locale
private const val PRESET_NAME_MAX_LENGTH = 48

private enum class ProfilesMode(@StringRes val nameRes: Int) {
    EQ(R.string.eq_profiles_title),
    AutoEq(R.string.autoeq_profiles_title)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EqualizerScreen(
    libraryViewModel: LibraryViewModel,
    eqViewModel: EqualizerViewModel,
    playerViewModel: PlayerViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val hapticFeedback = LocalHapticFeedback.current

    val hasSystemEqualizer = remember { eqViewModel.hasSystemEqualizer(context) }

    val importProfileLauncher = rememberLauncherForActivityResult(OpenDocument()) { data: Uri? ->
        eqViewModel.requestImport(data)
    }

    val importAutoEqProfileLauncher = rememberLauncherForActivityResult(OpenDocument()) { data: Uri? ->
        eqViewModel.requestAutoEqImport(context, data)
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
                context.showToast(R.string.select_a_file_containing_booming_eq_profiles)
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

    val miniPlayerMargin by libraryViewModel.getMiniPlayerMargin().observeAsState(LibraryMargin(0))

    var expandedMenu by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val eqState by eqViewModel.eqState.collectAsState()
    val eqCurrentProfile by eqViewModel.currentProfile.collectAsState()
    val eqProfiles by eqViewModel.eqProfiles.collectAsState(emptyList())
    val eqBandCapabilities by eqViewModel.eqBandCapabilities.collectAsState()
    val eqBands by eqViewModel.eqBands.collectAsState(emptyList())
    val autoEqProfiles by eqViewModel.autoEqProfiles.collectAsState()

    val virtualizer by eqViewModel.virtualizerState.collectAsState()
    val bassBoost by eqViewModel.bassBoostState.collectAsState()
    val loudnessGain by eqViewModel.loudnessGainState.collectAsState()
    val compressor by eqViewModel.compressorState.collectAsState()
    val limiter by eqViewModel.limiterState.collectAsState()
    val replayGain by eqViewModel.replayGainState.collectAsState()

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

    var showImportDialog by remember { mutableStateOf(false) }
    var profilesToImport by remember { mutableStateOf<List<EqProfile>>(emptyList()) }
    val importRequestEvent by eqViewModel.importRequestEvent.collectAsState(null)
    LaunchedEffect(importRequestEvent) {
        importRequestEvent?.let {
            if (it.success) {
                profilesToImport = it.profiles
                showImportDialog = true
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    val importResultEvent by eqViewModel.importResultEvent.collectAsState(null)
    LaunchedEffect(importResultEvent) {
        importResultEvent?.let {
            if (it.success && it.imported > 0) {
                context.showToast(context.getString(R.string.imported_x_profiles, it.imported))
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    if (showImportDialog && profilesToImport.isNotEmpty()) {
        ProfileCheckDialog(
            playerViewModel = playerViewModel,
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

    var importAutoEqProfileState by remember { mutableStateOf<Pair<AutoEqProfile, Boolean>?>(null) }
    val importAutoEqRequestEvent by eqViewModel.autoEqImportRequestEvent.collectAsState(null)
    LaunchedEffect(importAutoEqRequestEvent) {
        importAutoEqRequestEvent?.let {
            if (it.success && it.profile != null) {
                importAutoEqProfileState = Pair(it.profile, true)
            } else {
                context.showToast(it.messageRes)
            }
        }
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
                playerViewModel = playerViewModel,
                onConfirm = { name, isChecked ->
                    eqViewModel.importAutoEqProfile(profile, name, isChecked)
                },
                onDismiss = { importAutoEqProfileState = null }
            )
        }
    }

    val autoEqImportResultEvent by eqViewModel.autoEqImportResultEvent.collectAsState(null)
    LaunchedEffect(autoEqImportResultEvent) {
        autoEqImportResultEvent?.let {
            context.showToast(it.messageRes)
            if (it.canDismiss) {
                importAutoEqProfileState = null
            }
        }
    }

    var showExportDialog by remember { mutableStateOf(false) }
    val exportRequestEvent by eqViewModel.exportRequestEvent.collectAsState(null)
    LaunchedEffect(exportRequestEvent) {
        exportRequestEvent?.let {
            if (it.success && it.profileExportData != null) {
                exportableContent = it.profileExportData.second
                try {
                    exportProfileLauncher.launch(it.profileExportData.first)
                    context.showToast(R.string.select_a_file_to_save_the_exported_profiles)
                } catch (_: ActivityNotFoundException) {
                    exportableContent = null
                    context.showToast("File picker not found")
                }
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    val exportResultEvent by eqViewModel.exportResultEvent.collectAsState(null)
    LaunchedEffect(exportResultEvent) {
        exportResultEvent?.let {
            if (it.success && it.data != null && it.mimeType != null) {
                if (it.isShareRequest) {
                    shareConfiguration(it.data, it.mimeType)
                } else {
                    shareProfileState = Pair(it.data, it.mimeType)
                }
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    if (showExportDialog && eqProfiles.isNotEmpty()) {
        ProfileCheckDialog(
            playerViewModel = playerViewModel,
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
            playerViewModel = playerViewModel,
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

    val saveResultEvent by eqViewModel.saveResultEvent.collectAsState(null)
    LaunchedEffect(saveResultEvent) {
        saveResultEvent?.let {
            context.showToast(it.messageRes)
            if (it.canDismiss) {
                showProfileSaverDialog = false
            }
        }
    }

    if (showProfileSaverDialog) {
        ProfileSaverDialog(
            onConfirm = { profileName: String, allowReplace: Boolean, associatedDevices: Set<AudioDeviceType> ->
                eqViewModel.saveProfile(profileName, allowReplace, associatedDevices)
            },
            playerViewModel = playerViewModel,
            onDismiss = { showProfileSaverDialog = false }
        )
    }

    val renameResultEvent by eqViewModel.renameResultEvent.collectAsState(null)
    LaunchedEffect(renameResultEvent) {
        renameResultEvent?.let {
            context.showToast(it.messageRes)
            if (it.canDismiss) {
                editProfileState = null
            }
        }
    }

    editProfileState?.let { (targetProfile, showDialog) ->
        if (showDialog) {
            ProfileEditorDialog(
                profile = targetProfile,
                onConfirm = { newName, newAssociations ->
                    eqViewModel.editProfile(targetProfile, newName, newAssociations)
                },
                playerViewModel = playerViewModel,
                onDismiss = { editProfileState = null }
            )
        }
    }

    val deleteResultEvent by eqViewModel.deleteResultEvent.collectAsState(null)
    LaunchedEffect(deleteResultEvent) {
        deleteResultEvent?.let {
            if (it.success && deleteProfileState != null) {
                if (it.autoEqProfile) {
                    context.showToast(
                        context.getString(R.string.autoeq_profile_x_deleted, it.profileName)
                    )
                } else {
                    context.showToast(
                        context.getString(R.string.profile_x_deleted, it.profileName)
                    )
                }
            }
            if (it.canDismiss) {
                deleteProfileState = null
            }
        }
    }

    deleteProfileState?.let { (targetProfile, showDialog) ->
        if (showDialog) {
            ConfirmDialog(
                icon = painterResource(R.drawable.ic_delete_24dp),
                title = stringResource(R.string.delete_profile_label),
                message = stringResource(R.string.delete_profile_x, targetProfile.name),
                confirmButton = stringResource(R.string.action_delete),
                dismissButton = stringResource(R.string.no),
                onConfirm = { eqViewModel.deleteProfile(context, targetProfile) },
                playerViewModel = playerViewModel,
                onDismiss = { deleteProfileState = null }
            )
        }
    }

    var changeBandCountState by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    val changeBandCountEvent by eqViewModel.changeBandCountEvent.collectAsState(null)
    LaunchedEffect(changeBandCountEvent) {
        changeBandCountEvent?.let { (success, _) ->
            if (success) {
                context.showToast(R.string.band_configuration_changed_successfully)
            } else {
                context.showToast(R.string.band_configuration_could_not_be_changed)
            }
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
                playerViewModel = playerViewModel,
                onDismiss = { changeBandCountState = null }
            )
        }
    }

    if (showProfileSelectorDialog) {
        ProfileSelectorDialog(
            profiles = eqProfiles,
            autoEqProfiles = autoEqProfiles,
            selectedProfile = eqCurrentProfile,
            onSelectEqProfile = { profile ->
                eqViewModel.setEqualizerProfile(profile)
                showProfileSelectorDialog = false
            },
            onSelectAutoEqProfile = { profile ->
                eqViewModel.setAutoEqProfile(profile)
                showProfileSelectorDialog = false
            },
            onEditEqProfile = { profile -> editProfileState = Pair(profile, true) },
            onDeleteEqProfile = { profile -> deleteProfileState = Pair(profile, true) },
            onDeleteAutoEqProfile = { eqViewModel.deleteAutoEqProfile(it) },
            onImportAutoEqProfile = { importProfiles(autoEq = true) },
            playerViewModel = playerViewModel,
            onDismiss = { showProfileSelectorDialog = false }
        )
    }

    if (showSetEngineDialog) {
        EngineSelectorDialog(
            playerViewModel = playerViewModel,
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
            playerViewModel = playerViewModel,
            onDismiss = { showResetEqDialog = false }
        )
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
                        text = stringResource(R.string.set_eq_engine_title),
                        icon = painterResource(R.drawable.ic_equalizer_24dp),
                        onClick = { showSetEngineDialog = true },
                        enabled = !eqState.isDisabledByReason,
                        visible = true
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
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        miniPlayerMargin = miniPlayerMargin.totalMargin,
        playerViewModel = playerViewModel,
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
                .background(playerViewModel.colorScheme.surface)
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
                            checkedIconColor = Color(playerViewModel.colorScheme.primaryColor),
                            checkedThumbColor =playerViewModel.colorScheme.surface,
                            checkedTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                            uncheckedIconColor = Color(playerViewModel.colorScheme.primaryColor),
                            uncheckedThumbColor = playerViewModel.colorScheme.surface,
                            uncheckedTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                            disabledCheckedIconColor = Color(playerViewModel.colorScheme.primaryColor),
                            disabledCheckedThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                            disabledCheckedTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                            disabledUncheckedIconColor = Color(playerViewModel.colorScheme.primaryColor),
                            disabledUncheckedThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                            disabledUncheckedTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                            checkedBorderColor = Color.Transparent,
                            uncheckedBorderColor = Color.Transparent,
                            disabledCheckedBorderColor = Color.Transparent,
                            disabledUncheckedBorderColor = Color.Transparent
                        ),
                        playerViewModel = playerViewModel,
                        onClick = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.Confirm
                            )
                            eqViewModel.setEqualizerState(isEnabled = eqState.enabled.not())
                        }
                    )
                }

                if (eqState.supported) {
                    item {
                        TitledCard(
                            title = stringResource(R.string.eq_profile_title),
                            icon = painterResource(R.drawable.ic_equalizer_24dp),
                            color = Color(playerViewModel.colorScheme.primaryColor),
                            fontSize = TextUnit.Unspecified,
                            textAlign = null,
                            textColor = playerViewModel.colorScheme.surface,
                        ) { cardContentPadding ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(cardContentPadding)
                            ) {
                                val containerColor = if (eqState.isUsable) {
                                    playerViewModel.colorScheme.surface
                                } else {
                                    playerViewModel.colorScheme.surface.copy(alpha = 0.7f)
                                }
                                val contentColor = Color(playerViewModel.colorScheme.primaryColor)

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
                                        tint = contentColor,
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
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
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
                            playerViewModel.colorScheme.surface
                        }else {
                            playerViewModel.colorScheme.surface.copy(0.5f)
                        }

                        val contentColor = if(eqState.isUsable) {
                            Color(playerViewModel.colorScheme.primaryColor)
                        }else {
                            Color(playerViewModel.colorScheme.primaryColor).copy(0.5f)
                        }

                        TitledCard(
                            title = stringResource(R.string.graphic_eq_label),
                            icon = painterResource(R.drawable.ic_graphic_eq_24dp),
                            fontSize = TextUnit.Unspecified,
                            textAlign = null,
                            textColor = playerViewModel.colorScheme.surface,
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
                            color = Color(playerViewModel.colorScheme.primaryColor)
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
                                        borderColor =  playerViewModel.colorScheme.surface,
                                        buttonColors = ToggleButtonDefaults.toggleButtonColors(
                                            containerColor = playerViewModel.colorScheme.surface,
                                            contentColor = Color(playerViewModel.colorScheme.primaryColor),
                                            disabledContainerColor = Color(playerViewModel.colorScheme.primaryColor),
                                            disabledContentColor = Color(playerViewModel.colorScheme.primaryColor),
                                            checkedContainerColor = Color(playerViewModel.colorScheme.primaryColor),
                                            checkedContentColor = playerViewModel.colorScheme.surface,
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
                                        color = playerViewModel.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp)
                                            .padding(vertical = 8.dp)
                                    )
                                    eqBands.forEachIndexed { index, band ->
                                        EQBandSlider(
                                            enabled = eqState.isUsable,
                                            band = band,
                                            playerViewModel = playerViewModel,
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
                                onCheckedChange = {
                                    hapticFeedback.performHapticFeedback(
                                        HapticFeedbackType.Confirm
                                    )
                                    eqViewModel.setVirtualizer(enabled = it)
                                },
                                checked = virtualizer.enabled && eqState.enabled,
                                title = stringResource(R.string.virtualizer_label),
                                icon = painterResource(R.drawable.ic_headphones_24dp),
                                color = Color(playerViewModel.colorScheme.primaryColor),
                                enabled = eqState.isUsable,
                                textColor = playerViewModel.colorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerViewModel.colorScheme.surface,
                                    checkedThumbColor =Color(playerViewModel.colorScheme.primaryColor),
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
                                fontSize = TextUnit.Unspecified,
                                textAlign = null
                            ) { cardContentPadding ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(cardContentPadding)
                                ) {
                                    Slider(
                                        steps = 10,
                                        value = virtualizerStrength,
                                        onValueChange = { virtualizerStrength = it },
                                        onValueChangeFinished = {
                                            eqViewModel.setVirtualizer(strength = virtualizerStrength)
                                        },
                                        valueRange = virtualizer.strengthRange,
                                        enabled = eqState.isUsable,
                                        colors = SliderDefaults.colors(
                                            thumbColor = playerViewModel.colorScheme.surface,
                                            activeTrackColor = playerViewModel.colorScheme.surface,
                                            activeTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                            inactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                                            inactiveTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                            disabledThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                            disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                            disabledActiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                                            disabledInactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                                            disabledInactiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f)),
                                        modifier = Modifier.weight(1f)
                                    )

                                    EQValueText(
                                        playerViewModel = playerViewModel,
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
                                onCheckedChange = {
                                    hapticFeedback.performHapticFeedback(
                                        HapticFeedbackType.Confirm
                                    )
                                    eqViewModel.setBassBoost(enabled = it)
                                },
                                checked = bassBoost.enabled && eqState.enabled,
                                title = stringResource(R.string.bassboost_label),
                                icon = painterResource(R.drawable.ic_headphones_24dp),
                                enabled = eqState.isUsable,
                                color = Color(playerViewModel.colorScheme.primaryColor),
                                textColor = playerViewModel.colorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerViewModel.colorScheme.surface,
                                    checkedThumbColor =Color(playerViewModel.colorScheme.primaryColor),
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
                                fontSize = TextUnit.Unspecified,
                                textAlign = null
                            ) { cardContentPadding ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(cardContentPadding)
                                ) {
                                    Slider(
                                        steps = 10,
                                        value = bassBoostStrength,
                                        onValueChange = { bassBoostStrength = it },
                                        onValueChangeFinished = {
                                            eqViewModel.setBassBoost(strength = bassBoostStrength)
                                        },
                                        valueRange = bassBoost.strengthRange,
                                        enabled = eqState.isUsable,
                                        colors = SliderDefaults.colors(
                                            thumbColor = playerViewModel.colorScheme.surface,
                                            activeTrackColor = playerViewModel.colorScheme.surface,
                                            activeTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                            inactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                                            inactiveTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                            disabledThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                            disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                            disabledActiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                                            disabledInactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                                            disabledInactiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f)),
                                        modifier = Modifier.weight(1f)
                                    )

                                    EQValueText(
                                        text = "${((bassBoostStrength * 100) / bassBoost.strengthRange.endInclusive).toInt()}%",
                                        playerViewModel = playerViewModel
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
                                onCheckedChange = {
                                    hapticFeedback.performHapticFeedback(
                                        HapticFeedbackType.Confirm
                                    )
                                    eqViewModel.setLoudnessGain(enabled = it)
                                },
                                checked = loudnessGain.enabled && eqState.enabled,
                                title = stringResource(R.string.loudness_enhancer),
                                icon = painterResource(R.drawable.ic_volume_up_24dp),
                                enabled = eqState.isUsable,
                                color = Color(playerViewModel.colorScheme.primaryColor),
                                textColor = playerViewModel.colorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerViewModel.colorScheme.surface,
                                    checkedThumbColor =Color(playerViewModel.colorScheme.primaryColor),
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
                                fontSize = TextUnit.Unspecified,
                                textAlign = null
                            ) { cardContentPadding ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(cardContentPadding)
                                ) {
                                    Slider(
                                        value = loudnessGainValue,
                                        onValueChange = {
                                            loudnessGainValue = it
                                        },
                                        onValueChangeFinished = {
                                            eqViewModel.setLoudnessGain(gain = loudnessGainValue)
                                        },
                                        valueRange = loudnessGain.gainRange,
                                        enabled = eqState.isUsable,
                                        colors = SliderDefaults.colors(
                                            thumbColor = playerViewModel.colorScheme.surface,
                                            activeTrackColor = playerViewModel.colorScheme.surface,
                                            activeTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                            inactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                                            inactiveTickColor = Color(playerViewModel.colorScheme.primaryColor),
                                            disabledThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                            disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
                                            disabledActiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                                            disabledInactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                                            disabledInactiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f)),
                                        modifier = Modifier.weight(1f)
                                    )

                                    EQValueText(
                                        text = "%.1f dB".format(Locale.ROOT, loudnessGainValue),
                                        playerViewModel = playerViewModel
                                    )
                                }
                            }
                        }
                    }

                    if (eqState.proMode) {
                        item {
                            SwitchCard(
                                onCheckedChange = { eqViewModel.setCompressor(enabled = it) },
                                checked = compressor.enabled && eqState.enabled,
                                title = stringResource(R.string.compressor_label),
                                icon = painterResource(R.drawable.ic_instant_mix_24dp),
                                enabled = eqState.isUsable,
                                color = Color(playerViewModel.colorScheme.primaryColor),
                                textColor = playerViewModel.colorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerViewModel.colorScheme.surface,
                                    checkedThumbColor =Color(playerViewModel.colorScheme.primaryColor),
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
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_ratio),
                                        value = compressor.ratio,
                                        range = compressor.ratioRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(ratio = it) },
                                        format = "%.1f:1",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_attack_time),
                                        value = compressor.attackTimeMs,
                                        range = compressor.attackTimeRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(attackTimeMs = it) },
                                        unit = " ms",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_release_time),
                                        value = compressor.releaseTimeMs,
                                        range = compressor.releaseTimeRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(releaseTimeMs = it) },
                                        unit = " ms",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_knee_width),
                                        value = compressor.kneeWidth,
                                        range = compressor.kneeWidthRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(kneeWidth = it) },
                                        unit = " dB",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_noise_gate),
                                        value = compressor.noiseGateThreshold,
                                        range = compressor.noiseGateThresholdRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(noiseGateThreshold = it) },
                                        unit = " dB",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_pre_gain),
                                        value = compressor.preGain,
                                        range = compressor.preGainRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(preGain = it) },
                                        unit = " dB",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_post_gain),
                                        value = compressor.postGain,
                                        range = compressor.postGainRange,
                                        onValueChangeFinished = { eqViewModel.setCompressor(postGain = it) },
                                        unit = " dB",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    ResetButton(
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
                                onCheckedChange = { eqViewModel.setLimiter(enabled = it) },
                                checked = limiter.enabled && eqState.enabled,
                                title = stringResource(R.string.limiter_label),
                                icon = painterResource(R.drawable.ic_instant_mix_24dp),
                                enabled = eqState.isUsable,
                                color = Color(playerViewModel.colorScheme.primaryColor),
                                textColor = playerViewModel.colorScheme.surface,
                                switchColors = SwitchDefaults.colors(
                                    checkedIconColor = playerViewModel.colorScheme.surface,
                                    checkedThumbColor =Color(playerViewModel.colorScheme.primaryColor),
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
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_ratio),
                                        value = limiter.ratio,
                                        range = limiter.ratioRange,
                                        onValueChangeFinished = { eqViewModel.setLimiter(ratio = it) },
                                        format = "%.1f:1",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_attack_time),
                                        value = limiter.attackTimeMs,
                                        range = limiter.attackTimeRange,
                                        onValueChangeFinished = { eqViewModel.setLimiter(attackTimeMs = it) },
                                        unit = " ms",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_release_time),
                                        value = limiter.releaseTimeMs,
                                        range = limiter.releaseTimeRange,
                                        onValueChangeFinished = { eqViewModel.setLimiter(releaseTimeMs = it) },
                                        unit = " ms",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    ParameterSlider(
                                        label = stringResource(R.string.eq_post_gain),
                                        value = limiter.postGain,
                                        range = limiter.postGainRange,
                                        onValueChangeFinished = { eqViewModel.setLimiter(postGain = it) },
                                        unit = " dB",
                                        playerViewModel = playerViewModel,
                                        enabled = eqState.isUsable
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    ResetButton(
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
                        color = Color(playerViewModel.colorScheme.primaryColor),
                        textColor = playerViewModel.colorScheme.surface,
                        fontSize = TextUnit.Unspecified,
                        textAlign = null,
                        modifier = Modifier.fillMaxWidth()
                    ) { cardContentPadding ->
                        Column(
                            modifier = Modifier.padding(cardContentPadding)
                        ) {
                            ReplayGainModeSelector(playerViewModel, replayGain) {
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
                                        playerViewModel = playerViewModel,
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
                                        playerViewModel = playerViewModel,
                                        format = "%+.1f",
                                        unit = " dB"
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    ResetButton(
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
    playerViewModel: PlayerViewModel
) {
    var bandLevel by remember(band.value) {
        mutableFloatStateOf(band.value)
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
            color = playerViewModel.colorScheme.surface,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(48.dp)
        )

        Slider(
            value = bandLevel,
            onValueChange = {
                bandLevel = it
                onValueChange(it)
            },
            onValueChangeFinished = { onValueChangeFinished(bandLevel) },
            valueRange = band.valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = playerViewModel.colorScheme.surface,
                activeTrackColor = playerViewModel.colorScheme.surface,
                activeTickColor = Color(playerViewModel.colorScheme.primaryColor),
                inactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                inactiveTickColor = Color(playerViewModel.colorScheme.primaryColor),
                disabledThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
                disabledActiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                disabledInactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                disabledInactiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f)
            ),
            modifier = Modifier.weight(1f)
        )

        EQValueText(
            playerViewModel = playerViewModel,
            text = "%+.1f dB".format(Locale.ROOT, bandLevel)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProfileSelectorDialog(
    profiles: List<EqProfile>,
    autoEqProfiles: List<AutoEqProfile>,
    selectedProfile: EqProfile,
    onSelectEqProfile: (EqProfile) -> Unit,
    onSelectAutoEqProfile: (AutoEqProfile) -> Unit,
    onEditEqProfile: (EqProfile) -> Unit,
    onDeleteEqProfile: (EqProfile) -> Unit,
    onDeleteAutoEqProfile: (AutoEqProfile) -> Unit,
    onImportAutoEqProfile: () -> Unit,
    playerViewModel: PlayerViewModel,
    onDismiss: () -> Unit
) {
    var profilesMode by remember { mutableStateOf(ProfilesMode.EQ) }

    ModalBottomSheet(
        containerColor = playerViewModel.colorScheme.surface,
        onDismissRequest = onDismiss,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.select_profile),
                color = Color(playerViewModel.colorScheme.primaryColor),
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(Modifier.height(16.dp))

            ButtonGroup(
                onSelected = { profilesMode = it },
                buttonItems = ProfilesMode.entries,
                buttonTextResolver = { stringResource(it.nameRes) },
                borderColor =  Color(playerViewModel.colorScheme.primaryColor),
                buttonColors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = Color(playerViewModel.colorScheme.primaryColor),
                    contentColor = playerViewModel.colorScheme.surface,
                    disabledContainerColor = playerViewModel.colorScheme.surface,
                    disabledContentColor = playerViewModel.colorScheme.surface,
                    checkedContainerColor = playerViewModel.colorScheme.surface,
                    checkedContentColor = Color(playerViewModel.colorScheme.primaryColor),
                ),
                buttonStateResolver = { it == profilesMode }
            )

            Spacer(Modifier.height(8.dp))

            when (profilesMode) {
                ProfilesMode.EQ -> {
                    LazyColumn(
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
                                playerViewModel = playerViewModel,
                                onDeleteClick = { onDeleteEqProfile(profile) }
                            )
                        }
                    }
                }

                ProfilesMode.AutoEq -> {
                    if (autoEqProfiles.isEmpty()) {
                        EmptyView(
                            icon = painterResource(R.drawable.ic_equalizer_24dp),
                            title = stringResource(R.string.no_autoeq_profiles),
                            button = {
                                Button(
                                    onClick = onImportAutoEqProfile,
                                    colors = ButtonColors(
                                        containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                        contentColor = playerViewModel.colorScheme.surface,
                                        disabledContainerColor = Color(playerViewModel.colorScheme.primaryColor),
                                        disabledContentColor = playerViewModel.colorScheme.surface,
                                    )) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_file_open_24dp),
                                        tint = playerViewModel.colorScheme.surface,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                    Text(
                                        text = stringResource(R.string.import_autoeq_profile),
                                        color = playerViewModel.colorScheme.surface)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                        ) {
                            itemsIndexed(autoEqProfiles) { index, profile ->
                                AutoEqProfileItem(
                                    shapes = ListItemDefaults.segmentedShapes(index, autoEqProfiles.size),
                                    profile = profile,
                                    onClick = { onSelectAutoEqProfile(profile) },
                                    playerViewModel = playerViewModel,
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

@Composable
private fun ProfileSaverDialog(
    playerViewModel: PlayerViewModel,
    onConfirm: (profileName: String, allowReplace: Boolean, associatedDevices: Set<AudioDeviceType>) -> Unit,
    onDismiss: () -> Unit
) {
    var allowReplace by remember { mutableStateOf(true) }
    val associatedDevices = remember { mutableStateSetOf<AudioDeviceType>() }

    InputDialog(
        icon = painterResource(R.drawable.ic_save_24dp),
        title = stringResource(R.string.save_profile_label),
        message = stringResource(R.string.please_enter_a_name_for_this_profile),
        inputHint = stringResource(R.string.profile_name),
        inputMaxLength = PRESET_NAME_MAX_LENGTH,
        playerViewModel = playerViewModel,
        additionalContent = {
            DialogCheckBox(
                text = stringResource(R.string.replace_profile_with_same_name),
                isChecked = allowReplace,
                onValueChange = { allowReplace = it }
            )

            Spacer(Modifier.height(4.dp))

            ProfileAssociationView(
                isChecked = { associatedDevices.contains(it) },
                playerViewModel = playerViewModel,
                onDeviceStateChange = { device, isChecked ->
                    if (isChecked)
                        associatedDevices.add(device)
                    else associatedDevices.remove(device)
                }
            )
        },
        confirmButton = stringResource(R.string.action_save),
        onConfirm = { profileName ->
            onConfirm(profileName, allowReplace, associatedDevices)
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun ProfileEditorDialog(
    playerViewModel: PlayerViewModel,
    profile: EqProfile,
    onConfirm: (String, Set<AudioDeviceType>) -> Unit,
    onDismiss: () -> Unit
) {
    val mutableAssociations = remember { mutableStateSetOf(*profile.associations.toTypedArray()) }

    InputDialog(
        icon = painterResource(R.drawable.ic_edit_24dp),
        title = stringResource(R.string.edit_profile_label),
        message = stringResource(R.string.please_enter_a_name_for_this_profile),
        inputHint = stringResource(R.string.profile_name),
        inputPrefill = profile.name,
        inputMaxLength = PRESET_NAME_MAX_LENGTH,
        playerViewModel = playerViewModel,
        additionalContent = {
            ProfileAssociationView(
                isChecked = { mutableAssociations.contains(it) },
                playerViewModel = playerViewModel,
                onDeviceStateChange = { device, isChecked ->
                    if (isChecked)
                        mutableAssociations.add(device)
                    else mutableAssociations.remove(device)
                }
            )
        },
        confirmButton = stringResource(R.string.action_save),
        onConfirm = { input -> onConfirm(input, mutableAssociations) },
        onDismiss = onDismiss
    )
}

@Composable
private fun ProfileCheckDialog(
    playerViewModel: PlayerViewModel,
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
        containerColor = playerViewModel.colorScheme.surface,
        icon = {
            Icon(
                painter = icon,
                contentDescription = null
            )
        },
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium
                )

                LazyColumn {
                    items(profiles) { profile ->
                        if (profile.isCustom.not()) {
                            val isChecked = selectedProfiles.contains(profile)
                            DialogListItemWithCheckBox(
                                playerViewModel = playerViewModel,
                                title = profile.name,
                                onClick = {
                                    if (isChecked) {
                                        selectedProfiles.remove(profile)
                                    } else {
                                        selectedProfiles.add(profile)
                                    }
                                },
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
                enabled = selectedProfiles.isNotEmpty()
            ) {
                Text(confirmButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        onDismissRequest = onDismiss
    )
}

@Composable
private fun ProfileAssociationView(
    isChecked: (AudioDeviceType) -> Boolean,
    onDeviceStateChange: (AudioDeviceType, Boolean) -> Unit,
    playerViewModel: PlayerViewModel,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(playerViewModel.colorScheme.primaryColor)
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.use_with_devices_title),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = playerViewModel.colorScheme.surface,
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
                        tint = playerViewModel.colorScheme.surface,
                        modifier = Modifier.size(20.dp)
                    )

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(device.nameRes),
                            color = playerViewModel.colorScheme.surface,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1
                        )
                    }

                    Checkbox(
                        checked = isChecked(device),
                        colors = CheckboxDefaults.colors(
                            checkedColor = playerViewModel.colorScheme.surface,
                            uncheckedColor = playerViewModel.colorScheme.surface,
                            checkmarkColor = Color(playerViewModel.colorScheme.primaryColor),
                        ),
                        onCheckedChange = null
                    )
                }
            }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EqualizerProfileItem(
    profile: EqProfile,
    shapes: ListItemShapes,
    isCurrentProfile: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    playerViewModel: PlayerViewModel,
) {
    SegmentedListItem(
        onClick = onClick,
        selected = isCurrentProfile,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = Color(playerViewModel.colorScheme.primaryColor),
            selectedContainerColor = Color(playerViewModel.colorScheme.primaryColor)
        ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = Color(playerViewModel.colorScheme.primaryColor),
                contentDescription = null
            )
        },
        trailingContent = {
            if (!profile.isCustom) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_24dp),
                            contentDescription = "Edit profile ${profile.getName(LocalContext.current)}"
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_24dp),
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
                color = playerViewModel.colorScheme.surface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
    ) {
        Text(
            text = profile.getName(LocalContext.current),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AutoEqProfileItem(
    profile: AutoEqProfile,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    playerViewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = Color(playerViewModel.colorScheme.primaryColor),
            selectedContainerColor = Color(playerViewModel.colorScheme.primaryColor)
        ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                contentDescription = null
            )
        },
        trailingContent = {

            IconButton(onClick = onDeleteClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete_24dp),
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
private fun EngineSelectorDialog(
    playerViewModel: PlayerViewModel,
    currentEngine: EqEngineMode,
    onConfirm: (EqEngineMode) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(currentEngine) }

    AlertDialog(
        containerColor = playerViewModel.colorScheme.surface,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = Color(playerViewModel.colorScheme.primaryColor),
                contentDescription = null
            )
        },
        title = { Text(
            text = stringResource(R.string.set_eq_engine_title),
            color = Color(playerViewModel.colorScheme.primaryColor)) },
        text = {
            LazyColumn {
                items(EqEngineMode.entries) { mode ->
                    DialogListItemWithRadio(
                        color = Color(playerViewModel.colorScheme.primaryColor),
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
                        containerColor = Color(playerViewModel.colorScheme.primaryColor),
                        contentColor = playerViewModel.colorScheme.surface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMode) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(playerViewModel.colorScheme.primaryColor),
                    contentColor = playerViewModel.colorScheme.surface
                )) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = Color(playerViewModel.colorScheme.primaryColor)
                )) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        onDismissRequest = onDismiss
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReplayGainModeSelector(
    playerViewModel: PlayerViewModel,
    replayGain: ReplayGainState,
    onModeSelected: (ReplayGainMode) -> Unit
) {
    ButtonGroup(
        onSelected = onModeSelected,
        buttonItems = replayGain.availableModes.toList(),
        borderColor =  playerViewModel.colorScheme.surface,
        buttonColors = ToggleButtonDefaults.toggleButtonColors(
            containerColor = playerViewModel.colorScheme.surface,
            contentColor = Color(playerViewModel.colorScheme.primaryColor),
            disabledContainerColor = Color(playerViewModel.colorScheme.primaryColor),
            disabledContentColor = Color(playerViewModel.colorScheme.primaryColor),
            checkedContainerColor = Color(playerViewModel.colorScheme.primaryColor),
            checkedContentColor = playerViewModel.colorScheme.surface,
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
    playerViewModel: PlayerViewModel,
    enabled: Boolean = true
) {
    var paramLevel by remember(value) {
        mutableFloatStateOf(value)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = playerViewModel.colorScheme.surface,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(72.dp)
        )
        Slider(
            value = paramLevel,
            onValueChange = { paramLevel = it },
            onValueChangeFinished = { onValueChangeFinished(paramLevel) },
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = playerViewModel.colorScheme.surface,
                activeTrackColor = playerViewModel.colorScheme.surface,
                activeTickColor = Color(playerViewModel.colorScheme.primaryColor),
                inactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor),
                inactiveTickColor = Color(playerViewModel.colorScheme.primaryColor),
                disabledThumbColor = playerViewModel.colorScheme.surface.copy(0.5f),
                disabledActiveTrackColor = playerViewModel.colorScheme.surface.copy(0.5f),
                disabledActiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                disabledInactiveTrackColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f),
                disabledInactiveTickColor = Color(playerViewModel.colorScheme.primaryColor).copy(0.5f)
            ),
            modifier = Modifier.weight(1f)
        )
        EQValueText(
            text = (format + unit).format(Locale.ROOT, paramLevel),
            playerViewModel = playerViewModel
        )
    }
}

@Composable
private fun EQValueText(
    text: String,
    modifier: Modifier = Modifier,
    playerViewModel: PlayerViewModel
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = playerViewModel.colorScheme.surface,
        maxLines = 1,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier.width(56.dp)
    )
}

@Composable
private fun ResetButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_restart_alt_24dp),
            contentDescription = null
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.reset_action))
    }
}