/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.other

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_SONG_IMAGE
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.palette.PaletteProcessor
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.playback.MusicVideoPlaybackBridge
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.component.compose.FLOATING_CHROME_BORDER_ALPHA
import com.ttop.audiodeck.ui.component.compose.FLOATING_CHROME_BORDER_WIDTH
import com.ttop.audiodeck.ui.component.compose.UiEffectSurface
import com.ttop.audiodeck.ui.component.compose.WaveformProgressIndicator
import com.ttop.audiodeck.ui.component.compose.player.HoldableSkipIconButton
import com.ttop.audiodeck.ui.component.compose.rememberMediaPlaceholderPainter
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.queue.QueueFragmentArgs
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.EXPERIENCE_MODE
import com.ttop.audiodeck.util.MINI_PLAYER_ALBUM_COLORS
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN_FOLDABLE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.ROUND_ALBUM_COVER
import com.ttop.audiodeck.util.UNIFIED_NPS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.time.Duration.Companion.milliseconds

open class MiniPlayerFragment : Fragment(),
    SharedPreferences.OnSharedPreferenceChangeListener {

    private val playerViewModel: PlayerViewModel by activityViewModel()
    val libraryViewModel: LibraryViewModel by activityViewModel()

    protected val mainActivity: MainActivity
        get() = requireActivity() as MainActivity

    private var paletteJob: Job? = null
    private var readyTimeoutJob: Job? = null

    private var useAlbumColorsState by mutableStateOf(Preferences.miniPlayerAlbumColors)
    private var nowPlayingScreenState by mutableStateOf(Preferences.nowPlayingScreen)
    private var roundAlbumCoverState by mutableStateOf(Preferences.roundAlbumCover)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                SideBTheme {
                    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
                    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
                    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle()
                    val palette by playerViewModel.miniPlayerPaletteFlow.collectAsStateWithLifecycle()
                    val isColorReady by playerViewModel.isMiniPlayerColorReadyFlow.collectAsStateWithLifecycle()

                    FloatingMiniPlayerContent(
                        currentSong = currentSong,
                        hasQueue = queue.isNotEmpty(),
                        isPlaying = isPlaying,
                        progressMs = progress,
                        durationMs = duration,
                        palette = palette,
                        useAlbumColors = useAlbumColorsState,
                        isColorReady = isColorReady,
                        useCircularArtwork = shouldUseCircularMiniPlayerArtwork(
                            screen = nowPlayingScreenState,
                            roundAlbumCover = roundAlbumCoverState
                        ),
                        onPlayPauseClick = {
                            if (mainActivity.panelState != STATE_COLLAPSED) return@FloatingMiniPlayerContent
                            if (MusicVideoPlaybackBridge.isActive) {
                                MusicVideoPlaybackBridge.dispatchCommand(
                                    MusicVideoPlaybackBridge.Command.TogglePlayPause
                                )
                            } else if (playerViewModel.queue.isEmpty()) {
                                libraryViewModel.allSongs().observe(viewLifecycleOwner) { songs ->
                                    playerViewModel.openAndShuffleQueue(songs)
                                }
                            } else {
                                playerViewModel.togglePlayPause()
                            }
                        },
                        onPreviousTap = {
                            if (mainActivity.panelState == STATE_COLLAPSED) {
                                playerViewModel.seekToPrevious()
                            }
                        },
                        onPreviousHold = {
                            if (mainActivity.panelState == STATE_COLLAPSED) {
                                playerViewModel.seekBack()
                            }
                        },
                        onNextTap = {
                            if (mainActivity.panelState == STATE_COLLAPSED) {
                                playerViewModel.seekToNext()
                            }
                        },
                        onNextHold = {
                            if (mainActivity.panelState == STATE_COLLAPSED) {
                                playerViewModel.seekForward()
                            }
                        },
                        onQueueClick = {
                            goToDestination(
                                activity = requireActivity(),
                                destinationId = R.id.nav_queue,
                                args = QueueFragmentArgs.Builder()
                                    .setFromPlayer(false)
                                    .build()
                                    .toBundle(),
                                hidePlayer = false
                            )
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        useAlbumColorsState = Preferences.miniPlayerAlbumColors
        nowPlayingScreenState = Preferences.nowPlayingScreen
        roundAlbumCoverState = Preferences.roundAlbumCover
        hydrateInitialCachedPalette()

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { currentSong ->
                paletteJob?.cancel()
                readyTimeoutJob?.cancel()

                if (currentSong == Song.emptySong) {
                    if (playerViewModel.queue.isEmpty()) {
                        playerViewModel.setMiniPlayerPalette(-1L, null)
                        playerViewModel.setMiniPlayerColorReady(false)
                    }
                    return@collect
                }

                val cachedPalette = if (playerViewModel.miniPlayerPaletteSongId == currentSong.id) {
                    playerViewModel.miniPlayerPaletteFlow.value
                } else {
                    Preferences.getCachedMiniPlayerPalette(currentSong.id)
                }
                if (cachedPalette != null) {
                    playerViewModel.setMiniPlayerPalette(currentSong.id, cachedPalette)
                    if (!playerViewModel.isMiniPlayerColorReady) {
                        markColorReadyIfNeeded()
                    }
                }

                val awaitingInitialReveal = !playerViewModel.isMiniPlayerColorReady
                if (awaitingInitialReveal && useAlbumColorsState) {
                    readyTimeoutJob = viewLifecycleOwner.lifecycleScope.launch {
                        delay(MINI_PLAYER_COLOR_READY_TIMEOUT_MS.milliseconds)
                        if (isActive && !playerViewModel.isMiniPlayerColorReady) {
                            playerViewModel.setMiniPlayerColorReady(true)
                        }
                    }
                }

                paletteJob = viewLifecycleOwner.lifecycleScope.launch {
                    val fragmentContext = context ?: return@launch
                    val request = ImageRequest.Builder(fragmentContext)
                        .data(currentSong)
                        .allowHardware(false)
                        .size(64)
                        .build()
                    val result = SingletonImageLoader.get(fragmentContext).execute(request)
                    if (!isActive) return@launch

                    val bitmap = (result as? SuccessResult)?.image?.toBitmap()
                    val extracted = if (bitmap != null) {
                        withContext(Dispatchers.Default) {
                            context?.let { ctx -> PaletteProcessor.getPaletteColor(ctx, bitmap) }
                        }
                    } else {
                        null
                    }
                    if (!isActive) return@launch

                    readyTimeoutJob?.cancel()
                    Preferences.saveCachedMiniPlayerPalette(currentSong.id, extracted)
                    playerViewModel.setMiniPlayerPalette(currentSong.id, extracted)
                    markColorReadyIfNeeded()
                }
            }
        }

        Preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onResume() {
        super.onResume()
        useAlbumColorsState = Preferences.miniPlayerAlbumColors
        nowPlayingScreenState = Preferences.nowPlayingScreen
        roundAlbumCoverState = Preferences.roundAlbumCover
    }

    override fun onDestroyView() {
        readyTimeoutJob?.cancel()
        paletteJob?.cancel()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroyView()
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            MINI_PLAYER_ALBUM_COLORS -> {
                useAlbumColorsState = Preferences.miniPlayerAlbumColors
            }
            EXPERIENCE_MODE -> {
                useAlbumColorsState = Preferences.miniPlayerAlbumColors
                nowPlayingScreenState = Preferences.nowPlayingScreen
            }
            NOW_PLAYING_SCREEN,
            NOW_PLAYING_SCREEN_FOLDABLE,
            UNIFIED_NPS -> {
                nowPlayingScreenState = Preferences.nowPlayingScreen
            }
            ROUND_ALBUM_COVER -> {
                roundAlbumCoverState = Preferences.roundAlbumCover
            }
        }
    }

    private fun hydrateInitialCachedPalette() {
        if (!useAlbumColorsState) return
        val currentSong = playerViewModel.currentSong
        if (playerViewModel.miniPlayerPaletteFlow.value == null && currentSong != Song.emptySong) {
            Preferences.getCachedMiniPlayerPalette(currentSong.id)?.let { cached ->
                playerViewModel.setMiniPlayerPalette(currentSong.id, cached)
            }
        }
    }

    private fun markColorReadyIfNeeded() {
        if (playerViewModel.isMiniPlayerColorReady) return
        view?.post {
            if (isAdded && !playerViewModel.isMiniPlayerColorReady) {
                playerViewModel.setMiniPlayerColorReady(true)
            }
        }
    }

    companion object {
        private const val MINI_PLAYER_COLOR_READY_TIMEOUT_MS = 600L
    }
}

@Composable
internal fun FloatingMiniPlayerContent(
    currentSong: Song,
    hasQueue: Boolean,
    isPlaying: Boolean,
    progressMs: Long,
    durationMs: Long,
    palette: PaletteColor?,
    useAlbumColors: Boolean,
    isColorReady: Boolean,
    useCircularArtwork: Boolean,
    onPlayPauseClick: () -> Unit,
    onPreviousTap: () -> Unit,
    onPreviousHold: () -> Unit,
    onNextTap: () -> Unit,
    onNextHold: () -> Unit,
    onQueueClick: () -> Unit
) {
    val resources = LocalResources.current
    val view = LocalView.current

    val isTablet = resources.isTablet
    val cardShape = RoundedCornerShape(16.dp)

    val applyFallback = shouldApplyFallbackMiniPlayerColors(
        useAlbumColors = useAlbumColors,
        hasPalette = palette != null,
        isColorReady = isColorReady
    )
    val defaultSurface = MaterialTheme.colorScheme.surface.toArgb()
    val defaultPrimary = MaterialTheme.colorScheme.primary.toArgb()

    val rawSurfaceInt = resolveMiniPlayerSurfaceColor(
        palette = palette,
        useAlbumColors = useAlbumColors,
        defaultSurfaceColor = defaultSurface
    )
    val rawPrimaryColor = when {
        useAlbumColors && palette != null -> Color(palette.primaryTextColor)
        applyFallback -> Color(defaultPrimary)
        else -> Color.Transparent
    }
    val rawSurfaceColor = if (!useAlbumColors) {
        lerp(Color(rawSurfaceInt), Color(defaultPrimary), 0.11f)
    } else {
        Color(rawSurfaceInt)
    }

    val surfaceColor by animateColorAsState(
        targetValue = rawSurfaceColor,
        animationSpec = tween(260),
        label = "floatingMiniSurface"
    )
    val primaryColor by animateColorAsState(
        targetValue = rawPrimaryColor,
        animationSpec = tween(260),
        label = "floatingMiniPrimary"
    )

    val safeProgress = progressMs.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
    val songDuration = currentSong.duration.takeIf { it > 0L } ?: durationMs.coerceAtLeast(0L)
    val rawFraction = if (songDuration > 0L) {
        (safeProgress.toFloat() / songDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val progressFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = 150),
        label = "floatingMiniProgress"
    )

    val placeholder = rememberMediaPlaceholderPainter(DEFAULT_SONG_IMAGE)
    val nestedScrollInterop = rememberNestedScrollInteropConnection()
    val sheetDragScrollState = rememberScrollableState { 0f }
    val playPauseDesc = stringResource(
        if (isPlaying) R.string.action_pause else R.string.action_play
    )

    LaunchedEffect(view) {
        view.requestLayout()
    }

    val borderColor = if (primaryColor == Color.Transparent) {
        Color.Transparent
    } else {
        primaryColor.copy(alpha = if (useAlbumColors) 0.48f else FLOATING_CHROME_BORDER_ALPHA)
    }

    UiEffectSurface(
        shape = cardShape,
        baseColor = surfaceColor,
        accentColor = if (primaryColor == Color.Transparent) Color(defaultPrimary) else primaryColor,
        defaultBorder = BorderStroke(
            width = FLOATING_CHROME_BORDER_WIDTH,
            color = borderColor
        ),
        cornerRadiusHintDp = 16.dp,
        isFloatingChrome = true,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollInterop)
            .scrollable(
                state = sheetDragScrollState,
                orientation = Orientation.Vertical
            )
            .semantics { contentDescription = playPauseDesc }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button
            ) {
                view.performHapticFeedback()
                onPlayPauseClick()
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!hasQueue) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.empty_queue),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 1_500,
                            initialDelayMillis = 1_000,
                            spacing = MarqueeSpacing(24.dp),
                            velocity = 30.dp
                        )
                    )
                    Text(
                        text = stringResource(R.string.empty_queue_shuffle),
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryColor.copy(alpha = 0.72f),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 1_500,
                            initialDelayMillis = 1_000,
                            spacing = MarqueeSpacing(24.dp),
                            velocity = 30.dp
                        )
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isTablet) 12.dp else 8.dp,
                            vertical = if (isTablet) 8.dp else 6.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val artworkSize = if (isTablet) 72.dp else 60.dp
                    val artworkShape = if (useCircularArtwork) {
                        CircleShape
                    } else {
                        RoundedCornerShape(if (isTablet) 12.dp else 10.dp)
                    }

                    AsyncImage(
                        model = currentSong.takeIf { it != Song.emptySong },
                        contentDescription = currentSong.title,
                        contentScale = ContentScale.Crop,
                        placeholder = placeholder,
                        error = placeholder,
                        modifier = Modifier
                            .size(artworkSize)
                            .clip(artworkShape)
                            .border(1.dp, primaryColor.copy(alpha = 0.16f), artworkShape)
                    )

                    Spacer(Modifier.width(if (isTablet) 12.dp else 8.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (isTablet) 10.dp else 6.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        key(currentSong.id) {
                            Text(
                                text = currentSong.title,
                                style = if (isTablet) {
                                    MaterialTheme.typography.titleMedium
                                } else {
                                    MaterialTheme.typography.titleSmall.copy(lineHeight = 18.sp)
                                },
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 1_500,
                                        initialDelayMillis = 1_000,
                                        spacing = MarqueeSpacing(24.dp),
                                        velocity = 30.dp
                                    )
                            )
                            Text(
                                text = currentSong.displayArtistName(),
                                style = if (isTablet) {
                                    MaterialTheme.typography.bodyMedium
                                } else {
                                    MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp)
                                },
                                color = primaryColor.copy(alpha = 0.74f),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 1_500,
                                        initialDelayMillis = 1_000,
                                        spacing = MarqueeSpacing(24.dp),
                                        velocity = 30.dp
                                    )
                            )
                        }

                        Spacer(Modifier.height(if (isTablet) 6.dp else 4.dp))

                        WaveformProgressIndicator(
                            progress = progressFraction,
                            songId = currentSong.id,
                            progressColor = primaryColor,
                            waveColor = primaryColor.copy(alpha = 0.30f),
                            barWidth = 2.dp,
                            barGap = 2.dp,
                            barRadius = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isTablet) 18.dp else 14.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                waitForUpOrCancellation()?.consume()
                            }
                        }
                    ) {
                        HoldableSkipIconButton(
                            iconRes = R.drawable.ic_previous_24dp,
                            contentDescription = stringResource(R.string.action_previous),
                            enabled = true,
                            containerColor = primaryColor.copy(alpha = 0.12f),
                            contentColor = primaryColor,
                            onTap = onPreviousTap,
                            onHoldTick = onPreviousHold,
                            buttonSize = if (isTablet) 50.dp else 46.dp,
                            iconSize = if (isTablet) 28.dp else 26.dp
                        )

                        Surface(
                            shape = CircleShape,
                            color = primaryColor.copy(alpha = 0.12f),
                            modifier = Modifier
                                .size(if (isTablet) 50.dp else 46.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    view.performHapticFeedback()
                                    onQueueClick()
                                }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_queue_music_24dp),
                                    contentDescription = stringResource(R.string.playing_queue_label),
                                    tint = primaryColor,
                                    modifier = Modifier.size(if (isTablet) 26.dp else 24.dp)
                                )
                            }
                        }

                        HoldableSkipIconButton(
                            iconRes = R.drawable.ic_next_24dp,
                            contentDescription = stringResource(R.string.action_next),
                            enabled = true,
                            containerColor = primaryColor.copy(alpha = 0.12f),
                            contentColor = primaryColor,
                            onTap = onNextTap,
                            onHoldTick = onNextHold,
                            buttonSize = if (isTablet) 50.dp else 46.dp,
                            iconSize = if (isTablet) 28.dp else 26.dp
                        )
                    }
                }
            }
        }
    }
}
