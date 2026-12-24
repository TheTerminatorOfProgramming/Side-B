package com.ttop.audiodeck.ui.screen.whatsnew

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isLandscape

@Composable
fun WhatsNewScreen(
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier,
    releases: List<ChangelogRelease> = WhatsNewChangelog.releases,
    currentVersionName: String = BuildConfig.VERSION_NAME,
    isFromSettings: Boolean = false,
) {
    val actionLabelRes = if (isFromSettings) R.string.close_action else R.string.continue_action
    val actionIconRes = if (isFromSettings) R.drawable.ic_close_24dp else R.drawable.ic_arrow_forward_24dp
    val hapticFeedback = LocalHapticFeedback.current
    val isLandscape = LocalConfiguration.current.isLandscape
    var showPreviousVersions by rememberSaveable { mutableStateOf(false) }

    val handleContinue: () -> Unit = {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        onContinueClick()
    }

    val body: LazyListScope.() -> Unit = {
        item(key = "whats_new_header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.whats_new_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.whats_new_description, currentVersionName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item(key = "whats_new_header_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
        whatsNewChangelogItems(
            releases = releases,
            showPreviousVersions = showPreviousVersions,
            onTogglePreviousVersions = { showPreviousVersions = !showPreviousVersions },
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        if (isLandscape) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    content = body,
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.width(IntrinsicSize.Max),
                ) {
                    FilledIconButton(
                        onClick = handleContinue,
                        colors = IconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.surface,
                            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            disabledContentColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.size(IconButtonDefaults.largeContainerSize()),
                    ) {
                        Icon(
                            painter = painterResource(actionIconRes),
                            contentDescription = stringResource(actionLabelRes),
                            modifier = Modifier.size(IconButtonDefaults.largeIconSize),
                        )
                    }
                }
            }
        } else {
            val density = LocalDensity.current
            val safeDrawingPadding = WindowInsets.safeDrawing.asPaddingValues(density)

            var buttonHeightInPx by remember { mutableIntStateOf(0) }
            val listPaddingBottom = with(density) { buttonHeightInPx.toDp() } + 32.dp
            val listPadding = remember(safeDrawingPadding, listPaddingBottom) {
                safeDrawingPadding + PaddingValues(top = 24.dp, bottom = listPaddingBottom)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            ) {
                LazyColumn(
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth(),
                    content = body,
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .safeDrawingPadding()
                        .padding(bottom = 16.dp)
                        .onGloballyPositioned {
                            if (buttonHeightInPx == 0) {
                                buttonHeightInPx = it.size.height
                            }
                        }
                        .align(Alignment.BottomCenter),
                ) {
                    Button(
                        onClick = handleContinue,
                        colors = ButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.surface,
                            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            disabledContentColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        ),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        Text(
                            text = stringResource(actionLabelRes),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            painter = painterResource(actionIconRes),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

fun LazyListScope.whatsNewChangelogItems(
    releases: List<ChangelogRelease>,
    showPreviousVersions: Boolean,
    onTogglePreviousVersions: () -> Unit,
) {
    val latestRelease = releases.firstOrNull() ?: return
    val previousReleases = releases.drop(1)

    item(key = "release_header_${latestRelease.versionName}") {
        ReleaseVersionBanner(
            release = latestRelease,
            isLatest = true,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }

    itemsIndexed(
        items = latestRelease.items,
        key = { index, item -> "latest_${latestRelease.versionName}_${index}_${item.title}" },
    ) { _, item ->
        ChangelogEntryCard(
            item = item,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }

    if (previousReleases.isNotEmpty()) {
        item(key = "previous_versions_toggle") {
            PreviousVersionsSection(
                previousReleases = previousReleases,
                expanded = showPreviousVersions,
                onToggle = onTogglePreviousVersions,
            )
        }
    }
}

@Composable
private fun ReleaseVersionBanner(
    release: ChangelogRelease,
    isLatest: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = primary,
                ) {
                    Text(
                        text = stringResource(R.string.whats_new_version_badge, release.versionName),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = surface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                if (isLatest) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = stringResource(R.string.whats_new_latest_badge),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (!release.subtitle.isNullOrBlank()) {
                Text(
                    text = release.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = primary.copy(alpha = 0.88f),
                )
            }
        }
    }
}

@Composable
private fun ChangelogEntryCard(
    item: ChangelogItem,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val isHighlight = item.category == ChangeCategory.NEW

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = primary.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.16f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (isHighlight) primary else primary.copy(alpha = 0.16f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        painter = painterResource(item.category.iconRes),
                        contentDescription = stringResource(item.category.labelRes),
                        tint = if (isHighlight) surface else primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = primary,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = stringResource(item.category.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }

                    if (item.isExperimental) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primary.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_science_24dp),
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = stringResource(R.string.whats_new_experimental_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primary,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = primary.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun PreviousVersionsSection(
    previousReleases: List<ChangelogRelease>,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = primary.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onToggle),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = stringResource(R.string.whats_new_previous_versions),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = primary,
                )
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_drop_down_24dp),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.rotate(if (expanded) 180f else 0f),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                previousReleases.forEach { release ->
                    ReleaseVersionBanner(
                        release = release,
                        isLatest = false,
                    )
                    release.items.forEach { item ->
                        ChangelogEntryCard(item = item)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WhatsNewScreenPreview() {
    MaterialTheme {
        WhatsNewScreen(
            onContinueClick = {},
            currentVersionName = "3.2.0",
        )
    }
}
