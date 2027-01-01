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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
import com.ttop.audiodeck.ui.component.compose.player.PlayerVibrantGradientBackground
import com.ttop.audiodeck.ui.component.compose.player.PlayerWaveformSection
import com.ttop.audiodeck.ui.component.compose.player.rememberSkipButtonAvailability
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.theme.LocalUiEffect

/**
 * Bottom-oriented modular Bento player: clean centered 1:1 album artwork up top with zero top
 * controls, paired with chunky segmented hardware-style tiles, a 5-pad transport bar, and a
 * prominent centered Queue dock at the bottom.
 */
@Composable
fun BentoPlayerScreen(
    state: PlayerUiState,
    actions: PlayerActions,
    lyricsViewModel: LyricsViewModel,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    val isCompact = resources.isLandscape && !resources.isTablet
    val isGradient = state.colorScheme.mode == PlayerColorSchemeMode.VibrantGradient

    val accentColor = if (isGradient) state.colorScheme.surface else state.colorScheme.primary
    val onAccentColor = if (isGradient) state.colorScheme.primary else state.colorScheme.surface
    val tileFill = accentColor.copy(alpha = if (isGradient) 0.16f else 0.11f)
    val tileBorder = BorderStroke(1.dp, accentColor.copy(alpha = if (isGradient) 0.30f else 0.20f))
    val artworkShape = if (state.roundAlbumCover) CircleShape else RoundedCornerShape(22.dp)
    val isMusicVideoActive = state.showMusicVideo && !state.isLyricsVisible
    val backdropState = rememberUiEffectBackdropState()
    val tileSurfaceBase = lerp(onAccentColor, accentColor, if (isGradient) 0.16f else 0.10f)

    CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
    Box(modifier = modifier.fillMaxSize()) {
        PlayerVibrantGradientBackground(
            scheme = state.colorScheme,
            topWeightFraction = 0.42f,
            modifier = Modifier.uiEffectBackdropSource(backdropState)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .windowInsetsPadding(WindowInsets.displayCutout),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!state.isLyricsVisible) {
                PlayerTopActionBar(
                    showMediaModeSelector = state.isMusicVideoEnabled,
                    showMusicVideo = state.showMusicVideo,
                    onSelectMusicVideo = actions.onSetShowMusicVideo,
                    onOpenTrivia = actions.onOpenTrivia,
                    containerColor = tileSurfaceBase,
                    activeContainerColor = accentColor,
                    activeContentColor = onAccentColor,
                    inactiveContentColor = accentColor.copy(alpha = 0.78f),
                    border = tileBorder,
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
                    artworkPadding = if (isCompact) 8.dp else 16.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isMusicVideoActive) {
                val dockTileHeight = if (isCompact) 44.dp else 52.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 14.dp,
                            end = 14.dp,
                            top = 4.dp,
                            bottom = if (isCompact) 8.dp else 14.dp
                        ),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BentoMiniTileButton(
                        iconRes = R.drawable.ic_more_vert_24dp,
                        contentDescription = stringResource(R.string.menu_label),
                        containerColor = tileFill,
                        contentColor = accentColor,
                        border = tileBorder,
                        effectBaseColor = tileSurfaceBase,
                        effectAccentColor = accentColor,
                        onClick = actions.onOpenOverflowMenu,
                        shape = RoundedCornerShape(16.dp),
                        iconSize = if (isCompact) 20.dp else 22.dp,
                        modifier = Modifier.size(dockTileHeight)
                    )
                }
            } else {
                BentoTileDeck(
                    state = state,
                    actions = actions,
                    accentColor = accentColor,
                    onAccentColor = onAccentColor,
                    tileFill = tileFill,
                    tileSurfaceBase = tileSurfaceBase,
                    tileBorder = tileBorder,
                    compact = isCompact,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 14.dp,
                            end = 14.dp,
                            top = 4.dp,
                            bottom = if (isCompact) 8.dp else 14.dp
                        )
                )
            }
        }
    }
    }
}

