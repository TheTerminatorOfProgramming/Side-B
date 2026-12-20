@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.dialogs.compose.radiustest

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences

class RadiusTestFragment : BottomSheetDialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val initialRadius = Preferences.bottomSheetCornerRadius.coerceIn(
            MIN_CORNER_RADIUS,
            MAX_CORNER_RADIUS
        )
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    RadiusTestBottomSheet(
                        initialRadius = initialRadius,
                        onConfirm = { newRadius ->
                            Preferences.bottomSheetCornerRadius = newRadius
                            dismiss()
                        },
                        onCancel = {
                            dismiss()
                        }
                    )
                }
            }
        }

        return BottomSheetDialog(requireContext()).also { dialog ->
            dialog.setContentView(view)
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.skipCollapsed = true
        }
    }
}
