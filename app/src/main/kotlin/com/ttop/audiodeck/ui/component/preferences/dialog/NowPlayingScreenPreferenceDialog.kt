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
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.playback.WaveformExtractor
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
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
                AudioDeckTheme {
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
    val view = LocalView.current
    val screens = NowPlayingScreen.entries
    val initialPage = Preferences.nowPlayingScreen.ordinal.coerceIn(0, screens.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { screens.size }
    )

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(context)
    )
    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
    val nextSong by playerViewModel.nextSongFlow.collectAsStateWithLifecycle()
    val queueSongs by playerViewModel.queueFlow.collectAsStateWithLifecycle()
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

    LaunchedEffect(pagerState.currentPage) {
        view.performHapticFeedback()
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

        val resources = LocalResources.current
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
                    waveformPreview = waveformPreview,
                    formFactor = previewFormFactor,
                    currentSong = currentSong,
                    nextSong = nextSong,
                    queueSongs = queueSongs,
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
 * faithfully matching AudioDeck's portrait, landscape, and tablet player layouts.
 */
@Composable
private fun NowPlayingStyleLivePreview(
    screen: NowPlayingScreen,
    schemeMode: PlayerColorSchemeMode,
    selectedTransition: PlayerTransition,
    transitionPreviewTick: Int,
    roundAlbumCover: Boolean,
    waveformPreview: MiniWaveformPreviewData,
    formFactor: PreviewFormFactor,
    currentSong: Song,
    nextSong: Song,
    queueSongs: List<Song>,
    extraInfo: String?,
    isPlaying: Boolean,
    paletteColor: PaletteColor?,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appThemeScheme = remember(context) { PlayerColorScheme.themeColorScheme(context) }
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

    val songTitle = currentSong.title.takeIf { currentSong != Song.emptySong && it.isNotBlank() }
        ?: "Midnight Echoes"
    val songArtist = currentSong.artistName.takeIf { currentSong != Song.emptySong && it.isNotBlank() }
        ?: "AudioDeck"
    val nextTrackLabel = nextSong.title.takeIf { nextSong != Song.emptySong && it.isNotBlank() }
        ?.let { "Next: $it" }
        ?: "Next: Up Next"
    val infoLabel = extraInfo?.takeIf { it.isNotBlank() } ?: "FLAC • 44.1 kHz"
    val artworkModel: Any? = currentSong.takeIf { it != Song.emptySong }
    val nextArtworkModel: Any? = nextSong.takeIf { it != Song.emptySong }
    val coverShape: Shape = if (roundAlbumCover) CircleShape else RoundedCornerShape(8.dp)
    val playIconRes = if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
    val isCompactVertical = formFactor == PreviewFormFactor.LandscapePhone
    val isSideBySide = formFactor != PreviewFormFactor.PortraitPhone

    // Match AbsPlayerFragment.applyShadow() gradient direction per style
    val screenBackgroundBrush = when {
        !isGradient -> null
        screen == NowPlayingScreen.Simple -> Brush.verticalGradient(colors = listOf(primaryColor, surfaceColor))
        else -> Brush.verticalGradient(colors = listOf(surfaceColor, primaryColor))
    }
    val screenBackgroundModifier = if (screenBackgroundBrush != null) {
        Modifier.background(screenBackgroundBrush)
    } else {
        Modifier.background(surfaceColor)
    }

    // Contrast colors for controls sitting on bottom (or top in Simple) gradient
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
                // Full-bleed edge-to-edge album art with floating rounded card anchored at bottom
                Box(modifier = Modifier.fillMaxSize()) {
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
                    val cardMargin = if (formFactor == PreviewFormFactor.Tablet) 10.dp else 6.dp
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.7f)),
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
                                    vertical = if (isCompactVertical) 5.dp else 7.dp
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isCompactVertical) 3.dp else 5.dp)
                        ) {
                            MiniTitleWithSideActions(
                                title = songTitle,
                                artist = songArtist,
                                contentColor = primaryColor,
                                compact = isCompactVertical
                            )
                            MiniWaveformWithTimes(
                                waveformPreview = waveformPreview,
                                accent = primaryColor,
                                textColor = primaryColor,
                                compact = isCompactVertical
                            )
                            MiniFiveButtonTransportRow(
                                buttonBg = primaryColor,
                                buttonFg = surfaceColor,
                                playIconRes = playIconRes,
                                compact = isCompactVertical
                            )
                            MiniExtraInfoText(
                                text = infoLabel,
                                color = primaryColor
                            )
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

            NowPlayingScreen.Classic -> {
                if (formFactor == PreviewFormFactor.LandscapePhone) {
                    // layout-land/fragment_classic_player.xml: cover left + controls right + full-width bottom toolbar
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(screenBackgroundModifier)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(start = 8.dp, end = 8.dp, top = 6.dp),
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
                                nextTrackLabel = nextTrackLabel,
                                infoLabel = infoLabel,
                                playIconRes = playIconRes,
                                waveformPreview = waveformPreview,
                                topColor = primaryColor,
                                accentColor = lowerContentColor,
                                onAccentColor = lowerOnContentColor,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        MiniBottomToolbar(
                            iconColor = lowerContentColor,
                            compact = true
                        )
                    }
                } else {
                    // Portrait phone & sw600dp tablet: stacked top rounded cover -> waveform -> title/artist -> next pill -> info -> 5 controls -> bottom toolbar
                    val compactControls = formFactor == PreviewFormFactor.Tablet
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(screenBackgroundModifier),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(
                                    horizontal = if (compactControls) 12.dp else 12.dp,
                                    vertical = if (compactControls) 6.dp else 8.dp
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
                                    .fillMaxHeight()
                                    .aspectRatio(1f)
                            )
                        }
                        MiniClassicControlsColumn(
                            songTitle = songTitle,
                            songArtist = songArtist,
                            nextTrackLabel = nextTrackLabel,
                            infoLabel = infoLabel,
                            playIconRes = playIconRes,
                            waveformPreview = waveformPreview,
                            topColor = lowerContentColor,
                            accentColor = lowerContentColor,
                            onAccentColor = lowerOnContentColor,
                            compact = compactControls,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = if (compactControls) 2.dp else 4.dp)
                        )
                        MiniBottomToolbar(
                            iconColor = lowerContentColor,
                            compact = compactControls
                        )
                    }
                }
            }

            NowPlayingScreen.Compact -> {
                // Partial-height bottom sheet floating over the library song list, with album art + Compact controls
                val headingColor = if (isGradient && isSideBySide) primaryColor else lowerContentColor
                val sheetHeightFraction = when (formFactor) {
                    PreviewFormFactor.PortraitPhone -> 0.74f
                    PreviewFormFactor.LandscapePhone -> 0.66f
                    PreviewFormFactor.Tablet -> 0.62f
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    MiniSongListBackdrop(
                        songs = queueSongs,
                        appSurface = appThemeScheme.surface,
                        appPrimary = appThemeScheme.primary,
                        showNavRail = formFactor == PreviewFormFactor.Tablet,
                        compact = isCompactVertical
                    )
                    MiniPartialSheetContainer(
                        sheetBackgroundColor = surfaceColor,
                        sheetBackgroundBrush = screenBackgroundBrush,
                        topBorderColor = primaryColor.copy(
                            alpha = if (schemeMode == PlayerColorSchemeMode.AppTheme) 0.42f else 0.22f
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(sheetHeightFraction)
                    ) {
                        if (isSideBySide) {
                            // Tablet & landscape: bottom sheet with rounded 1:1 cover on left + Compact controls on right
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
                                MiniCompactFullControlsColumn(
                                    songTitle = songTitle,
                                    songArtist = songArtist,
                                    nextTrackLabel = nextTrackLabel,
                                    infoLabel = infoLabel,
                                    playIconRes = playIconRes,
                                    waveformPreview = waveformPreview,
                                    headingColor = headingColor,
                                    controlsBg = lowerContentColor,
                                    controlsFg = lowerOnContentColor,
                                    compact = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        } else {
                            // Portrait phone: bottom sheet over song list with rounded 1:1 album cover on top + Compact controls below
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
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
                                MiniCompactFullControlsColumn(
                                    songTitle = songTitle,
                                    songArtist = songArtist,
                                    nextTrackLabel = nextTrackLabel,
                                    infoLabel = infoLabel,
                                    playIconRes = playIconRes,
                                    waveformPreview = waveformPreview,
                                    headingColor = headingColor,
                                    controlsBg = lowerContentColor,
                                    controlsFg = lowerOnContentColor,
                                    compact = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            NowPlayingScreen.Full -> {
                if (isSideBySide) {
                    // layout-land & layout-sw600dp: 50/50 split — edge-to-edge full-bleed art left, controls right
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfaceColor)
                    ) {
                        MiniTransitionArtwork(
                            currentModel = artworkModel,
                            nextModel = nextArtworkModel,
                            transition = selectedTransition,
                            triggerTick = transitionPreviewTick,
                            accentColor = primaryColor,
                            surfaceColor = surfaceColor,
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        MiniCompactFullControlsColumn(
                            songTitle = songTitle,
                            songArtist = songArtist,
                            nextTrackLabel = nextTrackLabel,
                            infoLabel = infoLabel,
                            playIconRes = playIconRes,
                            waveformPreview = waveformPreview,
                            headingColor = primaryColor,
                            controlsBg = primaryColor,
                            controlsFg = surfaceColor,
                            compact = isCompactVertical,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    // Portrait phone: full-bleed edge-to-edge art on top (zero corner radius), themed controls panel below
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfaceColor)
                    ) {
                        MiniTransitionArtwork(
                            currentModel = artworkModel,
                            nextModel = nextArtworkModel,
                            transition = selectedTransition,
                            triggerTick = transitionPreviewTick,
                            accentColor = primaryColor,
                            surfaceColor = surfaceColor,
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        MiniCompactFullControlsColumn(
                            songTitle = songTitle,
                            songArtist = songArtist,
                            nextTrackLabel = nextTrackLabel,
                            infoLabel = infoLabel,
                            playIconRes = playIconRes,
                            waveformPreview = waveformPreview,
                            headingColor = primaryColor,
                            controlsBg = primaryColor,
                            controlsFg = surfaceColor,
                            compact = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 7.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            NowPlayingScreen.Simple -> {
                // Partial-height bottom sheet floating over the library song list, with Simple controls + album art
                // In Simple + VibrantGradient, gradient goes TOP(primary) -> BOTTOM(surface)
                val simpleTopContent = if (isGradient) surfaceColor else primaryColor
                val simpleTopOnContent = if (isGradient) primaryColor else surfaceColor
                val sheetHeightFraction = when (formFactor) {
                    PreviewFormFactor.PortraitPhone -> 0.74f
                    PreviewFormFactor.LandscapePhone -> 0.64f
                    PreviewFormFactor.Tablet -> 0.60f
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    MiniSongListBackdrop(
                        songs = queueSongs,
                        appSurface = appThemeScheme.surface,
                        appPrimary = appThemeScheme.primary,
                        showNavRail = formFactor == PreviewFormFactor.Tablet,
                        compact = isCompactVertical
                    )
                    MiniPartialSheetContainer(
                        sheetBackgroundColor = surfaceColor,
                        sheetBackgroundBrush = screenBackgroundBrush,
                        topBorderColor = if (isGradient) {
                            surfaceColor.copy(alpha = 0.24f)
                        } else {
                            primaryColor.copy(
                                alpha = if (schemeMode == PlayerColorSchemeMode.AppTheme) 0.42f else 0.22f
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(sheetHeightFraction)
                    ) {
                        if (isSideBySide) {
                            // Tablet & landscape: bottom sheet with rounded 1:1 cover on left + Simple controls, Next pill, toolbar on right
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MiniSimpleControlsColumn(
                                        songTitle = songTitle,
                                        songArtist = songArtist,
                                        infoLabel = infoLabel,
                                        waveformPreview = waveformPreview,
                                        contentColor = simpleTopContent,
                                        onContentColor = simpleTopOnContent,
                                        compact = true
                                    )
                                    MiniNextSongPill(
                                        text = nextTrackLabel,
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor,
                                        compact = true
                                    )
                                    MiniBottomToolbar(
                                        iconColor = primaryColor,
                                        compact = true
                                    )
                                }
                            }
                        } else {
                            // Portrait phone: bottom sheet over song list (TOP controls -> MIDDLE 1:1 rounded album cover -> Next pill -> bottom toolbar)
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                MiniSimpleControlsColumn(
                                    songTitle = songTitle,
                                    songArtist = songArtist,
                                    infoLabel = infoLabel,
                                    waveformPreview = waveformPreview,
                                    contentColor = simpleTopContent,
                                    onContentColor = simpleTopOnContent,
                                    compact = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 2.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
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
                                MiniNextSongPill(
                                    text = nextTrackLabel,
                                    containerColor = primaryColor,
                                    contentColor = surfaceColor,
                                    compact = true,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                MiniBottomToolbar(
                                    iconColor = primaryColor,
                                    compact = true
                                )
                            }
                        }
                    }
                }
            }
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

/**
 * Top-rounded partial-height sheet container mirroring `AbsPlayerFragment.applyPartialSheetBackground`:
 * uses a curved top-edge hairline border so the sheet remains clearly separated from the
 * underlying song list even when both share the exact same App Theme surface color.
 */
@Composable
private fun MiniPartialSheetContainer(
    sheetBackgroundColor: Color,
    sheetBackgroundBrush: Brush?,
    topBorderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val sheetShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
    val fillModifier = if (sheetBackgroundBrush != null) {
        Modifier.background(sheetBackgroundBrush)
    } else {
        Modifier.background(sheetBackgroundColor)
    }
    Box(
        modifier = modifier
            .clip(sheetShape)
            .background(topBorderColor)
            .padding(top = 1.5.dp)
            .clip(sheetShape)
            .then(fillModifier)
    ) {
        content()
    }
}

/**
 * Miniature library song list rendered behind half-height [NowPlayingScreen.Compact] and
 * [NowPlayingScreen.Simple] bottom sheets to convey their partial-screen height.
 */
@Composable
private fun MiniSongListBackdrop(
    songs: List<Song>,
    appSurface: Color,
    appPrimary: Color,
    showNavRail: Boolean,
    compact: Boolean
) {
    val previewSongs = remember(songs) { songs.take(7) }
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(appSurface)
    ) {
        if (showNavRail) {
            Column(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight()
                    .background(appPrimary.copy(alpha = 0.08f))
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    R.drawable.ic_music_note_24dp,
                    R.drawable.ic_album_24dp,
                    R.drawable.ic_artist_24dp,
                    R.drawable.ic_playlist_play_24dp
                ).forEachIndexed { idx, iconRes ->
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(if (idx == 0) appPrimary.copy(alpha = 0.22f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = appPrimary.copy(alpha = if (idx == 0) 0.9f else 0.45f),
                            modifier = Modifier.size(8.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            // Miniature Songs screen header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.songs_label),
                    color = appPrimary,
                    fontSize = if (compact) 7.sp else 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search_24dp),
                        contentDescription = null,
                        tint = appPrimary.copy(alpha = 0.7f),
                        modifier = Modifier.size(if (compact) 7.5.dp else 8.5.dp)
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = null,
                        tint = appPrimary.copy(alpha = 0.7f),
                        modifier = Modifier.size(if (compact) 7.5.dp else 8.5.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(appPrimary.copy(alpha = 0.12f))
            )

            // Song rows (live queue tracks when available, otherwise clean placeholder tracks)
            val rowThumbSize = if (compact) 14.dp else 18.dp
            val rowSpacing = if (compact) 3.dp else 5.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = if (compact) 3.dp else 5.dp),
                verticalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                val itemCount = if (previewSongs.isNotEmpty()) previewSongs.size else 6
                repeat(itemCount) { index ->
                    val song = previewSongs.getOrNull(index)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (song != null) {
                            MediaImage(
                                model = song,
                                modifier = Modifier
                                    .size(rowThumbSize)
                                    .clip(RoundedCornerShape(3.5.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    color = appPrimary.copy(alpha = 0.88f),
                                    fontSize = if (compact) 5.5.sp else 6.5.sp,
                                    lineHeight = if (compact) 6.5.sp else 7.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artistName,
                                    color = appPrimary.copy(alpha = 0.55f),
                                    fontSize = if (compact) 4.5.sp else 5.sp,
                                    lineHeight = if (compact) 5.5.sp else 6.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(rowThumbSize)
                                    .clip(RoundedCornerShape(3.5.dp))
                                    .background(appPrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_music_note_24dp),
                                    contentDescription = null,
                                    tint = appPrimary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(rowThumbSize * 0.55f)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (index % 2 == 0) 0.78f else 0.62f)
                                        .height(if (compact) 3.5.dp else 4.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(appPrimary.copy(alpha = 0.28f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (index % 2 == 0) 0.48f else 0.40f)
                                        .height(if (compact) 2.5.dp else 3.dp)
                                        .clip(RoundedCornerShape(1.5.dp))
                                        .background(appPrimary.copy(alpha = 0.16f))
                                )
                            }
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_more_vert_24dp),
                            contentDescription = null,
                            tint = appPrimary.copy(alpha = 0.4f),
                            modifier = Modifier.size(if (compact) 6.dp else 7.dp)
                        )
                    }
                }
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
    color: Color
) {
    Text(
        text = text,
        color = color.copy(alpha = 0.72f),
        fontSize = 5.5.sp,
        lineHeight = 6.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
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
private fun MiniCompactFullControlsColumn(
    songTitle: String,
    songArtist: String,
    nextTrackLabel: String,
    infoLabel: String,
    playIconRes: Int,
    waveformPreview: MiniWaveformPreviewData,
    headingColor: Color,
    controlsBg: Color,
    controlsFg: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
        ) {
            MiniTitleWithSideActions(
                title = songTitle,
                artist = songArtist,
                contentColor = headingColor,
                compact = compact
            )
            MiniWaveformWithTimes(
                waveformPreview = waveformPreview,
                accent = controlsBg,
                textColor = controlsBg,
                compact = compact
            )
            MiniFiveButtonTransportRow(
                buttonBg = controlsBg,
                buttonFg = controlsFg,
                playIconRes = playIconRes,
                compact = compact
            )
            MiniExtraInfoText(
                text = infoLabel,
                color = controlsBg
            )
            MiniNextSongPill(
                text = nextTrackLabel,
                containerColor = controlsBg,
                contentColor = controlsFg,
                compact = compact
            )
        }
        // Bottom 3-icon bar unique to Compact & Full (Sound, Style, Sleep Timer)
        val iconSize = if (compact) 8.dp else 9.5.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (compact) 2.dp else 4.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_volume_up_24dp),
                contentDescription = null,
                tint = controlsBg,
                modifier = Modifier.size(iconSize)
            )
            Icon(
                painter = painterResource(R.drawable.ic_settings_applications_24dp),
                contentDescription = null,
                tint = controlsBg,
                modifier = Modifier.size(iconSize)
            )
            Icon(
                painter = painterResource(R.drawable.ic_timer_24dp),
                contentDescription = null,
                tint = controlsBg,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun MiniClassicControlsColumn(
    songTitle: String,
    songArtist: String,
    nextTrackLabel: String,
    infoLabel: String,
    playIconRes: Int,
    waveformPreview: MiniWaveformPreviewData,
    topColor: Color,
    accentColor: Color,
    onAccentColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    // Classic places waveform ABOVE title/artist, followed by Next pill, extra info, and 5 transport buttons
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp)
    ) {
        MiniWaveformWithTimes(
            waveformPreview = waveformPreview,
            accent = topColor,
            textColor = topColor,
            compact = compact
        )
        Text(
            text = songTitle,
            color = accentColor,
            fontSize = if (compact) 7.5.sp else 8.5.sp,
            lineHeight = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = songArtist,
            color = accentColor.copy(alpha = 0.78f),
            fontSize = if (compact) 6.sp else 6.5.sp,
            lineHeight = if (compact) 7.sp else 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        MiniNextSongPill(
            text = nextTrackLabel,
            containerColor = accentColor,
            contentColor = onAccentColor,
            compact = compact
        )
        MiniExtraInfoText(
            text = infoLabel,
            color = accentColor
        )
        MiniFiveButtonTransportRow(
            buttonBg = accentColor,
            buttonFg = onAccentColor,
            playIconRes = playIconRes,
            compact = compact
        )
    }
}

@Composable
private fun MiniSimpleControlsColumn(
    songTitle: String,
    songArtist: String,
    infoLabel: String,
    waveformPreview: MiniWaveformPreviewData,
    contentColor: Color,
    onContentColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    // Simple has Title, Artist, Info, Waveform, and ONLY Repeat + Shuffle buttons (no play/skip buttons)
    val btnSize = if (compact) 11.dp else 13.dp
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 3.5.dp)
    ) {
        Text(
            text = songTitle,
            color = contentColor,
            fontSize = if (compact) 7.5.sp else 8.5.sp,
            lineHeight = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = songArtist,
            color = contentColor.copy(alpha = 0.78f),
            fontSize = if (compact) 6.sp else 6.5.sp,
            lineHeight = if (compact) 7.sp else 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        MiniExtraInfoText(
            text = infoLabel,
            color = contentColor
        )
        MiniWaveformWithTimes(
            waveformPreview = waveformPreview,
            accent = contentColor,
            textColor = contentColor,
            compact = compact
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniCircleIconButton(
                iconRes = R.drawable.ic_repeat_24dp,
                containerColor = contentColor,
                iconTint = onContentColor.copy(alpha = 0.75f),
                buttonSize = btnSize,
                iconSize = btnSize * 0.58f
            )
            MiniCircleIconButton(
                iconRes = R.drawable.ic_shuffle_24dp,
                containerColor = contentColor,
                iconTint = onContentColor.copy(alpha = 0.75f),
                buttonSize = btnSize,
                iconSize = btnSize * 0.58f
            )
        }
    }
}

@Composable
private fun MiniBottomToolbar(
    iconColor: Color,
    compact: Boolean
) {
    val iconSize = if (compact) 8.dp else 9.5.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = if (compact) 3.dp else 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_volume_up_24dp),
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(iconSize)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_favorite_outline_24dp),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(iconSize)
            )
            Icon(
                painter = painterResource(R.drawable.ic_timer_24dp),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(iconSize)
            )
            Icon(
                painter = painterResource(R.drawable.ic_more_vert_24dp),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(iconSize)
            )
        }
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
            OutlinedCard(
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 0.dp,
                    color = if (isSelected) playerColorScheme.surface else Color.Transparent
                ),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) playerColorScheme.primary else playerColorScheme.primary.copy(alpha = 0.2f)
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
