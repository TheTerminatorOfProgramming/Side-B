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
package com.ttop.audiodeck.ui.screen.info

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.fragment.navArgs
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.ErrorView
import com.ttop.audiodeck.ui.component.compose.SmallHeader
import com.ttop.audiodeck.ui.screen.lyrics.LyricsEditorFragmentArgs
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.tageditor.SongTagEditorActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.getValue

/**
 * @author Christians M. A. (mardous)
 */
data class SongInfoUiState(
    val isLoading: Boolean,
    val isSuccess: Boolean,
    val info: SongInfo = SongInfo.Empty
) {
    companion object {
        val Empty = SongInfoUiState(isLoading = false, isSuccess = false)
    }
}

class SongDetailFragment : BottomSheetDialogFragment() {

    private val navArgs: SongDetailFragmentArgs by navArgs()
    private val viewModel: InfoViewModel by viewModel()

    private val playerViewModel: PlayerViewModel by activityViewModel()

    private val song: Song
        get() = navArgs.extraSong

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
                    SongInfoScreen(
                        viewModel = viewModel,
                        song = song,
                        onLyricsEditorClick = {
                            goToDestination(
                                requireActivity(),
                                R.id.nav_lyrics_editor,
                                LyricsEditorFragmentArgs.Builder(song)
                                    .build()
                                    .toBundle()
                            )
                        },
                        onTagEditorClick = {
                            val tagEditor =
                                Intent(requireContext(), SongTagEditorActivity::class.java)
                            tagEditor.putExtra(
                                AbsTagEditorActivity.EXTRA_TARGET,
                                EditTarget.song(song)
                            )
                            startActivity(tagEditor)
                        }
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun SongInfoScreen(
        viewModel: InfoViewModel,
        song: Song,
        onTagEditorClick: () -> Unit,
        onLyricsEditorClick: () -> Unit
    ) {
        val context = LocalContext.current
        val uiState by viewModel.songInfoUiState.collectAsState()

        LaunchedEffect(Unit) {
            viewModel.refreshSongInfo(context, song)
        }

        BottomSheetDialogSurface(playerViewModel = playerViewModel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .nestedScroll(rememberNestedScrollInteropConnection())
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    item {
                        // Header containing basic song's info
                        SmallHeader(
                            title = uiState.info.title.orEmpty(),
                            subtitle = uiState.info.artist,
                            additionalInfo = uiState.info.audioHeaderInfo?.let {
                                if (it.lossless) {
                                    "${it.format} • ${stringResource(R.string.label_loss_less)}"
                                } else {
                                    it.format.orEmpty()
                                }
                            },
                            imageModel = song,
                            showIndeterminateIndicator = uiState.isLoading,
                            playerViewModel = playerViewModel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        // Related actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onLyricsEditorClick,
                                enabled = uiState.isLoading.not(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                    contentColor = playerViewModel.colorScheme.surface
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_lyrics_outline_24dp),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_lyrics_editor))
                            }

                            Button(
                                onClick = onTagEditorClick,
                                enabled = uiState.isLoading.not(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(playerViewModel.colorScheme.primaryColor),
                                    contentColor = playerViewModel.colorScheme.surface
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_edit_24dp),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_tag_editor))
                            }
                        }
                    }

                    if (!uiState.isLoading) {
                        if (uiState.isSuccess) {
                            // Content sections
                            if (!uiState.info.isMissingMetadata) {
                                item {
                                    MetadataInfoSection(uiState.info, Modifier.fillMaxWidth())
                                }
                            }
                            item {
                                PlayInfoSection(uiState.info, Modifier.fillMaxWidth())
                            }
                            item {
                                FileInfoSection(uiState.info, Modifier.fillMaxWidth())
                            }
                        } else {
                            item {
                                ErrorView(
                                    iconRes = R.drawable.ic_error_24dp,
                                    text = stringResource(R.string.could_not_load_the_song_information),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun MetadataInfoSection(songInfo: SongInfo, modifier: Modifier = Modifier) {
        InfoSection(
            title = stringResource(R.string.metadata_label),
            playerViewModel = playerViewModel,
            modifier = modifier.fillMaxWidth()
        ) {
            InfoView(
                title = stringResource(R.string.album),
                playerViewModel = playerViewModel,
                content = songInfo.album
            )

            InfoView(
                title = stringResource(R.string.artist),
                playerViewModel = playerViewModel,
                content = songInfo.albumArtist
            )

            InfoView(
                title = stringResource(R.string.genre),
                playerViewModel = playerViewModel,
                content = songInfo.genre
            )

            InfoView(
                title = stringResource(R.string.year),
                playerViewModel = playerViewModel,
                content = songInfo.albumYear
            )

            InfoView(
                title = stringResource(R.string.track),
                playerViewModel = playerViewModel,
                content = songInfo.trackNumber
            )

            InfoView(
                title = stringResource(R.string.disc),
                playerViewModel = playerViewModel,
                content = songInfo.discNumber
            )

            InfoView(
                title = stringResource(R.string.composer),
                playerViewModel = playerViewModel,
                content = songInfo.composer
            )

            InfoView(
                title = stringResource(R.string.conductor),
                playerViewModel = playerViewModel,
                content = songInfo.conductor
            )

            InfoView(
                title = stringResource(R.string.publisher),
                playerViewModel = playerViewModel,
                content = songInfo.publisher
            )

            InfoView(
                title = stringResource(R.string.lyricist),
                playerViewModel = playerViewModel,
                content = songInfo.lyricist
            )

            InfoView(
                title = stringResource(R.string.arranger),
                playerViewModel = playerViewModel,
                content = songInfo.arranger
            )
        }
    }

    @Composable
    fun PlayInfoSection(songInfo: SongInfo, modifier: Modifier = Modifier) {
        InfoSection(
            title = stringResource(R.string.play_info),
            playerViewModel = playerViewModel,
            modifier = modifier.fillMaxWidth()
        ) {
            InfoView(
                title = stringResource(R.string.played),
                playerViewModel = playerViewModel,
                content = songInfo.playCount
            )

            InfoView(
                title = stringResource(R.string.skipped),
                playerViewModel = playerViewModel,
                content = songInfo.skipCount
            )

            InfoView(
                title = stringResource(R.string.last_played),
                playerViewModel = playerViewModel,
                content = songInfo.lastPlayedDate
            )
        }
    }

    @Composable
    private fun FileInfoSection(songInfo: SongInfo, modifier: Modifier = Modifier) {
        InfoSection(
            title = stringResource(R.string.file_label),
            playerViewModel = playerViewModel,
            modifier = modifier.fillMaxWidth()
        ) {
            InfoView(
                title = stringResource(R.string.length),
                playerViewModel = playerViewModel,
                content = songInfo.trackLength
            )

            InfoView(
                title = stringResource(R.string.size),
                playerViewModel = playerViewModel,
                content = songInfo.fileSize
            )

            songInfo.audioHeaderInfo?.let { headerInfo ->
                InfoView(
                    title = stringResource(R.string.label_bit_rate),
                    playerViewModel = playerViewModel,
                    content = if (headerInfo.variableBitrate) {
                        "${headerInfo.bitrate} • ${stringResource(R.string.label_variable_bitrate)}"
                    } else {
                        headerInfo.bitrate
                    }
                )

                InfoView(
                    title = stringResource(R.string.label_sampling_rate),
                    playerViewModel = playerViewModel,
                    content = headerInfo.sampleRate
                )

                InfoView(
                    title = stringResource(R.string.label_channels),
                    playerViewModel = playerViewModel,
                    content = headerInfo.channels
                )
            }

            InfoView(
                title = stringResource(R.string.label_file_path),
                playerViewModel = playerViewModel,
                content = songInfo.filePath
            )

            InfoView(
                title = stringResource(R.string.label_last_modified),
                playerViewModel = playerViewModel,
                content = songInfo.dateModified
            )

            InfoView(
                title = stringResource(R.string.comment),
                playerViewModel = playerViewModel,
                content = songInfo.comment
            )

            InfoView(
                title = stringResource(R.string.replay_gain),
                playerViewModel = playerViewModel,
                content = songInfo.replayGain
            )
        }
    }

    @Composable
    private fun InfoView(
        title: String,
        content: String?,
        playerViewModel: PlayerViewModel,
        modifier: Modifier = Modifier
    ) {
        if (!content.isNullOrEmpty()) {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = playerViewModel.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = content,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    color = playerViewModel.colorScheme.surface,
                    modifier = Modifier.weight(1.5f)
                )
            }
        }
    }

    @Composable
    private fun InfoSection(
        title: String,
        modifier: Modifier = Modifier,
        playerViewModel: PlayerViewModel,
        content: @Composable () -> Unit
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(playerViewModel.colorScheme.primaryColor)
            ),
            modifier = modifier
        ) {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyLarge,
                color = playerViewModel.colorScheme.surface,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
                    .padding(top = 8.dp)
            ) {
                content()
            }
        }
    }
}