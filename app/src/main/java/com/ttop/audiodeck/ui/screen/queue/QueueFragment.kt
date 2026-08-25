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

package com.ttop.audiodeck.ui.screen.queue

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.getActivityFromContext
import com.ttop.audiodeck.extensions.getShareSongIntent
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.navigation.songDetailArgs
import com.ttop.audiodeck.extensions.toChooser
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.dialogs.playlists.AddToPlaylistDialog
import com.ttop.audiodeck.ui.dialogs.songs.DeleteSongsDialog
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.info.SongDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.getValue

/**
 * @author Christians M. A. (mardous)
 */
class QueueFragment : BottomSheetDialogFragment() {

    private val playerViewModel: PlayerViewModel by activityViewModel()

    private val arguments: QueueFragmentArgs by navArgs()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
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
                    QueueScreen(
                        onAddToPlaylistClick = { songs ->
                            AddToPlaylistDialog.create(songs)
                                .show(childFragmentManager, "ADD_TO_PLAYLIST")
                        },
                        onDeleteSongClick = { song ->
                            DeleteSongsDialog.create(song)
                                .show(childFragmentManager, "DELETE_SONGS")
                        },
                        onShareClick = { song ->
                            startActivity(
                                requireContext()
                                    .getShareSongIntent(song)
                                    .toChooser(getString(R.string.action_share))
                            )
                        },
                        isFromPlayer = arguments.fromPlayer,
                        onDetailsClick = { song ->
                            goToDestination(
                                activity = requireActivity(),
                                destinationId = R.id.nav_song_details,
                                args = SongDetailFragmentArgs.Builder(song)
                                    .setFromPlayer(arguments.fromPlayer)
                                    .build()
                                    .toBundle()
                            )
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect { queue ->
                if (queue.isEmpty()) {
                    findNavController().navigateUp()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (arguments.fromPlayer && playerViewModel.queue.isNotEmpty()) {
            (activity as? MainActivity)?.expandPanel()
        }
    }
}