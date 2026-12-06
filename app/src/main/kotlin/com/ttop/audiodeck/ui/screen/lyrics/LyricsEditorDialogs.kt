package com.ttop.audiodeck.ui.screen.lyrics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.lyrics.LyricsMode
import com.ttop.audiodeck.data.remote.lyrics.api.LyricsProvider
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithCheckBox
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithRadio

@Composable
fun LyricsSelectorDialog(
    playerColorScheme: PlayerColorScheme,
    onDismissRequest: () -> Unit,
    onModeSelected: (LyricsMode) -> Unit
) {
    var selectedMode by remember { mutableStateOf(LyricsMode.Plain) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.choose_lyrics)) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                DialogListItemWithRadio(
                    title = stringResource(R.string.plain_lyrics),
                    onClick = { selectedMode = LyricsMode.Plain },
                    color = playerColorScheme.primary,
                    isSelected = selectedMode == LyricsMode.Plain,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                DialogListItemWithRadio(
                    title = stringResource(R.string.synced_lyrics),
                    onClick = { selectedMode = LyricsMode.Synced },
                    color = playerColorScheme.primary,
                    isSelected = selectedMode == LyricsMode.Synced,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onModeSelected(selectedMode) }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
internal fun LyricsSearchDialog(
    song: Song,
    title: String,
    showProviders: Boolean,
    playerColorScheme: PlayerColorScheme,
    onSearchClick: (title: String, artist: String, providers: List<LyricsProvider>) -> Unit,
    onDismissRequest: () -> Unit
) {
    var searchTitle by remember { mutableStateOf(song.title) }
    var searchArtist by remember { mutableStateOf(song.artistName) }

    val allProviders = remember { LyricsProvider.AvailableProviders }
    val selectedProviders = remember {
        mutableStateListOf<LyricsProvider>().apply {
            addAll(allProviders.filter { it.isEnabled })
        }
    }
    val textFieldColors = lyricsEditorTextFieldColors(playerColorScheme)

    AlertDialog(
        containerColor = playerColorScheme.surface,
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = title,
                color = playerColorScheme.primary
            )
        },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                item(key = "title_field") {
                    OutlinedTextField(
                        value = searchTitle,
                        onValueChange = { searchTitle = it },
                        label = { Text(stringResource(R.string.title)) },
                        colors = textFieldColors,
                        placeholder = {
                            Text(
                                song.title,
                                color = playerColorScheme.primary
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item(key = "spacer_1") { Spacer(Modifier.height(16.dp)) }

                item(key = "artist_field") {
                    OutlinedTextField(
                        value = searchArtist,
                        onValueChange = { searchArtist = it },
                        label = { Text(stringResource(R.string.artist)) },
                        colors = textFieldColors,
                        placeholder = {
                            Text(
                                song.artistName,
                                color = playerColorScheme.surface
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (showProviders) {
                    item(key = "spacer_2") { Spacer(Modifier.height(16.dp)) }

                    item(key = "providers_header") {
                        Text(
                            text = stringResource(R.string.allow_lyrics_download_from),
                            color = playerColorScheme.primary,
                            style = MaterialTheme.typography.labelMedium,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .padding(bottom = 4.dp)
                        )
                    }

                    items(allProviders, key = { it.name }) { provider ->
                        DialogListItemWithCheckBox(
                            title = provider.displayName,
                            isSelected = provider in selectedProviders,
                            textColor = playerColorScheme.primary,
                            colors = CheckboxColors(
                                checkedCheckmarkColor = playerColorScheme.surface,
                                uncheckedCheckmarkColor = Color.Transparent,
                                disabledCheckmarkColor = playerColorScheme.surface.copy(0.5f),
                                checkedBoxColor = playerColorScheme.primary,
                                uncheckedBoxColor = Color.Transparent,
                                disabledCheckedBoxColor = playerColorScheme.surface.copy(0.5f),
                                disabledUncheckedBoxColor = Color.Transparent,
                                disabledIndeterminateBoxColor = playerColorScheme.primary,
                                checkedBorderColor = playerColorScheme.primary,
                                uncheckedBorderColor = playerColorScheme.primary,
                                disabledBorderColor = playerColorScheme.primary,
                                disabledUncheckedBorderColor = playerColorScheme.primary,
                                disabledIndeterminateBorderColor = playerColorScheme.primary,
                            ),
                            onClick = {
                                if (provider in selectedProviders) {
                                    selectedProviders.remove(provider)
                                } else {
                                    selectedProviders.add(provider)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSearchClick(
                        searchTitle.ifEmpty { song.title },
                        searchArtist.ifEmpty { song.artistName },
                        selectedProviders
                    )
                },
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary.copy(0.5f),
                    disabledContentColor = playerColorScheme.surface.copy(0.5f),
                ),
                enabled = !showProviders || selectedProviders.isNotEmpty()
            ) {
                Text(stringResource(R.string.continue_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}
