package com.ttop.audiodeck.ui.screen.player.cover

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.extensions.keepScreenOn
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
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
            setContent {
                AudioDeckTheme {
                    CoverLyricsScreen(
                        lyricsViewModel,
                        playerViewModel,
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
                        })
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle(Lifecycle.State.RESUMED) {
            playerViewModel.isPlayingFlow.collect { isPlaying ->
                activity?.keepScreenOn(isPlaying)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        activity?.keepScreenOn(false)
    }
}