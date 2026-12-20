/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize

import android.app.Dialog
import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.edit
import androidx.core.os.bundleOf
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.koin.android.ext.android.inject

class LyricsFontSizeFragment : BottomSheetDialogFragment() {

    private val preferences: SharedPreferences by inject()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val initialTab = arguments?.getInt(ARG_INITIAL_TAB, TAB_SYNCED) ?: TAB_SYNCED
        val isTabletLayout = arguments?.getBoolean(ARG_IS_TABLET, false) ?: false

        val syncedKey = if (isTabletLayout) {
            LyricsViewSettings.Key.SYNCED_FONT_SIZE_FOLDABLE
        } else {
            LyricsViewSettings.Key.SYNCED_FONT_SIZE
        }
        val unsyncedKey = if (isTabletLayout) {
            LyricsViewSettings.Key.UNSYNCED_FONT_SIZE_FOLDABLE
        } else {
            LyricsViewSettings.Key.UNSYNCED_FONT_SIZE
        }
        val defaultSize = if (isTabletLayout) DEFAULT_TABLET_LYRICS_FONT_SIZE else DEFAULT_PHONE_LYRICS_FONT_SIZE
        val initialSynced = preferences.getInt(syncedKey, defaultSize)
            .coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE)
        val initialUnsynced = preferences.getInt(unsyncedKey, defaultSize)
            .coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE)

        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    LyricsFontSizeBottomSheet(
                        initialTab = initialTab,
                        initialSyncedSize = initialSynced,
                        initialUnsyncedSize = initialUnsynced,
                        defaultSize = defaultSize,
                        onConfirm = { newSynced, newUnsynced ->
                            preferences.edit {
                                putInt(syncedKey, newSynced)
                                putInt(unsyncedKey, newUnsynced)
                            }
                            dismiss()
                        },
                        onCancel = { dismiss() }
                    )
                }
            }
        }

        return BottomSheetDialog(requireContext()).also { dialog ->
            dialog.setContentView(view)
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.skipCollapsed = true
        }
    }

    companion object {
        const val TAB_SYNCED = 0
        const val TAB_UNSYNCED = 1
        private const val ARG_INITIAL_TAB = "arg_initial_tab"
        private const val ARG_IS_TABLET = "arg_is_tablet"

        fun newInstance(initialTab: Int, isTabletLayout: Boolean): LyricsFontSizeFragment {
            return LyricsFontSizeFragment().apply {
                arguments = bundleOf(
                    ARG_INITIAL_TAB to initialTab,
                    ARG_IS_TABLET to isTabletLayout
                )
            }
        }
    }
}
