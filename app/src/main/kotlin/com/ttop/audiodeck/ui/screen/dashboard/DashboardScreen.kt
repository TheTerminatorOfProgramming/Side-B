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
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.DeviceInfo
import androidx.media3.common.util.UnstableApi
import androidx.mediarouter.app.MediaRouteChooserDialog
import androidx.mediarouter.app.MediaRouteControllerDialog
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.ttop.audiodeck.R
import com.ttop.audiodeck.playback.SleepTimer
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.oem.SystemMediaControlResolver
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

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
    val lyricsUiState by lyricsViewModel.lyricsUiState.collectAsStateWithLifecycle()
    val lyricsViewSettings by lyricsViewModel.playerLyricsViewSettings.collectAsStateWithLifecycle()
    val lyricsOverAlbumArt by lyricsViewModel.lyricsOverAlbumArt.collectAsStateWithLifecycle()
    val lyricsPinchToZoom by lyricsViewModel.lyricsPinchToZoom.collectAsStateWithLifecycle()
    val isCasting = deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE

    var showQueueSheet by rememberSaveable { mutableStateOf(false) }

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
                            lyricsPinchToZoom = lyricsPinchToZoom,
                            onLyricsFontSizeChange = { isSynced, sizeSp ->
                                lyricsViewModel.setLyricsFontSize(isSynced, sizeSp)
                            },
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
                            playerViewModel.playSongAt(
                                newPosition = index,
                                autoPlayWhenPaused = Preferences.playOnQueueSelection
                            )
                            showQueueSheet = false
                        },
                        onClose = { showQueueSheet = false }
                    )
                }
            }
        }
    }
}

@Immutable
internal data class DeskPalette(
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val surfaceGlass: Color,
    val surfaceStrong: Color,
    val surfaceBorder: Color,
    val accentBg: Color,
    val accentContent: Color
)

internal fun deskPalette(nightDim: Boolean): DeskPalette {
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

@Immutable
internal data class DeskClockState(
    val timeText: String,
    val amPmText: String,
    val dateText: String
)

@Composable
internal fun rememberDeskClockState(): DeskClockState {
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
internal fun DashboardModeToggle(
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
internal fun openDashboardAudioOutput(context: Context, isCasting: Boolean) {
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

@Immutable
data class BatteryState(
    val level: Int,
    val isCharging: Boolean
)

@Composable
internal fun rememberBatteryState(): BatteryState {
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
