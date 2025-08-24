package com.ttop.audiodeck.ui.screen.lyrics

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.appContext
import com.ttop.audiodeck.data.model.lyrics.Lyrics
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.ui.component.compose.decoration.FadingEdges
import com.ttop.audiodeck.ui.component.compose.decoration.fadingEdges
import com.ttop.audiodeck.ui.screen.player.PlayerColorScheme
import com.ttop.audiodeck.ui.theme.PlayerTheme
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel

@Composable
fun LyricsScreen(
    libraryViewModel: LibraryViewModel,
    lyricsViewModel: LyricsViewModel,
    playerViewModel: PlayerViewModel,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lyricsViewSettings by lyricsViewModel.fullLyricsViewSettings.collectAsState()

    val miniPlayerHeight by libraryViewModel.getMiniPlayerMargin().observeAsState(0)
    val lyricsResult by lyricsViewModel.lyricsResult.collectAsState()
    val songProgress by playerViewModel.currentProgressFlow.collectAsStateWithLifecycle(
        initialValue = 0,
        minActiveState = Lifecycle.State.RESUMED
    )

    val lyricsViewState = remember(lyricsResult.syncedLyrics) {
        LyricsViewState(lyricsResult.syncedLyrics.content)
    }

    LaunchedEffect(songProgress) {
        lyricsViewState.updatePosition(songProgress.toLong())
    }

    val plainScrollState = rememberScrollState()
    LaunchedEffect(lyricsResult.id) {
        plainScrollState.scrollTo(0)
    }

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )

    Scaffold(
        modifier = modifier.padding(bottom = 70.dp),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onEditClick,
                containerColor = Color(playerColorScheme.primaryControlColor),
                contentColor = Color(playerColorScheme.surfaceColor)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit_note_24dp),
                    contentDescription = stringResource(R.string.open_lyrics_editor)
                )
            }
        }
    ) { innerPadding ->
        LyricsSurface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            lyricsResult = lyricsResult,
            lyricsViewState = lyricsViewState,
            lyricsViewSettings = lyricsViewSettings,
            syncedContentColor = Color(playerColorScheme.primaryTextColor),
            syncedFadingEdges = FadingEdges(top = 72.dp, bottom = 64.dp),
            plainScrollState = plainScrollState,
            plainContentColor = Color(playerColorScheme.primaryTextColor),
            onSeekToLine = { playerViewModel.seekTo(it.startAt) }
        )
    }
}

@Composable
fun CoverLyricsScreen(
    lyricsViewModel: LyricsViewModel,
    playerViewModel: PlayerViewModel,
    onExpandClick: () -> Unit,
    onTagClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lyricsViewSettings by lyricsViewModel.playerLyricsViewSettings.collectAsState()

    val lyricsResult by lyricsViewModel.lyricsResult.collectAsState()
    val songProgress by playerViewModel.currentProgressFlow.collectAsState()
    val lyricsViewState = remember(lyricsResult.syncedLyrics) {
        LyricsViewState(lyricsResult.syncedLyrics.content)
    }

    LaunchedEffect(songProgress) {
        lyricsViewState.updatePosition(songProgress.toLong())
    }

    val plainScrollState = rememberScrollState()
    LaunchedEffect(lyricsResult.id) {
        plainScrollState.scrollTo(0)
    }

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )
    PlayerTheme(playerColorScheme) {
        Box(modifier = modifier.fillMaxSize()) {
            LyricsSurface(
                modifier = Modifier.fillMaxSize(),
                lyricsResult = lyricsResult,
                lyricsViewState = lyricsViewState,
                lyricsViewSettings = lyricsViewSettings,
                syncedContentColor = Color(playerColorScheme.primaryTextColor),
                syncedFadingEdges = FadingEdges(top = 72.dp, bottom = 64.dp),
                plainTextAlign = TextAlign.Center,
                plainScrollState = plainScrollState,
                plainContentColor = Color(playerColorScheme.primaryTextColor),
                onSeekToLine = { playerViewModel.seekTo(it.startAt) }
            )

            FilledIconButton(
                modifier = Modifier
                    .wrapContentSize()
                    .align(Alignment.BottomCenter)
                    .padding(0.dp, 0.dp, 112.dp, 0.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(playerColorScheme.primaryControlColor),
                    contentColor = Color(playerColorScheme.surfaceColor)
                ),
                onClick = onExpandClick
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_open_in_full_24dp),
                    contentDescription = stringResource(R.string.open_lyrics_editor)
                )
            }

            FilledIconButton(
                modifier = Modifier
                    .wrapContentSize()
                    .align(Alignment.BottomCenter)
                    .padding(112.dp, 0.dp, 0.dp, 0.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(playerColorScheme.primaryControlColor),
                    contentColor = Color(playerColorScheme.surfaceColor)
                ),
                onClick = onTagClick
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit_note_24dp),
                    contentDescription = stringResource(R.string.action_tag_editor)
                )
            }

            FilledIconButton(
                modifier = Modifier
                    .wrapContentSize()
                    .align(Alignment.BottomCenter)
                    .padding(0.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(playerColorScheme.primaryControlColor),
                    contentColor = Color(playerColorScheme.surfaceColor)
                ),
                onClick = onCloseClick
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close_24dp),
                    contentDescription = stringResource(R.string.action_hide_lyrics)
                )
            }
        }
    }
}

@Composable
private fun LyricsSurface(
    lyricsResult: LyricsResult,
    lyricsViewState: LyricsViewState,
    lyricsViewSettings: LyricsViewSettings,
    onSeekToLine: (Lyrics.Line) -> Unit,
    modifier: Modifier = Modifier,
    syncedContentColor: Color = MaterialTheme.colorScheme.secondary,
    syncedFadingEdges: FadingEdges = FadingEdges(top = 56.dp, bottom = 32.dp),
    plainContentColor: Color = Color.Unspecified,
    plainScrollState: ScrollState = rememberScrollState(),
    plainTextAlign: TextAlign? = null
) {
    Box(modifier.keepScreenOn()) {
        if (lyricsResult.loading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            when {
                lyricsViewState.lyrics != null -> {
                    LyricsView(
                        state = lyricsViewState,
                        settings = lyricsViewSettings,
                        onLineClick = { onSeekToLine(it) },
                        fadingEdges = syncedFadingEdges,
                        contentColor = syncedContentColor
                    )
                }

                !lyricsResult.plainLyrics.content.isNullOrBlank() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(rememberNestedScrollInteropConnection())
                            .fadingEdges(syncedFadingEdges)
                            .verticalScroll(plainScrollState)
                            .padding(lyricsViewSettings.contentPadding)
                    ) {
                        Text(
                            text = lyricsResult.plainLyrics.content,
                            textAlign = plainTextAlign,
                            fontSize = lyricsViewSettings.unsyncedFontSize,
                            lineHeight = lyricsViewSettings.unsyncedFontSize * 1.4,
                            color = plainContentColor,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                else -> {
                    Text(
                        text = stringResource(R.string.no_lyrics_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = plainContentColor,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .align(Alignment.Center)
                    )
                }
            }
        }
    }
}