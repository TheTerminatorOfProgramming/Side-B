package com.ttop.audiodeck.ui.screen.backup

import android.app.Dialog
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.backup.BackupDirectoryHelper
import com.ttop.audiodeck.data.local.backup.BackupDirectoryStatus
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.SideBTheme

class BackupFolderMissingDialog : BottomSheetDialogFragment() {

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val ctx = context ?: return@registerForActivityResult
        if (treeUri == null) return@registerForActivityResult

        if (BackupDirectoryHelper.saveBackupDirectory(ctx, treeUri)) {
            ctx.showToast(R.string.backup_folder_selected_successfully)
            dismissAllowingStateLoss()
        } else {
            ctx.showToast(R.string.backup_failed)
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val statusName = arguments?.getString(ARG_STATUS)
        val status = BackupDirectoryStatus.entries.firstOrNull { it.name == statusName }
            ?: BackupDirectoryStatus.NotFound

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                SideBTheme {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val surfaceColor = MaterialTheme.colorScheme.surface

                    ShuffleBottomSheetDialogSurface {
                        BackupFolderMissingDialogContent(
                            status = status,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onSelectFolderClick = {
                                folderPickerLauncher.launch(null)
                            },
                            onDismissClick = {
                                dismiss()
                            }
                        )
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    companion object {
        const val TAG = "BackupFolderMissingDialog"
        private const val ARG_STATUS = "arg_status"

        fun newInstance(status: BackupDirectoryStatus): BackupFolderMissingDialog {
            return BackupFolderMissingDialog().apply {
                arguments = Bundle().apply {
                    putString(ARG_STATUS, status.name)
                }
            }
        }
    }
}

@Composable
private fun BackupFolderMissingDialogContent(
    status: BackupDirectoryStatus,
    primaryColor: Color,
    surfaceColor: Color,
    onSelectFolderClick: () -> Unit,
    onDismissClick: () -> Unit,
) {
    val messageRes = if (status == BackupDirectoryStatus.NotConfigured) {
        R.string.backup_folder_not_configured_message
    } else {
        R.string.backup_folder_missing_message
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_settings_backup_restore_24dp),
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = stringResource(R.string.backup_folder_missing_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = primaryColor
            )
        }

        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = primaryColor.copy(alpha = 0.85f)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onDismissClick,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor)
            ) {
                Text(
                    text = stringResource(R.string.not_now_action),
                    maxLines = 1,
                    softWrap = false
                )
            }

            Button(
                onClick = onSelectFolderClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_folder_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.select_backup_folder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
