package com.ttop.audiodeck.ui.screen.lyrics

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FlexibleBottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.lyrics.LyricsSource
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.ui.component.compose.ButtonGroup
import com.ttop.audiodeck.ui.component.compose.MediaImage
import com.ttop.audiodeck.ui.component.compose.menu.MenuDefaults
import com.ttop.audiodeck.ui.component.compose.menu.MenuItem
import com.ttop.audiodeck.ui.component.compose.menu.OverflowMenu

@Composable
internal fun lyricsEditorTextFieldColors(playerColorScheme: PlayerColorScheme): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = playerColorScheme.primary,
        focusedTextColor = playerColorScheme.primary,
        focusedLabelColor = playerColorScheme.primary,
        focusedPrefixColor = playerColorScheme.primary,
        focusedSuffixColor = playerColorScheme.primary,
        unfocusedBorderColor = playerColorScheme.primary,
        unfocusedTextColor = playerColorScheme.primary,
        unfocusedLabelColor = playerColorScheme.primary,
        unfocusedPrefixColor = playerColorScheme.primary,
        unfocusedSuffixColor = playerColorScheme.primary,
    )

@Composable
fun LyricsSourceSelector(
    selectedSource: LyricsSource,
    onSourceSelected: (LyricsSource) -> Unit,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme,
    enabled: Boolean = true
) {
    ButtonGroup(
        onSelected = onSourceSelected,
        buttonItems = LyricsSource.entries,
        buttonStateResolver = { source -> source == selectedSource },
        buttonTextResolver = { source -> stringResource(source.titleRes) },
        buttonIconResolver = { source, isChecked ->
            if (isChecked) when (source) {
                LyricsSource.Embedded -> painterResource(R.drawable.ic_audio_file_24dp)
                LyricsSource.Downloaded -> painterResource(R.drawable.ic_download_24dp)
                LyricsSource.File -> painterResource(R.drawable.ic_file_open_24dp)
            } else null
        },
        enabled = enabled,
        borderColor = playerColorScheme.surface,
        buttonColors = ToggleButtonDefaults.colors(
            containerColor = playerColorScheme.surface,
            contentColor = playerColorScheme.primary,
            disabledContainerColor = playerColorScheme.primary,
            disabledContentColor = playerColorScheme.primary,
            checkedContainerColor = playerColorScheme.primary,
            checkedContentColor = playerColorScheme.surface,
        ),
        modifier = modifier
    )
}

@Composable
internal fun LyricsEditorHeader(
    song: Song,
    isLoading: Boolean,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        configuration.smallestScreenWidthDp >= 600
    ) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MediaImage(
                model = song,
                modifier = Modifier
                    .size(148.dp)
                    .clip(MaterialTheme.shapes.medium),
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = song.title,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    color = playerColorScheme.primary,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.displayArtistName(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = playerColorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isLoading) {
                LinearWavyProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaImage(
                model = song,
                modifier = Modifier
                    .size(72.dp)
                    .clip(MaterialTheme.shapes.small),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = playerColorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.displayArtistName(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = playerColorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isLoading) {
                CircularProgressIndicator(Modifier.size(24.dp))
            }
        }
    }
}

@Composable
internal fun LyricsEditorBottomBar(
    playerColorScheme: PlayerColorScheme,
    enabled: Boolean,
    onSearchClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onPasteClick: () -> Unit,
    onSaveClick: () -> Unit,
    onUndoChangesClick: () -> Unit,
    onSelectAllClick: () -> Unit
) {
    FlexibleBottomAppBar(
        containerColor = playerColorScheme.primary
    ) {
        IconButton(
            onClick = onSearchClick,
            enabled = enabled
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search_24dp),
                tint = playerColorScheme.surface,
                contentDescription = stringResource(R.string.search_lyrics)
            )
        }
        IconButton(
            onClick = onDownloadClick,
            enabled = enabled
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_download_24dp),
                tint = playerColorScheme.surface,
                contentDescription = stringResource(R.string.download_lyrics)
            )
        }
        FilledIconButton(
            onClick = onSaveClick,
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.smallSquareShape,
                pressedShape = IconButtonDefaults.smallPressedShape
            ),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = playerColorScheme.surface,
                disabledContainerColor = playerColorScheme.surface.copy(0.7f)
            ),
            enabled = enabled
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_save_24dp),
                tint = playerColorScheme.primary,
                contentDescription = stringResource(R.string.action_save)
            )
        }
        IconButton(
            onClick = onPasteClick,
            enabled = enabled
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_content_paste_24dp),
                tint = playerColorScheme.surface,
                contentDescription = stringResource(android.R.string.paste)
            )
        }
        OverflowMenu(
            enabled = enabled,
            items = listOf(
                MenuItem.Button.DropDown(
                    text = stringResource(R.string.select_all_title),
                    icon = painterResource(R.drawable.ic_select_all_24dp),
                    onClick = { onSelectAllClick() }
                ),
                MenuItem.Button.DropDown(
                    text = stringResource(R.string.undo_changes),
                    icon = painterResource(R.drawable.ic_restart_alt_24dp),
                    dangerous = true,
                    onClick = { onUndoChangesClick() }
                )
            ),
            colors = MenuDefaults.dropDownMenuColors(
                containerColor = playerColorScheme.primary,
                overflowIconColor = playerColorScheme.surface,
                overflowContainerColor = playerColorScheme.primary
            ),
            surfaceColor = playerColorScheme.surface,
            primaryColor = playerColorScheme.primary
        )
    }
}

@Composable
fun ColumnScope.LyricsFileNotice(
    isFileSource: Boolean,
    playerColorScheme: PlayerColorScheme,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isFileSource,
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.cannot_edit_lyrics_file),
            color = playerColorScheme.primary,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
