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

package com.ttop.audiodeck.ui.screen.library.search

import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentContainerView
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowLayoutInfo
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.component.compose.shouldShowMasterDetailEmptyState
import com.ttop.audiodeck.coil.DEFAULT_ALBUM_IMAGE
import com.ttop.audiodeck.coil.DEFAULT_ARTIST_IMAGE
import com.ttop.audiodeck.coil.DEFAULT_GENRE_IMAGE
import com.ttop.audiodeck.coil.DEFAULT_PLAYLIST_IMAGE
import com.ttop.audiodeck.coil.DEFAULT_SONG_IMAGE
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.search.SearchQuery
import com.ttop.audiodeck.extensions.media.albumInfo
import com.ttop.audiodeck.extensions.media.artistInfo
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.media.songInfo
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import kotlin.math.roundToInt

sealed interface SearchListEntry {
    data class SectionHeader(val title: String) : SearchListEntry
    data object RecentHeader : SearchListEntry
    data class RecentEntry(val query: String) : SearchListEntry
    data class SongEntry(val song: Song) : SearchListEntry
    data class AlbumEntry(val album: Album) : SearchListEntry
    data class ArtistEntry(val artist: Artist) : SearchListEntry
    data class PlaylistEntry(val playlist: PlaylistWithSongs) : SearchListEntry
    data class GenreEntry(val genre: Genre) : SearchListEntry
}

internal data class SearchTwoPaneGeometry(
    val leftPaneWidthPx: Int,
    val dividerWidthPx: Int
)

internal fun computeSearchTwoPaneGeometry(
    containerWidthPx: Int,
    containerLeftInWindowPx: Int,
    isRtl: Boolean,
    minLeftPanePx: Int,
    maxFlatLeftPanePx: Int,
    minRightPanePx: Int,
    defaultDividerWidthPx: Int,
    verticalFoldLeftPx: Int? = null,
    verticalFoldRightPx: Int? = null
): SearchTwoPaneGeometry {
    if (containerWidthPx <= 0) {
        return SearchTwoPaneGeometry(minLeftPanePx, defaultDividerWidthPx)
    }

    if (verticalFoldLeftPx != null && verticalFoldRightPx != null) {
        val startPaneToFold = if (isRtl) {
            (containerLeftInWindowPx + containerWidthPx) - verticalFoldRightPx
        } else {
            verticalFoldLeftPx - containerLeftInWindowPx
        }
        val foldWidth = (verticalFoldRightPx - verticalFoldLeftPx).coerceAtLeast(defaultDividerWidthPx)
        val remainingEndPane = containerWidthPx - startPaneToFold - foldWidth
        if (startPaneToFold >= minLeftPanePx && remainingEndPane >= minRightPanePx) {
            return SearchTwoPaneGeometry(
                leftPaneWidthPx = startPaneToFold,
                dividerWidthPx = foldWidth
            )
        }
    }

    val safeMax = minOf(maxFlatLeftPanePx, (containerWidthPx - minRightPanePx).coerceAtLeast(minLeftPanePx))
    val leftWidth = (containerWidthPx * 0.45f).toInt().coerceIn(minLeftPanePx, safeMax)
    return SearchTwoPaneGeometry(leftPaneWidthPx = leftWidth, dividerWidthPx = defaultDividerWidthPx)
}

/**
 * Reorders section headers so that when displayed in a bottom-to-top LazyColumn
 * (`reverseLayout = true`), each section header appears visually above its items while
 * the top-ranked items sit closest to the bottom search bar.
 */
internal fun formatSearchResultsForBottomUp(results: List<Any>): List<SearchListEntry> {
    if (results.isEmpty()) return emptyList()
    if (results.none { it is String }) {
        return results.mapNotNull(::toSearchListEntry)
    }

    val formatted = ArrayList<SearchListEntry>(results.size)
    var currentHeader: String? = null
    val currentItems = ArrayList<SearchListEntry>()

    fun flushSection() {
        if (currentItems.isNotEmpty()) {
            formatted.addAll(currentItems)
            currentItems.clear()
        }
        currentHeader?.let {
            formatted.add(SearchListEntry.SectionHeader(it))
            currentHeader = null
        }
    }

    for (item in results) {
        if (item is String) {
            flushSection()
            currentHeader = item
        } else {
            toSearchListEntry(item)?.let(currentItems::add)
        }
    }
    flushSection()
    return formatted
}

internal fun buildSearchDisplayEntries(
    query: String,
    hasActiveSearchFilter: Boolean,
    results: List<Any>,
    recentSearches: List<String>
): List<SearchListEntry> {
    return if (query.isBlank()) {
        if (!hasActiveSearchFilter && recentSearches.isNotEmpty()) {
            buildList(recentSearches.size + 1) {
                recentSearches.forEach { add(SearchListEntry.RecentEntry(it)) }
                add(SearchListEntry.RecentHeader)
            }
        } else {
            emptyList()
        }
    } else {
        formatSearchResultsForBottomUp(results)
    }
}

