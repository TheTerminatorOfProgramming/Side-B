/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.player.styles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.UiEffectSurface
import com.ttop.audiodeck.ui.component.compose.player.ComposeAlbumCoverPager
import com.ttop.audiodeck.ui.component.compose.player.HoldableSkipIconButton
import com.ttop.audiodeck.ui.component.compose.player.PlayerActions
import com.ttop.audiodeck.ui.component.compose.player.PlayerExtraInfoText
import com.ttop.audiodeck.ui.component.compose.player.PlayerMarqueeText
import com.ttop.audiodeck.ui.component.compose.player.PlayerTopActionBar
import com.ttop.audiodeck.ui.component.compose.player.PlayerUiState
import com.ttop.audiodeck.ui.component.compose.player.PlayerWaveformSection
import com.ttop.audiodeck.ui.component.compose.player.rememberSkipButtonAvailability
import com.ttop.audiodeck.ui.component.compose.player.rememberAnimatedSchemeColor
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.theme.LocalUiEffect

/**
 * Bottom-oriented full-bleed poster player: edge-to-edge artwork dissolves seamlessly into the
 * lower surface via a multi-stop gradient with zero card boxes and zero top controls.
 */
@Composable
fun FadePlayerScreen(
    state: PlayerUiState,
    actions: PlayerActions,
    lyricsViewModel: LyricsViewModel,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    val isLargeScreen = resources.isTablet || state.hasSideQueue
    val isCompact = resources.isLandscape && !resources.isTablet
    val isGradient = state.colorScheme.mode == PlayerColorSchemeMode.VibrantGradient

    val surfaceColor = rememberAnimatedSchemeColor(state.colorScheme.surface)
    val primaryColor = rememberAnimatedSchemeColor(state.colorScheme.primary)
    val contentColor = if (isGradient) state.colorScheme.surface else state.colorScheme.primary
    val onContentColor = if (isGradient) state.colorScheme.primary else state.colorScheme.surface

    val lowerBgModifier = if (isGradient) {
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

    val isMusicVideoActive = state.showMusicVideo && !state.isLyricsVisible
    val view = LocalView.current

    if (isLargeScreen) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(surfaceColor)
        ) {
            val density = LocalDensity.current
            val queueOverlayInsets = computeCardSideQueueOverlayInsets(
                containerWidthDp = maxWidth.value,
                containerHeightDp = maxHeight.value,
                position = state.sideQueueOverlayPosition,
                progress = state.sideQueueOverlayProgress
            )
            val queueContentPadding = queueOverlayInsets.toPaddingValues()

            if (isMusicVideoActive) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(queueContentPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlayerTopActionBar(
                            showMediaModeSelector = state.isMusicVideoEnabled,
                            showMusicVideo = state.showMusicVideo,
                            onSelectMusicVideo = actions.onSetShowMusicVideo,
                            onOpenTrivia = actions.onOpenTrivia,
                            containerColor = surfaceColor.copy(alpha = 0.90f),
                            activeContainerColor = primaryColor,
                            activeContentColor = surfaceColor,
                            inactiveContentColor = primaryColor.copy(alpha = 0.80f),
                            showTriviaButton = state.showTriviaButton,
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.displayCutout)
                                .padding(top = 10.dp, bottom = 4.dp)
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            ComposeAlbumCoverPager(
                                state = state,
                                actions = actions,
                                lyricsViewModel = lyricsViewModel,
                                fullBleed = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(lowerBgModifier)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .windowInsetsPadding(
                                WindowInsets.displayCutout.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                )
                            )
                            .padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 12.dp)
                    ) {
                        val uiEffect = LocalUiEffect.current
                        val bottomBarHeight = 46.dp
                        val capsuleFill = contentColor.copy(alpha = 0.12f)
                        val capsuleBase = if (uiEffect.isEnabled) lerp(onContentColor, contentColor, 0.12f) else capsuleFill
                        val capsuleBorder = BorderStroke(0.8.dp, contentColor.copy(alpha = 0.22f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UiEffectSurface(
                                shape = CircleShape,
                                baseColor = capsuleBase,
                                accentColor = contentColor,
                                defaultBorder = capsuleBorder,
                                cornerRadiusHintDp = bottomBarHeight / 2f,
                                onClick = {
                                    view.performHapticFeedback()
                                    actions.onOpenOverflowMenu()
                                },
                                modifier = Modifier.size(bottomBarHeight)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                                        contentDescription = stringResource(R.string.menu_label),
                                        tint = contentColor,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                var bottomDeckHeightPx by remember { mutableIntStateOf(0) }
                val bottomDeckInsetDp = with(density) { bottomDeckHeightPx.toDp() }
                val backdropState = rememberUiEffectBackdropState()
                val hasQueueBlurOverlay = state.sideQueueOverlayProgress > 0.001f

                CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
                    ComposeAlbumCoverPager(
                        state = state,
                        actions = actions,
                        lyricsViewModel = lyricsViewModel,
                        fullBleed = true,
                        lyricsBottomPadding = bottomDeckInsetDp,
                        overlayContentPadding = queueContentPadding,
                        modifier = Modifier
                            .fillMaxSize()
                            .uiEffectBackdropSource(
                                state = backdropState,
                                forceRecord = hasQueueBlurOverlay
                            )
                    )

                    if (hasQueueBlurOverlay) {
                        CardSideQueueBlurBackdrop(
                            sourceLayer = backdropState.sourceLayer,
                            containerWidthPx = constraints.maxWidth.toFloat(),
                            containerHeightPx = constraints.maxHeight.toFloat(),
                            position = state.sideQueueOverlayPosition,
                            progress = state.sideQueueOverlayProgress,
                            surfaceColor = surfaceColor,
                            modifier = Modifier.align(AbsoluteAlignment.TopLeft)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(queueContentPadding)
                    ) {
                        if (queueOverlayInsets.topDp <= 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(76.dp)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            0f to if (state.isTopArtworkLight) {
                                                Color.White.copy(alpha = 0.28f)
                                            } else {
                                                Color.Black.copy(alpha = 0.32f)
                                            },
                                            1f to Color.Transparent
                                        )
                                    )
                            )
                        }

                        if (!state.isLyricsVisible) {
                            PlayerTopActionBar(
                                showMediaModeSelector = state.isMusicVideoEnabled,
                                showMusicVideo = state.showMusicVideo,
                                onSelectMusicVideo = actions.onSetShowMusicVideo,
                                onOpenTrivia = actions.onOpenTrivia,
                                containerColor = surfaceColor.copy(alpha = 0.86f),
                                activeContainerColor = primaryColor,
                                activeContentColor = surfaceColor,
                                inactiveContentColor = primaryColor.copy(alpha = 0.80f),
                                border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.35f)),
                                showTriviaButton = state.showTriviaButton,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .windowInsetsPadding(
                                        WindowInsets.displayCutout.only(
                                            WindowInsetsSides.Horizontal + WindowInsetsSides.Top
                                        )
                                    )
                                    .padding(top = 10.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            if (!state.isLyricsVisible) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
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

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { bottomDeckHeightPx = it.height }
                                    .then(lowerBgModifier)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .windowInsetsPadding(
                                        WindowInsets.displayCutout.only(
                                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                        )
                                    )
                                    .padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 12.dp)
                            ) {
                                FadeBottomDeck(
                                    state = state,
                                    actions = actions,
                                    contentColor = contentColor,
                                    onContentColor = onContentColor,
                                    compact = false
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isMusicVideoActive) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlayerTopActionBar(
                        showMediaModeSelector = state.isMusicVideoEnabled,
                        showMusicVideo = state.showMusicVideo,
                        onSelectMusicVideo = actions.onSetShowMusicVideo,
                        onOpenTrivia = actions.onOpenTrivia,
                        containerColor = surfaceColor.copy(alpha = 0.90f),
                        activeContainerColor = primaryColor,
                        activeContentColor = surfaceColor,
                        inactiveContentColor = primaryColor.copy(alpha = 0.80f),
                        showTriviaButton = state.showTriviaButton,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.displayCutout)
                            .padding(top = 10.dp, bottom = 4.dp)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        ComposeAlbumCoverPager(
                            state = state,
                            actions = actions,
                            lyricsViewModel = lyricsViewModel,
                            fullBleed = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ComposeAlbumCoverPager(
                        state = state,
                        actions = actions,
                        lyricsViewModel = lyricsViewModel,
                        fullBleed = true,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!state.isLyricsVisible) {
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
                            .height(if (isCompact) 48.dp else 76.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    0f to if (state.isTopArtworkLight) {
                                        Color.White.copy(alpha = 0.28f)
                                    } else {
                                        Color.Black.copy(alpha = 0.32f)
                                    },
                                    1f to Color.Transparent
                                )
                            )
                    )

                    if (!state.isLyricsVisible) {
                        PlayerTopActionBar(
                            showMediaModeSelector = state.isMusicVideoEnabled,
                            showMusicVideo = state.showMusicVideo,
                            onSelectMusicVideo = actions.onSetShowMusicVideo,
                            onOpenTrivia = actions.onOpenTrivia,
                            containerColor = surfaceColor.copy(alpha = 0.86f),
                            activeContainerColor = primaryColor,
                            activeContentColor = surfaceColor,
                            inactiveContentColor = primaryColor.copy(alpha = 0.80f),
                            border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.35f)),
                            showTriviaButton = state.showTriviaButton,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.displayCutout)
                                .padding(top = 10.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(lowerBgModifier)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(
                        start = 22.dp,
                        end = 22.dp,
                        top = 4.dp,
                        bottom = if (isCompact) 8.dp else 12.dp
                    )
            ) {
                if (isMusicVideoActive) {
                    val uiEffect = LocalUiEffect.current
                    val bottomBarHeight = if (isCompact) 40.dp else 46.dp
                    val capsuleFill = contentColor.copy(alpha = 0.12f)
                    val capsuleBase = if (uiEffect.isEnabled) lerp(onContentColor, contentColor, 0.12f) else capsuleFill
                    val capsuleBorder = BorderStroke(0.8.dp, contentColor.copy(alpha = 0.22f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UiEffectSurface(
                            shape = CircleShape,
                            baseColor = capsuleBase,
                            accentColor = contentColor,
                            defaultBorder = capsuleBorder,
                            cornerRadiusHintDp = bottomBarHeight / 2f,
                            onClick = {
                                view.performHapticFeedback()
                                actions.onOpenOverflowMenu()
                            },
                            modifier = Modifier.size(bottomBarHeight)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                                    contentDescription = stringResource(R.string.menu_label),
                                    tint = contentColor,
                                    modifier = Modifier.size(if (isCompact) 19.dp else 21.dp)
                                )
                            }
                        }
                    }
                } else {
                    FadeBottomDeck(
                        state = state,
                        actions = actions,
                        contentColor = contentColor,
                        onContentColor = onContentColor,
                        compact = isCompact
                    )
                }
            }
        }
    }
}

