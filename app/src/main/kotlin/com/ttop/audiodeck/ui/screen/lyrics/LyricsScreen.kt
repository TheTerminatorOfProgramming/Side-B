package com.ttop.audiodeck.ui.screen.lyrics

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.core.model.lyrics.LyricsViewState
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.model.lyrics.SyncedLyrics
import com.ttop.audiodeck.ui.component.compose.AnimatedEqBars
import com.ttop.audiodeck.ui.component.compose.decoration.FadingEdges
import com.ttop.audiodeck.ui.component.compose.decoration.fadingEdges
import com.ttop.audiodeck.ui.component.compose.lyrics.LyricsPinchSizeIndicator
import com.ttop.audiodeck.ui.component.compose.lyrics.LyricsView
import com.ttop.audiodeck.ui.component.compose.lyrics.rememberLyricsPinchZoom
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.PlayerTheme
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.isActive
import org.koin.compose.viewmodel.koinActivityViewModel
import kotlin.time.Duration.Companion.milliseconds

sealed class LyricsUiState(open val id: Long) {
    data class Loading(override val id: Long) : LyricsUiState(id)
    data class Empty(override val id: Long) : LyricsUiState(id)
    data class Instrumental(override val id: Long) : LyricsUiState(id)
    data class Plain(override val id: Long, val lyrics: String) : LyricsUiState(id)
    data class Synced(override val id: Long, val syncedLyrics: SyncedLyrics) : LyricsUiState(id)
}

@Composable
private fun rememberLyricsViewState(lyrics: SyncedLyrics): LyricsViewState {
    return remember(lyrics) { LyricsViewState(lyrics) }
}

private const val FORWARD_SEEK_THRESHOLD_MS = 300L
private const val BACKWARD_SEEK_THRESHOLD_MS = 100L

@Composable
fun rememberSmoothPlaybackPosition(
    id: Long,
    playerProgress: Long,
    playbackSpeed: Float,
    isPlaying: Boolean
): State<Long> {
    val position = remember(id) { mutableLongStateOf(playerProgress) }

    val latestProgress by rememberUpdatedState(playerProgress)
    val latestSpeed by rememberUpdatedState(playbackSpeed)

    LaunchedEffect(id, isPlaying, playbackSpeed) {
        if (!isPlaying) {
            position.longValue = latestProgress
            return@LaunchedEffect
        }

        var anchorProgress = latestProgress
        var anchorRealtime = SystemClock.elapsedRealtime()
        var lastReportedProgress = latestProgress
        position.longValue = anchorProgress

        while (isActive) {
            withFrameNanos {
                val now = SystemClock.elapsedRealtime()
                val extrapolated = anchorProgress + ((now - anchorRealtime) * latestSpeed).toLong()

                // The reported progress is quantized and can also stall between updates, so
                // following it directly would step the brush backward. Re-anchor only on genuine
                // discontinuities instead: the report jumping back (seek back) or running well
                // ahead of the extrapolation (seek forward / clock drift correction).
                val seekBackward = latestProgress < lastReportedProgress - BACKWARD_SEEK_THRESHOLD_MS
                val seekForward = latestProgress - extrapolated > FORWARD_SEEK_THRESHOLD_MS

                if (seekBackward || seekForward) {
                    anchorProgress = latestProgress
                    anchorRealtime = now
                    position.longValue = latestProgress
                } else {
                    position.longValue = extrapolated
                }

                lastReportedProgress = latestProgress
            }
        }
    }

    return position
}

