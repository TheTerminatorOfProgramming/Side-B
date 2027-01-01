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

package com.ttop.audiodeck.ui.component.preferences.dialog

import android.app.Dialog
import android.os.Bundle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTransition
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.playback.WaveformExtractor
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.math.roundToInt

class NowPlayingScreenPreferenceDialog : BottomSheetDialogFragment() {

    private val playerViewModel: PlayerViewModel by activityViewModel()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnDetachedFromWindow
            )
            setContent {
                val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
                    initialValue = PlayerColorScheme.themeColorScheme(LocalContext.current)
                )
                SideBTheme {
                    BottomSheetDialogSurface(
                        playerColorScheme = playerColorScheme,
                        isFromPlayer = true
                    ) {
                        NowPlayingScreenPreferenceContent(
                            playerViewModel = playerViewModel,
                            onDismiss = { dismiss() }
                        )
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext()).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }
}

@Composable
private fun NowPlayingScreenPreferenceContent(
    playerViewModel: PlayerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val screens = remember(resources) {
        NowPlayingScreen.entries.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { resources.getString(it.titleRes) }
        )
    }
    val initialPage = screens.indexOf(Preferences.nowPlayingScreen).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { screens.size }
    )

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(context)
    )
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val nextSong by playerViewModel.nextSongFlow.collectAsStateWithLifecycle()
    val extraInfo by playerViewModel.extraInfoFlow.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
    val miniPlayerPalette by playerViewModel.miniPlayerPaletteFlow.collectAsStateWithLifecycle()
    val waveformState by playerViewModel.waveformStateFlow.collectAsStateWithLifecycle()
    val progressMs by playerViewModel.progressFlow.collectAsStateWithLifecycle()
    val durationMs by playerViewModel.durationFlow.collectAsStateWithLifecycle()

    val waveformPreview = remember(currentSong.id, waveformState, progressMs, durationMs) {
        val hasLiveTrack = currentSong != Song.emptySong && durationMs > 0L
        val safeProgress = if (hasLiveTrack) progressMs.coerceIn(0L, durationMs) else 0L
        val progressFraction = if (hasLiveTrack) {
            (safeProgress.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0.38f
        }
        val elapsedLabel = if (hasLiveTrack) formatPreviewTime(safeProgress) else "1:18"
        val durationLabel = if (hasLiveTrack) formatPreviewTime(durationMs) else "3:42"
        val readyAmps = (waveformState as? PlayerViewModel.WaveformState.Ready)
            ?.takeIf { it.songId == currentSong.id }
            ?.amplitudes
        val bars = if (readyAmps != null && readyAmps.isNotEmpty()) {
            WaveformExtractor.resamplePeaks(readyAmps, 14)
                .map { it.coerceIn(0.18f, 1f) }
        } else {
            DEFAULT_MINI_WAVEFORM_BARS
        }
        MiniWaveformPreviewData(
            bars = bars,
            progressFraction = progressFraction,
            elapsedLabel = elapsedLabel,
            durationLabel = durationLabel
        )
    }

    val customSchemesMap = remember { mutableStateMapOf<NowPlayingScreen, PlayerColorSchemeMode>() }
    val customTransitionsMap = remember { mutableStateMapOf<NowPlayingScreen, PlayerTransition>() }
    var transitionPreviewTick by remember { mutableIntStateOf(0) }
    var roundAlbumCover by remember { mutableStateOf(Preferences.roundAlbumCover) }

    var lastHapticPage by remember { mutableIntStateOf(initialPage) }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != lastHapticPage) {
            lastHapticPage = pagerState.currentPage
            view.performHapticFeedback()
        }
    }

    val currentScreen = screens[pagerState.currentPage]

    val supportedSchemes = currentScreen.supportedColorSchemes
    val supportedTransitions = currentScreen.supportedTransitions

    val selectedSchemeMode = customSchemesMap.getOrPut(currentScreen) {
        Preferences.getNowPlayingColorSchemeMode(currentScreen)
    }
    val selectedTransition = customTransitionsMap.getOrPut(currentScreen) {
        Preferences.getNowPlayingTransition(currentScreen)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(currentScreen.titleRes),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = playerColorScheme.primary
            )
            if (currentScreen.supportsCustomCornerRadius) {
                Surface(
                    shape = CircleShape,
                    color = playerColorScheme.primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, playerColorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(CircleShape)
                        .clickable {
                            view.performHapticFeedback()
                            roundAlbumCover = !roundAlbumCover
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(if (roundAlbumCover) CircleShape else RoundedCornerShape(3.dp))
                                .background(playerColorScheme.primary)
                        )
                        Text(
                            text = if (roundAlbumCover) "Round" else "Rounded",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = playerColorScheme.primary
                        )
                    }
                }
            }
        }

        val isTabletDevice = resources.isTablet
        val isLandscapeDevice = resources.isLandscape
        val previewFormFactor = when {
            isTabletDevice -> PreviewFormFactor.Tablet
            isLandscapeDevice -> PreviewFormFactor.LandscapePhone
            else -> PreviewFormFactor.PortraitPhone
        }
        val pagerHeight = when (previewFormFactor) {
            PreviewFormFactor.PortraitPhone -> 330.dp
            PreviewFormFactor.LandscapePhone -> 190.dp
            PreviewFormFactor.Tablet -> 250.dp
        }
        val previewAspectRatio = when (previewFormFactor) {
            PreviewFormFactor.PortraitPhone -> 0.50f
            PreviewFormFactor.LandscapePhone -> 1.72f
            PreviewFormFactor.Tablet -> 1.38f
        }

        val showExtraInfo = remember {
            Preferences.displayExtraInfo && Preferences.nowPlayingExtraInfoList.any { it.isEnabled }
        }
        val showTriviaButton = remember { Preferences.showTriviaButton }
        val sideQueuePosition = remember { Preferences.sideQueuePosition }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(pagerHeight),
            contentPadding = PaddingValues(horizontal = 48.dp),
            pageSpacing = 14.dp
        ) { page ->
            val screen = screens[page]
            val pageSchemeMode = customSchemesMap[screen]
                ?: Preferences.getNowPlayingColorSchemeMode(screen)
            val pageTransition = customTransitionsMap[screen]
                ?: Preferences.getNowPlayingTransition(screen)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                NowPlayingStyleLivePreview(
                    screen = screen,
                    schemeMode = pageSchemeMode,
                    selectedTransition = pageTransition,
                    transitionPreviewTick = if (page == pagerState.currentPage) transitionPreviewTick else 0,
                    roundAlbumCover = roundAlbumCover,
                    showExtraInfo = showExtraInfo,
                    showTriviaButton = showTriviaButton,
                    sideQueuePosition = sideQueuePosition,
                    waveformPreview = waveformPreview,
                    formFactor = previewFormFactor,
                    currentSong = currentSong,
                    nextSong = nextSong,
                    extraInfo = extraInfo,
                    isPlaying = isPlaying,
                    paletteColor = miniPlayerPalette,
                    playerColorScheme = playerColorScheme,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(previewAspectRatio)
                )
            }
        }

        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(screens.size) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 10.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) playerColorScheme.primary
                            else playerColorScheme.primary.copy(alpha = 0.3f)
                        )
                )
            }
        }

        PreferenceScrollableSelector(
            items = supportedTransitions,
            selectedItem = selectedTransition,
            onItemSelected = { transition ->
                view.performHapticFeedback()
                customTransitionsMap[currentScreen] = transition
                transitionPreviewTick++
            },
            getItemTitle = { stringResource(it.nameRes) },
            playerColorScheme = playerColorScheme,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        PreferenceScrollableSelector(
            items = supportedSchemes,
            selectedItem = selectedSchemeMode,
            onItemSelected = { scheme ->
                view.performHapticFeedback()
                customSchemesMap[currentScreen] = scheme
            },
            getItemTitle = { stringResource(it.titleRes) },
            getItemDescription = { stringResource(it.descriptionRes) },
            playerColorScheme = playerColorScheme,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDismiss,
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary.copy(0.5f),
                    disabledContentColor = playerColorScheme.surface.copy(0.5f),
                )
            ) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = playerColorScheme.surface
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val selectedScreen = screens[pagerState.currentPage]
                    customSchemesMap.forEach { (screen, scheme) ->
                        Preferences.setNowPlayingColorSchemeMode(screen, scheme)
                    }
                    customTransitionsMap.forEach { (screen, transition) ->
                        Preferences.setNowPlayingTransition(screen, transition)
                    }
                    Preferences.roundAlbumCover = roundAlbumCover
                    Preferences.nowPlayingScreen = selectedScreen
                    Preferences.showLyricsOnCover = Preferences.alwaysShowLyrics

                    onDismiss()
                },
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary.copy(0.5f),
                    disabledContentColor = playerColorScheme.surface.copy(0.5f),
                )
            ) {
                Text(
                    text = stringResource(android.R.string.ok),
                    fontWeight = FontWeight.Bold,
                    color = playerColorScheme.surface
                )
            }
        }
    }
}

