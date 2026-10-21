package com.ttop.audiodeck.ui.component.preferences.dialog

import android.app.Dialog
import android.os.Bundle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.preference.ListPreference
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithRadio
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

class SingleSelectionDialog : BottomSheetDialogFragment() {

    private val preferenceKey: String by lazy {
        requireArguments().getString(ARG_KEY, "")
    }

    private val listPreference: ListPreference?
        get() = (targetFragment as? PreferenceFragmentCompat)?.findPreference(preferenceKey)
            ?: (parentFragment as? PreferenceFragmentCompat)?.findPreference(preferenceKey)
            ?: (activity as? PreferenceFragmentCompat)?.findPreference(preferenceKey)

    private var entries: Array<CharSequence>? = null
    private var entryValues: Array<CharSequence>? = null
    private var clickedDialogEntryIndex: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preference = listPreference
        if (preference != null) {
            entries = preference.entries
            entryValues = preference.entryValues
            clickedDialogEntryIndex = preference.findIndexOfValue(preference.value)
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
                            title = listPreference?.title?.toString().orEmpty(),
                            titles = entries?.map { it.toString() }.orEmpty(),
                            selectedIndex = clickedDialogEntryIndex,
                            onSelection = { index ->
                                clickedDialogEntryIndex = index
                                if (index >= 0 && entryValues != null) {
                                    val value = entryValues!![index].toString()
                                    listPreference?.let { pref ->
                                        if (pref.callChangeListener(value)) {
                                            pref.value = value
                                        }
                                    }
                                }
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
        title: String,
        titles: List<String>,
        selectedIndex: Int,
        onSelection: (Int) -> Unit
    ) {
        val context = LocalContext.current
        val primaryColor = Color(context.primaryColor())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (title.isNotEmpty()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }

            LazyColumn(
                state = rememberLazyListState(selectedIndex.coerceAtLeast(0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(titles) { index, action ->
                    DialogListItemWithRadio(
                        primaryColor,
                        title = action,
                        isSelected = selectedIndex == index,
                        onClick = {
                            onSelection(index)
                        }
                    )
                }
            }
        }
    }

    companion object {
        private const val ARG_KEY = "arg_key"

        fun newInstance(key: String?): SingleSelectionDialog {
            return SingleSelectionDialog().withArgs {
                putString(ARG_KEY, key)
            }
        }
    }
}
