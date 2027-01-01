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

package com.ttop.audiodeck.ui.dialogs.playlists

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.media.getSpannedTitles
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.library.ImportablePlaylistResult
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.theme.SideBTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author Christians M. A. (mardous)
 */
class ImportPlaylistDialog : BottomSheetDialogFragment() {

    private val viewModel: LibraryViewModel by activityViewModel()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SideBTheme {
                    ImportPlaylistBottomSheet(
                        viewModel = viewModel,
                        onPlaylistClick = { selected ->
                            playlistSelected(selected)
                        },
                        onEmpty = {
                            showToast(R.string.there_are_no_importable_playlists)
                            dismiss()
                        }
                    )
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private fun playlistSelected(selected: ImportablePlaylistResult) {
        val items = selected.songs.getSpannedTitles(requireContext())
        val checked = MutableList(items.size) { index -> index }
        val checkedItems = BooleanArray(checked.size) { true }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.select_songs_title)
            .setMultiChoiceItems(items.toTypedArray(), checkedItems) { _: DialogInterface, i: Int, b: Boolean ->
                if (b) checked.add(i) else checked.remove(i)
            }
            .setPositiveButton(R.string.import_action) { _: DialogInterface, _: Int ->
                val importSongs = selected.songs.filterIndexed { index, _ -> checked.contains(index) }
                if (importSongs.isEmpty()) {
                    showToast(getString(R.string.playlist_x_not_imported, selected.playlistName))
                } else {
                    viewModel.importPlaylist(
                        requireContext(),
                        ImportablePlaylistResult(selected.playlistName, importSongs)
                    ).observe(this) { result ->
                        showToast(result.resultMessage)
                        dismiss()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}

@Composable
fun ImportPlaylistBottomSheet(
    viewModel: LibraryViewModel,
    onPlaylistClick: (ImportablePlaylistResult) -> Unit,
    onEmpty: () -> Unit
) {
    val context = LocalContext.current
    val playlists by viewModel.getDevicePlaylists().observeAsState(initial = null)
    var emptyHandled by remember { mutableStateOf(false) }

    LaunchedEffect(playlists) {
        if (playlists != null && playlists!!.isEmpty() && !emptyHandled) {
            emptyHandled = true
            onEmpty()
        }
    }

    ShuffleBottomSheetDialogSurface(
        title = {
            Text(
                stringResource(R.string.action_import_playlist),
                color = Color(context.primaryColor())
            )
        },
        titleStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
    ) {
        val loadedPlaylists = playlists
        if (loadedPlaylists == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(context.primaryColor()))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(loadedPlaylists) { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaylistClick(playlist) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_queue_music_24dp),
                            contentDescription = null,
                            tint = Color(context.primaryColor()),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = playlist.playlistName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(context.primaryColor()),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
