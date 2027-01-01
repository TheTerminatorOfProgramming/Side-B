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

@file:SuppressLint("LocalContextGetResourceValueCall")
package com.ttop.audiodeck.ui.screen.lyrics

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Surface
import com.ttop.audiodeck.ui.component.compose.rememberHostModalBottomSheetProperties
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import com.ttop.audiodeck.ui.component.compose.rememberDeviceBottomCornerRadius
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.data.local.lyrics.lrc.LrcTapSyncEngine
import com.ttop.audiodeck.data.local.lyrics.lrc.TapSyncSession
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.lyrics.LyricsMode
import com.ttop.audiodeck.data.model.lyrics.LyricsSource
import com.ttop.audiodeck.data.model.lyrics.RawLyrics
import com.ttop.audiodeck.data.model.network.NetworkFeature
import com.ttop.audiodeck.extensions.media.isArtistNameUnknown
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.webSearch
import com.ttop.audiodeck.ui.component.compose.ButtonGroup
import com.ttop.audiodeck.ui.component.compose.ObserveAsEvent
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import androidx.compose.material3.ToggleButtonDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinActivityViewModel
import kotlin.time.Duration.Companion.milliseconds

private val SnapshotMapSaver = Saver<SnapshotStateMap<LyricsSource, String>, Bundle>(
    save = { map ->
        Bundle().also { bundle ->
            map.forEach { (key, value) -> bundle.putString(key.name, value) }
        }
    },
    restore = { bundle ->
        mutableStateMapOf<LyricsSource, String>().also { map ->
            for (key in bundle.keySet()) {
                val source = LyricsSource.entries.firstOrNull { it.name == key }
                if (source != null) {
                    map[source] = bundle.getString(key).orEmpty()
                }
            }
        }
    }
)

private fun TextFieldState.setContent(content: String?) {
    edit { replace(0, length, content.orEmpty()) }
}

enum class LyricsEditorResult {
    NoChanges, Failed, Success
}

private enum class LyricsEditorWorkspaceMode {
    TextEditor,
    TapSyncStudio
}

@Immutable
sealed class LyricsEditorUiState(open val isLoading: Boolean) {
    data object Disposed : LyricsEditorUiState(false)
    data class Visible(
        override val isLoading: Boolean,
        val lyrics: Map<LyricsSource, RawLyrics?> = emptyMap()
    ) : LyricsEditorUiState(isLoading) {
        fun getLyricsContent(source: LyricsSource) = lyrics[source]?.lyrics.orEmpty()
    }
}

