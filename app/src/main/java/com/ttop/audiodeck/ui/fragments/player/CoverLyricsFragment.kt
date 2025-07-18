package com.ttop.audiodeck.ui.fragments.player

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.fragments.player.base.goToDestination
import com.ttop.audiodeck.ui.screens.lyrics.CoverLyricsScreen
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.viewmodels.lyrics.LyricsViewModel
import com.ttop.audiodeck.viewmodels.player.PlayerViewModel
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
                        onExpandClick = {
                            goToDestination(requireActivity(), R.id.nav_lyrics)
                        })
                }
            }
        }
    }
}