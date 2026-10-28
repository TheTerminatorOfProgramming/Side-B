/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.dialogs

import android.app.Dialog
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.files.saveTreeUri
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

class SAFDialog : BottomSheetDialogFragment() {

    private lateinit var documentTreeLauncher: ActivityResultLauncher<Uri?>

    interface SAFResultListener {
        fun onSAFResult(treeUri: Uri?)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        documentTreeLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { result ->
            val listener = listener
            if (result != null) {
                listener?.onSAFResult(context?.saveTreeUri(result))
            } else {
                listener?.onSAFResult(null)
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    SAFBottomSheet(
                        onShowFilesClick = {
                            documentTreeLauncher.launch(null)
                            dismiss()
                        },
                        onCancelClick = {
                            listener?.onSAFResult(null)
                            dismiss()
                        }
                    )
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private val listener: SAFResultListener?
        get() = (parentFragment as? SAFResultListener) ?: (activity as? SAFResultListener)

    companion object {
        const val TAG = "SAFDialog"

        fun <T> show(activity: T) where T : AppCompatActivity, T : SAFResultListener? {
            SAFDialog().show(activity.supportFragmentManager, TAG)
        }

        fun <T> show(fragment: T) where T : Fragment, T : SAFResultListener? {
            SAFDialog().show(fragment.childFragmentManager, TAG)
        }
    }
}

@Composable
fun SAFBottomSheet(
    onShowFilesClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val context = LocalContext.current
    val primaryColor = Color(context.primaryColor())
    val surfaceColor = Color(context.surfaceColor())

    ShuffleBottomSheetDialogSurface(
        title = {
            Text(
                stringResource(R.string.saf_access_required_title),
                color = primaryColor
            )
        },
        titleStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.saf_access_required_message),
                style = MaterialTheme.typography.bodyMedium,
                color = primaryColor
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancelClick) {
                    Text(stringResource(android.R.string.cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onShowFilesClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.saf_show_files_button),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
