/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.ui.screen.library.albums

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.asReadableDuration
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.MediaDetailAlbumCard
import com.ttop.audiodeck.ui.component.compose.MediaDetailHeroHeader
import com.ttop.audiodeck.ui.component.compose.MediaDetailSectionHeader
import com.ttop.audiodeck.ui.component.compose.MediaDetailSongRow
import com.ttop.audiodeck.ui.component.compose.MediaDetailWikiSection
import com.ttop.audiodeck.ui.component.compose.rememberDetailBottomClearance
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.shouldUseSplitTabletHeader
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource

@Composable
fun AlbumDetailScreen(
    album: Album,
    isLoading: Boolean,
    similarAlbums: List<Album>,
    moreAlbumsTitle: String,
    wikiTitle: String?,
    wikiContent: String?,
    compactSongView: Boolean,
    showAlbumDuration: Boolean,
    songSortKey: SortKey,
    currentSongId: Long,
    isPlaying: Boolean,
    isTablet: Boolean,
    isEmbedded: Boolean,
    miniPlayerBottomPadding: Dp,
    onNavigateUp: () -> Unit,
    onSubtitleClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSearchClick: () -> Unit,
    onOverflowClick: (() -> Unit)?,
    onSongSortClick: () -> Unit,
    onMoreAlbumsSortClick: () -> Unit,
    onSongClick: (index: Int, song: Song) -> Unit,
    onSongMenuClick: (index: Int, song: Song) -> Unit,
    onSongsSelectionMenuClick: (selectedSongs: List<Song>, clearSelection: () -> Unit) -> Unit,
    onSimilarAlbumClick: (Album) -> Unit,
    onSimilarAlbumMenuClick: (Album) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val surfaceColor = Color(context.surfaceColor())
    val primaryColor = Color(context.primaryColor())

    val useSplitHeader = shouldUseSplitTabletHeader(isTablet, isEmbedded)
    val listState = rememberLazyListState()

    val songs = album.songs
    var selectedSongIds by remember { mutableStateOf(emptySet<Long>()) }
    LaunchedEffect(songs) {
        if (selectedSongIds.isNotEmpty()) {
            val validIds = songs.mapTo(HashSet(songs.size)) { it.id }
            selectedSongIds = selectedSongIds.intersect(validIds)
        }
    }

    val inSelectionMode = selectedSongIds.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedSongIds = emptySet()
    }

    val buttonsOnTop = com.ttop.audiodeck.util.Preferences.bottomButtonsOnTop
    val hasFloatingControls = !isEmbedded || onOverflowClick != null
    val bottomClearance = rememberDetailBottomClearance(isEmbedded, miniPlayerBottomPadding)
    val effectiveBottomPadding = if (inSelectionMode || (!buttonsOnTop && hasFloatingControls)) {
        bottomClearance + 88.dp
    } else {
        bottomClearance + 16.dp
    }

    val albumArtistName = if (!album.albumArtistName.isNullOrEmpty()) {
        album.albumArtistName
    } else {
        album.artistName
    }
    val subtitle = remember(album, albumArtistName, showAlbumDuration) {
        buildInfoString(
            albumArtistName.displayArtistName(),
            album.year.takeIf { it > 0 },
            album.duration.asReadableDuration(readableFormat = true).takeIf { showAlbumDuration }
        )
    }

    val tracksWord = pluralStringResource(R.plurals.tracks, album.songCount)
    val songsSectionTitle = remember(tracksWord, album.songCount) {
        buildInfoString(tracksWord, album.songCount.takeIf { it > 1 }?.toString())
    }

    Scaffold(
        containerColor = surfaceColor,
        contentWindowInsets = if (isEmbedded) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        }
    ) { innerPadding ->
        val backdropState = rememberUiEffectBackdropState()
        CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .uiEffectBackdropSource(backdropState)
            ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = primaryColor,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (useSplitHeader) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = effectiveBottomPadding)
                    ) {
                        MediaDetailHeroHeader(
                            imageModel = album,
                            placeholderIcon = R.drawable.ic_album_24dp,
                            title = album.name,
                            subtitle = subtitle,
                            actionsEnabled = songs.isNotEmpty(),
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onSubtitleClick = onSubtitleClick,
                            onPlayClick = onPlayAll,
                            onShuffleClick = onShuffleAll,
                            onSearchClick = onSearchClick
                        )
                    }

                    AlbumDetailContentList(
                        album = album,
                        songs = songs,
                        subtitle = subtitle,
                        songsSectionTitle = songsSectionTitle,
                        similarAlbums = similarAlbums,
                        moreAlbumsTitle = moreAlbumsTitle,
                        wikiTitle = wikiTitle,
                        wikiContent = wikiContent,
                        includeInlineHeader = false,
                        reserveTopButtonSpace = false,
                        compactSongView = compactSongView,
                        songSortKey = songSortKey,
                        currentSongId = currentSongId,
                        isPlaying = isPlaying,
                        selectedSongIds = selectedSongIds,
                        inSelectionMode = inSelectionMode,
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        listState = listState,
                        bottomPadding = effectiveBottomPadding,
                        onSubtitleClick = onSubtitleClick,
                        onPlayAll = onPlayAll,
                        onShuffleAll = onShuffleAll,
                        onSearchClick = onSearchClick,
                        onSongSortClick = onSongSortClick,
                        onMoreAlbumsSortClick = onMoreAlbumsSortClick,
                        onSongClick = { index, song ->
                            if (inSelectionMode) {
                                selectedSongIds = if (song.id in selectedSongIds) {
                                    selectedSongIds - song.id
                                } else {
                                    selectedSongIds + song.id
                                }
                            } else {
                                onSongClick(index, song)
                            }
                        },
                        onSongLongClick = { song ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedSongIds = if (song.id in selectedSongIds) {
                                selectedSongIds - song.id
                            } else {
                                selectedSongIds + song.id
                            }
                        },
                        onSongMenuClick = { index, song ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSongMenuClick(index, song)
                        },
                        onSimilarAlbumClick = onSimilarAlbumClick,
                        onSimilarAlbumMenuClick = { similar ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSimilarAlbumMenuClick(similar)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                AlbumDetailContentList(
                    album = album,
                    songs = songs,
                    subtitle = subtitle,
                    songsSectionTitle = songsSectionTitle,
                    similarAlbums = similarAlbums,
                    moreAlbumsTitle = moreAlbumsTitle,
                    wikiTitle = wikiTitle,
                    wikiContent = wikiContent,
                    includeInlineHeader = true,
                    reserveTopButtonSpace = hasFloatingControls,
                    compactSongView = compactSongView,
                    songSortKey = songSortKey,
                    currentSongId = currentSongId,
                    isPlaying = isPlaying,
                    selectedSongIds = selectedSongIds,
                    inSelectionMode = inSelectionMode,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    listState = listState,
                    bottomPadding = effectiveBottomPadding,
                    onSubtitleClick = onSubtitleClick,
                    onPlayAll = onPlayAll,
                    onShuffleAll = onShuffleAll,
                    onSearchClick = onSearchClick,
                    onSongSortClick = onSongSortClick,
                    onMoreAlbumsSortClick = onMoreAlbumsSortClick,
                    onSongClick = { index, song ->
                        if (inSelectionMode) {
                            selectedSongIds = if (song.id in selectedSongIds) {
                                selectedSongIds - song.id
                            } else {
                                selectedSongIds + song.id
                            }
                        } else {
                            onSongClick(index, song)
                        }
                    },
                    onSongLongClick = { song ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedSongIds = if (song.id in selectedSongIds) {
                            selectedSongIds - song.id
                        } else {
                            selectedSongIds + song.id
                        }
                    },
                    onSongMenuClick = { index, song ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSongMenuClick(index, song)
                    },
                    onSimilarAlbumClick = onSimilarAlbumClick,
                    onSimilarAlbumMenuClick = { similar ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSimilarAlbumMenuClick(similar)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            }

            DetailFloatingBottomControls(
                isEmbedded = isEmbedded,
                selectedCount = selectedSongIds.size,
                allSelected = songs.isNotEmpty() && selectedSongIds.size >= songs.size,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                bottomClearance = bottomClearance,
                onNavigateUp = onNavigateUp,
                onClearSelection = { selectedSongIds = emptySet() },
                onToggleSelectAll = {
                    selectedSongIds = if (selectedSongIds.size >= songs.size) {
                        emptySet()
                    } else {
                        songs.mapTo(LinkedHashSet(songs.size)) { it.id }
                    }
                },
                onSelectionOverflowClick = {
                    val selected = songs.filter { it.id in selectedSongIds }
                    if (selected.isNotEmpty()) {
                        onSongsSelectionMenuClick(selected) { selectedSongIds = emptySet() }
                    }
                },
                onOverflowClick = onOverflowClick
            )
        }
        }
    }
}

