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

import android.Manifest.permission.READ_MEDIA_AUDIO
import android.app.Dialog
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Bundle
import android.os.Environment.getExternalStorageDirectory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat.checkSelfPermission
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.sort.sortedByName
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.StorageUtil
import java.io.File

/**
 * @author Christians M. A. (mardous)
 */
class FolderChooserDialog : BottomSheetDialogFragment() {

    private var initialPath: String = getExternalStorageDirectory().absolutePath
    private var parentFolder: File = File(initialPath)
    private var callback: FolderCallback? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (checkSelfPermission(requireActivity(), READ_MEDIA_AUDIO) != PERMISSION_GRANTED) {
            return permissionErrorDialog()
        }

        val mSavedInstanceState = savedInstanceState ?: Bundle()
        if (mSavedInstanceState.containsKey("current_path")) {
            parentFolder = File(mSavedInstanceState.getString("current_path", initialPath) ?: initialPath)
        }

        var canGoUp by mutableStateOf(false)
        var parentContents by mutableStateOf<Array<File>?>(null)

        fun checkIfCanGoUp(folder: File?) {
            canGoUp = if (folder == null || isEmulatedDir(folder)) {
                false
            } else {
                folder.parentFile != null
            }
        }

        fun listFiles(folder: File?): Array<File>? {
            if (isEmulatedDir(folder)) {
                return StorageUtil.storageVolumes.map { it.file }.toTypedArray()
            }
            val results = mutableListOf<File>()
            folder?.listFiles()?.let { files ->
                files.forEach { file -> if (file.isDirectory) results.add(file) }
                return results.sortedByName { it.name }.toTypedArray()
            }
            return null
        }

        checkIfCanGoUp(parentFolder)
        parentContents = listFiles(parentFolder)

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        val device = StorageUtil.getStorageDevice(parentFolder)
                        val titleText = device?.fileName ?: parentFolder.name

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = titleText.ifEmpty { stringResource(R.string.select_storage_title) },
                                color = Color(requireContext().primaryColor()),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )

                            val selectionContents = if (parentContents == null) {
                                if (canGoUp) listOf("..") else emptyList()
                            } else {
                                val results = ArrayList<String>()
                                if (canGoUp) results.add("..")
                                results.addAll(parentContents!!.map { it.name })
                                results
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(selectionContents) { index, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (canGoUp && index == 0) {
                                                    parentFolder = parentFolder.parentFile ?: parentFolder
                                                    checkIfCanGoUp(parentFolder)
                                                    parentContents = listFiles(parentFolder)
                                                } else {
                                                    val folderIndex = if (canGoUp) index - 1 else index
                                                    parentContents?.getOrNull(folderIndex)?.let { clickedFile ->
                                                        parentFolder = clickedFile
                                                        checkIfCanGoUp(parentFolder)
                                                        parentContents = listFiles(parentFolder)
                                                    }
                                                }
                                            }
                                            .padding(vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_folder_24dp),
                                            contentDescription = null,
                                            tint = Color(requireContext().primaryColor())
                                        )
                                        Text(
                                            text = item,
                                            color = Color(requireContext().primaryColor()),
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { dismiss() }) {
                                    Text(stringResource(android.R.string.cancel))
                                }
                                Button(onClick = {
                                    callback?.onFolderSelection(this@FolderChooserDialog, parentFolder)
                                    dismiss()
                                }) {
                                    Text(text = stringResource(R.string.add_action),
                                        color = Color(context.surfaceColor()))
                                }
                            }
                        }
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext()).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private fun permissionErrorDialog(): Dialog =
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.permissions_denied)
            .setMessage(R.string.permission_external_storage_denied)
            .setPositiveButton(android.R.string.ok, null)
            .create()

    private fun isEmulatedDir(folder: File?): Boolean {
        if (folder == null) return false
        return StorageUtil.storageVolumes.any { it.file.parent == folder.canonicalPath }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("current_path", parentFolder.absolutePath)
    }

    fun setCallback(callback: FolderCallback) {
        this.callback = callback
    }

    interface FolderCallback {
        fun onFolderSelection(dialog: FolderChooserDialog, folder: File)
    }
}
