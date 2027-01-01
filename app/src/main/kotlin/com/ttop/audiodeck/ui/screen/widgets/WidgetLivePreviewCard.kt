package com.ttop.audiodeck.ui.screen.widgets

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.appwidgets.SideBWidget
import com.ttop.audiodeck.core.appwidgets.config.WidgetAction
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfig
import com.ttop.audiodeck.core.appwidgets.widget.CardWidget
import com.ttop.audiodeck.core.appwidgets.widget.CircleWidget
import com.ttop.audiodeck.core.appwidgets.widget.CookieWidget
import com.ttop.audiodeck.core.appwidgets.widget.GridWidget
import com.ttop.audiodeck.core.appwidgets.widget.LibraryWidget
import com.ttop.audiodeck.core.appwidgets.widget.TracklistWidget

enum class WidgetPreviewKind {
    Card,
    Grid,
    Circle,
    Cookie,
    Library,
    Tracklist
}

enum class WidgetPreviewBackdrop(
    @StringRes val labelRes: Int,
    val isLightBackdrop: Boolean,
    val swatchColor: Color,
    val gradientColors: List<Color>
) {
    Dark(
        labelRes = R.string.widget_preview_backdrop_dark,
        isLightBackdrop = false,
        swatchColor = Color(0xFF1A1E29),
        gradientColors = listOf(Color(0xFF121620), Color(0xFF1F2636), Color(0xFF151923))
    ),
    Light(
        labelRes = R.string.widget_preview_backdrop_light,
        isLightBackdrop = true,
        swatchColor = Color(0xFFE5EAF2),
        gradientColors = listOf(Color(0xFFF2F5FA), Color(0xFFDCE4F0), Color(0xFFEDF1F7))
    ),
    Sunset(
        labelRes = R.string.widget_preview_backdrop_sunset,
        isLightBackdrop = false,
        swatchColor = Color(0xFFC85B4C),
        gradientColors = listOf(Color(0xFF3E1F47), Color(0xFFB44C52), Color(0xFFE2955A))
    ),
    Ocean(
        labelRes = R.string.widget_preview_backdrop_ocean,
        isLightBackdrop = false,
        swatchColor = Color(0xFF1E6F7E),
        gradientColors = listOf(Color(0xFF0E2A47), Color(0xFF195F72), Color(0xFF2B8D8C))
    )
}

fun resolveWidgetPreviewKind(widget: SideBWidget): WidgetPreviewKind = when (widget) {
    is CardWidget -> WidgetPreviewKind.Card
    is GridWidget -> WidgetPreviewKind.Grid
    is CircleWidget -> WidgetPreviewKind.Circle
    is CookieWidget -> WidgetPreviewKind.Cookie
    is LibraryWidget -> WidgetPreviewKind.Library
    is TracklistWidget -> WidgetPreviewKind.Tracklist
    else -> WidgetPreviewKind.Card
}

@DrawableRes
fun WidgetAction.previewIconRes(): Int? = when (this) {
    WidgetAction.Previous -> R.drawable.ic_previous_24dp
    WidgetAction.Next -> R.drawable.ic_next_24dp
    WidgetAction.Skip -> R.drawable.ic_fast_forward_24dp
    WidgetAction.Shuffle -> R.drawable.ic_shuffle_24dp
    WidgetAction.Favourite -> R.drawable.ic_favorite_24dp
    WidgetAction.Repeat -> R.drawable.ic_repeat_24dp
    WidgetAction.None -> null
}

@Immutable
private data class ResolvedWidgetPalette(
    val container: Color,
    val content: Color,
    val secondaryContent: Color,
    val accent: Color,
    val onAccent: Color,
    val border: Color
)

@Composable
private fun rememberWidgetPreviewPalette(
    config: WidgetConfig,
    backdrop: WidgetPreviewBackdrop
): ResolvedWidgetPalette {
    val scheme = MaterialTheme.colorScheme
    val baseContainer = if (config.dynamicColors) {
        scheme.secondaryContainer
    } else {
        Color(0xFF241C31)
    }
    val baseContent = if (config.dynamicColors) {
        scheme.onSecondaryContainer
    } else {
        Color(0xFFF7EFE6)
    }
    val baseAccent = if (config.dynamicColors) {
        scheme.primary
    } else {
        Color(0xFFE07A5F)
    }
    val baseOnAccent = if (config.dynamicColors) {
        scheme.onPrimary
    } else {
        Color(0xFF1F1422)
    }

    val targetContainer = if (config.transparentBackground) {
        if (backdrop.isLightBackdrop) {
            Color.White.copy(alpha = 0.28f)
        } else {
            Color.Black.copy(alpha = 0.26f)
        }
    } else {
        baseContainer
    }

    val targetContent = if (config.transparentBackground) {
        if (backdrop.isLightBackdrop) Color(0xFF14171F) else Color.White
    } else {
        baseContent
    }

    val container by animateColorAsState(targetValue = targetContainer, label = "widgetContainer")
    val content by animateColorAsState(targetValue = targetContent, label = "widgetContent")
    val accent by animateColorAsState(targetValue = baseAccent, label = "widgetAccent")
    val onAccent by animateColorAsState(targetValue = baseOnAccent, label = "widgetOnAccent")

    return ResolvedWidgetPalette(
        container = container,
        content = content,
        secondaryContent = content.copy(alpha = 0.72f),
        accent = accent,
        onAccent = onAccent,
        border = if (config.transparentBackground) {
            content.copy(alpha = 0.3f)
        } else {
            content.copy(alpha = 0.14f)
        }
    )
}

