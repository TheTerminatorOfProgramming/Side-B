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

package com.ttop.audiodeck.ui.screen.dashboard

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.DeviceInfo
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.mediarouter.app.MediaRouteChooserDialog
import androidx.mediarouter.app.MediaRouteControllerDialog
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.core.model.lyrics.LyricsViewState
import com.ttop.audiodeck.core.model.player.ProgressState
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.playback.SleepTimer
import com.ttop.audiodeck.ui.component.compose.AnimatedEqBars
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.component.compose.decoration.FadingEdges
import com.ttop.audiodeck.ui.component.compose.decoration.fadingEdges
import com.ttop.audiodeck.ui.component.compose.lyrics.LyricsView
import com.ttop.audiodeck.ui.component.compose.player.NowPlayingSlider
import com.ttop.audiodeck.ui.component.compose.player.ThumbStyle
import com.ttop.audiodeck.ui.component.compose.player.TrackStyle
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor
import com.ttop.audiodeck.ui.screen.lyrics.LyricsUiState
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.lyrics.rememberSmoothPlaybackPosition
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.oem.SystemMediaControlResolver
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

enum class DashboardMode(val prefValue: String) {
    Car("car"),
    Desk("desk");

    companion object {
        fun fromPrefValue(value: String?): DashboardMode {
            return entries.firstOrNull { it.prefValue.equals(value, ignoreCase = true) } ?: Car
        }
    }
}

