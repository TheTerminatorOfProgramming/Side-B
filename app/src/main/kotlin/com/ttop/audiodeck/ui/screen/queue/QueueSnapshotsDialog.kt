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

package com.ttop.audiodeck.ui.screen.queue

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.repository.SavedQueueSession
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QueueSnapshotsDialog(
    snapshots: List<SavedQueueSession>,
    canSaveCurrentQueue: Boolean,
    defaultSnapshotName: String,
    surfaceColor: Color,
    primaryColor: Color,
    onSaveSnapshot: (String) -> Unit,
    onRestoreSnapshot: (SavedQueueSession) -> Unit,
    onDeleteSnapshot: (SavedQueueSession) -> Unit,
    onDismiss: () -> Unit
) {
    var snapshotName by remember(defaultSnapshotName) { mutableStateOf(defaultSnapshotName) }
    val dateFormatter = remember {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_save_24dp),
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(26.dp)
            )
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.queue_snapshots_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.queue_snapshots_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = primaryColor.copy(alpha = 0.72f)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canSaveCurrentQueue) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = primaryColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.18f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = snapshotName,
                                onValueChange = { snapshotName = it },
                                label = { Text(stringResource(R.string.queue_snapshots_name_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = primaryColor,
                                    unfocusedTextColor = primaryColor,
                                    focusedBorderColor = primaryColor,
                                    unfocusedBorderColor = primaryColor.copy(alpha = 0.35f),
                                    focusedLabelColor = primaryColor,
                                    unfocusedLabelColor = primaryColor.copy(alpha = 0.7f),
                                    cursorColor = primaryColor
                                )
                            )
                            Button(
                                onClick = {
                                    onSaveSnapshot(snapshotName.trim().ifEmpty { defaultSnapshotName })
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryColor,
                                    contentColor = surfaceColor
                                )
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_save_24dp),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.queue_snapshots_save_button),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (snapshots.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = primaryColor.copy(alpha = 0.06f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.queue_snapshots_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryColor.copy(alpha = 0.65f),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(snapshots, key = { it.id }) { snapshot ->
                            QueueSnapshotRow(
                                snapshot = snapshot,
                                savedAtLabel = dateFormatter.format(Date(snapshot.createdAt)),
                                primaryColor = primaryColor,
                                onRestore = { onRestoreSnapshot(snapshot) },
                                onDelete = { onDeleteSnapshot(snapshot) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.close_action),
                    color = primaryColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun QueueSnapshotRow(
    snapshot: SavedQueueSession,
    savedAtLabel: String,
    primaryColor: Color,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = primaryColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snapshot.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.queue_snapshots_track_position,
                            (snapshot.currentIndex + 1).coerceAtLeast(1),
                            snapshot.trackCount.coerceAtLeast(1),
                            formatSnapshotTime(snapshot.positionMs)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (snapshot.currentSongTitle.isNotBlank()) {
                        Text(
                            text = "${snapshot.currentSongTitle} • $savedAtLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor.copy(alpha = 0.62f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete_24dp),
                        contentDescription = stringResource(R.string.queue_snapshots_delete_desc),
                        tint = primaryColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Button(
                onClick = onRestore,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor.copy(alpha = 0.18f),
                    contentColor = primaryColor
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.queue_snapshots_restore_button),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun formatSnapshotTime(positionMs: Long): String {
    val totalSeconds = (positionMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
