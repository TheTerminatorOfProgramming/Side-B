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

package com.ttop.audiodeck.ui.screen.library.artists

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.artistInfo
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.MediaDetailAlbumCard
import com.ttop.audiodeck.ui.component.compose.MediaDetailArtistCard
import com.ttop.audiodeck.ui.component.compose.MediaDetailHeroHeader
import com.ttop.audiodeck.ui.component.compose.MediaDetailSectionHeader
import com.ttop.audiodeck.ui.component.compose.MediaDetailSongRow
import com.ttop.audiodeck.ui.component.compose.MediaDetailWikiSection
import com.ttop.audiodeck.ui.component.compose.rememberDetailBottomClearance
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.shouldUseSplitTabletHeader
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource

@Composable
fun ArtistDetailScreen(
    artist: Artist,
    isLoading: Boolean,
    horizontalAlbums: Boolean,
    compactSongView: Boolean,
    songSortKey: SortKey,
    similarArtists: List<Artist>,
    wikiTitle: String?,
    wikiContent: String?,
    albumGridColumns: Int,
    currentSongId: Long,
    isPlaying: Boolean,
    isTablet: Boolean,
    isEmbedded: Boolean,
    miniPlayerBottomPadding: Dp,
    onNavigateUp: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSearchClick: () -> Unit,
    onOverflowClick: () -> Unit,
    onAlbumSortClick: () -> Unit,
    onSongSortClick: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onAlbumMenuClick: (Album) -> Unit,
    onSongClick: (index: Int, song: Song) -> Unit,
    onSongMenuClick: (index: Int, song: Song) -> Unit,
    onSongsSelectionMenuClick: (selectedSongs: List<Song>, clearSelection: () -> Unit) -> Unit,
    onSimilarArtistClick: (Artist) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val surfaceColor = Color(context.surfaceColor())
    val primaryColor = Color(context.primaryColor())

    val useSplitHeader = shouldUseSplitTabletHeader(isTablet, isEmbedded)
    val listState = rememberLazyListState()

    val songs = remember(artist) { artist.sortedSongs }
    val albums = remember(artist, horizontalAlbums) {
        if (horizontalAlbums) artist.sortedAlbums else artist.albums
    }
    val hasAlbums = remember(artist) { artist.sortedAlbums.isNotEmpty() }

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
    val bottomClearance = rememberDetailBottomClearance(isEmbedded, miniPlayerBottomPadding)
    val effectiveBottomPadding = if (inSelectionMode || !buttonsOnTop) bottomClearance + 88.dp else bottomClearance + 16.dp

    val displayName = remember(artist) { artist.displayName() }
    val subtitle = remember(artist, context) { artist.artistInfo(context) }
    val albumsHeaderTitle = pluralStringResource(R.plurals.albums, artist.albumCount)
    val songsHeaderTitle = pluralStringResource(R.plurals.tracks, artist.songCount)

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
                            imageModel = artist,
                            placeholderIcon = R.drawable.ic_artist_24dp,
                            title = displayName,
                            subtitle = subtitle,
                            actionsEnabled = songs.isNotEmpty(),
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onPlayClick = onPlayAll,
                            onShuffleClick = onShuffleAll,
                            onSearchClick = onSearchClick
                        )
                    }

                    ArtistDetailContentList(
                        artist = artist,
                        displayName = displayName,
                        subtitle = subtitle,
                        hasAlbums = hasAlbums,
                        albums = albums,
                        horizontalAlbums = horizontalAlbums,
                        albumGridColumns = albumGridColumns,
                        albumsHeaderTitle = albumsHeaderTitle,
                        songs = songs,
                        songsHeaderTitle = songsHeaderTitle,
                        similarArtists = similarArtists,
                        wikiTitle = wikiTitle,
                        wikiContent = wikiContent,
                        includeInlineHeader = false,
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
                        onPlayAll = onPlayAll,
                        onShuffleAll = onShuffleAll,
                        onSearchClick = onSearchClick,
                        onAlbumSortClick = onAlbumSortClick,
                        onSongSortClick = onSongSortClick,
                        onAlbumClick = onAlbumClick,
                        onAlbumMenuClick = { album ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAlbumMenuClick(album)
                        },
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
                        onSimilarArtistClick = onSimilarArtistClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                ArtistDetailContentList(
                    artist = artist,
                    displayName = displayName,
                    subtitle = subtitle,
                    hasAlbums = hasAlbums,
                    albums = albums,
                    horizontalAlbums = horizontalAlbums,
                    albumGridColumns = albumGridColumns,
                    albumsHeaderTitle = albumsHeaderTitle,
                    songs = songs,
                    songsHeaderTitle = songsHeaderTitle,
                    similarArtists = similarArtists,
                    wikiTitle = wikiTitle,
                    wikiContent = wikiContent,
                    includeInlineHeader = true,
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
                    onPlayAll = onPlayAll,
                    onShuffleAll = onShuffleAll,
                    onSearchClick = onSearchClick,
                    onAlbumSortClick = onAlbumSortClick,
                    onSongSortClick = onSongSortClick,
                    onAlbumClick = onAlbumClick,
                    onAlbumMenuClick = { album ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAlbumMenuClick(album)
                    },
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
                    onSimilarArtistClick = onSimilarArtistClick,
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
private fun ArtistDetailContentList(
    artist: Artist,
    displayName: String,
    subtitle: String,
    hasAlbums: Boolean,
    albums: List<Album>,
    horizontalAlbums: Boolean,
    albumGridColumns: Int,
    albumsHeaderTitle: String,
    songs: List<Song>,
    songsHeaderTitle: String,
    similarArtists: List<Artist>,
    wikiTitle: String?,
    wikiContent: String?,
    includeInlineHeader: Boolean,
    compactSongView: Boolean,
    songSortKey: SortKey,
    currentSongId: Long,
    isPlaying: Boolean,
    selectedSongIds: Set<Long>,
    inSelectionMode: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    listState: LazyListState,
    bottomPadding: Dp,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSearchClick: () -> Unit,
    onAlbumSortClick: () -> Unit,
    onSongSortClick: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onAlbumMenuClick: (Album) -> Unit,
    onSongClick: (index: Int, song: Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onSongMenuClick: (index: Int, song: Song) -> Unit,
    onSimilarArtistClick: (Artist) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeColumns = albumGridColumns.coerceAtLeast(2)
    val albumRows = remember(albums, horizontalAlbums, safeColumns) {
        if (!horizontalAlbums) albums.chunked(safeColumns) else emptyList()
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = modifier
    ) {
        if (includeInlineHeader) {
            item(key = "artist_header") {
                MediaDetailHeroHeader(
                    imageModel = artist,
                    placeholderIcon = R.drawable.ic_artist_24dp,
                    title = displayName,
                    subtitle = subtitle,
                    actionsEnabled = songs.isNotEmpty(),
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    onPlayClick = onPlayAll,
                    onShuffleClick = onShuffleAll,
                    onSearchClick = onSearchClick
                )
            }
        }

        if (hasAlbums && albums.isNotEmpty()) {
            item(key = "albums_header") {
                MediaDetailSectionHeader(
                    title = albumsHeaderTitle,
                    primaryColor = primaryColor,
                    onSortClick = onAlbumSortClick
                )
            }

            if (horizontalAlbums) {
                item(key = "albums_horizontal") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = albums,
                            key = { "artist_h_album_${it.id}" }
                        ) { album ->
                            MediaDetailAlbumCard(
                                album = album,
                                primaryColor = primaryColor,
                                onClick = { onAlbumClick(album) },
                                onLongClick = { onAlbumMenuClick(album) },
                                modifier = Modifier.width(148.dp)
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = albumRows,
                    key = { rowIndex, row -> "album_row_${rowIndex}_${row.first().id}" }
                ) { _, rowAlbums ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        rowAlbums.forEach { album ->
                            MediaDetailAlbumCard(
                                album = album,
                                primaryColor = primaryColor,
                                onClick = { onAlbumClick(album) },
                                onLongClick = { onAlbumMenuClick(album) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(safeColumns - rowAlbums.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item(key = "songs_header") {
            MediaDetailSectionHeader(
                title = songsHeaderTitle,
                primaryColor = primaryColor,
                onSortClick = onSongSortClick,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        itemsIndexed(
            items = songs,
            key = { index, song -> "artist_song_${song.id}_$index" }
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

        if (similarArtists.isNotEmpty()) {
            item(key = "similar_artists_header") {
                MediaDetailSectionHeader(
                    title = stringResource(R.string.similar_artists),
                    primaryColor = primaryColor,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item(key = "similar_artists_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = similarArtists,
                        key = { "similar_artist_${it.id}_${it.name}" }
                    ) { similar ->
                        MediaDetailArtistCard(
                            artist = similar,
                            primaryColor = primaryColor,
                            onClick = { onSimilarArtistClick(similar) },
                            modifier = Modifier.width(124.dp)
                        )
                    }
                }
            }
        }

        if (!wikiContent.isNullOrBlank()) {
            item(key = "artist_wiki") {
                MediaDetailWikiSection(
                    title = wikiTitle.orEmpty(),
                    content = wikiContent,
                    primaryColor = primaryColor
                )
            }
        }
    }
}
