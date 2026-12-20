/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.ui.component.compose

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.asReadableDuration
import com.ttop.audiodeck.extensions.media.asReadableTrackNumber
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.utilities.buildInfoString

private val HTML_TAG_REGEX = Regex("<[^>]+>")
private val MULTI_SPACE_REGEX = Regex("[ \\t\\x0B\\f\\r]+")
private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")

internal fun shouldUseSplitTabletHeader(
    isTablet: Boolean,
    isEmbeddedInMasterDetail: Boolean
): Boolean = isTablet && !isEmbeddedInMasterDetail

internal fun formatDetailTrackNumber(trackNumber: Int): String {
    val readable = trackNumber.asReadableTrackNumber()
    return if (readable > 0) readable.toString() else "-"
}

internal fun formatDetailSongSubtitle(
    song: Song,
    sortKey: SortKey?,
    artistLabel: String? = null
): String {
    val resolvedArtist by lazy(LazyThreadSafetyMode.NONE) {
        artistLabel ?: song.displayArtistName()
    }
    return when (sortKey) {
        SortKey.Album -> buildInfoString(formatDetailTrackNumber(song.trackNumber), song.albumName)
        SortKey.Track -> buildInfoString(formatDetailTrackNumber(song.trackNumber), resolvedArtist)
        SortKey.Year -> if (song.year > 0) {
            buildInfoString(song.year.toString(), resolvedArtist)
        } else {
            resolvedArtist
        }
        else -> resolvedArtist
    }
}

internal fun resolveArtistAlbumGridColumns(
    isEmbeddedInMasterDetail: Boolean,
    isLandscape: Boolean,
    isHorizontalAlbums: Boolean,
    defaultColumns: Int
): Int = when {
    isEmbeddedInMasterDetail -> 2
    isLandscape && !isHorizontalAlbums -> 4
    else -> defaultColumns.coerceAtLeast(2)
}

internal fun resolveArtistSingleGridColumns(
    isEmbeddedInMasterDetail: Boolean,
    isLandscape: Boolean,
    isHorizontalAlbums: Boolean
): Int = when {
    isEmbeddedInMasterDetail -> 1
    isLandscape && !isHorizontalAlbums -> 2
    else -> 1
}

internal fun <T> reorderListItem(items: List<T>, fromIndex: Int, toIndex: Int): List<T> {
    if (fromIndex == toIndex) return items
    if (fromIndex !in items.indices || toIndex !in items.indices) return items
    return items.toMutableList().apply {
        add(toIndex, removeAt(fromIndex))
    }
}

internal fun cleanWikiText(raw: String): String {
    if (raw.isBlank()) return ""
    return raw
        .replace("<br\\s*/?>".toRegex(RegexOption.IGNORE_CASE), "\n")
        .replace("</p>".toRegex(RegexOption.IGNORE_CASE), "\n\n")
        .replace(HTML_TAG_REGEX, "")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .replace(MULTI_SPACE_REGEX, " ")
        .replace(MULTI_NEWLINE_REGEX, "\n\n")
        .trim()
}

@Composable
fun MediaDetailHeroHeader(
    imageModel: Any?,
    @DrawableRes placeholderIcon: Int,
    title: String,
    subtitle: String,
    description: String? = null,
    actionsEnabled: Boolean = true,
    primaryColor: Color,
    surfaceColor: Color,
    onSubtitleClick: (() -> Unit)? = null,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onSearchClick: () -> Unit,
    reserveTopButtonSpace: Boolean = true,
    modifier: Modifier = Modifier
) {
    val buttonsOnTop = com.ttop.audiodeck.util.Preferences.bottomButtonsOnTop
    val topPadding = if (buttonsOnTop && reserveTopButtonSpace) 88.dp else 16.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = topPadding, bottom = 16.dp)
    ) {
        MediaImage(
            model = imageModel,
            placeholderIcon = placeholderIcon,
            modifier = Modifier
                .widthIn(max = 240.dp)
                .fillMaxWidth(0.68f)
                .aspectRatio(1f)
                .clip(CircleShape)
        )

        if (title.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            val subtitleModifier = if (onSubtitleClick != null) {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSubtitleClick)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            } else {
                Modifier
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.titleMedium,
                color = primaryColor.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = subtitleModifier
            )
        }

        if (!description.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = primaryColor.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledIconButton(
                onClick = onShuffleClick,
                enabled = actionsEnabled,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor,
                    disabledContainerColor = primaryColor.copy(alpha = 0.38f),
                    disabledContentColor = surfaceColor.copy(alpha = 0.6f)
                ),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_shuffle_24dp),
                    contentDescription = stringResource(R.string.shuffle_action),
                    modifier = Modifier.size(24.dp)
                )
            }

            FilledIconButton(
                onClick = onPlayClick,
                enabled = actionsEnabled,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor,
                    disabledContainerColor = primaryColor.copy(alpha = 0.38f),
                    disabledContentColor = surfaceColor.copy(alpha = 0.6f)
                ),
                modifier = Modifier.size(80.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_24dp),
                    contentDescription = stringResource(R.string.action_play),
                    modifier = Modifier.size(32.dp)
                )
            }

            FilledIconButton(
                onClick = onSearchClick,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                ),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search_24dp),
                    contentDescription = stringResource(R.string.search_label),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun MediaDetailSectionHeader(
    title: String,
    primaryColor: Color,
    count: Int? = null,
    @DrawableRes iconRes: Int? = null,
    onSortClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = primaryColor.copy(alpha = 0.78f),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(18.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (count != null && count > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(primaryColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryColor.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
        }
        if (onSortClick != null) {
            IconButton(onClick = onSortClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_sort_24dp),
                    contentDescription = stringResource(R.string.action_sort_order),
                    tint = primaryColor
                )
            }
        }
    }
}