@Composable
fun CoverLyricsScreen(
    modifier: Modifier = Modifier,
    lyricsViewModel: LyricsViewModel,
    playerViewModel: PlayerViewModel = koinActivityViewModel(),
    nowPlayingScreen: NowPlayingScreen = Preferences.nowPlayingScreen,
    isLimitedExperience: Boolean = false,
    bottomOverlayPadding: Dp = 0.dp,
    onEditorClick: () -> Unit,
    onTagClick: () -> Unit,
    onToggleLyrics: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()

    val lyricsViewSettings by lyricsViewModel.playerLyricsViewSettings.collectAsStateWithLifecycle()
    val uiState by lyricsViewModel.lyricsUiState.collectAsStateWithLifecycle()

    var showDelayControls by remember { mutableStateOf(Preferences.showSyncedLyricsDelayControls) }

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(context)
    )

    val isDoubleTapLyrics by lyricsViewModel.lyricsGestureDoubleTap.collectAsStateWithLifecycle()
    val alwaysShowLyrics by lyricsViewModel.alwaysShowLyrics.collectAsStateWithLifecycle()
    val lyricsOverAlbumArt by lyricsViewModel.lyricsOverAlbumArt.collectAsStateWithLifecycle()
    val lyricsPinchToZoom by lyricsViewModel.lyricsPinchToZoom.collectAsStateWithLifecycle()

    val nps = nowPlayingScreen
    val overlayCardMode = lyricsOverAlbumArt && !nps.isFullBleedArtwork
    val overlayFullBleedMode = lyricsOverAlbumArt && nps.isFullBleedArtwork

    val lyricsColor = playerColorScheme.primary
    val scrimBaseColor = playerColorScheme.surface
    val overlayScrim = remember(scrimBaseColor) {
        Brush.verticalGradient(
            colors = listOf(
                scrimBaseColor.copy(alpha = 0.55f),
                scrimBaseColor.copy(alpha = 0.65f),
                scrimBaseColor.copy(alpha = 0.75f)
            )
        )
    }

    val buttonContainerColor = playerColorScheme.primary
    val buttonContentColor = playerColorScheme.surface

    PlayerTheme(playerColorScheme) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(isDoubleTapLyrics, alwaysShowLyrics) {
                    if (!alwaysShowLyrics) {
                        detectTapGestures(
                            onDoubleTap = if (isDoubleTapLyrics) {
                                { _ -> onToggleLyrics?.invoke() }
                            } else null,
                            onLongPress = if (!isDoubleTapLyrics) {
                                { onToggleLyrics?.invoke() }
                            } else null
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val squareSize = minOf(maxWidth, maxHeight)
            val coverSize = (squareSize - 32.dp).coerceAtLeast(0.dp)
            val contentModifier = when {
                overlayCardMode -> Modifier
                    .size(coverSize)
                    .clip(RoundedCornerShape(18.dp))
                    .background(overlayScrim)
                overlayFullBleedMode -> Modifier
                    .fillMaxSize()
                    .background(overlayScrim)
                else -> Modifier.fillMaxSize()
            }

            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val areaTopPadding = if (nps.isFullBleedArtwork) statusBarTop else 0.dp
            val areaBottomPadding = if (nps.isFullBleedArtwork) bottomOverlayPadding else 0.dp

            Box(modifier = contentModifier) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = areaTopPadding, bottom = areaBottomPadding)
                ) {
                val visibleHeight = maxHeight
                val syncedVerticalPadding = (visibleHeight / 2).coerceAtLeast(48.dp)
                val syncedContentPadding = PaddingValues(
                    top = syncedVerticalPadding,
                    bottom = syncedVerticalPadding.coerceAtLeast(72.dp),
                    start = 16.dp,
                    end = 16.dp
                )
                val plainContentPadding = PaddingValues(
                    top = if (overlayCardMode) 20.dp else 24.dp,
                    bottom = 72.dp,
                    start = 16.dp,
                    end = 16.dp
                )

                val buttonHorizontalPadding = if (overlayCardMode) 12.dp else 16.dp
                val buttonPosition = 8.dp
                val delayControlsPosition = 6.dp

                val fadingTop = if (overlayCardMode) 36.dp else 56.dp
                val fadingBottom = if (overlayCardMode) 48.dp else 64.dp

                val isSyncedLyrics = uiState is LyricsUiState.Synced
                val canPinchLyrics = isSyncedLyrics || uiState is LyricsUiState.Plain
                val pinchZoom = rememberLyricsPinchZoom(
                    enabled = lyricsPinchToZoom,
                    isSynced = isSyncedLyrics,
                    canPinch = canPinchLyrics,
                    settings = lyricsViewSettings,
                    onCommitFontSize = { isSynced, sizeSp ->
                        lyricsViewModel.setLyricsFontSize(isSynced, sizeSp)
                    }
                )

                LyricsSurface(
                    uiState = uiState,
                    playerViewModel = playerViewModel,
                    settings = pinchZoom.effectiveSettings,
                    contentPadding = if (isSyncedLyrics) syncedContentPadding else plainContentPadding,
                    contentColor = lyricsColor,
                    fadingEdges = FadingEdges(top = fadingTop, bottom = fadingBottom),
                    textAlign = TextAlign.Start,
                    isPlaying = isPlaying,
                    onSeekTo = { position ->
                        playerViewModel.seekTo(position)
                    },
                    onDoubleTap = if (!alwaysShowLyrics && isDoubleTapLyrics) {
                        { onToggleLyrics?.invoke() }
                    } else null,
                    onLongPress = if (!alwaysShowLyrics && !isDoubleTapLyrics) {
                        { onToggleLyrics?.invoke() }
                    } else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(pinchZoom.modifier),
                )

                LyricsPinchSizeIndicator(
                    visible = pinchZoom.showIndicator,
                    sizeSp = pinchZoom.indicatorSizeSp,
                    containerColor = buttonContainerColor,
                    contentColor = buttonContentColor,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                )

                if (!isLimitedExperience) {
                    val interactionSource1 = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(buttonHorizontalPadding, 0.dp, 0.dp, buttonPosition)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(buttonContainerColor, CircleShape)
                            .combinedClickable(
                                interactionSource = interactionSource1,
                                indication = ripple(color = buttonContentColor),
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onEditorClick()
                                },
                                onLongClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTagClick()
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_note_24dp),
                            contentDescription = stringResource(R.string.action_lyrics_editor),
                            tint = buttonContentColor
                        )
                    }
                }

                if (!isLimitedExperience && uiState is LyricsUiState.Synced) {
                    val interactionSource2 = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(0.dp, 0.dp, buttonHorizontalPadding, buttonPosition)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(buttonContainerColor, CircleShape)
                            .clickable(
                                interactionSource = interactionSource2,
                                indication = ripple(color = buttonContentColor),
                                onClick = {
                                    showDelayControls = !showDelayControls
                                    Preferences.showSyncedLyricsDelayControls = showDelayControls
                                    hapticFeedback.performHapticFeedback(
                                        if (showDelayControls) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_timer_24dp),
                            contentDescription = stringResource(R.string.action_lyrics_delay),
                            tint = buttonContentColor
                        )
                    }
                }

                if (!isLimitedExperience && uiState is LyricsUiState.Synced && showDelayControls) {
                    var isGlobalDelay by remember { mutableStateOf(Preferences.useGlobalLyricsDelay) }
                    var delayMs by remember(uiState, isGlobalDelay) {
                        mutableLongStateOf(
                            if (isGlobalDelay) Preferences.globalLyricsDelay
                            else ((uiState as? LyricsUiState.Synced)?.syncedLyrics?.offset ?: 0L)
                        )
                    }
                    var dropdownExpanded by rememberSaveable { mutableStateOf(false) }
                    val delayOptions = remember { (-1000L..1000L step 50L).toList() }

                    Column(
                        modifier = Modifier
                            .wrapContentSize()
                            .align(Alignment.BottomCenter)
                            .padding(bottom = delayControlsPosition)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(buttonContainerColor, RoundedCornerShape(16.dp))
                                    .clickable {
                                        isGlobalDelay = !isGlobalDelay
                                        lyricsViewModel.setUseGlobalOffset(currentSong, isGlobalDelay)
                                        hapticFeedback.performHapticFeedback(
                                            if (isGlobalDelay) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isGlobalDelay) stringResource(R.string.lyrics_delay_global) else stringResource(R.string.lyrics_delay_individual),
                                    color = buttonContentColor,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            AnimatedVisibility(visible = delayMs != 0L) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(buttonContainerColor, RoundedCornerShape(16.dp))
                                        .clickable {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                            delayMs = 0L
                                            if (isGlobalDelay) {
                                                lyricsViewModel.setGlobalOffset(currentSong, 0L)
                                            } else {
                                                lyricsViewModel.setUserOffset(currentSong, 0L)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_restart_alt_24dp),
                                        contentDescription = null,
                                        tint = buttonContentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.reset_action),
                                        color = buttonContentColor,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HoldableIconButton(
                                enabled = delayMs > -1000L,
                                containerColor = buttonContainerColor,
                                contentColor = buttonContentColor,
                                contentDescription = stringResource(R.string.lyrics_delay_decrease),
                                onClick = {
                                    delayMs = (delayMs - 50L).coerceIn(-1000L, 1000L)
                                    if (isGlobalDelay) {
                                        lyricsViewModel.setGlobalOffset(currentSong, delayMs)
                                    } else {
                                        lyricsViewModel.setUserOffset(currentSong, delayMs)
                                    }
                                },
                                onHold = {
                                    delayMs = (delayMs - 50L).coerceIn(-1000L, 1000L)
                                    if (isGlobalDelay) {
                                        lyricsViewModel.setGlobalOffset(currentSong, delayMs)
                                    } else {
                                        lyricsViewModel.setUserOffset(currentSong, delayMs)
                                    }
                                }
                            ) {
                                Text("\u2212", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }

                            Box(
                                modifier = Modifier.wrapContentSize()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(buttonContainerColor, RoundedCornerShape(20.dp))
                                        .clickable {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                            dropdownExpanded = true
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .widthIn(min = 84.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (delayMs > 0) "+$delayMs ms" else "$delayMs ms",
                                        color = buttonContentColor,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                DropdownMenu(
                                    expanded = dropdownExpanded,
                                    onDismissRequest = { dropdownExpanded = false },
                                    shape = RoundedCornerShape(20.dp),
                                    containerColor = buttonContainerColor
                                ) {
                                    delayOptions.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (option > 0) "+$option ms" else "$option ms",
                                                    color = buttonContentColor,
                                                    fontWeight = if (option == delayMs) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                                delayMs = option
                                                if (isGlobalDelay) {
                                                    lyricsViewModel.setGlobalOffset(currentSong, delayMs)
                                                } else {
                                                    lyricsViewModel.setUserOffset(currentSong, delayMs)
                                                }
                                                dropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            HoldableIconButton(
                                enabled = delayMs < 1000L,
                                containerColor = buttonContainerColor,
                                contentColor = buttonContentColor,
                                contentDescription = stringResource(R.string.lyrics_delay_increase),
                                onClick = {
                                    delayMs = (delayMs + 50L).coerceIn(-1000L, 1000L)
                                    if (isGlobalDelay) {
                                        lyricsViewModel.setGlobalOffset(currentSong, delayMs)
                                    } else {
                                        lyricsViewModel.setUserOffset(currentSong, delayMs)
                                    }
                                },
                                onHold = {
                                    delayMs = (delayMs + 50L).coerceIn(-1000L, 1000L)
                                    if (isGlobalDelay) {
                                        lyricsViewModel.setGlobalOffset(currentSong, delayMs)
                                    } else {
                                        lyricsViewModel.setUserOffset(currentSong, delayMs)
                                    }
                                }
                            ) {
                                Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun HoldableIconButton(
    onClick: () -> Unit,
    onHold: () -> Unit,
    enabled: Boolean = true,
    containerColor: Color,
    contentColor: Color,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed, enabled) {
        if (isPressed && enabled) {
            delay(400L.milliseconds)
            while (isPressed && enabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                onHold()
                delay(100L.milliseconds)
            }
        }
    }

    FilledIconButton(
        enabled = enabled,
        interactionSource = interactionSource,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.5f),
            disabledContentColor = contentColor.copy(alpha = 0.5f)
        ),
        modifier = if (contentDescription != null) {
            Modifier.semantics { this.contentDescription = contentDescription }
        } else {
            Modifier
        },
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        }
    ) {
        content()
    }
}

@Composable
private fun LyricsSurface(
    playerViewModel: PlayerViewModel,
    uiState: LyricsUiState,
    settings: LyricsViewSettings,
    contentPadding: PaddingValues,
    contentColor: Color,
    fadingEdges: FadingEdges,
    textAlign: TextAlign?,
    isPlaying: Boolean,
    onSeekTo: (Long) -> Unit,
    onDoubleTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val contentColor = contentColor

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = if (onDoubleTap != null) {
                        { _ -> onDoubleTap() }
                    } else null,
                    onLongPress = if (onLongPress != null) {
                        { _ -> onLongPress() }
                    } else null
                )
            }
    ) {
        when (uiState) {
            is LyricsUiState.Empty -> {
                Text(
                    text = stringResource(R.string.no_lyrics_found),
                    color = contentColor,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .align(Alignment.Center)
                )
            }

            is LyricsUiState.Loading -> {
                CircularWavyProgressIndicator(
                    color = contentColor,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is LyricsUiState.Instrumental -> {
                AnimatedEqBars(
                    color = contentColor,
                    isPlaying = isPlaying,
                    barCount = 5,
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.Center)
                )
            }

            is LyricsUiState.Plain -> {
                val scrollState = rememberScrollState()

                val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                LaunchedEffect(song) {
                    scrollState.scrollTo(0)
                }

                Column(
                    verticalArrangement = Arrangement.Top,
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = if (onDoubleTap != null) {
                                    { _ -> onDoubleTap() }
                                } else null,
                                onLongPress = if (onLongPress != null) {
                                    { _ -> onLongPress() }
                                } else null
                            )
                        }
                        .nestedScroll(rememberNestedScrollInteropConnection())
                        .fadingEdges(fadingEdges)
                        .verticalScroll(scrollState)
                        .padding(contentPadding)
                ) {
                    Text(
                        text = uiState.lyrics,
                        color = contentColor,
                        textAlign = textAlign,
                        style = settings.unsyncedStyle,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is LyricsUiState.Synced -> {
                val lyricsViewState =
                    rememberLyricsViewState(uiState.syncedLyrics)

                val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                val playerProgress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
                val playbackSpeed by playerViewModel.playbackSpeed.collectAsStateWithLifecycle()

                val smoothProgress =
                    rememberSmoothPlaybackPosition(
                        id = song.id,
                        playerProgress = playerProgress,
                        playbackSpeed = playbackSpeed,
                        isPlaying = isPlaying
                    )

                LaunchedEffect(song.id, lyricsViewState) {
                    while (isActive) {
                        withFrameNanos {
                            lyricsViewState.updatePosition(smoothProgress.value)
                        }
                    }
                }

                LyricsView(
                    state = lyricsViewState,
                    settings = settings,
                    contentPadding = contentPadding,
                    fadingEdges = fadingEdges,
                    contentColor = contentColor,
                    onSeekTo = onSeekTo,
                    onDoubleTap = onDoubleTap,
                    onLongPress = onLongPress
                )
            }
        }
    }
}