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

package com.ttop.audiodeck.ui.dialogs.library

import android.R as AndroidR
import android.app.Dialog
import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithCheckBox
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class ArtistSeparatorsDialog : BottomSheetDialogFragment() {

    private val libraryViewModel: LibraryViewModel by activityViewModel()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val entries = resources.getStringArray(R.array.pref_artist_separators_entries).toList()
        val entryValues = resources.getStringArray(R.array.pref_artist_separators_values).toList()
        val initialSelection = Preferences.artistSeparators.toSet()

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        ArtistSeparatorsContent(
                            titles = entries,
                            values = entryValues,
                            initialSelection = initialSelection,
                            onConfirm = { newSelection ->
                                Preferences.artistSeparators = newSelection
                                libraryViewModel.forceReload(ReloadType.Artists)
                                dismiss()
                            },
                            onCancel = {
                                dismiss()
                            }
                        )
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    @Composable
    private fun ArtistSeparatorsContent(
        titles: List<String>,
        values: List<String>,
        initialSelection: Set<String>,
        onConfirm: (Set<String>) -> Unit,
        onCancel: () -> Unit
    ) {
        var selection by remember { mutableStateOf(initialSelection) }
        val context = LocalContext.current
        val primaryColor = Color(context.primaryColor())
        val surfaceColor = Color(context.surfaceColor())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.artist_separators_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Text(
                text = stringResource(R.string.artist_separators_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = primaryColor.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(titles) { index, title ->
                    val value = values.getOrNull(index) ?: return@itemsIndexed
                    val isChecked = selection.contains(value)
                    DialogListItemWithCheckBox(
                        textColor = primaryColor,
                        title = title,
                        isSelected = isChecked,
                        onClick = {
                            selection = selection.toMutableSet().apply {
                                if (isChecked) remove(value) else add(value)
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Text(
                        text = stringResource(AndroidR.string.cancel),
                        color = primaryColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onConfirm(selection) },
                    colors = ButtonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor,
                        disabledContainerColor = primaryColor.copy(alpha = 0.5f),
                        disabledContentColor = surfaceColor.copy(alpha = 0.5f),
                    )
                ) {
                    Text(
                        text = stringResource(AndroidR.string.ok),
                        color = surfaceColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
