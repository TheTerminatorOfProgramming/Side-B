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
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_PLAYLIST_IMAGE
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.local.room.PlaylistEntity
import com.ttop.audiodeck.extensions.extraNotNull
import com.ttop.audiodeck.extensions.media.isFavorites
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.theme.SideBTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author SifouByte
 */
class EditPlaylistDialog : BottomSheetDialogFragment() {

    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val playlistEntity: PlaylistEntity by extraNotNull(EXTRA_PLAYLIST)

    private var selectedCoverUri by mutableStateOf<Uri?>(null)

    private val pickMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedCoverUri = uri
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedCoverUri = if (savedInstanceState != null) {
            savedInstanceState.getString(STATE_SELECTED_COVER_URI)?.toUri()
        } else {
            playlistEntity.customCoverUri?.toUri()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selectedCoverUri?.let { outState.putString(STATE_SELECTED_COVER_URI, it.toString()) }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SideBTheme {
                    EditPlaylistBottomSheet(
                        playlistEntity = playlistEntity,
                        selectedCoverUri = selectedCoverUri,
                        onSelectCoverClick = {
                            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onSaveClick = { name, description ->
                            if (name.isBlank()) {
                                showToast(R.string.playlist_name_cannot_be_empty)
                                return@EditPlaylistBottomSheet
                            }
                            libraryViewModel.updatePlaylist(
                                playlist = playlistEntity,
                                newName = name,
                                newImageUri = selectedCoverUri?.toString(),
                                newDescription = description.ifBlank { null }
                            )
                            showToast(R.string.playlist_updated)
                            dismiss()
                        },
                        onCancelClick = {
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

    companion object {
        private const val EXTRA_PLAYLIST = "extra_playlist"
        private const val STATE_SELECTED_COVER_URI = "state_selected_cover_uri"

        fun create(playlist: PlaylistEntity) =
            EditPlaylistDialog().withArgs { putParcelable(EXTRA_PLAYLIST, playlist) }
    }
}

@Composable
fun EditPlaylistBottomSheet(
    playlistEntity: PlaylistEntity,
    selectedCoverUri: Uri?,
    onSelectCoverClick: () -> Unit,
    onSaveClick: (String, String) -> Unit,
    onCancelClick: () -> Unit
) {
    val context = LocalContext.current
    val isFavorites = playlistEntity.isFavorites(context)

    var playlistName by remember { mutableStateOf(playlistEntity.playlistName) }
    var description by remember { mutableStateOf(playlistEntity.description ?: "") }
    var nameError by remember { mutableStateOf(false) }

    BottomSheetDialogSurface(
        isFromPlayer = false,
        playerColorScheme = PlayerColorScheme.themeColorScheme(context),
        title = {
            Text(
                stringResource(R.string.action_edit_playlist),
                color = Color(context.primaryColor())
            )
        },
        titleStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSelectCoverClick),
                contentAlignment = Alignment.Center
            ) {
                MediaImage(
                    model = selectedCoverUri ?: (playlistEntity.customCoverUri?.toUri() ?: DEFAULT_PLAYLIST_IMAGE),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(32.dp)
                        .background(Color(context.primaryColor()), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit_24dp),
                        contentDescription = null,
                        tint = Color(context.surfaceColor()),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            OutlinedTextField(
                value = playlistName,
                onValueChange = {
                    playlistName = it
                    if (it.isNotBlank()) nameError = false
                },
                enabled = !isFavorites,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(context.primaryColor()),
                    focusedTextColor = Color(context.primaryColor()),
                    focusedLabelColor = Color(context.primaryColor()),
                    unfocusedBorderColor = Color(context.primaryColor()),
                    unfocusedTextColor = Color(context.primaryColor()),
                    unfocusedLabelColor = Color(context.primaryColor())
                ),
                label = { Text(stringResource(R.string.playlist_name_empty)) },
                isError = nameError,
                supportingText = {
                    if (nameError) {
                        Text(
                            text = stringResource(R.string.playlist_name_cannot_be_empty),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(context.primaryColor()),
                    focusedTextColor = Color(context.primaryColor()),
                    focusedLabelColor = Color(context.primaryColor()),
                    unfocusedBorderColor = Color(context.primaryColor()),
                    unfocusedTextColor = Color(context.primaryColor()),
                    unfocusedLabelColor = Color(context.primaryColor())
                ),
                label = { Text(stringResource(R.string.playlist_description_hint)) },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancelClick) {
                    Text(stringResource(android.R.string.cancel))
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (playlistName.isBlank()) {
                            nameError = true
                        } else {
                            onSaveClick(playlistName.trim(), description.trim())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(context.primaryColor()),
                        contentColor = Color(context.surfaceColor())
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