private fun toSearchListEntry(item: Any): SearchListEntry? = when (item) {
    is Song -> SearchListEntry.SongEntry(item)
    is Album -> SearchListEntry.AlbumEntry(item)
    is Artist -> SearchListEntry.ArtistEntry(item)
    is PlaylistWithSongs -> SearchListEntry.PlaylistEntry(item)
    is Genre -> SearchListEntry.GenreEntry(item)
    is String -> SearchListEntry.SectionHeader(item)
    else -> null
}

internal fun searchDetailKeyFor(entry: SearchListEntry): String? = when (entry) {
    is SearchListEntry.AlbumEntry -> "album_${entry.album.id}"
    is SearchListEntry.ArtistEntry -> "artist_${entry.artist.id}_${entry.artist.name}"
    is SearchListEntry.PlaylistEntry -> "playlist_${entry.playlist.playlistEntity.playListId}"
    is SearchListEntry.GenreEntry -> "genre_${entry.genre.id}_${entry.genre.name}"
    else -> null
}

internal fun isDetailKeyCompatibleWithSearchMode(
    detailKey: String,
    selectedMode: SearchQuery.FilterMode?
): Boolean = when (selectedMode) {
    null -> true
    SearchQuery.FilterMode.Songs -> false
    SearchQuery.FilterMode.Albums -> detailKey.startsWith("album_")
    SearchQuery.FilterMode.Artists -> detailKey.startsWith("artist_")
    SearchQuery.FilterMode.Playlists -> detailKey.startsWith("playlist_")
    SearchQuery.FilterMode.Genres -> detailKey.startsWith("genre_")
}

internal fun shouldKeepSelectedSearchDetail(
    selectedDetailKey: String?,
    query: String,
    selectedMode: SearchQuery.FilterMode?,
    rawResults: List<Any>
): Boolean {
    if (selectedDetailKey == null) return false
    if (query.isBlank()) return false
    if (!isDetailKeyCompatibleWithSearchMode(selectedDetailKey, selectedMode)) return false
    return rawResults.any { item ->
        val entry = toSearchListEntry(item)
        entry != null && searchDetailKeyFor(entry) == selectedDetailKey
    }
}

internal fun isSelectableSearchEntry(entry: SearchListEntry): Boolean =
    entry !is SearchListEntry.SectionHeader && entry !is SearchListEntry.RecentHeader

internal fun findNextSelectableSearchIndex(
    entries: List<SearchListEntry>,
    fromIndex: Int,
    direction: Int
): Int {
    if (entries.isEmpty()) return -1
    var pos = if (fromIndex < 0) {
        if (direction > 0) 0 else return -1
    } else {
        fromIndex + direction
    }
    while (pos in entries.indices) {
        if (isSelectableSearchEntry(entries[pos])) return pos
        pos += direction
    }
    return -1
}

internal fun findHighlightRanges(text: String, query: String): List<IntRange> {
    val trimmedQuery = query.trim()
    if (trimmedQuery.isBlank() || text.isBlank()) return emptyList()
    val lowerText = text.lowercase()
    val lowerQuery = trimmedQuery.lowercase()

    val ranges = mutableListOf<IntRange>()
    var startIndex = lowerText.indexOf(lowerQuery)
    while (startIndex >= 0) {
        ranges.add(startIndex until (startIndex + lowerQuery.length))
        startIndex = lowerText.indexOf(lowerQuery, startIndex + lowerQuery.length)
    }

    if (ranges.isEmpty() && lowerQuery.contains(' ')) {
        val tokens = lowerQuery.split(' ').filter { it.length >= 2 }.distinct()
        for (token in tokens) {
            var idx = lowerText.indexOf(token)
            while (idx >= 0) {
                ranges.add(idx until (idx + token.length))
                idx = lowerText.indexOf(token, idx + token.length)
            }
        }
    }
    return ranges
}

private fun buildHighlightedAnnotatedString(
    text: String,
    query: String,
    primaryColor: Color
): AnnotatedString {
    val ranges = findHighlightRanges(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    val highlightBg = primaryColor.copy(alpha = 0.20f)
    return buildAnnotatedString {
        append(text)
        for (range in ranges) {
            val endExclusive = (range.last + 1).coerceAtMost(text.length)
            if (range.first in 0 until endExclusive) {
                addStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        background = highlightBg
                    ),
                    start = range.first,
                    end = endExclusive
                )
            }
        }
    }
}

