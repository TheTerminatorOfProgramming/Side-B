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
import android.content.DialogInterface
import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.room.InclExclDao
import com.ttop.audiodeck.data.local.room.InclExclEntity
import com.ttop.audiodeck.extensions.extraNotNull
import com.ttop.audiodeck.extensions.files.getCanonicalPathSafe
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.dialogs.library.FolderChooserDialog.FolderCallback
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import java.io.File

/**
 * @author Christians M. A. (mardous)
 */
class BlacklistWhitelistDialog : BottomSheetDialogFragment(), FolderCallback {

    private val listType: Int by extraNotNull(EXTRA_TYPE)
    private val inclExclDao: InclExclDao by inject<InclExclDao>()
    private val isBlacklist: Boolean
        get() = listType == InclExclDao.BLACKLIST

    private var paths by mutableStateOf(listOf<String>())
    private var isLoading by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val folderChooserDialog = childFragmentManager.findFragmentByTag("FOLDER_CHOOSER") as FolderChooserDialog?
        folderChooserDialog?.setCallback(this)
        childFragmentManager.setFragmentResultListener(BlacklistWhitelistRemoveDialog.RESULT_KEY, this) { _, _ ->
            refreshData()
        }
        refreshData()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val titleRes = if (isBlacklist) R.string.blacklist_title else R.string.whitelist_title

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(titleRes),
                                color = Color(context.primaryColor()),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )

                            if (isLoading) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 450.dp)
                                        .wrapContentHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(paths) { path ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    showRemoveDialog(path)
                                                }
                                                .padding(vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = path,
                                                color = Color(context.primaryColor()),
                                                style = MaterialTheme.typography.bodyMedium
                                            )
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
                                    onClick = { showClearDialog() },
                                    enabled = paths.isNotEmpty()
                                ) {
                                    Text(
                                        text = stringResource(R.string.clear_action),
                                        color = if (paths.isNotEmpty()) Color(context.primaryColor()) else Color(context.primaryColor()).copy(alpha = 0.5f),
                                    )
                                }

                                Button(
                                    onClick = {
                                        FolderChooserDialog().also { it.setCallback(this@BlacklistWhitelistDialog) }
                                            .show(
                                                childFragmentManager,
                                                "FOLDER_CHOOSER"
                                            )
                                    },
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

    override fun onFolderSelection(dialog: FolderChooserDialog, folder: File) {
        lifecycleScope.launch(IO) {
            inclExclDao.insertPath(InclExclEntity(folder.getCanonicalPathSafe(), listType))
            refreshData()
        }
    }

    private fun showRemoveDialog(item: String) {
        BlacklistWhitelistRemoveDialog.newInstance(item, listType)
            .show(childFragmentManager, "REMOVE_DIALOG")
    }

    private fun showClearDialog() {
        if (paths.isEmpty()) return

        val messageRes = if (isBlacklist) R.string.do_you_want_to_clear_the_blacklist else R.string.do_you_want_to_clear_the_whitelist
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(messageRes)
            .setPositiveButton(R.string.clear_action) { _: DialogInterface, _: Int ->
                lifecycleScope.launch(IO) {
                    inclExclDao.clearPaths(listType)
                    refreshData()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun refreshData() {
        lifecycleScope.launch(IO) {
            val dbPaths = inclExclDao.getPaths(listType).map { it.path }
            withContext(Main) {
                isLoading = false
                paths = dbPaths
            }
        }
    }

    companion object {
        private const val EXTRA_TYPE = "type"

        fun newInstance(listType: Int): BlacklistWhitelistDialog {
            return BlacklistWhitelistDialog().withArgs {
                putInt(EXTRA_TYPE, listType)
            }
        }
    }
}

class BlacklistWhitelistRemoveDialog : BottomSheetDialogFragment() {

    private val path: String by extraNotNull(EXTRA_PATH)
    private val listType: Int by extraNotNull(EXTRA_TYPE)
    private val inclExclDao: InclExclDao by inject<InclExclDao>()
    private val isBlacklist: Boolean
        get() = listType == InclExclDao.BLACKLIST

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val messageRes = if (isBlacklist) R.string.remove_from_blacklist else R.string.remove_from_whitelist

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val coroutineScope = rememberCoroutineScope()
                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(messageRes),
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
                                            inclExclDao.deletePath(InclExclEntity(path, listType))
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
        private const val EXTRA_PATH = "path"
        private const val EXTRA_TYPE = "type"
        const val RESULT_KEY = "remove_path_result"

        fun newInstance(path: String, listType: Int): BlacklistWhitelistRemoveDialog {
            return BlacklistWhitelistRemoveDialog().withArgs {
                putString(EXTRA_PATH, path)
                putInt(EXTRA_TYPE, listType)
            }
        }
    }
}
