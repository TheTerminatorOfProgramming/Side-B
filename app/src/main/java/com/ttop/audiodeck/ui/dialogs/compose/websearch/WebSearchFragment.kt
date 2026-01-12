package com.ttop.audiodeck.ui.dialogs.compose.websearch

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.navigation.fragment.navArgs
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.getValue

class WebSearchFragment: BottomSheetDialogFragment() {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    private val navArgs: WebSearchFragmentArgs by navArgs()

    private val song: Song
        get() = navArgs.extraSong

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        dialog?.setOnShowListener { dialogInterface ->
            val bottomSheetDialog = dialogInterface as BottomSheetDialog
            bottomSheetDialog.behavior.apply {
                isFitToContents = true
                skipCollapsed = true
                peekHeight = dip(R.dimen.shuffle_height)
                //isDraggable = false
                maxHeight = peekHeight
            }
        }

        return ComposeView(requireContext()).apply {
            setContent {
                AudioDeckTheme {
                    WebSearchBottomSheet(
                        playerViewModel = playerViewModel,
                        song = song,
                        context =  requireActivity()
                    )
                }
            }
        }
    }
}