@Composable
private fun AlbumDetailContentList(
    album: Album,
    songs: List<Song>,
    subtitle: String,
    songsSectionTitle: String,
    similarAlbums: List<Album>,
    moreAlbumsTitle: String,
    wikiTitle: String?,
    wikiContent: String?,
    includeInlineHeader: Boolean,
    reserveTopButtonSpace: Boolean,
    compactSongView: Boolean,
    songSortKey: SortKey,
    currentSongId: Long,
    isPlaying: Boolean,
    selectedSongIds: Set<Long>,
    inSelectionMode: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    listState: androidx.compose.foundation.lazy.LazyListState,
    bottomPadding: Dp,
    onSubtitleClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSearchClick: () -> Unit,
    onSongSortClick: () -> Unit,
    onMoreAlbumsSortClick: () -> Unit,
    onSongClick: (index: Int, song: Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onSongMenuClick: (index: Int, song: Song) -> Unit,
    onSimilarAlbumClick: (Album) -> Unit,
    onSimilarAlbumMenuClick: (Album) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = modifier
    ) {
        if (includeInlineHeader) {
            item(key = "album_header") {
                MediaDetailHeroHeader(
                    imageModel = album,
                    placeholderIcon = R.drawable.ic_album_24dp,
                    title = album.name,
                    subtitle = subtitle,
                    actionsEnabled = songs.isNotEmpty(),
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    onSubtitleClick = onSubtitleClick,
                    onPlayClick = onPlayAll,
                    onShuffleClick = onShuffleAll,
                    onSearchClick = onSearchClick,
                    reserveTopButtonSpace = reserveTopButtonSpace
                )
            }
        }

        item(key = "songs_header") {
            MediaDetailSectionHeader(
                title = songsSectionTitle,
                primaryColor = primaryColor,
                onSortClick = onSongSortClick
            )
        }

        itemsIndexed(
            items = songs,
            key = { index, song -> "song_${song.id}_$index" }
        ) { index, song ->
            val isCurrentPlaying = song.id == currentSongId && song.id != -1L && isPlaying
            MediaDetailSongRow(
                song = song,
                sortKey = songSortKey,
                compact = compactSongView,
                isCurrentPlaying = isCurrentPlaying,
                isSelected = song.id in selectedSongIds,
                inSelectionMode = inSelectionMode,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                onClick = { onSongClick(index, song) },
                onLongClick = { onSongLongClick(song) },
                onMenuClick = { onSongMenuClick(index, song) }
            )
        }

        if (similarAlbums.isNotEmpty()) {
            item(key = "more_albums_header") {
                MediaDetailSectionHeader(
                    title = moreAlbumsTitle,
                    primaryColor = primaryColor,
                    onSortClick = onMoreAlbumsSortClick,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item(key = "more_albums_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = similarAlbums,
                        key = { "similar_album_${it.id}" }
                    ) { similar ->
                        MediaDetailAlbumCard(
                            album = similar,
                            primaryColor = primaryColor,
                            onClick = { onSimilarAlbumClick(similar) },
                            onLongClick = { onSimilarAlbumMenuClick(similar) },
                            modifier = Modifier.width(148.dp)
                        )
                    }
                }
            }
        }

        if (!wikiContent.isNullOrBlank()) {
            item(key = "album_wiki") {
                MediaDetailWikiSection(
                    title = wikiTitle.orEmpty(),
                    content = wikiContent,
                    primaryColor = primaryColor
                )
            }
        }
    }
}