@Composable
private fun FadeBottomDeck(
    state: PlayerUiState,
    actions: PlayerActions,
    contentColor: Color,
    onContentColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val marquee = state.enableScrollingText && state.isPanelExpanded
    val skipAvailability = rememberSkipButtonAvailability(state)
    val repeatIconRes = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
        R.drawable.ic_repeat_one_24dp
    } else {
        R.drawable.ic_repeat_24dp
    }
    val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
    val playIconRes = if (state.isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Bottom
    ) {
        PlayerMarqueeText(
            text = state.currentSong.title,
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = contentColor,
            enableMarquee = marquee,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(2.dp))

        PlayerMarqueeText(
            text = state.artistLabel,
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor.copy(alpha = 0.78f),
            enableMarquee = marquee,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isExtraInfoEnabled && !state.extraInfo.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            PlayerExtraInfoText(
                extraInfo = state.extraInfo,
                visible = true,
                color = contentColor.copy(alpha = 0.65f),
                enableMarquee = marquee,
                onLongClick = actions.onOpenExtraInfoDialog,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(if (compact) 10.dp else 14.dp))

        PlayerWaveformSection(
            state = state,
            onSeekTo = actions.onSeekTo,
            accentColor = contentColor,
            timeColor = contentColor,
            waveformHeight = if (compact) 42.dp else 52.dp,
            timestampsBelow = true
        )

        Spacer(Modifier.height(if (compact) 10.dp else 16.dp))

        // Borderless secondary controls flanking a single bold filled Play/Pause button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    view.performHapticFeedback()
                    actions.onCycleRepeatMode()
                }
            ) {
                Icon(
                    painter = painterResource(repeatIconRes),
                    contentDescription = stringResource(R.string.action_cycle_repeat),
                    tint = if (repeatActive) contentColor else contentColor.copy(alpha = 0.42f),
                    modifier = Modifier.size(24.dp)
                )
            }

            HoldableSkipIconButton(
                iconRes = R.drawable.ic_previous_24dp,
                contentDescription = stringResource(R.string.action_previous),
                enabled = skipAvailability.canSkipPrevious,
                containerColor = Color.Transparent,
                contentColor = contentColor,
                onTap = actions.onSeekToPrevious,
                onHoldTick = actions.onSeekBackward,
                buttonSize = if (compact) 44.dp else 48.dp,
                iconSize = if (compact) 30.dp else 34.dp
            )

            UiEffectSurface(
                shape = CircleShape,
                baseColor = contentColor,
                accentColor = contentColor,
                cornerRadiusHintDp = if (compact) 29.dp else 34.dp,
                isAccentFilled = true,
                onClick = {
                    view.performHapticFeedback()
                    actions.onTogglePlayPause()
                },
                modifier = Modifier.size(if (compact) 58.dp else 68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(playIconRes),
                        contentDescription = stringResource(R.string.action_play_pause),
                        tint = onContentColor,
                        modifier = Modifier.size(if (compact) 32.dp else 38.dp)
                    )
                }
            }

            HoldableSkipIconButton(
                iconRes = R.drawable.ic_next_24dp,
                contentDescription = stringResource(R.string.action_next),
                enabled = skipAvailability.canSkipNext,
                containerColor = Color.Transparent,
                contentColor = contentColor,
                onTap = actions.onSeekToNext,
                onHoldTick = actions.onSeekForward,
                buttonSize = if (compact) 44.dp else 48.dp,
                iconSize = if (compact) 30.dp else 34.dp
            )

            IconButton(
                onClick = {
                    view.performHapticFeedback()
                    actions.onToggleShuffleMode()
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_shuffle_24dp),
                    contentDescription = stringResource(R.string.action_toggle_shuffle),
                    tint = if (state.shuffleModeEnabled) contentColor else contentColor.copy(alpha = 0.42f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(Modifier.height(if (compact) 10.dp else 16.dp))

        // Clean symmetrical editorial bottom bar: circular Favorite, wide Up Next capsule, circular More
        val uiEffect = LocalUiEffect.current
        val bottomBarHeight = if (compact) 40.dp else 46.dp
        val capsuleFill = contentColor.copy(alpha = 0.12f)
        val capsuleBase = if (uiEffect.isEnabled) lerp(onContentColor, contentColor, 0.12f) else capsuleFill
        val capsuleBorder = BorderStroke(0.8.dp, contentColor.copy(alpha = 0.22f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            UiEffectSurface(
                shape = CircleShape,
                baseColor = if (state.isFavorite) contentColor else capsuleBase,
                accentColor = contentColor,
                defaultBorder = if (state.isFavorite) null else capsuleBorder,
                cornerRadiusHintDp = bottomBarHeight / 2f,
                isAccentFilled = state.isFavorite,
                onClick = {
                    view.performHapticFeedback()
                    actions.onToggleFavorite()
                },
                modifier = Modifier.size(bottomBarHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (state.isFavorite) {
                                R.drawable.ic_favorite_24dp
                            } else {
                                R.drawable.ic_favorite_outline_24dp
                            }
                        ),
                        contentDescription = stringResource(
                            if (state.isFavorite) {
                                R.string.action_remove_from_favorites
                            } else {
                                R.string.action_add_to_favorites
                            }
                        ),
                        tint = if (state.isFavorite) onContentColor else contentColor,
                        modifier = Modifier.size(if (compact) 19.dp else 21.dp)
                    )
                }
            }

            if (!state.hideQueueButton) {
                UiEffectSurface(
                    shape = CircleShape,
                    baseColor = capsuleBase,
                    accentColor = contentColor,
                    defaultBorder = capsuleBorder,
                    cornerRadiusHintDp = bottomBarHeight / 2f,
                    onClick = {
                        view.performHapticFeedback()
                        actions.onOpenQueue()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(bottomBarHeight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_queue_music_24dp),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                        )
                        Text(
                            text = state.nextSongLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = if (compact) 12.sp else 13.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (marquee) Modifier.basicMarquee() else Modifier
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            UiEffectSurface(
                shape = CircleShape,
                baseColor = capsuleBase,
                accentColor = contentColor,
                defaultBorder = capsuleBorder,
                cornerRadiusHintDp = bottomBarHeight / 2f,
                onClick = {
                    view.performHapticFeedback()
                    actions.onOpenOverflowMenu()
                },
                modifier = Modifier.size(bottomBarHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = stringResource(R.string.menu_label),
                        tint = contentColor,
                        modifier = Modifier.size(if (compact) 19.dp else 21.dp)
                    )
                }
            }
        }
    }
}
