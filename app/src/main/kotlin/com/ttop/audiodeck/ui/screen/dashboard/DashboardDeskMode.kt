package com.ttop.audiodeck.ui.screen.dashboard

import android.content.res.Configuration
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.window.layout.FoldingFeature
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor
import com.ttop.audiodeck.ui.screen.lyrics.LyricsUiState
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun DeskModeContent(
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
    lyricsPinchToZoom: Boolean = false,
    onLyricsFontSizeChange: (isSynced: Boolean, sizeSp: Int) -> Unit = { _, _ -> },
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
                            lyricsPinchToZoom = lyricsPinchToZoom,
                            onLyricsFontSizeChange = onLyricsFontSizeChange,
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
                            lyricsPinchToZoom = lyricsPinchToZoom,
                            onLyricsFontSizeChange = onLyricsFontSizeChange,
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
                            lyricsPinchToZoom = lyricsPinchToZoom,
                            onLyricsFontSizeChange = onLyricsFontSizeChange,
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
    lyricsPinchToZoom: Boolean,
    onLyricsFontSizeChange: (isSynced: Boolean, sizeSp: Int) -> Unit,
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
                                pinchToZoomEnabled = lyricsPinchToZoom,
                                onLyricsFontSizeChange = onLyricsFontSizeChange,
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
                                pinchToZoomEnabled = lyricsPinchToZoom,
                                onLyricsFontSizeChange = onLyricsFontSizeChange,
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
    lyricsPinchToZoom: Boolean,
    onLyricsFontSizeChange: (isSynced: Boolean, sizeSp: Int) -> Unit,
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
                                pinchToZoomEnabled = lyricsPinchToZoom,
                                onLyricsFontSizeChange = onLyricsFontSizeChange,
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
    lyricsPinchToZoom: Boolean,
    onLyricsFontSizeChange: (isSynced: Boolean, sizeSp: Int) -> Unit,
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
                            pinchToZoomEnabled = lyricsPinchToZoom,
                            onLyricsFontSizeChange = onLyricsFontSizeChange,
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
                            pinchToZoomEnabled = lyricsPinchToZoom,
                            onLyricsFontSizeChange = onLyricsFontSizeChange,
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
