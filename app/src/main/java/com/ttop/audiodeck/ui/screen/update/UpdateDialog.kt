package com.ttop.audiodeck.ui.screen.update

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.remote.github.model.GitHubRelease
import com.ttop.audiodeck.databinding.DialogUpdateInfoBinding
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.resources.lighten
import com.ttop.audiodeck.extensions.resources.setMarkdownText
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.showToast
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class UpdateDialog : BottomSheetDialogFragment(), View.OnClickListener {

    private var _binding: DialogUpdateInfoBinding? = null
    private val binding get() = _binding!!
    private val viewModel by activityViewModel<UpdateViewModel>()

    private var release: GitHubRelease? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        release = viewModel.latestRelease
        _binding = DialogUpdateInfoBinding.inflate(layoutInflater)
        binding.updateDialog.backgroundTintList = surfaceColor().lighten(0.05f).toColorStateList()
        binding.infoAction.setOnClickListener(this)
        binding.downloadAction.setOnClickListener(this)
        binding.versionName.text = release!!.name
        if (release!!.body.isNotEmpty()) {
            binding.versionInfo.setMarkdownText(release!!.body)
        } else {
            binding.versionInfo.isVisible = false
        }
        val dialog = BottomSheetDialog(requireContext()).also {
            it.setContentView(binding.root)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
        return dialog
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        release?.setIgnored()
    }

    override fun onClick(view: View) {
        when (view) {
            binding.infoAction -> {
                release?.let {
                    requireContext().openUrl(it.url)
                }
            }

            binding.downloadAction -> {
                release?.let {
                    viewModel.downloadUpdate(requireContext(), it)
                    showToast(R.string.downloading_update)
                }
                dismiss()
            }
        }
    }
}