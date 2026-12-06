package com.ttop.audiodeck.ui.screen.update

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.textview.MaterialTextView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.remote.github.model.GitHubRelease
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.setMarkdownText
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class UpdateDialog : BottomSheetDialogFragment() {

    private val viewModel by activityViewModel<UpdateViewModel>()
    private var release: GitHubRelease? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val latestRelease = viewModel.latestRelease
        release = latestRelease

        if (latestRelease == null) {
            dismissAllowingStateLoss()
            return BottomSheetDialog(requireContext(), theme)
        }

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    val context = LocalContext.current
                    val primaryColor = Color(context.primaryColor())

                    ShuffleBottomSheetDialogSurface {
                        UpdateDialogContent(
                            versionName = latestRelease.name,
                            releaseBody = latestRelease.body,
                            primaryColor = primaryColor,
                            onMoreInfoClick = {
                                requireContext().openUrl(latestRelease.url)
                            },
                            onDownloadClick = {
                                viewModel.downloadUpdate(requireContext(), latestRelease)
                                showToast(R.string.downloading_update)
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

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        release?.setIgnored()
    }
}

@Composable
private fun UpdateDialogContent(
    versionName: String,
    releaseBody: String,
    primaryColor: Color,
    onMoreInfoClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    val isPreview = LocalInspectionMode.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.update_available_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = versionName,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            color = primaryColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (releaseBody.isNotEmpty()) {
            val bodyColor = primaryColor.copy(alpha = 0.85f)
            if (isPreview) {
                Text(
                    text = releaseBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bodyColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                )
            } else {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp)
                        .padding(horizontal = 8.dp),
                    factory = { ctx ->
                        MaterialTextView(ctx).apply {
                            textSize = 14f
                            setTextColor(bodyColor.toArgb())
                            setLinkTextColor(primaryColor.toArgb())
                        }
                    },
                    update = { textView: TextView ->
                        textView.setTextColor(bodyColor.toArgb())
                        textView.setLinkTextColor(primaryColor.toArgb())
                        textView.setMarkdownText(releaseBody)
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onMoreInfoClick,
                border = BorderStroke(1.dp, primaryColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(R.string.more_info_action),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onDownloadClick,
                border = BorderStroke(1.dp, primaryColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_download_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.download_action),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun UpdateDialogContentPreview() {
    MaterialTheme {
        UpdateDialogContent(
            versionName = "AudioDeck v2.4.0",
            releaseBody = "- Improved waveform seekbar caching\n- Migrated dialogs and editors to Jetpack Compose\n- Bug fixes and stability improvements",
            primaryColor = MaterialTheme.colorScheme.primary,
            onMoreInfoClick = {},
            onDownloadClick = {}
        )
    }
}
