/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.queue

import android.annotation.SuppressLint
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.data.model.QueueSong
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.media.songInfo
import com.ttop.audiodeck.extensions.media.songsDurationStr
import com.ttop.audiodeck.extensions.observeKeyAsState
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.playback.QUEUE_DEBOUNCE
import com.ttop.audiodeck.ui.component.compose.AnimatedEqBars
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.component.compose.ObserveAsEvent
import com.ttop.audiodeck.ui.component.compose.menu.MenuDefaults
import com.ttop.audiodeck.ui.component.compose.menu.MenuItem
import com.ttop.audiodeck.ui.component.compose.menu.OverflowMenu
import com.ttop.audiodeck.data.repository.SavedQueueRepository
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.LOCKED_QUEUE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.QUEUE_HEADER_AT_BOTTOM
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSettings
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinActivityViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.time.Duration.Companion.milliseconds

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun QueueScreen(
    onAddToPlaylistClick: (List<Song>) -> Unit,
    onShareClick: (Song) -> Unit,
    onDetailsClick: (Song) -> Unit,
    isFromPlayer: Boolean,
    isSidePanel: Boolean = false,
    sidePanelPosition: SideQueuePosition = SideQueuePosition.Left,
    useTransparentBackdrop: Boolean = false,
    playerViewModel: PlayerViewModel = koinActivityViewModel()
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )

    val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
    val coroutineScope = rememberCoroutineScope()

    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val position by playerViewModel.positionFlow.collectAsStateWithLifecycle()
    val playQueue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
    val repeatMode by playerViewModel.repeatModeFlow.collectAsStateWithLifecycle()
    val shuffleMode by playerViewModel.shuffleModeFlow.collectAsStateWithLifecycle()
    val stopPosition by playerViewModel.stopPositionFlow.collectAsStateWithLifecycle()

    val savedQueueRepository: SavedQueueRepository = koinInject()
    val savedSnapshots by savedQueueRepository.observeSnapshots().collectAsStateWithLifecycle(initialValue = emptyList())
    var showSnapshotsDialog by remember { mutableStateOf(false) }

    val queueLocked by sharedPreferences.observeKeyAsState(LOCKED_QUEUE, true)
    val queueHeaderAtBottom by sharedPreferences.observeKeyAsState(QUEUE_HEADER_AT_BOTTOM, false)

    var shouldLocateCurrentTrackOnUpdate by remember { mutableStateOf(false) }
    var showLocateCurrentTrack by remember { mutableStateOf(false) }

    var reorderInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var reorderingQueue by remember { mutableStateOf<List<QueueSong>?>(null) }

    val listBottomPadding by animateDpAsState(
        targetValue = if (showLocateCurrentTrack) 96.dp else 16.dp,
        animationSpec = tween(200)
    )

    val listState = rememberLazyListState(position.current.coerceAtLeast(0))
    val reorderableListState = rememberReorderableLazyListState(listState) { from, to ->
        val currentQueue = reorderingQueue
        if (currentQueue != null && from.index in currentQueue.indices && to.index in currentQueue.indices) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)

            val existing = reorderInfo
            reorderInfo = if (existing == null) {
                from.index to to.index
            } else {
                existing.first to to.index
            }

            reorderingQueue = currentQueue.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
        }
    }

    ObserveAsEvent(playerViewModel.stopAfterPosition) { (title, canceled) ->
        if (title != null) {
            if (canceled) {
                context.showToast(context.getString(R.string.sleep_timer_stop_after_x_canceled, title))
            } else {
                context.showToast(context.getString(R.string.sleep_timer_stop_after_x, title))
            }
        }
    }

    fun toggleHapticFeedback(checked: Boolean) {
        if (checked) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
        } else {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOff)
        }
    }

    LaunchedEffect(playQueue) {
        delay(QUEUE_DEBOUNCE.milliseconds)
        reorderingQueue = null
    }

    LaunchedEffect(position, playQueue) {
        delay(QUEUE_DEBOUNCE.milliseconds)
        if (shouldLocateCurrentTrackOnUpdate ||
            listState.firstVisibleItemIndex == position.previous) {
            if (position.current >= 0) {
                listState.animateScrollToItem(position.current)
            }
            if (shouldLocateCurrentTrackOnUpdate) {
                shouldLocateCurrentTrackOnUpdate = false
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val current = position.current
            current >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.index == current }
        }.collect { isOffScreen ->
            showLocateCurrentTrack = isOffScreen
        }
    }

    val isCompactVerticalDock = isSidePanel && !sidePanelPosition.isHorizontalSplit
    val headerContainerColor = if (isFromPlayer) playerColorScheme.primary else Color(context.primaryColor())
    val headerContentColor = if (isFromPlayer) playerColorScheme.surface else Color(context.surfaceColor())

    QueueContainer(
        isSidePanel = isSidePanel,
        sidePanelPosition = sidePanelPosition,
        useTransparentBackdrop = useTransparentBackdrop,
        isFromPlayer = isFromPlayer,
        playerColorScheme = playerColorScheme,
        headerAtBottom = queueHeaderAtBottom,
        header = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(headerContainerColor)
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_queue_music_24dp),
                        tint = headerContentColor,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.up_next),
                            style = MaterialTheme.typography.titleSmall,
                            color = headerContentColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildInfoString(
                                playQueue.songCountStr(context),
                                playQueue.songsDurationStr()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = headerContentColor.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { showSnapshotsDialog = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_save_24dp),
                            contentDescription = stringResource(R.string.queue_snapshots_title),
                            tint = headerContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val nextLocked = !queueLocked
                            toggleHapticFeedback(nextLocked)
                            sharedPreferences.edit {
                                putBoolean(LOCKED_QUEUE, nextLocked)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = if (queueLocked) {
                                painterResource(R.drawable.ic_lock_24dp)
                            } else {
                                painterResource(R.drawable.ic_lock_open_24dp)
                            },
                            contentDescription = stringResource(R.string.action_toggle_queue_lock),
                            tint = if (queueLocked) headerContentColor else headerContentColor.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    OverflowMenu(
                        items = listOf(
                            MenuItem.Button.DropDown(
                                icon = painterResource(R.drawable.ic_playlist_add_24dp),
                                text = stringResource(R.string.action_add_to_playlist),
                                onClick = { onAddToPlaylistClick(playQueue) }
                            ),
                            MenuItem.Button.DropDown(
                                icon = painterResource(R.drawable.ic_clear_all_24dp),
                                text = stringResource(R.string.clear_queue),
                                dangerous = true,
                                onClick = { playerViewModel.clearQueue() }
                            ),
                        ),
                        colors = MenuDefaults.dropDownMenuColors(
                            containerColor = headerContainerColor,
                            overflowIconColor = headerContentColor,
                            overflowContainerColor = headerContainerColor
                        ),
                        surfaceColor = headerContentColor,
                        primaryColor = headerContainerColor
                    )
                }
        }
    ) {
        Box {
            LazyColumnScrollbar(
                state = listState,
                settings = ScrollbarSettings(
                    hideDelayMillis = 3000,
                    thumbMaxLength = 0.1f,
                    thumbThickness = 9.dp,
                    thumbSelectedColor = if (isFromPlayer) playerColorScheme.primary else Color(
                        context.primaryColor()
                    ),
                    thumbUnselectedColor = if (isFromPlayer) playerColorScheme.primary.copy(0.5f) else Color(
                        context.primaryColor()
                    ).copy(0.5f)
                )
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(8.dp) + PaddingValues(bottom = listBottomPadding),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(
                        items = reorderingQueue ?: playQueue,
                        key = { _, item -> item.key }
                    ) { index, song ->
                        ReorderableItem(reorderableListState, key = song.key) {
                            val isCurrentSong = remember(position) { position.current >= 0 && index == position.current }

                            val alpha by animateFloatAsState(
                                targetValue = if (isCurrentSong || position.current < 0 || index >= position.current) 1f else .5f
                            )
                            val color by animateColorAsState(
                                targetValue = if (isCurrentSong) {
                                    if (isFromPlayer) playerColorScheme.primary else Color(
                                        context.primaryColor()
                                    )
                                } else if (isSidePanel && useTransparentBackdrop) {
                                    Color.Transparent
                                } else {
                                    if (isFromPlayer) playerColorScheme.surface else Color(
                                        context.surfaceColor()
                                    )
                                },
                                animationSpec = tween(400)
                            )
                            val contentColor by animateColorAsState(
                                targetValue = if (isCurrentSong) {
                                    if (isFromPlayer) playerColorScheme.surface else Color(
                                        context.surfaceColor()
                                    )
                                } else {
                                    if (isFromPlayer) playerColorScheme.primary else Color(
                                        context.primaryColor()
                                    )
                                },
                                animationSpec = tween(400)
                            )
                            val cornerRadius by animateDpAsState(
                                targetValue = if (isPlaying && isCurrentSong) 50.dp else 12.dp,
                                animationSpec = tween(400)
                            )

                            Surface(
                                onClick = {
                                    if (isCurrentSong) {
                                        playerViewModel.togglePlayPause()
                                    } else {
                                        playerViewModel.playSongAt(
                                            newPosition = index,
                                            autoPlayWhenPaused = Preferences.playOnQueueSelection
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(cornerRadius),
                                color = color.copy(alpha = color.alpha * alpha),
                                contentColor = contentColor.copy(alpha)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Crossfade(
                                        targetState = isPlaying && isCurrentSong,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                    ) { isPlayingSong ->
                                        if (isPlayingSong) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        if (isFromPlayer) playerColorScheme.surface else Color(
                                                            context.surfaceColor()
                                                        )
                                                    )
                                            ) {
                                                AnimatedEqBars(
                                                    color = if (isFromPlayer) playerColorScheme.primary else Color(
                                                        context.primaryColor()
                                                    ),
                                                    isPlaying = isPlaying,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else {
                                            MediaImage(
                                                model = song,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(16.dp))

                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1
                                        )

                                        Text(
                                            text = song.songInfo(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = contentColor.copy(alpha = 0.8f),
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1
                                        )
                                    }

                                    val isStopAfterTrack =
                                        reorderingQueue == null && stopPosition >= 0 && index == stopPosition
                                    if (isStopAfterTrack) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(contentColor.copy(alpha = 0.16f))
                                                .clickable {
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                                    playerViewModel.stopAt(index)
                                                }
                                                .padding(4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_stop_circle_24dp),
                                                contentDescription = stringResource(R.string.sleep_timer_stop_after_this_track),
                                                tint = contentColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(8.dp))

                                    if (!queueLocked) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_drag_handle_24dp),
                                            contentDescription = stringResource(R.string.reorder_action),
                                            modifier = Modifier.draggableHandle(
                                                onDragStarted = {
                                                    hapticFeedback.performHapticFeedback(
                                                        HapticFeedbackType.GestureThresholdActivate
                                                    )
                                                    reorderInfo = null
                                                    reorderingQueue = playQueue
                                                },
                                                onDragStopped = {
                                                    hapticFeedback.performHapticFeedback(
                                                        HapticFeedbackType.GestureEnd
                                                    )
                                                    reorderInfo?.let { (from, to) ->
                                                        playerViewModel.moveSong(from, to)
                                                    }
                                                }
                                            )
                                        )
                                    }

                                    Spacer(Modifier.width(8.dp))

                                    QueueItemMenu(
                                        isFromPlayer = isFromPlayer,
                                        playerColorScheme = playerColorScheme,
                                        itemIndex = index,
                                        queueIndex = position.current,
                                        onStopAfterThisTrackClick = {
                                            playerViewModel.stopAt(index)
                                        },
                                        onPutAfterCurrentTrackClick = {
                                            playerViewModel.moveToNextPosition(index)
                                        },
                                        onRemoveFromQueueClick = {
                                            playerViewModel.removePosition(index)
                                        },
                                        onAddToPlaylistClick = {
                                            onAddToPlaylistClick(listOf(song))
                                        },
                                        onShareClick = {
                                            onShareClick(song)
                                        },
                                        onDetailsClick = {
                                            onDetailsClick(song)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showLocateCurrentTrack,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .align(Alignment.BottomCenter)
            ) {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            if (position.current >= 0) {
                                listState.animateScrollToItem(position.current)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFromPlayer) playerColorScheme.primary else Color(
                            context.primaryColor()
                        ),
                        contentColor = if (isFromPlayer) playerColorScheme.surface else Color(
                            context.surfaceColor()
                        )
                    ),
                    contentPadding = ButtonDefaults.MediumContentPadding
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_recenter_24dp),
                        contentDescription = null
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.go_to_current_track))
                }
            }
        }
    }

    if (showSnapshotsDialog) {
        val dialogSurfaceColor = if (isFromPlayer) playerColorScheme.surface else Color(context.surfaceColor())
        val dialogPrimaryColor = if (isFromPlayer) playerColorScheme.primary else Color(context.primaryColor())
        val defaultName = remember(currentSong.title, playQueue.size) {
            if (currentSong.title.isNotBlank()) {
                currentSong.title
            } else {
                playQueue.songCountStr(context)
            }
        }
        QueueSnapshotsDialog(
            snapshots = savedSnapshots,
            canSaveCurrentQueue = playQueue.isNotEmpty(),
            defaultSnapshotName = defaultName,
            surfaceColor = dialogSurfaceColor,
            primaryColor = dialogPrimaryColor,
            onSaveSnapshot = { name ->
                val currentPosMs = playerViewModel.currentPlaybackPositionMs()
                val activeIndex = position.current.coerceIn(0, (playQueue.size - 1).coerceAtLeast(0))
                val snapshotSongs = playQueue.toList()
                coroutineScope.launch {
                    val savedId = savedQueueRepository.saveSnapshot(
                        name = name,
                        songs = snapshotSongs,
                        currentIndex = activeIndex,
                        positionMs = currentPosMs
                    )
                    if (savedId > 0L) {
                        context.showToast(context.getString(R.string.queue_snapshots_saved_toast, name))
                    }
                }
            },
            onRestoreSnapshot = { snapshot ->
                coroutineScope.launch {
                    val resolved = savedQueueRepository.resolveSnapshot(snapshot)
                    if (resolved.items.isEmpty()) {
                        context.showToast(R.string.queue_snapshots_unavailable_toast)
                    } else {
                        playerViewModel.openQueueAtPosition(
                            queue = resolved.items,
                            position = resolved.resolvedIndex,
                            positionMs = resolved.resolvedPositionMs,
                            startPlaying = true
                        )
                        val toastMessage = if (resolved.missingCount > 0) {
                            context.getString(
                                R.string.queue_snapshots_restored_partial_toast,
                                snapshot.name,
                                resolved.missingCount
                            )
                        } else {
                            context.getString(R.string.queue_snapshots_restored_toast, snapshot.name)
                        }
                        context.showToast(toastMessage)
                        showSnapshotsDialog = false
                    }
                }
            },
            onDeleteSnapshot = { snapshot ->
                coroutineScope.launch {
                    savedQueueRepository.deleteSnapshot(snapshot.id)
                    context.showToast(
                        context.getString(R.string.queue_snapshots_deleted_toast, snapshot.name)
                    )
                }
            },
            onDismiss = { showSnapshotsDialog = false }
        )
    }
}

