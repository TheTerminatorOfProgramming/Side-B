package com.ttop.audiodeck.ui.component.preferences.dialog

import android.R as AndroidR
import android.app.Dialog
import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences

class MultiSelectionDialog : BottomSheetDialogFragment() {

    private val preferenceKey: String by lazy {
        requireArguments().getString(ARG_KEY, "")
    }

    private val multiSelectListPreference: MultiSelectListPreference?
        get() = (targetFragment as? PreferenceFragmentCompat)?.findPreference(preferenceKey)
            ?: (parentFragment as? PreferenceFragmentCompat)?.findPreference(preferenceKey)
            ?: (activity as? PreferenceFragmentCompat)?.findPreference(preferenceKey)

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
                                selectedValues = newSelection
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
        selectedValues: MutableSet<String>,
        onSelectionChanged: (MutableSet<String>) -> Unit,
        onConfirm: () -> Unit,
        onCancel: () -> Unit
    ) {
        var selection by remember { mutableStateOf(selectedValues) }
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val checked = !isChecked
                                val newSet = selection.toMutableSet()
                                if (checked) newSet.add(value) else newSet.remove(value)
                                selection = newSet
                                onSelectionChanged(newSet)
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = primaryColor
                        )
                        Checkbox(
                            checked = isChecked,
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
                                val newSet = selection.toMutableSet()
                                if (checked) newSet.add(value) else newSet.remove(value)
                                selection = newSet
                                onSelectionChanged(newSet)
                            }
                        )
                    }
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
