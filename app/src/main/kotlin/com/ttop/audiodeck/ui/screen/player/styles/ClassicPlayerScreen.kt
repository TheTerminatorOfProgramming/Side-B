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

package com.ttop.audiodeck.ui.screen.player.styles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.player.ComposeAlbumCoverPager
import com.ttop.audiodeck.ui.component.compose.player.PlayerActionCircleButton
import com.ttop.audiodeck.ui.component.compose.player.PlayerActions
import com.ttop.audiodeck.ui.component.compose.player.PlayerExtraInfoText
import com.ttop.audiodeck.ui.component.compose.player.PlayerMarqueeText
import com.ttop.audiodeck.ui.component.compose.player.PlayerNextSongPill
import com.ttop.audiodeck.ui.component.compose.player.PlayerTopActionBar
import com.ttop.audiodeck.ui.component.compose.player.PlayerTransportRow
import com.ttop.audiodeck.ui.component.compose.player.PlayerUiState
import com.ttop.audiodeck.ui.component.compose.player.PlayerVibrantGradientBackground
import com.ttop.audiodeck.ui.component.compose.player.PlayerWaveformSection
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel

/**
 * Balanced classic AudioDeck player with framed artwork, centered playback controls, and circular
 * Favorite and Menu buttons below the controls. Adapts cleanly to portrait and landscape/tablet layouts.
 */
@Composable
fun ClassicPlayerScreen(
    state: PlayerUiState,
    actions: PlayerActions,
    lyricsViewModel: LyricsViewModel,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    val isLandscapePhone = resources.isLandscape && !resources.isTablet
    val isTablet = resources.isTablet
    val isGradient = state.colorScheme.mode == PlayerColorSchemeMode.VibrantGradient

    val surfaceColor = state.colorScheme.surface
    val primaryColor = state.colorScheme.primary

    val buttonBg = if (isGradient) surfaceColor else primaryColor
    val buttonFg = if (isGradient) primaryColor else surfaceColor
    val headingColor = if (isGradient && isTablet) surfaceColor else primaryColor
    val pillBg = if (isGradient) surfaceColor else primaryColor
    val pillFg = if (isGradient) primaryColor else surfaceColor
    val artworkShape = if (state.roundAlbumCover) CircleShape else RoundedCornerShape(18.dp)
    val isMusicVideoActive = state.showMusicVideo && !state.isLyricsVisible
    val backdropState = rememberUiEffectBackdropState()

    CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
    Box(modifier = modifier.fillMaxSize()) {
        PlayerVibrantGradientBackground(
            scheme = state.colorScheme,
            topWeightFraction = if (isLandscapePhone) 0.1f else 0.4f,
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
                    containerColor = surfaceColor.copy(alpha = 0.85f),
                    activeContainerColor = primaryColor,
                    activeContentColor = surfaceColor,
                    inactiveContentColor = primaryColor.copy(alpha = 0.78f),
                    showTriviaButton = state.showTriviaButton,
                    triviaContainerColor = primaryColor,
                    triviaContentColor = surfaceColor,
                    triviaFilled = true,
                    modifier = Modifier.padding(top = if (isLandscapePhone) 4.dp else 8.dp, bottom = 2.dp)
                )
            }

            if (isMusicVideoActive) {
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
                        artworkPadding = if (isLandscapePhone) 12.dp else 16.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else if (isLandscapePhone) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        ComposeAlbumCoverPager(
                            state = state,
                            actions = actions,
                            lyricsViewModel = lyricsViewModel,
                            artworkShape = artworkShape,
                            artworkPadding = 12.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    ClassicControlsColumn(
                        state = state,
                        actions = actions,
                        headingColor = headingColor,
                        buttonBg = buttonBg,
                        buttonFg = buttonFg,
                        pillBg = pillBg,
                        pillFg = pillFg,
                        compact = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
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
                        artworkPadding = 16.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                ClassicControlsColumn(
                    state = state,
                    actions = actions,
                    headingColor = headingColor,
                    buttonBg = buttonBg,
                    buttonFg = buttonFg,
                    pillBg = pillBg,
                    pillFg = pillFg,
                    compact = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )
            }

            ClassicActionButtonsRow(
                isFavorite = state.isFavorite,
                buttonContainerColor = buttonBg,
                buttonContentColor = buttonFg,
                actions = actions,
                compact = isLandscapePhone,
                menuOnly = isMusicVideoActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 22.dp,
                        end = 22.dp,
                        top = 4.dp,
                        bottom = if (isLandscapePhone) 8.dp else 12.dp
                    )
            )
        }
    }
    }
}

