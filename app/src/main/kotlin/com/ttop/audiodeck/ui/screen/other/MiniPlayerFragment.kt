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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.ttop.audiodeck.core.palette.PaletteProcessor
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.playback.MusicVideoPlaybackBridge
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.component.compose.UiEffectSurface
import com.ttop.audiodeck.ui.component.compose.WaveformProgressIndicator
import com.ttop.audiodeck.ui.component.compose.player.HoldableSkipIconButton
import com.ttop.audiodeck.ui.component.compose.rememberMediaPlaceholderPainter
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.queue.QueueFragmentArgs
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE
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
    private var bottomCornerRadiusPxState by mutableFloatStateOf(0f)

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
                AudioDeckTheme {
                    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
                    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
                    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle()
                    val palette by playerViewModel.miniPlayerPaletteFlow.collectAsStateWithLifecycle()
                    val isColorReady by playerViewModel.isMiniPlayerColorReadyFlow.collectAsStateWithLifecycle()

                    LaunchedEffect(queue.size) {
                        checkRounded()
                    }

                    MiniPlayerContent(
                        currentSong = currentSong,
                        hasQueue = queue.isNotEmpty(),
                        progressMs = progress,
                        durationMs = duration,
                        palette = palette,
                        useAlbumColors = useAlbumColorsState,
                        isColorReady = isColorReady,
                        useCircularArtwork = shouldUseCircularMiniPlayerArtwork(
                            screen = nowPlayingScreenState,
                            roundAlbumCover = roundAlbumCoverState
                        ),
                        bottomCornerRadiusPx = bottomCornerRadiusPxState,
                        onBodyClick = {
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
        checkRounded()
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
        checkRounded()
    }

    override fun onDestroyView() {
        readyTimeoutJob?.cancel()
        paletteJob?.cancel()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroyView()
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            BOTTOM_SHEET_CORNER_RADIUS,
            BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE -> checkRounded()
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

    fun checkRounded() {
        val act = activity as? MainActivity ?: return
        bottomCornerRadiusPxState = if (act.resources.isTablet) {
            Preferences.bottomSheetCornerRadius.toFloat()
        } else if (act.isBottomNavVisible) {
            0f
        } else {
            Preferences.bottomSheetCornerRadius.toFloat()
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
private fun MiniPlayerContent(
    currentSong: Song,
    hasQueue: Boolean,
    progressMs: Long,
    durationMs: Long,
    palette: com.ttop.audiodeck.core.model.PaletteColor?,
    useAlbumColors: Boolean,
    isColorReady: Boolean,
    useCircularArtwork: Boolean,
    bottomCornerRadiusPx: Float,
    onBodyClick: () -> Unit,
    onPreviousTap: () -> Unit,
    onPreviousHold: () -> Unit,
    onNextTap: () -> Unit,
    onNextHold: () -> Unit,
    onQueueClick: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current

    val bottomRadius = with(density) { bottomCornerRadiusPx.coerceAtLeast(0f).toDp() }
    val cardShape = RoundedCornerShape(
        topStart = 0.dp,
        topEnd = 0.dp,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )

    val applyFallback = shouldApplyFallbackMiniPlayerColors(
        useAlbumColors = useAlbumColors,
        hasPalette = palette != null,
        isColorReady = isColorReady
    )
    val defaultSurface = context.surfaceColor()
    val defaultPrimary = context.primaryColor()

    val surfaceColorInt = resolveMiniPlayerSurfaceColor(
        palette = palette,
        useAlbumColors = useAlbumColors,
        defaultSurfaceColor = defaultSurface
    )
    val surfaceColor = Color(surfaceColorInt)
    val primaryColor = when {
        useAlbumColors && palette != null -> Color(palette.primaryTextColor)
        applyFallback -> Color(defaultPrimary)
        else -> Color.Transparent
    }

    val safeProgress = progressMs.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
    val songDuration = currentSong.duration.takeIf { it > 0L } ?: durationMs.coerceAtLeast(0L)
    val remainingMs = (songDuration - safeProgress).coerceAtLeast(0L)
    val progressFraction = if (songDuration > 0L) {
        (safeProgress.toFloat() / songDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val placeholder = rememberMediaPlaceholderPainter(DEFAULT_SONG_IMAGE)
    val nestedScrollInterop = rememberNestedScrollInteropConnection()
    val sheetDragScrollState = rememberScrollableState { 0f }

    LaunchedEffect(view) {
        view.requestLayout()
    }

    UiEffectSurface(
        shape = cardShape,
        baseColor = surfaceColor,
        accentColor = if (primaryColor == Color.Transparent) Color(defaultPrimary) else primaryColor,
        defaultBorder = BorderStroke(2.dp, primaryColor),
        cornerRadiusHintDp = bottomRadius.coerceAtLeast(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollInterop)
            .scrollable(
                state = sheetDragScrollState,
                orientation = Orientation.Vertical
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                view.performHapticFeedback()
                onBodyClick()
            }
    ) {
        if (!hasQueue) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.empty_queue),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee()
                )
                Text(
                    text = stringResource(R.string.empty_queue_shuffle),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee()
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val artworkShape = if (useCircularArtwork) CircleShape else RoundedCornerShape(9.dp)
                AsyncImage(
                    model = currentSong.takeIf { it != Song.emptySong },
                    contentDescription = currentSong.title,
                    contentScale = ContentScale.Crop,
                    placeholder = placeholder,
                    error = placeholder,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(4.dp)
                        .aspectRatio(1f)
                        .clip(artworkShape)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentSong.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = safeProgress.durationStr(),
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(35.dp)
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(14.dp)
                        ) {
                            WaveformProgressIndicator(
                                progress = progressFraction,
                                songId = currentSong.id,
                                progressColor = primaryColor,
                                waveColor = primaryColor.copy(alpha = 0.35f),
                                barWidth = 2.5.dp,
                                barGap = 2.dp,
                                barRadius = 1.dp
                            )
                        }

                        Text(
                            text = remainingMs.durationStr(),
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(35.dp)
                        )
                    }

                    Text(
                        text = currentSong.displayArtistName(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee()
                    )
                }

                val buttonIconSize = if (LocalResources.current.isTablet) 28.dp else 24.dp
                val buttonModifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)

                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HoldableSkipIconButton(
                        iconRes = R.drawable.ic_previous_24dp,
                        contentDescription = stringResource(R.string.action_previous),
                        enabled = true,
                        containerColor = primaryColor,
                        contentColor = surfaceColor,
                        onTap = onPreviousTap,
                        onHoldTick = onPreviousHold,
                        buttonSize = null,
                        iconSize = buttonIconSize,
                        modifier = buttonModifier
                    )

                    Surface(
                        shape = CircleShape,
                        color = primaryColor,
                        modifier = buttonModifier
                            .clip(CircleShape)
                            .clickable {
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
                                tint = surfaceColor,
                                modifier = Modifier.size(buttonIconSize)
                            )
                        }
                    }

                    HoldableSkipIconButton(
                        iconRes = R.drawable.ic_next_24dp,
                        contentDescription = stringResource(R.string.action_next),
                        enabled = true,
                        containerColor = primaryColor,
                        contentColor = surfaceColor,
                        onTap = onNextTap,
                        onHoldTick = onNextHold,
                        buttonSize = null,
                        iconSize = buttonIconSize,
                        modifier = buttonModifier
                    )
                }
            }
        }
    }
}
