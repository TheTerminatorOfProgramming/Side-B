/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

import android.app.Dialog
import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.MetadataField
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

class NowPlayingExtraInfoPreferenceDialog : BottomSheetDialogFragment() {

    private var currentFields: List<MetadataField> = emptyList()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        var extraInfoList = Preferences.nowPlayingExtraInfoList
        if (savedInstanceState != null && savedInstanceState.containsKey(SAVED_KEY)) {
            extraInfoList = BundleCompat.getParcelableArrayList(savedInstanceState, SAVED_KEY, MetadataField::class.java)
                ?: Preferences.nowPlayingExtraInfoList
        }
        currentFields = extraInfoList

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val view = LocalView.current
                SideBTheme {
                    ShuffleBottomSheetDialogSurface {
                        var fields by remember { mutableStateOf(extraInfoList) }
                        SideEffect { currentFields = fields }
                        val lazyListState = rememberLazyListState()
                        val reorderableListState = rememberReorderableLazyListState(lazyListState) { from, to ->
                            if (from.index in fields.indices && to.index in fields.indices) {
                                view.performHapticFeedback()
                                fields = fields.toMutableList().apply {
                                    add(to.index, removeAt(from.index))
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = getString(R.string.select_extra_info_title),
                                color = Color(context.primaryColor()),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )

                            LazyColumn(
                                state = lazyListState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(fields, key = { it.content }) { field ->
                                    ReorderableItem(reorderableListState, key = field.content) { _ ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        val checked = !field.isEnabled
                                                        fields = fields.map {
                                                            if (it.content == field.content) MetadataField(it.content, checked) else it
                                                        }
                                                    }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_drag_vertical_24dp),
                                                    contentDescription = stringResource(R.string.reorder_action),
                                                    tint = Color(context.primaryColor()),
                                                    modifier = Modifier.draggableHandle(
                                                        onDragStarted = {
                                                            view.performHapticFeedback()
                                                        }
                                                    )
                                                )
                                                Text(text = getString(field.content.displayNameRes),
                                                    color = Color(context.primaryColor()),
                                                    style = MaterialTheme.typography.bodyLarge)
                                            }

                                            Checkbox(
                                                checked = field.isEnabled,
                                                colors = CheckboxColors(
                                                    checkedCheckmarkColor = Color(context.surfaceColor()),
                                                    uncheckedCheckmarkColor = Color.Transparent,
                                                    disabledCheckmarkColor = Color(context.surfaceColor()).copy(0.5f),
                                                    checkedBoxColor = Color(context.primaryColor()),
                                                    uncheckedBoxColor = Color.Transparent,
                                                    disabledCheckedBoxColor = Color(context.surfaceColor()).copy(0.5f),
                                                    disabledUncheckedBoxColor = Color.Transparent,
                                                    disabledIndeterminateBoxColor = Color(context.primaryColor()),
                                                    checkedBorderColor = Color(context.primaryColor()),
                                                    uncheckedBorderColor = Color(context.primaryColor()),
                                                    disabledBorderColor = Color(context.primaryColor()),
                                                    disabledUncheckedBorderColor = Color(context.primaryColor()),
                                                    disabledIndeterminateBorderColor = Color(context.primaryColor()),
                                                ),
                                                onCheckedChange = { checked ->
                                                    fields = fields.map {
                                                        if (it.content == field.content) MetadataField(it.content, checked) else it
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = {
                                    fields = Preferences.getDefaultNowPlayingInfo()
                                }) {
                                    Text(text = stringResource(R.string.reset_action),
                                        color = Color(context.primaryColor()))
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        dismiss()
                                    }) {
                                        Text(text = stringResource(android.R.string.cancel),
                                            color = Color(context.primaryColor()))
                                    }
                                    Button(onClick = {
                                        Preferences.nowPlayingExtraInfoList = fields
                                        dismiss()
                                    },
                                        colors = ButtonColors(
                                            containerColor = Color(context.primaryColor()),
                                            contentColor = Color(context.surfaceColor()),
                                            disabledContainerColor = Color(context.primaryColor()).copy(0.5f),
                                            disabledContentColor = Color(context.surfaceColor()).copy(0.5f),
                                        )) {
                                        Text(text = stringResource(android.R.string.ok),
                                            color = Color(context.surfaceColor()),
                                            fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext()).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (currentFields.isNotEmpty()) {
            outState.putParcelableArrayList(SAVED_KEY, ArrayList(currentFields))
        }
    }

    companion object {
        private const val SAVED_KEY = "SavedKey.list"
    }
}
