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

package com.ttop.audiodeck.ui.screen.lyrics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.local.lyrics.lrc.LrcTapSyncEngine
import com.ttop.audiodeck.data.local.lyrics.lrc.TapSyncLine
import com.ttop.audiodeck.data.local.lyrics.lrc.TapSyncSession
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import kotlinx.coroutines.delay

@Composable
internal fun LyricsTapSyncStudio(
    song: Song,
    session: TapSyncSession,
    playerViewModel: PlayerViewModel,
    playerColorScheme: PlayerColorScheme,
    onSessionChange: (TapSyncSession) -> Unit,
    onSwitchToTextEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val playerProgress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val playerDuration by playerViewModel.durationFlow.collectAsStateWithLifecycle()

    val isCurrentSongLoaded = currentSong.id == song.id
    val isPlayingTargetSong = isCurrentSongLoaded && isPlaying
    val effectiveDurationMs = when {
        isCurrentSongLoaded && playerDuration > 0L -> playerDuration
        song.duration > 0L -> song.duration
        else -> 1L
    }

    var livePositionMs by remember(song.id) {
        mutableLongStateOf(
            if (isCurrentSongLoaded) playerViewModel.currentPlaybackPositionMs() else 0L
        )
    }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionFraction by remember { mutableFloatStateOf(0f) }

    // High-precision 40ms position polling while actively playing this track
    LaunchedEffect(isCurrentSongLoaded, isPlayingTargetSong, playerProgress) {
        if (!isCurrentSongLoaded) {
            livePositionMs = 0L
            return@LaunchedEffect
        }
        if (!isScrubbing) {
            livePositionMs = playerViewModel.currentPlaybackPositionMs()
        }
        while (isPlayingTargetSong) {
            delay(40L)
            if (!isScrubbing) {
                livePositionMs = playerViewModel.currentPlaybackPositionMs()
            }
        }
    }

    val displayedPositionMs = if (isScrubbing) {
        (scrubPositionFraction * effectiveDurationMs).toLong().coerceIn(0L, effectiveDurationMs)
    } else {
        livePositionMs.coerceIn(0L, effectiveDurationMs)
    }

    val activePlayingIndex = remember(session.lines, displayedPositionMs, isCurrentSongLoaded) {
        if (isCurrentSongLoaded) {
            LrcTapSyncEngine.activePlayingLineIndex(session, displayedPositionMs)
        } else {
            -1
        }
    }

    fun ensurePlayingThisSong(seekToMs: Long? = null, startPlaying: Boolean = true) {
        if (!isCurrentSongLoaded) {
            playerViewModel.openQueueAtPosition(
                queue = listOf(song),
                position = 0,
                positionMs = seekToMs ?: 0L,
                startPlaying = startPlaying
            )
            livePositionMs = seekToMs ?: 0L
        } else {
            if (seekToMs != null) {
                val clamped = seekToMs.coerceIn(0L, effectiveDurationMs)
                playerViewModel.seekTo(clamped)
                livePositionMs = clamped
            }
            if (startPlaying && !isPlaying) {
                playerViewModel.play()
            }
        }
    }

    val primary = playerColorScheme.primary
    val surface = playerColorScheme.surface
    val cardSurface = remember(primary, surface) { lerp(surface, primary, 0.08f) }
    val activeCardSurface = remember(primary, surface) { lerp(surface, primary, 0.17f) }
    val borderColor = primary.copy(alpha = 0.24f)
    val secondaryText = primary.copy(alpha = 0.74f)

    if (session.lines.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_timer_24dp),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = stringResource(R.string.lyrics_tap_sync_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.lyrics_tap_sync_empty_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onSwitchToTextEditor,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = surface
                        )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.lyrics_tap_sync_go_to_text_editor),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        return
    }

    val listState = rememberLazyListState()
    LaunchedEffect(session.activeIndex) {
        if (session.activeIndex in session.lines.indices) {
            val targetScroll = (session.activeIndex - 1).coerceAtLeast(0)
            listState.animateScrollToItem(targetScroll)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Transport & Live Clock Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cardSurface,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${LrcTapSyncEngine.formatClock(displayedPositionMs)} / ${
                            LrcTapSyncEngine.formatClock(effectiveDurationMs)
                        }",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.lyrics_tap_sync_progress,
                                session.timedCount,
                                session.lines.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Slider(
                    value = if (isScrubbing) {
                        scrubPositionFraction
                    } else {
                        (displayedPositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
                    },
                    onValueChange = { fraction ->
                        isScrubbing = true
                        scrubPositionFraction = fraction.coerceIn(0f, 1f)
                    },
                    onValueChangeFinished = {
                        val targetMs = (scrubPositionFraction * effectiveDurationMs).toLong()
                            .coerceIn(0L, effectiveDurationMs)
                        isScrubbing = false
                        ensurePlayingThisSong(seekToMs = targetMs, startPlaying = isPlayingTargetSong)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = primary,
                        activeTrackColor = primary,
                        inactiveTrackColor = primary.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            ensurePlayingThisSong(seekToMs = 0L, startPlaying = true)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_restart_alt_24dp),
                            contentDescription = stringResource(R.string.lyrics_tap_sync_restart_desc),
                            tint = primary
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = (displayedPositionMs - 3_000L).coerceAtLeast(0L)
                            ensurePlayingThisSong(seekToMs = target, startPlaying = isPlayingTargetSong)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_fast_rewind_24dp),
                            contentDescription = stringResource(R.string.lyrics_tap_sync_rewind_desc),
                            tint = primary
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            if (isPlayingTargetSong) {
                                playerViewModel.pause()
                            } else {
                                ensurePlayingThisSong(startPlaying = true)
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = primary,
                            contentColor = surface
                        ),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isPlayingTargetSong) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = (displayedPositionMs + 3_000L).coerceAtMost(effectiveDurationMs)
                            ensurePlayingThisSong(seekToMs = target, startPlaying = isPlayingTargetSong)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_fast_forward_24dp),
                            contentDescription = stringResource(R.string.lyrics_tap_sync_forward_desc),
                            tint = primary
                        )
                    }
                }

                Text(
                    text = stringResource(
                        if (isCurrentSongLoaded) {
                            R.string.lyrics_tap_sync_hint_playing
                        } else {
                            R.string.lyrics_tap_sync_hint_start_playback
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Scrollable Lyric Lines List
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            itemsIndexed(
                items = session.lines,
                key = { _, line -> line.id }
            ) { index, line ->
                val isCursor = index == session.activeIndex
                val isCurrentlyPlaying = index == activePlayingIndex
                TapSyncLineItem(
                    line = line,
                    isCursor = isCursor,
                    isCurrentlyPlaying = isCurrentlyPlaying,
                    primary = primary,
                    surface = surface,
                    cardSurface = cardSurface,
                    activeCardSurface = activeCardSurface,
                    onSelect = {
                        onSessionChange(LrcTapSyncEngine.selectLine(session, index))
                    },
                    onSeekToTimestamp = { ts ->
                        ensurePlayingThisSong(seekToMs = ts, startPlaying = true)
                    },
                    onNudgeLine = { deltaMs ->
                        onSessionChange(LrcTapSyncEngine.nudgeLine(session, index, deltaMs))
                    },
                    onClearTimestamp = {
                        onSessionChange(LrcTapSyncEngine.clearLineTimestamp(session, index))
                    }
                )
            }
        }

        // Global Offset Nudge & Undo Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            StudioUtilityChip(
                label = stringResource(R.string.lyrics_tap_sync_undo),
                iconRes = R.drawable.ic_restart_alt_24dp,
                enabled = session.canUndo,
                primary = primary,
                cardSurface = cardSurface,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSessionChange(LrcTapSyncEngine.undo(session))
                }
            )

            listOf(-250L to "-250ms", -100L to "-100ms", 100L to "+100ms", 250L to "+250ms").forEach { (delta, label) ->
                StudioUtilityChip(
                    label = label,
                    iconRes = null,
                    enabled = session.timedCount > 0,
                    primary = primary,
                    cardSurface = cardSurface,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSessionChange(LrcTapSyncEngine.nudgeAllTimedLines(session, delta))
                        context.showToast(
                            context.getString(R.string.lyrics_tap_sync_nudge_toast, label.removeSuffix("ms"))
                        )
                    }
                )
            }

            StudioUtilityChip(
                label = stringResource(R.string.lyrics_tap_sync_clear_all),
                iconRes = R.drawable.ic_clear_all_24dp,
                enabled = session.timedCount > 0,
                primary = primary,
                cardSurface = cardSurface,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSessionChange(LrcTapSyncEngine.clearAllTimestamps(session))
                }
            )
        }

        // Primary Thumb-Friendly Tap-to-Stamp Button
        val currentLine = session.currentLine
        Button(
            onClick = {
                val stampMs = if (isCurrentSongLoaded) {
                    playerViewModel.currentPlaybackPositionMs()
                } else {
                    ensurePlayingThisSong(seekToMs = 0L, startPlaying = true)
                    0L
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSessionChange(LrcTapSyncEngine.stampCurrentLine(session, stampMs))
            },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primary,
                contentColor = surface
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
        ) {
            Icon(
                painter = painterResource(
                    if (session.isAllTimed) R.drawable.ic_check_24dp else R.drawable.ic_touch_app_24dp
                ),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(
                        if (session.isAllTimed) {
                            R.string.lyrics_tap_sync_stamp_all_done
                        } else {
                            R.string.lyrics_tap_sync_stamp_button
                        }
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (currentLine != null) {
                    Text(
                        text = currentLine.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = surface.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TapSyncLineItem(
    line: TapSyncLine,
    isCursor: Boolean,
    isCurrentlyPlaying: Boolean,
    primary: androidx.compose.ui.graphics.Color,
    surface: androidx.compose.ui.graphics.Color,
    cardSurface: androidx.compose.ui.graphics.Color,
    activeCardSurface: androidx.compose.ui.graphics.Color,
    onSelect: () -> Unit,
    onSeekToTimestamp: (Long) -> Unit,
    onNudgeLine: (Long) -> Unit,
    onClearTimestamp: () -> Unit
) {
    val containerColor = when {
        isCursor -> activeCardSurface
        isCurrentlyPlaying -> lerp(surface, primary, 0.12f)
        else -> cardSurface
    }
    val border = when {
        isCursor -> BorderStroke(1.5.dp, primary)
        isCurrentlyPlaying -> BorderStroke(1.dp, primary.copy(alpha = 0.45f))
        else -> BorderStroke(1.dp, primary.copy(alpha = 0.12f))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val ts = line.timestampMs
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (ts != null) primary else primary.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = ts != null) {
                            if (ts != null) onSeekToTimestamp(ts)
                        }
                ) {
                    Text(
                        text = if (ts != null) LrcTapSyncEngine.formatTimestamp(ts) else "[--:--.--]",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (ts != null) surface else primary.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }

                if (isCurrentlyPlaying) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(primary)
                    )
                }

                Text(
                    text = line.text,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCursor || isCurrentlyPlaying) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCursor || ts != null) primary else primary.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (ts != null) {
                    IconButton(
                        onClick = onClearTimestamp,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = stringResource(R.string.lyrics_tap_sync_clear_line_desc),
                            tint = primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Per-line fine nudge controls shown cleanly on the selected timed line
            if (isCursor && line.timestampMs != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onNudgeLine(-100L) },
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = "-100ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                    }
                    OutlinedButton(
                        onClick = { onNudgeLine(100L) },
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = "+100ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioUtilityChip(
    label: String,
    iconRes: Int?,
    enabled: Boolean,
    primary: androidx.compose.ui.graphics.Color,
    cardSurface: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val alpha = if (enabled) 1f else 0.42f
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = cardSurface,
        border = BorderStroke(1.dp, primary.copy(alpha = if (enabled) 0.28f else 0.12f)),
        onClick = onClick,
        enabled = enabled
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = primary.copy(alpha = alpha),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = primary.copy(alpha = alpha)
            )
        }
    }
}
