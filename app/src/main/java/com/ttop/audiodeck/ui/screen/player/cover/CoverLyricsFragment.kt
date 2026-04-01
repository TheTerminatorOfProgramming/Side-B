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
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.base.AbsPlayerFragment
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.screen.lyrics.CoverLyricsScreen
import com.ttop.audiodeck.ui.screen.lyrics.LyricsEditorFragmentArgs
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerGesturesController
import com.ttop.audiodeck.ui.screen.player.PlayerGesturesController.GestureType
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.tageditor.SongTagEditorActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class CoverLyricsFragment : Fragment() {

    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val playerViewModel: PlayerViewModel by activityViewModel()

    private var gesturesController: PlayerGesturesController? = null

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
        val gesturesListener = generateSequence(parentFragment) { it.parentFragment }
            .filterIsInstance<AbsPlayerFragment>()
            .firstOrNull()

        if (gesturesListener != null) {
            gesturesController = PlayerGesturesController(
                context = view.context,
                acceptedGestures = setOf(
                    GestureType.Fling(GestureType.Fling.DIRECTION_UP),
                    GestureType.Fling(GestureType.Fling.DIRECTION_LEFT),
                    GestureType.Fling(GestureType.Fling.DIRECTION_RIGHT)
                ),
                listener = gesturesListener
            )
            view.setOnTouchListener(gesturesController)
        }
    }

    override fun onDestroyView() {
        view?.setOnTouchListener(null)
        gesturesController?.release()
        gesturesController = null
        super.onDestroyView()
    }
}