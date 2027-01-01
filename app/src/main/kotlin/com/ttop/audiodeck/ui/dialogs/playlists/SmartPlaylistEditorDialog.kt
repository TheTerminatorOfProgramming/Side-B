package com.ttop.audiodeck.ui.dialogs.playlists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistDefinition
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistEvaluator
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistField
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistMatchMode
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistOperator
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistRule
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistSortBy

@Composable
fun SmartPlaylistEditorDialog(
    initial: SmartPlaylistDefinition?,
    primaryColor: Color,
    surfaceColor: Color,
    onPreviewCount: suspend (SmartPlaylistDefinition) -> Int,
    onSave: (SmartPlaylistDefinition) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var matchMode by remember(initial) {
        mutableStateOf(initial?.matchMode ?: SmartPlaylistMatchMode.ALL)
    }
    val rules = remember(initial) {
        mutableStateListOf<SmartPlaylistRule>().apply {
            val existing = initial?.rules.orEmpty()
            if (existing.isEmpty()) {
                add(
                    SmartPlaylistRule(
                        field = SmartPlaylistField.GENRE,
                        operator = SmartPlaylistOperator.CONTAINS,
                        value = ""
                    )
                )
            } else {
                addAll(existing)
            }
        }
    }
    var sortBy by remember(initial) {
        mutableStateOf(initial?.sortBy ?: SmartPlaylistSortBy.DATE_ADDED_DESC)
    }
    var trackLimit by remember(initial) { mutableIntStateOf(initial?.limit ?: 100) }
    var previewCount by remember { mutableStateOf<Int?>(null) }

    val draftDefinition = SmartPlaylistDefinition(
        id = initial?.id ?: 0L,
        name = name.trim(),
        matchMode = matchMode,
        rules = rules.toList(),
        sortBy = sortBy,
        limit = trackLimit
    )

    LaunchedEffect(draftDefinition) {
        previewCount = runCatching { onPreviewCount(draftDefinition) }.getOrNull()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = primaryColor,
        unfocusedBorderColor = primaryColor.copy(alpha = 0.4f),
        focusedTextColor = primaryColor,
        unfocusedTextColor = primaryColor,
        cursorColor = primaryColor,
        focusedLabelColor = primaryColor,
        unfocusedLabelColor = primaryColor.copy(alpha = 0.7f)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        titleContentColor = primaryColor,
        textContentColor = primaryColor,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_auto_awesome_24dp),
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (initial == null) {
                        stringResource(R.string.smart_rule_create_title)
                    } else {
                        stringResource(R.string.smart_rule_edit_title)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Starter templates (only when creating a new playlist)
                if (initial == null) {
                    Text(
                        text = stringResource(R.string.smart_rule_templates_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryColor.copy(alpha = 0.8f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        SmartPlaylistEvaluator.starterTemplates.forEach { template ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    name = template.name
                                    matchMode = template.matchMode
                                    rules.clear()
                                    rules.addAll(template.rules)
                                    sortBy = template.sortBy
                                    trackLimit = template.limit
                                },
                                label = {
                                    Text(
                                        text = template.name,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    labelColor = primaryColor
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.smart_rule_name_hint)) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                // Match ALL / Match ANY selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SmartPlaylistMatchMode.entries.forEach { mode ->
                        val selected = matchMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { matchMode = mode },
                            label = {
                                Text(
                                    text = if (mode == SmartPlaylistMatchMode.ALL) {
                                        stringResource(R.string.smart_rule_match_all)
                                    } else {
                                        stringResource(R.string.smart_rule_match_any)
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primaryColor,
                                selectedLabelColor = surfaceColor,
                                labelColor = primaryColor
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Rule list
                rules.forEachIndexed { index, rule ->
                    SmartPlaylistRuleRow(
                        rule = rule,
                        canRemove = rules.size > 1,
                        primaryColor = primaryColor,
                        fieldColors = fieldColors,
                        onUpdate = { updated -> rules[index] = updated },
                        onRemove = { rules.removeAt(index) }
                    )
                }

                OutlinedButton(
                    onClick = {
                        rules.add(
                            SmartPlaylistRule(
                                field = SmartPlaylistField.ARTIST,
                                operator = SmartPlaylistOperator.CONTAINS,
                                value = ""
                            )
                        )
                    },
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.smart_rule_add_rule))
                }

                // Sort & Limit selectors
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1.4f)) {
                        var sortExpanded by remember { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = { sortExpanded = true },
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sortLabel(sortBy),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = sortExpanded,
                            onDismissRequest = { sortExpanded = false }
                        ) {
                            SmartPlaylistSortBy.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(sortLabel(option)) },
                                    onClick = {
                                        sortBy = option
                                        sortExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        var limitExpanded by remember { mutableStateOf(false) }
                        val limitOptions = listOf(25, 50, 100, 250, 0)
                        OutlinedButton(
                            onClick = { limitExpanded = true },
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (trackLimit == 0) {
                                    stringResource(R.string.smart_rule_limit_none)
                                } else {
                                    stringResource(R.string.smart_rule_limit_count, trackLimit)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = limitExpanded,
                            onDismissRequest = { limitExpanded = false }
                        ) {
                            limitOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (opt == 0) stringResource(R.string.smart_rule_limit_none)
                                            else stringResource(R.string.smart_rule_limit_count, opt)
                                        )
                                    },
                                    onClick = {
                                        trackLimit = opt
                                        limitExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Live matching preview badge
                previewCount?.let { count ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = primaryColor.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.smart_rule_preview_matches, count),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel), color = primaryColor)
            }
        },
        confirmButton = {
            val canSave = name.isNotBlank() && rules.any { it.value.isNotBlank() }
            Button(
                onClick = {
                    onSave(
                        draftDefinition.copy(
                            rules = rules.filter { it.value.isNotBlank() }
                        )
                    )
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                )
            ) {
                Text(stringResource(R.string.save_action))
            }
        }
    )
}

@Composable
private fun SmartPlaylistRuleRow(
    rule: SmartPlaylistRule,
    canRemove: Boolean,
    primaryColor: Color,
    fieldColors: androidx.compose.material3.TextFieldColors,
    onUpdate: (SmartPlaylistRule) -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = primaryColor.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Field dropdown
                Box(modifier = Modifier.weight(1f)) {
                    var fieldExpanded by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = { fieldExpanded = true },
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = fieldLabel(rule.field),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = fieldExpanded,
                        onDismissRequest = { fieldExpanded = false }
                    ) {
                        SmartPlaylistField.entries.forEach { field ->
                            DropdownMenuItem(
                                text = { Text(fieldLabel(field)) },
                                onClick = {
                                    val validOps = field.supportedOperators
                                    val nextOp = if (rule.operator in validOps) rule.operator else validOps.first()
                                    onUpdate(rule.copy(field = field, operator = nextOp))
                                    fieldExpanded = false
                                }
                            )
                        }
                    }
                }

                // Operator dropdown
                Box(modifier = Modifier.weight(1f)) {
                    var opExpanded by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = { opExpanded = true },
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = operatorLabel(rule.operator),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = opExpanded,
                        onDismissRequest = { opExpanded = false }
                    ) {
                        rule.field.supportedOperators.forEach { op ->
                            DropdownMenuItem(
                                text = { Text(operatorLabel(op)) },
                                onClick = {
                                    onUpdate(rule.copy(operator = op))
                                    opExpanded = false
                                }
                            )
                        }
                    }
                }

                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = stringResource(R.string.delete_action),
                            tint = primaryColor.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = rule.value,
                onValueChange = { onUpdate(rule.copy(value = it)) },
                placeholder = {
                    Text(
                        text = valueHint(rule.field),
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryColor.copy(alpha = 0.45f)
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (rule.field.isNumeric) KeyboardType.Number else KeyboardType.Text
                ),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

internal fun fieldLabel(field: SmartPlaylistField): String = when (field) {
    SmartPlaylistField.TITLE -> "Title"
    SmartPlaylistField.ARTIST -> "Artist"
    SmartPlaylistField.ALBUM -> "Album"
    SmartPlaylistField.ALBUM_ARTIST -> "Album Artist"
    SmartPlaylistField.GENRE -> "Genre"
    SmartPlaylistField.FILE_PATH -> "Folder / Path"
    SmartPlaylistField.YEAR -> "Year"
    SmartPlaylistField.DURATION_SECONDS -> "Duration (sec)"
    SmartPlaylistField.PLAY_COUNT -> "Play Count"
    SmartPlaylistField.SKIP_COUNT -> "Skip Count"
    SmartPlaylistField.ADDED_DAYS_AGO -> "Added (days ago)"
    SmartPlaylistField.LAST_PLAYED_DAYS_AGO -> "Last Played (days)"
    SmartPlaylistField.BITRATE_KBPS -> "Bitrate (kbps)"
}

internal fun operatorLabel(op: SmartPlaylistOperator): String = when (op) {
    SmartPlaylistOperator.CONTAINS -> "Contains"
    SmartPlaylistOperator.NOT_CONTAINS -> "Does not contain"
    SmartPlaylistOperator.EQUALS -> "Equals"
    SmartPlaylistOperator.NOT_EQUALS -> "Not equals"
    SmartPlaylistOperator.STARTS_WITH -> "Starts with"
    SmartPlaylistOperator.GREATER_THAN -> ">"
    SmartPlaylistOperator.GREATER_OR_EQUAL -> ">="
    SmartPlaylistOperator.LESS_THAN -> "<"
    SmartPlaylistOperator.LESS_OR_EQUAL -> "<="
}

internal fun sortLabel(sortBy: SmartPlaylistSortBy): String = when (sortBy) {
    SmartPlaylistSortBy.TITLE_ASC -> "Sort: Title"
    SmartPlaylistSortBy.ARTIST_ASC -> "Sort: Artist"
    SmartPlaylistSortBy.ALBUM_ASC -> "Sort: Album"
    SmartPlaylistSortBy.YEAR_DESC -> "Sort: Year"
    SmartPlaylistSortBy.DATE_ADDED_DESC -> "Sort: Recently Added"
    SmartPlaylistSortBy.PLAY_COUNT_DESC -> "Sort: Most Played"
    SmartPlaylistSortBy.LAST_PLAYED_DESC -> "Sort: Recently Played"
    SmartPlaylistSortBy.DURATION_DESC -> "Sort: Longest"
    SmartPlaylistSortBy.RANDOM -> "Sort: Random"
}

private fun valueHint(field: SmartPlaylistField): String = when (field) {
    SmartPlaylistField.GENRE -> "e.g. Rock, Synthwave"
    SmartPlaylistField.YEAR -> "e.g. 2015"
    SmartPlaylistField.DURATION_SECONDS -> "e.g. 240"
    SmartPlaylistField.PLAY_COUNT -> "e.g. 5"
    SmartPlaylistField.SKIP_COUNT -> "e.g. 2"
    SmartPlaylistField.ADDED_DAYS_AGO -> "e.g. 30"
    SmartPlaylistField.LAST_PLAYED_DAYS_AGO -> "e.g. 60"
    SmartPlaylistField.BITRATE_KBPS -> "e.g. 320"
    SmartPlaylistField.FILE_PATH -> "e.g. /FLAC/"
    else -> "Enter value"
}