@Composable
fun DashboardScreen(
    playerViewModel: PlayerViewModel,
    lyricsViewModel: LyricsViewModel,
    sleepTimer: SleepTimer,
    dashboardMode: DashboardMode,
    onSelectMode: (DashboardMode) -> Unit,
    keepScreenAwake: Boolean,
    onToggleKeepScreenAwake: () -> Unit,
    deskNightDim: Boolean,
    onToggleDeskNightDim: () -> Unit,
    deskShowLyrics: Boolean,
    onToggleDeskShowLyrics: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val nextSong by playerViewModel.nextSongFlow.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle()
    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
    val shuffleModeEnabled by playerViewModel.shuffleModeFlow.collectAsStateWithLifecycle()
    val repeatMode by playerViewModel.repeatModeFlow.collectAsStateWithLifecycle()
    val deviceInfo by playerViewModel.deviceInfoFlow.collectAsStateWithLifecycle()
    val extraInfo by playerViewModel.extraInfoFlow.collectAsStateWithLifecycle()
    val sleepTimerWaitingFor by sleepTimer.waitingFor.collectAsStateWithLifecycle()
    val lyricsUiState by lyricsViewModel.lyricsUiState.collectAsState()
    val lyricsViewSettings by lyricsViewModel.playerLyricsViewSettings.collectAsState()
    val lyricsOverAlbumArt by lyricsViewModel.lyricsOverAlbumArt.collectAsStateWithLifecycle()
    val isCasting = deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE

    var showQueueSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val activity = context as? Activity

    val hideSystemBars = remember(context) {
        {
            activity?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(currentSong.id, dashboardMode, deskShowLyrics) {
        if (dashboardMode == DashboardMode.Desk && deskShowLyrics) {
            lyricsViewModel.updateSong(currentSong)
        }
    }

    var horizontalFold by remember { mutableStateOf<FoldingFeature?>(null) }
    LaunchedEffect(activity) {
        if (activity != null) {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collect { layoutInfo ->
                    horizontalFold = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull {
                            it.orientation == FoldingFeature.Orientation.HORIZONTAL &&
                                it.state == FoldingFeature.State.HALF_OPENED
                        }
                }
        }
    }

    BackHandler(enabled = true) {
        if (showQueueSheet) {
            showQueueSheet = false
        }
        hideSystemBars()
    }

    key(deviceInfo) {
        Box(modifier = modifier.fillMaxSize()) {
            Crossfade(
                targetState = dashboardMode,
                animationSpec = tween(durationMillis = 280),
                label = "dashboard_mode_crossfade"
            ) { mode ->
                when (mode) {
                    DashboardMode.Car -> {
                        CarModeContent(
                            currentSong = currentSong,
                            nextSong = nextSong,
                            isPlaying = isPlaying,
                            progress = progress,
                            duration = duration,
                            queueSize = queue.size,
                            shuffleModeEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            extraInfo = extraInfo,
                            sleepTimerWaitingFor = sleepTimerWaitingFor,
                            keepScreenAwake = keepScreenAwake,
                            onSelectMode = onSelectMode,
                            onToggleKeepScreenAwake = onToggleKeepScreenAwake,
                            onOpenQueue = { showQueueSheet = true },
                            onSeekTo = { playerViewModel.seekTo(it) },
                            onSeekBack = { playerViewModel.seekBack() },
                            onSeekForward = { playerViewModel.seekForward() },
                            onTogglePlayPause = { playerViewModel.togglePlayPause() },
                            onNext = { playerViewModel.seekToNext() },
                            onPrevious = { playerViewModel.seekToPrevious() },
                            onToggleShuffle = { playerViewModel.toggleShuffleMode() },
                            onToggleRepeat = { playerViewModel.cycleRepeatMode() },
                            onExit = onExit
                        )
                    }

                    DashboardMode.Desk -> {
                        DeskModeContent(
                            playerViewModel = playerViewModel,
                            currentSong = currentSong,
                            nextSong = nextSong,
                            isPlaying = isPlaying,
                            progress = progress,
                            duration = duration,
                            queueSize = queue.size,
                            shuffleModeEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            isCasting = isCasting,
                            extraInfo = extraInfo,
                            sleepTimerWaitingFor = sleepTimerWaitingFor,
                            lyricsUiState = lyricsUiState,
                            lyricsViewSettings = lyricsViewSettings,
                            horizontalFold = horizontalFold,
                            keepScreenAwake = keepScreenAwake,
                            nightDim = deskNightDim,
                            showLyrics = deskShowLyrics,
                            lyricsOverAlbumArt = lyricsOverAlbumArt,
                            onSelectMode = onSelectMode,
                            onToggleKeepScreenAwake = onToggleKeepScreenAwake,
                            onToggleNightDim = onToggleDeskNightDim,
                            onToggleShowLyrics = onToggleDeskShowLyrics,
                            onOpenQueue = { showQueueSheet = true },
                            onSeekTo = { playerViewModel.seekTo(it) },
                            onTogglePlayPause = { playerViewModel.togglePlayPause() },
                            onNext = { playerViewModel.seekToNext() },
                            onPrevious = { playerViewModel.seekToPrevious() },
                            onToggleShuffle = { playerViewModel.toggleShuffleMode() },
                            onToggleRepeat = { playerViewModel.cycleRepeatMode() },
                            onExit = onExit
                        )
                    }
                }
            }

            // In-window Fullscreen Queue Panel (keeps status bar 100% hidden)
            AnimatedVisibility(
                visible = showQueueSheet,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                BackHandler {
                    showQueueSheet = false
                }

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    color = Color(0xFF0E0E12)
                ) {
                    CarQueueSheetContent(
                        queue = queue,
                        currentSong = currentSong,
                        onSongClick = { index ->
                            playerViewModel.playSongAt(index)
                            showQueueSheet = false
                        },
                        onClose = { showQueueSheet = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun CarModeContent(
    currentSong: Song,
    nextSong: Song,
    isPlaying: Boolean,
    progress: Long,
    duration: Long,
    queueSize: Int,
    shuffleModeEnabled: Boolean,
    repeatMode: Int,
    extraInfo: String?,
    sleepTimerWaitingFor: SleepTimerWaitingFor?,
    keepScreenAwake: Boolean,
    onSelectMode: (DashboardMode) -> Unit,
    onToggleKeepScreenAwake: () -> Unit,
    onOpenQueue: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onExit: () -> Unit
) {
    val palette = remember { deskPalette(nightDim = false) }
    val clockState = rememberDeskClockState()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isLargeScreen = configuration.smallestScreenWidthDp >= 600

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0F))
    ) {
        // Ambient blurred album-art backdrop matching Desk Mode
        MediaImage(
            model = currentSong,
            modifier = Modifier
                .fillMaxSize()
                .blur(56.dp)
                .alpha(0.42f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB808080E),
                            Color(0xD409090F),
                            Color(0xEC07070B)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = if (isLargeScreen) 32.dp else 20.dp, vertical = 16.dp)
        ) {
            CarHeaderBar(
                palette = palette,
                sleepTimerWaitingFor = sleepTimerWaitingFor,
                keepScreenAwake = keepScreenAwake,
                onSelectMode = onSelectMode,
                onToggleKeepScreenAwake = onToggleKeepScreenAwake,
                onExit = onExit
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(if (isLargeScreen) 36.dp else 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Column: Album Art Showcase + Tall Up Next / Queue Bar
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.44f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            DeskArtworkCard(
                                song = currentSong,
                                isPlaying = isPlaying,
                                palette = palette,
                                nightDim = false,
                                modifier = Modifier
                                    .fillMaxHeight(0.92f)
                                    .aspectRatio(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        DeskUpNextBar(
                            nextSong = nextSong,
                            queueCount = queueSize,
                            palette = palette,
                            onClick = onOpenQueue,
                            barHeight = 60.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Right Column: Glanceable Clock + Bold Metadata + Driving Controls
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.56f),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.Start
                        ) {
                            DeskClockDisplay(
                                clockState = clockState,
                                palette = palette,
                                timeFontSize = if (isLargeScreen) 84.sp else 56.sp,
                                horizontalAlignment = Alignment.Start,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(if (isLargeScreen) 20.dp else 12.dp))

                            CarSongMetadata(
                                song = currentSong,
                                extraInfo = extraInfo,
                                palette = palette,
                                centered = false
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        CarProgressBar(
                            progress = progress,
                            duration = duration,
                            isPlaying = isPlaying,
                            palette = palette,
                            onSeekTo = onSeekTo,
                            onSeekBack = onSeekBack,
                            onSeekForward = onSeekForward
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        CarPlaybackControls(
                            isPlaying = isPlaying,
                            shuffleEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            palette = palette,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onToggleShuffle = onToggleShuffle,
                            onToggleRepeat = onToggleRepeat
                        )
                    }
                }
            } else {
                // Portrait Car Mount Layout
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    DeskClockDisplay(
                        clockState = clockState,
                        palette = palette,
                        timeFontSize = if (isLargeScreen) 76.sp else 54.sp,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        DeskArtworkCard(
                            song = currentSong,
                            isPlaying = isPlaying,
                            palette = palette,
                            nightDim = false,
                            modifier = Modifier
                                .fillMaxHeight(0.92f)
                                .aspectRatio(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    CarSongMetadata(
                        song = currentSong,
                        extraInfo = extraInfo,
                        palette = palette,
                        centered = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    CarProgressBar(
                        progress = progress,
                        duration = duration,
                        isPlaying = isPlaying,
                        palette = palette,
                        onSeekTo = onSeekTo,
                        onSeekBack = onSeekBack,
                        onSeekForward = onSeekForward
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    CarPlaybackControls(
                        isPlaying = isPlaying,
                        shuffleEnabled = shuffleModeEnabled,
                        repeatMode = repeatMode,
                        palette = palette,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onToggleShuffle = onToggleShuffle,
                        onToggleRepeat = onToggleRepeat
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    DeskUpNextBar(
                        nextSong = nextSong,
                        queueCount = queueSize,
                        palette = palette,
                        onClick = onOpenQueue,
                        barHeight = 60.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private data class DeskPalette(
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val surfaceGlass: Color,
    val surfaceStrong: Color,
    val surfaceBorder: Color,
    val accentBg: Color,
    val accentContent: Color
)

private fun deskPalette(nightDim: Boolean): DeskPalette {
    return if (nightDim) {
        DeskPalette(
            primaryText = Color(0xFFC9C1B4),
            secondaryText = Color(0xFF8C857A),
            mutedText = Color(0xFF5C574F),
            surfaceGlass = Color(0xFF141311),
            surfaceStrong = Color(0xFF1E1C19),
            surfaceBorder = Color(0xFF2B2824),
            accentBg = Color(0xFF3A352E),
            accentContent = Color(0xFFD9D1C4)
        )
    } else {
        DeskPalette(
            primaryText = Color.White,
            secondaryText = Color.White.copy(alpha = 0.76f),
            mutedText = Color.White.copy(alpha = 0.48f),
            surfaceGlass = Color.White.copy(alpha = 0.11f),
            surfaceStrong = Color.White.copy(alpha = 0.18f),
            surfaceBorder = Color.White.copy(alpha = 0.16f),
            accentBg = Color.White,
            accentContent = Color(0xFF111116)
        )
    }
}

private data class DeskClockState(
    val timeText: String,
    val amPmText: String,
    val dateText: String
)

@Composable
private fun rememberDeskClockState(): DeskClockState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(DeskClockState("", "", "")) }

    LaunchedEffect(context) {
        val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
        while (isActive) {
            val is24Hour = DateFormat.is24HourFormat(context)
            val nowTime = LocalTime.now()
            val nowDate = LocalDate.now()
            val timeFormatter = DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm")
            val amPmFormatter = DateTimeFormatter.ofPattern("a", Locale.getDefault())
            state = DeskClockState(
                timeText = nowTime.format(timeFormatter),
                amPmText = if (is24Hour) "" else nowTime.format(amPmFormatter),
                dateText = nowDate.format(dateFormatter)
            )
            delay(1000.milliseconds)
        }
    }
    return state
}

@Composable
private fun DeskModeContent(
    playerViewModel: PlayerViewModel,
    currentSong: Song,
    nextSong: Song,
    isPlaying: Boolean,
    progress: Long,
    duration: Long,
    queueSize: Int,
    shuffleModeEnabled: Boolean,
    repeatMode: Int,
    isCasting: Boolean,
    extraInfo: String?,
    sleepTimerWaitingFor: SleepTimerWaitingFor?,
    lyricsUiState: LyricsUiState,
    lyricsViewSettings: LyricsViewSettings,
    horizontalFold: FoldingFeature?,
    keepScreenAwake: Boolean,
    nightDim: Boolean,
    showLyrics: Boolean,
    lyricsOverAlbumArt: Boolean,
    onSelectMode: (DashboardMode) -> Unit,
    onToggleKeepScreenAwake: () -> Unit,
    onToggleNightDim: () -> Unit,
    onToggleShowLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onExit: () -> Unit
) {
    val palette = remember(nightDim) { deskPalette(nightDim) }
    val clockState = rememberDeskClockState()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isLargeScreen = configuration.smallestScreenWidthDp >= 600

    // Subtle OLED pixel shift every 60 seconds while Night Dim mode is active
    var burnInStep by remember(nightDim) { mutableIntStateOf(0) }
    LaunchedEffect(nightDim) {
        if (!nightDim) {
            burnInStep = 0
            return@LaunchedEffect
        }
        while (isActive) {
            delay(60.seconds)
            burnInStep = (burnInStep + 1) % 5
        }
    }
    val shiftX by animateDpAsState(
        targetValue = when (burnInStep) {
            1 -> 4.dp
            2 -> (-4).dp
            3 -> 3.dp
            4 -> (-3).dp
            else -> 0.dp
        },
        animationSpec = tween(durationMillis = 1200),
        label = "oled_shift_x"
    )
    val shiftY by animateDpAsState(
        targetValue = when (burnInStep) {
            1 -> 3.dp
            2 -> 4.dp
            3 -> (-3).dp
            4 -> (-4).dp
            else -> 0.dp
        },
        animationSpec = tween(durationMillis = 1200),
        label = "oled_shift_y"
    )

    var contentTopInWindowPx by remember { mutableIntStateOf(0) }
    var contentHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    val isTabletopPosture = horizontalFold != null &&
        contentHeightPx > 0 &&
        (horizontalFold.bounds.top - contentTopInWindowPx) > with(density) { 160.dp.toPx() } &&
        (contentHeightPx - (horizontalFold.bounds.bottom - contentTopInWindowPx)) > with(density) { 160.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightDim) Color.Black else Color(0xFF0A0A0F))
    ) {
        // Ambient blurred album-art backdrop in normal Desk Mode
        if (!nightDim) {
            MediaImage(
                model = currentSong,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(56.dp)
                    .alpha(0.42f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xB808080E),
                                Color(0xD409090F),
                                Color(0xEC07070B)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .offset { IntOffset(shiftX.roundToPx(), shiftY.roundToPx()) }
                .padding(horizontal = if (isLargeScreen) 32.dp else 20.dp, vertical = 16.dp)
        ) {
            DeskHeaderBar(
                palette = palette,
                isCasting = isCasting,
                sleepTimerWaitingFor = sleepTimerWaitingFor,
                keepScreenAwake = keepScreenAwake,
                nightDim = nightDim,
                showLyrics = showLyrics,
                onSelectMode = onSelectMode,
                onToggleKeepScreenAwake = onToggleKeepScreenAwake,
                onToggleNightDim = onToggleNightDim,
                onToggleShowLyrics = onToggleShowLyrics,
                onExit = onExit
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        contentTopInWindowPx = coords.positionInWindow().y.toInt()
                        contentHeightPx = coords.size.height
                    }
            ) {
                val tabletopFold = horizontalFold.takeIf { isTabletopPosture }
                when {
                    tabletopFold != null -> {
                        val topPaneHeightDp = with(density) {
                            (tabletopFold.bounds.top - contentTopInWindowPx).coerceAtLeast(0).toDp()
                        }
                        val hingeGapDp = with(density) {
                            tabletopFold.bounds.height().coerceAtLeast(8).toDp()
                        }
                        DeskTabletopLayout(
                            topPaneHeight = topPaneHeightDp,
                            hingeGap = hingeGapDp,
                            palette = palette,
                            clockState = clockState,
                            playerViewModel = playerViewModel,
                            currentSong = currentSong,
                            nextSong = nextSong,
                            isPlaying = isPlaying,
                            progress = progress,
                            duration = duration,
                            queueSize = queueSize,
                            shuffleModeEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            extraInfo = extraInfo,
                            lyricsUiState = lyricsUiState,
                            lyricsViewSettings = lyricsViewSettings,
                            nightDim = nightDim,
                            showLyrics = showLyrics,
                            lyricsOverAlbumArt = lyricsOverAlbumArt,
                            onOpenQueue = onOpenQueue,
                            onSeekTo = onSeekTo,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onToggleShuffle = onToggleShuffle,
                            onToggleRepeat = onToggleRepeat
                        )
                    }

                    isLandscape -> {
                        DeskLandscapeLayout(
                            palette = palette,
                            clockState = clockState,
                            isLargeScreen = isLargeScreen,
                            playerViewModel = playerViewModel,
                            currentSong = currentSong,
                            nextSong = nextSong,
                            isPlaying = isPlaying,
                            progress = progress,
                            duration = duration,
                            queueSize = queueSize,
                            shuffleModeEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            extraInfo = extraInfo,
                            lyricsUiState = lyricsUiState,
                            lyricsViewSettings = lyricsViewSettings,
                            nightDim = nightDim,
                            showLyrics = showLyrics,
                            onOpenQueue = onOpenQueue,
                            onSeekTo = onSeekTo,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onToggleShuffle = onToggleShuffle,
                            onToggleRepeat = onToggleRepeat
                        )
                    }

                    else -> {
                        DeskPortraitLayout(
                            palette = palette,
                            clockState = clockState,
                            isLargeScreen = isLargeScreen,
                            playerViewModel = playerViewModel,
                            currentSong = currentSong,
                            nextSong = nextSong,
                            isPlaying = isPlaying,
                            progress = progress,
                            duration = duration,
                            queueSize = queueSize,
                            shuffleModeEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            extraInfo = extraInfo,
                            lyricsUiState = lyricsUiState,
                            lyricsViewSettings = lyricsViewSettings,
                            nightDim = nightDim,
                            showLyrics = showLyrics,
                            lyricsOverAlbumArt = lyricsOverAlbumArt,
                            onOpenQueue = onOpenQueue,
                            onSeekTo = onSeekTo,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onToggleShuffle = onToggleShuffle,
                            onToggleRepeat = onToggleRepeat
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeskTabletopLayout(
    topPaneHeight: Dp,
    hingeGap: Dp,
    palette: DeskPalette,
    clockState: DeskClockState,
    playerViewModel: PlayerViewModel,
    currentSong: Song,
    nextSong: Song,
    isPlaying: Boolean,
    progress: Long,
    duration: Long,
    queueSize: Int,
    shuffleModeEnabled: Boolean,
    repeatMode: Int,
    extraInfo: String?,
    lyricsUiState: LyricsUiState,
    lyricsViewSettings: LyricsViewSettings,
    nightDim: Boolean,
    showLyrics: Boolean,
    lyricsOverAlbumArt: Boolean,
    onOpenQueue: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Upper angled display above the physical hinge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(topPaneHeight)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val expandLyricsPane = showLyrics && !lyricsOverAlbumArt
            Column(
                modifier = Modifier
                    .weight(if (expandLyricsPane) 0.40f else 0.52f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                DeskClockDisplay(
                    clockState = clockState,
                    palette = palette,
                    timeFontSize = if (expandLyricsPane) 58.sp else 78.sp,
                    horizontalAlignment = Alignment.Start
                )
            }

            Box(
                modifier = Modifier
                    .weight(if (expandLyricsPane) 0.60f else 0.48f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                if (lyricsOverAlbumArt) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight(0.92f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(28.dp))
                    ) {
                        DeskArtworkCard(
                            song = currentSong,
                            isPlaying = isPlaying,
                            palette = palette,
                            nightDim = nightDim,
                            showEqBadge = !showLyrics,
                            modifier = Modifier.fillMaxSize()
                        )
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showLyrics,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            DeskLyricsPanel(
                                playerViewModel = playerViewModel,
                                uiState = lyricsUiState,
                                settings = lyricsViewSettings,
                                isPlaying = isPlaying,
                                palette = palette,
                                onSeekTo = onSeekTo,
                                isOverlay = true,
                                nightDim = nightDim,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    Crossfade(targetState = showLyrics, label = "tabletop_right_panel") { lyricsMode ->
                        if (lyricsMode) {
                            DeskLyricsPanel(
                                playerViewModel = playerViewModel,
                                uiState = lyricsUiState,
                                settings = lyricsViewSettings,
                                isPlaying = isPlaying,
                                palette = palette,
                                onSeekTo = onSeekTo,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            DeskArtworkCard(
                                song = currentSong,
                                isPlaying = isPlaying,
                                palette = palette,
                                nightDim = nightDim,
                                modifier = Modifier
                                    .fillMaxHeight(0.92f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(hingeGap))

        // Lower flat desk console below the hinge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DeskSongMetadata(
                song = currentSong,
                extraInfo = extraInfo,
                palette = palette,
                centered = true
            )

            DeskProgressBar(
                progress = progress,
                duration = duration,
                isPlaying = isPlaying,
                palette = palette,
                nightDim = nightDim,
                onSeekTo = onSeekTo
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    DeskPlaybackControls(
                        isPlaying = isPlaying,
                        shuffleEnabled = shuffleModeEnabled,
                        repeatMode = repeatMode,
                        palette = palette,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onToggleShuffle = onToggleShuffle,
                        onToggleRepeat = onToggleRepeat
                    )
                }

                DeskUpNextBar(
                    nextSong = nextSong,
                    queueCount = queueSize,
                    palette = palette,
                    onClick = onOpenQueue,
                    modifier = Modifier.width(240.dp)
                )
            }
        }
    }
}

@Composable
private fun DeskLandscapeLayout(
    palette: DeskPalette,
    clockState: DeskClockState,
    isLargeScreen: Boolean,
    playerViewModel: PlayerViewModel,
    currentSong: Song,
    nextSong: Song,
    isPlaying: Boolean,
    progress: Long,
    duration: Long,
    queueSize: Int,
    shuffleModeEnabled: Boolean,
    repeatMode: Int,
    extraInfo: String?,
    lyricsUiState: LyricsUiState,
    lyricsViewSettings: LyricsViewSettings,
    nightDim: Boolean,
    showLyrics: Boolean,
    onOpenQueue: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(if (isLargeScreen) 36.dp else 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Column: Artwork showcase + Up Next bar
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .weight(0.45f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                DeskArtworkCard(
                    song = currentSong,
                    isPlaying = isPlaying,
                    palette = palette,
                    nightDim = nightDim,
                    modifier = Modifier
                        .fillMaxHeight(0.92f)
                        .aspectRatio(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            DeskUpNextBar(
                nextSong = nextSong,
                queueCount = queueSize,
                palette = palette,
                onClick = onOpenQueue,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Right Column: Ambient Clock / Lyrics + Track Info + Controls
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .weight(0.55f),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                Crossfade(targetState = showLyrics, label = "desk_landscape_info") { lyricsMode ->
                    if (lyricsMode) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentSong.title.ifEmpty { stringResource(R.string.unknown_artist) },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentSong.displayArtistName(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = buildString {
                                        append(clockState.timeText)
                                        if (clockState.amPmText.isNotEmpty()) {
                                            append(" ")
                                            append(clockState.amPmText)
                                        }
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryText
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            DeskLyricsPanel(
                                playerViewModel = playerViewModel,
                                uiState = lyricsUiState,
                                settings = lyricsViewSettings,
                                isPlaying = isPlaying,
                                palette = palette,
                                onSeekTo = onSeekTo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.Start
                        ) {
                            DeskClockDisplay(
                                clockState = clockState,
                                palette = palette,
                                timeFontSize = if (isLargeScreen) 92.sp else 64.sp,
                                horizontalAlignment = Alignment.Start
                            )

                            Spacer(modifier = Modifier.height(if (isLargeScreen) 24.dp else 14.dp))

                            DeskSongMetadata(
                                song = currentSong,
                                extraInfo = extraInfo,
                                palette = palette,
                                centered = false
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            DeskProgressBar(
                progress = progress,
                duration = duration,
                isPlaying = isPlaying,
                palette = palette,
                nightDim = nightDim,
                onSeekTo = onSeekTo
            )

            Spacer(modifier = Modifier.height(8.dp))

            DeskPlaybackControls(
                isPlaying = isPlaying,
                shuffleEnabled = shuffleModeEnabled,
                repeatMode = repeatMode,
                palette = palette,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat
            )
        }
    }
}

@Composable
private fun DeskPortraitLayout(
    palette: DeskPalette,
    clockState: DeskClockState,
    isLargeScreen: Boolean,
    playerViewModel: PlayerViewModel,
    currentSong: Song,
    nextSong: Song,
    isPlaying: Boolean,
    progress: Long,
    duration: Long,
    queueSize: Int,
    shuffleModeEnabled: Boolean,
    repeatMode: Int,
    extraInfo: String?,
    lyricsUiState: LyricsUiState,
    lyricsViewSettings: LyricsViewSettings,
    nightDim: Boolean,
    showLyrics: Boolean,
    lyricsOverAlbumArt: Boolean,
    onOpenQueue: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        DeskClockDisplay(
            clockState = clockState,
            palette = palette,
            timeFontSize = if (isLargeScreen) 84.sp else 58.sp,
            horizontalAlignment = Alignment.CenterHorizontally
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (lyricsOverAlbumArt) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.92f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    DeskArtworkCard(
                        song = currentSong,
                        isPlaying = isPlaying,
                        palette = palette,
                        nightDim = nightDim,
                        showEqBadge = !showLyrics,
                        modifier = Modifier.fillMaxSize()
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showLyrics,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        DeskLyricsPanel(
                            playerViewModel = playerViewModel,
                            uiState = lyricsUiState,
                            settings = lyricsViewSettings,
                            isPlaying = isPlaying,
                            palette = palette,
                            onSeekTo = onSeekTo,
                            isOverlay = true,
                            nightDim = nightDim,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                Crossfade(targetState = showLyrics, label = "desk_portrait_center") { lyricsMode ->
                    if (lyricsMode) {
                        DeskLyricsPanel(
                            playerViewModel = playerViewModel,
                            uiState = lyricsUiState,
                            settings = lyricsViewSettings,
                            isPlaying = isPlaying,
                            palette = palette,
                            onSeekTo = onSeekTo,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        DeskArtworkCard(
                            song = currentSong,
                            isPlaying = isPlaying,
                            palette = palette,
                            nightDim = nightDim,
                            modifier = Modifier
                                .fillMaxHeight(0.92f)
                                .aspectRatio(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        DeskSongMetadata(
            song = currentSong,
            extraInfo = extraInfo,
            palette = palette,
            centered = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        DeskProgressBar(
            progress = progress,
            duration = duration,
            isPlaying = isPlaying,
            palette = palette,
            nightDim = nightDim,
            onSeekTo = onSeekTo
        )

        Spacer(modifier = Modifier.height(10.dp))

        DeskPlaybackControls(
            isPlaying = isPlaying,
            shuffleEnabled = shuffleModeEnabled,
            repeatMode = repeatMode,
            palette = palette,
            onTogglePlayPause = onTogglePlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onToggleShuffle = onToggleShuffle,
            onToggleRepeat = onToggleRepeat
        )

        Spacer(modifier = Modifier.height(14.dp))

        DeskUpNextBar(
            nextSong = nextSong,
            queueCount = queueSize,
            palette = palette,
            onClick = onOpenQueue,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DeskClockDisplay(
    clockState: DeskClockState,
    palette: DeskPalette,
    timeFontSize: androidx.compose.ui.unit.TextUnit,
    horizontalAlignment: Alignment.Horizontal,
    fontWeight: FontWeight = FontWeight.Light
) {
    Column(horizontalAlignment = horizontalAlignment) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = clockState.timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = timeFontSize,
                    lineHeight = timeFontSize,
                    fontWeight = fontWeight,
                    letterSpacing = (-2).sp
                ),
                color = palette.primaryText,
                maxLines = 1
            )
            if (clockState.amPmText.isNotEmpty()) {
                Text(
                    text = clockState.amPmText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = (timeFontSize.value * 0.28f).coerceIn(16f, 26f).sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.secondaryText,
                    modifier = Modifier.padding(bottom = (timeFontSize.value * 0.14f).dp)
                )
            }
        }

        if (clockState.dateText.isNotEmpty()) {
            Text(
                text = clockState.dateText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                ),
                color = palette.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeskArtworkCard(
    song: Song,
    isPlaying: Boolean,
    palette: DeskPalette,
    nightDim: Boolean,
    showEqBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (nightDim) 0.dp else 12.dp),
        border = if (nightDim) BorderStroke(1.dp, palette.surfaceBorder) else null,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MediaImage(
                model = song,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (nightDim) 0.48f else 1f)
            )
            if (isPlaying && showEqBadge) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = if (nightDim) 0.72f else 0.56f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                ) {
                    AnimatedEqBars(
                        color = palette.primaryText,
                        isPlaying = true,
                        barCount = 4,
                        barWidth = 3.dp,
                        gap = 2.5.dp,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .size(width = 22.dp, height = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DeskSongMetadata(
    song: Song,
    extraInfo: String?,
    palette: DeskPalette,
    centered: Boolean
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Text(
            text = song.title.ifEmpty { stringResource(R.string.unknown_artist) },
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            ),
            color = palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign
        )

        Spacer(modifier = Modifier.height(4.dp))

        val subtitle = buildString {
            append(song.displayArtistName())
            if (song.albumName.isNotBlank()) {
                append(" • ")
                append(song.albumName)
            }
        }

        Text(
            text = subtitle,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            ),
            color = palette.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign
        )

        if (!extraInfo.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = CircleShape,
                color = palette.surfaceGlass,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Text(
                    text = extraInfo,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.3.sp
                    ),
                    color = palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DeskLyricsPanel(
    playerViewModel: PlayerViewModel,
    uiState: LyricsUiState,
    settings: LyricsViewSettings,
    isPlaying: Boolean,
    palette: DeskPalette,
    onSeekTo: (Long) -> Unit,
    isOverlay: Boolean = false,
    nightDim: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(if (isOverlay) 28.dp else 24.dp),
        color = when {
            isOverlay && nightDim -> Color(0xB8000000)
            isOverlay -> Color(0x9C000000)
            else -> palette.surfaceGlass
        },
        border = if (isOverlay) null else BorderStroke(1.dp, palette.surfaceBorder),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when (uiState) {
                is LyricsUiState.Loading -> {
                    CircularWavyProgressIndicator(color = palette.primaryText)
                }

                is LyricsUiState.Empty -> {
                    Text(
                        text = stringResource(R.string.no_lyrics_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }

                is LyricsUiState.Instrumental -> {
                    AnimatedEqBars(
                        color = palette.primaryText,
                        isPlaying = isPlaying,
                        barCount = 5,
                        modifier = Modifier.size(48.dp)
                    )
                }

                is LyricsUiState.Plain -> {
                    val scrollState = rememberScrollState()
                    val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                    LaunchedEffect(song.id) {
                        scrollState.scrollTo(0)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .fadingEdges(FadingEdges(top = 28.dp, bottom = 28.dp))
                            .verticalScroll(scrollState)
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = uiState.lyrics,
                            color = palette.primaryText,
                            style = MaterialTheme.typography.titleMedium.copy(lineHeight = 28.sp),
                            textAlign = TextAlign.Start
                        )
                    }
                }

                is LyricsUiState.Synced -> {
                    val lyricsViewState = remember(uiState.syncedLyrics) {
                        LyricsViewState(uiState.syncedLyrics)
                    }
                    val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                    val playerProgress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
                    val playbackSpeed by playerViewModel.playbackSpeed.collectAsStateWithLifecycle()

                    val smoothProgress = rememberSmoothPlaybackPosition(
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
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 28.dp),
                        fadingEdges = FadingEdges(top = 36.dp, bottom = 36.dp),
                        contentColor = palette.primaryText,
                        onSeekTo = onSeekTo,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun DeskProgressBar(
    progress: Long,
    duration: Long,
    isPlaying: Boolean,
    palette: DeskPalette,
    nightDim: Boolean,
    onSeekTo: (Long) -> Unit
) {
    val progressState by remember(progress, duration) {
        derivedStateOf { ProgressState(progress, duration) }
    }

    val sliderState = rememberSliderState(value = progressState.fraction)

    LaunchedEffect(progressState) {
        if (progressState.mayUpdateUI && !sliderState.isDragging) {
            sliderState.value = progressState.fraction
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        NowPlayingSlider(
            sliderState = sliderState,
            isPlaying = isPlaying && !nightDim,
            trackStyle = if (isPlaying && !nightDim) TrackStyle.Wavy else TrackStyle.Straight,
            thumbStyle = ThumbStyle.Ball,
            colors = SliderDefaults.colors(
                thumbColor = palette.primaryText,
                activeTrackColor = palette.primaryText,
                inactiveTrackColor = palette.mutedText
            ),
            onValueChangeFinished = {
                val targetMs = (progressState.total * sliderState.value).toLong()
                onSeekTo(targetMs)
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = progressState.progressAsString,
                style = MaterialTheme.typography.labelMedium,
                color = palette.secondaryText
            )
            Text(
                text = progressState.totalAsString,
                style = MaterialTheme.typography.labelMedium,
                color = palette.secondaryText
            )
        }
    }
}

@Composable
private fun DeskPlaybackControls(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    palette: DeskPalette,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggleShuffle,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                painter = painterResource(
                    if (shuffleEnabled) R.drawable.ic_shuffle_on_24dp else R.drawable.ic_shuffle_24dp
                ),
                contentDescription = null,
                tint = if (shuffleEnabled) palette.primaryText else palette.mutedText,
                modifier = Modifier.size(22.dp)
            )
        }

        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(50.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_previous_24dp),
                contentDescription = null,
                tint = palette.primaryText,
                modifier = Modifier.size(32.dp)
            )
        }

        Surface(
            onClick = onTogglePlayPause,
            shape = CircleShape,
            color = palette.accentBg,
            modifier = Modifier.size(62.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(
                        if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
                    ),
                    contentDescription = stringResource(R.string.action_play_pause),
                    tint = palette.accentContent,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        IconButton(
            onClick = onNext,
            modifier = Modifier.size(50.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_next_24dp),
                contentDescription = null,
                tint = palette.primaryText,
                modifier = Modifier.size(32.dp)
            )
        }

        val (repeatIcon, repeatTint) = when (repeatMode) {
            Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_one_on_24dp to palette.primaryText
            Player.REPEAT_MODE_ALL -> R.drawable.ic_repeat_on_24dp to palette.primaryText
            else -> R.drawable.ic_repeat_24dp to palette.mutedText
        }

        IconButton(
            onClick = onToggleRepeat,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                painter = painterResource(repeatIcon),
                contentDescription = null,
                tint = repeatTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun DeskUpNextBar(
    nextSong: Song,
    queueCount: Int,
    palette: DeskPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    barHeight: Dp = 54.dp
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceGlass,
        border = BorderStroke(1.dp, palette.surfaceBorder),
        modifier = modifier.height(barHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (nextSong != Song.emptySong) {
                MediaImage(
                    model = nextSong,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    val activeLocale = LocalConfiguration.current.locales.get(0) ?: Locale.ROOT
                    Text(
                        text = stringResource(R.string.dashboard_up_next).uppercase(activeLocale),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = palette.mutedText,
                        maxLines = 1
                    )
                    Text(
                        text = "${nextSong.title} • ${nextSong.displayArtistName()}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_queue_music_24dp),
                    contentDescription = stringResource(R.string.playing_queue_label),
                    tint = palette.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.playing_queue_label),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.primaryText,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = CircleShape,
                color = palette.surfaceStrong
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_queue_music_24dp),
                        contentDescription = null,
                        tint = palette.primaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = queueCount.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryText
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun DeskHeaderBar(
    palette: DeskPalette,
    isCasting: Boolean,
    sleepTimerWaitingFor: SleepTimerWaitingFor?,
    keepScreenAwake: Boolean,
    nightDim: Boolean,
    showLyrics: Boolean,
    onSelectMode: (DashboardMode) -> Unit,
    onToggleKeepScreenAwake: () -> Unit,
    onToggleNightDim: () -> Unit,
    onToggleShowLyrics: () -> Unit,
    onExit: () -> Unit
) {
    val batteryState = rememberBatteryState()
    val headerContext = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Mode Switcher + Battery & Sleep Timer chips
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            DashboardModeToggle(
                currentMode = DashboardMode.Desk,
                onSelectMode = onSelectMode,
                surfaceColor = palette.surfaceGlass,
                borderColor = palette.surfaceBorder,
                selectedBg = palette.accentBg,
                selectedContent = palette.accentContent,
                unselectedContent = palette.secondaryText
            )

            Surface(
                shape = CircleShape,
                color = palette.surfaceGlass,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.height(36.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            if (batteryState.isCharging) {
                                R.drawable.ic_battery_charging_24dp
                            } else {
                                R.drawable.ic_battery_24dp
                            }
                        ),
                        contentDescription = null,
                        tint = if (nightDim) {
                            palette.secondaryText
                        } else when {
                            batteryState.isCharging -> Color(0xFF66BB6A)
                            batteryState.level <= 20 -> Color(0xFFEF5350)
                            batteryState.level <= 50 -> Color(0xFFFFB74D)
                            else -> Color(0xFF66BB6A)
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${batteryState.level}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText
                    )
                }
            }

            if (sleepTimerWaitingFor != null) {
                val timerLabel = when (sleepTimerWaitingFor) {
                    is SleepTimerWaitingFor.Countdown -> sleepTimerWaitingFor.formattedTimeUntilFinish
                    is SleepTimerWaitingFor.SongsRemaining -> {
                        if (sleepTimerWaitingFor.remainingSongs == 1) {
                            stringResource(R.string.sleep_timer_one_song)
                        } else {
                            stringResource(R.string.sleep_timer_x_songs, sleepTimerWaitingFor.remainingSongs)
                        }
                    }
                    SleepTimerWaitingFor.PendingQuit -> stringResource(R.string.dashboard_sleep_timer_ending)
                }
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_timer_24dp),
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = timerLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Right: Lyrics, Night Dim, Cast, Keep Awake, Exit
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeskHeaderIconButton(
                iconRes = R.drawable.ic_lyrics_outline_24dp,
                contentDescription = stringResource(R.string.dashboard_desk_lyrics),
                isActive = showLyrics,
                palette = palette,
                onClick = onToggleShowLyrics
            )

            DeskHeaderIconButton(
                iconRes = R.drawable.ic_bedtime_24dp,
                contentDescription = stringResource(R.string.dashboard_desk_night_dim),
                isActive = nightDim,
                palette = palette,
                onClick = onToggleNightDim
            )

            val headerView = LocalView.current
            DeskHeaderIconButton(
                iconRes = if (isCasting) {
                    androidx.media3.cast.R.drawable.media_route_button_connected
                } else {
                    androidx.media3.cast.R.drawable.media_route_button_disconnected
                },
                contentDescription = stringResource(R.string.media_route_menu_title),
                isActive = isCasting,
                palette = palette,
                onClick = {
                    headerView.performHapticFeedback()
                    openDashboardAudioOutput(headerContext, isCasting)
                }
            )

            DeskHeaderIconButton(
                iconRes = if (keepScreenAwake) R.drawable.ic_visibility_24dp else R.drawable.ic_visibility_off_24dp,
                contentDescription = stringResource(R.string.dashboard_keep_awake),
                isActive = false,
                palette = palette,
                onClick = onToggleKeepScreenAwake
            )

            DeskHeaderIconButton(
                iconRes = R.drawable.ic_close_24dp,
                contentDescription = stringResource(R.string.close_action),
                isActive = false,
                palette = palette,
                onClick = onExit
            )
        }
    }
}

@Composable
private fun DeskHeaderIconButton(
    iconRes: Int,
    contentDescription: String,
    isActive: Boolean,
    palette: DeskPalette,
    onClick: () -> Unit,
    buttonSize: Dp = 38.dp,
    iconSize: Dp = 20.dp
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isActive) palette.accentBg else palette.surfaceGlass,
        border = if (isActive) null else BorderStroke(1.dp, palette.surfaceBorder),
        modifier = Modifier.size(buttonSize)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = if (isActive) palette.accentContent else palette.primaryText,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun DashboardModeToggle(
    currentMode: DashboardMode,
    onSelectMode: (DashboardMode) -> Unit,
    surfaceColor: Color,
    borderColor: Color,
    selectedBg: Color,
    selectedContent: Color,
    unselectedContent: Color
) {
    Surface(
        shape = CircleShape,
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            DashboardMode.entries.forEach { mode ->
                val selected = mode == currentMode
                val labelRes = when (mode) {
                    DashboardMode.Car -> R.string.dashboard_mode_car
                    DashboardMode.Desk -> R.string.dashboard_mode_desk
                }
                Surface(
                    onClick = { onSelectMode(mode) },
                    shape = CircleShape,
                    color = if (selected) selectedBg else Color.Transparent,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) selectedContent else unselectedContent
                        )
                    }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun openDashboardAudioOutput(context: Context, isCasting: Boolean) {
    if (!SystemMediaControlResolver.openMediaOutputSwitcher(context)) {
        if (isCasting) {
            MediaRouteControllerDialog(context).show()
        } else {
            MediaRouteChooserDialog(context).apply {
                routeSelector = MediaRouteSelector.Builder()
                    .addControlCategory(MediaControlIntent.CATEGORY_REMOTE_PLAYBACK)
                    .build()
            }.show()
        }
    }
}

data class BatteryState(
    val level: Int,
    val isCharging: Boolean
)

@Composable
private fun rememberBatteryState(): BatteryState {
    val context = LocalContext.current
    var batteryState by remember {
        mutableStateOf(
            try {
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                val level = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
                BatteryState(level, isCharging)
            } catch (_: Exception) {
                BatteryState(100, false)
            }
        )
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

                if (level >= 0 && scale > 0) {
                    val percent = ((level / scale.toFloat()) * 100f).toInt()
                    batteryState = BatteryState(percent, isCharging)
                } else {
                    batteryState = batteryState.copy(isCharging = isCharging)
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        context.registerReceiver(receiver, filter)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
        }
    }

    return batteryState
}

@Composable
private fun CarHeaderBar(
    palette: DeskPalette,
    sleepTimerWaitingFor: SleepTimerWaitingFor?,
    keepScreenAwake: Boolean,
    onSelectMode: (DashboardMode) -> Unit,
    onToggleKeepScreenAwake: () -> Unit,
    onExit: () -> Unit
) {
    val batteryState = rememberBatteryState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Mode Switcher + Battery & Sleep Timer chips
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            DashboardModeToggle(
                currentMode = DashboardMode.Car,
                onSelectMode = onSelectMode,
                surfaceColor = palette.surfaceGlass,
                borderColor = palette.surfaceBorder,
                selectedBg = palette.accentBg,
                selectedContent = palette.accentContent,
                unselectedContent = palette.secondaryText
            )

            Surface(
                shape = CircleShape,
                color = palette.surfaceGlass,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.height(36.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            if (batteryState.isCharging) {
                                R.drawable.ic_battery_charging_24dp
                            } else {
                                R.drawable.ic_battery_24dp
                            }
                        ),
                        contentDescription = null,
                        tint = when {
                            batteryState.isCharging -> Color(0xFF66BB6A)
                            batteryState.level <= 20 -> Color(0xFFEF5350)
                            batteryState.level <= 50 -> Color(0xFFFFB74D)
                            else -> Color(0xFF66BB6A)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${batteryState.level}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryText
                    )
                }
            }

            if (sleepTimerWaitingFor != null) {
                val timerLabel = when (sleepTimerWaitingFor) {
                    is SleepTimerWaitingFor.Countdown -> sleepTimerWaitingFor.formattedTimeUntilFinish
                    is SleepTimerWaitingFor.SongsRemaining -> {
                        if (sleepTimerWaitingFor.remainingSongs == 1) {
                            stringResource(R.string.sleep_timer_one_song)
                        } else {
                            stringResource(R.string.sleep_timer_x_songs, sleepTimerWaitingFor.remainingSongs)
                        }
                    }
                    SleepTimerWaitingFor.PendingQuit -> stringResource(R.string.dashboard_sleep_timer_ending)
                }
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_timer_24dp),
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = timerLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Right: Driving-sized Keep Awake & Exit buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeskHeaderIconButton(
                iconRes = if (keepScreenAwake) R.drawable.ic_visibility_24dp else R.drawable.ic_visibility_off_24dp,
                contentDescription = stringResource(R.string.dashboard_keep_awake),
                isActive = false,
                palette = palette,
                buttonSize = 44.dp,
                iconSize = 22.dp,
                onClick = onToggleKeepScreenAwake
            )

            DeskHeaderIconButton(
                iconRes = R.drawable.ic_close_24dp,
                contentDescription = stringResource(R.string.close_action),
                isActive = false,
                palette = palette,
                buttonSize = 44.dp,
                iconSize = 22.dp,
                onClick = onExit
            )
        }
    }
}

@Composable
private fun CarSongMetadata(
    song: Song,
    extraInfo: String?,
    palette: DeskPalette,
    centered: Boolean
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Text(
            text = song.title.ifEmpty { stringResource(R.string.unknown_artist) },
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp
            ),
            color = palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = song.displayArtistName(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            ),
            color = palette.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign
        )

        if (!extraInfo.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = CircleShape,
                color = palette.surfaceGlass,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Text(
                    text = extraInfo,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.3.sp
                    ),
                    color = palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CarProgressBar(
    progress: Long,
    duration: Long,
    isPlaying: Boolean,
    palette: DeskPalette,
    onSeekTo: (Long) -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit
) {
    val progressState by remember(progress, duration) {
        derivedStateOf { ProgressState(progress, duration) }
    }

    val sliderState = rememberSliderState(
        value = progressState.fraction
    )

    LaunchedEffect(progressState) {
        if (progressState.mayUpdateUI && !sliderState.isDragging) {
            sliderState.value = progressState.fraction
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        NowPlayingSlider(
            sliderState = sliderState,
            isPlaying = isPlaying,
            trackStyle = if (isPlaying) TrackStyle.Wavy else TrackStyle.Straight,
            thumbStyle = ThumbStyle.Ball,
            colors = SliderDefaults.colors(
                thumbColor = palette.primaryText,
                activeTrackColor = palette.primaryText,
                inactiveTrackColor = palette.mutedText
            ),
            onValueChangeFinished = {
                val targetMs = (progressState.total * sliderState.value).toLong()
                onSeekTo(targetMs)
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = progressState.progressAsString,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.secondaryText
                )

                Surface(
                    onClick = onSeekBack,
                    shape = CircleShape,
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_fast_rewind_24dp),
                            contentDescription = stringResource(R.string.action_seek_backward),
                            tint = palette.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onSeekForward,
                    shape = CircleShape,
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_fast_forward_24dp),
                            contentDescription = stringResource(R.string.action_seek_forward),
                            tint = palette.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = progressState.totalAsString,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.secondaryText
                )
            }
        }
    }
}

@Composable
private fun CarPlaybackControls(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    palette: DeskPalette,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shuffle Button
        Surface(
            onClick = onToggleShuffle,
            shape = CircleShape,
            color = if (shuffleEnabled) palette.surfaceStrong else palette.surfaceGlass,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(
                        if (shuffleEnabled) R.drawable.ic_shuffle_on_24dp else R.drawable.ic_shuffle_24dp
                    ),
                    contentDescription = null,
                    tint = if (shuffleEnabled) palette.primaryText else palette.mutedText,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Previous Track (Large frosted driving target)
        Surface(
            onClick = onPrevious,
            shape = CircleShape,
            color = palette.surfaceGlass,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.size(60.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(R.drawable.ic_previous_24dp),
                    contentDescription = null,
                    tint = palette.primaryText,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        // Play / Pause Button (Extra large primary center target)
        Surface(
            onClick = onTogglePlayPause,
            shape = CircleShape,
            color = palette.accentBg,
            modifier = Modifier.size(76.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    painter = painterResource(
                        if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
                    ),
                    contentDescription = stringResource(R.string.action_play_pause),
                    tint = palette.accentContent,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        // Next Track (Large frosted driving target)
        Surface(
            onClick = onNext,
            shape = CircleShape,
            color = palette.surfaceGlass,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.size(60.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(R.drawable.ic_next_24dp),
                    contentDescription = null,
                    tint = palette.primaryText,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        // Repeat Button
        val isRepeatActive = repeatMode != Player.REPEAT_MODE_OFF
        val (repeatIcon, repeatTint) = when (repeatMode) {
            Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_one_on_24dp to palette.primaryText
            Player.REPEAT_MODE_ALL -> R.drawable.ic_repeat_on_24dp to palette.primaryText
            else -> R.drawable.ic_repeat_24dp to palette.mutedText
        }

        Surface(
            onClick = onToggleRepeat,
            shape = CircleShape,
            color = if (isRepeatActive) palette.surfaceStrong else palette.surfaceGlass,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(repeatIcon),
                    contentDescription = null,
                    tint = repeatTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun CarQueueSheetContent(
    queue: List<Song>,
    currentSong: Song,
    onSongClick: (Int) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.playing_queue_label),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.ic_close_24dp),
                    contentDescription = stringResource(R.string.close_action),
                    tint = Color.White
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(queue) { index, song ->
                val isCurrent = song.id == currentSong.id

                Surface(
                    onClick = { onSongClick(index) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCurrent) Color.White else Color(0xFF1C1C22),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            MediaImage(
                                model = song,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isCurrent) Color.Black else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = song.displayArtistName(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCurrent) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isCurrent) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                painter = painterResource(R.drawable.ic_play_24dp),
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
