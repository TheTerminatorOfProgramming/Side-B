/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.dialogs.library

import android.app.Dialog
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.library.BrowsableSubfolder
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.local.library.LibraryIdGenerator
import com.ttop.audiodeck.data.local.room.LibraryFolderEntity
import com.ttop.audiodeck.extensions.extraNotNull
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.SideBTheme
import java.util.Locale
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/**
 * SAF-backed music folder picker bottom sheet for Side-B's custom library scanner.
 */
class LibraryFoldersDialog : BottomSheetDialogFragment() {

    private val libraryScanner: CustomLibraryScanner by inject()
    private lateinit var openDocumentTreeLauncher: ActivityResultLauncher<Uri?>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openDocumentTreeLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocumentTree()
        ) { treeUri ->
            if (treeUri != null) {
                lifecycleScope.launch(IO) {
                    libraryScanner.addFolder(treeUri)
                }
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val folders by libraryScanner.getFoldersFlow().collectAsStateWithLifecycle(initialValue = emptyList())
                val excludedFolders by libraryScanner.getExcludedFoldersFlow().collectAsStateWithLifecycle(initialValue = emptyList())
                val scanState by libraryScanner.scanState.collectAsStateWithLifecycle()
                val primaryColor = Color(context.primaryColor())
                val surfaceColor = Color(context.surfaceColor())
                val coroutineScope = rememberCoroutineScope()

                SideBTheme {
                    ShuffleBottomSheetDialogSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.choose_library_folders_title),
                                color = primaryColor,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )

                            if (scanState.isScanning) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (scanState.totalDiscovered > 0) {
                                        Text(
                                            text = stringResource(
                                                R.string.scanning_library_progress,
                                                scanState.scannedCount,
                                                scanState.totalDiscovered
                                            ),
                                            color = primaryColor,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        LinearProgressIndicator(
                                            progress = {
                                                (scanState.scannedCount.toFloat() / scanState.totalDiscovered.toFloat())
                                                    .coerceIn(0f, 1f)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = primaryColor
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = primaryColor
                                        )
                                    }
                                }
                            }

                            if (folders.isEmpty() && excludedFolders.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.library_folders_empty_summary),
                                    color = primaryColor.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 460.dp)
                                        .wrapContentHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (folders.isEmpty()) {
                                        item(key = "empty_folders_hint") {
                                            Text(
                                                text = stringResource(R.string.library_folders_empty_summary),
                                                color = primaryColor.copy(alpha = 0.75f),
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    } else {
                                        items(folders, key = { it.treeUri }) { folder ->
                                            FolderRow(
                                                folder = folder,
                                                primaryColor = primaryColor,
                                                isScanning = scanState.isScanning,
                                                onClick = { showRemoveDialog(folder.treeUri) },
                                                onExcludeSubfolder = { showSubfolderExcludeDialog(folder.treeUri) },
                                                onUpgradeFullAccess = {
                                                    openDocumentTreeLauncher.launch(buildInitialMusicTreeUri())
                                                }
                                            )
                                        }
                                    }

                                    item(key = "excluded_folders_header") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HorizontalDivider(color = primaryColor.copy(alpha = 0.16f))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.excluded_folders_title),
                                                    color = primaryColor,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (excludedFolders.isNotEmpty()) {
                                                    TextButton(
                                                        onClick = { showClearExcludedDialog() },
                                                        enabled = !scanState.isScanning,
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.clear_action),
                                                            color = if (!scanState.isScanning) {
                                                                primaryColor
                                                            } else {
                                                                primaryColor.copy(alpha = 0.5f)
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                            if (excludedFolders.isEmpty() && folders.isNotEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.excluded_folders_empty_hint),
                                                    color = primaryColor.copy(alpha = 0.72f),
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }

                                    items(excludedFolders, key = { "excluded_$it" }) { excludedPath ->
                                        ExcludedFolderRow(
                                            folderPath = excludedPath,
                                            primaryColor = primaryColor,
                                            enabled = !scanState.isScanning,
                                            onRemoveExclusion = {
                                                val name = LibraryIdGenerator.resolveDisplayNameFromVirtualPath(excludedPath)
                                                coroutineScope.launch(IO) {
                                                    libraryScanner.removeExcludedFolder(excludedPath)
                                                    withContext(Main) {
                                                        showToast(getString(R.string.folder_included_toast, name))
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    if (folders.isNotEmpty()) {
                                        item(key = "exclude_subfolder_cta") {
                                            OutlinedButton(
                                                onClick = {
                                                    showSubfolderExcludeDialog(folders.singleOrNull()?.treeUri)
                                                },
                                                enabled = !scanState.isScanning,
                                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .heightIn(min = 38.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_folder_off_24dp),
                                                    contentDescription = null,
                                                    tint = primaryColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.exclude_subfolder_action),
                                                    color = primaryColor,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { showClearDialog(folders) },
                                    enabled = folders.isNotEmpty() && !scanState.isScanning
                                ) {
                                    Text(
                                        text = stringResource(R.string.clear_action),
                                        color = if (folders.isNotEmpty() && !scanState.isScanning) {
                                            primaryColor
                                        } else {
                                            primaryColor.copy(alpha = 0.5f)
                                        },
                                    )
                                }

                                Button(
                                    onClick = { openDocumentTreeLauncher.launch(null) },
                                    enabled = !scanState.isScanning,
                                    modifier = Modifier.wrapContentWidth(),
                                    colors = ButtonColors(
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor,
                                        disabledContainerColor = primaryColor.copy(0.5f),
                                        disabledContentColor = surfaceColor.copy(0.5f),
                                    )
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_add_24dp),
                                        contentDescription = null,
                                        tint = surfaceColor
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.add_directory),
                                        color = surfaceColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private fun showRemoveDialog(treeUri: String) {
        LibraryFolderRemoveDialog.newInstance(treeUri)
            .show(childFragmentManager, "REMOVE_DIALOG")
    }

    private fun showClearDialog(folders: List<LibraryFolderEntity>) {
        if (folders.isEmpty()) return
        LibraryFolderClearDialog.newInstance()
            .show(childFragmentManager, "CLEAR_DIALOG")
    }

    private fun showSubfolderExcludeDialog(initialTreeUri: String?) {
        LibrarySubfolderExcludeDialog.newInstance(initialTreeUri)
            .show(childFragmentManager, "EXCLUDE_SUBFOLDER_DIALOG")
    }

    private fun showClearExcludedDialog() {
        LibraryExcludedFoldersClearDialog.newInstance()
            .show(childFragmentManager, "CLEAR_EXCLUDED_DIALOG")
    }

    private fun buildInitialMusicTreeUri(): Uri? {
        return runCatching {
            DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                "primary:Music"
            )
        }.getOrNull()
    }
}

@Composable
private fun FolderRow(
    folder: LibraryFolderEntity,
    primaryColor: Color,
    isScanning: Boolean,
    onClick: () -> Unit,
    onExcludeSubfolder: () -> Unit,
    onUpgradeFullAccess: () -> Unit
) {
    val isDirectFolder = CustomLibraryScanner.isDirectFileFolderUri(folder.treeUri)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_folder_24dp),
                contentDescription = null,
                tint = primaryColor
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = folder.displayName,
                        color = primaryColor,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isDirectFolder) {
                        Text(
                            text = stringResource(R.string.library_folder_auto_added_badge),
                            color = primaryColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier
                                .background(
                                    color = primaryColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = folder.displayPath,
                    color = primaryColor.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onExcludeSubfolder,
                enabled = !isScanning
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_folder_off_24dp),
                    contentDescription = stringResource(R.string.exclude_subfolder_action),
                    tint = if (!isScanning) primaryColor else primaryColor.copy(alpha = 0.4f)
                )
            }
        }

        if (isDirectFolder) {
            Text(
                text = stringResource(R.string.library_folder_direct_access_hint),
                color = primaryColor.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 36.dp)
            )
            OutlinedButton(
                onClick = onUpgradeFullAccess,
                enabled = !isScanning,
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .padding(start = 36.dp)
                    .heightIn(min = 34.dp)
            ) {
                Text(
                    text = stringResource(R.string.library_folder_grant_full_access),
                    color = primaryColor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ExcludedFolderRow(
    folderPath: String,
    primaryColor: Color,
    enabled: Boolean,
    onRemoveExclusion: () -> Unit
) {
    val displayName = remember(folderPath) {
        LibraryIdGenerator.resolveDisplayNameFromVirtualPath(folderPath)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_folder_off_24dp),
            contentDescription = null,
            tint = primaryColor.copy(alpha = 0.8f)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                color = primaryColor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = folderPath,
                color = primaryColor.copy(alpha = 0.68f),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onRemoveExclusion,
            enabled = enabled
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close_24dp),
                contentDescription = stringResource(R.string.include_folder_action),
                tint = if (enabled) primaryColor else primaryColor.copy(alpha = 0.4f)
            )
        }
    }
}

private data class SubfolderBrowseNode(
    val folder: LibraryFolderEntity,
    val path: String,
    val documentId: String?,
    val label: String
)

class LibrarySubfolderExcludeDialog : BottomSheetDialogFragment() {

    private val libraryScanner: CustomLibraryScanner by inject()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val initialTreeUri = arguments?.getString(EXTRA_INITIAL_TREE_URI)
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val primaryColor = Color(context.primaryColor())
                val surfaceColor = Color(context.surfaceColor())
                val coroutineScope = rememberCoroutineScope()

                val folders by libraryScanner.getFoldersFlow().collectAsStateWithLifecycle(initialValue = emptyList())
                val excludedFolders by libraryScanner.getExcludedFoldersFlow().collectAsStateWithLifecycle(initialValue = emptyList())
                val scanState by libraryScanner.scanState.collectAsStateWithLifecycle()

                val excludedLowerSet = remember(excludedFolders) {
                    excludedFolders.mapTo(HashSet(excludedFolders.size)) {
                        CustomLibraryScanner.normalizeFolderPath(it).lowercase(Locale.ROOT)
                    }
                }

                var initialized by remember { mutableStateOf(false) }
                var browseStack by remember { mutableStateOf<List<SubfolderBrowseNode>>(emptyList()) }

                LaunchedEffect(folders) {
                    if (!initialized && folders.isNotEmpty()) {
                        val initialFolder = initialTreeUri?.let { uri ->
                            folders.firstOrNull { it.treeUri == uri }
                        } ?: folders.singleOrNull()
                        if (initialFolder != null) {
                            browseStack = listOf(
                                SubfolderBrowseNode(
                                    folder = initialFolder,
                                    path = initialFolder.displayPath,
                                    documentId = null,
                                    label = initialFolder.displayName
                                )
                            )
                        }
                        initialized = true
                    }
                }

                val currentNode = browseStack.lastOrNull()
                var subfolders by remember { mutableStateOf<List<BrowsableSubfolder>>(emptyList()) }
                var isLoading by remember { mutableStateOf(false) }

                LaunchedEffect(currentNode?.folder?.treeUri, currentNode?.path, currentNode?.documentId) {
                    if (currentNode == null) {
                        subfolders = emptyList()
                        isLoading = false
                    } else {
                        isLoading = true
                        subfolders = libraryScanner.listChildSubfolders(
                            folder = currentNode.folder,
                            parentVirtualPath = currentNode.path,
                            parentDocId = currentNode.documentId
                        )
                        isLoading = false
                    }
                }

                val canNavigateUp = browseStack.size > 1 ||
                    (browseStack.isNotEmpty() && initialTreeUri == null && folders.size > 1)

                SideBTheme {
                    ShuffleBottomSheetDialogSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.exclude_subfolders_title),
                                color = primaryColor,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )

                            if (currentNode != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = primaryColor.copy(alpha = 0.08f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (canNavigateUp) {
                                        IconButton(
                                            onClick = { browseStack = browseStack.dropLast(1) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_back_24dp),
                                                contentDescription = null,
                                                tint = primaryColor
                                            )
                                        }
                                    } else {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_folder_24dp),
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentNode.label,
                                            color = primaryColor,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = currentNode.path,
                                            color = primaryColor.copy(alpha = 0.7f),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.exclude_subfolders_select_root_hint),
                                    color = primaryColor.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 380.dp)
                            ) {
                                when {
                                    currentNode == null -> {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            items(folders, key = { it.treeUri }) { folder ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            browseStack = listOf(
                                                                SubfolderBrowseNode(
                                                                    folder = folder,
                                                                    path = folder.displayPath,
                                                                    documentId = null,
                                                                    label = folder.displayName
                                                                )
                                                            )
                                                        }
                                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_folder_24dp),
                                                        contentDescription = null,
                                                        tint = primaryColor
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = folder.displayName,
                                                            color = primaryColor,
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = folder.displayPath,
                                                            color = primaryColor.copy(alpha = 0.7f),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_arrow_forward_24dp),
                                                        contentDescription = null,
                                                        tint = primaryColor.copy(alpha = 0.7f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    isLoading -> {
                                        CircularProgressIndicator(
                                            color = primaryColor,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    }

                                    subfolders.isEmpty() -> {
                                        Text(
                                            text = stringResource(R.string.exclude_subfolders_empty),
                                            color = primaryColor.copy(alpha = 0.72f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .padding(vertical = 24.dp)
                                        )
                                    }

                                    else -> {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            items(subfolders, key = { it.displayPath }) { subfolder ->
                                                val normalizedSub = CustomLibraryScanner.normalizeFolderPath(subfolder.displayPath)
                                                    .lowercase(Locale.ROOT)
                                                val isDirectlyExcluded = normalizedSub in excludedLowerSet
                                                val isCoveredByParent = !isDirectlyExcluded &&
                                                    CustomLibraryScanner.isPathExcluded(subfolder.displayPath, excludedLowerSet)
                                                val isExcluded = isDirectlyExcluded || isCoveredByParent

                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable {
                                                                browseStack = browseStack + SubfolderBrowseNode(
                                                                    folder = currentNode.folder,
                                                                    path = subfolder.displayPath,
                                                                    documentId = subfolder.documentId,
                                                                    label = subfolder.displayName
                                                                )
                                                            }
                                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(
                                                                if (isExcluded) R.drawable.ic_folder_off_24dp
                                                                else R.drawable.ic_folder_24dp
                                                            ),
                                                            contentDescription = null,
                                                            tint = if (isExcluded) {
                                                                primaryColor.copy(alpha = 0.6f)
                                                            } else {
                                                                primaryColor
                                                            }
                                                        )
                                                        Text(
                                                            text = subfolder.displayName,
                                                            color = if (isExcluded) {
                                                                primaryColor.copy(alpha = 0.65f)
                                                            } else {
                                                                primaryColor
                                                            },
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Icon(
                                                            painter = painterResource(R.drawable.ic_arrow_forward_24dp),
                                                            contentDescription = null,
                                                            tint = primaryColor.copy(alpha = 0.45f),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }

                                                    if (isDirectlyExcluded) {
                                                        Button(
                                                            onClick = {
                                                                coroutineScope.launch(IO) {
                                                                    libraryScanner.removeExcludedFolder(subfolder.displayPath)
                                                                }
                                                            },
                                                            enabled = !scanState.isScanning,
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                            modifier = Modifier.heightIn(min = 34.dp),
                                                            colors = ButtonColors(
                                                                containerColor = primaryColor.copy(alpha = 0.16f),
                                                                contentColor = primaryColor,
                                                                disabledContainerColor = primaryColor.copy(alpha = 0.08f),
                                                                disabledContentColor = primaryColor.copy(alpha = 0.45f)
                                                            )
                                                        ) {
                                                            Text(
                                                                text = stringResource(R.string.excluded_badge),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    } else if (isCoveredByParent) {
                                                        Text(
                                                            text = stringResource(R.string.excluded_badge),
                                                            color = primaryColor.copy(alpha = 0.55f),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            modifier = Modifier
                                                                .background(
                                                                    color = primaryColor.copy(alpha = 0.08f),
                                                                    shape = RoundedCornerShape(8.dp)
                                                                )
                                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    } else {
                                                        OutlinedButton(
                                                            onClick = {
                                                                coroutineScope.launch(IO) {
                                                                    libraryScanner.excludeFolder(subfolder.displayPath)
                                                                }
                                                            },
                                                            enabled = !scanState.isScanning,
                                                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                            modifier = Modifier.heightIn(min = 34.dp)
                                                        ) {
                                                            Text(
                                                                text = stringResource(R.string.exclude_action),
                                                                color = primaryColor,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { dismiss() },
                                    colors = ButtonColors(
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor,
                                        disabledContainerColor = primaryColor.copy(0.5f),
                                        disabledContentColor = surfaceColor.copy(0.5f)
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.done_action),
                                        color = surfaceColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    companion object {
        private const val EXTRA_INITIAL_TREE_URI = "initial_tree_uri"

        fun newInstance(initialTreeUri: String? = null): LibrarySubfolderExcludeDialog {
            return LibrarySubfolderExcludeDialog().withArgs {
                if (initialTreeUri != null) {
                    putString(EXTRA_INITIAL_TREE_URI, initialTreeUri)
                }
            }
        }
    }
}

class LibraryFolderExcludeConfirmDialog : BottomSheetDialogFragment() {

    private val folderPath: String by extraNotNull(EXTRA_FOLDER_PATH)
    private val folderName: String by extraNotNull(EXTRA_FOLDER_NAME)
    private val libraryScanner: CustomLibraryScanner by inject()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val primaryColor = Color(context.primaryColor())
                val surfaceColor = Color(context.surfaceColor())
                val coroutineScope = rememberCoroutineScope()

                SideBTheme {
                    ShuffleBottomSheetDialogSurface(
                        title = {
                            Text(
                                text = stringResource(R.string.exclude_folder_action),
                                color = primaryColor
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.exclude_folder_confirm_message, folderName),
                                color = primaryColor,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = folderPath,
                                color = primaryColor.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { dismiss() }) {
                                    Text(
                                        text = stringResource(android.R.string.cancel),
                                        color = primaryColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        coroutineScope.launch(IO) {
                                            libraryScanner.excludeFolder(folderPath)
                                            withContext(Main) {
                                                showToast(getString(R.string.folder_excluded_toast, folderName))
                                                setFragmentResult(RESULT_KEY, bundleOf())
                                                dismiss()
                                            }
                                        }
                                    },
                                    colors = ButtonColors(
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor,
                                        disabledContainerColor = primaryColor.copy(0.5f),
                                        disabledContentColor = surfaceColor.copy(0.5f)
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.exclude_action),
                                        fontWeight = FontWeight.Bold,
                                        color = surfaceColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    companion object {
        private const val EXTRA_FOLDER_PATH = "folder_path"
        private const val EXTRA_FOLDER_NAME = "folder_name"
        const val RESULT_KEY = "exclude_folder_result"

        fun newInstance(folderPath: String, folderName: String): LibraryFolderExcludeConfirmDialog {
            return LibraryFolderExcludeConfirmDialog().withArgs {
                putString(EXTRA_FOLDER_PATH, folderPath)
                putString(EXTRA_FOLDER_NAME, folderName)
            }
        }
    }
}

class LibraryExcludedFoldersClearDialog : BottomSheetDialogFragment() {

    private val libraryScanner: CustomLibraryScanner by inject()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val primaryColor = Color(context.primaryColor())
                val surfaceColor = Color(context.surfaceColor())
                val coroutineScope = rememberCoroutineScope()

                SideBTheme {
                    ShuffleBottomSheetDialogSurface(
                        title = {
                            Text(
                                text = stringResource(R.string.excluded_folders_title),
                                color = primaryColor
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.clear_excluded_folders_confirm),
                                color = primaryColor,
                                style = MaterialTheme.typography.bodyLarge
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { dismiss() }) {
                                    Text(
                                        text = stringResource(android.R.string.cancel),
                                        color = primaryColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        coroutineScope.launch(IO) {
                                            libraryScanner.clearExcludedFolders()
                                            withContext(Main) {
                                                setFragmentResult(RESULT_KEY, bundleOf())
                                                dismiss()
                                            }
                                        }
                                    },
                                    colors = ButtonColors(
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor,
                                        disabledContainerColor = primaryColor.copy(0.5f),
                                        disabledContentColor = surfaceColor.copy(0.5f)
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.clear_action),
                                        fontWeight = FontWeight.Bold,
                                        color = surfaceColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    companion object {
        const val RESULT_KEY = "clear_excluded_paths_result"

        fun newInstance(): LibraryExcludedFoldersClearDialog {
            return LibraryExcludedFoldersClearDialog()
        }
    }
}

class LibraryFolderRemoveDialog : BottomSheetDialogFragment() {

    private val treeUri: String by extraNotNull(EXTRA_TREE_URI)
    private val libraryScanner: CustomLibraryScanner by inject()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val coroutineScope = rememberCoroutineScope()
                SideBTheme {
                    ShuffleBottomSheetDialogSurface(
                        title = {
                            Text(
                                text = stringResource(R.string.choose_library_folders_title),
                                color = Color(context.primaryColor())
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.remove_library_folder),
                                color = Color(context.primaryColor()),
                                style = MaterialTheme.typography.bodyLarge
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { dismiss() }) {
                                    Text(
                                        text = stringResource(android.R.string.cancel),
                                        color = Color(context.primaryColor())
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        coroutineScope.launch(IO) {
                                            libraryScanner.removeFolder(treeUri)
                                            withContext(Main) {
                                                setFragmentResult(RESULT_KEY, bundleOf())
                                                dismiss()
                                            }
                                        }
                                    },
                                    colors = ButtonColors(
                                        containerColor = Color(context.primaryColor()),
                                        contentColor = Color(context.surfaceColor()),
                                        disabledContainerColor = Color(context.primaryColor()).copy(0.5f),
                                        disabledContentColor = Color(context.surfaceColor()).copy(0.5f),
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.remove_action),
                                        fontWeight = FontWeight.Bold,
                                        color = Color(context.surfaceColor())
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    companion object {
        private const val EXTRA_TREE_URI = "tree_uri"
        const val RESULT_KEY = "remove_path_result"

        fun newInstance(treeUri: String): LibraryFolderRemoveDialog {
            return LibraryFolderRemoveDialog().withArgs {
                putString(EXTRA_TREE_URI, treeUri)
            }
        }
    }
}

class LibraryFolderClearDialog : BottomSheetDialogFragment() {

    private val libraryScanner: CustomLibraryScanner by inject()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val coroutineScope = rememberCoroutineScope()
                SideBTheme {
                    ShuffleBottomSheetDialogSurface(
                        title = {
                            Text(
                                text = stringResource(R.string.choose_library_folders_title),
                                color = Color(context.primaryColor())
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.clear_library_folders),
                                color = Color(context.primaryColor()),
                                style = MaterialTheme.typography.bodyLarge
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { dismiss() }) {
                                    Text(
                                        text = stringResource(android.R.string.cancel),
                                        color = Color(context.primaryColor())
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        coroutineScope.launch(IO) {
                                            libraryScanner.clearFolders()
                                            withContext(Main) {
                                                setFragmentResult(RESULT_KEY, bundleOf())
                                                dismiss()
                                            }
                                        }
                                    },
                                    colors = ButtonColors(
                                        containerColor = Color(context.primaryColor()),
                                        contentColor = Color(context.surfaceColor()),
                                        disabledContainerColor = Color(context.primaryColor()).copy(0.5f),
                                        disabledContentColor = Color(context.surfaceColor()).copy(0.5f),
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.clear_action),
                                        fontWeight = FontWeight.Bold,
                                        color = Color(context.surfaceColor())
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    companion object {
        const val RESULT_KEY = "clear_paths_result"

        fun newInstance(): LibraryFolderClearDialog {
            return LibraryFolderClearDialog()
        }
    }
}
