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

package com.ttop.audiodeck.ui.screen.info

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.getOnBackPressedDispatcher
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.asNumberOfTimes
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.utilities.dateStr
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * @author Christians M. A. (mardous)
 */
class PlayInfoFragment : AbsMainActivityFragment() {

    private val args: PlayInfoFragmentArgs by navArgs()
    private val viewModel: InfoViewModel by viewModel()

    override val registerActivityMenuProvider: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    PlayInfoRoute(
                        isArtist = args.isArtist,
                        id = args.id,
                        name = args.name,
                        viewModel = viewModel,
                        onEmptyTarget = {
                            getOnBackPressedDispatcher().onBackPressed()
                        },
                        onNavigateUp = {
                            findNavController().navigateUp()
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        materialSharedAxis(view)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false
}

private data class TrackStatUiItem(
    val id: Long,
    val title: String,
    val subtitle: String
)

@Composable
private fun PlayInfoRoute(
    isArtist: Boolean,
    id: Long,
    name: String?,
    viewModel: InfoViewModel,
    onEmptyTarget: () -> Unit,
    onNavigateUp: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val surfaceColor = Color(context.surfaceColor())
    val primaryColor = Color(context.primaryColor())

    val artistState = if (isArtist) {
        remember(id, name) { viewModel.loadArtist(id, name) }.observeAsState()
    } else {
        null
    }
    val albumState = if (!isArtist) {
        remember(id) { viewModel.loadAlbum(id) }.observeAsState()
    } else {
        null
    }

    val artist = artistState?.value
    val album = albumState?.value

    LaunchedEffect(artist, album) {
        if ((isArtist && artist == Artist.empty) || (!isArtist && album == Album.empty)) {
            onEmptyTarget()
        }
    }

    val itemName: String = when {
        isArtist -> artist?.takeIf { it != Artist.empty }?.displayName().orEmpty()
        else -> album?.takeIf { it != Album.empty }?.name.orEmpty()
    }
    val artworkModel: Any? = when {
        isArtist -> artist?.takeIf { it != Artist.empty }
        else -> album?.takeIf { it != Album.empty }
    }
    val placeholderIcon = if (isArtist) R.drawable.ic_artist_24dp else R.drawable.ic_album_24dp
    val songs: List<Song>? = when {
        isArtist -> artist?.takeIf { it != Artist.empty }?.songs
        else -> album?.takeIf { it != Album.empty }?.songs
    }

    val playInfoState = if (songs != null) {
        remember(songs) { viewModel.playInfo(songs) }.observeAsState()
    } else {
        null
    }
    val playInfo = playInfoState?.value

    val trackStats = remember(playInfo, resources) {
        playInfo?.mostPlayedTracks?.map { track ->
            val infoText = when {
                track.playCount > 1 -> resources.getString(
                    R.string.song_stat_label,
                    track.playCount,
                    context.dateStr(track.timePlayed)
                )
                track.playCount == 1 -> resources.getString(
                    R.string.song_stat_one_time_label,
                    context.dateStr(track.timePlayed)
                )
                else -> resources.getString(R.string.song_stat_never_label)
            }
            TrackStatUiItem(
                id = track.id,
                title = track.title,
                subtitle = infoText
            )
        }.orEmpty()
    }

    PlayInfoContent(
        itemName = itemName,
        artworkModel = artworkModel,
        placeholderIcon = placeholderIcon,
        isLoading = playInfo == null,
        playCountText = playInfo?.playCount?.asNumberOfTimes(context).orEmpty(),
        skipCountText = playInfo?.skipCount?.asNumberOfTimes(context).orEmpty(),
        lastPlayedText = playInfo?.let { context.dateStr(it.lastPlayDate) }.orEmpty(),
        trackStats = trackStats,
        surfaceColor = surfaceColor,
        primaryColor = primaryColor,
        onNavigateUp = onNavigateUp
    )
}

@Composable
private fun PlayInfoContent(
    itemName: String,
    artworkModel: Any?,
    placeholderIcon: Int,
    isLoading: Boolean,
    playCountText: String,
    skipCountText: String,
    lastPlayedText: String,
    trackStats: List<TrackStatUiItem>,
    surfaceColor: Color,
    primaryColor: Color,
    onNavigateUp: () -> Unit
) {
    val bottomClearance = com.ttop.audiodeck.ui.component.compose.rememberDetailBottomClearance(
        isEmbedded = false,
        miniPlayerBottomPadding = 0.dp
    )

    Scaffold(
        containerColor = surfaceColor,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top
        )
    ) { innerPadding ->
        val buttonsOnTop = com.ttop.audiodeck.util.Preferences.bottomButtonsOnTop
        val effectiveBottomPadding = if (buttonsOnTop) bottomClearance + 16.dp else bottomClearance + 88.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = effectiveBottomPadding)
            ) {
            item(key = "header") {
                val topPadding = if (buttonsOnTop) 88.dp else 16.dp

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    MediaImage(
                        model = artworkModel,
                        placeholderIcon = placeholderIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = topPadding)
                            .size(184.dp)
                            .clip(CircleShape)
                    )

                    Text(
                        text = itemName,
                        style = MaterialTheme.typography.displaySmall,
                        color = primaryColor,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 16.dp)
                    )

