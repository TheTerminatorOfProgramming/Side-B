package com.ttop.audiodeck.ui.dialogs.compose.ringtone

import android.os.Bundle
import android.provider.Settings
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
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import kotlin.getValue

class RingtoneFragment: BottomSheetDialogFragment() {
    private val navArgs: RingtoneFragmentArgs by navArgs()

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
                    if (!Settings.System.canWrite(requireContext())) {
                        RingtonePermissionBottomSheet(
                            song = song
                        )
                    } else {
                        RingtoneBottomSheet(
                            song = song
                        )
                    }
                }
            }
        }
    }
}