@Composable
fun SearchScreen(
    query: String,
    searchHint: String,
    hasActiveSearchFilter: Boolean,
    visibleModes: List<SearchQuery.FilterMode>,
    selectedMode: SearchQuery.FilterMode?,
    isModeSelectionRequired: Boolean,
    filterCounts: Map<SearchQuery.FilterMode, Int>,
    rawResults: List<Any>,
    recentSearches: List<String>,
    isTablet: Boolean,
    isMasterDetailActive: Boolean,
    selectedDetailKey: String?,
    rootBottomMargin: Dp,
    windowLayoutInfo: WindowLayoutInfo?,
    autoFocusKeyboard: Boolean,
    focusAndScrollTopTrigger: Int,
    onQueryChange: (String) -> Unit,
    onModeSelect: (SearchQuery.FilterMode?) -> Unit,
    onBackClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onSubmitQuery: (String) -> Unit,
    onRecentSearchClick: (String) -> Unit,
    onRecentSearchRemove: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMenuClick: (Song) -> Unit,
    onSongsSelectionAction: (List<Song>, onHandled: () -> Unit) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onAlbumMenuClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onArtistMenuClick: (Artist) -> Unit,
    onPlaylistClick: (PlaylistWithSongs) -> Unit,
    onPlaylistMenuClick: (PlaylistWithSongs) -> Unit,
    onGenreClick: (Genre) -> Unit,
    onDetailContainerAttached: (FragmentContainerView) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val primaryColor = Color(context.primaryColor())
    val surfaceColor = Color(context.surfaceColor())

    val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val horizInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val rawLeftDp = with(density) { horizInsets.getLeft(density, layoutDirection).toDp() }
    val rawRightDp = with(density) { horizInsets.getRight(density, layoutDirection).toDp() }
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val leftPaddingDp = if (isTablet && !isRtl) 0.dp else rawLeftDp
    val rightPaddingDp = if (isTablet && isRtl) 0.dp else rawRightDp

    val totalBottomClearance = rootBottomMargin + navBarBottomDp
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val totalBottomClearancePx = with(density) { totalBottomClearance.roundToPx() }.coerceAtLeast(0)
    val bottomContainerPaddingDp = with(density) {
        maxOf(imeBottomPx, totalBottomClearancePx).coerceAtLeast(0).toDp()
    }

    val entries = remember(query, hasActiveSearchFilter, rawResults, recentSearches) {
        buildSearchDisplayEntries(
            query = query,
            hasActiveSearchFilter = hasActiveSearchFilter,
            results = rawResults,
            recentSearches = recentSearches
        )
    }

    var containerWidthPx by remember { mutableIntStateOf(0) }
    var containerLeftInWindowPx by remember { mutableIntStateOf(0) }

    val verticalFold = remember(windowLayoutInfo) {
        windowLayoutInfo?.displayFeatures
            ?.asSequence()
            ?.filterIsInstance<FoldingFeature>()
            ?.firstOrNull {
                it.orientation == FoldingFeature.Orientation.VERTICAL &&
                    (it.isSeparating || it.state == FoldingFeature.State.HALF_OPENED)
            }
    }

    val twoPaneGeometry = remember(
        containerWidthPx,
        containerLeftInWindowPx,
        isRtl,
        verticalFold,
        density
    ) {
        val minLeftPx = with(density) { 280.dp.roundToPx() }
        val maxFlatLeftPx = with(density) { 460.dp.roundToPx() }
        val minRightPx = with(density) { 280.dp.roundToPx() }
        val defaultDividerPx = with(density) { 2.dp.roundToPx() }
        computeSearchTwoPaneGeometry(
            containerWidthPx = containerWidthPx,
            containerLeftInWindowPx = containerLeftInWindowPx,
            isRtl = isRtl,
            minLeftPanePx = minLeftPx,
            maxFlatLeftPanePx = maxFlatLeftPx,
            minRightPanePx = minRightPx,
            defaultDividerWidthPx = defaultDividerPx,
            verticalFoldLeftPx = verticalFold?.bounds?.left,
            verticalFoldRightPx = verticalFold?.bounds?.right
        )
    }

    val leftPaneWidthDp = if (containerWidthPx > 0) {
        with(density) { twoPaneGeometry.leftPaneWidthPx.toDp() }
    } else {
        360.dp
    }
    val dividerWidthDp = with(density) { twoPaneGeometry.dividerWidthPx.toDp() }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var keyboardFocusedIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(entries) {
        keyboardFocusedIndex = -1
        if (entries.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(keyboardFocusedIndex) {
        if (keyboardFocusedIndex in entries.indices) {
            listState.animateScrollToItem(keyboardFocusedIndex)
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    LaunchedEffect(autoFocusKeyboard) {
        if (autoFocusKeyboard) {
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    LaunchedEffect(focusAndScrollTopTrigger) {
        if (focusAndScrollTopTrigger > 0) {
            listState.scrollToItem(0)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    fun activateEntry(entry: SearchListEntry) {
        when (entry) {
            is SearchListEntry.SongEntry -> onSongClick(entry.song)
            is SearchListEntry.AlbumEntry -> {
                keyboardController?.hide()
                focusManager.clearFocus()
                onAlbumClick(entry.album)
            }
            is SearchListEntry.ArtistEntry -> {
                keyboardController?.hide()
                focusManager.clearFocus()
                onArtistClick(entry.artist)
            }
            is SearchListEntry.PlaylistEntry -> {
                keyboardController?.hide()
                focusManager.clearFocus()
                onPlaylistClick(entry.playlist)
            }
            is SearchListEntry.GenreEntry -> {
                keyboardController?.hide()
                focusManager.clearFocus()
                onGenreClick(entry.genre)
            }
            is SearchListEntry.RecentEntry -> onRecentSearchClick(entry.query)
            SearchListEntry.RecentHeader,
            is SearchListEntry.SectionHeader -> Unit
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceColor)
            .padding(
                top = statusBarTopDp,
                start = if (isRtl) rightPaddingDp else leftPaddingDp,
                end = if (isRtl) leftPaddingDp else rightPaddingDp
            )
    ) {
        if (isMasterDetailActive) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            containerWidthPx = coords.size.width
                            containerLeftInWindowPx = coords.positionInWindow().x.roundToInt()
                        }
                ) {
                    SearchMasterPane(
                        query = query,
                        entries = entries,
                        listState = listState,
                        keyboardFocusedIndex = keyboardFocusedIndex,
                        selectedDetailKey = selectedDetailKey,
                        bottomListPaddingDp = 8.dp,
                        emptyStateBottomPaddingDp = 0.dp,
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onRecentSearchClick = onRecentSearchClick,
                        onRecentSearchRemove = onRecentSearchRemove,
                        onClearRecentSearches = onClearRecentSearches,
                        onSongClick = onSongClick,
                        onSongMenuClick = onSongMenuClick,
                        onSongsSelectionAction = onSongsSelectionAction,
                        onAlbumClick = onAlbumClick,
                        onAlbumMenuClick = onAlbumMenuClick,
                        onArtistClick = onArtistClick,
                        onArtistMenuClick = onArtistMenuClick,
                        onPlaylistClick = onPlaylistClick,
                        onPlaylistMenuClick = onPlaylistMenuClick,
                        onGenreClick = onGenreClick,
                        modifier = Modifier
                            .width(leftPaneWidthDp)
                            .fillMaxHeight()
                    )

                    Box(
                        modifier = Modifier
                            .width(dividerWidthDp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(primaryColor.copy(alpha = 0.5f))
                        )
                    }

                    var hasAttachedDetailView by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                FragmentContainerView(ctx).apply {
                                    id = R.id.search_detail_fragment_container
                                    setOnHierarchyChangeListener(
                                        object : ViewGroup.OnHierarchyChangeListener {
                                            override fun onChildViewAdded(parent: View?, child: View?) {
                                                hasAttachedDetailView = childCount > 0
                                            }

                                            override fun onChildViewRemoved(parent: View?, child: View?) {
                                                hasAttachedDetailView = childCount > 0
                                            }
                                        }
                                    )
                                    hasAttachedDetailView = childCount > 0
                                    onDetailContainerAttached(this)
                                }
                            },
                            update = { container ->
                                hasAttachedDetailView = container.childCount > 0
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (shouldShowMasterDetailEmptyState(selectedDetailKey, hasAttachedDetailView)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.master_detail_select_search_result),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = primaryColor.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = primaryColor.copy(alpha = 0.16f)
                )

                SearchBottomControls(
                    query = query,
                    searchHint = searchHint,
                    hasActiveSearchFilter = hasActiveSearchFilter,
                    visibleModes = visibleModes,
                    selectedMode = selectedMode,
                    isModeSelectionRequired = isModeSelectionRequired,
                    filterCounts = filterCounts,
                    entries = entries,
                    keyboardFocusedIndex = keyboardFocusedIndex,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    searchFocusRequester = searchFocusRequester,
                    onQueryChange = onQueryChange,
                    onModeSelect = onModeSelect,
                    onBackClick = onBackClick,
                    onVoiceSearchClick = onVoiceSearchClick,
                    onSubmitQuery = onSubmitQuery,
                    onKeyboardFocusedIndexChange = { keyboardFocusedIndex = it },
                    onActivateEntry = ::activateEntry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(surfaceColor)
                        .padding(bottom = bottomContainerPaddingDp)
                )
            }
        } else {
            var bottomControlsHeightPx by remember { mutableIntStateOf(0) }
            val bottomControlsHeightDp = with(density) { bottomControlsHeightPx.toDp() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        containerWidthPx = coords.size.width
                        containerLeftInWindowPx = coords.positionInWindow().x.roundToInt()
                    }
            ) {
                SearchMasterPane(
                    query = query,
                    entries = entries,
                    listState = listState,
                    keyboardFocusedIndex = keyboardFocusedIndex,
                    selectedDetailKey = null,
                    bottomListPaddingDp = bottomControlsHeightDp + 8.dp,
                    emptyStateBottomPaddingDp = bottomControlsHeightDp,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    onRecentSearchClick = onRecentSearchClick,
                    onRecentSearchRemove = onRecentSearchRemove,
                    onClearRecentSearches = onClearRecentSearches,
                    onSongClick = onSongClick,
                    onSongMenuClick = onSongMenuClick,
                    onSongsSelectionAction = onSongsSelectionAction,
                    onAlbumClick = onAlbumClick,
                    onAlbumMenuClick = onAlbumMenuClick,
                    onArtistClick = onArtistClick,
                    onArtistMenuClick = onArtistMenuClick,
                    onPlaylistClick = onPlaylistClick,
                    onPlaylistMenuClick = onPlaylistMenuClick,
                    onGenreClick = onGenreClick,
                    modifier = Modifier.fillMaxSize()
                )

                SearchBottomControls(
                    query = query,
                    searchHint = searchHint,
                    hasActiveSearchFilter = hasActiveSearchFilter,
                    visibleModes = visibleModes,
                    selectedMode = selectedMode,
                    isModeSelectionRequired = isModeSelectionRequired,
                    filterCounts = filterCounts,
                    entries = entries,
                    keyboardFocusedIndex = keyboardFocusedIndex,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    searchFocusRequester = searchFocusRequester,
                    onQueryChange = onQueryChange,
                    onModeSelect = onModeSelect,
                    onBackClick = onBackClick,
                    onVoiceSearchClick = onVoiceSearchClick,
                    onSubmitQuery = onSubmitQuery,
                    onKeyboardFocusedIndexChange = { keyboardFocusedIndex = it },
                    onActivateEntry = ::activateEntry,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .onSizeChanged { bottomControlsHeightPx = it.height }
                        .padding(bottom = bottomContainerPaddingDp)
                )
            }
        }
    }
}

@Composable
private fun SearchMasterPane(
    query: String,
    entries: List<SearchListEntry>,
    listState: LazyListState,
    keyboardFocusedIndex: Int,
    selectedDetailKey: String?,
    bottomListPaddingDp: Dp,
    emptyStateBottomPaddingDp: Dp,
    primaryColor: Color,
    surfaceColor: Color,
    onRecentSearchClick: (String) -> Unit,
    onRecentSearchRemove: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMenuClick: (Song) -> Unit,
    onSongsSelectionAction: (List<Song>, onHandled: () -> Unit) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onAlbumMenuClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onArtistMenuClick: (Artist) -> Unit,
    onPlaylistClick: (PlaylistWithSongs) -> Unit,
    onPlaylistMenuClick: (PlaylistWithSongs) -> Unit,
    onGenreClick: (Genre) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedSongIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val allSongsInEntries = remember(entries) {
        entries.mapNotNull { (it as? SearchListEntry.SongEntry)?.song }
    }

    LaunchedEffect(entries) {
        if (selectedSongIds.isNotEmpty()) {
            val validIds = allSongsInEntries.mapTo(HashSet(allSongsInEntries.size)) { it.id }
            selectedSongIds = selectedSongIds.intersect(validIds)
        }
    }

    val inSelectionMode = selectedSongIds.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedSongIds = emptySet()
    }

    Column(modifier = modifier) {
        AnimatedVisibility(visible = inSelectionMode) {
            SearchSelectionBar(
                selectedCount = selectedSongIds.size,
                allSelected = allSongsInEntries.isNotEmpty() && selectedSongIds.size >= allSongsInEntries.size,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                onClearSelection = { selectedSongIds = emptySet() },
                onToggleSelectAll = {
                    selectedSongIds = if (selectedSongIds.size >= allSongsInEntries.size) {
                        emptySet()
                    } else {
                        allSongsInEntries.mapTo(LinkedHashSet(allSongsInEntries.size)) { it.id }
                    }
                },
                onOverflowClick = {
                    val selected = allSongsInEntries.filter { it.id in selectedSongIds }
                    if (selected.isNotEmpty()) {
                        onSongsSelectionAction(selected) { selectedSongIds = emptySet() }
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = emptyStateBottomPaddingDp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(
                            if (query.isNotBlank()) R.string.no_results else R.string.search_hint
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = primaryColor.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = bottomListPaddingDp
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = entries,
                        key = { index, entry -> searchEntryKey(entry, index) },
                        contentType = { _, entry -> entry::class.simpleName }
                    ) { index, entry ->
                        val isKeyboardFocused = index == keyboardFocusedIndex
                        val detailKey = searchDetailKeyFor(entry)
                        val isMasterSelected = detailKey != null &&
                            detailKey == selectedDetailKey

                        when (entry) {
                            is SearchListEntry.SectionHeader -> {
                                SearchSectionHeader(
                                    title = entry.title,
                                    primaryColor = primaryColor
                                )
                            }

                            SearchListEntry.RecentHeader -> {
                                RecentSearchesHeaderRow(
                                    primaryColor = primaryColor,
                                    onClearClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        onClearRecentSearches()
                                    }
                                )
                            }

                            is SearchListEntry.RecentEntry -> {
                                RecentSearchRow(
                                    query = entry.query,
                                    isKeyboardFocused = isKeyboardFocused,
                                    primaryColor = primaryColor,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        onRecentSearchClick(entry.query)
                                    },
                                    onRemoveClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        onRecentSearchRemove(entry.query)
                                    }
                                )
                            }

                            is SearchListEntry.SongEntry -> {
                                val song = entry.song
                                val isChecked = song.id in selectedSongIds
                                SearchMediaRow(
                                    model = song,
                                    placeholderIcon = DEFAULT_SONG_IMAGE,
                                    title = buildHighlightedAnnotatedString(song.title, query, primaryColor),
                                    subtitle = buildHighlightedAnnotatedString(song.songInfo(), query, primaryColor),
                                    isSelected = isChecked,
                                    isKeyboardFocused = isKeyboardFocused,
                                    showMenu = !isChecked,
                                    circularImage = false,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onClick = {
                                        if (inSelectionMode) {
                                            selectedSongIds = if (isChecked) {
                                                selectedSongIds - song.id
                                            } else {
                                                selectedSongIds + song.id
                                            }
                                        } else {
                                            onSongClick(song)
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedSongIds = if (isChecked) {
                                            selectedSongIds - song.id
                                        } else {
                                            selectedSongIds + song.id
                                        }
                                    },
                                    onMenuClick = { onSongMenuClick(song) }
                                )
                            }

                            is SearchListEntry.AlbumEntry -> {
                                val album = entry.album
                                SearchMediaRow(
                                    model = album,
                                    placeholderIcon = DEFAULT_ALBUM_IMAGE,
                                    title = buildHighlightedAnnotatedString(
                                        album.name.displayArtistName(),
                                        query,
                                        primaryColor
                                    ),
                                    subtitle = buildHighlightedAnnotatedString(
                                        album.albumInfo(),
                                        query,
                                        primaryColor
                                    ),
                                    isSelected = isMasterSelected,
                                    isKeyboardFocused = isKeyboardFocused,
                                    showMenu = true,
                                    circularImage = false,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        onAlbumClick(album)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAlbumMenuClick(album)
                                    },
                                    onMenuClick = { onAlbumMenuClick(album) }
                                )
                            }

                            is SearchListEntry.ArtistEntry -> {
                                val artist = entry.artist
                                val context = LocalContext.current
                                SearchMediaRow(
                                    model = artist,
                                    placeholderIcon = DEFAULT_ARTIST_IMAGE,
                                    title = buildHighlightedAnnotatedString(
                                        artist.displayName(),
                                        query,
                                        primaryColor
                                    ),
                                    subtitle = buildHighlightedAnnotatedString(
                                        artist.artistInfo(context),
                                        query,
                                        primaryColor
                                    ),
                                    isSelected = isMasterSelected,
                                    isKeyboardFocused = isKeyboardFocused,
                                    showMenu = true,
                                    circularImage = true,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        onArtistClick(artist)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onArtistMenuClick(artist)
                                    },
                                    onMenuClick = { onArtistMenuClick(artist) }
                                )
                            }

                            is SearchListEntry.PlaylistEntry -> {
                                val playlist = entry.playlist
                                val context = LocalContext.current
                                SearchMediaRow(
                                    model = playlist,
                                    placeholderIcon = DEFAULT_PLAYLIST_IMAGE,
                                    title = buildHighlightedAnnotatedString(
                                        playlist.playlistEntity.playlistName,
                                        query,
                                        primaryColor
                                    ),
                                    subtitle = AnnotatedString(playlist.songCount.asNumberOfSongs(context)),
                                    isSelected = isMasterSelected,
                                    isKeyboardFocused = isKeyboardFocused,
                                    showMenu = true,
                                    circularImage = false,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        onPlaylistClick(playlist)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onPlaylistMenuClick(playlist)
                                    },
                                    onMenuClick = { onPlaylistMenuClick(playlist) }
                                )
                            }

                            is SearchListEntry.GenreEntry -> {
                                val genre = entry.genre
                                val context = LocalContext.current
                                SearchMediaRow(
                                    model = genre,
                                    placeholderIcon = DEFAULT_GENRE_IMAGE,
                                    title = buildHighlightedAnnotatedString(genre.name, query, primaryColor),
                                    subtitle = AnnotatedString(genre.songCount.asNumberOfSongs(context)),
                                    isSelected = isMasterSelected,
                                    isKeyboardFocused = isKeyboardFocused,
                                    showMenu = false,
                                    circularImage = false,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        onGenreClick(genre)
                                    },
                                    onLongClick = null,
                                    onMenuClick = null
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
private fun SearchBottomControls(
    query: String,
    searchHint: String,
    hasActiveSearchFilter: Boolean,
    visibleModes: List<SearchQuery.FilterMode>,
    selectedMode: SearchQuery.FilterMode?,
    isModeSelectionRequired: Boolean,
    filterCounts: Map<SearchQuery.FilterMode, Int>,
    entries: List<SearchListEntry>,
    keyboardFocusedIndex: Int,
    primaryColor: Color,
    surfaceColor: Color,
    searchFocusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onModeSelect: (SearchQuery.FilterMode?) -> Unit,
    onBackClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onSubmitQuery: (String) -> Unit,
    onKeyboardFocusedIndexChange: (Int) -> Unit,
    onActivateEntry: (SearchListEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(modifier = modifier) {
        if (visibleModes.size > 1) {
            SearchFilterChipRow(
                modes = visibleModes,
                selectedMode = selectedMode,
                isSelectionRequired = isModeSelectionRequired,
                filterCounts = filterCounts,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                onModeSelect = { mode ->
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onModeSelect(mode)
                }
            )
        }

        BottomSearchBar(
            query = query,
            hint = searchHint,
            showBackButton = hasActiveSearchFilter,
            primaryColor = primaryColor,
            surfaceColor = surfaceColor,
            focusRequester = searchFocusRequester,
            onQueryChange = onQueryChange,
            onBackClick = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                keyboardController?.hide()
                focusManager.clearFocus()
                onBackClick()
            },
            onVoiceSearchClick = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onVoiceSearchClick()
            },
            onClearClick = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onQueryChange("")
                onKeyboardFocusedIndexChange(-1)
                runCatching { searchFocusRequester.requestFocus() }
                keyboardController?.show()
            },
            onSubmit = {
                onSubmitQuery(query)
                keyboardController?.hide()
                focusManager.clearFocus()
            },
            onHardwareKeyEvent = { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) {
                    false
                } else {
                    when (keyEvent.key) {
                        Key.Escape -> {
                            if (query.isNotEmpty()) {
                                onQueryChange("")
                                onKeyboardFocusedIndexChange(-1)
                            } else {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                            true
                        }

                        Key.DirectionUp -> {
                            val nextPos = findNextSelectableSearchIndex(
                                entries = entries,
                                fromIndex = keyboardFocusedIndex,
                                direction = +1
                            )
                            if (nextPos >= 0) {
                                onKeyboardFocusedIndexChange(nextPos)
                                true
                            } else {
                                false
                            }
                        }

                        Key.DirectionDown -> {
                            if (keyboardFocusedIndex >= 0) {
                                onKeyboardFocusedIndexChange(
                                    findNextSelectableSearchIndex(
                                        entries = entries,
                                        fromIndex = keyboardFocusedIndex,
                                        direction = -1
                                    )
                                )
                                true
                            } else {
                                false
                            }
                        }

                        Key.Enter, Key.NumPadEnter -> {
                            onSubmitQuery(query)
                            val nativeDevice = keyEvent.nativeKeyEvent.device
                            val isHardwareKeyboard = nativeDevice != null && !nativeDevice.isVirtual
                            val focusedEntry = entries.getOrNull(keyboardFocusedIndex)
                            if (focusedEntry != null && isSelectableSearchEntry(focusedEntry)) {
                                onActivateEntry(focusedEntry)
                                true
                            } else if (isHardwareKeyboard && query.isNotBlank()) {
                                val firstIdx = findNextSelectableSearchIndex(entries, -1, +1)
                                entries.getOrNull(firstIdx)?.let(onActivateEntry)
                                true
                            } else {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                true
                            }
                        }

                        else -> false
                    }
                }
            }
        )
    }
}

private fun searchEntryKey(entry: SearchListEntry, index: Int): String = when (entry) {
    is SearchListEntry.SectionHeader -> "header_${entry.title}_$index"
    SearchListEntry.RecentHeader -> "recent_header"
    is SearchListEntry.RecentEntry -> "recent_${entry.query}"
    is SearchListEntry.SongEntry -> "song_${entry.song.id}_$index"
    is SearchListEntry.AlbumEntry -> "album_${entry.album.id}_$index"
    is SearchListEntry.ArtistEntry -> "artist_${entry.artist.id}_${entry.artist.name}_$index"
    is SearchListEntry.PlaylistEntry -> "playlist_${entry.playlist.playlistEntity.playListId}_$index"
    is SearchListEntry.GenreEntry -> "genre_${entry.genre.id}_${entry.genre.name}_$index"
}

@Composable
private fun SearchSelectionBar(
    selectedCount: Int,
    allSelected: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onOverflowClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(surfaceColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        IconButton(onClick = onClearSelection) {
            Icon(
                painter = painterResource(R.drawable.ic_close_24dp),
                contentDescription = stringResource(android.R.string.cancel),
                tint = primaryColor
            )
        }
        Text(
            text = selectedCount.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = primaryColor,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        )
        IconButton(onClick = onToggleSelectAll) {
            Icon(
                painter = painterResource(R.drawable.ic_select_all_24dp),
                contentDescription = if (allSelected) {
                    stringResource(android.R.string.cancel)
                } else {
                    stringResource(R.string.select_all_title)
                },
                tint = primaryColor
            )
        }
        IconButton(onClick = onOverflowClick) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert_24dp),
                contentDescription = stringResource(R.string.action_more),
                tint = primaryColor
            )
        }
    }
}

@Composable
private fun SearchFilterChipRow(
    modes: List<SearchQuery.FilterMode>,
    selectedMode: SearchQuery.FilterMode?,
    isSelectionRequired: Boolean,
    filterCounts: Map<SearchQuery.FilterMode, Int>,
    primaryColor: Color,
    surfaceColor: Color,
    onModeSelect: (SearchQuery.FilterMode?) -> Unit
) {
    val hasCounts = filterCounts.isNotEmpty()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp)
    ) {
        modes.forEach { mode ->
            val isSelected = selectedMode == mode
            val baseLabel = stringResource(mode.labelRes)
            val count = filterCounts[mode]
            val labelText = if (hasCounts && count != null) {
                stringResource(R.string.search_filter_count, baseLabel, count)
            } else {
                baseLabel
            }
            val chipAlpha = if (hasCounts && count != null) {
                if (count > 0 || isSelected) 1f else 0.55f
            } else {
                1f
            }

            FilterChip(
                selected = isSelected,
                onClick = {
                    if (isSelected) {
                        if (!isSelectionRequired) {
                            onModeSelect(null)
                        }
                    } else {
                        onModeSelect(mode)
                    }
                },
                label = {
                    Text(
                        text = labelText,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = surfaceColor,
                    labelColor = primaryColor,
                    selectedContainerColor = primaryColor,
                    selectedLabelColor = surfaceColor
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = primaryColor,
                    selectedBorderColor = primaryColor
                ),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .alpha(chipAlpha)
            )
        }
    }
}

