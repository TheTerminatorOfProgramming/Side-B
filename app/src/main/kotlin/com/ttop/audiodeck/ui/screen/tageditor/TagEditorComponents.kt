package com.ttop.audiodeck.ui.screen.tageditor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ttop.audiodeck.data.remote.discogs.model.DiscogsSearchResult
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.remote.musicbrainz.model.MusicBrainzRecording

@Composable
fun TagEditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    primaryColor: Color,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = if (keyboardType == KeyboardType.Number) {
        KeyboardCapitalization.None
    } else {
        KeyboardCapitalization.Words
    },
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            keyboardType = keyboardType
        ),
        trailingIcon = trailingIcon,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = primaryColor,
            unfocusedTextColor = primaryColor,
            focusedBorderColor = primaryColor,
            unfocusedBorderColor = primaryColor.copy(alpha = 0.45f),
            focusedLabelColor = primaryColor,
            unfocusedLabelColor = primaryColor.copy(alpha = 0.7f),
            cursorColor = primaryColor,
            focusedTrailingIconColor = primaryColor,
            unfocusedTrailingIconColor = primaryColor
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun TagEditorTwoColumnRow(
    modifier: Modifier = Modifier,
    startContent: @Composable () -> Unit,
    endContent: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            startContent()
        }
        Box(modifier = Modifier.weight(1f)) {
            endContent()
        }
    }
}

@Composable
fun TagEditorGenreField(
    value: String,
    onValueChange: (String) -> Unit,
    primaryColor: Color,
    onSelectGenreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TagEditorTextField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(R.string.genre),
        primaryColor = primaryColor,
        modifier = modifier,
        trailingIcon = {
            IconButton(onClick = onSelectGenreClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_drop_down_24dp),
                    contentDescription = stringResource(R.string.genre),
                    tint = primaryColor
                )
            }
        }
    )
}

