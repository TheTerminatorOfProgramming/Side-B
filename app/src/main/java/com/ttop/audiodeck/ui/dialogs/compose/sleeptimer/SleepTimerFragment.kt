@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.dialogs.compose.sleeptimer

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.getValue

class SleepTimerFragment: BottomSheetDialogFragment() {

    private val viewModel: SleepTimerViewModel by viewModel()

    private val playerViewModel: PlayerViewModel by activityViewModel()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent {
                AudioDeckTheme {
                    SleepTimerBottomSheet(
                        viewModel = viewModel,
                        playerViewModel = playerViewModel
                    )
                }
            }
        }
    }
}