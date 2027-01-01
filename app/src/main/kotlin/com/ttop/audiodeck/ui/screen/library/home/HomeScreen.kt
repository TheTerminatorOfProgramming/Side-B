/*
 * Copyright (c) 2026 Side-B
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

package com.ttop.audiodeck.ui.screen.library.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.ContentType
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.media.songDurationStr
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.AnimatedEqBars
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.component.compose.formatInlineMetadata
import java.util.Calendar

private data class QuickAccessSpec(
    val type: ContentType,
    @param:DrawableRes val iconRes: Int,
    val count: Int
)

private data class SmartMixSpec(
    val type: ContentType,
    @param:DrawableRes val iconRes: Int,
    @param:StringRes val descriptionRes: Int,
    val count: Int
)

@Composable
fun HomeScreen(
    allSongs: List<Song>?,
    historySongs: List<Song>,
    topTracks: List<Song>,
    favoriteSongs: List<Song>,
    recentSongs: List<Song>,
    topAlbums: List<Album>,
    recentAlbums: List<Album>,
    topArtists: List<Artist>,
    smartCounts: Map<ContentType, Int>,
    currentSong: Song,
    hasQueue: Boolean,
    isPlaying: Boolean,
    rootBottomMargin: Dp,
    scrollToTopTrigger: Int,
    onOpenDetailList: (ContentType) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onSongClick: (songs: List<Song>, index: Int) -> Unit,
    onSongMenuClick: (songs: List<Song>, index: Int, song: Song) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenPlayer: () -> Unit,
    onShuffleAll: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    showEqualizer: Boolean = true,
    onEqualizerClick: () -> Unit,
    onScanLibrary: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val haptic = LocalHapticFeedback.current

    val primaryColor = Color(context.primaryColor())
    val surfaceColor = Color(context.surfaceColor())
    val isTablet = resources.isTablet
    val isWideLayout = isTablet || resources.isLandscape

    val listState = rememberLazyListState()
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val horizInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val rawLeftDp = with(density) { horizInsets.getLeft(density, layoutDirection).toDp() }
    val rawRightDp = with(density) { horizInsets.getRight(density, layoutDirection).toDp() }
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val leftPaddingDp = if (isTablet && !isRtl) 0.dp else rawLeftDp
    val rightPaddingDp = if (isTablet && isRtl) 0.dp else rawRightDp
    val totalBottomClearance = rootBottomMargin + navBarBottomDp

    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..17 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        }
    }

    val quickAccessItems = remember(historySongs.size, topTracks.size, recentSongs.size, favoriteSongs.size, smartCounts) {
        listOf(
            QuickAccessSpec(
                type = ContentType.History,
                iconRes = R.drawable.ic_timer_24dp,
                count = historySongs.size.takeIf { it > 0 } ?: (smartCounts[ContentType.History] ?: 0)
            ),
            QuickAccessSpec(
                type = ContentType.TopTracks,
                iconRes = R.drawable.ic_trending_up_24dp,
                count = topTracks.size.takeIf { it > 0 } ?: (smartCounts[ContentType.TopTracks] ?: 0)
            ),
            QuickAccessSpec(
                type = ContentType.RecentSongs,
                iconRes = R.drawable.ic_library_add_24dp,
                count = recentSongs.size.takeIf { it > 0 } ?: (smartCounts[ContentType.RecentSongs] ?: 0)
            ),
            QuickAccessSpec(
                type = ContentType.Favorites,
                iconRes = R.drawable.ic_favorite_24dp,
                count = favoriteSongs.size.takeIf { it > 0 } ?: (smartCounts[ContentType.Favorites] ?: 0)
            )
        )
    }

    val smartMixes = remember(smartCounts) {
        listOf(
            SmartMixSpec(
                type = ContentType.ForgottenFavorites,
                iconRes = R.drawable.ic_timer_24dp,
                descriptionRes = R.string.smart_playlist_forgotten_favorites_desc,
                count = smartCounts[ContentType.ForgottenFavorites] ?: 0
            ),
            SmartMixSpec(
                type = ContentType.NotRecentlyPlayed,
                iconRes = R.drawable.ic_shuffle_24dp,
                descriptionRes = R.string.smart_playlist_not_recent_desc,
                count = smartCounts[ContentType.NotRecentlyPlayed] ?: 0
            ),
            SmartMixSpec(
                type = ContentType.NeverPlayed,
                iconRes = R.drawable.ic_music_note_24dp,
                descriptionRes = R.string.smart_playlist_never_played_desc,
                count = smartCounts[ContentType.NeverPlayed] ?: 0
            ),
            SmartMixSpec(
                type = ContentType.LosslessAudio,
                iconRes = R.drawable.ic_sound_sampler_24dp,
                descriptionRes = R.string.smart_playlist_lossless_desc,
                count = smartCounts[ContentType.LosslessAudio] ?: 0
            ),
            SmartMixSpec(
                type = ContentType.MostSkipped,
                iconRes = R.drawable.ic_next_24dp,
                descriptionRes = R.string.smart_playlist_most_skipped_desc,
                count = smartCounts[ContentType.MostSkipped] ?: 0
            )
        ).filter { it.count > 0 }
    }

    val jumpBackSongs = remember(historySongs) { historySongs.take(5) }
    val previewRecentSongs = remember(recentSongs) { recentSongs.take(5) }
    val previewTopAlbums = remember(topAlbums) { topAlbums.take(12) }
    val previewTopArtists = remember(topArtists) { topArtists.take(12) }
    val previewRecentAlbums = remember(recentAlbums) { recentAlbums.take(12) }
    val totalTrackCount = allSongs?.size ?: 0
    val isLibraryEmpty = allSongs != null && allSongs.isEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor)
            .padding(
                top = statusBarTopDp,
                start = if (isRtl) rightPaddingDp else leftPaddingDp,
                end = if (isRtl) leftPaddingDp else rightPaddingDp
            )
    ) {
        if (isLibraryEmpty) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp)
                    .padding(bottom = totalBottomClearance)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(primaryColor.copy(alpha = 0.10f))
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_music_note_24dp),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(42.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.no_songs_label),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onScanLibrary()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_scan),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    top = 10.dp,
                    bottom = totalBottomClearance + 24.dp
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "home_header") {
                    HomeHeaderRow(
                        greeting = stringResource(greetingRes),
                        primaryColor = primaryColor,
                        showEqualizer = showEqualizer,
                        onSearchClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSearchClick()
                        },
                        onEqualizerClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onEqualizerClick()
                        },
                        onSettingsClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSettingsClick()
                        }
                    )
                }

                item(key = "home_hero_card") {
                    Spacer(Modifier.height(12.dp))
                    HomeHeroCard(
                        currentSong = currentSong,
                        hasQueue = hasQueue,
                        isPlaying = isPlaying,
                        totalTrackCount = totalTrackCount,
                        canShuffle = !allSongs.isNullOrEmpty(),
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onTogglePlayPause = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlayPause()
                        },
                        onOpenPlayer = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPlayer()
                        },
                        onShuffleAll = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onShuffleAll()
                        },
                        onSearchClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSearchClick()
                        }
                    )
                }

                item(key = "quick_access_grid") {
                    Spacer(Modifier.height(14.dp))
                    QuickAccessSection(
                        items = quickAccessItems,
                        isWideLayout = isWideLayout,
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onItemClick = { type ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenDetailList(type)
                        }
                    )
                }

                if (jumpBackSongs.isNotEmpty()) {
                    item(key = "jump_back_section") {
                        Spacer(Modifier.height(28.dp))
                        HomeSectionHeader(
                            title = stringResource(R.string.home_jump_back_in),
                            primaryColor = primaryColor,
                            onSeeAllClick = { onOpenDetailList(ContentType.History) }
                        )
                        Spacer(Modifier.height(10.dp))
                        HomeGroupedTrackCard(
                            songs = jumpBackSongs,
                            fullList = historySongs,
                            currentSongId = currentSong.id,
                            isPlaying = isPlaying,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onSongClick = onSongClick,
                            onSongMenuClick = { list, idx, song ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSongMenuClick(list, idx, song)
                            }
                        )
                    }
                }

                if (previewTopAlbums.isNotEmpty()) {
                    item(key = "top_albums_section") {
                        Spacer(Modifier.height(28.dp))
                        HomeSectionHeader(
                            title = stringResource(R.string.top_albums),
                            primaryColor = primaryColor,
                            onSeeAllClick = { onOpenDetailList(ContentType.TopAlbums) }
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = previewTopAlbums,
                                key = { "top_album_${it.id}" }
                            ) { album ->
                                HomeAlbumCard(
                                    album = album,
                                    primaryColor = primaryColor,
                                    onClick = { onAlbumClick(album) }
                                )
                            }
                        }
                    }
                }

                if (previewTopArtists.isNotEmpty()) {
                    item(key = "top_artists_section") {
                        Spacer(Modifier.height(28.dp))
                        HomeSectionHeader(
                            title = stringResource(R.string.top_artists),
                            primaryColor = primaryColor,
                            onSeeAllClick = { onOpenDetailList(ContentType.TopArtists) }
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = previewTopArtists,
                                key = { "top_artist_${it.id}_${it.name}" }
                            ) { artist ->
                                HomeArtistCard(
                                    artist = artist,
                                    primaryColor = primaryColor,
                                    onClick = { onArtistClick(artist) }
                                )
                            }
                        }
                    }
                }

                if (previewRecentAlbums.isNotEmpty()) {
                    item(key = "recent_albums_section") {
                        Spacer(Modifier.height(28.dp))
                        HomeSectionHeader(
                            title = stringResource(R.string.recent_albums),
                            primaryColor = primaryColor,
                            onSeeAllClick = { onOpenDetailList(ContentType.RecentAlbums) }
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = previewRecentAlbums,
                                key = { "recent_album_${it.id}" }
                            ) { album ->
                                HomeAlbumCard(
                                    album = album,
                                    primaryColor = primaryColor,
                                    onClick = { onAlbumClick(album) }
                                )
                            }
                        }
                    }
                }

                if (previewRecentSongs.isNotEmpty()) {
                    item(key = "recent_songs_section") {
                        Spacer(Modifier.height(28.dp))
                        HomeSectionHeader(
                            title = stringResource(R.string.last_added_label),
                            primaryColor = primaryColor,
                            onSeeAllClick = { onOpenDetailList(ContentType.RecentSongs) }
                        )
                        Spacer(Modifier.height(10.dp))
                        HomeGroupedTrackCard(
                            songs = previewRecentSongs,
                            fullList = recentSongs,
                            currentSongId = currentSong.id,
                            isPlaying = isPlaying,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onSongClick = onSongClick,
                            onSongMenuClick = { list, idx, song ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSongMenuClick(list, idx, song)
                            }
                        )
                    }
                }

                if (smartMixes.isNotEmpty()) {
                    item(key = "smart_mixes_section") {
                        Spacer(Modifier.height(28.dp))
                        HomeSectionHeader(
                            title = stringResource(R.string.home_smart_mixes),
                            primaryColor = primaryColor,
                            onSeeAllClick = null
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = smartMixes,
                                key = { "mix_${it.type.name}" }
                            ) { mix ->
                                SmartMixCard(
                                    mix = mix,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenDetailList(mix.type)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeaderRow(
    greeting: String,
    primaryColor: Color,
    showEqualizer: Boolean,
    onSearchClick: () -> Unit,
    onEqualizerClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 14.dp, top = 4.dp, bottom = 2.dp)
    ) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 14.sp,
                maxFontSize = 24.sp,
                stepSize = 0.5.sp
            ),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderTonalActionButton(
                iconRes = R.drawable.ic_search_24dp,
                contentDescription = stringResource(R.string.search_label),
                primaryColor = primaryColor,
                onClick = onSearchClick
            )
            if (showEqualizer) {
                HeaderTonalActionButton(
                    iconRes = R.drawable.ic_equalizer_24dp,
                    contentDescription = stringResource(R.string.equalizer_label),
                    primaryColor = primaryColor,
                    onClick = onEqualizerClick
                )
            }
            HeaderTonalActionButton(
                iconRes = R.drawable.ic_settings_24dp,
                contentDescription = stringResource(R.string.settings_title),
                primaryColor = primaryColor,
                onClick = onSettingsClick
            )
        }
    }
}

@Composable
private fun HeaderTonalActionButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    primaryColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = primaryColor.copy(alpha = 0.08f),
        modifier = Modifier.size(38.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = primaryColor,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun HomeHeroCard(
    currentSong: Song,
    hasQueue: Boolean,
    isPlaying: Boolean,
    totalTrackCount: Int,
    canShuffle: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onTogglePlayPause: () -> Unit,
    onOpenPlayer: () -> Unit,
    onShuffleAll: () -> Unit,
    onSearchClick: () -> Unit
) {
    val resources = LocalResources.current
    val cardBase = lerp(surfaceColor, primaryColor, 0.07f)
    val hasActiveSong = hasQueue && currentSong != Song.emptySong
    val heroClickAction = if (hasActiveSong) onOpenPlayer else if (canShuffle) onShuffleAll else null

    Surface(
        onClick = heroClickAction ?: {},
        enabled = heroClickAction != null,
        shape = RoundedCornerShape(20.dp),
        color = cardBase,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            if (hasActiveSong) {
                MediaImage(
                    model = currentSong,
                    placeholderIcon = R.drawable.ic_music_note_24dp,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isPlaying) {
                            AnimatedEqBars(
                                color = primaryColor,
                                isPlaying = true,
                                modifier = Modifier.size(12.dp, 10.dp)
                            )
                        }
                        Text(
                            text = stringResource(
                                if (isPlaying) R.string.now_playing_title else R.string.home_continue_listening
                            ).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor.copy(alpha = 0.64f),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = currentSong.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSong.displayArtistName(),
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryColor.copy(alpha = 0.66f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (canShuffle) {
                        Surface(
                            onClick = onShuffleAll,
                            shape = CircleShape,
                            color = primaryColor.copy(alpha = 0.11f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_shuffle_24dp),
                                    contentDescription = stringResource(R.string.shuffle_all_label),
                                    tint = primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = primaryColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
                                ),
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.action_pause else R.string.action_play
                                ),
                                tint = surfaceColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(primaryColor.copy(alpha = 0.13f))
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_music_note_24dp),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_ready_to_listen),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (totalTrackCount > 0) {
                        Text(
                            text = resources.getQuantityString(R.plurals.x_tracks, totalTrackCount, totalTrackCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = primaryColor.copy(alpha = 0.66f),
                            maxLines = 1
                        )
                    }
                }

                if (canShuffle) {
                    Surface(
                        onClick = onShuffleAll,
                        shape = CircleShape,
                        color = primaryColor
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_shuffle_24dp),
                                contentDescription = null,
                                tint = surfaceColor,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = stringResource(R.string.app_shortcut_shuffle_all_short),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = surfaceColor
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onSearchClick,
                        shape = CircleShape,
                        color = primaryColor.copy(alpha = 0.12f)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search_24dp),
                            contentDescription = stringResource(R.string.search_label),
                            tint = primaryColor,
                            modifier = Modifier.padding(9.dp).size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccessSection(
    items: List<QuickAccessSpec>,
    isWideLayout: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onItemClick: (ContentType) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        if (isWideLayout) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items.forEach { spec ->
                    QuickAccessTile(
                        spec = spec,
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onClick = { onItemClick(spec.type) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            items.chunked(2).forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { spec ->
                        QuickAccessTile(
                            spec = spec,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onClick = { onItemClick(spec.type) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    spec: QuickAccessSpec,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    val countText = if (spec.count > 0) {
        resources.getQuantityString(R.plurals.x_tracks, spec.count, spec.count)
    } else {
        null
    }

    val tileSurface = lerp(surfaceColor, primaryColor, 0.06f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = tileSurface,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 11.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(primaryColor.copy(alpha = 0.11f))
            ) {
                Icon(
                    painter = painterResource(spec.iconRes),
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(spec.type.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (countText != null) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryColor.copy(alpha = 0.64f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    primaryColor: Color,
    onSeeAllClick: (() -> Unit)?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onSeeAllClick != null) {
            TextButton(onClick = onSeeAllClick) {
                Text(
                    text = stringResource(R.string.home_see_all),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor.copy(alpha = 0.72f)
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_forward_24dp),
                    contentDescription = null,
                    tint = primaryColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeGroupedTrackCard(
    songs: List<Song>,
    fullList: List<Song>,
    currentSongId: Long,
    isPlaying: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onSongClick: (songs: List<Song>, index: Int) -> Unit,
    onSongMenuClick: (songs: List<Song>, index: Int, song: Song) -> Unit
) {
    val cardBase = lerp(surfaceColor, primaryColor, 0.05f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBase,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            songs.forEachIndexed { index, song ->
                HomeSongRow(
                    song = song,
                    isCurrentPlaying = song.id == currentSongId && song.id != -1L && isPlaying,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    onClick = { onSongClick(fullList, index) },
                    onMenuClick = { onSongMenuClick(fullList, index, song) }
                )
                if (index < songs.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = primaryColor.copy(alpha = 0.08f),
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSongRow(
    song: Song,
    isCurrentPlaying: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val artShape = RoundedCornerShape(10.dp)
    val metadataText = remember(song.id, song.artistName, song.duration) {
        formatInlineMetadata(song.displayArtistName(), song.songDurationStr())
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
    ) {
        Crossfade(
            targetState = isCurrentPlaying,
            label = "homeSongEq",
            modifier = Modifier
                .size(46.dp)
                .clip(artShape)
        ) { showEq ->
            if (showEq) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(primaryColor, artShape)
                ) {
                    AnimatedEqBars(
                        color = surfaceColor,
                        isPlaying = true,
                        modifier = Modifier.size(20.dp, 16.dp)
                    )
                }
            } else {
                MediaImage(
                    model = song,
                    placeholderIcon = R.drawable.ic_music_note_24dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isCurrentPlaying) FontWeight.Bold else FontWeight.SemiBold,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metadataText,
                style = MaterialTheme.typography.bodySmall,
                color = primaryColor.copy(alpha = 0.66f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onMenuClick) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert_24dp),
                contentDescription = null,
                tint = primaryColor.copy(alpha = 0.66f)
            )
        }
    }
}

@Composable
private fun HomeAlbumCard(
    album: Album,
    primaryColor: Color,
    onClick: () -> Unit
) {
    val coverShape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(3.dp)
    ) {
        MediaImage(
            model = album,
            placeholderIcon = R.drawable.ic_album_24dp,
            modifier = Modifier
                .size(130.dp)
                .clip(coverShape)
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = album.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = primaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = album.displayArtistName(),
            style = MaterialTheme.typography.bodySmall,
            color = primaryColor.copy(alpha = 0.66f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HomeArtistCard(
    artist: Artist,
    primaryColor: Color,
    onClick: () -> Unit
) {
    val coverShape = CircleShape
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(3.dp)
    ) {
        MediaImage(
            model = artist,
            placeholderIcon = R.drawable.ic_artist_24dp,
            modifier = Modifier
                .size(130.dp)
                .clip(coverShape)
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = artist.displayName(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = primaryColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SmartMixCard(
    mix: SmartMixSpec,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit
) {
    val resources = LocalResources.current
    val cardSurface = lerp(surfaceColor, primaryColor, 0.06f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cardSurface,
        modifier = Modifier.width(198.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(primaryColor.copy(alpha = 0.12f))
                ) {
                    Icon(
                        painter = painterResource(mix.iconRes),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(primaryColor.copy(alpha = 0.08f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = resources.getQuantityString(R.plurals.x_tracks, mix.count, mix.count),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = primaryColor.copy(alpha = 0.74f),
                        maxLines = 1
                    )
                }
            }
            Text(
                text = stringResource(mix.type.titleRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(mix.descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = primaryColor.copy(alpha = 0.66f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
