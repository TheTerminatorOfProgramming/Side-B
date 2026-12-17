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
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.local.room.LibraryFolderEntity
import com.ttop.audiodeck.extensions.extraNotNull
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/**
 * SAF-backed music folder picker bottom sheet for AudioDeck's custom library scanner.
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
                val scanState by libraryScanner.scanState.collectAsStateWithLifecycle()

                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.choose_library_folders_title),
                                color = Color(context.primaryColor()),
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
                                            color = Color(context.primaryColor()),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        LinearProgressIndicator(
                                            progress = {
                                                (scanState.scannedCount.toFloat() / scanState.totalDiscovered.toFloat())
                                                    .coerceIn(0f, 1f)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = Color(context.primaryColor())
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = Color(context.primaryColor())
                                        )
                                    }
                                }
                            }

                            if (folders.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.library_folders_empty_summary),
                                    color = Color(context.primaryColor()).copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 450.dp)
                                        .wrapContentHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(folders, key = { it.treeUri }) { folder ->
                                        FolderRow(
                                            folder = folder,
                                            primaryColor = Color(context.primaryColor()),
                                            isScanning = scanState.isScanning,
                                            onClick = { showRemoveDialog(folder.treeUri) },
                                            onUpgradeFullAccess = {
                                                openDocumentTreeLauncher.launch(buildInitialMusicTreeUri())
                                            }
                                        )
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
                                            Color(context.primaryColor())
                                        } else {
                                            Color(context.primaryColor()).copy(alpha = 0.5f)
                                        },
                                    )
                                }

                                Button(
                                    onClick = { openDocumentTreeLauncher.launch(null) },
                                    enabled = !scanState.isScanning,
                                    modifier = Modifier.wrapContentWidth(),
                                    colors = ButtonColors(
                                        containerColor = Color(context.primaryColor()),
                                        contentColor = Color(context.surfaceColor()),
                                        disabledContainerColor = Color(context.primaryColor()).copy(0.5f),
                                        disabledContentColor = Color(context.surfaceColor()).copy(0.5f),
                                    )
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_add_24dp),
                                        contentDescription = null,
                                        tint = Color(context.surfaceColor())
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.add_directory),
                                        color = Color(context.surfaceColor()),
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
    onUpgradeFullAccess: () -> Unit
) {
    val isDirectFolder = CustomLibraryScanner.isDirectFileFolderUri(folder.treeUri)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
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

class LibraryFolderRemoveDialog : BottomSheetDialogFragment() {

    private val treeUri: String by extraNotNull(EXTRA_TREE_URI)
    private val libraryScanner: CustomLibraryScanner by inject()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val coroutineScope = rememberCoroutineScope()
                AudioDeckTheme {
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
                AudioDeckTheme {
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
