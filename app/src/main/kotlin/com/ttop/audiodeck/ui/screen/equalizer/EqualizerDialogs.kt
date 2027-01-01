@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.screen.equalizer

import android.annotation.SuppressLint
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import com.ttop.audiodeck.core.model.audiodevice.KnownAudioDevice
import com.ttop.audiodeck.core.model.equalizer.EqEngineMode
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.EqState
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqProfile
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqSyncState
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.local.room.AutoEqEntity
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.playback.equalizer.ExternalEqualizerApp
import com.ttop.audiodeck.ui.component.compose.ButtonGroup
import com.ttop.audiodeck.ui.component.compose.ConfirmDialog
import com.ttop.audiodeck.ui.component.compose.DialogCheckBox
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithCheckBox
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithRadio
import com.ttop.audiodeck.ui.component.compose.EmptyView
import com.ttop.audiodeck.ui.component.compose.EmptyViewColors
import com.ttop.audiodeck.ui.component.compose.InputDialog
import com.ttop.audiodeck.ui.component.compose.SyncDialogSystemBarsEffect
import com.ttop.audiodeck.ui.component.compose.TipView
import com.ttop.audiodeck.ui.component.compose.rememberHostModalBottomSheetProperties
import com.ttop.audiodeck.util.Preferences

private enum class ProfilesMode(@param:StringRes val nameRes: Int) {
    EQ(R.string.eq_profiles_title),
    AutoEq(R.string.autoeq_profiles_title)
}

private val SUPPORTED_AUDIO_DEVICE_TYPES =
    AudioDeviceType.entries.filterNot { it == AudioDeviceType.Unknown }

internal sealed interface ProfileSelectorSubDialog {
    data class Edit(val profile: EqProfile) : ProfileSelectorSubDialog
    data class Delete(val profile: EqProfile) : ProfileSelectorSubDialog
}

internal sealed interface EqualizerDialog {
    data object MenuBottomSheet : EqualizerDialog
    data class ProfileSelector(val subDialog: ProfileSelectorSubDialog? = null) : EqualizerDialog
    data object ProfileSaver : EqualizerDialog
    data object ExportProfiles : EqualizerDialog
    data object ShareProfiles : EqualizerDialog
    data object SetEngine : EqualizerDialog
    data object SelectExternalEqualizer : EqualizerDialog
    data object ResetEqualizer : EqualizerDialog
    data class ChangeBandCount(val bandCount: Int) : EqualizerDialog
    data class ImportProfiles(val profiles: List<EqProfile>) : EqualizerDialog
    data class ImportAutoEqProfile(val profile: AutoEqProfile) : EqualizerDialog
    data class DeleteProfile(val profile: EqProfile) : EqualizerDialog

    companion object {
        private const val PREFIX_CHANGE_BAND_COUNT = "change_band_count:"

        val Saver: Saver<EqualizerDialog?, String> = Saver(
            save = { dialog ->
                when (dialog) {
                    MenuBottomSheet -> "menu"
                    is ProfileSelector -> "profile_selector"
                    ProfileSaver -> "profile_saver"
                    ExportProfiles -> "export"
                    ShareProfiles -> "share"
                    SetEngine -> "set_engine"
                    SelectExternalEqualizer -> "select_external_eq"
                    ResetEqualizer -> "reset"
                    is ChangeBandCount -> "$PREFIX_CHANGE_BAND_COUNT${dialog.bandCount}"
                    null, is ImportProfiles, is ImportAutoEqProfile, is DeleteProfile -> ""
                }
            },
            restore = { saved ->
                when {
                    saved == "menu" -> MenuBottomSheet
                    saved == "profile_selector" -> ProfileSelector()
                    saved == "profile_saver" -> ProfileSaver
                    saved == "export" -> ExportProfiles
                    saved == "share" -> ShareProfiles
                    saved == "set_engine" -> SetEngine
                    saved == "select_external_eq" -> SelectExternalEqualizer
                    saved == "reset" -> ResetEqualizer
                    saved.startsWith(PREFIX_CHANGE_BAND_COUNT) -> {
                        saved.removePrefix(PREFIX_CHANGE_BAND_COUNT).toIntOrNull()
                            ?.let { ChangeBandCount(it) }
                    }
                    else -> null
                }
            }
        )
    }
}