@Composable
private fun QueueContainer(
    isSidePanel: Boolean,
    sidePanelPosition: SideQueuePosition,
    useTransparentBackdrop: Boolean,
    isFromPlayer: Boolean,
    playerColorScheme: PlayerColorScheme,
    headerAtBottom: Boolean,
    header: @Composable ColumnScope.() -> Unit,
    content: @Composable () -> Unit
) {
    if (isSidePanel) {
        val isCompactVertical = !sidePanelPosition.isHorizontalSplit
        val headerEdgePadding = if (isCompactVertical) 6.dp else 12.dp
        Surface(
            color = if (useTransparentBackdrop) Color.Transparent else playerColorScheme.surface,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (isCompactVertical) 4.dp else 8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (sidePanelPosition != SideQueuePosition.Bottom) {
                            Modifier.statusBarsPadding()
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (sidePanelPosition != SideQueuePosition.Top) {
                            Modifier.navigationBarsPadding()
                        } else {
                            Modifier
                        }
                    )
                    .padding(
                        top = if (headerAtBottom) 0.dp else headerEdgePadding,
                        bottom = if (headerAtBottom) headerEdgePadding else 0.dp
                    )
            ) {
                if (!headerAtBottom) {
                    header()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content()
                }
                if (headerAtBottom) {
                    header()
                }
            }
        }
    } else {
        BottomSheetDialogSurface(
            isFromPlayer = isFromPlayer,
            playerColorScheme = playerColorScheme,
            columnGap = 8.dp,
            title = if (headerAtBottom) null else header,
            footer = if (headerAtBottom) header else null
        ) {
            content()
        }
    }
}

