/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.screen.backup

import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ShareCompat
import androidx.core.content.pm.PackageInfoCompat
import androidx.documentfile.provider.DocumentFile
import com.ttop.audiodeck.App
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.backup.BackupComponent
import com.ttop.audiodeck.data.local.backup.BackupContent
import com.ttop.audiodeck.data.local.backup.BackupFile
import com.ttop.audiodeck.data.local.backup.BackupFileWithMetadata
import com.ttop.audiodeck.data.local.backup.BackupMetadata
import com.ttop.audiodeck.extensions.files.asReadableFileSize
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.toChooser
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.extensions.utilities.dateStr
import com.ttop.audiodeck.ui.component.base.AbsThemeActivity
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithCheckBox
import com.ttop.audiodeck.ui.component.compose.EmptyView
import com.ttop.audiodeck.ui.component.compose.EmptyViewColors
import com.ttop.audiodeck.ui.component.compose.EmptyViewDefaults
import com.ttop.audiodeck.ui.component.compose.ObserveAsEvent
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.compose.viewmodel.koinActivityViewModel
import kotlin.getValue

@StringRes
private fun BackupContent.titleRes(): Int = when (this) {
    BackupContent.Settings -> R.string.backup_content_settings
    BackupContent.Equalizer -> R.string.backup_content_equalizer
    BackupContent.Lyrics -> R.string.backup_content_lyrics
    BackupContent.PlayInfo -> R.string.backup_content_play_info
    BackupContent.ArtistImages -> R.string.backup_content_artist_images
    BackupContent.Playlists -> R.string.backup_content_playlists
}

class BackupActivity : AbsThemeActivity() {

    private val viewModel: BackupViewModel by viewModel()

