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
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.LIBRARY_CATEGORIES
import com.ttop.audiodeck.util.Preferences
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

class CategoriesPreferenceDialog : BottomSheetDialogFragment() {

    private var currentCategories: List<CategoryInfo> = emptyList()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        var categoryInfos = Preferences.libraryCategories
        if (savedInstanceState != null && savedInstanceState.containsKey(LIBRARY_CATEGORIES)) {
            categoryInfos = BundleCompat.getParcelableArrayList(
                savedInstanceState, LIBRARY_CATEGORIES, CategoryInfo::class.java
            ) ?: Preferences.libraryCategories
        }
        currentCategories = categoryInfos

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val view = LocalView.current
                SideBTheme {
                    ShuffleBottomSheetDialogSurface {
                        var categories by remember { mutableStateOf(categoryInfos) }
                        SideEffect { currentCategories = categories }
                        val lazyListState = rememberLazyListState()
                        val reorderableListState = rememberReorderableLazyListState(lazyListState) { from, to ->
                            if (from.index in categories.indices && to.index in categories.indices) {
                                view.performHapticFeedback()
                                categories = categories.toMutableList().apply {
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
                                text = getString(R.string.library_categories_title),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )

                            LazyColumn(
                                state = lazyListState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(categories, key = { it.category }) { category ->
                                    ReorderableItem(reorderableListState, key = category.category) { _ ->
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
                                                    .then(
                                                        if (category.category != CategoryInfo.Category.Settings) {
                                                            Modifier.clickable {
                                                                val checked = !category.visible
                                                                if (checked && categories.count { it.visible } >= CategoryInfo.MAX_VISIBLE_CATEGORIES) {
                                                                    context.showToast(getString(R.string.you_cannot_select_more_than_7_categories))
                                                                } else if (!checked && categories.count { it.visible } <= 2) {
                                                                    context.showToast(R.string.you_have_to_select_at_least_two_categories)
                                                                } else {
                                                                    categories = categories.map {
                                                                        if (it.category == category.category) CategoryInfo(it.category, checked) else it
                                                                    }
                                                                }
                                                            }
                                                        } else Modifier
                                                    )
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_drag_vertical_24dp),
                                                    contentDescription = stringResource(R.string.reorder_action),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.draggableHandle(
                                                        onDragStarted = {
                                                            view.performHapticFeedback()
                                                        }
                                                    )
                                                )
                                                Text(
                                                    text = stringResource(category.category.titleRes),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                            }

                                            if (category.category != CategoryInfo.Category.Settings) {
                                                Checkbox(
                                                    checked = category.visible,
                                                    colors = CheckboxColors(
                                                        checkedCheckmarkColor = MaterialTheme.colorScheme.surface,
                                                        uncheckedCheckmarkColor = Color.Transparent,
                                                        disabledCheckmarkColor = MaterialTheme.colorScheme.surface.copy(0.5f),
                                                        checkedBoxColor = MaterialTheme.colorScheme.primary,
                                                        uncheckedBoxColor = Color.Transparent,
                                                        disabledCheckedBoxColor = MaterialTheme.colorScheme.surface.copy(0.5f),
                                                        disabledUncheckedBoxColor = Color.Transparent,
                                                        disabledIndeterminateBoxColor = MaterialTheme.colorScheme.primary,
                                                        checkedBorderColor = MaterialTheme.colorScheme.primary,
                                                        uncheckedBorderColor = MaterialTheme.colorScheme.primary,
                                                        disabledBorderColor = MaterialTheme.colorScheme.primary,
                                                        disabledUncheckedBorderColor = MaterialTheme.colorScheme.primary,
                                                        disabledIndeterminateBorderColor = MaterialTheme.colorScheme.primary,
                                                    ),
                                                    onCheckedChange = { checked ->
                                                        if (checked && categories.count { it.visible } >= CategoryInfo.MAX_VISIBLE_CATEGORIES) {
                                                            context.showToast(getString(R.string.you_cannot_select_more_than_7_categories))
                                                        } else if (!checked && categories.count { it.visible } <= 2) {
                                                            context.showToast(R.string.you_have_to_select_at_least_two_categories)
                                                        } else {
                                                            categories = categories.map {
                                                                if (it.category == category.category) CategoryInfo(it.category, checked) else it
                                                            }
                                                        }
                                                    }
                                                )
                                            }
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
                                    categories = if (!Preferences.isHomeScreenEnabled) {
                                        Preferences.toggleHomeCategory(Preferences.defaultCategories, false)
                                    } else {
                                        Preferences.defaultCategories
                                    }
                                }) {
                                    Text(
                                        text = getString(R.string.reset_action),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { dismiss() }) {
                                        Text(
                                            text = stringResource(android.R.string.cancel),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (categories.any { it.visible }) {
                                                Preferences.libraryCategories = categories
                                            }
                                            dismiss()
                                        },
                                        colors = ButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.surface,
                                            disabledContainerColor = MaterialTheme.colorScheme.primary,
                                            disabledContentColor = MaterialTheme.colorScheme.surface,
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(android.R.string.ok),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.surface
                                        )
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
        if (currentCategories.isNotEmpty()) {
            outState.putParcelableArrayList(LIBRARY_CATEGORIES, ArrayList(currentCategories))
        }
    }
}
