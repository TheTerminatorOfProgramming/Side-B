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
import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.ui.component.compose.DialogListItem
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.COVER_DOUBLE_TAP_ACTION
import com.ttop.audiodeck.util.Preferences
import org.koin.android.ext.android.get

/**
 * @author Christians M. A. (mardous)
 */
class ActionOnCoverPreferenceDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val prefKey = requireArguments().getString(EXTRA_KEY)
        checkNotNull(prefKey)

        val allActions = NowPlayingAction.entries.toMutableList()
        removeActionsForPrefKey(prefKey, allActions)

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(arguments?.getCharSequence(EXTRA_TITLE))
            .setView(
                ComposeView(requireContext()).apply {
                    setViewCompositionStrategy(
                        ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
                    )
                    setContent {
                        AudioDeckTheme {
                            var currentAction by remember {
                                mutableStateOf(getCurrentAction(prefKey))
                            }
                            LaunchedEffect(currentAction) {
                                get<SharedPreferences>().edit {
                                    putString(prefKey, currentAction.name)
                                }
                            }
                            DialogScreen(
                                actions = allActions,
                                selected = currentAction,
                                onActionClick = { action -> currentAction = action }
                            )
                        }
                    }
                }
            )
            .setPositiveButton(R.string.close_action, null)
            .create()
    }

    @Composable
    private fun DialogScreen(
        actions: List<NowPlayingAction>,
        selected: NowPlayingAction,
        onActionClick: (NowPlayingAction) -> Unit
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.wrapContentHeight()
        ) {
            var maxItemHeight by remember { mutableIntStateOf(0) }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(top = 24.dp)
            ) {
                items(actions) { action ->
                    DialogListItem(
                        title = stringResource(action.titleRes),
                        leadingIcon = painterResource(action.iconRes),
                        isSelected = action == selected,
                        onClick = { onActionClick(action) },
                        modifier = Modifier
                            .then(
                                if (maxItemHeight > 0)
                                    Modifier.height(with(LocalDensity.current) { maxItemHeight.toDp() })
                                else Modifier
                            )
                            .onGloballyPositioned {
                                val height = it.size.height
                                if (height > maxItemHeight) {
                                    maxItemHeight = height
                                }
                            }
                    )
                }
            }
        }
    }

    private fun removeActionsForPrefKey(prefKey: String, actions: MutableList<NowPlayingAction>) {
        val exclusivityMap = mapOf(
            COVER_DOUBLE_TAP_ACTION to listOf(
                NowPlayingAction.TogglePlayState,
                NowPlayingAction.Lyrics,
                NowPlayingAction.LyricsEditor,
                NowPlayingAction.SoundSettings,
                NowPlayingAction.TagEditor,
                NowPlayingAction.OpenPlayQueue,
                NowPlayingAction.OpenArtist,
                NowPlayingAction.OpenAlbum,
                NowPlayingAction.SeekBackward,
                NowPlayingAction.SeekForward
            )
        )

        exclusivityMap[prefKey]?.forEach {
            if (it != NowPlayingAction.Nothing) {
                actions.remove(it)
            }
        }
    }

    private fun getCurrentAction(prefKey: String) = when (prefKey) {
        COVER_DOUBLE_TAP_ACTION -> Preferences.coverDoubleTapAction
        else -> Preferences.coverDoubleTapAction
    }

    companion object {
        private const val EXTRA_KEY = "extra_key"
        private const val EXTRA_TITLE = "extra_title"

        fun newInstance(preference: String, title: CharSequence): ActionOnCoverPreferenceDialog {
            return ActionOnCoverPreferenceDialog().apply {
                arguments = bundleOf(EXTRA_KEY to preference, EXTRA_TITLE to title)
            }
        }
    }
}