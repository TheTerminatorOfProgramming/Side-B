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
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.local.room.SongEntity
import com.ttop.audiodeck.extensions.EXTRA_SONGS
import com.ttop.audiodeck.extensions.parcelableListExtra
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.toHtml
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.theme.SideBTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.getValue

class RemoveFromPlaylistDialog : BottomSheetDialogFragment() {

    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val songs: List<SongEntity> by parcelableListExtra(EXTRA_SONGS)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (songs.isEmpty()) {
            dismissAllowingStateLoss()
            return BottomSheetDialog(requireContext(), theme)
        }
        val titleRes: Int
        val message: String
        if (songs.size > 1) {
            titleRes = R.string.remove_songs_from_playlist_title
            message = getString(R.string.remove_x_songs_from_playlist, songs.size)
        } else {
            titleRes = R.string.remove_song_from_playlist_title
            message = getString(R.string.remove_song_x_from_playlist, songs[0].title)
        }

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SideBTheme {
                    RemoveFromPlaylistBottomSheet(
                        titleRes = titleRes,
                        message = message,
                        onRemoveClick = {
                            libraryViewModel.deleteSongsInPlaylist(songs)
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
        fun create(song: SongEntity) = create(listOf(song))

        fun create(songs: List<SongEntity>) = RemoveFromPlaylistDialog().withArgs {
            putParcelableArrayList(EXTRA_SONGS, ArrayList(songs))
        }
    }
}

@Composable
fun RemoveFromPlaylistBottomSheet(
    titleRes: Int,
    message: String,
    onRemoveClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val context = LocalContext.current

    BottomSheetDialogSurface(
        isFromPlayer = false,
        playerColorScheme = PlayerColorScheme.themeColorScheme(context),
        title = {
            Text(
                stringResource(titleRes),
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
            AndroidView(
                factory = { ctx ->
                    TextView(ctx).apply {
                        text = message.toHtml()
                        val typedArray = context.theme.obtainStyledAttributes(intArrayOf(android.R.attr.textColorPrimary))
                        val textColor = try {
                            typedArray.getColor(0, android.graphics.Color.WHITE)
                        } finally {
                            typedArray.recycle()
                        }
                        setTextColor(textColor)
                        textSize = 16f
                        gravity = Gravity.CENTER
                    }
                },
                update = { view ->
                    view.text = message.toHtml()
                },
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
                    onClick = onRemoveClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(context.primaryColor()),
                        contentColor = Color(context.surfaceColor())
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.remove_action),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
