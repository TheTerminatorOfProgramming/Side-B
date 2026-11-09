/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.player.cover

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.screen.lyrics.CoverLyricsScreen
import com.ttop.audiodeck.ui.screen.lyrics.LyricsEditorFragmentArgs
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.tageditor.SongTagEditorActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class CoverLyricsFragment : Fragment() {

    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val playerViewModel: PlayerViewModel by activityViewModel()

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
                    CoverLyricsScreen(
                        lyricsViewModel = lyricsViewModel,
                        onEditorClick = {
                            goToDestination(
                                requireActivity(),
                                R.id.nav_lyrics_editor,
                                LyricsEditorFragmentArgs.Builder(playerViewModel.currentSong)
                                    .build()
                                    .toBundle()
                            )
                        },
                        onTagClick = {
                            val tagEditorIntent =
                                Intent(requireContext(), SongTagEditorActivity::class.java)
                            tagEditorIntent.putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.song(playerViewModel.currentSong))
                            startActivity(tagEditorIntent)
                        },
                        onCloseClick = {
                            view?.performHapticFeedback()
                            Preferences.showLyricsOnCover = !Preferences.showLyricsOnCover
                        },
                        onDoubleTap = {
                            if (Preferences.nowPlayingScreen == NowPlayingScreen.Float) {
                                view?.performHapticFeedback()
                                val floatPlayerFrag = generateSequence(parentFragment) { it.parentFragment }
                                    .filterIsInstance<com.ttop.audiodeck.ui.screen.player.styles.floatstyle.FloatPlayerFragment>()
                                    .firstOrNull()
                                floatPlayerFrag?.toggleControlsVisibility()
                            }
                        },
                        onLongPress = {
                            view?.performHapticFeedback()
                            Preferences.showLyricsOnCover = !Preferences.showLyricsOnCover
                        }
                    )
                }
            }
        }
    }
}
