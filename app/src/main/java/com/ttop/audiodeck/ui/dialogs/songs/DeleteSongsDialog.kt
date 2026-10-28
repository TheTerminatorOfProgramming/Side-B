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

package com.ttop.audiodeck.ui.dialogs.songs

import android.app.Activity
import android.app.Dialog
import android.app.PendingIntent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.*
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.dialogs.SAFDialog
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.MusicUtil
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author Christians M. A. (mardous)
 */
class DeleteSongsDialog : BottomSheetDialogFragment(), SAFDialog.SAFResultListener {

    private val libraryViewModel: LibraryViewModel by activityViewModel()

    private lateinit var songs: MutableList<Song>

    private var songsToDelete: List<Song>? = null

    override fun onSAFResult(treeUri: Uri?) {
        if (treeUri != null) {
            onDeleteSongs(songsToDelete)
        }
    }

    private fun createDeleteRequest(uris: List<Uri>): PendingIntent {
        return if (Preferences.trashMusicFiles) {
            MediaStore.createTrashRequest(requireActivity().contentResolver, uris, true)
        } else {
            MediaStore.createDeleteRequest(requireActivity().contentResolver, uris)
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        songs = BundleCompat.getParcelableArrayList(requireArguments(), EXTRA_SONGS, Song::class.java)!!
            .distinct()
            .toMutableList()

        val deleteResultLauncher =
            registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    libraryViewModel.deleteSongs(songs)
                    dismiss()
                } else {
                    dismiss()
                }
            }

        var errorMessage by mutableStateOf<String?>(null)
        var progressTextState by mutableStateOf("")

        try {
            val pendingIntent = createDeleteRequest(songs.map { it.uri })
            deleteResultLauncher.launch(
                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            )
            progressTextState = getString(R.string.deleting_songs)
        } catch (t: Throwable) {
            errorMessage = "Failed to delete songs: ${t.localizedMessage}"
        }

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    DeleteSongsBottomSheet(
                        errorMessage = errorMessage,
                        progressText = progressTextState
                    )
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private fun onDeleteSongs(songs: List<Song>?) {
        if (songs.isNullOrEmpty())
            return

        lifecycleScope.launch {
            withContext(IO) {
                try {
                    MusicUtil.deleteTracks(
                        requireContext(), songs,
                        onProgress = { _, _, _ -> },
                        onCompleted = { deleted ->
                            requestContext {
                                it.showToast(
                                    if (deleted == 1) it.getString(R.string.deleted_one_song)
                                    else it.getString(R.string.deleted_x_songs, deleted)
                                )
                                dismissAllowingStateLoss()
                            }
                        })
                } catch (t: Throwable) {
                    Log.e("DeleteSongsDialog", "${songs.size} song deletion failed", t)
                }
            }
        }
    }

    companion object {
        fun create(song: Song): DeleteSongsDialog {
            return create(listOf(song))
        }

        fun create(songs: List<Song>): DeleteSongsDialog {
            return DeleteSongsDialog().withArgs {
                putParcelableArrayList(EXTRA_SONGS, ArrayList(songs))
            }
        }
    }
}

@Composable
fun DeleteSongsBottomSheet(
    errorMessage: String?,
    progressText: String
) {
    val context = LocalContext.current
    val primaryColor = Color(context.primaryColor())

    BottomSheetDialogSurface(
        isFromPlayer = false,
        playerColorScheme = PlayerColorScheme.themeColorScheme(context),
        title = {
            Text(
                stringResource(R.string.action_delete_from_device),
                color = primaryColor
            )
        },
        titleStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    text = progressText.ifBlank { stringResource(R.string.deleting_songs) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryColor
                )
                CircularProgressIndicator(color = primaryColor)
            }
        }
    }
}