private enum class PreviewFormFactor {
    PortraitPhone,
    LandscapePhone,
    Tablet
}

private data class MiniWaveformPreviewData(
    val bars: List<Float>,
    val progressFraction: Float,
    val elapsedLabel: String,
    val durationLabel: String
)

private val DEFAULT_MINI_WAVEFORM_BARS = listOf(
    0.35f, 0.72f, 0.50f, 0.92f, 0.65f, 0.45f, 0.85f,
    0.60f, 0.40f, 0.78f, 0.52f, 0.35f, 0.68f, 0.44f
)

private fun formatPreviewTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

/**
 * Miniature real-time preview of each [NowPlayingScreen] style rendered with the
 * currently playing song's artwork, metadata, next track, and live-selected [PlayerColorSchemeMode],
 * faithfully matching Side-B's portrait, landscape, and tablet player layouts.
 */
@Composable
private fun NowPlayingStyleLivePreview(
    screen: NowPlayingScreen,
    schemeMode: PlayerColorSchemeMode,
    selectedTransition: PlayerTransition,
    transitionPreviewTick: Int,
    roundAlbumCover: Boolean,
    showExtraInfo: Boolean,
    showTriviaButton: Boolean,
    sideQueuePosition: SideQueuePosition,
    waveformPreview: MiniWaveformPreviewData,
    formFactor: PreviewFormFactor,
    currentSong: Song,
    nextSong: Song,
    extraInfo: String?,
    isPlaying: Boolean,
    paletteColor: PaletteColor?,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appThemeScheme = remember(context, paletteColor) {
        PlayerColorScheme.themeColorScheme(context, paletteColor)
    }
    val effectiveScheme = remember(schemeMode, paletteColor, playerColorScheme, appThemeScheme) {
        when {
            schemeMode == PlayerColorSchemeMode.AppTheme -> appThemeScheme
            paletteColor != null ->
                PlayerColorScheme.autoColorScheme(context, paletteColor, schemeMode)
            else -> playerColorScheme
        }
    }

    val surfaceColor = effectiveScheme.surface
    val primaryColor = effectiveScheme.primary
    val isGradient = schemeMode == PlayerColorSchemeMode.VibrantGradient
    val isTablet = formFactor == PreviewFormFactor.Tablet
    val hideQueueButton = isTablet

    val songTitle = currentSong.title.takeIf { currentSong != Song.emptySong && it.isNotBlank() }
        ?: "Midnight Echoes"
    val songArtist = currentSong.artistName.takeIf { currentSong != Song.emptySong && it.isNotBlank() }
        ?: "Side-B"
    val nextTrackLabel = nextSong.title.takeIf { nextSong != Song.emptySong && it.isNotBlank() }
        ?.let { "Next: $it" }
        ?: "Next: Up Next"
    val infoLabel = extraInfo?.takeIf { it.isNotBlank() } ?: "FLAC • 44.1 kHz"
    val artworkModel: Any? = currentSong.takeIf { it != Song.emptySong }
    val nextArtworkModel: Any? = nextSong.takeIf { it != Song.emptySong }
    val coverShape: Shape = if (roundAlbumCover) CircleShape else RoundedCornerShape(8.dp)
    val playIconRes = if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
    val isCompactVertical = formFactor == PreviewFormFactor.LandscapePhone

    val lowerContentColor = if (isGradient) surfaceColor else primaryColor
    val lowerOnContentColor = if (isGradient) primaryColor else surfaceColor

    // When AppTheme shares the exact surface color with the dialog (no lighten), strengthen
    // the preview frame border so the card silhouette remains crisp on Light, Dark/Black, and MD3.
    val sharesDialogSurface = !isGradient && surfaceColor == playerColorScheme.surface
    val frameBorderColor = primaryColor.copy(alpha = if (sharesDialogSurface) 0.55f else 0.35f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = surfaceColor,
        border = BorderStroke(1.5.dp, frameBorderColor),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        when (screen) {
            NowPlayingScreen.Card -> {
                // Full-bleed edge-to-edge album art with floating rounded card anchored at bottom.
                // On tablets, full-bleed artwork extends behind the frosted side queue overlay.
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val queueInsets = if (isTablet) {
                        computeMiniOverlayQueueInsets(maxWidth, maxHeight, sideQueuePosition)
                    } else {
                        PaddingValues(0.dp)
                    }

                    MiniTransitionArtwork(
                        currentModel = artworkModel,
                        nextModel = nextArtworkModel,
                        transition = selectedTransition,
                        triggerTick = transitionPreviewTick,
                        accentColor = primaryColor,
                        surfaceColor = surfaceColor,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isTablet) {
                        MiniOverlaySideQueueHost(
                            position = sideQueuePosition,
                            surfaceColor = surfaceColor,
                            contentColor = primaryColor,
                            songTitle = songTitle,
                            nextTrackLabel = nextTrackLabel,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(queueInsets)
                    ) {
                        if (showTriviaButton) {
                            MiniTopTriviaButton(
                                containerColor = surfaceColor.copy(alpha = 0.88f),
                                iconTint = primaryColor,
                                border = BorderStroke(0.7.dp, primaryColor.copy(alpha = 0.35f)),
                                compact = isCompactVertical || isTablet,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 5.dp, end = 6.dp)
                            )
                        }

                        val cardMargin = if (isTablet) 7.dp else 6.dp
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = surfaceColor,
                            border = BorderStroke(1.2.dp, primaryColor),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(cardMargin)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = if (isCompactVertical) 8.dp else 6.dp,
                                        vertical = if (isCompactVertical || isTablet) 5.dp else 7.dp
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (isCompactVertical || isTablet) 3.dp else 5.dp)
                            ) {
                                MiniTitleWithSideActions(
                                    title = songTitle,
                                    artist = songArtist,
                                    contentColor = primaryColor,
                                    compact = isCompactVertical || isTablet
                                )
                                MiniWaveformWithTimes(
                                    waveformPreview = waveformPreview,
                                    accent = primaryColor,
                                    textColor = primaryColor,
                                    compact = isCompactVertical || isTablet
                                )
                                MiniFiveButtonTransportRow(
                                    buttonBg = primaryColor,
                                    buttonFg = surfaceColor,
                                    playIconRes = playIconRes,
                                    compact = isCompactVertical || isTablet
                                )
                                if (showExtraInfo) {
                                    MiniExtraInfoText(
                                        text = infoLabel,
                                        color = primaryColor
                                    )
                                }
                                if (!hideQueueButton) {
                                    MiniNextSongPill(
                                        text = nextTrackLabel,
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor,
                                        compact = isCompactVertical
                                    )
                                }
                            }
                        }
                    }
                }
            }

            NowPlayingScreen.Classic -> {
                val topWeight = if (isCompactVertical) 0.1f else 0.4f
                val classicBgModifier = if (isGradient) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0f to surfaceColor,
                            topWeight to surfaceColor,
                            1f to primaryColor
                        )
                    )
                } else {
                    Modifier.background(surfaceColor)
                }
                val classicButtonBg = if (isGradient) surfaceColor else primaryColor
                val classicButtonFg = if (isGradient) primaryColor else surfaceColor
                val classicHeadingColor = if (isGradient && isTablet) surfaceColor else primaryColor

                MiniDockedSideQueueContainer(
                    showSideQueue = isTablet,
                    position = sideQueuePosition,
                    surfaceColor = surfaceColor,
                    contentColor = primaryColor,
                    songTitle = songTitle,
                    nextTrackLabel = nextTrackLabel
                ) {
                    if (isCompactVertical) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(classicBgModifier)
                        ) {
                            if (showTriviaButton) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 3.dp, end = 6.dp)
                                ) {
                                    MiniTopTriviaButton(
                                        containerColor = primaryColor,
                                        iconTint = surfaceColor,
                                        border = null,
                                        compact = true,
                                        modifier = Modifier.align(Alignment.CenterEnd)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(start = 8.dp, end = 8.dp, top = if (showTriviaButton) 2.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniTransitionArtwork(
                                    currentModel = artworkModel,
                                    nextModel = nextArtworkModel,
                                    transition = selectedTransition,
                                    triggerTick = transitionPreviewTick,
                                    accentColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    shape = coverShape,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .aspectRatio(1f)
                                )
                                MiniClassicControlsColumn(
                                    songTitle = songTitle,
                                    songArtist = songArtist,
                                    infoLabel = infoLabel,
                                    showExtraInfo = showExtraInfo,
                                    playIconRes = playIconRes,
                                    waveformPreview = waveformPreview,
                                    waveformAccentColor = primaryColor,
                                    headingColor = classicHeadingColor,
                                    buttonBg = classicButtonBg,
                                    buttonFg = classicButtonFg,
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            MiniClassicActionButtonsRow(
                                nextTrackLabel = nextTrackLabel,
                                buttonBg = classicButtonBg,
                                buttonFg = classicButtonFg,
                                hideQueueButton = false,
                                compact = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(classicBgModifier),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (showTriviaButton) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, end = 6.dp)
                                ) {
                                    MiniTopTriviaButton(
                                        containerColor = primaryColor,
                                        iconTint = surfaceColor,
                                        border = null,
                                        compact = isTablet,
                                        modifier = Modifier.align(Alignment.CenterEnd)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(
                                        horizontal = 10.dp,
                                        vertical = if (isTablet) 4.dp else 7.dp
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                MiniTransitionArtwork(
                                    currentModel = artworkModel,
                                    nextModel = nextArtworkModel,
                                    transition = selectedTransition,
                                    triggerTick = transitionPreviewTick,
                                    accentColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    shape = coverShape,
                                    modifier = Modifier
                                        .fillMaxHeight(if (isTablet) 0.86f else 1f)
                                        .aspectRatio(1f)
                                )
                            }
                            MiniClassicControlsColumn(
                                songTitle = songTitle,
                                songArtist = songArtist,
                                infoLabel = infoLabel,
                                showExtraInfo = showExtraInfo,
                                playIconRes = playIconRes,
                                waveformPreview = waveformPreview,
                                waveformAccentColor = primaryColor,
                                headingColor = classicHeadingColor,
                                buttonBg = classicButtonBg,
                                buttonFg = classicButtonFg,
                                compact = isTablet,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = if (isTablet) 2.dp else 4.dp)
                            )
                            MiniClassicActionButtonsRow(
                                nextTrackLabel = nextTrackLabel,
                                buttonBg = classicButtonBg,
                                buttonFg = classicButtonFg,
                                hideQueueButton = hideQueueButton,
                                compact = isTablet,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 8.dp,
                                        end = 8.dp,
                                        top = 2.dp,
                                        bottom = if (isTablet) 5.dp else 7.dp
                                    )
                            )
                        }
                    }
                }
            }

            NowPlayingScreen.Fade -> {
                val fadeContentColor = if (isGradient) surfaceColor else primaryColor
                val fadeOnContentColor = if (isGradient) primaryColor else surfaceColor
                val fadeLowerBg = if (isGradient) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0f to surfaceColor,
                            0.22f to surfaceColor,
                            1f to primaryColor
                        )
                    )
                } else {
                    Modifier.background(surfaceColor)
                }

                if (isTablet) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfaceColor)
                    ) {
                        val queueInsets = computeMiniOverlayQueueInsets(maxWidth, maxHeight, sideQueuePosition)

                        MiniTransitionArtwork(
                            currentModel = artworkModel,
                            nextModel = nextArtworkModel,
                            transition = selectedTransition,
                            triggerTick = transitionPreviewTick,
                            accentColor = primaryColor,
                            surfaceColor = surfaceColor,
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier.fillMaxSize()
                        )

                        MiniOverlaySideQueueHost(
                            position = sideQueuePosition,
                            surfaceColor = surfaceColor,
                            contentColor = primaryColor,
                            songTitle = songTitle,
                            nextTrackLabel = nextTrackLabel,
                            modifier = Modifier.fillMaxSize()
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(queueInsets)
                        ) {
                            if (sideQueuePosition != SideQueuePosition.Top) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(22.dp)
                                        .align(Alignment.TopCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                0f to Color.Black.copy(alpha = 0.28f),
                                                1f to Color.Transparent
                                            )
                                        )
                                )
                            }

                            if (showTriviaButton) {
                                MiniTopTriviaButton(
                                    containerColor = surfaceColor.copy(alpha = 0.86f),
                                    iconTint = primaryColor,
                                    border = BorderStroke(0.7.dp, primaryColor.copy(alpha = 0.35f)),
                                    compact = true,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 5.dp, end = 6.dp)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Transparent,
                                                0.45f to surfaceColor.copy(alpha = 0.45f),
                                                0.80f to surfaceColor.copy(alpha = 0.88f),
                                                1.0f to surfaceColor
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(fadeLowerBg)
                                        .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 6.dp)
                                ) {
                                    MiniFadeBottomDeck(
                                        songTitle = songTitle,
                                        songArtist = songArtist,
                                        infoLabel = infoLabel,
                                        showExtraInfo = showExtraInfo,
                                        nextTrackLabel = nextTrackLabel,
                                        hideQueueButton = true,
                                        playIconRes = playIconRes,
                                        waveformPreview = waveformPreview,
                                        contentColor = fadeContentColor,
                                        onContentColor = fadeOnContentColor,
                                        compact = true
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfaceColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            MiniTransitionArtwork(
                                currentModel = artworkModel,
                                nextModel = nextArtworkModel,
                                transition = selectedTransition,
                                triggerTick = transitionPreviewTick,
                                accentColor = primaryColor,
                                surfaceColor = surfaceColor,
                                shape = RoundedCornerShape(0.dp),
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isCompactVertical) 16.dp else 24.dp)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Black.copy(alpha = 0.28f),
                                            1f to Color.Transparent
                                        )
                                    )
                            )
                            if (showTriviaButton) {
                                MiniTopTriviaButton(
                                    containerColor = surfaceColor.copy(alpha = 0.86f),
                                    iconTint = primaryColor,
                                    border = BorderStroke(0.7.dp, primaryColor.copy(alpha = 0.35f)),
                                    compact = isCompactVertical,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 5.dp, end = 6.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.46f)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.45f to surfaceColor.copy(alpha = 0.45f),
                                            0.80f to surfaceColor.copy(alpha = 0.88f),
                                            1.0f to surfaceColor
                                        )
                                    )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(fadeLowerBg)
                                .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 6.dp)
                        ) {
                            MiniFadeBottomDeck(
                                songTitle = songTitle,
                                songArtist = songArtist,
                                infoLabel = infoLabel,
                                showExtraInfo = showExtraInfo,
                                nextTrackLabel = nextTrackLabel,
                                hideQueueButton = false,
                                playIconRes = playIconRes,
                                waveformPreview = waveformPreview,
                                contentColor = fadeContentColor,
                                onContentColor = fadeOnContentColor,
                                compact = isCompactVertical
                            )
                        }
                    }
                }
            }

            NowPlayingScreen.Bento -> {
                val tileFill = lowerContentColor.copy(alpha = if (isGradient) 0.16f else 0.11f)
                val tileBorder = BorderStroke(0.7.dp, lowerContentColor.copy(alpha = if (isGradient) 0.30f else 0.20f))
                val bentoBgModifier = if (isGradient) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0f to surfaceColor,
                            0.42f to surfaceColor,
                            1f to primaryColor
                        )
                    )
                } else {
                    Modifier.background(surfaceColor)
                }

                MiniDockedSideQueueContainer(
                    showSideQueue = isTablet,
                    position = sideQueuePosition,
                    surfaceColor = surfaceColor,
                    contentColor = primaryColor,
                    songTitle = songTitle,
                    nextTrackLabel = nextTrackLabel
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(bentoBgModifier)
                    ) {
                        if (showTriviaButton) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, end = 6.dp)
                            ) {
                                MiniTopTriviaButton(
                                    containerColor = tileFill,
                                    iconTint = lowerContentColor,
                                    border = tileBorder,
                                    compact = isCompactVertical || isTablet,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 10.dp, vertical = if (isCompactVertical || isTablet) 4.dp else 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            MiniTransitionArtwork(
                                currentModel = artworkModel,
                                nextModel = nextArtworkModel,
                                transition = selectedTransition,
                                triggerTick = transitionPreviewTick,
                                accentColor = primaryColor,
                                surfaceColor = surfaceColor,
                                shape = coverShape,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(1f)
                            )
                        }
                        MiniBentoTileDeck(
                            songTitle = songTitle,
                            songArtist = songArtist,
                            infoLabel = infoLabel,
                            showExtraInfo = showExtraInfo,
                            nextTrackLabel = nextTrackLabel,
                            hideQueueButton = hideQueueButton,
                            playIconRes = playIconRes,
                            waveformPreview = waveformPreview,
                            accentColor = lowerContentColor,
                            onAccentColor = lowerOnContentColor,
                            tileFill = tileFill,
                            tileBorder = tileBorder,
                            compact = formFactor != PreviewFormFactor.PortraitPhone,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = if (isCompactVertical || isTablet) 4.dp else 6.dp)
                        )
                    }
                }
            }

            NowPlayingScreen.Dock -> {
                val trayColor = if (isGradient) primaryColor else surfaceColor
                val trayContentColor = if (isGradient) surfaceColor else primaryColor
                val fabBg = if (isGradient) surfaceColor else primaryColor
                val fabFg = if (isGradient) primaryColor else surfaceColor
                val trayBorder = BorderStroke(0.7.dp, trayContentColor.copy(alpha = 0.20f))
                val stageBackdrop = if (isGradient) {
                    Brush.verticalGradient(
                        0f to surfaceColor,
                        0.55f to surfaceColor,
                        1f to primaryColor.copy(alpha = 0.35f)
                    )
                } else {
                    Brush.verticalGradient(
                        0f to primaryColor.copy(alpha = 0.14f),
                        1f to primaryColor.copy(alpha = 0.06f)
                    )
                }

                MiniDockedSideQueueContainer(
                    showSideQueue = isTablet,
                    position = sideQueuePosition,
                    surfaceColor = surfaceColor,
                    contentColor = primaryColor,
                    songTitle = songTitle,
                    nextTrackLabel = nextTrackLabel
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfaceColor)
                            .background(stageBackdrop)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (showTriviaButton) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, end = 6.dp)
                                ) {
                                    MiniTopTriviaButton(
                                        containerColor = trayColor.copy(alpha = 0.88f),
                                        iconTint = trayContentColor,
                                        border = trayBorder,
                                        compact = isCompactVertical || isTablet,
                                        modifier = Modifier.align(Alignment.CenterEnd)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 10.dp, vertical = if (isCompactVertical || isTablet) 4.dp else 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                MiniTransitionArtwork(
                                    currentModel = artworkModel,
                                    nextModel = nextArtworkModel,
                                    transition = selectedTransition,
                                    triggerTick = transitionPreviewTick,
                                    accentColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    shape = coverShape,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .aspectRatio(1f)
                                )
                            }
                            MiniDockControlTray(
                                songTitle = songTitle,
                                songArtist = songArtist,
                                infoLabel = infoLabel,
                                showExtraInfo = showExtraInfo,
                                nextTrackLabel = nextTrackLabel,
                                hideQueueButton = hideQueueButton,
                                playIconRes = playIconRes,
                                waveformPreview = waveformPreview,
                                trayColor = trayColor,
                                trayContentColor = trayContentColor,
                                fabBg = fabBg,
                                fabFg = fabFg,
                                trayBorder = trayBorder,
                                sheetShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                                compact = formFactor != PreviewFormFactor.PortraitPhone,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val MINI_SIDE_QUEUE_HORIZONTAL_FRACTION = 0.35f
private const val MINI_SIDE_QUEUE_VERTICAL_FRACTION = 0.30f

private fun computeMiniOverlayQueueInsets(
    containerWidth: Dp,
    containerHeight: Dp,
    position: SideQueuePosition
): PaddingValues = when (position) {
    SideQueuePosition.Left -> PaddingValues(start = containerWidth * MINI_SIDE_QUEUE_HORIZONTAL_FRACTION)
    SideQueuePosition.Right -> PaddingValues(end = containerWidth * MINI_SIDE_QUEUE_HORIZONTAL_FRACTION)
    SideQueuePosition.Top -> PaddingValues(top = containerHeight * MINI_SIDE_QUEUE_VERTICAL_FRACTION)
    SideQueuePosition.Bottom -> PaddingValues(bottom = containerHeight * MINI_SIDE_QUEUE_VERTICAL_FRACTION)
}

@Composable
private fun MiniOverlaySideQueueHost(
    position: SideQueuePosition,
    surfaceColor: Color,
    contentColor: Color,
    songTitle: String,
    nextTrackLabel: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        val queueModifier = when (position) {
            SideQueuePosition.Left -> Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(MINI_SIDE_QUEUE_HORIZONTAL_FRACTION)
            SideQueuePosition.Right -> Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(MINI_SIDE_QUEUE_HORIZONTAL_FRACTION)
            SideQueuePosition.Top -> Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(MINI_SIDE_QUEUE_VERTICAL_FRACTION)
            SideQueuePosition.Bottom -> Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(MINI_SIDE_QUEUE_VERTICAL_FRACTION)
        }
        MiniSideQueuePanel(
            surfaceColor = surfaceColor.copy(alpha = 0.78f),
            contentColor = contentColor,
            songTitle = songTitle,
            nextTrackLabel = nextTrackLabel,
            compact = !position.isHorizontalSplit,
            modifier = queueModifier
        )
    }
}

@Composable
private fun MiniDockedSideQueueContainer(
    showSideQueue: Boolean,
    position: SideQueuePosition,
    surfaceColor: Color,
    contentColor: Color,
    songTitle: String,
    nextTrackLabel: String,
    playerContent: @Composable () -> Unit
) {
    if (!showSideQueue) {
        playerContent()
        return
    }
    val dividerColor = contentColor.copy(alpha = 0.16f)
    when (position) {
        SideQueuePosition.Left -> Row(modifier = Modifier.fillMaxSize()) {
            MiniSideQueuePanel(
                surfaceColor = surfaceColor,
                contentColor = contentColor,
                songTitle = songTitle,
                nextTrackLabel = nextTrackLabel,
                compact = false,
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(MINI_SIDE_QUEUE_HORIZONTAL_FRACTION)
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(0.8.dp)
                    .background(dividerColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f - MINI_SIDE_QUEUE_HORIZONTAL_FRACTION)
            ) {
                playerContent()
            }
        }

        SideQueuePosition.Right -> Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f - MINI_SIDE_QUEUE_HORIZONTAL_FRACTION)
            ) {
                playerContent()
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(0.8.dp)
                    .background(dividerColor)
            )
            MiniSideQueuePanel(
                surfaceColor = surfaceColor,
                contentColor = contentColor,
                songTitle = songTitle,
                nextTrackLabel = nextTrackLabel,
                compact = false,
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(MINI_SIDE_QUEUE_HORIZONTAL_FRACTION)
            )
        }

        SideQueuePosition.Top -> Column(modifier = Modifier.fillMaxSize()) {
            MiniSideQueuePanel(
                surfaceColor = surfaceColor,
                contentColor = contentColor,
                songTitle = songTitle,
                nextTrackLabel = nextTrackLabel,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(MINI_SIDE_QUEUE_VERTICAL_FRACTION)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(dividerColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f - MINI_SIDE_QUEUE_VERTICAL_FRACTION)
            ) {
                playerContent()
            }
        }

        SideQueuePosition.Bottom -> Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f - MINI_SIDE_QUEUE_VERTICAL_FRACTION)
            ) {
                playerContent()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(dividerColor)
            )
            MiniSideQueuePanel(
                surfaceColor = surfaceColor,
                contentColor = contentColor,
                songTitle = songTitle,
                nextTrackLabel = nextTrackLabel,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(MINI_SIDE_QUEUE_VERTICAL_FRACTION)
            )
        }
    }
}

