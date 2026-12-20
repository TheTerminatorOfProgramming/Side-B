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

package com.ttop.audiodeck.ui.screen.library.playlists

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.playlistInfo
import com.ttop.audiodeck.extensions.media.songDurationStr
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.AnimatedEqBars
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.MediaDetailHeroHeader
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.component.compose.rememberDetailBottomClearance
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.reorderListItem
import com.ttop.audiodeck.ui.component.compose.shouldUseSplitTabletHeader
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistWithSongs,
    songs: List<Song>?,
    isLocked: Boolean,
    currentSongId: Long,
    isPlaying: Boolean,
    isTablet: Boolean,
    isEmbedded: Boolean,
    miniPlayerBottomPadding: Dp,
    onNavigateUp: () -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onSearchClick: () -> Unit,
    onOverflowClick: (() -> Unit)?,
    onSongClick: (songs: List<Song>, index: Int, song: Song) -> Unit,
    onSongMenuClick: (songs: List<Song>, index: Int, song: Song) -> Unit,
    onSongsSelectionMenuClick: (selectedSongs: List<Song>, clearSelection: () -> Unit) -> Unit,
    onSongsReordered: (List<Song>) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val surfaceColor = Color(context.surfaceColor())
    val primaryColor = Color(context.primaryColor())

    val useSplitHeader = shouldUseSplitTabletHeader(isTablet, isEmbedded)
    val headerOffset = if (useSplitHeader) 0 else 1

    var reorderingSongs by remember { mutableStateOf<List<Song>?>(null) }
    var didReorderInDrag by remember { mutableStateOf(false) }

    LaunchedEffect(songs) {
        reorderingSongs = null
    }

    val displayedSongs = reorderingSongs ?: songs.orEmpty()
    val isLoading = songs == null

    val listState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val fromSongIdx = from.index - headerOffset
        val toSongIdx = to.index - headerOffset
        val current = reorderingSongs ?: return@rememberReorderableLazyListState
        if (fromSongIdx in current.indices && toSongIdx in current.indices) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            reorderingSongs = reorderListItem(current, fromSongIdx, toSongIdx)
            didReorderInDrag = true
        }
    }

    var selectedSongIds by remember { mutableStateOf(emptySet<Long>()) }
    LaunchedEffect(displayedSongs) {
        if (selectedSongIds.isNotEmpty()) {
            val validIds = displayedSongs.mapTo(HashSet(displayedSongs.size)) { it.id }
            selectedSongIds = selectedSongIds.intersect(validIds)
        }
    }

    val inSelectionMode = selectedSongIds.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedSongIds = emptySet()
    }

    val buttonsOnTop = com.ttop.audiodeck.util.Preferences.bottomButtonsOnTop
    val hasFloatingControls = !isEmbedded || onOverflowClick != null
    val bottomClearance = rememberDetailBottomClearance(isEmbedded, miniPlayerBottomPadding)
    val effectiveBottomPadding = if (inSelectionMode || (!buttonsOnTop && hasFloatingControls)) {
        bottomClearance + 88.dp
    } else {
        bottomClearance + 16.dp
    }

    val title = playlist.playlistEntity.playlistName
    val description = playlist.playlistEntity.description
    val subtitle = remember(displayedSongs, context) {
        displayedSongs.playlistInfo(context)
    }

    Scaffold(
        containerColor = surfaceColor,
        contentWindowInsets = if (isEmbedded) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        }
    ) { innerPadding ->
        val backdropState = rememberUiEffectBackdropState()
        CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .uiEffectBackdropSource(backdropState)
            ) {
            if (useSplitHeader) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = effectiveBottomPadding)
                    ) {
                        MediaDetailHeroHeader(
                            imageModel = playlist,
                            placeholderIcon = R.drawable.ic_queue_music_24dp,
                            title = title,
                            subtitle = subtitle,
                            description = description,
                            actionsEnabled = !isLoading && displayedSongs.isNotEmpty(),
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onPlayClick = { onPlayAll(displayedSongs) },
                            onShuffleClick = { onShuffleAll(displayedSongs) },
                            onSearchClick = onSearchClick
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        PlaylistSongsLazyColumn(
                            playlist = playlist,
                            title = title,
                            subtitle = subtitle,
                            description = description,
                            songs = displayedSongs,
                            isLoading = isLoading,
                            isLocked = isLocked,
                            includeInlineHeader = false,
                            reserveTopButtonSpace = false,
                            currentSongId = currentSongId,
                            isPlaying = isPlaying,
                            selectedSongIds = selectedSongIds,
                            inSelectionMode = inSelectionMode,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            listState = listState,
                            reorderableState = reorderableState,
                            bottomPadding = effectiveBottomPadding,
                            onPlayAll = { onPlayAll(displayedSongs) },
                            onShuffleAll = { onShuffleAll(displayedSongs) },
                            onSearchClick = onSearchClick,
                            onSongClick = { index, song ->
                                if (inSelectionMode) {
                                    selectedSongIds = if (song.id in selectedSongIds) {
                                        selectedSongIds - song.id
                                    } else {
                                        selectedSongIds + song.id
                                    }
                                } else {
                                    onSongClick(displayedSongs, index, song)
                                }
                            },
                            onSongLongClick = { song ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedSongIds = if (song.id in selectedSongIds) {
                                    selectedSongIds - song.id
                                } else {
                                    selectedSongIds + song.id
                                }
                            },
                            onSongMenuClick = { index, song ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSongMenuClick(displayedSongs, index, song)
                            },
                            onDragStarted = {
                                haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                didReorderInDrag = false
                                reorderingSongs = displayedSongs
                            },
                            onDragStopped = {
                                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                val updated = reorderingSongs
                                if (didReorderInDrag && updated != null) {
                                    onSongsReordered(updated)
                                } else {
                                    reorderingSongs = null
                                }
                                didReorderInDrag = false
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (isLoading) {
                            CircularProgressIndicator(
                                color = primaryColor,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else if (displayedSongs.isEmpty()) {
                            Text(
                                text = stringResource(R.string.empty_label),
                                style = MaterialTheme.typography.headlineSmall,
                                color = primaryColor.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
            } else {
                PlaylistSongsLazyColumn(
                    playlist = playlist,
                    title = title,
                    subtitle = subtitle,
                    description = description,
                    songs = displayedSongs,
                    isLoading = isLoading,
                    isLocked = isLocked,
                    includeInlineHeader = true,
                    reserveTopButtonSpace = hasFloatingControls,
                    currentSongId = currentSongId,
                    isPlaying = isPlaying,
                    selectedSongIds = selectedSongIds,
                    inSelectionMode = inSelectionMode,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    listState = listState,
                    reorderableState = reorderableState,
                    bottomPadding = effectiveBottomPadding,
                    onPlayAll = { onPlayAll(displayedSongs) },
                    onShuffleAll = { onShuffleAll(displayedSongs) },
                    onSearchClick = onSearchClick,
                    onSongClick = { index, song ->
                        if (inSelectionMode) {
                            selectedSongIds = if (song.id in selectedSongIds) {
                                selectedSongIds - song.id
                            } else {
                                selectedSongIds + song.id
                            }
                        } else {
                            onSongClick(displayedSongs, index, song)
                        }
                    },
                    onSongLongClick = { song ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedSongIds = if (song.id in selectedSongIds) {
                            selectedSongIds - song.id
                        } else {
                            selectedSongIds + song.id
                        }
                    },
                    onSongMenuClick = { index, song ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSongMenuClick(displayedSongs, index, song)
                    },
                    onDragStarted = {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        didReorderInDrag = false
                        reorderingSongs = displayedSongs
                    },
                    onDragStopped = {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        val updated = reorderingSongs
                        if (didReorderInDrag && updated != null) {
                            onSongsReordered(updated)
                        } else {
                            reorderingSongs = null
                        }
                        didReorderInDrag = false
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (isLoading) {
                    CircularProgressIndicator(
                        color = primaryColor,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            }

            DetailFloatingBottomControls(
                isEmbedded = isEmbedded,
                selectedCount = selectedSongIds.size,
                allSelected = displayedSongs.isNotEmpty() && selectedSongIds.size >= displayedSongs.size,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                bottomClearance = bottomClearance,
                onNavigateUp = onNavigateUp,
                onClearSelection = { selectedSongIds = emptySet() },
                onToggleSelectAll = {
                    selectedSongIds = if (selectedSongIds.size >= displayedSongs.size) {
                        emptySet()
                    } else {
                        displayedSongs.mapTo(LinkedHashSet(displayedSongs.size)) { it.id }
                    }
                },
                onSelectionOverflowClick = {
                    val selected = displayedSongs.filter { it.id in selectedSongIds }
                    if (selected.isNotEmpty()) {
                        onSongsSelectionMenuClick(selected) { selectedSongIds = emptySet() }
                    }
                },
                onOverflowClick = onOverflowClick
            )
        }
        }
    }
}

@Composable
private fun PlaylistSongsLazyColumn(
    playlist: PlaylistWithSongs,
    title: String,
    subtitle: String,
    description: String?,
    songs: List<Song>,
    isLoading: Boolean,
    isLocked: Boolean,
    includeInlineHeader: Boolean,
    reserveTopButtonSpace: Boolean,
    currentSongId: Long,
    isPlaying: Boolean,
    selectedSongIds: Set<Long>,
    inSelectionMode: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    listState: LazyListState,
    reorderableState: ReorderableLazyListState,
    bottomPadding: Dp,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSearchClick: () -> Unit,
    onSongClick: (index: Int, song: Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onSongMenuClick: (index: Int, song: Song) -> Unit,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = modifier
    ) {
        if (includeInlineHeader) {
            item(key = "playlist_header") {
                MediaDetailHeroHeader(
                    imageModel = playlist,
                    placeholderIcon = R.drawable.ic_queue_music_24dp,
                    title = title,
                    subtitle = subtitle,
                    description = description,
                    actionsEnabled = !isLoading && songs.isNotEmpty(),
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    onPlayClick = onPlayAll,
                    onShuffleClick = onShuffleAll,
                    onSearchClick = onSearchClick,
                    reserveTopButtonSpace = reserveTopButtonSpace
                )
            }
        }

        if (!isLoading && songs.isEmpty() && includeInlineHeader) {
            item(key = "playlist_empty") {
                Text(
                    text = stringResource(R.string.empty_label),
                    style = MaterialTheme.typography.headlineSmall,
                    color = primaryColor.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp)
                )
            }
        } else if (!isLoading) {
            itemsIndexed(
                items = songs,
                key = { _, song -> song.id }
            ) { index, song ->
                ReorderableItem(reorderableState, key = song.id) { isDragging ->
                    val isCurrentPlaying = song.id == currentSongId && song.id != -1L && isPlaying
                    PlaylistSongRow(
                        song = song,
                        isDragging = isDragging,
                        isCurrentPlaying = isCurrentPlaying,
                        isSelected = song.id in selectedSongIds,
                        inSelectionMode = inSelectionMode,
                        showDragHandle = !isLocked && !inSelectionMode,
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onClick = { onSongClick(index, song) },
                        onLongClick = { onSongLongClick(song) },
                        onMenuClick = { onSongMenuClick(index, song) },
                        onDragStarted = onDragStarted,
                        onDragStopped = onDragStopped
                    )
                }
            }
        }
    }
}

@Composable
private fun ReorderableCollectionItemScope.PlaylistSongRow(
    song: Song,
    isDragging: Boolean,
    isCurrentPlaying: Boolean,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    showDragHandle: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit
) {
    val elevation by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 0.dp,
        label = "playlistDragElevation"
    )
    val rowShape = RoundedCornerShape(14.dp)
    val rowBackground = if (isDragging) {
        primaryColor.copy(alpha = 0.12f)
    } else {
        Color.Transparent
    }

    Surface(
        color = if (isDragging) surfaceColor else Color.Transparent,
        shadowElevation = elevation,
        shape = rowShape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(rowBackground)
                .then(if (isSelected) Modifier.border(2.dp, primaryColor, rowShape) else Modifier)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
        ) {
            if (showDragHandle) {
                Icon(
                    painter = painterResource(R.drawable.ic_drag_handle_24dp),
                    contentDescription = stringResource(R.string.reorder_action),
                    tint = primaryColor.copy(alpha = 0.78f),
                    modifier = Modifier
                        .draggableHandle(
                            onDragStarted = { onDragStarted() },
                            onDragStopped = { onDragStopped() }
                        )
                        .padding(horizontal = 6.dp, vertical = 12.dp)
                        .size(22.dp)
                )
            }

            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = isCurrentPlaying,
                    label = "playlistSongEq",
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

            Spacer(Modifier.width(12.dp))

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
                Text(
                    text = song.displayArtistName(),
                    style = MaterialTheme.typography.titleSmall,
                    color = primaryColor.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.songDurationStr(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryColor.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
