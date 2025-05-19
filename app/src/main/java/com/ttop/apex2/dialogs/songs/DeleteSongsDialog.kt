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

package com.ttop.apex2.dialogs.songs

import android.app.Activity
import android.app.Dialog
import android.app.PendingIntent
import android.content.DialogInterface
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.BundleCompat
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.apex2.R
import com.ttop.apex2.databinding.DialogDeleteSongsBinding
import com.ttop.apex2.dialogs.SAFDialog
import com.ttop.apex2.extensions.EXTRA_SONGS
import com.ttop.apex2.extensions.files.isSAFRequiredForSongs
import com.ttop.apex2.extensions.files.isSDCardAccessGranted
import com.ttop.apex2.extensions.media.isPlayingSong
import com.ttop.apex2.extensions.requestContext
import com.ttop.apex2.extensions.requireAlertDialog
import com.ttop.apex2.extensions.showToast
import com.ttop.apex2.extensions.withArgs
import com.ttop.apex2.model.Song
import com.ttop.apex2.recordException
import com.ttop.apex2.repository.Repository
import com.ttop.apex2.service.MusicPlayer
import com.ttop.apex2.util.MusicUtil
import com.ttop.apex2.util.Preferences
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/**
 * @author Christians M. A. (mardous)
 */
class DeleteSongsDialog : DialogFragment(), SAFDialog.SAFResultListener {

    private lateinit var songs: MutableList<Song>

    private var binding: DialogDeleteSongsBinding? = null

    private val repository: Repository by inject()
    private val ioExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        recordException(throwable)
    }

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
                    if ((songs.size == 1) && songs.single().isPlayingSong) {
                        MusicPlayer.playNextSongAuto(MusicPlayer.isPlaying)
                    }
                    lifecycleScope.launch(IO) {
                        repository.deleteSongs(songs)
                        withContext(Main) {
                            dismiss()
                        }
                    }
                } else {
                    dismiss()
                }
            }

        val pendingIntent = createDeleteRequest(songs.map { it.mediaStoreUri })
        deleteResultLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        return MaterialAlertDialogBuilder(requireContext())
            .setView(R.layout.dialog_deleting_songs)
            .create()
    }

    private fun onStartDeletion(songsToDelete: List<Song>) {
        this.songsToDelete = ArrayList(songsToDelete)
        if (!songsToDelete.isSAFRequiredForSongs()) {
            onDeleteSongs(songsToDelete)
        } else {
            if (requireContext().isSDCardAccessGranted()) {
                onDeleteSongs(songsToDelete)
            } else {
                SAFDialog.show(this)
            }
        }
    }

    private fun onDeleteSongs(songs: List<Song>?) {
        if (songs.isNullOrEmpty())
            return

        lifecycleScope.launch {
            requireAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = false
            requireAlertDialog().getButton(DialogInterface.BUTTON_NEGATIVE)?.isEnabled = false

            binding?.let {
                it.message.setText(R.string.deleting_songs)
                it.progress.isVisible = true
                it.progressText.isVisible = true
            }

            withContext(IO + ioExceptionHandler) {
                MusicUtil.deleteTracks(requireContext(), songs,
                    onProgress = { song: Song, progress: Int, max: Int ->
                        requestContext { context ->
                            binding?.let { nonNullBinding ->
                                nonNullBinding.progressText.text =
                                    context.getString(R.string.song_x_of_x, progress, max, song.title)
                                nonNullBinding.progress.isIndeterminate = false
                                nonNullBinding.progress.progress = progress
                                nonNullBinding.progress.max = max
                            }
                        }
                    },
                    onCompleted = { deleted ->
                        requestContext {
                            it.showToast(
                                if (deleted == 1) it.getString(R.string.deleted_one_song)
                                else it.getString(R.string.deleted_x_songs, deleted)
                            )
                            dismissAllowingStateLoss()
                        }
                    })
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