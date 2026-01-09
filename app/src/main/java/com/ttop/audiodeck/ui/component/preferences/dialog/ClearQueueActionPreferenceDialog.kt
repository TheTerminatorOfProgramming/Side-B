package com.ttop.audiodeck.ui.component.preferences.dialog

import android.app.Dialog
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.action.QueueClearingBehavior
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.component.compose.DialogListItem
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences


/**
 * @author Christians M. A. (mardous)
 */
class ClearQueueActionPreferenceDialog(fragment: Fragment) : DialogFragment() {

    val frag = fragment

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val title = SpannableString(ContextCompat.getString(requireContext(), R.string.on_clear_queue_title))
        title.setSpan(
            ForegroundColorSpan(primaryColor()),
            0,
            title.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(
                ComposeView(requireContext()).apply {
                    setViewCompositionStrategy(
                        ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
                    )
                    setContent {
                        AudioDeckTheme {
                            var selectedAction by remember {
                                mutableStateOf(Preferences.clearQueueAction)
                            }
                            QueueDialogScreen(
                                selected = selectedAction,
                                onActionClick = { action ->
                                    selectedAction = action
                                    Preferences.clearQueueAction = action
                                }
                            )
                        }
                    }
                }
            )
            .setNegativeButton(R.string.close_action, null)
            .create()
    }

    @Composable
    private fun QueueDialogScreen(
        selected: QueueClearingBehavior,
        onActionClick: (QueueClearingBehavior) -> Unit
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.wrapContentHeight()
        ) {
            val actions = remember { QueueClearingBehavior.entries.toTypedArray() }
            val firstVisibleIndex = actions.indexOfFirst { it.ordinal == selected.ordinal }
                .coerceAtLeast(0)

            val listState = rememberLazyListState(firstVisibleIndex)
            var maxItemHeight by remember { mutableIntStateOf(0) }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(top = 24.dp)
            ) {
                items(actions) { action ->
                    DialogListItem(
                        context = frag.requireActivity(),
                        title = stringResource(action.titleRes),
                        subtitle = stringResource(action.summaryRes),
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
}