package com.ttop.audiodeck.ui.screen.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.ProgressState
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.component.compose.player.NowPlayingSlider
import com.ttop.audiodeck.ui.component.compose.player.ThumbStyle
import com.ttop.audiodeck.ui.component.compose.player.TrackStyle
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor

@Composable
internal fun CarModeContent(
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

    val sliderState = rememberSliderState(progressState.fraction)

    LaunchedEffect(progressState, sliderState.isDragging) {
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
internal fun CarQueueSheetContent(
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
            itemsIndexed(
                items = queue,
                key = { index, song -> "${index}_${song.id}" },
                contentType = { _, _ -> "queue_song" }
            ) { index, song ->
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

                        Column(modifier = Modifier.weight(1f)) {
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