@Composable
fun LyricsEditorScreen(
    song: Song,
    viewModel: LyricsViewModel = koinActivityViewModel(),
    playerViewModel: PlayerViewModel = koinActivityViewModel(),
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(context)
    )

    val coroutineScope = rememberCoroutineScope()
    val textFieldState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }

    val permissionRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            onBackClick()
        }
    }

    LaunchedEffect(Unit) {
        delay(500.milliseconds)
        viewModel.preparePermissionRequest(song)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.disposeEditorContent()
        }
    }

    fun requestWritePermissions(uris: Collection<Uri>) {
        if (uris.isNotEmpty()) {
            val contentResolver = context.contentResolver
            val missingPerms = uris.filter { uri ->
                uri.authority == MediaStore.AUTHORITY &&
                    context.checkUriPermission(
                        uri,
                        Process.myPid(),
                        Process.myUid(),
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    ) != PackageManager.PERMISSION_GRANTED
            }
            if (missingPerms.isNotEmpty()) {
                runCatching {
                    val pendingIntent = MediaStore.createWriteRequest(contentResolver, missingPerms)
                    permissionRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                }.onFailure {
                    context.showToast(R.string.could_not_save_some_changes)
                }
            }
        }
    }

    var showNoConnectionDialog by rememberSaveable { mutableStateOf(false) }
    var showManualSearchDialog by rememberSaveable { mutableStateOf(false) }
    var showLyricsDownloadDialog by rememberSaveable { mutableStateOf(false) }
    var showLyricsSearchDialog by rememberSaveable { mutableStateOf(false) }
    var downloadedLyricsForSelector by rememberSaveable { mutableStateOf<RawLyrics.Remote?>(null) }

    ObserveAsEvent(viewModel.saveEvent) { saveResult ->
        val toastMessage = when (saveResult) {
            LyricsEditorResult.NoChanges -> context.getString(R.string.there_are_no_changes_to_save)
            LyricsEditorResult.Failed -> context.getString(R.string.could_not_save_some_changes)
            LyricsEditorResult.Success -> context.getString(R.string.changes_saved_successfully)
        }
        context.showToast(toastMessage)
    }

    val uiState by viewModel.lyricsEditorUiState.collectAsStateWithLifecycle()
    val editedContent = rememberSaveable(saver = SnapshotMapSaver) { mutableStateMapOf() }
    var selectedSource by rememberSaveable { mutableStateOf(LyricsSource.Embedded) }
    var workspaceMode by rememberSaveable { mutableStateOf(LyricsEditorWorkspaceMode.TextEditor) }
    var tapSyncSession by remember { mutableStateOf(TapSyncSession()) }
    val isFileSource by remember { derivedStateOf { selectedSource == LyricsSource.File } }

    fun setLyricsContent(content: String?) {
        val text = content.orEmpty()
        editedContent[selectedSource] = text
        textFieldState.setContent(text)
        if (workspaceMode == LyricsEditorWorkspaceMode.TapSyncStudio) {
            tapSyncSession = LrcTapSyncEngine.parseFromText(text)
        }
    }

    fun switchWorkspaceMode(target: LyricsEditorWorkspaceMode) {
        if (target == LyricsEditorWorkspaceMode.TapSyncStudio && isFileSource) return
        if (target == LyricsEditorWorkspaceMode.TapSyncStudio) {
            keyboardController?.hide()
            tapSyncSession = LrcTapSyncEngine.parseFromText(textFieldState.text.toString())
        }
        workspaceMode = target
    }

    LaunchedEffect(isFileSource) {
        if (isFileSource && workspaceMode == LyricsEditorWorkspaceMode.TapSyncStudio) {
            workspaceMode = LyricsEditorWorkspaceMode.TextEditor
        }
    }

    ObserveAsEvent(viewModel.downloadEvent) { downloadedLyrics ->
        if (downloadedLyrics.hasBoth) {
            downloadedLyricsForSelector = downloadedLyrics
        } else if (downloadedLyrics.hasPlain) {
            setLyricsContent(downloadedLyrics.plain?.lyrics)
        } else if (downloadedLyrics.hasSynced) {
            setLyricsContent(downloadedLyrics.synced?.lyrics)
        } else {
            showManualSearchDialog = true
        }
    }

    ObserveAsEvent(viewModel.permissionRequestEvent) { uris ->
        requestWritePermissions(uris)
    }

    LaunchedEffect(Unit) {
        viewModel.loadEditorContent(song)
    }

    val visibleLyrics = (uiState as? LyricsEditorUiState.Visible)
    LaunchedEffect(visibleLyrics?.lyrics, selectedSource) {
        if (!visibleLyrics?.lyrics.isNullOrEmpty()) {
            val content = editedContent.getOrPut(selectedSource) {
                visibleLyrics.getLyricsContent(selectedSource)
            }
            textFieldState.setContent(content)
            if (workspaceMode == LyricsEditorWorkspaceMode.TapSyncStudio) {
                tapSyncSession = LrcTapSyncEngine.parseFromText(content)
            }
        }
    }

    LaunchedEffect(textFieldState.text) {
        if (editedContent.containsKey(selectedSource)) {
            editedContent[selectedSource] = textFieldState.text.toString()
        }
    }

    if (downloadedLyricsForSelector != null) {
        LyricsSelectorDialog(
            onDismissRequest = { downloadedLyricsForSelector = null },
            onModeSelected = { mode ->
                val content = when (mode) {
                    LyricsMode.Plain -> downloadedLyricsForSelector?.plain?.lyrics
                    LyricsMode.Synced -> downloadedLyricsForSelector?.synced?.lyrics
                }
                setLyricsContent(content)
                downloadedLyricsForSelector = null
            },
            playerColorScheme = playerColorScheme
        )
    }

    if (showManualSearchDialog) {
        AlertDialog(
            onDismissRequest = { showManualSearchDialog = false },
            text = { Text(stringResource(R.string.cannot_download_lyrics)) },
            confirmButton = {
                Button(
                    onClick = {
                        context.openUrl(viewModel.getSearchUrl(song))
                        showManualSearchDialog = false
                    }
                ) {
                    Text(stringResource(R.string.yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualSearchDialog = false }) {
                    Text(stringResource(R.string.close_action))
                }
            }
        )
    }

    if (showNoConnectionDialog) {
        AlertDialog(
            onDismissRequest = { showNoConnectionDialog = false },
            text = { Text(stringResource(R.string.connection_unavailable)) },
            confirmButton = {
                Button(onClick = { showNoConnectionDialog = false }) {
                    Text(stringResource(R.string.close_action))
                }
            }
        )
    }

    if (showLyricsDownloadDialog) {
        LyricsSearchDialog(
            song = song,
            title = stringResource(R.string.download_lyrics),
            showProviders = true,
            playerColorScheme = playerColorScheme,
            onSearchClick = { title, artist, providers ->
                viewModel.downloadLyrics(song, title, artist, providers)
                showLyricsDownloadDialog = false
            },
            onDismissRequest = { showLyricsDownloadDialog = false }
        )
    }

    if (showLyricsSearchDialog) {
        LyricsSearchDialog(
            song = song,
            title = stringResource(R.string.search_lyrics),
            showProviders = false,
            onSearchClick = { title, artist, _ ->
                val searchSuffix = context.getString(R.string.lyrics).lowercase()
                if (artist.isArtistNameUnknown()) {
                    context.webSearch(title, searchSuffix)
                } else {
                    context.webSearch(title, artist, searchSuffix)
                }
                showLyricsSearchDialog = false
            },
            playerColorScheme = playerColorScheme,
            onDismissRequest = { showLyricsSearchDialog = false }
        )
    }

    fun saveContent() {
        viewModel.saveLyrics(song, editedContent.toMap())
    }

    fun downloadLyrics() {
        if (NetworkFeature.isOnline()) {
            showLyricsDownloadDialog = true
        } else {
            showNoConnectionDialog = true
        }
    }

    fun undoChanges() {
        (uiState as? LyricsEditorUiState.Visible)?.let { visibleState ->
            setLyricsContent(visibleState.getLyricsContent(selectedSource))
        }
    }

    fun selectAllText() {
        focusRequester.requestFocus()
        keyboardController?.show()
        textFieldState.edit {
            selectAll()
        }
    }

    fun pasteFromClipboard() {
        coroutineScope.launch {
            val currentEntry = clipboard.getClipEntry()
            if (currentEntry != null && currentEntry.clipData.itemCount > 0) {
                if (currentEntry.clipData.description.getMimeType(0) == "text/plain") {
                    textFieldState.edit {
                        replace(0, length, currentEntry.clipData.getItemAt(0).text)
                    }
                }
            }
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val editorTextFieldColors = lyricsEditorTextFieldColors(playerColorScheme)

    val buttonsOnTop = Preferences.bottomButtonsOnTop
    val effectiveTopPadding = if (buttonsOnTop) 88.dp else 16.dp
    val effectiveBottomPadding = if (buttonsOnTop) 16.dp else 88.dp

    var showLyricsMenuBottomSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = playerColorScheme.surface
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = effectiveTopPadding)
            ) {
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                        ) {
                            LyricsEditorHeader(
                                song = song,
                                playerColorScheme = playerColorScheme,
                                isLoading = uiState.isLoading
                            )

                            LyricsSourceSelector(
                                enabled = !uiState.isLoading,
                                selectedSource = selectedSource,
                                onSourceSelected = { selectedSource = it },
                                playerColorScheme = playerColorScheme,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!isFileSource) {
                                LyricsWorkspaceModeSelector(
                                    selectedMode = workspaceMode,
                                    enabled = !uiState.isLoading,
                                    playerColorScheme = playerColorScheme,
                                    onModeSelected = { switchWorkspaceMode(it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            LyricsFileNotice(
                                isFileSource = isFileSource,
                                playerColorScheme = playerColorScheme,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (workspaceMode == LyricsEditorWorkspaceMode.TapSyncStudio && !isFileSource) {
                            LyricsTapSyncStudio(
                                song = song,
                                session = tapSyncSession,
                                playerViewModel = playerViewModel,
                                playerColorScheme = playerColorScheme,
                                onSessionChange = { updated ->
                                    tapSyncSession = updated
                                    val exported = LrcTapSyncEngine.exportLrc(updated)
                                    editedContent[selectedSource] = exported
                                    textFieldState.setContent(exported)
                                },
                                onSwitchToTextEditor = {
                                    switchWorkspaceMode(LyricsEditorWorkspaceMode.TextEditor)
                                },
                                modifier = Modifier
                                    .weight(1.35f)
                                    .fillMaxHeight()
                            )
                        } else {
                            OutlinedTextField(
                                state = textFieldState,
                                readOnly = isFileSource,
                                placeholder = {
                                    Text(
                                        stringResource(R.string.write_lyrics_here),
                                        color = playerColorScheme.primary
                                    )
                                },
                                colors = editorTextFieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .focusRequester(focusRequester)
                            )
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 8.dp, bottom = effectiveBottomPadding)
                    ) {
                        LyricsEditorHeader(
                            song = song,
                            isLoading = uiState.isLoading,
                            playerColorScheme = playerColorScheme,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        LyricsSourceSelector(
                            enabled = !uiState.isLoading,
                            selectedSource = selectedSource,
                            onSourceSelected = { selectedSource = it },
                            playerColorScheme = playerColorScheme,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        if (!isFileSource) {
                            LyricsWorkspaceModeSelector(
                                selectedMode = workspaceMode,
                                enabled = !uiState.isLoading,
                                playerColorScheme = playerColorScheme,
                                onModeSelected = { switchWorkspaceMode(it) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        if (workspaceMode == LyricsEditorWorkspaceMode.TapSyncStudio && !isFileSource) {
                            LyricsTapSyncStudio(
                                song = song,
                                session = tapSyncSession,
                                playerViewModel = playerViewModel,
                                playerColorScheme = playerColorScheme,
                                onSessionChange = { updated ->
                                    tapSyncSession = updated
                                    val exported = LrcTapSyncEngine.exportLrc(updated)
                                    editedContent[selectedSource] = exported
                                    textFieldState.setContent(exported)
                                },
                                onSwitchToTextEditor = {
                                    switchWorkspaceMode(LyricsEditorWorkspaceMode.TextEditor)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        } else {
                            OutlinedTextField(
                                state = textFieldState,
                                readOnly = isFileSource,
                                placeholder = {
                                    Text(
                                        stringResource(R.string.write_lyrics_here),
                                        color = playerColorScheme.primary
                                    )
                                },
                                colors = editorTextFieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .focusRequester(focusRequester)
                            )
                        }

                        LyricsFileNotice(
                            isFileSource = isFileSource,
                            playerColorScheme = playerColorScheme,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            DetailFloatingBottomControls(
                isEmbedded = false,
                selectedCount = 0,
                allSelected = false,
                surfaceColor = playerColorScheme.surface,
                primaryColor = playerColorScheme.primary,
                bottomClearance = 0.dp,
                onNavigateUp = onBackClick,
                onClearSelection = {},
                onToggleSelectAll = {},
                onSelectionOverflowClick = {},
                onOverflowClick = { showLyricsMenuBottomSheet = true },
                overflowIconRes = R.drawable.ic_more_vert_24dp
            )
        }
    }

    if (showLyricsMenuBottomSheet) {
        LyricsEditorMenuBottomSheet(
            enabled = !uiState.isLoading && !isFileSource,
            surfaceColor = playerColorScheme.surface,
            primaryColor = playerColorScheme.primary,
            onSaveClick = { saveContent() },
            onDownloadClick = { downloadLyrics() },
            onSearchClick = { showLyricsSearchDialog = true },
            onPasteClick = { pasteFromClipboard() },
            onSelectAllClick = { selectAllText() },
            onUndoChangesClick = { undoChanges() },
            onDismiss = { showLyricsMenuBottomSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsEditorMenuBottomSheet(
    enabled: Boolean,
    surfaceColor: Color,
    primaryColor: Color,
    onSaveClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onSearchClick: () -> Unit,
    onPasteClick: () -> Unit,
    onSelectAllClick: () -> Unit,
    onUndoChangesClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bottomCorner = rememberDeviceBottomCornerRadius(context)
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
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = surfaceColor,
            border = BorderStroke(4.dp, primaryColor),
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
                    .padding(bottom = 24.dp)
            ) {
                BottomSheetDefaults.DragHandle(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = primaryColor
                )

                Text(
                    text = stringResource(R.string.menu_label),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Save
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled) {
                                onSaveClick()
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_save_24dp),
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.action_save),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor
                        )
                    }

                    // Download Lyrics
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled) {
                                onDownloadClick()
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_download_24dp),
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.download_lyrics),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor
                        )
                    }

                    // Search Lyrics
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSearchClick()
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search_24dp),
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.search_lyrics),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor
                        )
                    }

                    // Paste
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onPasteClick()
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_content_paste_24dp),
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(android.R.string.paste),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor
                        )
                    }

                    // Select All
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectAllClick()
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_select_all_24dp),
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.select_all_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor
                        )
                    }

                    // Undo Changes
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onUndoChangesClick()
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_restart_alt_24dp),
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.undo_changes),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsWorkspaceModeSelector(
    selectedMode: LyricsEditorWorkspaceMode,
    enabled: Boolean,
    playerColorScheme: PlayerColorScheme,
    onModeSelected: (LyricsEditorWorkspaceMode) -> Unit,
    modifier: Modifier = Modifier
) {
    ButtonGroup(
        onSelected = onModeSelected,
        buttonItems = LyricsEditorWorkspaceMode.entries,
        buttonStateResolver = { mode -> mode == selectedMode },
        buttonTextResolver = { mode ->
            when (mode) {
                LyricsEditorWorkspaceMode.TextEditor -> stringResource(R.string.lyrics_editor_mode_text)
                LyricsEditorWorkspaceMode.TapSyncStudio -> stringResource(R.string.lyrics_editor_mode_tap_sync)
            }
        },
        buttonIconResolver = { mode, _ ->
            when (mode) {
                LyricsEditorWorkspaceMode.TextEditor -> painterResource(R.drawable.ic_edit_24dp)
                LyricsEditorWorkspaceMode.TapSyncStudio -> painterResource(R.drawable.ic_timer_24dp)
            }
        },
        enabled = enabled,
        borderColor = playerColorScheme.surface,
        buttonColors = ToggleButtonDefaults.colors(
            containerColor = playerColorScheme.surface,
            contentColor = playerColorScheme.primary,
            disabledContainerColor = playerColorScheme.primary,
            disabledContentColor = playerColorScheme.primary,
            checkedContainerColor = playerColorScheme.primary,
            checkedContentColor = playerColorScheme.surface,
        ),
        modifier = modifier
    )
}

