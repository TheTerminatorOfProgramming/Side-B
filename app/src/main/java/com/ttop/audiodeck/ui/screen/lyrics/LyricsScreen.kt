package com.ttop.audiodeck.ui.screen.lyrics

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.data.model.lyrics.Lyrics
import com.ttop.audiodeck.extensions.isPowerSaveMode
import com.ttop.audiodeck.ui.component.compose.decoration.FadingEdges
import com.ttop.audiodeck.ui.component.compose.decoration.fadingEdges
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.PlayerTheme
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.core.model.lyrics.LyricsViewState
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.component.compose.lyrics.LyricsView

@Composable
fun CoverLyricsScreen(
    lyricsViewModel: LyricsViewModel,
    playerViewModel: PlayerViewModel,
    onEditorClick: () -> Unit,
    onTagClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPowerSaveMode = context.isPowerSaveMode()

    val lyricsViewSettings by lyricsViewModel.playerLyricsViewSettings.collectAsState()

    val lyricsResult by lyricsViewModel.lyricsResult.collectAsState()
    val songProgress by playerViewModel.progressFlow.collectAsStateWithLifecycle(
        initialValue = 0,
        minActiveState = Lifecycle.State.RESUMED
    )
    val lyricsViewState = remember(lyricsResult.syncedLyrics) {
        LyricsViewState(lyricsResult.syncedLyrics.content)
    }

    LaunchedEffect(songProgress) {
        lyricsViewState.updatePosition(songProgress)
    }

    val plainScrollState = rememberScrollState()
    LaunchedEffect(lyricsResult.id) {
        plainScrollState.scrollTo(0)
    }

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(context)
    )
    PlayerTheme(playerColorScheme) {
        Box(modifier = modifier.fillMaxSize()) {
            LyricsSurface(
                modifier = Modifier.fillMaxSize(),
                result = lyricsResult,
                state = lyricsViewState,
                settings = lyricsViewSettings,
                contentColor = Color(playerColorScheme.toolbarColor),
                fadingEdges = FadingEdges(top = 72.dp, bottom = 64.dp),
                scrollState = plainScrollState,
                textAlign = TextAlign.Center,
                isPowerSaveMode = isPowerSaveMode,
                playerViewModel = playerViewModel,
                hasBackgroundEffects = false
            ) { playerViewModel.seekTo(it.startAt) }

            FilledIconButton(
                modifier = Modifier
                    .wrapContentSize()
                    .align(Alignment.BottomCenter)
                    .padding(0.dp, 0.dp, 112.dp, 0.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(playerColorScheme.toolbarColor),
                    contentColor = Color(playerColorScheme.surfaceColor)
                ),
                onClick = onEditorClick
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit_note_24dp),
                    contentDescription = stringResource(R.string.action_lyrics_editor)
                )
            }

            FilledIconButton(
                modifier = Modifier
                    .wrapContentSize()
                    .align(Alignment.BottomCenter)
                    .padding(112.dp, 0.dp, 0.dp, 0.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(playerColorScheme.toolbarColor),
                    contentColor = Color(playerColorScheme.surfaceColor)
                ),
                onClick = onTagClick
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit_24dp),
                    contentDescription = stringResource(R.string.action_tag_editor)
                )
            }

            FilledIconButton(
                modifier = Modifier
                    .wrapContentSize()
                    .align(Alignment.BottomCenter)
                    .padding(0.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(playerColorScheme.toolbarColor),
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
    result: LyricsResult,
    state: LyricsViewState,
    settings: LyricsViewSettings,
    contentColor: Color,
    fadingEdges: FadingEdges,
    scrollState: ScrollState,
    textAlign: TextAlign?,
    isPowerSaveMode: Boolean,
    hasBackgroundEffects: Boolean,
    modifier: Modifier = Modifier,
    playerViewModel: PlayerViewModel,
    onSeekToLine: (Lyrics.Line) -> Unit
) {
    CompositionLocalProvider(
        LocalContentColor provides contentColor
    ) {
        val contentColor = when {
            hasBackgroundEffects -> Color.White
            else -> contentColor
        }
        Box(modifier) {
            if (result.loading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                when {
                    state.lyrics != null -> {
                        LyricsView(
                            state = state,
                            settings = settings,
                            fadingEdges = fadingEdges,
                            contentColor = contentColor,
                            isPowerSaveMode = isPowerSaveMode,
                            hasBackgroundEffects = hasBackgroundEffects,
                            playerViewModel = playerViewModel
                        ) { onSeekToLine(it) }
                    }

                    !result.plainLyrics.content.isNullOrBlank() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(rememberNestedScrollInteropConnection())
                                .fadingEdges(fadingEdges)
                                .verticalScroll(scrollState)
                                .padding(settings.contentPadding)
                        ) {
                            Text(
                                text = result.plainLyrics.content,
                                color = contentColor,
                                textAlign = textAlign,
                                style = settings.unsyncedStyle,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.no_lyrics_found),
                            color = contentColor,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}