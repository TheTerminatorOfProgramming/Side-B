/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.component.compose

import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.MenuRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.getCurrentScreenId
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.media.songDurationStr
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.component.menu.onAlbumMenu
import com.ttop.audiodeck.ui.component.menu.onAlbumsMenu
import com.ttop.audiodeck.ui.component.menu.onArtistsMenu
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.theme.SideBTheme

internal fun AbsMainActivityFragment.openDetailSong(songs: List<Song>, index: Int) {
    playerViewModel.openSongs(
        position = index,
        songs = songs,
        behavior = SongClickBehavior.PlayWholeList,
        sourceScreen = requireActivity().getCurrentScreenId()
    )
    if (!SongClickBehavior.PlayWholeList.isAbleToPlay) {
        showToast(R.string.added_title_to_playing_queue)
    }
}

internal fun AbsMainActivityFragment.showDetailSongMenu(
    songs: List<Song>,
    index: Int,
    song: Song
) {
    if (!isAdded) return
    MenuBottomSheetDialog.showForHost(
        host = this,
        menuRes = R.menu.menu_item_song,
        onPrepareMenu = { _, menu ->
            menu.findItem(R.id.action_play)?.isVisible = !SongClickBehavior.PlayWholeList.isAbleToPlay
        },
        onMenuItemSelected = { host, item ->
            if (item.itemId == R.id.action_play) {
                host.playerViewModel.openSongs(
                    position = index,
                    songs = songs,
                    behavior = SongClickBehavior.PlayOnlyThisSong,
                    sourceScreen = host.requireActivity().getCurrentScreenId()
                )
                true
            } else {
                song.onSongMenu(host, item, false)
            }
        }
    )
}

internal fun AbsMainActivityFragment.showDetailSongsSelectionMenu(
    selectedSongs: List<Song>,
    onHandled: () -> Unit
) {
    if (!isAdded) return
    MenuBottomSheetDialog.showForHost(
        host = this,
        menuRes = R.menu.menu_media_selection,
        onPrepareMenu = { _, menu ->
            menu.findItem(R.id.action_multi_select_adapter_check_all)?.isVisible = false
        },
        onMenuItemSelected = { host, item ->
            val handled = selectedSongs.onSongsMenu(host, item)
            onHandled()
            handled
        }
    )
}

internal fun AbsMainActivityFragment.showDetailAlbumMenu(album: Album) {
    if (!isAdded) return
    MenuBottomSheetDialog.showForHost(
        host = this,
        menuRes = R.menu.menu_item_album,
        onMenuItemSelected = { host, item ->
            album.onAlbumMenu(host, item)
        }
    )
}

internal fun AbsMainActivityFragment.showDetailAlbumsSelectionMenu(
    selectedAlbums: List<Album>,
    onHandled: () -> Unit
) {
    if (!isAdded) return
    MenuBottomSheetDialog.showForHost(
        host = this,
        menuRes = R.menu.menu_media_selection,
        onPrepareMenu = { _, menu ->
            menu.findItem(R.id.action_multi_select_adapter_check_all)?.isVisible = false
        },
        onMenuItemSelected = { host, item ->
            val handled = selectedAlbums.onAlbumsMenu(host, item)
            onHandled()
            handled
        }
    )
}

internal fun AbsMainActivityFragment.showDetailArtistsSelectionMenu(
    selectedArtists: List<Artist>,
    onHandled: () -> Unit
) {
    if (!isAdded) return
    MenuBottomSheetDialog.showForHost(
        host = this,
        menuRes = R.menu.menu_media_selection,
        onPrepareMenu = { _, menu ->
            menu.findItem(R.id.action_multi_select_adapter_check_all)?.isVisible = false
        },
        onMenuItemSelected = { host, item ->
            val handled = selectedArtists.onArtistsMenu(host, item)
            onHandled()
            handled
        }
    )
}

