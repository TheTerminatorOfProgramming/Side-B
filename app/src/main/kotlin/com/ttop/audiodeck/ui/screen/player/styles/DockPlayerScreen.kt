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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.action.NowPlayingAction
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
import com.ttop.audiodeck.ui.component.compose.player.PlayerNextSongPill
import com.ttop.audiodeck.ui.component.compose.player.PlayerTopActionBar
import com.ttop.audiodeck.ui.component.compose.player.PlayerUiState
import com.ttop.audiodeck.ui.component.compose.player.PlayerWaveformSection
import com.ttop.audiodeck.ui.component.compose.player.computeSkipButtonAvailability
import com.ttop.audiodeck.ui.component.compose.player.rememberAnimatedSchemeColor
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.theme.LocalUiEffect

/**
 * Bottom-oriented Dock player: unobstructed 1:1 album artwork over an expressive backdrop above a
 * flush curved bottom tray with squircle transport controls and a symmetrical bottom footer.
 */
@Composable
fun DockPlayerScreen(
    state: PlayerUiState,
    actions: PlayerActions,
    lyricsViewModel: LyricsViewModel,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    val isCompact = resources.isLandscape && !resources.isTablet
    val isGradient = state.colorScheme.mode == PlayerColorSchemeMode.VibrantGradient

    val surfaceColor = rememberAnimatedSchemeColor(state.colorScheme.surface)
    val primaryColor = rememberAnimatedSchemeColor(state.colorScheme.primary)
    val artworkShape = if (state.roundAlbumCover) CircleShape else RoundedCornerShape(22.dp)

    val trayColor = if (isGradient) primaryColor else surfaceColor
    val trayContentColor = if (isGradient) state.colorScheme.surface else state.colorScheme.primary
    val fabContainerColor = if (isGradient) state.colorScheme.surface else state.colorScheme.primary
    val fabContentColor = if (isGradient) state.colorScheme.primary else state.colorScheme.surface
    val trayBorder = BorderStroke(1.dp, trayContentColor.copy(alpha = 0.20f))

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

    val isMusicVideoActive = state.showMusicVideo && !state.isLyricsVisible
    val view = LocalView.current
    val backdropState = rememberUiEffectBackdropState()

    CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceColor)
                .background(stageBackdrop)
                .uiEffectBackdropSource(backdropState)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.displayCutout),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!state.isLyricsVisible) {
                    PlayerTopActionBar(
                        showMediaModeSelector = state.isMusicVideoEnabled,
                        showMusicVideo = state.showMusicVideo,
                        onSelectMusicVideo = actions.onSetShowMusicVideo,
                        onOpenTrivia = actions.onOpenTrivia,
                        containerColor = trayColor.copy(alpha = 0.88f),
                        activeContainerColor = trayContentColor,
                        activeContentColor = trayColor,
                        inactiveContentColor = trayContentColor.copy(alpha = 0.78f),
                        border = trayBorder,
                        showTriviaButton = state.showTriviaButton,
                        modifier = Modifier.padding(top = if (isCompact) 4.dp else 8.dp, bottom = 2.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ComposeAlbumCoverPager(
                        state = state,
                        actions = actions,
                        lyricsViewModel = lyricsViewModel,
                        artworkShape = artworkShape,
                        artworkPadding = if (isCompact) 8.dp else 18.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (isMusicVideoActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .padding(
                            start = if (isCompact) 16.dp else 22.dp,
                            end = if (isCompact) 16.dp else 22.dp,
                            top = 4.dp,
                            bottom = if (isCompact) 10.dp else 14.dp
                        ),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UiEffectSurface(
                        shape = RoundedCornerShape(14.dp),
                        baseColor = trayColor,
                        accentColor = trayContentColor,
                        defaultBorder = trayBorder,
                        shadowElevation = 4.dp,
                        cornerRadiusHintDp = 14.dp,
                        useBackdrop = true
                    ) {
                        IconButton(
                            onClick = {
                                view.performHapticFeedback()
                                actions.onOpenOverflowMenu()
                            }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_more_vert_24dp),
                                contentDescription = stringResource(R.string.menu_label),
                                tint = trayContentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            } else {
                DockControlTray(
                    state = state,
                    actions = actions,
                    trayColor = trayColor,
                    trayContentColor = trayContentColor,
                    fabContainerColor = fabContainerColor,
                    fabContentColor = fabContentColor,
                    trayBorder = trayBorder,
                    sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    compact = isCompact,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
    }
}

@Composable
private fun DockControlTray(
    state: PlayerUiState,
    actions: PlayerActions,
    trayColor: Color,
    trayContentColor: Color,
    fabContainerColor: Color,
    fabContentColor: Color,
    trayBorder: BorderStroke,
    sheetShape: RoundedCornerShape,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val marquee = state.enableScrollingText && state.isPanelExpanded
    val playBtnSize = if (compact) 52.dp else 60.dp

    val skipAvailability = computeSkipButtonAvailability(
        queueSize = state.queue.size,
        currentPosition = state.currentPosition,
        repeatMode = state.repeatMode,
        progressMs = state.progressMs
    )
    val repeatIconRes = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
        R.drawable.ic_repeat_one_24dp
    } else {
        R.drawable.ic_repeat_24dp
    }
    val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
    val playIconRes = if (state.isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp

    val uiEffect = LocalUiEffect.current
    val trayPillBase = lerp(trayColor, trayContentColor, 0.12f)

    UiEffectSurface(
        shape = sheetShape,
        baseColor = trayColor,
        accentColor = trayContentColor,
        defaultBorder = trayBorder,
        shadowElevation = 10.dp,
        cornerRadiusHintDp = 32.dp,
        useBackdrop = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(
                    start = if (compact) 16.dp else 22.dp,
                    end = if (compact) 16.dp else 22.dp,
                    top = if (compact) 16.dp else 20.dp,
                    bottom = if (compact) 10.dp else 14.dp
                ),
            verticalArrangement = Arrangement.Bottom
        ) {
            // Header row: Track info on the left, Favorite toggle squircle on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    PlayerMarqueeText(
                        text = state.currentSong.title,
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = trayContentColor,
                        enableMarquee = marquee,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(2.dp))

                    PlayerMarqueeText(
                        text = state.artistLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = trayContentColor.copy(alpha = 0.78f),
                        enableMarquee = marquee,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.isExtraInfoEnabled && !state.extraInfo.isNullOrBlank()) {
                        Spacer(Modifier.height(3.dp))
                        PlayerExtraInfoText(
                            extraInfo = state.extraInfo,
                            visible = true,
                            color = trayContentColor.copy(alpha = 0.65f),
                            enableMarquee = marquee,
                            onLongClick = actions.onOpenExtraInfoDialog,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                UiEffectSurface(
                    shape = RoundedCornerShape(14.dp),
                    baseColor = when {
                        state.isFavorite -> fabContainerColor
                        uiEffect.isEnabled -> trayPillBase
                        else -> trayContentColor.copy(alpha = 0.12f)
                    },
                    accentColor = if (state.isFavorite) fabContainerColor else trayContentColor,
                    cornerRadiusHintDp = 14.dp,
                    isAccentFilled = state.isFavorite,
                    onClick = {
                        view.performHapticFeedback()
                        actions.onToggleFavorite()
                    },
                    modifier = Modifier.size(if (compact) 42.dp else 46.dp)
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
                            tint = if (state.isFavorite) fabContentColor else trayContentColor,
                            modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(if (compact) 10.dp else 16.dp))

            PlayerWaveformSection(
                state = state,
                onSeekTo = actions.onSeekTo,
                accentColor = trayContentColor,
                timeColor = trayContentColor,
                waveformHeight = if (compact) 40.dp else 50.dp,
                timestampsBelow = true
            )

            Spacer(Modifier.height(if (compact) 8.dp else 14.dp))

            // 5-action transport row with Play/Pause hero squircle centered between Previous and Next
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
                        tint = if (repeatActive) trayContentColor else trayContentColor.copy(alpha = 0.42f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                HoldableSkipIconButton(
                    iconRes = R.drawable.ic_previous_24dp,
                    contentDescription = stringResource(R.string.action_previous),
                    enabled = skipAvailability.canSkipPrevious,
                    containerColor = trayContentColor.copy(alpha = 0.12f),
                    contentColor = trayContentColor,
                    onTap = actions.onSeekToPrevious,
                    onHoldTick = actions.onSeekBackward,
                    buttonSize = if (compact) 44.dp else 48.dp,
                    iconSize = if (compact) 26.dp else 28.dp,
                    shape = RoundedCornerShape(16.dp),
                    effectBaseColor = trayPillBase
                )

                UiEffectSurface(
                    shape = RoundedCornerShape(20.dp),
                    baseColor = fabContainerColor,
                    accentColor = fabContainerColor,
                    shadowElevation = 4.dp,
                    cornerRadiusHintDp = 20.dp,
                    isAccentFilled = true,
                    onClick = {
                        view.performHapticFeedback()
                        actions.onTogglePlayPause()
                    },
                    modifier = Modifier.size(playBtnSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(playIconRes),
                            contentDescription = stringResource(R.string.action_play_pause),
                            tint = fabContentColor,
                            modifier = Modifier.size(if (compact) 28.dp else 34.dp)
                        )
                    }
                }

                HoldableSkipIconButton(
                    iconRes = R.drawable.ic_next_24dp,
                    contentDescription = stringResource(R.string.action_next),
                    enabled = skipAvailability.canSkipNext,
                    containerColor = trayContentColor.copy(alpha = 0.12f),
                    contentColor = trayContentColor,
                    onTap = actions.onSeekToNext,
                    onHoldTick = actions.onSeekForward,
                    buttonSize = if (compact) 44.dp else 48.dp,
                    iconSize = if (compact) 26.dp else 28.dp,
                    shape = RoundedCornerShape(16.dp),
                    effectBaseColor = trayPillBase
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
                        tint = if (state.shuffleModeEnabled) trayContentColor else trayContentColor.copy(alpha = 0.42f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))

            // Symmetrical bottom footer row inside tray
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        view.performHapticFeedback()
                        actions.onQuickAction(NowPlayingAction.SoundSettings)
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_volume_up_24dp),
                        contentDescription = stringResource(R.string.sound_settings),
                        tint = trayContentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (!state.hideQueueButton) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayerNextSongPill(
                            label = state.nextSongLabel,
                            containerColor = trayContentColor.copy(alpha = 0.14f),
                            contentColor = trayContentColor,
                            enableMarquee = marquee,
                            onClick = actions.onOpenQueue,
                            effectBaseColor = trayPillBase
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = {
                        view.performHapticFeedback()
                        actions.onOpenOverflowMenu()
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = stringResource(R.string.menu_label),
                        tint = trayContentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