    val sharedPreferences: SharedPreferences by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SideBTheme {
                BackupScreen(
                    onBack = { finish() }
                )
            }
        }
        handleIntent()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent = this.intent) {
        if (intent.action == Intent.ACTION_VIEW) {
            viewModel.loadBackupInfo(intent.data)
            this.intent = Intent()
        }
    }

    @Composable
    private fun BackupScreen(
        onBack: () -> Unit,
        viewModel: BackupViewModel = koinActivityViewModel(),
    ) {
        val context = LocalContext.current
        val activity = LocalActivity.current
        val state by viewModel.state.collectAsStateWithLifecycle()

        var showCreateBackupDialog by rememberSaveable { mutableStateOf(false) }
        var showRestartDialog by rememberSaveable { mutableStateOf(false) }
        val backupToDelete by viewModel.backupToDelete.collectAsStateWithLifecycle()
        val backupToRestore by viewModel.backupToRestore.collectAsStateWithLifecycle()

        val backupDirectory by viewModel.backupDirectory.collectAsStateWithLifecycle()
        val canCreateBackup = backupDirectory != Uri.EMPTY

        val folderPickerLauncher = rememberLauncherForActivityResult(OpenDocumentTree()) { uri ->
            viewModel.setBackupDirectory(uri)
        }

        val manualPickerLauncher = rememberLauncherForActivityResult(OpenDocument()) { uri ->
            viewModel.loadBackupInfo(uri)
        }

        fun openBackupFile() {
            manualPickerLauncher.launch(arrayOf(BackupComponent.BACKUP_MIME_TYPE))
        }

        @SuppressLint("LocalContextGetResourceValueCall")
        fun shareBackupFile(backupFileUri: Uri) {
            val shareIntent = ShareCompat.IntentBuilder(context)
                .setType(BackupComponent.BACKUP_MIME_TYPE)
                .setStream(backupFileUri)
                .intent
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(
                shareIntent.toChooser(context.getString(R.string.share_profiles))
            )
        }

        ObserveAsEvent(viewModel.backupInfoEvent) { backupFileWithMetadata ->
            if (backupFileWithMetadata != null) {
                viewModel.setBackupToRestore(backupFileWithMetadata)
            } else {
                context.showToast(R.string.could_not_restore_data)
            }
        }

        ObserveAsEvent(viewModel.createBackupEvent) { success ->
            if (success) context.showToast(R.string.backup_successful)
            else context.showToast(R.string.backup_failed)
        }

        ObserveAsEvent(viewModel.restoreBackupEvent) { success ->
            if (success) showRestartDialog = true
            else context.showToast(R.string.could_not_restore_data)
        }

        ObserveAsEvent(viewModel.shareBackupEvent) { shareUri ->
            if (shareUri != null) shareBackupFile(shareUri)
            else context.showToast(R.string.cannot_share_this_backup)
        }

        ObserveAsEvent(viewModel.deleteBackupEvent) { success ->
            if (success) context.showToast(R.string.backup_deleted_successfully)
            else context.showToast(R.string.could_not_delete_backup)
        }

        if (showRestartDialog) {
            AlertDialog(
                containerColor = Color(LocalContext.current.surfaceColor()),
                onDismissRequest = { showRestartDialog = false },
                title = {
                    Text(
                        text = stringResource(R.string.data_restored_successfully),
                        color = Color(LocalContext.current.primaryColor())
                    )
                },
                text = { Text(text = stringResource(R.string.restart_app_message), color = Color(LocalContext.current.primaryColor())) },
                confirmButton = {
                    Button(
                        onClick = {
                            showRestartDialog = false
                            activity?.let { App.restart(it) }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(LocalContext.current.primaryColor()),
                            contentColor = Color(LocalContext.current.surfaceColor()),
                        ),
                    ) {
                        Text(text = stringResource(android.R.string.ok))
                    }
                },
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                )
            )
        }

        if (showCreateBackupDialog) {
            CreateBackupDialog(
                onDismiss = { showCreateBackupDialog = false },
                onConfirm = { name, contents ->
                    showCreateBackupDialog = false
                    viewModel.createBackup(name, contents)
                }
            )
        }

        backupToDelete?.let {
            AlertDialog(
                onDismissRequest = { viewModel.setBackupToDelete(null) },
                text = { Text(text = stringResource(R.string.confirm_delete_backup)) },
                containerColor = Color(LocalContext.current.surfaceColor()),
                titleContentColor = Color(LocalContext.current.primaryColor()),
                textContentColor = Color(LocalContext.current.primaryColor()),
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteBackup(it)
                            viewModel.setBackupToDelete(null)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(LocalContext.current.primaryColor()),
                            contentColor = Color(LocalContext.current.surfaceColor()),
                        )
                    ) {
                        Text(text = stringResource(R.string.yes))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.setBackupToDelete(null) }) {
                        Text(
                            text = stringResource(R.string.no),
                            color = Color(LocalContext.current.primaryColor())
                        )
                    }
                }
            )
        }

        backupToRestore?.let { backupFileWithMetadata ->
            RestoreContentDialog(
                onDismiss = { viewModel.setBackupToRestore(null) },
                onConfirm = { selectedContent ->
                    viewModel.restoreBackup(backupFileWithMetadata.uri, selectedContent)
                    viewModel.setBackupToRestore(null)
                },
                backupFileWithMetadata = backupFileWithMetadata
            )
        }

        val buttonsOnTop = Preferences.bottomButtonsOnTop
        val effectiveTopPadding = if (buttonsOnTop) 88.dp else 16.dp
        val effectiveBottomPadding = if (buttonsOnTop) 16.dp else 88.dp

        Scaffold(
            containerColor = Color(context.surfaceColor()),
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Top
            )
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Color(context.surfaceColor()))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = effectiveTopPadding)
                ) {
                    val primaryColor = Color(context.primaryColor())
                    val surfaceColor = Color(context.surfaceColor())
                    val backupFolderLabel = remember(backupDirectory) {
                        if (backupDirectory == Uri.EMPTY) {
                            null
                        } else {
                            runCatching {
                                DocumentFile.fromTreeUri(context, backupDirectory)?.name
                                    ?.takeIf { it.isNotBlank() }
                                    ?: DocumentsContract.getTreeDocumentId(backupDirectory)
                                        .substringAfterLast(':')
                                        .ifBlank { null }
                            }.getOrNull()
                        }
                    }

                    Text(
                        text = stringResource(R.string.backup_restore_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )

                    backupFolderLabel?.let { folderName ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { folderPickerLauncher.launch(null) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_folder_24dp),
                                contentDescription = stringResource(R.string.select_backup_folder),
                                tint = primaryColor.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = folderName,
                                style = MaterialTheme.typography.bodySmall,
                                color = primaryColor.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HeaderButtonGroup(
                        canCreateBackup = canCreateBackup,
                        onCreateBackup = { showCreateBackupDialog = true },
                        onImportBackup = { openBackupFile() },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    when (val currentState = state) {
                        is BackupsState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                CircularWavyProgressIndicator(
                                    color = primaryColor,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }

                        is BackupsState.NoFolderSelected -> {
                            EmptyView(
                                icon = painterResource(R.drawable.ic_folder_off_24dp),
                                title = stringResource(R.string.no_backup_folder_selected),
                                button = {
                                    Button(
                                        onClick = { folderPickerLauncher.launch(null) },
                                        colors = ButtonColors(
                                            containerColor = primaryColor,
                                            contentColor = surfaceColor,
                                            disabledContainerColor = primaryColor.copy(0.5f),
                                            disabledContentColor = surfaceColor.copy(0.5f),
                                        )
                                    ) {
                                        Text(text = stringResource(R.string.select_backup_folder))
                                    }
                                },
                                colors = EmptyViewColors(
                                    iconColor = surfaceColor,
                                    iconContainerColor = primaryColor,
                                    titleColor = primaryColor,
                                    textColor = primaryColor
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = effectiveBottomPadding)
                            )
                        }

                        is BackupsState.Success -> {
                            if (currentState.backups.isEmpty()) {
                                if (currentState.isInBackupOperation) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(bottom = effectiveBottomPadding),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = primaryColor)
                                    }
                                } else {
                                    EmptyView(
                                        icon = painterResource(R.drawable.ic_folder_off_24dp),
                                        title = stringResource(R.string.no_backups_found),
                                        button = {
                                            OutlinedButton(
                                                onClick = { folderPickerLauncher.launch(null) },
                                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = primaryColor
                                                )
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_folder_24dp),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                                Text(text = stringResource(R.string.change_backup_folder))
                                            }
                                        },
                                        colors = EmptyViewColors(
                                            iconColor = surfaceColor,
                                            iconContainerColor = primaryColor,
                                            titleColor = primaryColor,
                                            textColor = primaryColor
                                        ),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(bottom = effectiveBottomPadding)
                                    )
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 8.dp,
                                        bottom = effectiveBottomPadding
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    item {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .padding(bottom = 8.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.backup_recent_list),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = primaryColor,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (currentState.isInBackupOperation) {
                                                CircularProgressIndicator(
                                                    color = primaryColor,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    itemsIndexed(
                                        items = currentState.backups,
                                        key = { _, item -> item.uri.toString() }
                                    ) { index, backup ->
                                        BackupItem(
                                            onClick = { viewModel.loadBackupInfo(backup.uri) },
                                            onShareClick = { viewModel.shareBackup(backup) },
                                            onDeleteClick = { viewModel.setBackupToDelete(backup) },
                                            backup = backup,
                                            shapes = ListItemDefaults.segmentedShapes(index, currentState.backups.size)
                                        )
                                    }
                                }
                            }
                        }

                        is BackupsState.Error -> {
                            EmptyView(
                                icon = painterResource(R.drawable.ic_error_24dp),
                                title = currentState.message
                                    ?: stringResource(R.string.an_unexpected_error_occurred),
                                colors = EmptyViewDefaults.defaultColors(
                                    iconColor = MaterialTheme.colorScheme.error,
                                    iconContainerColor = MaterialTheme.colorScheme.errorContainer
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = effectiveBottomPadding)
                            )
                        }
                    }
                }

                DetailFloatingBottomControls(
                    isEmbedded = false,
                    selectedCount = 0,
                    allSelected = false,
                    surfaceColor = Color(context.surfaceColor()),
                    primaryColor = Color(context.primaryColor()),
                    bottomClearance = 0.dp,
                    onNavigateUp = onBack,
                    onClearSelection = {},
                    onToggleSelectAll = {},
                    onSelectionOverflowClick = {},
                    onOverflowClick = { folderPickerLauncher.launch(null) },
                    overflowIconRes = R.drawable.ic_folder_24dp
                )
            }
        }
    }

    @Composable
    private fun BackupItem(
        onClick: () -> Unit,
        onShareClick: () -> Unit,
        onDeleteClick: () -> Unit,
        shapes: ListItemShapes,
        backup: BackupFile,
        modifier: Modifier = Modifier
    ) {
        SegmentedListItem(
            shapes = shapes,
            onClick = onClick,
            colors = ListItemDefaults.segmentedColors(
                containerColor = Color(LocalContext.current.primaryColor()),
                selectedContainerColor = Color(LocalContext.current.surfaceColor())
            ),
            supportingContent = {
                Text(
                    text = buildInfoString(
                        LocalContext.current.dateStr(backup.lastModified),
                        backup.size.asReadableFileSize()
                    ),
                    color = Color(LocalContext.current.surfaceColor())
                )
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShareClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_share_24dp),
                            tint = Color(LocalContext.current.surfaceColor()),
                            contentDescription = stringResource(R.string.share_backup)
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_24dp),
                            tint = Color(LocalContext.current.surfaceColor()),
                            contentDescription = stringResource(R.string.delete_action)
                        )
                    }
                }
            },
            contentPadding = PaddingValues(start = 16.dp, end = 8.dp) +
                    PaddingValues(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
        ) {
            Text(
                text = backup.name,
                color = Color(LocalContext.current.surfaceColor()),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
        }
    }

    @Composable
    private fun HeaderButtonGroup(
        canCreateBackup: Boolean,
        onCreateBackup: () -> Unit,
        onImportBackup: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val createInteractionSource = remember { MutableInteractionSource() }
        val importInteractionSource = remember { MutableInteractionSource() }

        val isCreatePressed by createInteractionSource.collectIsPressedAsState()
        val isImportPressed by importInteractionSource.collectIsPressedAsState()

        val createWeight by animateFloatAsState(
            targetValue = when {
                isCreatePressed -> 0.55f
                isImportPressed -> 0.45f
                else -> 0.5f
            },
            label = "create_button_weight"
        )

        val importWeight by animateFloatAsState(
            targetValue = when {
                isImportPressed -> 0.55f
                isCreatePressed -> 0.45f
                else -> 0.5f
            },
            label = "import_button_weight"
        )

        val primaryColor = Color(LocalContext.current.primaryColor())
        val surfaceColor = Color(LocalContext.current.surfaceColor())

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier.padding(vertical = 16.dp)
        ) {
            Button(
                onClick = onCreateBackup,
                interactionSource = createInteractionSource,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding +
                        PaddingValues(vertical = 8.dp),
                colors = ButtonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor,
                    disabledContainerColor = primaryColor.copy(0.5f),
                    disabledContentColor = surfaceColor.copy(0.5f),
                ),
                enabled = canCreateBackup,
                modifier = Modifier.weight(createWeight)
            ) {
                Icon(painterResource(R.drawable.ic_add_24dp), null)
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(
                    text = stringResource(R.string.create_new_backup),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onImportBackup,
                interactionSource = importInteractionSource,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding +
                        PaddingValues(vertical = 8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                colors = ButtonColors(
                    containerColor = primaryColor.copy(alpha = 0.12f),
                    contentColor = primaryColor,
                    disabledContainerColor = primaryColor.copy(alpha = 0.06f),
                    disabledContentColor = primaryColor.copy(alpha = 0.5f),
                ),
                modifier = Modifier.weight(importWeight)
            ) {
                Icon(painterResource(R.drawable.ic_file_open_24dp), null)
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(
                    text = stringResource(R.string.open_backup),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1
                )
            }
        }
    }

    @Composable
    private fun CreateBackupDialog(
        onDismiss: () -> Unit,
        onConfirm: (String, List<BackupContent>) -> Unit
    ) {
        val maxLength = 30
        var name by rememberSaveable { mutableStateOf("") }
        SelectContentDialog(
            onDismiss = onDismiss,
            onConfirm = { onConfirm(name, it) },
            title = stringResource(R.string.select_content_to_backup),
            confirmEnabled = name.length <= maxLength,
            message = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(LocalContext.current.primaryColor()),
                        focusedTextColor = Color(LocalContext.current.primaryColor()),
                        focusedLabelColor = Color(LocalContext.current.primaryColor()),
                        focusedPrefixColor = Color(LocalContext.current.primaryColor()),
                        focusedSuffixColor = Color(LocalContext.current.primaryColor()),
                        unfocusedBorderColor = Color(LocalContext.current.primaryColor()),
                        unfocusedTextColor = Color(LocalContext.current.primaryColor()),
                        unfocusedLabelColor = Color(LocalContext.current.primaryColor()),
                        unfocusedPrefixColor = Color(LocalContext.current.primaryColor()),
                        unfocusedSuffixColor = Color(LocalContext.current.primaryColor()),
                    ),
                    label = { Text(stringResource(R.string.backup_file_name)) },
                    isError = name.length > maxLength,
                    suffix = { Text("${name.length}/$maxLength") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }
        )
    }

    @Composable
    private fun RestoreContentDialog(
        onDismiss: () -> Unit,
        onConfirm: (List<BackupContent>) -> Unit,
        backupFileWithMetadata: BackupFileWithMetadata,
    ) {
        val availableContents = backupFileWithMetadata.metadata.contents
            .ifEmpty { BackupContent.entries.toList() }

        SelectContentDialog(
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            title = stringResource(R.string.select_content_to_restore),
            contents = availableContents,
            message = {
                BackupMetadataInfo(backupFileWithMetadata.metadata)
            }
        )
    }

    @Composable
    private fun SelectContentDialog(
        onConfirm: (List<BackupContent>) -> Unit,
        onDismiss: () -> Unit,
        title: String,
        contents: List<BackupContent> = BackupContent.entries.toList(),
        confirmEnabled: Boolean = true,
        message: @Composable (() -> Unit)? = null
    ) {
        var selectedNames by rememberSaveable(contents) {
            mutableStateOf(contents.map { it.name })
        }
        val selectedContent = remember(contents, selectedNames) {
            contents.filter { it.name in selectedNames }
        }

        AlertDialog(
            containerColor = Color(LocalContext.current.surfaceColor()),
            title = {
                Text(text = title,
                    color = Color(LocalContext.current.primaryColor())
                )},
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (message != null) {
                        item { message() }
                    }

                    items(contents) { content ->
                        val isChecked = content.name in selectedNames
                        DialogListItemWithCheckBox(
                            title = stringResource(content.titleRes()),
                            colors = CheckboxColors(
                                checkedCheckmarkColor = Color(LocalContext.current.surfaceColor()),
                                uncheckedCheckmarkColor = Color.Transparent,
                                disabledCheckmarkColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                                checkedBoxColor = Color(LocalContext.current.primaryColor()),
                                uncheckedBoxColor = Color.Transparent,
                                disabledCheckedBoxColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                                disabledUncheckedBoxColor = Color.Transparent,
                                disabledIndeterminateBoxColor = Color(LocalContext.current.primaryColor()),
                                checkedBorderColor = Color(LocalContext.current.primaryColor()),
                                uncheckedBorderColor = Color(LocalContext.current.primaryColor()),
                                disabledBorderColor = Color(LocalContext.current.primaryColor()),
                                disabledUncheckedBorderColor = Color(LocalContext.current.primaryColor()),
                                disabledIndeterminateBorderColor = Color(LocalContext.current.primaryColor()),
                            ),
                            onClick = {
                                selectedNames = if (isChecked) {
                                    selectedNames - content.name
                                } else {
                                    selectedNames + content.name
                                }
                            },
                            isSelected = isChecked,
                            contentPadding = PaddingValues(
                                horizontal = 8.dp,
                                vertical = 12.dp
                            ),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onConfirm(selectedContent) },
                    enabled = confirmEnabled && selectedContent.isNotEmpty()
                ) {
                    Text(text = stringResource(android.R.string.ok),
                        color = Color(LocalContext.current.surfaceColor()))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(android.R.string.cancel),
                        color = Color(LocalContext.current.primaryColor()))
                }
            },
            onDismissRequest = onDismiss
        )
    }

    @Composable
    private fun BackupMetadataInfo(
        metadata: BackupMetadata,
        modifier: Modifier = Modifier
    ) {
        val context = LocalContext.current
        val packageInfo = remember {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        val currentAppVersionCode = remember {
            PackageInfoCompat.getLongVersionCode(packageInfo)
        }

        val isLegacy = metadata.backupVersion == BackupComponent.FIRST_BACKUP_VERSION
        val isIncompatibleSchema = metadata.databaseVersion != BackupComponent.CURRENT_DB_VERSION
        val isNewerApp = metadata.appVersionCode > currentAppVersionCode

        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!metadata.appVersionName.isNullOrEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(LocalContext.current.primaryColor())
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MetadataRow(
                            label = stringResource(R.string.backup_app_version),
                            value = metadata.appVersionName
                        )
                    }
                }
            }

            if (isLegacy) {
                MetadataWarning(
                    text = stringResource(R.string.backup_warning_legacy_format),
                    containerColor = Color(LocalContext.current.primaryColor()),
                    contentColor = Color(LocalContext.current.surfaceColor())
                )
            }

            if (isIncompatibleSchema) {
                MetadataWarning(
                    text = stringResource(R.string.backup_warning_database_ver),
                    containerColor = Color(LocalContext.current.primaryColor()),
                    contentColor = Color(LocalContext.current.surfaceColor())
                )
            }

            if (metadata.isNewerFormat) {
                MetadataWarning(
                    text = stringResource(R.string.backup_warning_ver_newer),
                    containerColor = Color(LocalContext.current.primaryColor()),
                    contentColor = Color(LocalContext.current.surfaceColor())
                )
            }

            if (isNewerApp) {
                MetadataWarning(
                    text = stringResource(R.string.backup_warning_app_ver_newer),
                    containerColor = Color(LocalContext.current.primaryColor()),
                    contentColor = Color(LocalContext.current.surfaceColor())
                )
            }
        }
    }

    @Composable
    private fun MetadataRow(
        label: String,
        value: String
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(LocalContext.current.surfaceColor())
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color(LocalContext.current.surfaceColor())
            )
        }
    }

    @Composable
    private fun MetadataWarning(
        text: String,
        containerColor: Color,
        contentColor: Color
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = containerColor,
                contentColor = contentColor,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_error_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