@Composable
internal fun EqualizerDialogHost(
    activeDialog: EqualizerDialog?,
    onDialogChange: (EqualizerDialog?) -> Unit,
    eqViewModel: EqualizerViewModel,
    eqState: EqState,
    eqCurrentProfile: EqProfile,
    eqProfiles: List<EqProfile>,
    autoEqProfiles: List<AutoEqProfile>,
    autoEqSyncState: AutoEqSyncState,
    availableSpecificDevices: List<KnownAudioDevice>,
    connectedDeviceKey: String?,
    playerColorScheme: PlayerColorScheme,
    onImportProfiles: (Boolean) -> Unit,
    hasSystemEqualizer: Boolean = false,
    onOpenSystemEqualizer: () -> Unit = {}
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    when (activeDialog) {
        null -> Unit

        is EqualizerDialog.ImportProfiles -> {
            if (activeDialog.profiles.isNotEmpty()) {
                ProfileCheckDialog(
                    playerColorScheme = playerColorScheme,
                    icon = painterResource(R.drawable.ic_file_save_24dp),
                    title = stringResource(R.string.import_profiles),
                    message = stringResource(R.string.select_profiles_to_import),
                    confirmButton = stringResource(R.string.import_action),
                    profiles = activeDialog.profiles,
                    onDismiss = { onDialogChange(null) },
                    onConfirm = { selectedProfiles ->
                        eqViewModel.importProfiles(selectedProfiles)
                        onDialogChange(null)
                    }
                )
            }
        }

        is EqualizerDialog.ImportAutoEqProfile -> {
            InputDialog(
                icon = painterResource(R.drawable.ic_file_save_24dp),
                message = stringResource(R.string.please_enter_a_name_for_this_profile),
                inputHint = stringResource(R.string.profile_name),
                inputPrefill = activeDialog.profile.name,
                inputMaxLength = PRESET_NAME_MAX_LENGTH,
                checkBoxPrompt = stringResource(R.string.replace_profile_with_same_name),
                confirmButton = stringResource(R.string.action_save),
                playerColorScheme = playerColorScheme,
                onConfirm = { name, isChecked ->
                    eqViewModel.importAutoEqProfile(activeDialog.profile, name, isChecked)
                },
                onDismiss = { onDialogChange(null) }
            )
        }

        EqualizerDialog.ExportProfiles -> {
            if (eqProfiles.isNotEmpty()) {
                ProfileCheckDialog(
                    playerColorScheme = playerColorScheme,
                    icon = painterResource(R.drawable.ic_file_export_24dp),
                    title = stringResource(R.string.export_profiles),
                    message = stringResource(R.string.select_profiles_to_export),
                    confirmButton = stringResource(android.R.string.ok),
                    profiles = eqProfiles,
                    onDismiss = { onDialogChange(null) },
                    onConfirm = { selectedProfiles ->
                        eqViewModel.generateExportData(selectedProfiles)
                        onDialogChange(null)
                    }
                )
            }
        }

        EqualizerDialog.ShareProfiles -> {
            if (eqProfiles.isNotEmpty()) {
                ProfileCheckDialog(
                    playerColorScheme = playerColorScheme,
                    icon = painterResource(R.drawable.ic_share_24dp),
                    title = stringResource(R.string.share_profiles),
                    message = stringResource(R.string.select_profiles_to_share),
                    confirmButton = stringResource(R.string.action_share),
                    profiles = eqProfiles,
                    onDismiss = { onDialogChange(null) },
                    onConfirm = { selectedProfiles ->
                        eqViewModel.shareProfiles(context, selectedProfiles)
                        onDialogChange(null)
                    }
                )
            }
        }

        EqualizerDialog.ProfileSaver -> {
            ProfileSaverDialog(
                playerColorScheme = playerColorScheme,
                specificDevices = availableSpecificDevices,
                connectedDeviceKey = connectedDeviceKey,
                onConfirm = { profileName, allowReplace, associatedDevices, associatedDeviceKeys ->
                    eqViewModel.saveProfile(
                        profileName,
                        allowReplace,
                        associatedDevices,
                        associatedDeviceKeys
                    )
                },
                onDismiss = { onDialogChange(null) }
            )
        }

        is EqualizerDialog.DeleteProfile -> {
            ConfirmDialog(
                icon = painterResource(R.drawable.ic_delete_24dp),
                title = stringResource(R.string.delete_profile_label),
                message = stringResource(R.string.delete_profile_x, activeDialog.profile.name),
                confirmButton = stringResource(R.string.delete_action),
                dismissButton = stringResource(R.string.no),
                onConfirm = { eqViewModel.deleteProfile(context, activeDialog.profile) },
                playerColorScheme = playerColorScheme,
                onDismiss = { onDialogChange(null) }
            )
        }

        is EqualizerDialog.ChangeBandCount -> {
            ConfirmDialog(
                icon = painterResource(R.drawable.ic_graphic_eq_24dp),
                title = stringResource(R.string.change_band_count_title),
                message = stringResource(R.string.change_band_count_message),
                confirmButton = stringResource(R.string.continue_action),
                dismissButton = stringResource(R.string.no),
                onConfirm = {
                    eqViewModel.setBandCount(activeDialog.bandCount)
                    onDialogChange(null)
                },
                playerColorScheme = playerColorScheme,
                onDismiss = { onDialogChange(null) }
            )
        }

        is EqualizerDialog.ProfileSelector -> {
            val autoEqSearchResults by eqViewModel.autoEqSearchState.collectAsStateWithLifecycle(
                emptyList()
            )
            ProfileSelectorDialog(
                playerColorScheme = playerColorScheme,
                profiles = eqProfiles,
                autoEqProfiles = autoEqProfiles,
                autoEqSearchResults = autoEqSearchResults,
                autoEqSyncState = autoEqSyncState,
                selectedProfile = eqCurrentProfile,
                onSelectEqProfile = { profile ->
                    eqViewModel.setEqualizerProfile(profile)
                    onDialogChange(null)
                },
                onSelectAutoEqProfile = { profile ->
                    eqViewModel.setAutoEqProfile(profile)
                    onDialogChange(null)
                },
                onSelectRemoteAutoEqProfile = { entity ->
                    eqViewModel.setRemoteAutoEqProfile(entity)
                    onDialogChange(null)
                },
                onSearchAutoEq = { eqViewModel.searchAutoEq(it) },
                onEditEqProfile = { profile ->
                    onDialogChange(
                        EqualizerDialog.ProfileSelector(ProfileSelectorSubDialog.Edit(profile))
                    )
                },
                onDeleteEqProfile = { profile ->
                    onDialogChange(
                        EqualizerDialog.ProfileSelector(ProfileSelectorSubDialog.Delete(profile))
                    )
                },
                onDeleteAutoEqProfile = { eqViewModel.deleteAutoEqProfile(it) },
                onImportAutoEqProfile = { onImportProfiles(true) },
                onSyncAutoEq = { eqViewModel.syncAutoEqDatabase() },
                onDismiss = { onDialogChange(null) }
            )

            when (val subDialog = activeDialog.subDialog) {
                null -> Unit
                is ProfileSelectorSubDialog.Edit -> {
                    ProfileEditorDialog(
                        playerColorScheme = playerColorScheme,
                        profile = subDialog.profile,
                        specificDevices = availableSpecificDevices,
                        connectedDeviceKey = connectedDeviceKey,
                        onConfirm = { newName, newAssociations, newDeviceKeys ->
                            eqViewModel.editProfile(
                                subDialog.profile,
                                newName,
                                newAssociations,
                                newDeviceKeys
                            )
                        },
                        onDismiss = { onDialogChange(EqualizerDialog.ProfileSelector()) }
                    )
                }

                is ProfileSelectorSubDialog.Delete -> {
                    ConfirmDialog(
                        icon = painterResource(R.drawable.ic_delete_24dp),
                        title = stringResource(R.string.delete_profile_label),
                        message = stringResource(R.string.delete_profile_x, subDialog.profile.name),
                        confirmButton = stringResource(R.string.delete_action),
                        dismissButton = stringResource(R.string.no),
                        onConfirm = { eqViewModel.deleteProfile(context, subDialog.profile) },
                        playerColorScheme = playerColorScheme,
                        onDismiss = { onDialogChange(EqualizerDialog.ProfileSelector()) }
                    )
                }
            }
        }

        EqualizerDialog.SetEngine -> {
            EngineSelectorDialog(
                playerColorScheme = playerColorScheme,
                currentEngine = eqState.engineMode,
                onConfirm = {
                    eqViewModel.setEngineMode(it)
                    onDialogChange(null)
                },
                onDismiss = { onDialogChange(null) }
            )
        }

        EqualizerDialog.SelectExternalEqualizer -> {
            val availableApps = remember(context) {
                eqViewModel.getAvailableExternalEqualizers(context)
            }
            ExternalEqualizerSelectorDialog(
                playerColorScheme = playerColorScheme,
                availableApps = availableApps,
                currentPackage = eqViewModel.getSelectedExternalEqualizerPackage(),
                onConfirm = { selectedPkg ->
                    eqViewModel.setSelectedExternalEqualizerPackage(selectedPkg)
                    onDialogChange(null)
                },
                onDismiss = { onDialogChange(null) }
            )
        }

        EqualizerDialog.ResetEqualizer -> {
            ConfirmDialog(
                icon = painterResource(R.drawable.ic_restart_alt_24dp),
                title = stringResource(R.string.reset_equalizer),
                message = stringResource(R.string.are_you_sure_you_want_to_reset_the_equalizer),
                confirmButton = stringResource(R.string.reset_action),
                onConfirm = {
                    eqViewModel.resetEqualizer()
                    onDialogChange(null)
                },
                playerColorScheme = playerColorScheme,
                onDismiss = { onDialogChange(null) }
            )
        }

        EqualizerDialog.MenuBottomSheet -> {
            val menuActions = buildList {
                add(
                    EqualizerMenuAction(
                        title = stringResource(R.string.share_profiles),
                        iconRes = R.drawable.ic_share_24dp,
                        enabled = eqState.isUsable && eqProfiles.isNotEmpty(),
                        onClick = { onDialogChange(EqualizerDialog.ShareProfiles) }
                    )
                )
                add(
                    EqualizerMenuAction(
                        title = stringResource(R.string.export_profiles),
                        iconRes = R.drawable.ic_file_export_24dp,
                        enabled = eqState.isUsable && eqProfiles.isNotEmpty(),
                        onClick = { onDialogChange(EqualizerDialog.ExportProfiles) }
                    )
                )
                add(
                    EqualizerMenuAction(
                        title = stringResource(R.string.import_profiles),
                        iconRes = R.drawable.ic_file_open_24dp,
                        enabled = eqState.isUsable,
                        onClick = { onImportProfiles(false) }
                    )
                )
                add(
                    EqualizerMenuAction(
                        title = stringResource(R.string.import_autoeq_profile),
                        iconRes = R.drawable.ic_graphic_eq_24dp,
                        enabled = eqState.isUsable,
                        onClick = { onImportProfiles(true) }
                    )
                )
                add(
                    EqualizerMenuAction(
                        title = stringResource(R.string.sync_autoeq_database),
                        iconRes = R.drawable.ic_restart_alt_24dp,
                        enabled = eqState.isUsable && autoEqSyncState !is AutoEqSyncState.Syncing,
                        onClick = { eqViewModel.syncAutoEqDatabase() }
                    )
                )
                if (EqEngineMode.isSwitchingSupported()) {
                    add(
                        EqualizerMenuAction(
                            title = stringResource(R.string.set_eq_engine_title),
                            iconRes = R.drawable.ic_equalizer_24dp,
                            enabled = !eqState.isDisabledByReason,
                            onClick = { onDialogChange(EqualizerDialog.SetEngine) }
                        )
                    )
                }
                if (eqState.engineMode.supportsProMode) {
                    add(
                        EqualizerMenuAction(
                            title = stringResource(R.string.eq_pro_mode),
                            iconRes = R.drawable.ic_instant_mix_24dp,
                            enabled = eqState.isUsable,
                            isChecked = eqState.proMode,
                            onClick = {
                                val newProMode = !eqState.proMode
                                hapticFeedback.performHapticFeedback(
                                    if (newProMode) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                                )
                                eqViewModel.setProMode(newProMode)
                            }
                        )
                    )
                }
                if (hasSystemEqualizer && !eqState.isDisabledByReason) {
                    add(
                        EqualizerMenuAction(
                            title = stringResource(R.string.action_external_eq),
                            iconRes = R.drawable.ic_equalizer_24dp,
                            enabled = true,
                            onClick = onOpenSystemEqualizer
                        )
                    )
                    add(
                        EqualizerMenuAction(
                            title = stringResource(R.string.action_select_external_eq),
                            iconRes = R.drawable.ic_tune_24dp,
                            enabled = true,
                            onClick = { onDialogChange(EqualizerDialog.SelectExternalEqualizer) }
                        )
                    )
                }
                add(
                    EqualizerMenuAction(
                        title = stringResource(R.string.reset_equalizer),
                        iconRes = R.drawable.ic_restart_alt_24dp,
                        enabled = eqState.isUsable,
                        onClick = { onDialogChange(EqualizerDialog.ResetEqualizer) }
                    )
                )
            }

            EqualizerMenuBottomSheet(
                actions = menuActions,
                playerColorScheme = playerColorScheme,
                onDismiss = { onDialogChange(null) }
            )
        }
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
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    var profilesMode by rememberSaveable { mutableStateOf(ProfilesMode.EQ) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = playerColorScheme.surface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = playerColorScheme.primary
            )
        },
        properties = rememberHostModalBottomSheetProperties()
    ) {
        SyncDialogSystemBarsEffect()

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
                borderColor = playerColorScheme.primary,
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
                        itemsIndexed(
                            items = profiles,
                            key = { _, profile -> "${profile.isCustom}_${profile.isAutoEq}_${profile.name}" },
                            contentType = { _, _ -> "eq_profile" }
                        ) { index, profile ->
                            EqualizerProfileItem(
                                shapes = ListItemDefaults.segmentedShapes(index, profiles.size),
                                profile = profile,
                                isCurrentProfile = profile == selectedProfile,
                                context = context,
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
                        var searchQuery by rememberSaveable { mutableStateOf("") }
                        val focusRequester = remember { FocusRequester() }
                        LaunchedEffect(searchQuery) {
                            onSearchAutoEq(searchQuery)
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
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
                            placeholder = {
                                Text(
                                    stringResource(R.string.search_autoeq_placeholder),
                                    color = playerColorScheme.primary.copy(alpha = 0.7f)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_close_24dp),
                                            tint = playerColorScheme.primary,
                                            contentDescription = stringResource(R.string.clear_action)
                                        )
                                    }
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_search_24dp),
                                        tint = playerColorScheme.primary,
                                        contentDescription = null
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )

                        if (searchQuery.isNotBlank() && autoEqSearchResults.isEmpty()) {
                            EmptyView(
                                icon = painterResource(R.drawable.ic_search_24dp),
                                title = stringResource(R.string.no_results),
                                colors = EmptyViewColors(
                                    iconColor = playerColorScheme.surface,
                                    iconContainerColor = playerColorScheme.primary,
                                    titleColor = playerColorScheme.primary,
                                    textColor = playerColorScheme.primary
                                ),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (autoEqProfiles.isEmpty() && autoEqSearchResults.isEmpty() && searchQuery.isEmpty()) {
                            when (autoEqSyncState) {
                                is AutoEqSyncState.Syncing -> {
                                    Box(Modifier.fillMaxSize()) {
                                        if (autoEqSyncState.isIndeterminate) {
                                            CircularWavyProgressIndicator(
                                                color = playerColorScheme.primary,
                                                trackColor = playerColorScheme.primary.copy(alpha = 0.2f),
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                        } else {
                                            CircularWavyProgressIndicator(
                                                progress = { autoEqSyncState.fraction },
                                                color = playerColorScheme.primary,
                                                trackColor = playerColorScheme.primary.copy(alpha = 0.2f),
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
                                                Button(
                                                    onClick = onImportAutoEqProfile,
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
                                                        color = playerColorScheme.surface
                                                    )
                                                }
                                                when (autoEqSyncState) {
                                                    is AutoEqSyncState.Success -> {
                                                        TextButton(
                                                            onClick = { focusRequester.requestFocus() },
                                                            colors = ButtonDefaults.textButtonColors(
                                                                contentColor = playerColorScheme.primary
                                                            )
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.ic_search_24dp),
                                                                tint = playerColorScheme.primary,
                                                                contentDescription = null
                                                            )
                                                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                                            Text(
                                                                text = stringResource(R.string.autoeq_search_device_name),
                                                                color = playerColorScheme.primary
                                                            )
                                                        }
                                                    }

                                                    else -> {
                                                        TextButton(
                                                            onClick = onSyncAutoEq,
                                                            colors = ButtonDefaults.textButtonColors(
                                                                contentColor = playerColorScheme.primary
                                                            )
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.ic_restart_alt_24dp),
                                                                tint = playerColorScheme.primary,
                                                                contentDescription = null
                                                            )
                                                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                                            Text(
                                                                text = stringResource(R.string.sync_autoeq_database),
                                                                color = playerColorScheme.primary
                                                            )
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
                                        iconSize = 36.dp,
                                        iconPadding = 20.dp,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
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
                                    itemsIndexed(
                                        items = autoEqSearchResults,
                                        key = { _, entity -> entity.id },
                                        contentType = { _, _ -> "remote_autoeq" }
                                    ) { index, entity ->
                                        RemoteAutoEqProfileItem(
                                            shapes = ListItemDefaults.segmentedShapes(
                                                index,
                                                autoEqSearchResults.size
                                            ),
                                            entity = entity,
                                            playerColorScheme = playerColorScheme,
                                            onClick = { onSelectRemoteAutoEqProfile(entity) }
                                        )
                                    }
                                } else {
                                    itemsIndexed(
                                        items = autoEqProfiles,
                                        key = { _, profile -> profile.name },
                                        contentType = { _, _ -> "local_autoeq" }
                                    ) { index, profile ->
                                        AutoEqProfileItem(
                                            shapes = ListItemDefaults.segmentedShapes(
                                                index,
                                                autoEqProfiles.size
                                            ),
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
    onConfirm: (
        profileName: String,
        allowReplace: Boolean,
        associatedDevices: Set<AudioDeviceType>,
        associatedDeviceKeys: Set<String>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var allowReplace by rememberSaveable { mutableStateOf(true) }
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
                    if (isChecked) associatedDevices.add(device)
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
    val mutableAssociations = remember(profile) {
        mutableStateSetOf(*profile.associations.toTypedArray())
    }
    val mutableDeviceKeys = remember(profile) {
        mutableStateSetOf(*profile.associatedDeviceKeys.toTypedArray())
    }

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
                    if (isChecked) mutableAssociations.add(device)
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
    val selectableProfiles = remember(profiles) {
        profiles.filterNot { it.isCustom }
    }
    val selectedProfileNames = remember(selectableProfiles) {
        mutableStateSetOf<String>().apply {
            selectableProfiles.forEach { add(it.name) }
        }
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
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = message,
                    color = playerColorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )

                val checkboxColors = CheckboxColors(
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
                )

                LazyColumn {
                    items(
                        items = selectableProfiles,
                        key = { "${it.isAutoEq}_${it.name}" },
                        contentType = { "profile_check_item" }
                    ) { profile ->
                        val isChecked = selectedProfileNames.contains(profile.name)
                        DialogListItemWithCheckBox(
                            title = profile.name,
                            onClick = {
                                if (isChecked) {
                                    selectedProfileNames.remove(profile.name)
                                } else {
                                    selectedProfileNames.add(profile.name)
                                }
                            },
                            textColor = playerColorScheme.primary,
                            colors = checkboxColors,
                            isSelected = isChecked,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = selectableProfiles.filter { it.name in selectedProfileNames }
                    onConfirm(chosen)
                },
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary.copy(0.5f),
                    disabledContentColor = playerColorScheme.surface.copy(0.5f),
                ),
                enabled = selectedProfileNames.isNotEmpty()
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
    val checkboxColors = CheckboxDefaults.colors(
        checkedColor = playerColorScheme.surface,
        uncheckedColor = playerColorScheme.surface,
        checkmarkColor = playerColorScheme.primary,
    )

    OutlinedCard(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = playerColorScheme.primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp)
                .verticalScroll(rememberScrollState())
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

                HorizontalDivider(modifier = Modifier.padding(top = 8.dp))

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
                            colors = checkboxColors,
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

            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))

            SUPPORTED_AUDIO_DEVICE_TYPES.forEach { device ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = isChecked(device),
                            onValueChange = { checked ->
                                onDeviceStateChange(device, checked)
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
                        colors = checkboxColors,
                        onCheckedChange = null
                    )
                }
            }
        }
    }
}

@Composable
private fun EngineSelectorDialog(
    playerColorScheme: PlayerColorScheme,
    currentEngine: EqEngineMode,
    onConfirm: (EqEngineMode) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by rememberSaveable { mutableStateOf(currentEngine) }

    AlertDialog(
        containerColor = playerColorScheme.surface,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                tint = playerColorScheme.primary,
                contentDescription = null
            )
        },
        title = {
            Text(
                text = stringResource(R.string.set_eq_engine_title),
                color = playerColorScheme.primary
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                EqEngineMode.entries.forEach { mode ->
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

                Spacer(Modifier.height(16.dp))

                TipView(
                    text = stringResource(R.string.set_eq_engine_reset_warning),
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface
                )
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
private fun ExternalEqualizerSelectorDialog(
    playerColorScheme: PlayerColorScheme,
    availableApps: List<ExternalEqualizerApp>,
    currentPackage: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialSelection = remember(availableApps, currentPackage) {
        if (availableApps.any { it.packageName.equals(currentPackage, ignoreCase = true) }) {
            currentPackage
        } else {
            ""
        }
    }
    var selectedPackage by rememberSaveable(initialSelection) { mutableStateOf(initialSelection) }

    AlertDialog(
        containerColor = playerColorScheme.surface,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_tune_24dp),
                tint = playerColorScheme.primary,
                contentDescription = null
            )
        },
        title = {
            Text(
                text = stringResource(R.string.external_equalizer_title),
                color = playerColorScheme.primary
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DialogListItemWithRadio(
                    color = playerColorScheme.primary,
                    onClick = { selectedPackage = "" },
                    isSelected = selectedPackage.isEmpty(),
                    title = stringResource(R.string.external_equalizer_default),
                    subtitle = stringResource(R.string.external_equalizer_default_summary),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                )
                availableApps.forEach { app ->
                    DialogListItemWithRadio(
                        color = playerColorScheme.primary,
                        onClick = { selectedPackage = app.packageName },
                        isSelected = selectedPackage.equals(app.packageName, ignoreCase = true),
                        title = app.label,
                        subtitle = app.packageName,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedPackage) },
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

private data class EqualizerMenuAction(
    val title: String,
    @param:DrawableRes val iconRes: Int,
    val enabled: Boolean = true,
    val isChecked: Boolean = false,
    val isDangerous: Boolean = false,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EqualizerMenuBottomSheet(
    actions: List<EqualizerMenuAction>,
    playerColorScheme: PlayerColorScheme,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val bottomCorner = if (isPreview || context.isTablet()) 0.dp else Preferences.bottomSheetCornerRadius.dp
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        tonalElevation = 0.dp,
        properties = rememberHostModalBottomSheetProperties()
    ) {
        SyncDialogSystemBarsEffect()

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = playerColorScheme.surface,
            border = BorderStroke(4.dp, playerColorScheme.primary),
            shape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = bottomCorner,
                bottomEnd = bottomCorner
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BottomSheetDefaults.DragHandle(
                    color = playerColorScheme.primary
                )

                Text(
                    text = stringResource(R.string.menu_label),
                    style = MaterialTheme.typography.headlineMediumEmphasized.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = playerColorScheme.primary,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp)
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gridItems(
                        items = actions,
                        key = { it.title },
                        contentType = { "eq_menu_action" }
                    ) { action ->
                        val baseColor = playerColorScheme.primary
                        val containerColor = when {
                            action.isChecked && action.enabled -> playerColorScheme.primary
                            action.isChecked -> playerColorScheme.primary.copy(alpha = 0.38f)
                            else -> playerColorScheme.primary.copy(alpha = 0.12f)
                        }
                        val iconTint = when {
                            action.isChecked -> playerColorScheme.surface
                            action.enabled -> baseColor
                            else -> baseColor.copy(alpha = 0.38f)
                        }
                        val labelColor = if (action.enabled) {
                            baseColor
                        } else {
                            baseColor.copy(alpha = 0.38f)
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    enabled = action.enabled,
                                    onClick = {
                                        onDismiss()
                                        action.onClick()
                                    }
                                )
                                .padding(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = containerColor,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(action.iconRes),
                                        contentDescription = action.title,
                                        tint = iconTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Text(
                                text = action.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = labelColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
