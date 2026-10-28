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
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.ProgressState
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.component.compose.player.NowPlayingSlider
import com.ttop.audiodeck.ui.component.compose.player.ThumbStyle
import com.ttop.audiodeck.ui.component.compose.player.TrackStyle
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun CarModeScreen(
    playerViewModel: PlayerViewModel,
    keepScreenAwake: Boolean,
    onToggleKeepScreenAwake: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle()
    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
    val shuffleModeEnabled by playerViewModel.shuffleModeFlow.collectAsStateWithLifecycle()
    val repeatMode by playerViewModel.repeatModeFlow.collectAsStateWithLifecycle()

    var showQueueSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val hideSystemBars = remember(context) {
        {
            (context as? Activity)?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = true) {
        if (showQueueSheet) {
            showQueueSheet = false
        }
        hideSystemBars()
    }

    // Digital clock state in 12-hour format
    var currentTimeText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val formatter = DateTimeFormatter.ofPattern("h:mm")
        while (isActive) {
            currentTimeText = LocalTime.now().format(formatter)
            delay(1000.milliseconds)
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF121212) // Android Auto dark aesthetic
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                // Header Bar with Dashboard Branding, Keep Awake Toggle & Exit Button
                CarHeaderBar(
                    keepScreenAwake = keepScreenAwake,
                    onToggleKeepScreenAwake = onToggleKeepScreenAwake,
                    onExit = onExit
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (isLandscape) {
                    // Landscape Layout (Android Auto Widescreen style)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Column: Clock & Album Artwork
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(0.9f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = currentTimeText,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = if (isTablet()) 110.sp else 55.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Card(
                                shape = RoundedCornerShape(20.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(1f)
                            ) {
                                MediaImage(
                                    model = currentSong,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Right Column: Metadata, Controls & Queue Button
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(1.1f),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CarSongMetadata(song = currentSong)

                            CarProgressBar(
                                progress = progress,
                                duration = duration,
                                isPlaying = isPlaying,
                                onSeekTo = { newPos -> playerViewModel.seekTo(newPos) },
                                onSeekBack = { playerViewModel.seekBack() },
                                onSeekForward = { playerViewModel.seekForward() }
                            )

                            CarPlaybackControls(
                                isPlaying = isPlaying,
                                shuffleEnabled = shuffleModeEnabled,
                                repeatMode = repeatMode,
                                onTogglePlayPause = { playerViewModel.togglePlayPause() },
                                onNext = { playerViewModel.seekToNext() },
                                onPrevious = { playerViewModel.seekToPrevious() },
                                onToggleShuffle = { playerViewModel.toggleShuffleMode() },
                                onToggleRepeat = { playerViewModel.cycleRepeatMode() }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            CarQueueButton(
                                queueCount = queue.size,
                                onOpenQueue = { showQueueSheet = true }
                            )
                        }
                    }
                } else {
                    // Portrait Layout
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Prominent 12-hour Clock above album art
                        Text(
                            text = currentTimeText,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Card(
                            shape = RoundedCornerShape(24.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .aspectRatio(1f)
                        ) {
                            MediaImage(
                                model = currentSong,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        CarSongMetadata(song = currentSong)

                        CarProgressBar(
                            progress = progress,
                            duration = duration,
                            isPlaying = isPlaying,
                            onSeekTo = { newPos -> playerViewModel.seekTo(newPos) },
                            onSeekBack = { playerViewModel.seekBack() },
                            onSeekForward = { playerViewModel.seekForward() }
                        )

                        CarPlaybackControls(
                            isPlaying = isPlaying,
                            shuffleEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            onTogglePlayPause = { playerViewModel.togglePlayPause() },
                            onNext = { playerViewModel.seekToNext() },
                            onPrevious = { playerViewModel.seekToPrevious() },
                            onToggleShuffle = { playerViewModel.toggleShuffleMode() },
                            onToggleRepeat = { playerViewModel.cycleRepeatMode() }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        CarQueueButton(
                            queueCount = queue.size,
                            onOpenQueue = { showQueueSheet = true }
                        )
                    }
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
                color = Color.Black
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
    keepScreenAwake: Boolean,
    onToggleKeepScreenAwake: () -> Unit,
    onExit: () -> Unit
) {
    val batteryState = rememberBatteryState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        // Left: Dashboard Branding
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.dashboard_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }

        // Middle: Battery Level Indicator
        Surface(
            shape = CircleShape,
            color = Color.White,
            modifier = Modifier
                .height(40.dp)
                .align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(
                        if (batteryState.isCharging) R.drawable.ic_battery_charging_24dp else R.drawable.ic_battery_24dp
                    ),
                    contentDescription = null,
                    tint = when {
                        batteryState.isCharging -> Color(0xFF66BB6A)
                        batteryState.level <= 20 -> Color(0xFFEF5350)
                        batteryState.level <= 50 -> Color(0xFFFFB74D)
                        else -> Color(0xFF66BB6A)
                    },
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "${batteryState.level}%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = Color.Black
                )
            }
        }

        // Right: Keep Awake & Exit Buttons
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Keep Awake Toggle Button
            IconButton(
                onClick = onToggleKeepScreenAwake,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color.White, CircleShape)
            ) {
                Icon(
                    painter = painterResource(
                        if (keepScreenAwake) R.drawable.ic_visibility_24dp else R.drawable.ic_visibility_off_24dp
                    ),
                    contentDescription = "Keep Screen Awake",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Exit Button
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color.White, CircleShape)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close_24dp),
                    contentDescription = stringResource(R.string.close_action),
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun CarQueueButton(
    queueCount: Int,
    onOpenQueue: () -> Unit
) {
    Surface(
        onClick = onOpenQueue,
        shape = CircleShape,
        color = Color.White,
        modifier = Modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_queue_music_24dp),
                contentDescription = stringResource(R.string.playing_queue_label),
                tint = Color.Black,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "${stringResource(R.string.playing_queue_label)} ($queueCount)",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = Color.Black
            )
        }
    }
}

@Composable
private fun CarSongMetadata(
    song: Song
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = song.title.ifEmpty { stringResource(R.string.unknown_artist) },
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = song.displayArtistName(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CarProgressBar(
    progress: Long,
    duration: Long,
    isPlaying: Boolean,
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
            trackStyle = TrackStyle.Straight,
            thumbStyle = ThumbStyle.Ball,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.Gray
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
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = progressState.progressAsString,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = Color.White
                )

                IconButton(
                    onClick = onSeekBack,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_fast_rewind_24dp),
                        contentDescription = stringResource(R.string.action_seek_backward),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onSeekForward,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_fast_forward_24dp),
                        contentDescription = stringResource(R.string.action_seek_forward),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = progressState.totalAsString,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = Color.White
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
        IconButton(
            onClick = onToggleShuffle,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                painter = painterResource(
                    if (shuffleEnabled) R.drawable.ic_shuffle_on_24dp else R.drawable.ic_shuffle_24dp
                ),
                contentDescription = null,
                tint = if (shuffleEnabled) Color.White else Color.Gray,
                modifier = Modifier.size(24.dp)
            )
        }

        // Previous Track
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_previous_24dp),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        // Play / Pause Button (Extra large primary center button)
        Surface(
            onClick = onTogglePlayPause,
            shape = CircleShape,
            color = Color.White,
            modifier = Modifier.size(68.dp)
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
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // Next Track
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_next_24dp),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        // Repeat Button
        val (repeatIcon, repeatTint) = when (repeatMode) {
            Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_one_on_24dp to Color.White
            Player.REPEAT_MODE_ALL -> R.drawable.ic_repeat_on_24dp to Color.White
            else -> R.drawable.ic_repeat_24dp to Color.Gray
        }

        IconButton(
            onClick = onToggleRepeat,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                painter = painterResource(repeatIcon),
                contentDescription = null,
                tint = repeatTint,
                modifier = Modifier.size(24.dp)
            )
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
                color = Color.Black
            )

            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.ic_close_24dp),
                    contentDescription = stringResource(R.string.close_action),
                    tint = Color.Black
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
                    color = Color.White,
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
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = song.displayArtistName(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Black,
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
