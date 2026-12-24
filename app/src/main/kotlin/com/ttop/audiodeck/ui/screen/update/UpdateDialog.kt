package com.ttop.audiodeck.ui.screen.update

import android.app.Dialog
import android.os.Bundle
import android.text.format.Formatter
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.textview.MaterialTextView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.remote.github.model.GitHubRelease
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.setMarkdownText
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.io.File

class UpdateDialog : BottomSheetDialogFragment() {

    private val viewModel by activityViewModel<UpdateViewModel>()

    private val unknownSourcesLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val ctx = context ?: return@registerForActivityResult
        viewModel.onUnknownSourcesPermissionResult(ctx)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val latestRelease = viewModel.latestRelease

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
                    val globalDownloadState by viewModel.downloadState.collectAsStateWithLifecycle()
                    val activeDownloadState = globalDownloadState.forRelease(latestRelease)
                    val resolvedAsset = remember(latestRelease) { latestRelease.getBestApkAsset() }

                    ShuffleBottomSheetDialogSurface {
                        UpdateDialogContent(
                            versionName = latestRelease.name,
                            releaseBody = latestRelease.body,
                            assetAbi = resolvedAsset?.abi,
                            assetSizeBytes = resolvedAsset?.size ?: 0L,
                            primaryColor = primaryColor,
                            installState = activeDownloadState,
                            onMoreInfoClick = {
                                requireContext().openUrl(latestRelease.url)
                            },
                            onDownloadClick = {
                                viewModel.downloadUpdate(latestRelease)
                            },
                            onCancelDownloadClick = {
                                viewModel.cancelDownload()
                            },
                            onInstallClick = {
                                viewModel.installDownloadedUpdate(requireContext())
                            },
                            onIgnoreClick = {
                                latestRelease.setIgnored()
                                dismiss()
                            },
                            onAllowInstallPermissionClick = {
                                unknownSourcesLauncher.launch(
                                    viewModel.createUnknownSourcesSettingsIntent(requireContext())
                                )
                            },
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
        const val TAG = "UPDATE_FOUND"
    }
}

private fun UpdateInstallState.forRelease(target: GitHubRelease): UpdateInstallState {
    return if (releaseOrNull()?.tag == target.tag) this else UpdateInstallState.Idle
}

@StringRes
internal fun UpdateFailureReason.toMessageRes(): Int = when (this) {
    UpdateFailureReason.NO_APK_ASSET -> R.string.update_error_no_apk
    UpdateFailureReason.UNTRUSTED_URL -> R.string.update_error_untrusted_url
    UpdateFailureReason.NETWORK_ERROR -> R.string.update_error_network
    UpdateFailureReason.INSUFFICIENT_STORAGE -> R.string.update_error_insufficient_storage
    UpdateFailureReason.CHECKSUM_MISMATCH -> R.string.update_error_checksum_mismatch
    UpdateFailureReason.PACKAGE_MISMATCH -> R.string.update_error_package_mismatch
    UpdateFailureReason.INVALID_PACKAGE -> R.string.update_error_invalid_package
    UpdateFailureReason.INSTALLER_UNAVAILABLE -> R.string.update_error_installer_unavailable
    UpdateFailureReason.INSTALL_CONFLICT -> R.string.update_error_install_conflict
    UpdateFailureReason.INSTALL_INCOMPATIBLE -> R.string.update_error_install_incompatible
    UpdateFailureReason.INSTALL_BLOCKED -> R.string.update_error_install_blocked
    UpdateFailureReason.INSTALL_FAILED -> R.string.update_error_install_failed
    UpdateFailureReason.INSTALL_NOT_SUPPORTED -> R.string.update_error_not_supported
}

@Composable
private fun UpdateDialogContent(
    versionName: String,
    releaseBody: String,
    assetAbi: String?,
    assetSizeBytes: Long,
    primaryColor: Color,
    installState: UpdateInstallState,
    onMoreInfoClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownloadClick: () -> Unit,
    onInstallClick: () -> Unit,
    onIgnoreClick: () -> Unit,
    onAllowInstallPermissionClick: () -> Unit,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val assetMetadataText = if (assetSizeBytes > 0L) {
        val abiLabel = assetAbi ?: stringResource(R.string.update_apk_universal)
        val sizeLabel = if (isPreview) {
            "${assetSizeBytes / (1024 * 1024)} MB"
        } else {
            Formatter.formatShortFileSize(context, assetSizeBytes)
        }
        stringResource(R.string.update_asset_metadata, abiLabel, sizeLabel)
    } else {
        null
    }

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

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = versionName,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                color = primaryColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (assetMetadataText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = primaryColor.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = assetMetadataText,
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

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

        UpdateStatusCard(
            installState = installState,
            primaryColor = primaryColor
        )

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

            when (installState) {
                is UpdateInstallState.Idle -> {
                    UpdatePrimaryActionButton(
                        text = stringResource(R.string.download_and_install_action),
                        iconRes = R.drawable.ic_download_24dp,
                        primaryColor = primaryColor,
                        onClick = onDownloadClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                is UpdateInstallState.Downloading -> {
                    OutlinedButton(
                        onClick = onCancelDownloadClick,
                        border = BorderStroke(1.dp, primaryColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cancel_download_action),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                is UpdateInstallState.ReadyToInstall -> {
                    UpdatePrimaryActionButton(
                        text = stringResource(R.string.install_update_action),
                        iconRes = R.drawable.ic_update_24dp,
                        primaryColor = primaryColor,
                        onClick = onInstallClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                is UpdateInstallState.Installing -> {
                    UpdatePrimaryActionButton(
                        text = stringResource(R.string.install_update_action),
                        iconRes = R.drawable.ic_update_24dp,
                        primaryColor = primaryColor,
                        enabled = installState.awaitingUserConfirmation,
                        onClick = onInstallClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                is UpdateInstallState.Installed -> {
                    UpdatePrimaryActionButton(
                        text = stringResource(R.string.update_installed_status),
                        iconRes = R.drawable.ic_check_24dp,
                        primaryColor = primaryColor,
                        enabled = false,
                        onClick = {},
                        modifier = Modifier.weight(1f)
                    )
                }

                is UpdateInstallState.PermissionRequired -> {
                    UpdatePrimaryActionButton(
                        text = stringResource(R.string.allow_and_install_action),
                        iconRes = R.drawable.ic_settings_applications_24dp,
                        primaryColor = primaryColor,
                        onClick = onAllowInstallPermissionClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                is UpdateInstallState.Failed -> {
                    UpdatePrimaryActionButton(
                        text = stringResource(R.string.retry_download_action),
                        iconRes = R.drawable.ic_refresh_24dp,
                        primaryColor = primaryColor,
                        onClick = onDownloadClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (installState is UpdateInstallState.Idle) {
            TextButton(
                onClick = onIgnoreClick,
                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor.copy(alpha = 0.78f))
            ) {
                Text(
                    text = stringResource(R.string.ignore_update_action),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun UpdatePrimaryActionButton(
    text: String,
    iconRes: Int,
    primaryColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        border = BorderStroke(1.dp, if (enabled) primaryColor else primaryColor.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = primaryColor.copy(alpha = 0.14f),
            contentColor = primaryColor,
            disabledContainerColor = primaryColor.copy(alpha = 0.06f),
            disabledContentColor = primaryColor.copy(alpha = 0.5f)
        ),
        modifier = modifier
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UpdateStatusCard(
    installState: UpdateInstallState,
    primaryColor: Color
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    when (installState) {
        is UpdateInstallState.Idle -> Unit

        is UpdateInstallState.Downloading -> {
            val progress = installState.progress
            val progressPercent = installState.progressPercent
            val statusText = if (progressPercent != null) {
                stringResource(R.string.update_downloading_progress, progressPercent)
            } else {
                stringResource(R.string.downloading_update)
            }
            val bytesText = if (installState.totalBytes > 0L) {
                val downloadedStr = if (isPreview) {
                    "${installState.downloadedBytes / (1024 * 1024)} MB"
                } else {
                    Formatter.formatShortFileSize(context, installState.downloadedBytes)
                }
                val totalStr = if (isPreview) {
                    "${installState.totalBytes / (1024 * 1024)} MB"
                } else {
                    Formatter.formatShortFileSize(context, installState.totalBytes)
                }
                stringResource(R.string.update_downloading_bytes, downloadedStr, totalStr)
            } else if (installState.downloadedBytes > 0L) {
                if (isPreview) {
                    "${installState.downloadedBytes / (1024 * 1024)} MB"
                } else {
                    Formatter.formatShortFileSize(context, installState.downloadedBytes)
                }
            } else {
                null
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = primaryColor.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelLarge,
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (bytesText != null) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = bytesText,
                                style = MaterialTheme.typography.labelMedium,
                                color = primaryColor.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        }
                    }

                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = primaryColor,
                            trackColor = primaryColor.copy(alpha = 0.2f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        LinearProgressIndicator(
                            color = primaryColor,
                            trackColor = primaryColor.copy(alpha = 0.2f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        is UpdateInstallState.Installing -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = primaryColor.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (installState.awaitingUserConfirmation) {
                                R.string.update_confirm_install_status
                            } else {
                                R.string.update_installing_status
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = primaryColor
                    )
                    if (!installState.awaitingUserConfirmation) {
                        LinearProgressIndicator(
                            color = primaryColor,
                            trackColor = primaryColor.copy(alpha = 0.2f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        is UpdateInstallState.ReadyToInstall -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = primaryColor.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(
                            if (installState.wasCancelledByUser) {
                                R.drawable.ic_info_24dp
                            } else {
                                R.drawable.ic_check_24dp
                            }
                        ),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(
                            when {
                                installState.wasCancelledByUser -> R.string.update_install_cancelled_status
                                installState.installerLaunched -> R.string.update_installer_opened
                                else -> R.string.update_ready_to_install
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = primaryColor
                    )
                }
            }
        }

        is UpdateInstallState.Installed -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = primaryColor.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.update_installed_status),
                        style = MaterialTheme.typography.bodyMedium,
                        color = primaryColor
                    )
                }
            }
        }

        is UpdateInstallState.PermissionRequired -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = primaryColor.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings_applications_24dp),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.update_install_permission_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = primaryColor
                    )
                }
            }
        }

        is UpdateInstallState.Failed -> {
            val errorColor = MaterialTheme.colorScheme.error
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_error_24dp),
                        contentDescription = null,
                        tint = errorColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(installState.reason.toMessageRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = errorColor
                    )
                }
            }
        }
    }
}

private val previewRelease = GitHubRelease(
    name = "AudioDeck v3.4.0",
    tag = "3.4.0",
    url = "https://github.com/TheTerminatorOfProgramming/AudioDeckReleases",
    date = "2026-12-21T00:00:00Z",
    body = "- Revamped in-app update manager with automatic installation\n- Improved player layouts on large screens\n- Bug fixes and stability improvements",
    downloads = emptyList()
)

@Preview(name = "Update Dialog Idle", showBackground = true)
@Composable
private fun UpdateDialogContentPreview() {
    MaterialTheme {
        UpdateDialogContent(
            versionName = previewRelease.name,
            releaseBody = previewRelease.body,
            assetAbi = "arm64-v8a",
            assetSizeBytes = 28L * 1024 * 1024,
            primaryColor = MaterialTheme.colorScheme.primary,
            installState = UpdateInstallState.Idle,
            onMoreInfoClick = {},
            onDownloadClick = {},
            onCancelDownloadClick = {},
            onInstallClick = {},
            onIgnoreClick = {},
            onAllowInstallPermissionClick = {}
        )
    }
}

@Preview(name = "Update Dialog Downloading", showBackground = true)
@Composable
private fun UpdateDialogDownloadingPreview() {
    MaterialTheme {
        UpdateDialogContent(
            versionName = previewRelease.name,
            releaseBody = previewRelease.body,
            assetAbi = "arm64-v8a",
            assetSizeBytes = 28L * 1024 * 1024,
            primaryColor = MaterialTheme.colorScheme.primary,
            installState = UpdateInstallState.Downloading(
                release = previewRelease,
                assetName = "AudioDeck-3.4.0-arm64-v8a.apk",
                downloadedBytes = 14L * 1024 * 1024,
                totalBytes = 28L * 1024 * 1024
            ),
            onMoreInfoClick = {},
            onDownloadClick = {},
            onCancelDownloadClick = {},
            onInstallClick = {},
            onIgnoreClick = {},
            onAllowInstallPermissionClick = {}
        )
    }
}

@Preview(name = "Update Dialog Installing", showBackground = true)
@Composable
private fun UpdateDialogInstallingPreview() {
    MaterialTheme {
        UpdateDialogContent(
            versionName = previewRelease.name,
            releaseBody = previewRelease.body,
            assetAbi = "arm64-v8a",
            assetSizeBytes = 28L * 1024 * 1024,
            primaryColor = MaterialTheme.colorScheme.primary,
            installState = UpdateInstallState.Installing(
                release = previewRelease,
                apkFile = File("AudioDeck-3.4.0-arm64-v8a.apk"),
                awaitingUserConfirmation = false
            ),
            onMoreInfoClick = {},
            onDownloadClick = {},
            onCancelDownloadClick = {},
            onInstallClick = {},
            onIgnoreClick = {},
            onAllowInstallPermissionClick = {}
        )
    }
}
