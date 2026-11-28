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

package com.ttop.audiodeck.ui.screen.tageditor

import android.app.Dialog
import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.setFragmentResult
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

/**
 * @author Christians M. A. (mardous)
 */
class TagEditorImageBottomSheet : BottomSheetDialogFragment() {

    private val isArtist: Boolean by lazy {
        requireArguments().getBoolean(ARG_IS_ARTIST, false)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val items = if (isArtist) {
            listOf(
                Triple(R.drawable.ic_image_24dp, R.string.set_artist_image, 0),
                Triple(R.drawable.ic_search_24dp, R.string.web_search, 1),
                Triple(R.drawable.ic_restart_alt_24dp, R.string.reset_artist_image, 2)
            )
        } else {
            listOf(
                Triple(R.drawable.ic_download_24dp, R.string.download_image, 0),
                Triple(R.drawable.ic_file_open_24dp, R.string.pick_from_local_storage, 1),
                Triple(R.drawable.ic_search_24dp, R.string.web_search, 2),
                Triple(R.drawable.ic_restart_alt_24dp, R.string.restore_default, 3),
                Triple(R.drawable.ic_delete_24dp, R.string.remove_cover, 4)
            )
        }

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        DialogView(
                            title = getString(R.string.update_image),
                            items = items,
                            onSelection = { index ->
                                setFragmentResult(
                                    REQUEST_KEY,
                                    Bundle().apply { putInt(RESULT_INDEX, index) }
                                )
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
    private fun DialogView(
        title: String,
        items: List<Triple<Int, Int, Int>>,
        onSelection: (Int) -> Unit
    ) {
        val context = LocalContext.current
        val primaryColor = Color(context.primaryColor())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (title.isNotEmpty()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items.size) { index ->
                    val (iconRes, labelRes, actionIndex) = items[index]
                    val label = stringResource(id = labelRes)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelection(actionIndex) }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = primaryColor.copy(alpha = 0.12f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    painter = painterResource(id = iconRes),
                                    contentDescription = label,
                                    tint = primaryColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = primaryColor,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val REQUEST_KEY = "tag_editor_image_bottom_sheet_result"
        const val RESULT_INDEX = "result_index"
        private const val ARG_IS_ARTIST = "arg_is_artist"

        fun show(fragmentManager: FragmentManager, isArtist: Boolean, onSelected: (Int) -> Unit) {
            val dialog = TagEditorImageBottomSheet().withArgs {
                putBoolean(ARG_IS_ARTIST, isArtist)
            }
            dialog.show(fragmentManager, "TagEditorImageBottomSheet")
            dialog.parentFragmentManager.setFragmentResultListener(REQUEST_KEY, dialog) { _, bundle ->
                val index = bundle.getInt(RESULT_INDEX, -1)
                if (index != -1) {
                    onSelected(index)
                }
            }
        }
    }
}
