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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.UiEffectSurface
import com.ttop.audiodeck.ui.component.compose.player.ComposeAlbumCoverPager
import com.ttop.audiodeck.ui.component.compose.player.PlayerActions
import com.ttop.audiodeck.ui.component.compose.player.PlayerExtraInfoText
import com.ttop.audiodeck.ui.component.compose.player.PlayerMarqueeText
import com.ttop.audiodeck.ui.component.compose.player.PlayerNextSongPill
import com.ttop.audiodeck.ui.component.compose.player.PlayerTransportRow
import com.ttop.audiodeck.ui.component.compose.player.PlayerUiState
import com.ttop.audiodeck.ui.component.compose.player.PlayerVibrantGradientBackground
import com.ttop.audiodeck.ui.component.compose.player.PlayerWaveformSection
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.theme.LocalUiEffect

/**
 * Balanced classic AudioDeck player with framed artwork, centered playback controls, and a
 * full bottom action toolbar. Adapts cleanly to portrait and landscape/tablet layouts.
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
    val toolbarColor = Color(state.colorScheme.toolbarColor)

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
                .windowInsetsPadding(WindowInsets.displayCutout)
        ) {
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

            ClassicBottomToolbar(
                isFavorite = state.isFavorite,
                iconColor = toolbarColor,
                barBaseColor = if (isGradient) primaryColor else surfaceColor,
                actions = actions,
                menuOnly = isMusicVideoActive,
                modifier = Modifier.fillMaxWidth()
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

        Spacer(Modifier.height(spacing))

        PlayerNextSongPill(
            label = state.nextSongLabel,
            containerColor = pillBg,
            contentColor = pillFg,
            enableMarquee = marquee,
            onClick = actions.onOpenQueue,
            useBackdrop = true
        )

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
private fun ClassicBottomToolbar(
    isFavorite: Boolean,
    iconColor: Color,
    barBaseColor: Color,
    actions: PlayerActions,
    menuOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val uiEffect = LocalUiEffect.current

    val toolbarContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .then(if (uiEffect.isEnabled && menuOnly) Modifier else Modifier.fillMaxWidth())
                .height(if (uiEffect.isEnabled) 48.dp else 56.dp)
                .padding(horizontal = if (uiEffect.isEnabled) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (menuOnly) Arrangement.End else Arrangement.SpaceBetween
        ) {
        if (!menuOnly) {
            IconButton(
                onClick = {
                    view.performHapticFeedback()
                    actions.onQuickAction(NowPlayingAction.SoundSettings)
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_volume_up_24dp),
                    contentDescription = stringResource(R.string.sound_settings),
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!menuOnly) {
                IconButton(
                    onClick = {
                        view.performHapticFeedback()
                        actions.onToggleFavorite()
                    }
                ) {
                    Icon(
                        painter = painterResource(
                            if (isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp
                        ),
                        contentDescription = stringResource(R.string.action_add_to_favorites),
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = {
                        view.performHapticFeedback()
                        actions.onQuickAction(NowPlayingAction.SleepTimer)
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_timer_24dp),
                        contentDescription = stringResource(R.string.action_sleep_timer),
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = {
                        view.performHapticFeedback()
                        actions.onOpenEqualizer()
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_equalizer_24dp),
                        contentDescription = stringResource(R.string.equalizer_label),
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = {
                        view.performHapticFeedback()
                        actions.onQuickAction(NowPlayingAction.StyleSettings)
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings_applications_24dp),
                        contentDescription = stringResource(R.string.now_playing_screen_title),
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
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
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
    }

    if (uiEffect.isEnabled) {
        Box(
            modifier = modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
            contentAlignment = if (menuOnly) Alignment.CenterEnd else Alignment.Center
        ) {
            UiEffectSurface(
                shape = CircleShape,
                baseColor = barBaseColor,
                accentColor = iconColor,
                cornerRadiusHintDp = 24.dp,
                useBackdrop = true
            ) {
                toolbarContent()
            }
        }
    } else {
        Box(modifier = modifier) {
            toolbarContent()
        }
    }
}