@Composable
fun TagEditorGenreDialog(
    genres: List<String>,
    surfaceColor: Color,
    primaryColor: Color,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    libraryGenres: List<String> = emptyList()
) {
    var query by remember { mutableStateOf("") }
    val trimmedQuery = query.trim()

    val filteredLibraryGenres = remember(libraryGenres, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            libraryGenres
        } else {
            libraryGenres.filter { it.contains(trimmedQuery, ignoreCase = true) }
        }
    }
    val libraryGenreKeys = remember(libraryGenres) {
        libraryGenres.mapTo(HashSet(libraryGenres.size)) { it.lowercase() }
    }
    val filteredStandardGenres = remember(genres, libraryGenreKeys, trimmedQuery) {
        genres.filter { genre ->
            genre.lowercase() !in libraryGenreKeys &&
                (trimmedQuery.isEmpty() || genre.contains(trimmedQuery, ignoreCase = true))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        title = {
            Text(
                text = stringResource(R.string.genre),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TagEditorTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = stringResource(R.string.search_label),
                    primaryColor = primaryColor,
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close_24dp),
                                    contentDescription = null,
                                    tint = primaryColor
                                )
                            }
                        }
                    } else {
                        null
                    }
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    if (filteredLibraryGenres.isNotEmpty()) {
                        item(key = "header_library_genres") {
                            Text(
                                text = stringResource(R.string.library_genres_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        items(filteredLibraryGenres, key = { "lib_$it" }) { genre ->
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.bodyLarge,
                                color = primaryColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(genre) }
                                    .padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                        }
                    }
                    if (filteredStandardGenres.isNotEmpty()) {
                        if (filteredLibraryGenres.isNotEmpty()) {
                            item(key = "header_standard_genres") {
                                Text(
                                    text = stringResource(R.string.standard_genres_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryColor.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 6.dp)
                                )
                            }
                        }
                        items(filteredStandardGenres, key = { "std_$it" }) { genre ->
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.bodyLarge,
                                color = primaryColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(genre) }
                                    .padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
fun MusicBrainzSearchDialog(
    initialTitle: String,
    initialArtist: String,
    surfaceColor: Color,
    primaryColor: Color,
    onSearch: (title: String, artist: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var artist by remember(initialArtist) { mutableStateOf(initialArtist) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        title = {
            Text(
                text = stringResource(R.string.musicbrainz_search_title),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.musicbrainz_search_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryColor.copy(alpha = 0.85f)
                )

                TagEditorTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(R.string.title),
                    primaryColor = primaryColor,
                    trailingIcon = if (title.isNotEmpty()) {
                        {
                            IconButton(onClick = { title = "" }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close_24dp),
                                    contentDescription = null,
                                    tint = primaryColor
                                )
                            }
                        }
                    } else {
                        null
                    }
                )

                TagEditorTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = stringResource(R.string.artist),
                    primaryColor = primaryColor,
                    trailingIcon = if (artist.isNotEmpty()) {
                        {
                            IconButton(onClick = { artist = "" }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close_24dp),
                                    contentDescription = null,
                                    tint = primaryColor
                                )
                            }
                        }
                    } else {
                        null
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSearch(title, artist) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                )
            ) {
                Text(stringResource(R.string.search_label))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
fun MusicBrainzRecordingSelectionDialog(
    recordings: List<MusicBrainzRecording>,
    surfaceColor: Color,
    primaryColor: Color,
    onSelect: (MusicBrainzRecording) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        title = {
            Text(
                text = stringResource(R.string.musicbrainz_select_recording),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                items(recordings, key = { it.id }) { recording ->
                    val artist = recording.artistCredit.joinToString("; ") { it.name }
                    val release = recording.releases.firstOrNull()?.title ?: "Unknown Album"
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(recording) }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "$artist - ${recording.title}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = primaryColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = release,
                            style = MaterialTheme.typography.bodySmall,
                            color = primaryColor.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider(color = primaryColor.copy(alpha = 0.14f))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
fun DiscogsApiSearchDialog(
    initialQuery: String,
    surfaceColor: Color,
    primaryColor: Color,
    onSearch: (query: String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        title = {
            Text(
                text = stringResource(R.string.discogs_search_title),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.discogs_search_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryColor.copy(alpha = 0.85f)
                )

                TagEditorTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = stringResource(R.string.search_label),
                    primaryColor = primaryColor,
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close_24dp),
                                    contentDescription = null,
                                    tint = primaryColor
                                )
                            }
                        }
                    } else {
                        null
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSearch(query) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                )
            ) {
                Text(stringResource(R.string.search_label))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
fun DiscogsReleaseSelectionDialog(
    results: List<DiscogsSearchResult>?,
    surfaceColor: Color,
    primaryColor: Color,
    onSelect: (DiscogsSearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        title = {
            Text(
                text = stringResource(R.string.discogs_search_title),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            if (results == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = primaryColor)
                }
            } else if (results.isEmpty()) {
                Text(
                    text = stringResource(R.string.discogs_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryColor.copy(alpha = 0.85f),
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    items(results, key = { it.id }) { result ->
                        val subtitle = listOfNotNull(
                            result.year.takeIf { it.isNotBlank() },
                            result.format.joinToString(", ").takeIf { it.isNotBlank() },
                            result.label.joinToString(", ").takeIf { it.isNotBlank() },
                            result.country.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(result) }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            if (result.coverImage.isNotBlank()) {
                                AsyncImage(
                                    model = result.coverImage,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = result.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = primaryColor.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = primaryColor.copy(alpha = 0.14f))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun TagEditorFieldsPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TagEditorTextField(
                value = "Instant Crush",
                onValueChange = {},
                label = "Title",
                primaryColor = MaterialTheme.colorScheme.primary
            )
            TagEditorTwoColumnRow(
                startContent = {
                    TagEditorGenreField(
                        value = "Electronic",
                        onValueChange = {},
                        primaryColor = MaterialTheme.colorScheme.primary,
                        onSelectGenreClick = {}
                    )
                },
                endContent = {
                    TagEditorTextField(
                        value = "2013",
                        onValueChange = {},
                        label = "Year",
                        primaryColor = MaterialTheme.colorScheme.primary,
                        keyboardType = KeyboardType.Number
                    )
                }
            )
            Spacer(Modifier)
        }
    }
}

@Preview
@Composable
private fun MusicBrainzSearchDialogPreview() {
    MaterialTheme {
        MusicBrainzSearchDialog(
            initialTitle = "Instant Crush",
            initialArtist = "Daft Punk",
            surfaceColor = MaterialTheme.colorScheme.surface,
            primaryColor = MaterialTheme.colorScheme.primary,
            onSearch = { _, _ -> },
            onDismiss = {}
        )
    }
}