@Composable
private fun QueueItemMenu(
    isFromPlayer: Boolean,
    playerColorScheme: PlayerColorScheme,
    itemIndex: Int,
    queueIndex: Int,
    onStopAfterThisTrackClick: () -> Unit,
    onPutAfterCurrentTrackClick: () -> Unit,
    onRemoveFromQueueClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onShareClick: () -> Unit,
    onDetailsClick: () -> Unit
) {
    OverflowMenu(
        items = listOf(
            MenuItem.Button.DropDown(
                icon = painterResource(R.drawable.ic_stop_circle_24dp),
                text = stringResource(R.string.sleep_timer_stop_after_this_track),
                enabled = itemIndex >= queueIndex,
                onClick = onStopAfterThisTrackClick
            ),
            MenuItem.Button.DropDown(
                icon = painterResource(R.drawable.ic_queue_play_next_24dp),
                text = stringResource(R.string.put_after_current_track),
                enabled = itemIndex > (queueIndex + 1),
                onClick = onPutAfterCurrentTrackClick
            ),
            MenuItem.Button.DropDown(
                icon = painterResource(R.drawable.ic_remove_from_queue_24dp),
                text = stringResource(R.string.action_remove_from_playing_queue),
                onClick = onRemoveFromQueueClick
            ),
            MenuItem.Button.DropDown(
                icon = painterResource(R.drawable.ic_playlist_add_24dp),
                text = stringResource(R.string.action_add_to_playlist),
                onClick = onAddToPlaylistClick
            ),
            MenuItem.Button.DropDown(
                icon = painterResource(R.drawable.ic_share_24dp),
                text = stringResource(R.string.action_share),
                onClick = onShareClick
            ),
            MenuItem.Button.DropDown(
                icon = painterResource(R.drawable.ic_info_24dp),
                text = stringResource(R.string.action_details),
                onClick = onDetailsClick
            )
        ),
        colors = MenuDefaults.dropDownMenuColors(
            containerColor = if (isFromPlayer) playerColorScheme.primary else Color(
                LocalContext.current.primaryColor()
            ),
            overflowIconColor = if (isFromPlayer) playerColorScheme.primary else Color(
                LocalContext.current.primaryColor()
            )
        ),
        surfaceColor = if (isFromPlayer) playerColorScheme.surface else Color(LocalContext.current.surfaceColor()),
        primaryColor = if (isFromPlayer) playerColorScheme.primary else Color(LocalContext.current.primaryColor())
    )
}