/**
 * Live interactive preview card rendered at the top of [WidgetSettingsActivity].
 * Displays a simulated Android home screen backdrop behind a real-time preview of the
 * selected [SideBWidget] reflecting every change in [WidgetConfig].
 */
@Composable
fun WidgetLivePreviewCard(
    widget: SideBWidget,
    config: WidgetConfig,
    primaryColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var backdrop by rememberSaveable { mutableStateOf(WidgetPreviewBackdrop.Dark) }
    val kind = remember(widget) { resolveWidgetPreviewKind(widget) }
    val palette = rememberWidgetPreviewPalette(config = config, backdrop = backdrop)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section header + backdrop selector chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.widget_preview_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = primaryColor
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WidgetPreviewBackdrop.entries.forEach { option ->
                    val isSelected = option == backdrop
                    Surface(
                        onClick = {
                            if (backdrop != option) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                backdrop = option
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) primaryColor else surfaceColor,
                        contentColor = if (isSelected) surfaceColor else primaryColor,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = if (isSelected) 1f else 0.35f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(option.swatchColor)
                                    .border(0.75.dp, primaryColor.copy(alpha = 0.5f), CircleShape)
                            )
                            Text(
                                text = stringResource(option.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Simulated Home Screen Wallpaper Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(backdrop.gradientColors))
                .border(1.5.dp, primaryColor.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (kind) {
                    WidgetPreviewKind.Card -> CardWidgetLivePreview(config, palette)
                    WidgetPreviewKind.Circle -> CircleWidgetLivePreview(config, palette)
                    WidgetPreviewKind.Cookie -> CookieWidgetLivePreview(config, palette)
                    WidgetPreviewKind.Grid -> GridWidgetLivePreview(config, palette)
                    WidgetPreviewKind.Library -> LibraryWidgetLivePreview(config, palette)
                    WidgetPreviewKind.Tracklist -> TracklistWidgetLivePreview(config, palette)
                }

                // Subtle home screen dock dots for spatial context
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dockTint = if (backdrop.isLightBackdrop) {
                        Color.Black.copy(alpha = 0.14f)
                    } else {
                        Color.White.copy(alpha = 0.22f)
                    }
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(dockTint)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardWidgetLivePreview(
    config: WidgetConfig,
    palette: ResolvedWidgetPalette
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.container,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PreviewAlbumArtTile(
                    accent = palette.accent,
                    modifier = Modifier.size(58.dp),
                    cornerRadius = 12
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Midnight Resonance",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (config.showArtist) {
                        Text(
                            text = "Side-B Sessions",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (config.showProgress) {
                        Spacer(modifier = Modifier.height(2.dp))
                        WidgetPreviewProgressBar(palette = palette, progress = 0.62f)
                    }
                }
            }

            if (config.showControls) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    config.leading.previewIconRes()?.let { iconRes ->
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = palette.secondaryContent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_previous_24dp),
                        contentDescription = null,
                        tint = palette.content,
                        modifier = Modifier.size(22.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pause_24dp),
                            contentDescription = null,
                            tint = palette.onAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_next_24dp),
                        contentDescription = null,
                        tint = palette.content,
                        modifier = Modifier.size(22.dp)
                    )
                    config.trailing.previewIconRes()?.let { iconRes ->
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = palette.secondaryContent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleWidgetLivePreview(
    config: WidgetConfig,
    palette: ResolvedWidgetPalette
) {
    Box(
        modifier = Modifier
            .size(134.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        palette.accent.copy(alpha = 0.9f),
                        palette.container
                    )
                )
            )
            .border(2.dp, palette.border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            if (config.showControls) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pause_24dp),
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_album_24dp),
                    contentDescription = null,
                    tint = palette.content.copy(alpha = 0.9f),
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "Midnight",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (config.showArtist) {
                Text(
                    text = "Side-B",
                    fontSize = 10.sp,
                    color = palette.secondaryContent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CookieWidgetLivePreview(
    config: WidgetConfig,
    palette: ResolvedWidgetPalette
) {
    Box(
        modifier = Modifier.size(136.dp),
        contentAlignment = Alignment.Center
    ) {
        // Layered rotated squircles creating a scalloped cookie silhouette
        Box(
            modifier = Modifier
                .size(116.dp)
                .rotate(22.5f)
                .clip(RoundedCornerShape(32.dp))
                .background(palette.container)
                .border(1.dp, palette.border, RoundedCornerShape(32.dp))
        )
        Box(
            modifier = Modifier
                .size(116.dp)
                .rotate(-22.5f)
                .clip(RoundedCornerShape(32.dp))
                .background(palette.container)
                .border(1.dp, palette.border, RoundedCornerShape(32.dp))
        )
        Box(
            modifier = Modifier
                .size(94.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            palette.accent,
                            palette.accent.copy(alpha = 0.55f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.onAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(
                            if (config.showControls) R.drawable.ic_pause_24dp else R.drawable.ic_music_note_24dp
                        ),
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (config.showArtist) {
                    Text(
                        text = "Side-B",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun GridWidgetLivePreview(
    config: WidgetConfig,
    palette: ResolvedWidgetPalette
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.container,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetSourceHeader(config = config, palette = palette)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(4) { idx ->
                    PreviewAlbumArtTile(
                        accent = palette.accent,
                        seed = idx,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        cornerRadius = 10
                    )
                }
            }

            if (config.showBottomSection) {
                WidgetCompactNowPlayingStrip(config = config, palette = palette)
            }
        }
    }
}

@Composable
private fun LibraryWidgetLivePreview(
    config: WidgetConfig,
    palette: ResolvedWidgetPalette
) {
    val sampleTracks = listOf("Midnight", "Aurora", "Velvet")
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.container,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetSourceHeader(config = config, palette = palette)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sampleTracks.forEachIndexed { idx, title ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PreviewAlbumArtTile(
                            accent = palette.accent,
                            seed = idx,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            cornerRadius = 10
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (config.showBottomSection) {
                WidgetCompactNowPlayingStrip(config = config, palette = palette)
            }
        }
    }
}

@Composable
private fun TracklistWidgetLivePreview(
    config: WidgetConfig,
    palette: ResolvedWidgetPalette
) {
    val sampleRows = listOf(
        "Midnight Resonance" to "Side-B Sessions",
        "Analog Echoes" to "Night Drift",
        "Cassette Dreams" to "Tape Collective"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.container,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            WidgetSourceHeader(config = config, palette = palette)

            sampleRows.forEachIndexed { idx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreviewAlbumArtTile(
                        accent = palette.accent,
                        seed = idx,
                        modifier = Modifier.size(28.dp),
                        cornerRadius = 6
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pair.first,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (config.showArtist) {
                            Text(
                                text = pair.second,
                                fontSize = 10.sp,
                                color = palette.secondaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_play_24dp),
                        contentDescription = null,
                        tint = palette.secondaryContent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (config.showBottomSection) {
                WidgetCompactNowPlayingStrip(config = config, palette = palette)
            }
        }
    }
}

@Composable
private fun WidgetSourceHeader(
    config: WidgetConfig,
    palette: ResolvedWidgetPalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = palette.accent.copy(alpha = 0.2f),
            contentColor = palette.content
        ) {
            Text(
                text = stringResource(config.source.label),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        if (config.showNavigation) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_previous_24dp),
                    contentDescription = null,
                    tint = palette.secondaryContent,
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    painter = painterResource(R.drawable.ic_next_24dp),
                    contentDescription = null,
                    tint = palette.secondaryContent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun WidgetCompactNowPlayingStrip(
    config: WidgetConfig,
    palette: ResolvedWidgetPalette
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.content.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Midnight Resonance",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (config.showArtist) {
                    Text(
                        text = "Side-B Sessions",
                        fontSize = 10.sp,
                        color = palette.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (config.showControls) {
                Icon(
                    painter = painterResource(R.drawable.ic_previous_24dp),
                    contentDescription = null,
                    tint = palette.content,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pause_24dp),
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_next_24dp),
                    contentDescription = null,
                    tint = palette.content,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (config.showProgress) {
            WidgetPreviewProgressBar(palette = palette, progress = 0.58f)
        }
    }
}

@Composable
private fun WidgetPreviewProgressBar(
    palette: ResolvedWidgetPalette,
    progress: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(palette.content.copy(alpha = 0.2f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(palette.accent)
        )
    }
}

@Composable
private fun PreviewAlbumArtTile(
    accent: Color,
    modifier: Modifier = Modifier,
    seed: Int = 0,
    cornerRadius: Int = 10
) {
    val stops = when (seed % 4) {
        0 -> listOf(accent, Color(0xFF4F3B78))
        1 -> listOf(Color(0xFF2B6F7B), accent)
        2 -> listOf(Color(0xFF8C4A52), Color(0xFFD69F58))
        else -> listOf(Color(0xFF394B75), Color(0xFF6B4E8A))
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(Brush.linearGradient(stops)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_music_note_24dp),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
    }
}
