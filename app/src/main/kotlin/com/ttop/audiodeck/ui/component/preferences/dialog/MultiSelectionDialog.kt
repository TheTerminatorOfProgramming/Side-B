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

package com.ttop.audiodeck.ui.component.preferences.dialog

import android.R as AndroidR
import android.app.Dialog
import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.dp
import androidx.preference.MultiSelectListPreference
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithCheckBox
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

class MultiSelectionDialog : BottomSheetDialogFragment() {

    private val preferenceKey: String by lazy {
        requireArguments().getString(ARG_KEY, "")
    }

    private val multiSelectListPreference: MultiSelectListPreference?
        get() {
            (parentFragment as? PreferenceFragmentCompat)?.findPreference<MultiSelectListPreference>(preferenceKey)?.let { return it }
            (parentFragmentManager.fragments.firstOrNull { it is PreferenceFragmentCompat } as? PreferenceFragmentCompat)?.findPreference<MultiSelectListPreference>(preferenceKey)?.let { return it }
            (activity?.supportFragmentManager?.fragments?.firstOrNull { it is PreferenceFragmentCompat } as? PreferenceFragmentCompat)?.findPreference<MultiSelectListPreference>(preferenceKey)?.let { return it }
            @Suppress("DEPRECATION")
            return (targetFragment as? PreferenceFragmentCompat)?.findPreference(preferenceKey)
        }

    private var entries: Array<CharSequence>? = null
    private var entryValues: Array<CharSequence>? = null
    private var selectedValues = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preference = multiSelectListPreference
        if (preference != null) {
            entries = preference.entries
            entryValues = preference.entryValues
            selectedValues = preference.values.toMutableSet()
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        DialogView(
                            titles = entries?.map { it.toString() }.orEmpty(),
                            values = entryValues?.map { it.toString() }.orEmpty(),
                            selectedValues = selectedValues,
                            onSelectionChanged = { newSelection ->
                                selectedValues = newSelection.toMutableSet()
                            },
                            onConfirm = {
                                multiSelectListPreference?.let { pref ->
                                    if (pref.callChangeListener(selectedValues)) {
                                        pref.values = selectedValues
                                    }
                                }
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

        return BottomSheetDialog(requireContext()).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    @Composable
    private fun DialogView(
        titles: List<String>,
        values: List<String>,
        selectedValues: Set<String>,
        onSelectionChanged: (Set<String>) -> Unit,
        onConfirm: () -> Unit,
        onCancel: () -> Unit
    ) {
        var selection by remember(selectedValues) { mutableStateOf(selectedValues.toSet()) }
        val context = LocalContext.current
        val primaryColor = Color(context.primaryColor())
        val surfaceColor = Color(context.surfaceColor())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = multiSelectListPreference?.title?.toString().orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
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
                            val newSet = selection.toMutableSet().apply {
                                if (isChecked) remove(value) else add(value)
                            }
                            selection = newSet
                            onSelectionChanged(newSet)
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
                        color = surfaceColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onConfirm,
                    colors = ButtonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor,
                        disabledContainerColor = primaryColor.copy(0.5f),
                        disabledContentColor = surfaceColor.copy(0.5f),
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

    companion object {
        private const val ARG_KEY = "arg_key"

        fun newInstance(key: String?): MultiSelectionDialog {
            return MultiSelectionDialog().withArgs {
                putString(ARG_KEY, key)
            }
        }
    }
}