@Composable
private fun ClassicControlsColumn(
    state: PlayerUiState,
    actions: PlayerActions,
    headingColor: Color,
    buttonBg: Color,
    buttonFg: Color,
    pillBg: Color,
    pillFg: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val marquee = state.enableScrollingText && state.isPanelExpanded
    val spacing = if (compact) 8.dp else 12.dp

    Column(
        modifier = modifier.padding(top = 4.dp, bottom = if (compact) 4.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PlayerWaveformSection(
            state = state,
            onSeekTo = actions.onSeekTo,
            accentColor = state.colorScheme.primary,
            timeColor = headingColor,
            waveformHeight = if (compact) 44.dp else 54.dp
        )

        Spacer(Modifier.height(spacing))

        PlayerMarqueeText(
            text = state.currentSong.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = headingColor,
            enableMarquee = marquee,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )

        Spacer(Modifier.height(4.dp))

        PlayerMarqueeText(
            text = state.artistLabel,
            style = MaterialTheme.typography.bodyLarge,
            color = headingColor,
            enableMarquee = marquee,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )

        if (!state.hideQueueButton) {
            Spacer(Modifier.height(spacing))

            PlayerNextSongPill(
                label = state.nextSongLabel,
                containerColor = pillBg,
                contentColor = pillFg,
                enableMarquee = marquee,
                onClick = actions.onOpenQueue,
                useBackdrop = true
            )
        }

        if (state.isExtraInfoEnabled && !state.extraInfo.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            PlayerExtraInfoText(
                extraInfo = state.extraInfo,
                visible = true,
                color = headingColor,
                enableMarquee = marquee,
                onLongClick = actions.onOpenExtraInfoDialog,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )
        }

        Spacer(Modifier.height(if (compact) 10.dp else 18.dp))

        PlayerTransportRow(
            state = state,
            actions = actions,
            buttonContainerColor = buttonBg,
            buttonContentColor = buttonFg,
            playButtonSize = if (compact) 56.dp else 64.dp,
            skipButtonSize = if (compact) 44.dp else 48.dp,
            auxButtonSize = if (compact) 38.dp else 42.dp,
            playIconSize = if (compact) 32.dp else 38.dp
        )
    }
}

@Composable
private fun ClassicActionButtonsRow(
    isFavorite: Boolean,
    buttonContainerColor: Color,
    buttonContentColor: Color,
    actions: PlayerActions,
    compact: Boolean,
    menuOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val buttonSize = if (compact) 40.dp else 46.dp
    val iconSize = if (compact) 20.dp else 22.dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (menuOnly) Arrangement.End else Arrangement.SpaceBetween
    ) {
        if (!menuOnly) {
            PlayerActionCircleButton(
                iconRes = if (isFavorite) {
                    R.drawable.ic_favorite_24dp
                } else {
                    R.drawable.ic_favorite_outline_24dp
                },
                contentDescription = stringResource(
                    if (isFavorite) {
                        R.string.action_remove_from_favorites
                    } else {
                        R.string.action_add_to_favorites
                    }
                ),
                containerColor = buttonContainerColor,
                contentColor = buttonContentColor,
                onClick = actions.onToggleFavorite,
                buttonSize = buttonSize,
                iconSize = iconSize,
                useBackdrop = true
            )
        }

        PlayerActionCircleButton(
            iconRes = R.drawable.ic_more_vert_24dp,
            contentDescription = stringResource(R.string.menu_label),
            containerColor = buttonContainerColor,
            contentColor = buttonContentColor,
            onClick = actions.onOpenOverflowMenu,
            buttonSize = buttonSize,
            iconSize = iconSize,
            useBackdrop = true
        )
    }
}