@Composable
private fun BottomSearchBar(
    query: String,
    hint: String,
    showBackButton: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onClearClick: () -> Unit,
    onSubmit: () -> Unit,
    onHardwareKeyEvent: (androidx.compose.ui.input.key.KeyEvent) -> Boolean
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = surfaceColor,
        border = BorderStroke(2.dp, primaryColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            if (showBackButton) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back_24dp),
                        contentDescription = stringResource(R.string.back_action),
                        tint = primaryColor
                    )
                }
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_search_24dp),
                    contentDescription = stringResource(R.string.search_title),
                    tint = primaryColor,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(24.dp)
                )
            }

            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
                    .heightIn(min = 44.dp)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = hint,
                        color = primaryColor.copy(alpha = 0.72f),
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = primaryColor,
                        fontSize = 16.sp
                    ),
                    cursorBrush = SolidColor(primaryColor),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSubmit() },
                        onDone = { onSubmit() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onPreviewKeyEvent(onHardwareKeyEvent)
                )
            }

            Spacer(Modifier.width(4.dp))

            AnimatedContent(
                targetState = query.isNotEmpty(),
                transitionSpec = { fadeIn().togetherWith(fadeOut()) },
                label = "search_trailing_action"
            ) { hasText ->
                if (hasText) {
                    IconButton(
                        onClick = onClearClick,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = stringResource(R.string.clear_action),
                            tint = primaryColor
                        )
                    }
                } else {
                    IconButton(
                        onClick = onVoiceSearchClick,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_mic_24dp),
                            contentDescription = stringResource(R.string.voice_search_title),
                            tint = primaryColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    primaryColor: Color
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = primaryColor.copy(alpha = 0.8f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

@Composable
private fun RecentSearchesHeaderRow(
    primaryColor: Color,
    onClearClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 4.dp)
    ) {
        Text(
            text = stringResource(R.string.recent_searches_title).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = primaryColor.copy(alpha = 0.8f),
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onClearClick) {
            Text(
                text = stringResource(R.string.clear_action),
                color = primaryColor
            )
        }
    }
}

