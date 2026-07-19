package com.ttop.audiodeck.ui.component.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SwitchCard(
    onCheckedChange: (Boolean) -> Unit,
    checked: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    style: TextStyle? = null,
    color: Color? = null,
    fontSize: TextUnit,
    textAlign: TextAlign?,
    textColor: Color,
    switchColors: SwitchColors,
    enabled: Boolean = true,
    content: @Composable (PaddingValues) -> Unit
) {
    TitledCard(
        onTitleClick = { onCheckedChange(!checked) },
        expanded = checked,
        collapsible = enabled,
        title = title,
        style = style,
        fontSize = fontSize,
        textAlign = textAlign,
        textColor = textColor,
        titleEndContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = switchColors
            )
        },
        icon = icon,
        color = color,
        modifier = modifier,
        content = content
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TitledCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    style: TextStyle? = null,
    color: Color? = null,
    collapsible: Boolean = false,
    fontSize: TextUnit,
    textAlign: TextAlign?,
    textColor: Color,
    titleEndContent: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    TitledCard(
        onTitleClick = { expanded = !expanded },
        expanded = expanded,
        collapsible = collapsible,
        title = title,
        titleEndContent = titleEndContent,
        style = style,
        icon = icon,
        color = color,
        fontSize = fontSize,
        textAlign = textAlign,
        textColor = textColor,
        modifier = modifier,
        content = content
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TitledCard(
    onTitleClick: () -> Unit,
    expanded: Boolean,
    collapsible: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    style: TextStyle? = null,
    color: Color? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign ? = null,
    textColor: Color,
    titleEndContent: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = color ?: MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = collapsible, onClick = onTitleClick)
                .padding(16.dp)
        ) {
            if (icon != null) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(Modifier.width(8.dp))
            }

            Text(
                text = title,
                style = style ?: MaterialTheme.typography.titleMedium,
                fontSize = fontSize,
                textAlign = textAlign,
                modifier = Modifier.weight(1f),
                color = textColor
            )

            Spacer(Modifier.width(16.dp))

            titleEndContent()
        }

        AnimatedVisibility(visible = expanded) {
            content(PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp))
        }
    }
}