package com.ttop.audiodeck.ui.screen.notice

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.textview.MaterialTextView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.remote.notice.AppNotice
import com.ttop.audiodeck.data.remote.notice.AppNoticeFilter
import com.ttop.audiodeck.data.remote.notice.AppNoticeSeverity
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.resources.setMarkdownText
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.ui.theme.ThemedColorSchemeFactory
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class AppNoticeDialog : BottomSheetDialogFragment() {

    private val viewModel by activityViewModel<AppNoticeViewModel>()
    private var displayedNotices: List<AppNotice> = emptyList()
    private var markedDismissed = false

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val notices = viewModel.activeNotices
        displayedNotices = notices

        if (notices.isEmpty()) {
            dismissAllowingStateLoss()
            return BottomSheetDialog(requireContext(), theme)
        }

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                SideBTheme {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val surfaceColor = MaterialTheme.colorScheme.surface

                    ShuffleBottomSheetDialogSurface {
                        AppNoticeDialogContent(
                            notices = notices,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onActionUrlClick = { url ->
                                if (AppNoticeFilter.isSafeActionUrl(url)) {
                                    requireContext().openUrl(url.trim())
                                }
                            },
                            onDismissClick = {
                                markNoticesReadOnce()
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

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        if (activity?.isChangingConfigurations != true) {
            markNoticesReadOnce()
        }
    }

    private fun markNoticesReadOnce() {
        if (!markedDismissed && displayedNotices.isNotEmpty()) {
            markedDismissed = true
            viewModel.markDismissed(displayedNotices)
        }
    }

    companion object {
        const val TAG = "APP_NOTICE_DIALOG"
    }
}

private const val MIN_BADGE_CONTRAST_RATIO = 5.5
private const val NOTICE_CARD_TINT_ALPHA = 0.08f
private const val BADGE_PILL_TINT_ALPHA = 0.12f

private val LightCriticalBadgeColor = Color(0xFF9F1C15)
private val DarkCriticalBadgeColor = Color(0xFFFF9E96)
private val LightWarningBadgeColor = Color(0xFF8A4F00)
private val DarkWarningBadgeColor = Color(0xFFFFCA6B)
private val LightResolvedBadgeColor = Color(0xFF145A23)
private val DarkResolvedBadgeColor = Color(0xFF97D89A)

internal fun contrastRatio(foreground: Color, background: Color): Double {
    val fgLum = foreground.luminance().toDouble()
    val bgLum = background.luminance().toDouble()
    val lighter = maxOf(fgLum, bgLum)
    val darker = minOf(fgLum, bgLum)
    return (lighter + 0.05) / (darker + 0.05)
}

internal fun resolveNoticeBadgeColor(
    severity: AppNoticeSeverity,
    primaryColor: Color,
    surfaceColor: Color
): Color {
    val opaquePrimary = primaryColor.copy(alpha = 1f)
    if (severity == AppNoticeSeverity.Info) return opaquePrimary

    val opaqueSurface = surfaceColor.copy(alpha = 1f)
    val cardBackground = opaquePrimary.copy(alpha = NOTICE_CARD_TINT_ALPHA).compositeOver(opaqueSurface)
    val isLightSurface = contrastRatio(Color.Black, cardBackground) >= contrastRatio(Color.White, cardBackground)

    val semanticCandidate = when (severity) {
        AppNoticeSeverity.Critical -> if (isLightSurface) LightCriticalBadgeColor else DarkCriticalBadgeColor
        AppNoticeSeverity.Warning -> if (isLightSurface) LightWarningBadgeColor else DarkWarningBadgeColor
        AppNoticeSeverity.Resolved -> if (isLightSurface) LightResolvedBadgeColor else DarkResolvedBadgeColor
    }

    fun contrastOnPill(candidate: Color): Double {
        val pillBackground = candidate.copy(alpha = BADGE_PILL_TINT_ALPHA).compositeOver(cardBackground)
        return contrastRatio(candidate, pillBackground)
    }

    if (contrastOnPill(semanticCandidate) >= MIN_BADGE_CONTRAST_RATIO) {
        return semanticCandidate
    }

    val anchor = if (isLightSurface) Color.Black else Color.White
    for (step in 1..6) {
        val nudged = lerp(semanticCandidate, anchor, step * 0.15f)
        if (contrastOnPill(nudged) >= MIN_BADGE_CONTRAST_RATIO) {
            return nudged
        }
    }

    return if (contrastOnPill(opaquePrimary) >= contrastOnPill(anchor)) opaquePrimary else anchor
}

@Composable
private fun AppNoticeDialogContent(
    notices: List<AppNotice>,
    primaryColor: Color,
    surfaceColor: Color,
    onActionUrlClick: (String) -> Unit,
    onDismissClick: () -> Unit
) {
    val headerTitle = if (notices.size == 1) {
        stringResource(R.string.app_notice_dialog_title)
    } else {
        stringResource(R.string.app_notice_dialog_title_plural)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = headerTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        notices.forEach { notice ->
            AppNoticeCard(
                notice = notice,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                onActionUrlClick = onActionUrlClick
            )
        }

        Button(
            onClick = onDismissClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryColor,
                contentColor = surfaceColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
        ) {
            Text(
                text = stringResource(R.string.app_notice_got_it_action),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AppNoticeCard(
    notice: AppNotice,
    primaryColor: Color,
    surfaceColor: Color,
    onActionUrlClick: (String) -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val severity = notice.parsedSeverity
    val badgeColor = resolveNoticeBadgeColor(
        severity = severity,
        primaryColor = primaryColor,
        surfaceColor = surfaceColor
    )
    val badgeIconRes = when (severity) {
        AppNoticeSeverity.Critical,
        AppNoticeSeverity.Warning -> R.drawable.ic_error_24dp
        AppNoticeSeverity.Resolved -> R.drawable.ic_check_24dp
        AppNoticeSeverity.Info -> R.drawable.ic_info_24dp
    }
    val badgeLabel = when (severity) {
        AppNoticeSeverity.Critical -> stringResource(R.string.app_notice_badge_critical)
        AppNoticeSeverity.Warning -> stringResource(R.string.app_notice_badge_warning)
        AppNoticeSeverity.Resolved -> stringResource(R.string.app_notice_badge_resolved)
        AppNoticeSeverity.Info -> stringResource(R.string.app_notice_badge_info)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = primaryColor.copy(alpha = NOTICE_CARD_TINT_ALPHA),
        border = BorderStroke(
            width = 1.dp,
            color = badgeColor.copy(alpha = if (severity == AppNoticeSeverity.Info) 0.24f else 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = BADGE_PILL_TINT_ALPHA)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(badgeIconRes),
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeColor
                        )
                    }
                }

                val publishedAt = notice.publishedAt?.trim().orEmpty()
                if (publishedAt.isNotEmpty()) {
                    Text(
                        text = publishedAt,
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = notice.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = primaryColor
            )

            val bodyColor = primaryColor.copy(alpha = 0.88f)
            if (isPreview) {
                Text(
                    text = notice.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bodyColor,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 20.dp),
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
                        textView.setMarkdownText(notice.message)
                    }
                )
            }

            val actionUrl = notice.actionUrl?.trim()
            if (AppNoticeFilter.isSafeActionUrl(actionUrl) && actionUrl != null) {
                OutlinedButton(
                    onClick = { onActionUrlClick(actionUrl) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = primaryColor.copy(alpha = 0.12f),
                        contentColor = primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_open_in_new_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = notice.actionLabel?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.more_info_action),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private val previewNotices = listOf(
    AppNotice(
        id = "preview-critical",
        title = "Service outage affecting remote artwork",
        message = "Remote metadata lookups are temporarily unavailable while the provider resolves an outage.",
        severity = "critical",
        publishedAt = "2026-12-27"
    ),
    AppNotice(
        id = "preview-warning",
        title = "YouTube music video lookup temporarily degraded",
        message = "We are investigating an upstream change affecting music video search. Audio playback and local lyrics continue working normally.",
        severity = "warning",
        publishedAt = "2026-12-26",
        actionLabel = "View Status",
        actionUrl = "https://github.com/TheTerminatorOfProgramming/Side-B/issues"
    ),
    AppNotice(
        id = "preview-resolved",
        title = "Synced lyrics provider restored",
        message = "Lyrics fetching has returned to normal operation.",
        severity = "resolved",
        publishedAt = "2026-12-25"
    )
)

@Preview(name = "App Notice Dialog (Dark)")
@Composable
private fun AppNoticeDialogDarkPreview() {
    val scheme = ThemedColorSchemeFactory.build(
        surface = Color.Black,
        primary = Color.White,
        highlight = Color(0xFF424242),
        isLightSurface = false
    )
    MaterialTheme(colorScheme = scheme) {
        ShuffleBottomSheetDialogSurface {
            AppNoticeDialogContent(
                notices = previewNotices,
                primaryColor = MaterialTheme.colorScheme.primary,
                surfaceColor = MaterialTheme.colorScheme.surface,
                onActionUrlClick = {},
                onDismissClick = {}
            )
        }
    }
}

@Preview(name = "App Notice Dialog (Light)")
@Composable
private fun AppNoticeDialogLightPreview() {
    val scheme = ThemedColorSchemeFactory.build(
        surface = Color.White,
        primary = Color.Black,
        highlight = Color(0xFFE0E0E0),
        isLightSurface = true
    )
    MaterialTheme(colorScheme = scheme) {
        ShuffleBottomSheetDialogSurface {
            AppNoticeDialogContent(
                notices = previewNotices,
                primaryColor = MaterialTheme.colorScheme.primary,
                surfaceColor = MaterialTheme.colorScheme.surface,
                onActionUrlClick = {},
                onDismissClick = {}
            )
        }
    }
}

@Preview(name = "App Notice Dialog (Album Art)")
@Composable
private fun AppNoticeDialogAlbumArtPreview() {
    val scheme = ThemedColorSchemeFactory.build(
        surface = Color(0xFF1A2B3C),
        primary = Color(0xFFE2F1FF),
        highlight = Color(0xFF5D8AA8),
        isLightSurface = false
    )
    MaterialTheme(colorScheme = scheme) {
        ShuffleBottomSheetDialogSurface {
            AppNoticeDialogContent(
                notices = previewNotices,
                primaryColor = MaterialTheme.colorScheme.primary,
                surfaceColor = MaterialTheme.colorScheme.surface,
                onActionUrlClick = {},
                onDismissClick = {}
            )
        }
    }
}