                    HorizontalDivider(
                        color = primaryColor.copy(alpha = 0.2f),
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
                }
            }

            if (isLoading) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = primaryColor,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            } else {
                item(key = "summary_stats") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalInfoRow(
                            title = stringResource(R.string.played),
                            value = playCountText,
                            primaryColor = primaryColor
                        )
                        HorizontalInfoRow(
                            title = stringResource(R.string.skipped),
                            value = skipCountText,
                            primaryColor = primaryColor
                        )
                        HorizontalInfoRow(
                            title = stringResource(R.string.last_played),
                            value = lastPlayedText,
                            primaryColor = primaryColor
                        )
                    }
                }

                if (trackStats.isNotEmpty()) {
                    item(key = "tracks_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.track_play_counts),
                                style = MaterialTheme.typography.headlineSmall,
                                color = primaryColor.copy(alpha = 0.72f),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 16.dp)
                            )

                            HorizontalDivider(
                                color = primaryColor.copy(alpha = 0.2f),
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    }

                    items(trackStats, key = { it.id }) { track ->
                        VerticalInfoRow(
                            title = track.title,
                            value = track.subtitle,
                            primaryColor = primaryColor
                        )
                    }
                }
            }
            }

            DetailFloatingBottomControls(
                isEmbedded = false,
                selectedCount = 0,
                allSelected = false,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                bottomClearance = bottomClearance,
                onNavigateUp = onNavigateUp,
                onClearSelection = {},
                onToggleSelectAll = {},
                onSelectionOverflowClick = {}
            )
        }
    }
}

@Composable
private fun HorizontalInfoRow(
    title: String,
    value: String,
    primaryColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.35f)
        )
        SelectionContainer(modifier = Modifier.weight(0.65f)) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = primaryColor,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun VerticalInfoRow(
    title: String,
    value: String,
    primaryColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        SelectionContainer {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = primaryColor
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayInfoContentPreview() {
    MaterialTheme {
        PlayInfoContent(
            itemName = "Random Access Memories",
            artworkModel = null,
            placeholderIcon = R.drawable.ic_album_24dp,
            isLoading = false,
            playCountText = "42 times",
            skipCountText = "3 times",
            lastPlayedText = "Today, 3:14 PM",
            trackStats = listOf(
                TrackStatUiItem(1L, "Give Life Back to Music", "12 times · Today"),
                TrackStatUiItem(2L, "Instant Crush", "9 times · Yesterday"),
                TrackStatUiItem(3L, "Contact", "Never played")
            ),
            surfaceColor = MaterialTheme.colorScheme.surface,
            primaryColor = MaterialTheme.colorScheme.primary,
            onNavigateUp = {}
        )
    }
}