@Composable
fun MediaDetailSongRow(
    song: Song,
    sortKey: SortKey?,
    compact: Boolean,
    isCurrentPlaying: Boolean,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (compact) {
        val rowShape = RoundedCornerShape(12.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .clip(rowShape)
                .background(Color.Transparent)
                .then(if (isSelected) Modifier.border(2.dp, primaryColor, rowShape) else Modifier)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp)
            ) {
                when {
                    isSelected -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(primaryColor)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check_24dp),
                                contentDescription = null,
                                tint = surfaceColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    isCurrentPlaying -> {
                        AnimatedEqBars(
                            color = primaryColor,
                            isPlaying = true,
                            modifier = Modifier.size(22.dp, 18.dp)
                        )
                    }

                    else -> {
                        Text(
                            text = formatDetailTrackNumber(song.trackNumber),
                            style = MaterialTheme.typography.titleSmall,
                            color = primaryColor.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = song.duration.asReadableDuration(),
                style = MaterialTheme.typography.bodyMedium,
                color = primaryColor.copy(alpha = 0.7f),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            if (!inSelectionMode) {
                IconButton(onClick = onMenuClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = stringResource(R.string.action_more),
                        tint = primaryColor
                    )
                }
            }
        }
    } else {
        val rowShape = RoundedCornerShape(14.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .clip(rowShape)
                .background(Color.Transparent)
                .then(if (isSelected) Modifier.border(2.dp, primaryColor, rowShape) else Modifier)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = isCurrentPlaying,
                    label = "detailSongEq",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                ) { showEq ->
                    if (showEq) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(primaryColor, CircleShape)
                        ) {
                            AnimatedEqBars(
                                color = surfaceColor,
                                isPlaying = true,
                                modifier = Modifier.size(26.dp, 20.dp)
                            )
                        }
                    } else {
                        MediaImage(
                            model = song,
                            placeholderIcon = R.drawable.ic_music_note_24dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (isSelected) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check_24dp),
                            contentDescription = null,
                            tint = surfaceColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatDetailSongSubtitle(song, sortKey),
                        style = MaterialTheme.typography.bodyMedium,
                        color = primaryColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = song.duration.asReadableDuration(),
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryColor.copy(alpha = 0.68f),
                        maxLines = 1
                    )
                }
            }

            if (!inSelectionMode) {
                IconButton(onClick = onMenuClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = stringResource(R.string.action_more),
                        tint = primaryColor
                    )
                }
            }
        }
    }
}

@Composable
fun MediaDetailAlbumCard(
    album: Album,
    primaryColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(6.dp)
    ) {
        MediaImage(
            model = album,
            placeholderIcon = R.drawable.ic_album_24dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = album.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        val secondaryText = buildInfoString(
            album.year.takeIf { it > 0 }?.toString(),
            album.songCountStr(context)
        )
        if (secondaryText.isNotBlank()) {
            Text(
                text = secondaryText,
                style = MaterialTheme.typography.bodySmall,
                color = primaryColor.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
fun MediaDetailSingleCard(
    single: Album,
    primaryColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(cardShape)
            .background(primaryColor.copy(alpha = 0.06f), cardShape)
            .border(1.dp, primaryColor.copy(alpha = 0.14f), cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 10.dp, end = if (onMenuClick != null) 4.dp else 12.dp, top = 8.dp, bottom = 8.dp)
    ) {
        MediaImage(
            model = single,
            placeholderIcon = R.drawable.ic_music_note_24dp,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .border(1.dp, primaryColor.copy(alpha = 0.16f), CircleShape)
        )

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = single.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(primaryColor.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(R.string.single_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = primaryColor,
                        maxLines = 1
                    )
                }

                if (single.year > 0) {
                    Text(
                        text = single.year.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryColor.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
            }
        }

        if (onMenuClick != null) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                    contentDescription = stringResource(R.string.action_more),
                    tint = primaryColor.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun MediaDetailArtistCard(
    artist: Artist,
    primaryColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(6.dp)
    ) {
        MediaImage(
            model = artist,
            placeholderIcon = R.drawable.ic_artist_24dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = artist.displayName(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )
    }
}

@Composable
fun MediaDetailWikiSection(
    title: String,
    content: String,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    var expanded by remember(content) { mutableStateOf(false) }
    val annotatedContent = remember(content) {
        runCatching { AnnotatedString.fromHtml(content) }
            .getOrElse { AnnotatedString(cleanWikiText(content)) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Text(
            text = annotatedContent,
            style = MaterialTheme.typography.bodyMedium,
            color = primaryColor.copy(alpha = 0.78f),
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .animateContentSize()
                .padding(vertical = 4.dp)
        )
    }
}