@Composable
private fun MiniSideQueuePanel(
    surfaceColor: Color,
    contentColor: Color,
    songTitle: String,
    nextTrackLabel: String,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val cleanNext = nextTrackLabel.removePrefix("Next: ").ifBlank { "Up Next" }
    val rows = if (compact) {
        listOf(songTitle to true, cleanNext to false)
    } else {
        listOf(songTitle to true, cleanNext to false, "Track 3" to false, "Track 4" to false)
    }

    Column(
        modifier = modifier
            .background(surfaceColor)
            .padding(horizontal = 5.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_queue_music_24dp),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(6.5.dp)
            )
            Text(
                text = "Queue",
                color = contentColor,
                fontSize = 5.sp,
                lineHeight = 6.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        rows.forEach { row ->
            val label = row.first
            val active = row.second
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (active) contentColor.copy(alpha = 0.16f) else Color.Transparent)
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 7.dp else 9.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(contentColor.copy(alpha = if (active) 0.55f else 0.22f))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    Text(
                        text = label,
                        color = contentColor.copy(alpha = if (active) 1f else 0.72f),
                        fontSize = 4.6.sp,
                        lineHeight = 5.2.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(1.8.dp)
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniTopTriviaButton(
    containerColor: Color,
    iconTint: Color,
    border: BorderStroke?,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val size = if (compact) 11.dp else 13.dp
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = border,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_lightbulb_24dp),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

/**
 * Demonstrates the chosen [PlayerTransition] directly on the miniature preview artwork
 * whenever the user taps a transition chip, sweeping to the upcoming track's cover and back.
 */
@Composable
private fun MiniTransitionArtwork(
    currentModel: Any?,
    nextModel: Any?,
    transition: PlayerTransition,
    triggerTick: Int,
    accentColor: Color,
    surfaceColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerTick, transition) {
        if (triggerTick <= 0) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value
    Box(modifier = modifier) {
        // Incoming next-track artwork layer (visible during transition preview sweep)
        if (p > 0.01f) {
            val incomingModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val w = size.width
                    cameraDistance = 12f * density
                    when (transition) {
                        PlayerTransition.Simple,
                        PlayerTransition.Parallax -> {
                            translationX = w * (1f - p)
                            alpha = p.coerceIn(0f, 1f)
                        }
                        PlayerTransition.Carousel,
                        PlayerTransition.CoverFlow -> {
                            translationX = w * 0.65f * (1f - p)
                            scaleX = 0.78f + 0.22f * p
                            scaleY = 0.78f + 0.22f * p
                            rotationY = if (transition == PlayerTransition.CoverFlow) -24f * (1f - p) else 0f
                            alpha = p.coerceIn(0f, 1f)
                        }
                        PlayerTransition.Depth,
                        PlayerTransition.Stack,
                        PlayerTransition.Cascading -> {
                            val scale = 0.78f + 0.22f * p
                            scaleX = scale
                            scaleY = scale
                            alpha = p.coerceIn(0f, 1f)
                        }
                        PlayerTransition.ZoomOut -> {
                            val scale = 0.82f + 0.18f * p
                            scaleX = scale
                            scaleY = scale
                            translationX = w * 0.45f * (1f - p)
                            alpha = p.coerceIn(0f, 1f)
                        }
                        PlayerTransition.Pop -> {
                            val scale = 0.5f + 0.5f * p
                            scaleX = scale
                            scaleY = scale
                            alpha = p.coerceIn(0f, 1f)
                        }
                        PlayerTransition.HorizontalFlip -> {
                            rotationY = -180f * (1f - p)
                            alpha = if (p >= 0.5f) 1f else 0f
                        }
                        PlayerTransition.VerticalFlip -> {
                            rotationX = 180f * (1f - p)
                            alpha = if (p >= 0.5f) 1f else 0f
                        }
                        PlayerTransition.Gate -> {
                            transformOrigin = TransformOrigin(1f, 0.5f)
                            rotationY = -65f * (1f - p)
                            alpha = p.coerceIn(0f, 1f)
                        }
                        PlayerTransition.Hinge -> {
                            alpha = p.coerceIn(0f, 1f)
                        }
                    }
                }
                .clip(shape)

            if (nextModel != null && nextModel != currentModel) {
                MediaImage(
                    model = nextModel,
                    modifier = incomingModifier
                )
            } else {
                Box(
                    modifier = incomingModifier.background(
                        Brush.linearGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.35f),
                                surfaceColor.copy(alpha = 0.9f)
                            )
                        )
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_music_note_24dp),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Primary current-track artwork layer
        MediaImage(
            model = currentModel,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (p <= 0.001f) return@graphicsLayer
                    val w = size.width
                    val h = size.height
                    cameraDistance = 12f * density
                    when (transition) {
                        PlayerTransition.Simple -> {
                            translationX = -w * p
                        }
                        PlayerTransition.Parallax -> {
                            translationX = -w * 0.45f * p
                            alpha = (1f - p * 0.6f).coerceIn(0f, 1f)
                        }
                        PlayerTransition.Carousel -> {
                            translationX = -w * 0.7f * p
                            val s = 1f - 0.22f * p
                            scaleX = s
                            scaleY = s
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                        PlayerTransition.CoverFlow -> {
                            translationX = -w * 0.65f * p
                            val s = 1f - 0.22f * p
                            scaleX = s
                            scaleY = s
                            rotationY = 28f * p
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                        PlayerTransition.Depth -> {
                            translationX = -w * p
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                        PlayerTransition.Stack,
                        PlayerTransition.Cascading -> {
                            translationY = -h * 0.8f * p
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                        PlayerTransition.ZoomOut -> {
                            val s = 1f - 0.22f * p
                            scaleX = s
                            scaleY = s
                            translationX = -w * 0.55f * p
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                        PlayerTransition.Pop -> {
                            val s = 1f - 0.45f * p
                            scaleX = s
                            scaleY = s
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                        PlayerTransition.HorizontalFlip -> {
                            rotationY = 180f * p
                            alpha = if (p < 0.5f) 1f else 0f
                        }
                        PlayerTransition.VerticalFlip -> {
                            rotationX = -180f * p
                            alpha = if (p < 0.5f) 1f else 0f
                        }
                        PlayerTransition.Gate -> {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            rotationY = 65f * p
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                        PlayerTransition.Hinge -> {
                            transformOrigin = TransformOrigin(0f, 0f)
                            rotationZ = 75f * p
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                    }
                }
                .clip(shape)
        )
    }
}

@Composable
private fun MiniWaveformWithTimesBelow(
    waveformPreview: MiniWaveformPreviewData,
    accent: Color,
    textColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val heights = waveformPreview.bars
    val playedCount = (waveformPreview.progressFraction * heights.size).roundToInt()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 8.dp else 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            heights.forEachIndexed { idx, h ->
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight(h)
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (idx < playedCount) accent else accent.copy(alpha = 0.28f))
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = waveformPreview.elapsedLabel,
                color = textColor.copy(alpha = 0.78f),
                fontSize = if (compact) 4.5.sp else 5.sp,
                lineHeight = 5.5.sp,
                maxLines = 1
            )
            Text(
                text = waveformPreview.durationLabel,
                color = textColor.copy(alpha = 0.78f),
                fontSize = if (compact) 4.5.sp else 5.sp,
                lineHeight = 5.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniFadeBottomDeck(
    songTitle: String,
    songArtist: String,
    infoLabel: String,
    showExtraInfo: Boolean,
    nextTrackLabel: String,
    hideQueueButton: Boolean,
    playIconRes: Int,
    waveformPreview: MiniWaveformPreviewData,
    contentColor: Color,
    onContentColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val smallIcon = if (compact) 7.5.dp else 9.dp
    val skipIcon = if (compact) 9.5.dp else 11.dp
    val playBtn = if (compact) 17.dp else 21.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = songTitle,
                color = contentColor,
                fontSize = if (compact) 8.sp else 9.sp,
                lineHeight = if (compact) 9.5.sp else 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = songArtist,
                color = contentColor.copy(alpha = 0.78f),
                fontSize = if (compact) 6.sp else 6.5.sp,
                lineHeight = if (compact) 7.sp else 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showExtraInfo) {
                MiniExtraInfoText(
                    text = infoLabel,
                    color = contentColor.copy(alpha = 0.65f),
                    textAlign = TextAlign.Start
                )
            }
        }

        MiniWaveformWithTimesBelow(
            waveformPreview = waveformPreview,
            accent = contentColor,
            textColor = contentColor,
            compact = compact
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_repeat_24dp),
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.42f),
                modifier = Modifier.size(smallIcon)
            )
            Icon(
                painter = painterResource(R.drawable.ic_previous_24dp),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(skipIcon)
            )
            MiniCircleIconButton(
                iconRes = playIconRes,
                containerColor = contentColor,
                iconTint = onContentColor,
                buttonSize = playBtn,
                iconSize = playBtn * 0.56f
            )
            Icon(
                painter = painterResource(R.drawable.ic_next_24dp),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(skipIcon)
            )
            Icon(
                painter = painterResource(R.drawable.ic_shuffle_24dp),
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.42f),
                modifier = Modifier.size(smallIcon)
            )
        }

        val pillHeight = if (compact) 13.dp else 15.dp
        val pillFill = contentColor.copy(alpha = 0.12f)
        val pillBorder = BorderStroke(0.6.dp, contentColor.copy(alpha = 0.22f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = pillFill,
                border = pillBorder,
                modifier = Modifier.size(pillHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_favorite_outline_24dp),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(pillHeight * 0.52f)
                    )
                }
            }
            if (!hideQueueButton) {
                Surface(
                    shape = CircleShape,
                    color = pillFill,
                    border = pillBorder,
                    modifier = Modifier
                        .weight(1f)
                        .height(pillHeight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_queue_music_24dp),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(pillHeight * 0.48f)
                        )
                        Text(
                            text = nextTrackLabel,
                            color = contentColor,
                            fontSize = if (compact) 4.8.sp else 5.2.sp,
                            lineHeight = 6.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Surface(
                shape = CircleShape,
                color = pillFill,
                border = pillBorder,
                modifier = Modifier.size(pillHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(pillHeight * 0.52f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniBentoTileDeck(
    songTitle: String,
    songArtist: String,
    infoLabel: String,
    showExtraInfo: Boolean,
    nextTrackLabel: String,
    hideQueueButton: Boolean,
    playIconRes: Int,
    waveformPreview: MiniWaveformPreviewData,
    accentColor: Color,
    onAccentColor: Color,
    tileFill: Color,
    tileBorder: BorderStroke,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val gap = if (compact) 2.dp else 3.dp
    val padHeight = if (compact) 15.dp else 18.dp
    val dockTileSize = if (compact) 14.dp else 17.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.Bottom)
    ) {
        // Tile 1: Info & Waveform module
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = tileFill,
            border = tileBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = if (compact) 3.5.dp else 4.5.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = songTitle,
                    color = accentColor,
                    fontSize = if (compact) 7.sp else 8.sp,
                    lineHeight = if (compact) 8.5.sp else 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = songArtist,
                    color = accentColor.copy(alpha = 0.78f),
                    fontSize = if (compact) 5.5.sp else 6.sp,
                    lineHeight = if (compact) 6.5.sp else 7.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showExtraInfo) {
                    MiniExtraInfoText(
                        text = infoLabel,
                        color = accentColor.copy(alpha = 0.68f),
                        textAlign = TextAlign.Start
                    )
                }
                MiniWaveformWithTimes(
                    waveformPreview = waveformPreview,
                    accent = accentColor,
                    textColor = accentColor,
                    compact = compact
                )
            }
        }

        // Tile 2: Segmented 5-pad transport bar (Repeat, Prev, Play/Pause, Next, Shuffle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = tileFill,
                border = tileBorder,
                modifier = Modifier
                    .weight(0.85f)
                    .height(padHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_repeat_24dp),
                        contentDescription = null,
                        tint = accentColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(padHeight * 0.44f)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = tileFill,
                border = tileBorder,
                modifier = Modifier
                    .weight(1f)
                    .height(padHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_previous_24dp),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(padHeight * 0.50f)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = accentColor,
                modifier = Modifier
                    .weight(1.45f)
                    .height(padHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(playIconRes),
                        contentDescription = null,
                        tint = onAccentColor,
                        modifier = Modifier.size(padHeight * 0.58f)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = tileFill,
                border = tileBorder,
                modifier = Modifier
                    .weight(1f)
                    .height(padHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_next_24dp),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(padHeight * 0.50f)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = tileFill,
                border = tileBorder,
                modifier = Modifier
                    .weight(0.85f)
                    .height(padHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shuffle_24dp),
                        contentDescription = null,
                        tint = accentColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(padHeight * 0.44f)
                    )
                }
            }
        }

        // Tile 3: Symmetrical bottom dock with prominent centered Queue tile (hidden on tablet)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = tileFill,
                border = tileBorder,
                modifier = Modifier.size(dockTileSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_favorite_outline_24dp),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(dockTileSize * 0.52f)
                    )
                }
            }
            if (!hideQueueButton) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tileFill,
                    border = tileBorder,
                    modifier = Modifier
                        .weight(1f)
                        .height(dockTileSize)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_queue_music_24dp),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(dockTileSize * 0.48f)
                        )
                        Text(
                            text = nextTrackLabel,
                            color = accentColor,
                            fontSize = if (compact) 5.sp else 5.5.sp,
                            lineHeight = 6.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = tileFill,
                border = tileBorder,
                modifier = Modifier.size(dockTileSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(dockTileSize * 0.52f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniDockControlTray(
    songTitle: String,
    songArtist: String,
    infoLabel: String,
    showExtraInfo: Boolean,
    nextTrackLabel: String,
    hideQueueButton: Boolean,
    playIconRes: Int,
    waveformPreview: MiniWaveformPreviewData,
    trayColor: Color,
    trayContentColor: Color,
    fabBg: Color,
    fabFg: Color,
    trayBorder: BorderStroke,
    sheetShape: RoundedCornerShape,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val playBtnSize = if (compact) 16.dp else 19.dp
    val skipBtnSize = if (compact) 13.dp else 15.dp
    val smallIcon = if (compact) 7.5.dp else 8.5.dp
    val skipTintBg = trayContentColor.copy(alpha = 0.12f)

    Surface(
        shape = sheetShape,
        color = trayColor,
        border = trayBorder,
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 7.dp,
                    end = 7.dp,
                    top = if (compact) 5.dp else 7.dp,
                    bottom = if (compact) 4.dp else 6.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp, Alignment.Bottom)
        ) {
            // Header row: Track info left, Favorite squircle right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = songTitle,
                        color = trayContentColor,
                        fontSize = if (compact) 7.5.sp else 8.5.sp,
                        lineHeight = if (compact) 9.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = songArtist,
                        color = trayContentColor.copy(alpha = 0.78f),
                        fontSize = if (compact) 5.5.sp else 6.sp,
                        lineHeight = if (compact) 6.5.sp else 7.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showExtraInfo) {
                        MiniExtraInfoText(
                            text = infoLabel,
                            color = trayContentColor.copy(alpha = 0.65f),
                            textAlign = TextAlign.Start
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = trayContentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_favorite_outline_24dp),
                            contentDescription = null,
                            tint = trayContentColor,
                            modifier = Modifier.size(if (compact) 7.dp else 8.dp)
                        )
                    }
                }
            }

            MiniWaveformWithTimesBelow(
                waveformPreview = waveformPreview,
                accent = trayContentColor,
                textColor = trayContentColor,
                compact = compact
            )

            // 5-action transport row with Play/Pause hero squircle flanked by Previous/Next squircles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_repeat_24dp),
                    contentDescription = null,
                    tint = trayContentColor.copy(alpha = 0.42f),
                    modifier = Modifier.size(smallIcon)
                )
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = skipTintBg,
                    modifier = Modifier.size(skipBtnSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_previous_24dp),
                            contentDescription = null,
                            tint = trayContentColor,
                            modifier = Modifier.size(skipBtnSize * 0.58f)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = fabBg,
                    modifier = Modifier.size(playBtnSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(playIconRes),
                            contentDescription = null,
                            tint = fabFg,
                            modifier = Modifier.size(playBtnSize * 0.58f)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = skipTintBg,
                    modifier = Modifier.size(skipBtnSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_next_24dp),
                            contentDescription = null,
                            tint = trayContentColor,
                            modifier = Modifier.size(skipBtnSize * 0.58f)
                        )
                    }
                }
                Icon(
                    painter = painterResource(R.drawable.ic_shuffle_24dp),
                    contentDescription = null,
                    tint = trayContentColor.copy(alpha = 0.42f),
                    modifier = Modifier.size(smallIcon)
                )
            }

            // Symmetrical footer: Sound Settings, Queue pill (hidden on tablet), Overflow
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_volume_up_24dp),
                    contentDescription = null,
                    tint = trayContentColor,
                    modifier = Modifier.size(smallIcon)
                )
                if (!hideQueueButton) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        MiniNextSongPill(
                            text = nextTrackLabel,
                            containerColor = trayContentColor.copy(alpha = 0.14f),
                            contentColor = trayContentColor,
                            compact = true
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                    contentDescription = null,
                    tint = trayContentColor,
                    modifier = Modifier.size(smallIcon)
                )
            }
        }
    }
}

