package com.ttop.audiodeck.ui.component.preferences

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.setFragmentResult
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

class ColorPickerBottomSheet : BottomSheetDialogFragment() {

    private val preferenceKey: String by lazy {
        requireArguments().getString(ARG_KEY, "")
    }
    private val initialColor: Int by lazy {
        requireArguments().getInt(ARG_COLOR, Color.RED)
    }
    private val preferenceTitle: String by lazy {
        requireArguments().getString(ARG_TITLE, "")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    ShuffleBottomSheetDialogSurface {
                        ColorPickerContent(
                            title = preferenceTitle.ifEmpty { "Choose Color" },
                            initialColor = initialColor,
                            onConfirm = { color ->
                                setFragmentResult(
                                    "color_picker_result_$preferenceKey",
                                    Bundle().apply { putInt(RESULT_COLOR, color) }
                                )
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
    }

    companion object {
        const val ARG_KEY = "arg_key"
        const val ARG_COLOR = "arg_color"
        const val ARG_TITLE = "arg_title"
        const val RESULT_COLOR = "result_color"

        fun newInstance(key: String, color: Int, title: String = ""): ColorPickerBottomSheet {
            return ColorPickerBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_KEY, key)
                    putInt(ARG_COLOR, color)
                    putString(ARG_TITLE, title)
                }
            }
        }
    }
}

@Composable
fun ColorPickerContent(
    title: String,
    initialColor: Int,
    onConfirm: (Int) -> Unit,
    onCancel: () -> Unit
) {
    var selectedColor by remember { mutableIntStateOf(initialColor) }
    val context = LocalContext.current
    val columns = if (context.isTablet()) 5 else 4

    val colorPairs = remember { ColorPalette.sortedColorPairs }

    val selectedIndex = remember(initialColor, colorPairs) {
        colorPairs.indexOfFirst { (0xFFFFFF and it.first) == (0xFFFFFF and initialColor) }.coerceAtLeast(0)
    }
    val gridState = rememberLazyGridState()
    LaunchedEffect(Unit) {
        if (selectedIndex >= 0) {
            gridState.scrollToItem(selectedIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Title
        Text(
            text = title,
            color = ComposeColor(context.primaryColor()),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Preset Colors Grid (Round circles)
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(colorPairs.size) { index ->
                val color = colorPairs[index].first
                val isSelected = (0xFFFFFF and color) == (0xFFFFFF and selectedColor)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(ComposeColor(color))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) ComposeColor.White else ComposeColor.Gray,
                            shape = CircleShape
                        )
                        .clickable {
                            selectedColor = color
                            onConfirm(color)
                        }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onCancel,
                colors = ButtonColors(
                    containerColor = ComposeColor(context.primaryColor()),
                    contentColor = ComposeColor(context.surfaceColor()),
                    disabledContainerColor = ComposeColor(context.primaryColor()).copy(0.5f),
                    disabledContentColor = ComposeColor(context.surfaceColor()).copy(0.5f),
                )
            ) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = ComposeColor(context.surfaceColor()),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
