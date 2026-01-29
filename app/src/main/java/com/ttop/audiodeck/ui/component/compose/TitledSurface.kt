package com.ttop.audiodeck.ui.component.compose

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SwitchCard(
    onCheckedChange: (Boolean) -> Unit,
    checked: Boolean,
    title: String,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    fontSize: TextUnit,
    textAlign: TextAlign?,
    @DrawableRes iconRes: Int = 0,
    containerColor: Color,
    textColor: Color,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    switchColors: SwitchColors,
    content: @Composable ((PaddingValues) -> Unit)
) {
    TitledCard(
        onTitleClick = { onCheckedChange(!checked) },
        expanded = checked,
        collapsible = enabled,
        title = title,
        style = style,
        fontSize = fontSize,
        textAlign = textAlign,
        containerColor = containerColor,
        textColor = textColor,
        titleEndContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = switchColors
            )
        },
        iconRes = iconRes,
        modifier = modifier,
        content = content
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TitledCard(
    title: String,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    fontSize: TextUnit,
    textAlign: TextAlign?,
    @DrawableRes iconRes: Int = 0,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
    containerColor: Color,
    textColor: Color,
    titleEndContent: @Composable (RowScope.() -> Unit) = {},
    content: @Composable ((PaddingValues) -> Unit)
) {
    var expanded by remember { mutableStateOf(true) }

    TitledCard(
        onTitleClick = { expanded = !expanded },
        expanded = expanded,
        collapsible = collapsible,
        title = title,
        titleEndContent = titleEndContent,
        style = style,
        fontSize = fontSize,
        textAlign = textAlign,
        iconRes = iconRes,
        containerColor = containerColor,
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
    style: TextStyle = MaterialTheme.typography.titleMedium,
    fontSize: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign ? = null,
    @DrawableRes iconRes: Int? = null,
    modifier: Modifier = Modifier,
    containerColor: Color,
    textColor: Color,
    titleEndContent: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .clickable(enabled = collapsible, onClick = onTitleClick)
                .padding(16.dp)
        ) {

            if (iconRes != null && iconRes != 0) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = textColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = title,
                style = style,
                fontSize = fontSize,
                textAlign =textAlign,
                modifier = Modifier.weight(1f),
                color = textColor
            )
            titleEndContent()
        }

        AnimatedVisibility(visible = expanded) {
            content(PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp))
        }
    }
}