@Composable
private fun MiniTitleWithSideActions(
    title: String,
    artist: String,
    contentColor: Color,
    compact: Boolean
) {
    val iconSize = if (compact) 8.dp else 10.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_favorite_outline_24dp),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = contentColor,
                fontSize = if (compact) 7.5.sp else 8.5.sp,
                lineHeight = if (compact) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = artist,
                color = contentColor.copy(alpha = 0.78f),
                fontSize = if (compact) 6.sp else 6.5.sp,
                lineHeight = if (compact) 7.sp else 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_more_vert_24dp),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun MiniWaveformWithTimes(
    waveformPreview: MiniWaveformPreviewData,
    accent: Color,
    textColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val heights = waveformPreview.bars
    val playedCount = (waveformPreview.progressFraction * heights.size).roundToInt()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = waveformPreview.elapsedLabel,
            color = textColor.copy(alpha = 0.85f),
            fontSize = if (compact) 5.sp else 5.5.sp,
            lineHeight = 6.sp,
            maxLines = 1
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .height(if (compact) 9.dp else 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            heights.forEachIndexed { idx, h ->
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight(h)
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (idx < playedCount) accent else accent.copy(alpha = 0.30f))
                )
            }
        }
        Text(
            text = waveformPreview.durationLabel,
            color = textColor.copy(alpha = 0.85f),
            fontSize = if (compact) 5.sp else 5.5.sp,
            lineHeight = 6.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniCircleIconButton(
    iconRes: Int,
    containerColor: Color,
    iconTint: Color,
    buttonSize: Dp,
    iconSize: Dp
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun MiniFiveButtonTransportRow(
    buttonBg: Color,
    buttonFg: Color,
    playIconRes: Int,
    compact: Boolean
) {
    val smallBtn = if (compact) 11.dp else 13.dp
    val medBtn = if (compact) 13.dp else 15.dp
    val playBtn = if (compact) 17.dp else 20.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiniCircleIconButton(
            iconRes = R.drawable.ic_repeat_24dp,
            containerColor = buttonBg,
            iconTint = buttonFg.copy(alpha = 0.65f),
            buttonSize = smallBtn,
            iconSize = smallBtn * 0.58f
        )
        MiniCircleIconButton(
            iconRes = R.drawable.ic_previous_24dp,
            containerColor = buttonBg,
            iconTint = buttonFg,
            buttonSize = medBtn,
            iconSize = medBtn * 0.60f
        )
        MiniCircleIconButton(
            iconRes = playIconRes,
            containerColor = buttonBg,
            iconTint = buttonFg,
            buttonSize = playBtn,
            iconSize = playBtn * 0.58f
        )
        MiniCircleIconButton(
            iconRes = R.drawable.ic_next_24dp,
            containerColor = buttonBg,
            iconTint = buttonFg,
            buttonSize = medBtn,
            iconSize = medBtn * 0.60f
        )
        MiniCircleIconButton(
            iconRes = R.drawable.ic_shuffle_24dp,
            containerColor = buttonBg,
            iconTint = buttonFg.copy(alpha = 0.65f),
            buttonSize = smallBtn,
            iconSize = smallBtn * 0.58f
        )
    }
}

@Composable
private fun MiniExtraInfoText(
    text: String,
    color: Color,
    textAlign: TextAlign = TextAlign.Center
) {
    Text(
        text = text,
        color = color.copy(alpha = 0.72f),
        fontSize = 5.5.sp,
        lineHeight = 6.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign
    )
}

@Composable
private fun MiniNextSongPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(
                horizontal = if (compact) 6.dp else 7.dp,
                vertical = if (compact) 1.5.dp else 2.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = if (compact) 5.sp else 5.5.sp,
            lineHeight = 6.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniClassicControlsColumn(
    songTitle: String,
    songArtist: String,
    infoLabel: String,
    showExtraInfo: Boolean,
    playIconRes: Int,
    waveformPreview: MiniWaveformPreviewData,
    waveformAccentColor: Color,
    headingColor: Color,
    buttonBg: Color,
    buttonFg: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    // Classic places waveform ABOVE title/artist, followed by optional extra info and 5 transport buttons
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp)
    ) {
        MiniWaveformWithTimes(
            waveformPreview = waveformPreview,
            accent = waveformAccentColor,
            textColor = headingColor,
            compact = compact
        )
        Text(
            text = songTitle,
            color = headingColor,
            fontSize = if (compact) 7.5.sp else 8.5.sp,
            lineHeight = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = songArtist,
            color = headingColor.copy(alpha = 0.78f),
            fontSize = if (compact) 6.sp else 6.5.sp,
            lineHeight = if (compact) 7.sp else 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (showExtraInfo) {
            MiniExtraInfoText(
                text = infoLabel,
                color = headingColor
            )
        }
        MiniFiveButtonTransportRow(
            buttonBg = buttonBg,
            buttonFg = buttonFg,
            playIconRes = playIconRes,
            compact = compact
        )
    }
}

@Composable
private fun MiniClassicActionButtonsRow(
    nextTrackLabel: String,
    buttonBg: Color,
    buttonFg: Color,
    hideQueueButton: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val buttonSize = if (compact) 13.dp else 15.dp
    val iconSize = buttonSize * 0.54f
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (hideQueueButton) {
            Arrangement.SpaceBetween
        } else {
            Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
        }
    ) {
        MiniCircleIconButton(
            iconRes = R.drawable.ic_favorite_outline_24dp,
            containerColor = buttonBg,
            iconTint = buttonFg,
            buttonSize = buttonSize,
            iconSize = iconSize
        )
        if (!hideQueueButton) {
            Surface(
                shape = CircleShape,
                color = buttonBg,
                modifier = Modifier
                    .weight(1f)
                    .height(buttonSize)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_queue_music_24dp),
                        contentDescription = null,
                        tint = buttonFg,
                        modifier = Modifier.size(buttonSize * 0.48f)
                    )
                    Text(
                        text = nextTrackLabel,
                        color = buttonFg,
                        fontSize = if (compact) 4.8.sp else 5.2.sp,
                        lineHeight = 6.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            MiniCircleIconButton(
                iconRes = R.drawable.ic_lyrics_outline_24dp,
                containerColor = buttonBg,
                iconTint = buttonFg,
                buttonSize = buttonSize,
                iconSize = iconSize
            )
            MiniCircleIconButton(
                iconRes = R.drawable.ic_volume_up_24dp,
                containerColor = buttonBg,
                iconTint = buttonFg,
                buttonSize = buttonSize,
                iconSize = iconSize
            )
        }
        MiniCircleIconButton(
            iconRes = R.drawable.ic_more_vert_24dp,
            containerColor = buttonBg,
            iconTint = buttonFg,
            buttonSize = buttonSize,
            iconSize = iconSize
        )
    }
}

@Composable
private fun <T> PreferenceScrollableSelector(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    getItemTitle: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme,
    getItemDescription: (@Composable (T) -> String?)? = null
) {
    val enabled = items.size > 1

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 0.dp)
    ) {
        items(items) { item ->
            val isSelected = item == selectedItem
            val containerColor = if (isSelected) {
                playerColorScheme.primary
            } else {
                playerColorScheme.primary.copy(alpha = 0.2f)
            }
            OutlinedCard(
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 0.dp,
                    color = if (isSelected) playerColorScheme.surface else Color.Transparent
                ),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = containerColor,
                    disabledContainerColor = containerColor
                ),
                onClick = { if (enabled) onItemSelected(item) },
                enabled = enabled
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = getItemTitle(item),
                        color = if (isSelected) playerColorScheme.surface else playerColorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                    getItemDescription?.invoke(item)?.let { desc ->
                        if (desc.isNotEmpty()) {
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) playerColorScheme.surface.copy(alpha = 0.8f) else playerColorScheme.primary.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}
