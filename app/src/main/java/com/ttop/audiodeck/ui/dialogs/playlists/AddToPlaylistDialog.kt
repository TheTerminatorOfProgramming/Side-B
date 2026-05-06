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
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardColors
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.EXTRA_SONGS
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.extraNotNull
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.EmptyView
import com.ttop.audiodeck.ui.component.compose.EmptyViewColors
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel

sealed class AddToPlaylistUiState(open val isLoading: Boolean) {
    data object Loading : AddToPlaylistUiState(true)
    data class Empty(val searchQuery: String?) : AddToPlaylistUiState(false)
    data class Ready(
        val playlists: List<PlaylistWithSongs>,
        override val isLoading: Boolean = false
    ) : AddToPlaylistUiState(isLoading)

    data class Completed(val isSuccess: Boolean) : AddToPlaylistUiState(false)
}

class AddToPlaylistDialog(isPlayer: Boolean) : BottomSheetDialogFragment() {

    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val songs by extraNotNull<List<Song>>(EXTRA_SONGS)

    private val playerViewModel: PlayerViewModel by activityViewModel()

    val isPlayerView: Boolean = isPlayer

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme_EdgeToEdge

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener {
            dialog.behavior.apply {
                peekHeight = dip(R.dimen.dialog_height)
                maxHeight = peekHeight
            }
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    AddToPlaylistScreen(
                        songs = songs,
                        onCreatePlaylistClick = {
                            val dialog = CreatePlaylistDialog.create(songs)
                            dialog.callback(object : CreatePlaylistDialog.PlaylistCreatedCallback {
                                override fun playlistCreated() {
                                    dismiss()
                                }
                            })
                            dialog.show(childFragmentManager, "CREATE_PLAYLIST")
                        },
                        playerViewModel = playerViewModel,
                        isPlayer = isPlayerView,
                        onDismiss = { dismiss() }
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun AddToPlaylistScreen(
        songs: List<Song>,
        onCreatePlaylistClick: () -> Unit,
        playerViewModel: PlayerViewModel,
        isPlayer: Boolean,
        onDismiss: () -> Unit
    ) {
        val context = LocalContext.current
        val uiState by libraryViewModel.addToPlaylistUiState.collectAsState()

        val checkedPlaylists = rememberSaveable { mutableStateListOf<Long>() }
        var searchQuery by rememberSaveable { mutableStateOf("") }

        val listBottomPadding by animateDpAsState(
            targetValue = if (checkedPlaylists.isNotEmpty()) 116.dp else 16.dp,
            animationSpec = tween(1000)
        )

        LaunchedEffect(searchQuery) {
            if (uiState == null || uiState?.isLoading == false) {
                libraryViewModel.prepareToAddToPlaylist(searchQuery)
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                libraryViewModel.finishAddingToPlaylists()
            }
        }

        BottomSheetDialogSurface(playerViewModel = playerViewModel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(top = 16.dp)
                    .nestedScroll(rememberNestedScrollInteropConnection())
            ) {
                Box {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = listBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.select_playlists_title),
                                        style = MaterialTheme.typography.headlineSmallEmphasized,
                                        color = if (isPlayer) {
                                            Color(playerViewModel.colorScheme.primaryColor)
                                        } else {
                                            Color(context.primaryColor())
                                        },
                                        maxLines = 1
                                    )

                                    Text(
                                        text = songs.songCountStr(context),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isPlayer) {
                                            Color(playerViewModel.colorScheme.primaryColor)
                                        } else {
                                            Color(context.primaryColor())
                                        },
                                        maxLines = 1
                                    )
                                }

                                Button(
                                    onClick = onCreatePlaylistClick,
                                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                                    enabled = uiState?.isLoading?.not() ?: false,
                                    colors = if (isPlayer) {
                                        ButtonDefaults.buttonColors(
                                            containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                            contentColor = playerViewModel.colorScheme.surface
                                        )
                                    } else {
                                        ButtonDefaults.buttonColors(
                                            containerColor = Color(context.primaryColor()),
                                            contentColor = Color(context.surfaceColor())
                                        )
                                    },
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_playlist_add_24dp),
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(
                                        stringResource(R.string.new_playlist_action),
                                        color = if (isPlayer) {
                                            playerViewModel.colorScheme.surface
                                        } else {
                                            Color(context.surfaceColor())
                                        }
                                    )
                                }
                            }
                        }

                        item { Spacer(Modifier.height(16.dp)) }

                        item {
                            TextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                label = { Text(stringResource(R.string.search_playlists)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_search_24dp),
                                        tint = if (isPlayer) {
                                            playerViewModel.colorScheme.surface
                                        }else {
                                            Color(context.surfaceColor())
                                        },
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_cancel_24dp),
                                                contentDescription = null
                                            )
                                        }
                                    }
                                },
                                shape = CircleShape,
                                colors = TextFieldDefaults.colors(
                                    unfocusedContainerColor = if (isPlayer) {
                                        Color(playerViewModel.colorScheme.primaryColor)
                                    }else {
                                        Color(context.primaryColor())
                                    },
                                    focusedContainerColor = if (isPlayer) {
                                        Color(playerViewModel.colorScheme.primaryColor)
                                    }else {
                                        Color(context.primaryColor())
                                    },
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    errorIndicatorColor = Color.Transparent,
                                    disabledIndicatorColor = Color.Transparent,
                                    focusedLabelColor = if (isPlayer) {
                                        playerViewModel.colorScheme.surface
                                    }else {
                                        Color(context.surfaceColor())
                                    },
                                    unfocusedLabelColor = if (isPlayer) {
                                        playerViewModel.colorScheme.surface
                                    }else {
                                        Color(context.surfaceColor())
                                    },
                                    focusedTextColor = if (isPlayer) {
                                       playerViewModel.colorScheme.surface
                                    }else {
                                        Color(context.surfaceColor())
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item { Spacer(Modifier.height(16.dp)) }

                        when (val state = uiState) {
                            is AddToPlaylistUiState.Loading -> {
                                item {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 72.dp)
                                    ) {
                                        CircularWavyProgressIndicator()
                                    }
                                }
                            }

                            is AddToPlaylistUiState.Empty -> {
                                item {
                                    EmptyView(
                                        icon = painterResource(R.drawable.ic_queue_music_24dp),
                                        title = stringResource(R.string.no_playlists_label),
                                        subtitle = if (state.searchQuery.isNullOrBlank()) {
                                            stringResource(R.string.no_playlists_create_new)
                                        } else {
                                            stringResource(
                                                R.string.no_playlists_that_match_x,
                                                state.searchQuery
                                            )
                                        },
                                        colors = EmptyViewColors(
                                            iconColor = if (isPlayer) {
                                                playerViewModel.colorScheme.surface
                                            } else {
                                                Color(context.surfaceColor())
                                            },
                                            iconContainerColor = if (isPlayer) {
                                                Color(playerViewModel.colorScheme.primaryColor)
                                            } else {
                                                Color(context.primaryColor())
                                            },
                                            titleColor = if (isPlayer) {
                                                Color(playerViewModel.colorScheme.primaryColor)
                                            } else {
                                                Color(context.primaryColor())
                                            },
                                            textColor = if (isPlayer) {
                                                Color(playerViewModel.colorScheme.primaryColor)
                                            } else {
                                                Color(context.primaryColor())
                                            }
                                        ),
                                        modifier = Modifier.fillParentMaxSize()
                                    )
                                }
                            }

                            is AddToPlaylistUiState.Ready -> {
                                if (state.isLoading) {
                                    item {
                                        LinearWavyProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 16.dp)
                                        )
                                    }
                                }

                                itemsIndexed(
                                    state.playlists,
                                    { _, playlist -> playlist.playlistEntity.playListId }
                                ) { index, playlist ->
                                    val isSelected =
                                        checkedPlaylists.contains(playlist.playlistEntity.playListId)
                                    PlaylistItem(
                                        onClick = {
                                            if (isSelected) {
                                                checkedPlaylists.remove(playlist.playlistEntity.playListId)
                                            } else {
                                                checkedPlaylists.add(playlist.playlistEntity.playListId)
                                            }
                                        },
                                        index = index,
                                        count = state.playlists.size,
                                        selected = isSelected,
                                        enabled = !state.isLoading,
                                        isPlayer = isPlayer,
                                        playlist = playlist
                                    )
                                }
                            }

                            is AddToPlaylistUiState.Completed -> {
                                if (state.isSuccess) {
                                    context.showToast(R.string.songs_added_to_playlists)
                                }
                                onDismiss()
                            }

                            else -> {}
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = checkedPlaylists.isNotEmpty(),
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it },
                        modifier = Modifier
                            .padding(bottom = 16.dp)
                            .align(Alignment.BottomCenter)
                    ) {
                        ElevatedCard(
                            shape = CircleShape,
                            colors = CardColors(
                                containerColor = if (isPlayer) {
                                    Color(playerViewModel.colorScheme.primaryColor)
                                } else {
                                    Color(context.primaryColor())
                                },
                                contentColor = if (isPlayer) {
                                    playerViewModel.colorScheme.surface
                                } else {
                                    Color(context.surfaceColor())
                                },
                                disabledContainerColor = if (isPlayer) {
                                    Color(playerViewModel.colorScheme.primaryColor).copy(alpha = 0.75f)
                                } else {
                                    Color(context.primaryColor()).copy(alpha = 0.75f)
                                },
                                disabledContentColor = if (isPlayer) {
                                    playerViewModel.colorScheme.surface.copy(alpha = 0.75f)
                                } else {
                                    Color(context.surfaceColor()).copy(alpha = 0.75f)
                                }
                            )
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.x_playlists_selected,
                                        checkedPlaylists.size,
                                        checkedPlaylists.size
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 2,
                                    modifier = Modifier.padding(start = 8.dp)
                                )

                                Button(
                                    onClick = {
                                        libraryViewModel.addToPlaylists(checkedPlaylists, songs)
                                    },
                                    colors = ButtonColors(
                                        containerColor = if (isPlayer) {
                                            playerViewModel.colorScheme.surface
                                        } else {
                                            Color(context.surfaceColor())
                                        },
                                        contentColor = if (isPlayer) {
                                            Color(playerViewModel.colorScheme.primaryColor)
                                        } else {
                                            Color(context.primaryColor())
                                        },
                                        disabledContainerColor = if (isPlayer) {
                                            playerViewModel.colorScheme.surface.copy(alpha = 0.75f)
                                        } else {
                                            Color(context.surfaceColor()).copy(alpha = 0.75f)
                                        },
                                        disabledContentColor = if (isPlayer) {
                                            Color(playerViewModel.colorScheme.primaryColor).copy(alpha = 0.75f)
                                        } else {
                                            Color(context.primaryColor()).copy(alpha = 0.75f)
                                        }
                                    ),
                                    contentPadding = ButtonDefaults.MediumContentPadding
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_check_24dp),
                                        tint = if (isPlayer) {
                                            Color(playerViewModel.colorScheme.primaryColor)
                                        } else {
                                            Color(context.primaryColor())
                                        },
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(
                                        stringResource(R.string.add_action),
                                        color = if (isPlayer) {
                                            Color(playerViewModel.colorScheme.primaryColor)
                                        } else {
                                            Color(context.primaryColor())
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun PlaylistItem(
        onClick: () -> Unit,
        index: Int,
        count: Int,
        selected: Boolean,
        enabled: Boolean,
        playlist: PlaylistWithSongs,
        isPlayer: Boolean,
        modifier: Modifier = Modifier
    ) {
        val imageCornerRadius by animateDpAsState(
            targetValue = if (selected) 50.dp else 8.dp,
            animationSpec = tween(500)
        )
        SegmentedListItem(
            checked = selected,
            onCheckedChange = {
                onClick()
            },
            shapes = ListItemDefaults.segmentedShapes(index, count),
            leadingContent = {
                MediaImage(
                    model = playlist,
                    placeholderIcon = R.drawable.ic_queue_music_24dp,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(imageCornerRadius))
                )
            },
            trailingContent = {
                Checkbox(
                    checked = selected,
                    enabled = enabled,
                    colors = CheckboxColors(
                        checkedCheckmarkColor = if (isPlayer) {
                            Color(playerViewModel.colorScheme.primaryColor)
                        }else {
                            Color(requireContext().primaryColor())
                        },
                        uncheckedCheckmarkColor = Color.Transparent,
                        disabledCheckmarkColor = if (isPlayer) {
                            Color(playerViewModel.colorScheme.primaryColor).copy(alpha = 0.75f)
                        }else {
                            Color(requireContext().primaryColor()).copy(alpha = 0.75f)
                        },
                        checkedBoxColor = if (isPlayer) {
                            playerViewModel.colorScheme.surface
                        }else {
                            Color(requireContext().surfaceColor())
                        },
                        uncheckedBoxColor = Color.Transparent,
                        disabledCheckedBoxColor = if (isPlayer) {
                            Color(playerViewModel.colorScheme.primaryColor).copy(alpha = 0.75f)
                        }else {
                            Color(requireContext().primaryColor()).copy(alpha = 0.75f)
                        },
                        disabledUncheckedBoxColor = Color.Transparent,
                        disabledIndeterminateBoxColor = if (isPlayer) {
                            playerViewModel.colorScheme.surface
                        }else {
                            Color(requireContext().surfaceColor())
                        },
                        checkedBorderColor = if (isPlayer) {
                            playerViewModel.colorScheme.surface
                        }else {
                            Color(requireContext().surfaceColor())
                        },
                        uncheckedBorderColor = if (isPlayer) {
                            playerViewModel.colorScheme.surface
                        }else {
                            Color(requireContext().surfaceColor())
                        },
                        disabledBorderColor = if (isPlayer) {
                            playerViewModel.colorScheme.surface
                        }else {
                            Color(requireContext().surfaceColor())
                        },
                        disabledUncheckedBorderColor = if (isPlayer) {
                            playerViewModel.colorScheme.surface
                        }else {
                            Color(requireContext().surfaceColor())
                        },
                        disabledIndeterminateBorderColor = if (isPlayer) {
                            playerViewModel.colorScheme.surface
                        }else {
                            Color(requireContext().surfaceColor())
                        },
                    ),
                    onCheckedChange = null
                )
            },
            colors = ListItemDefaults.segmentedColors(
                containerColor = if (isPlayer) {
                    Color(playerViewModel.colorScheme.primaryColor)
                }else {
                    Color(requireContext().primaryColor())
                },
                contentColor = if (isPlayer) {
                    playerViewModel.colorScheme.surface
                }else {
                    Color(requireContext().surfaceColor())
                },
                selectedContainerColor = if (isPlayer) {
                    Color(playerViewModel.colorScheme.primaryColor)
                }else {
                    Color(requireContext().primaryColor())
                },
                selectedContentColor = if (isPlayer) {
                    Color(playerViewModel.colorScheme.primaryColor)
                }else {
                    Color(requireContext().primaryColor())
                },
                draggedContainerColor = if (isPlayer) {
                    Color(playerViewModel.colorScheme.primaryColor)
                }else {
                    Color(requireContext().primaryColor())
                },
                draggedContentColor = if (isPlayer) {
                    Color(playerViewModel.colorScheme.primaryColor)
                }else {
                    Color(requireContext().primaryColor())
                },
            ),
            enabled = enabled,
            modifier = modifier
        ) {
            Text(
                text = playlist.playlistEntity.playlistName,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isPlayer) {
                    playerViewModel.colorScheme.surface
                } else {
                    Color(requireContext().surfaceColor())
                },
                maxLines = 1
            )
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        val fragment = childFragmentManager.findFragmentByTag("CREATE_PLAYLIST")
        if (fragment is DialogFragment) {
            fragment.dismiss()
        }
    }

    companion object {
        fun create(song: Song, isPlayer: Boolean) = create(listOf(song), isPlayer)

        fun create(songs: List<Song>, isPlayer: Boolean): AddToPlaylistDialog {
            return AddToPlaylistDialog(isPlayer).withArgs {
                putParcelableArrayList(EXTRA_SONGS, ArrayList(songs))
            }
        }
    }
}