internal fun <T : AbsMainActivityFragment> T.showDetailOverflowMenu(
    @MenuRes menuRes: Int,
    onPrepareMenu: ((T, Menu) -> Unit)? = null,
    onSearchClick: ((T) -> Unit)? = null,
    onMenuItemSelected: (T, MenuItem) -> Boolean
) {
    if (!isAdded) return
    MenuBottomSheetDialog.showForHost(
        host = this,
        menuRes = menuRes,
        onPrepareMenu = { host, menu ->
            menu.findItem(R.id.action_search)?.isVisible = onSearchClick != null
            onPrepareMenu?.invoke(host, menu)
        },
        onMenuItemSelected = { host, item ->
            if (item.itemId == R.id.action_search && onSearchClick != null) {
                onSearchClick(host)
                true
            } else {
                onMenuItemSelected(host, item)
            }
        }
    )
}

private fun isHostedInSearchDetailPane(view: View): Boolean {
    var current: View? = view
    while (current != null) {
        if (current.id == R.id.search_detail_fragment_container) return true
        current = current.parent as? View
    }
    return false
}

@Composable
fun rememberDetailBottomClearance(
    isEmbedded: Boolean,
    miniPlayerBottomPadding: Dp = 0.dp
): Dp {
    val view = LocalView.current
    val hostedAboveSearchControls = remember(view, isEmbedded) {
        isEmbedded && isHostedInSearchDetailPane(view)
    }
    if (hostedAboveSearchControls) {
        return 0.dp
    }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val animatedMiniPlayerPadding by animateDpAsState(
        targetValue = miniPlayerBottomPadding,
        label = "detail_bottom_mini_player_padding"
    )
    return navBarBottom + animatedMiniPlayerPadding
}

@Composable
fun BoxScope.DetailFloatingBottomControls(
    isEmbedded: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    surfaceColor: Color,
    primaryColor: Color,
    bottomClearance: Dp = 0.dp,
    onNavigateUp: () -> Unit,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onSelectionOverflowClick: () -> Unit,
    onOverflowClick: (() -> Unit)? = null,
    @DrawableRes overflowIconRes: Int = R.drawable.ic_more_vert_24dp,
    onTop: Boolean = Preferences.bottomButtonsOnTop,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val inSelectionMode = selectedCount > 0
    if (isEmbedded && !inSelectionMode && onOverflowClick == null) return
    val alignTop = onTop && !inSelectionMode

    Box(
        modifier = Modifier
            .align(if (alignTop) Alignment.TopCenter else Alignment.BottomCenter)
            .then(modifier)
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (alignTop) 16.dp else 0.dp,
                bottom = if (alignTop) 0.dp else bottomClearance + 16.dp
            )
    ) {
        if (inSelectionMode) {
            FloatingChromeButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onClearSelection()
                },
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                modifier = Modifier.align(Alignment.BottomStart)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close_24dp),
                    contentDescription = stringResource(android.R.string.cancel)
                )
            }

            val pillBaseColor = lerp(surfaceColor, primaryColor, 0.11f)
            val pillContentColor = primaryColor
            Surface(
                shape = CircleShape,
                color = pillBaseColor,
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.16f)),
                shadowElevation = 0.dp,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                ) {
                    Text(
                        text = selectedCount.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = pillContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onToggleSelectAll()
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_select_all_24dp),
                            contentDescription = if (allSelected) {
                                stringResource(android.R.string.cancel)
                            } else {
                                stringResource(R.string.select_all_title)
                            },
                            tint = pillContentColor
                        )
                    }
                }
            }

            FloatingChromeButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onSelectionOverflowClick()
                },
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                    contentDescription = stringResource(R.string.menu_label)
                )
            }
        } else {
            if (!isEmbedded) {
                FloatingChromeButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onNavigateUp()
                    },
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    modifier = Modifier.align(if (onTop) Alignment.TopStart else Alignment.BottomStart)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back_24dp),
                        contentDescription = stringResource(R.string.back_action)
                    )
                }
            }

            if (onOverflowClick != null) {
                FloatingChromeButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onOverflowClick()
                    },
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    modifier = Modifier.align(if (onTop) Alignment.TopEnd else Alignment.BottomEnd)
                ) {
                    Icon(
                        painter = painterResource(overflowIconRes),
                        contentDescription = stringResource(R.string.menu_label)
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingChromeButton(
    onClick: () -> Unit,
    primaryColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    shadowElevation: Dp = 3.dp,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = lerp(surfaceColor, primaryColor, 0.14f),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.14f)),
        shadowElevation = shadowElevation,
        onClick = onClick,
        modifier = modifier
            .size(size)
            .semantics { role = Role.Button }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            CompositionLocalProvider(LocalContentColor provides primaryColor) {
                content()
            }
        }
    }
}

