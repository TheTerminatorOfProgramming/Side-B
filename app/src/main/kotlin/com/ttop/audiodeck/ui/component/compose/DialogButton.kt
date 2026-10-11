package com.ttop.audiodeck.ui.component.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.core.model.player.PlayerColorScheme

@Composable
fun DialogCheckBox(
    text: String,
    isChecked: Boolean,
    playerColorScheme: PlayerColorScheme,
    onValueChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = isChecked,
                onValueChange = onValueChange
            )
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isChecked,
            colors = CheckboxColors(
                checkedCheckmarkColor = playerColorScheme.surface,
                uncheckedCheckmarkColor = Color.Transparent,
                disabledCheckmarkColor = playerColorScheme.surface.copy(0.5f),
                checkedBoxColor = playerColorScheme.primary,
                uncheckedBoxColor = Color.Transparent,
                disabledCheckedBoxColor = playerColorScheme.surface.copy(0.5f),
                disabledUncheckedBoxColor = Color.Transparent,
                disabledIndeterminateBoxColor = playerColorScheme.primary,
                checkedBorderColor = playerColorScheme.primary,
                uncheckedBorderColor = playerColorScheme.primary,
                disabledBorderColor = playerColorScheme.primary,
                disabledUncheckedBorderColor = playerColorScheme.primary,
                disabledIndeterminateBorderColor = playerColorScheme.primary,
            ),
            onCheckedChange = null
        )

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}