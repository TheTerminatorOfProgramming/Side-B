package com.ttop.audiodeck.ui.component.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.CheckBoxColors
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.resources.primaryColor

@Composable
fun DialogListItemWithRadio(
    color: Color,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    subtitle: String? = null,
    contentPadding: PaddingValues? = null
) {
    DialogListItem(
        color = color,
        title = title,
        leadingComposable = {
            RadioButton(
                selected = isSelected,
                onClick = null,
                colors =  RadioButtonColors(
                    selectedColor = color,
                    unselectedColor = color,
                    disabledSelectedColor = color.copy(0.5f),
                    disabledUnselectedColor = color.copy(0.5f),
                )
            )
        },
        subtitle = subtitle,
        contentPadding = contentPadding,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun DialogListItemWithCheckBox(
    textColor: Color = Color(LocalContext.current.primaryColor()),
    title: String,
    onClick: () -> Unit,
    colors: CheckboxColors = CheckboxDefaults.colors(),
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    subtitle: String? = null,
    contentPadding: PaddingValues? = null
) {
    DialogListItem(
        textColor,
        title = title,
        leadingComposable = {
            Checkbox(
                colors = colors,
                checked = isSelected,
                onCheckedChange = null
            )
        },
        subtitle = subtitle,
        contentPadding = contentPadding,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun DialogListItem(
    color: Color,
    title: String,
    leadingComposable: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    contentPadding: PaddingValues? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(contentPadding ?: PaddingValues(horizontal = 24.dp, vertical = 10.dp)),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingComposable.invoke()

        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = color
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = color
                )
            }
        }
    }
}