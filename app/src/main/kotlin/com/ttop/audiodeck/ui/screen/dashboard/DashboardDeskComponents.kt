package com.ttop.audiodeck.ui.screen.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.core.model.lyrics.LyricsViewState
import com.ttop.audiodeck.core.model.player.ProgressState
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.compose.AnimatedEqBars
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.component.compose.decoration.FadingEdges
import com.ttop.audiodeck.ui.component.compose.decoration.fadingEdges
import com.ttop.audiodeck.ui.component.compose.lyrics.LyricsPinchSizeIndicator
import com.ttop.audiodeck.ui.component.compose.lyrics.LyricsView
import com.ttop.audiodeck.ui.component.compose.lyrics.rememberLyricsPinchZoom
import com.ttop.audiodeck.ui.component.compose.player.NowPlayingSlider
import com.ttop.audiodeck.ui.component.compose.player.ThumbStyle
import com.ttop.audiodeck.ui.component.compose.player.TrackStyle
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor
import com.ttop.audiodeck.ui.screen.lyrics.LyricsUiState
import com.ttop.audiodeck.ui.screen.lyrics.rememberSmoothPlaybackPosition
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import kotlinx.coroutines.isActive
import java.util.Locale

@Composable
internal fun DeskClockDisplay(
    clockState: DeskClockState,
    palette: DeskPalette,
    timeFontSize: TextUnit,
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
internal fun DeskArtworkCard(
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
internal fun DeskSongMetadata(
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
internal fun DeskLyricsPanel(
    playerViewModel: PlayerViewModel,
    uiState: LyricsUiState,
    settings: LyricsViewSettings,
    isPlaying: Boolean,
    palette: DeskPalette,
    onSeekTo: (Long) -> Unit,
    pinchToZoomEnabled: Boolean = false,
    onLyricsFontSizeChange: (isSynced: Boolean, sizeSp: Int) -> Unit = { _, _ -> },
    isOverlay: Boolean = false,
    nightDim: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isSyncedLyrics = uiState is LyricsUiState.Synced
    val canPinchLyrics = isSyncedLyrics || uiState is LyricsUiState.Plain
    val pinchZoom = rememberLyricsPinchZoom(
        enabled = pinchToZoomEnabled,
        isSynced = isSyncedLyrics,
        canPinch = canPinchLyrics,
        settings = settings,
        onCommitFontSize = onLyricsFontSizeChange
    )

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
            modifier = Modifier
                .fillMaxSize()
                .then(pinchZoom.modifier),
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
                            style = pinchZoom.effectiveSettings.unsyncedStyle,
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
                        settings = pinchZoom.effectiveSettings,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 28.dp),
                        fadingEdges = FadingEdges(top = 36.dp, bottom = 36.dp),
                        contentColor = palette.primaryText,
                        onSeekTo = onSeekTo,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            LyricsPinchSizeIndicator(
                visible = pinchZoom.showIndicator,
                sizeSp = pinchZoom.indicatorSizeSp,
                containerColor = palette.accentBg,
                contentColor = palette.accentContent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )
        }
    }
}

@Composable
internal fun DeskProgressBar(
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

    val sliderState = rememberSliderState(progressState.fraction)

    LaunchedEffect(progressState, sliderState.isDragging) {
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
internal fun DeskPlaybackControls(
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
internal fun DeskUpNextBar(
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
internal fun DeskHeaderBar(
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
internal fun DeskHeaderIconButton(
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