@Composable
fun DetailListHeader(
    title: String,
    subtitle: String,
    showShuffleButton: Boolean,
    actionsEnabled: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    reserveTopButtonSpace: Boolean = true,
    modifier: Modifier = Modifier
) {
    val buttonsOnTop = Preferences.bottomButtonsOnTop
    val topPadding = if (buttonsOnTop && reserveTopButtonSpace) 88.dp else 4.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = topPadding, bottom = 14.dp)
    ) {
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = primaryColor.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPlayAll,
                enabled = actionsEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor,
                    disabledContainerColor = primaryColor.copy(alpha = 0.38f),
                    disabledContentColor = surfaceColor.copy(alpha = 0.6f)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_play),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showShuffleButton) {
                Button(
                    onClick = onShuffleAll,
                    enabled = actionsEnabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor,
                        disabledContainerColor = primaryColor.copy(alpha = 0.38f),
                        disabledContentColor = surfaceColor.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shuffle_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.shuffle_action),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailSongListScreen(
    title: String,
    subtitle: String,
    songs: List<Song>,
    isLoading: Boolean,
    isEmbedded: Boolean = false,
    showShuffleButton: Boolean = true,
    emptyMessage: String? = null,
    currentSongId: Long,
    isPlaying: Boolean,
    useFileNameAsTitle: Boolean = false,
    miniPlayerBottomPadding: Dp = 0.dp,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onNavigateUp: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (index: Int, song: Song) -> Unit,
    onSongMenuClick: (index: Int, song: Song) -> Unit,
    onSelectionMenuClick: (selectedSongs: List<Song>, clearSelection: () -> Unit) -> Unit,
    onOverflowClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val surfaceColor = Color(context.surfaceColor())
    val primaryColor = Color(context.primaryColor())
    val buttonsOnTop = Preferences.bottomButtonsOnTop
    val bottomClearance = rememberDetailBottomClearance(isEmbedded, miniPlayerBottomPadding)

    val listState = rememberLazyListState()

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

    val hasFloatingControls = !isEmbedded || onOverflowClick != null
    val effectiveBottomPadding = if (inSelectionMode || (!buttonsOnTop && hasFloatingControls)) {
        bottomClearance + 88.dp
    } else {
        bottomClearance + 16.dp
    }
    val snackbarBottomPadding = if (inSelectionMode || (!buttonsOnTop && hasFloatingControls)) {
        bottomClearance + 80.dp
    } else {
        bottomClearance + 16.dp
    }

    Scaffold(
        containerColor = surfaceColor,
        contentWindowInsets = if (isEmbedded) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = snackbarBottomPadding)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 8.dp, bottom = effectiveBottomPadding),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "detail_header") {
                    DetailListHeader(
                        title = title,
                        subtitle = subtitle,
                        showShuffleButton = showShuffleButton,
                        actionsEnabled = !isLoading && songs.isNotEmpty(),
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onPlayAll = onPlayAll,
                        onShuffleAll = onShuffleAll,
                        reserveTopButtonSpace = hasFloatingControls
                    )
                }

                if (!isLoading && songs.isNotEmpty()) {
                    itemsIndexed(
                        items = songs,
                        key = { index, song -> "${song.id}_$index" }
                    ) { index, song ->
                        val isCurrentSong = song.id == currentSongId && song.id != -1L
                        val isSelected = song.id in selectedSongIds
                        DetailSongRow(
                            song = song,
                            displayTitle = if (useFileNameAsTitle) song.fileName else song.title,
                            isCurrentPlaying = isCurrentSong && isPlaying,
                            isSelected = isSelected,
                            inSelectionMode = inSelectionMode,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onClick = {
                                if (inSelectionMode) {
                                    selectedSongIds = if (isSelected) {
                                        selectedSongIds - song.id
                                    } else {
                                        selectedSongIds + song.id
                                    }
                                } else {
                                    onSongClick(index, song)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedSongIds = if (isSelected) {
                                    selectedSongIds - song.id
                                } else {
                                    selectedSongIds + song.id
                                }
                            },
                            onMenuClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSongMenuClick(index, song)
                            }
                        )
                    }
                }
            }

            if (isLoading) {
                CircularProgressIndicator(
                    color = primaryColor,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (songs.isEmpty() && !emptyMessage.isNullOrBlank()) {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.headlineSmall,
                    color = primaryColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                )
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
                        onSelectionMenuClick(selected) { selectedSongIds = emptySet() }
                    }
                },
                onOverflowClick = onOverflowClick
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailSongRow(
    song: Song,
    displayTitle: String,
    isCurrentPlaying: Boolean,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val rowShape = RoundedCornerShape(14.dp)
    val artShape = RoundedCornerShape(11.dp)
    val metadataText = remember(song.id, song.artistName, song.duration) {
        formatInlineMetadata(song.displayArtistName(), song.songDurationStr())
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(rowShape)
            .background(if (isSelected) primaryColor.copy(alpha = 0.10f) else Color.Transparent)
            .then(if (isSelected) Modifier.border(1.5.dp, primaryColor.copy(alpha = 0.72f), rowShape) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 6.dp, end = 2.dp, top = 5.dp, bottom = 5.dp)
    ) {
        Box(
            modifier = Modifier.size(50.dp),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = isCurrentPlaying,
                label = "songPlayingEq",
                modifier = Modifier
                    .fillMaxSize()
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
                            modifier = Modifier.size(24.dp, 18.dp)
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

            if (isSelected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        tint = surfaceColor,
                        modifier = Modifier.size(13.dp)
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
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isCurrentPlaying) FontWeight.Bold else FontWeight.SemiBold,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (metadataText.isNotEmpty()) {
                Text(
                    text = metadataText,
                    style = MaterialTheme.typography.bodySmall,
                    color = primaryColor.copy(alpha = 0.66f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!inSelectionMode) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                    contentDescription = null,
                    tint = primaryColor.copy(alpha = 0.66f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailAlbumGridScreen(
    title: String,
    subtitle: String,
    albums: List<Album>,
    isLoading: Boolean,
    gridColumns: Int,
    miniPlayerBottomPadding: Dp = 0.dp,
    onNavigateUp: () -> Unit,
    onPlayAll: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onAlbumMenuClick: (Album) -> Unit,
    onSelectionMenuClick: (selectedAlbums: List<Album>, clearSelection: () -> Unit) -> Unit,
    onOverflowClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val surfaceColor = Color(context.surfaceColor())
    val primaryColor = Color(context.primaryColor())
    val buttonsOnTop = Preferences.bottomButtonsOnTop
    val bottomClearance = rememberDetailBottomClearance(
        isEmbedded = false,
        miniPlayerBottomPadding = miniPlayerBottomPadding
    )

    val gridState = rememberLazyGridState()

    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    LaunchedEffect(albums) {
        if (selectedIds.isNotEmpty()) {
            val validIds = albums.mapTo(HashSet(albums.size)) { it.id }
            selectedIds = selectedIds.intersect(validIds)
        }
    }

    val inSelectionMode = selectedIds.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedIds = emptySet()
    }

    val effectiveBottomPadding = if (inSelectionMode || !buttonsOnTop) bottomClearance + 88.dp else bottomClearance + 16.dp

    Scaffold(
        containerColor = surfaceColor,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top
        )
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns.coerceAtLeast(2)),
                state = gridState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = effectiveBottomPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(
                    key = "detail_album_header",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    DetailListHeader(
                        title = title,
                        subtitle = subtitle,
                        showShuffleButton = false,
                        actionsEnabled = !isLoading && albums.isNotEmpty(),
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onPlayAll = onPlayAll,
                        onShuffleAll = {},
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                if (!isLoading) {
                    gridItemsIndexed(
                        items = albums,
                        key = { index, album -> "${album.id}_$index" }
                    ) { _, album ->
                        val isSelected = album.id in selectedIds
                        DetailAlbumCard(
                            album = album,
                            isSelected = isSelected,
                            inSelectionMode = inSelectionMode,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onClick = {
                                if (inSelectionMode) {
                                    selectedIds = if (isSelected) {
                                        selectedIds - album.id
                                    } else {
                                        selectedIds + album.id
                                    }
                                } else {
                                    onAlbumClick(album)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedIds = if (isSelected) {
                                    selectedIds - album.id
                                } else {
                                    selectedIds + album.id
                                }
                            },
                            onMenuClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAlbumMenuClick(album)
                            }
                        )
                    }
                }
            }

            if (isLoading) {
                CircularProgressIndicator(
                    color = primaryColor,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            DetailFloatingBottomControls(
                isEmbedded = false,
                selectedCount = selectedIds.size,
                allSelected = albums.isNotEmpty() && selectedIds.size >= albums.size,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                bottomClearance = bottomClearance,
                onNavigateUp = onNavigateUp,
                onClearSelection = { selectedIds = emptySet() },
                onToggleSelectAll = {
                    selectedIds = if (selectedIds.size >= albums.size) {
                        emptySet()
                    } else {
                        albums.mapTo(LinkedHashSet(albums.size)) { it.id }
                    }
                },
                onSelectionOverflowClick = {
                    val selected = albums.filter { it.id in selectedIds }
                    if (selected.isNotEmpty()) {
                        onSelectionMenuClick(selected) { selectedIds = emptySet() }
                    }
                },
                onOverflowClick = onOverflowClick
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailAlbumCard(
    album: Album,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color.Transparent)
            .then(if (isSelected) Modifier.border(2.dp, primaryColor, cardShape) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            MediaImage(
                model = album,
                placeholderIcon = R.drawable.ic_album_24dp,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )

            if (isSelected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        tint = surfaceColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else if (!inSelectionMode) {
                FilledIconButton(
                    onClick = onMenuClick,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = surfaceColor.copy(alpha = 0.85f),
                        contentColor = primaryColor
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(34.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = album.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.displayArtistName(),
                style = MaterialTheme.typography.titleSmall,
                color = primaryColor.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.songCountStr(context),
                style = MaterialTheme.typography.bodyMedium,
                color = primaryColor.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailArtistGridScreen(
    title: String,
    subtitle: String,
    artists: List<Artist>,
    isLoading: Boolean,
    gridColumns: Int,
    miniPlayerBottomPadding: Dp = 0.dp,
    onNavigateUp: () -> Unit,
    onPlayAll: () -> Unit,
    onArtistClick: (Artist) -> Unit,
    onSelectionMenuClick: (selectedArtists: List<Artist>, clearSelection: () -> Unit) -> Unit,
    onOverflowClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val surfaceColor = Color(context.surfaceColor())
    val primaryColor = Color(context.primaryColor())
    val buttonsOnTop = Preferences.bottomButtonsOnTop
    val bottomClearance = rememberDetailBottomClearance(
        isEmbedded = false,
        miniPlayerBottomPadding = miniPlayerBottomPadding
    )

    val gridState = rememberLazyGridState()

    var selectedKeys by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(artists) {
        if (selectedKeys.isNotEmpty()) {
            val validKeys = artists.mapTo(HashSet(artists.size)) { "${it.id}_${it.name}" }
            selectedKeys = selectedKeys.intersect(validKeys)
        }
    }

    val inSelectionMode = selectedKeys.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedKeys = emptySet()
    }

    val effectiveBottomPadding = if (inSelectionMode || !buttonsOnTop) bottomClearance + 88.dp else bottomClearance + 16.dp

    Scaffold(
        containerColor = surfaceColor,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top
        )
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns.coerceAtLeast(2)),
                state = gridState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = effectiveBottomPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(
                    key = "detail_artist_header",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    DetailListHeader(
                        title = title,
                        subtitle = subtitle,
                        showShuffleButton = false,
                        actionsEnabled = !isLoading && artists.isNotEmpty(),
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onPlayAll = onPlayAll,
                        onShuffleAll = {},
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                if (!isLoading) {
                    gridItemsIndexed(
                        items = artists,
                        key = { index, artist -> "${artist.id}_${artist.name}_$index" }
                    ) { _, artist ->
                        val itemKey = "${artist.id}_${artist.name}"
                        val isSelected = itemKey in selectedKeys
                        DetailArtistCard(
                            artist = artist,
                            isSelected = isSelected,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onClick = {
                                if (inSelectionMode) {
                                    selectedKeys = if (isSelected) {
                                        selectedKeys - itemKey
                                    } else {
                                        selectedKeys + itemKey
                                    }
                                } else {
                                    onArtistClick(artist)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedKeys = if (isSelected) {
                                    selectedKeys - itemKey
                                } else {
                                    selectedKeys + itemKey
                                }
                            }
                        )
                    }
                }
            }

            if (isLoading) {
                CircularProgressIndicator(
                    color = primaryColor,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            DetailFloatingBottomControls(
                isEmbedded = false,
                selectedCount = selectedKeys.size,
                allSelected = artists.isNotEmpty() && selectedKeys.size >= artists.size,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                bottomClearance = bottomClearance,
                onNavigateUp = onNavigateUp,
                onClearSelection = { selectedKeys = emptySet() },
                onToggleSelectAll = {
                    selectedKeys = if (selectedKeys.size >= artists.size) {
                        emptySet()
                    } else {
                        artists.mapTo(LinkedHashSet(artists.size)) { "${it.id}_${it.name}" }
                    }
                },
                onSelectionOverflowClick = {
                    val selected = artists.filter { "${it.id}_${it.name}" in selectedKeys }
                    if (selected.isNotEmpty()) {
                        onSelectionMenuClick(selected) { selectedKeys = emptySet() }
                    }
                },
                onOverflowClick = onOverflowClick
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailArtistCard(
    artist: Artist,
    isSelected: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color.Transparent)
            .then(if (isSelected) Modifier.border(2.dp, primaryColor, cardShape) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(4.dp)
        ) {
            MediaImage(
                model = artist,
                placeholderIcon = R.drawable.ic_artist_24dp,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )

            if (isSelected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        tint = surfaceColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Text(
            text = artist.displayName(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DetailListHeaderPreview() {
    SideBTheme {
        DetailListHeader(
            title = "2024",
            subtitle = "18 songs • 1 hr 4 min",
            showShuffleButton = true,
            actionsEnabled = true,
            primaryColor = MaterialTheme.colorScheme.primary,
            surfaceColor = MaterialTheme.colorScheme.surface,
            onPlayAll = {},
            onShuffleAll = {}
        )
    }
}
