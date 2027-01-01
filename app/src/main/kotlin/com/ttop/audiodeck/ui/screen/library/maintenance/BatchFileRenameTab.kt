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

package com.ttop.audiodeck.ui.screen.library.maintenance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.library.BatchFileRenamer
import com.ttop.audiodeck.data.local.library.BatchRenameInput
import com.ttop.audiodeck.data.local.library.BatchRenamePlanItem
import com.ttop.audiodeck.data.local.library.RenameItemStatus
import com.ttop.audiodeck.data.local.library.RenameTemplatePreset
import com.ttop.audiodeck.data.model.Song

@Composable
internal fun BatchFileRenameTabContent(
    songs: List<Song>,
    palette: MaintenancePalette,
    isRenaming: Boolean,
    renameCompletedCount: Int,
    renameTotalCount: Int,
    onExecuteRenames: (List<BatchRenamePlanItem>) -> Unit
) {
    var template by rememberSaveable { mutableStateOf(RenameTemplatePreset.TRACK_TITLE.template) }
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val filteredInputs = remember(songs, filterQuery) {
        val query = filterQuery.trim().lowercase()
        songs
            .asSequence()
            .filter { song ->
                if (query.isEmpty()) true
                else {
                    song.title.lowercase().contains(query) ||
                        song.artistName.lowercase().contains(query) ||
                        song.albumName.lowercase().contains(query) ||
                        song.data.lowercase().contains(query)
                }
            }
            .map { song ->
                BatchRenameInput(
                    id = song.id,
                    currentFileName = song.fileName,
                    folderPath = song.data.substringBeforeLast('/', ""),
                    title = song.title,
                    artistName = song.artistName,
                    albumName = song.albumName,
                    albumArtistName = song.albumArtistName,
                    genreName = song.genreName,
                    year = song.year,
                    trackNumber = song.trackNumber
                )
            }
            .toList()
    }

    val plan = remember(filteredInputs, template) {
        BatchFileRenamer.planRenames(filteredInputs, template)
    }

    val sortedPreviewItems = remember(plan) {
        plan.items.sortedBy { item ->
            when (item.status) {
                RenameItemStatus.CONFLICT -> 0
                RenameItemStatus.READY -> 1
                RenameItemStatus.INVALID_TEMPLATE -> 2
                RenameItemStatus.UNCHANGED -> 3
            }
        }
    }

    val readyItems = plan.readyItems

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.primary,
            textContentColor = palette.secondaryText,
            title = {
                Text(
                    text = stringResource(R.string.batch_rename_confirm_title, readyItems.size),
                    fontWeight = FontWeight.Bold,
                    color = palette.primary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.batch_rename_confirm_message),
                    color = palette.secondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onExecuteRenames(readyItems)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.surface
                    )
                ) {
                    Text(stringResource(R.string.batch_rename_confirm_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = palette.primary)
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = MaintenanceListContentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "batch_rename_controls") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Template presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RenameTemplatePreset.entries.forEach { preset ->
                            val labelRes = when (preset) {
                                RenameTemplatePreset.TRACK_TITLE -> R.string.batch_rename_preset_track_title
                                RenameTemplatePreset.TRACK_ARTIST_TITLE -> R.string.batch_rename_preset_track_artist_title
                                RenameTemplatePreset.ARTIST_TITLE -> R.string.batch_rename_preset_artist_title
                                RenameTemplatePreset.DISC_TRACK_TITLE -> R.string.batch_rename_preset_disc_track_title
                            }
                            FilterChip(
                                selected = template == preset.template,
                                onClick = { template = preset.template },
                                label = { Text(stringResource(labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = palette.chipUnselectedSurface,
                                    labelColor = palette.primary,
                                    selectedContainerColor = palette.primary,
                                    selectedLabelColor = palette.surface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = template == preset.template,
                                    borderColor = palette.border,
                                    selectedBorderColor = palette.primary
                                )
                            )
                        }
                    }

                    // Custom template input
                    OutlinedTextField(
                        value = template,
                        onValueChange = { template = it },
                        label = { Text(stringResource(R.string.batch_rename_template_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.primary,
                            unfocusedTextColor = palette.primary,
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.border,
                            focusedLabelColor = palette.primary,
                            unfocusedLabelColor = palette.secondaryText,
                            cursorColor = palette.primary
                        )
                    )

                    // Token helper chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BatchFileRenamer.supportedTokens.forEach { token ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.pillSurface,
                                onClick = {
                                    template = if (template.isBlank() || template.endsWith(" ") || template.endsWith("-")) {
                                        "$template$token"
                                    } else {
                                        "$template - $token"
                                    }
                                }
                            ) {
                                Text(
                                    text = token,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Filter input
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        label = { Text(stringResource(R.string.batch_rename_filter_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.primary,
                            unfocusedTextColor = palette.primary,
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.border,
                            focusedLabelColor = palette.primary,
                            unfocusedLabelColor = palette.secondaryText,
                            cursorColor = palette.primary
                        )
                    )

                    // Summary & action button
                    Text(
                        text = stringResource(
                            R.string.batch_rename_summary,
                            readyItems.size,
                            plan.unchangedCount,
                            plan.conflictCount
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.secondaryText
                    )

                    if (isRenaming && renameTotalCount > 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(
                                    R.string.batch_rename_progress,
                                    renameCompletedCount,
                                    renameTotalCount
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary
                            )
                            LinearProgressIndicator(
                                progress = {
                                    (renameCompletedCount.toFloat() / renameTotalCount.toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.primary,
                                trackColor = palette.progressTrack
                            )
                        }
                    }

                    Button(
                        onClick = { showConfirmDialog = true },
                        enabled = !isRenaming && readyItems.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.surface,
                            disabledContainerColor = palette.primary.copy(alpha = 0.22f),
                            disabledContentColor = palette.primary.copy(alpha = 0.55f)
                        )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.batch_rename_action_button, readyItems.size),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (sortedPreviewItems.isEmpty()) {
            item(key = "batch_rename_empty") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.batch_rename_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary
                        )
                        Text(
                            text = stringResource(R.string.batch_rename_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText
                        )
                    }
                }
            }
        } else {
            items(
                items = sortedPreviewItems.take(250),
                key = { it.input.id }
            ) { item ->
                BatchRenamePreviewCard(item = item, palette = palette)
            }
        }
    }
}

@Composable
private fun BatchRenamePreviewCard(
    item: BatchRenamePlanItem,
    palette: MaintenancePalette
) {
    val statusLabel = when (item.status) {
        RenameItemStatus.READY -> stringResource(R.string.batch_rename_status_ready)
        RenameItemStatus.UNCHANGED -> stringResource(R.string.batch_rename_status_unchanged)
        RenameItemStatus.CONFLICT -> stringResource(R.string.batch_rename_status_conflict)
        RenameItemStatus.INVALID_TEMPLATE -> stringResource(R.string.batch_rename_status_invalid)
    }
    val statusBg = when (item.status) {
        RenameItemStatus.READY -> palette.primary.copy(alpha = 0.16f)
        RenameItemStatus.CONFLICT,
        RenameItemStatus.INVALID_TEMPLATE -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
        RenameItemStatus.UNCHANGED -> palette.primary.copy(alpha = 0.08f)
    }
    val statusFg = when (item.status) {
        RenameItemStatus.READY -> palette.primary
        RenameItemStatus.CONFLICT,
        RenameItemStatus.INVALID_TEMPLATE -> MaterialTheme.colorScheme.error
        RenameItemStatus.UNCHANGED -> palette.mutedText
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.subtleDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.input.currentFileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (item.proposedFileName.isNotBlank() && item.status != RenameItemStatus.UNCHANGED) {
                Text(
                    text = "→ ${item.proposedFileName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.status == RenameItemStatus.CONFLICT) statusFg else palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.input.folderPath.isNotBlank()) {
                Text(
                    text = item.input.folderPath,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