@Composable
private fun RecentSearchRow(
    query: String,
    isKeyboardFocused: Boolean,
    primaryColor: Color,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    val rowBg = if (isKeyboardFocused) primaryColor.copy(alpha = 0.14f) else Color.Transparent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .then(
                if (isKeyboardFocused) {
                    Modifier.border(1.dp, primaryColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search_24dp),
            contentDescription = null,
            tint = primaryColor.copy(alpha = 0.75f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = query,
            style = MaterialTheme.typography.bodyLarge,
            color = primaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onRemoveClick,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close_24dp),
                contentDescription = stringResource(R.string.remove_action),
                tint = primaryColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SearchMediaRow(
    model: Any,
    placeholderIcon: Int,
    title: AnnotatedString,
    subtitle: AnnotatedString,
    isSelected: Boolean,
    isKeyboardFocused: Boolean,
    showMenu: Boolean,
    circularImage: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onMenuClick: (() -> Unit)?
) {
    val rowShape = RoundedCornerShape(14.dp)
    val rowBg = when {
        isSelected -> primaryColor.copy(alpha = 0.16f)
        isKeyboardFocused -> primaryColor.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val rowBorder = when {
        isSelected -> BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f))
        isKeyboardFocused -> BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f))
        else -> null
    }
    val imageShape = if (circularImage) CircleShape else RoundedCornerShape(10.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(rowShape)
            .background(rowBg)
            .then(if (rowBorder != null) Modifier.border(rowBorder, rowShape) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(imageShape)
        ) {
            MediaImage(
                model = model,
                placeholderIcon = placeholderIcon,
                modifier = Modifier.fillMaxSize()
            )
            if (isSelected && !showMenu) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(primaryColor.copy(alpha = 0.78f))
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        tint = surfaceColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = primaryColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showMenu && onMenuClick != null) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                    contentDescription = stringResource(R.string.action_more),
                    tint = primaryColor
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenPreview() {
    AudioDeckTheme {
        SearchScreen(
            query = "",
            searchHint = "Search your library",
            hasActiveSearchFilter = false,
            visibleModes = SearchQuery.FilterMode.entries,
            selectedMode = null,
            isModeSelectionRequired = false,
            filterCounts = emptyMap(),
            rawResults = emptyList(),
            recentSearches = listOf("Daft Punk", "Discovery", "Ambient"),
            isTablet = false,
            isMasterDetailActive = false,
            selectedDetailKey = null,
            rootBottomMargin = 0.dp,
            windowLayoutInfo = null,
            autoFocusKeyboard = false,
            focusAndScrollTopTrigger = 0,
            onQueryChange = {},
            onModeSelect = {},
            onBackClick = {},
            onVoiceSearchClick = {},
            onSubmitQuery = {},
            onRecentSearchClick = {},
            onRecentSearchRemove = {},
            onClearRecentSearches = {},
            onSongClick = {},
            onSongMenuClick = {},
            onSongsSelectionAction = { _, _ -> },
            onAlbumClick = {},
            onAlbumMenuClick = {},
            onArtistClick = {},
            onArtistMenuClick = {},
            onPlaylistClick = {},
            onPlaylistMenuClick = {},
            onGenreClick = {},
            onDetailContainerAttached = {}
        )
    }
}