@Composable
private fun BentoTileDeck(
    state: PlayerUiState,
    actions: PlayerActions,
    accentColor: Color,
    onAccentColor: Color,
    tileFill: Color,
    tileSurfaceBase: Color,
    tileBorder: BorderStroke,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val uiEffect = LocalUiEffect.current
    val marquee = state.enableScrollingText && state.isPanelExpanded
    val tileGap = if (compact) 6.dp else 8.dp
    val padHeight = if (compact) 50.dp else 58.dp
    val dockTileHeight = if (compact) 44.dp else 52.dp
    val effectiveTileColor = if (uiEffect.isEnabled) tileSurfaceBase else tileFill

    val skipAvailability = rememberSkipButtonAvailability(state)
    val repeatIconRes = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
        R.drawable.ic_repeat_one_24dp
    } else {
        R.drawable.ic_repeat_24dp
    }
    val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
    val playIconRes = if (state.isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(tileGap, Alignment.Bottom)
    ) {
        // Module 1: Combined Info & Waveform tile
        UiEffectSurface(
            shape = RoundedCornerShape(22.dp),
            baseColor = effectiveTileColor,
            accentColor = accentColor,
            defaultBorder = tileBorder,
            cornerRadiusHintDp = 22.dp,
            useBackdrop = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 12.dp else 16.dp,
                        vertical = if (compact) 10.dp else 14.dp
                    )
            ) {
                PlayerMarqueeText(
                    text = state.currentSong.title,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    enableMarquee = marquee,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(2.dp))

                PlayerMarqueeText(
                    text = state.artistLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor.copy(alpha = 0.78f),
                    enableMarquee = marquee,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.isExtraInfoEnabled && !state.extraInfo.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    PlayerExtraInfoText(
                        extraInfo = state.extraInfo,
                        visible = true,
                        color = accentColor.copy(alpha = 0.68f),
                        enableMarquee = marquee,
                        onLongClick = actions.onOpenExtraInfoDialog,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(if (compact) 6.dp else 10.dp))

                PlayerWaveformSection(
                    state = state,
                    onSeekTo = actions.onSeekTo,
                    accentColor = accentColor,
                    timeColor = accentColor,
                    waveformHeight = if (compact) 38.dp else 46.dp,
                    barWidth = 3.5.dp,
                    barGap = 2.5.dp
                )
            }
        }

        // Module 2: Full-width segmented 5-pad tactile transport bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(tileGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BentoMiniTileButton(
                iconRes = repeatIconRes,
                contentDescription = stringResource(R.string.action_cycle_repeat),
                containerColor = if (repeatActive) accentColor else tileFill,
                contentColor = if (repeatActive) onAccentColor else accentColor.copy(alpha = 0.72f),
                border = if (repeatActive) null else tileBorder,
                effectBaseColor = if (repeatActive) accentColor else tileSurfaceBase,
                effectAccentColor = accentColor,
                isAccentFilled = repeatActive,
                onClick = actions.onCycleRepeatMode,
                shape = RoundedCornerShape(16.dp),
                iconSize = if (compact) 18.dp else 20.dp,
                modifier = Modifier
                    .weight(0.85f)
                    .height(padHeight)
            )

            HoldableSkipIconButton(
                iconRes = R.drawable.ic_previous_24dp,
                contentDescription = stringResource(R.string.action_previous),
                enabled = skipAvailability.canSkipPrevious,
                containerColor = tileFill,
                contentColor = accentColor,
                onTap = actions.onSeekToPrevious,
                onHoldTick = actions.onSeekBackward,
                buttonSize = null,
                iconSize = if (compact) 24.dp else 28.dp,
                shape = RoundedCornerShape(16.dp),
                border = tileBorder,
                effectBaseColor = tileSurfaceBase,
                useBackdrop = true,
                modifier = Modifier
                    .weight(1f)
                    .height(padHeight)
            )

            UiEffectSurface(
                shape = RoundedCornerShape(18.dp),
                baseColor = accentColor,
                accentColor = accentColor,
                cornerRadiusHintDp = 18.dp,
                useBackdrop = true,
                isAccentFilled = true,
                onClick = {
                    view.performHapticFeedback()
                    actions.onTogglePlayPause()
                },
                modifier = Modifier
                    .weight(1.45f)
                    .height(padHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(playIconRes),
                        contentDescription = stringResource(R.string.action_play_pause),
                        tint = onAccentColor,
                        modifier = Modifier.size(if (compact) 28.dp else 34.dp)
                    )
                }
            }

            HoldableSkipIconButton(
                iconRes = R.drawable.ic_next_24dp,
                contentDescription = stringResource(R.string.action_next),
                enabled = skipAvailability.canSkipNext,
                containerColor = tileFill,
                contentColor = accentColor,
                onTap = actions.onSeekToNext,
                onHoldTick = actions.onSeekForward,
                buttonSize = null,
                iconSize = if (compact) 24.dp else 28.dp,
                shape = RoundedCornerShape(16.dp),
                border = tileBorder,
                effectBaseColor = tileSurfaceBase,
                useBackdrop = true,
                modifier = Modifier
                    .weight(1f)
                    .height(padHeight)
            )

            BentoMiniTileButton(
                iconRes = R.drawable.ic_shuffle_24dp,
                contentDescription = stringResource(R.string.action_toggle_shuffle),
                containerColor = if (state.shuffleModeEnabled) accentColor else tileFill,
                contentColor = if (state.shuffleModeEnabled) onAccentColor else accentColor.copy(alpha = 0.72f),
                border = if (state.shuffleModeEnabled) null else tileBorder,
                effectBaseColor = if (state.shuffleModeEnabled) accentColor else tileSurfaceBase,
                effectAccentColor = accentColor,
                isAccentFilled = state.shuffleModeEnabled,
                onClick = actions.onToggleShuffleMode,
                shape = RoundedCornerShape(16.dp),
                iconSize = if (compact) 18.dp else 20.dp,
                modifier = Modifier
                    .weight(0.85f)
                    .height(padHeight)
            )
        }

        // Module 3: Symmetrical bottom dock with prominent centered Queue tile
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(tileGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BentoMiniTileButton(
                iconRes = if (state.isFavorite) {
                    R.drawable.ic_favorite_24dp
                } else {
                    R.drawable.ic_favorite_outline_24dp
                },
                contentDescription = stringResource(
                    if (state.isFavorite) {
                        R.string.action_remove_from_favorites
                    } else {
                        R.string.action_add_to_favorites
                    }
                ),
                containerColor = if (state.isFavorite) accentColor else tileFill,
                contentColor = if (state.isFavorite) onAccentColor else accentColor,
                border = if (state.isFavorite) null else tileBorder,
                effectBaseColor = if (state.isFavorite) accentColor else tileSurfaceBase,
                effectAccentColor = accentColor,
                isAccentFilled = state.isFavorite,
                onClick = actions.onToggleFavorite,
                shape = RoundedCornerShape(16.dp),
                iconSize = if (compact) 20.dp else 22.dp,
                modifier = Modifier.size(dockTileHeight)
            )

            if (!state.hideQueueButton) {
                UiEffectSurface(
                    shape = RoundedCornerShape(16.dp),
                    baseColor = effectiveTileColor,
                    accentColor = accentColor,
                    defaultBorder = tileBorder,
                    cornerRadiusHintDp = 16.dp,
                    useBackdrop = true,
                    onClick = {
                        view.performHapticFeedback()
                        actions.onOpenQueue()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(dockTileHeight)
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
                            tint = accentColor,
                            modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                        )
                        Text(
                            text = state.nextSongLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = if (compact) 12.sp else 13.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (marquee) Modifier.basicMarquee() else Modifier
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            BentoMiniTileButton(
                iconRes = R.drawable.ic_more_vert_24dp,
                contentDescription = stringResource(R.string.menu_label),
                containerColor = tileFill,
                contentColor = accentColor,
                border = tileBorder,
                effectBaseColor = tileSurfaceBase,
                effectAccentColor = accentColor,
                onClick = actions.onOpenOverflowMenu,
                shape = RoundedCornerShape(16.dp),
                iconSize = if (compact) 20.dp else 22.dp,
                modifier = Modifier.size(dockTileHeight)
            )
        }
    }
}

@Composable
private fun BentoMiniTileButton(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke?,
    effectBaseColor: Color,
    effectAccentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAccentFilled: Boolean = false,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    iconSize: androidx.compose.ui.unit.Dp = 20.dp
) {
    val view = LocalView.current
    val uiEffect = LocalUiEffect.current

    UiEffectSurface(
        shape = shape,
        baseColor = if (uiEffect.isEnabled) effectBaseColor else containerColor,
        accentColor = effectAccentColor,
        defaultBorder = border,
        cornerRadiusHintDp = 16.dp,
        useBackdrop = true,
        isAccentFilled = isAccentFilled,
        onClick = {
            view.performHapticFeedback()
            onClick()
        },
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
