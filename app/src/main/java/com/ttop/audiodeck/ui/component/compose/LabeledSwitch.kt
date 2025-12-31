package com.ttop.audiodeck.ui.component.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R

@Composable
fun LabeledSwitch(
    checked: Boolean,
    text: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    textStyle: TextStyle = LocalTextStyle.current,
    trackColor: Color,
    thumbColor: Color,
    disabledTrackColor: Color,
    disabledThumbColor: Color,
    icon: @Composable (() -> Unit)? = null,
    onStateChange: (Boolean) -> Unit
) {
    Row(
        modifier = modifier
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = {
                    onStateChange(!checked)
                }
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                color = trackColor,
                maxLines = maxLines,
                style = textStyle
            )
            icon?.invoke()
        }

        Switch(
            checked = checked,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedIconColor = trackColor,
                checkedThumbColor =thumbColor,
                checkedTrackColor = trackColor,
                uncheckedIconColor = trackColor,
                uncheckedThumbColor = thumbColor,
                uncheckedTrackColor = trackColor,
                disabledCheckedIconColor = trackColor,
                disabledCheckedThumbColor = disabledThumbColor,
                disabledCheckedTrackColor = disabledTrackColor,
                disabledUncheckedIconColor = trackColor,
                disabledUncheckedThumbColor = disabledThumbColor,
                disabledUncheckedTrackColor = disabledTrackColor,
                checkedBorderColor = Color.Transparent,
                uncheckedBorderColor = Color.Transparent,
                disabledCheckedBorderColor = Color.Transparent,
                disabledUncheckedBorderColor = Color.Transparent
            ),
            onCheckedChange = {
                onStateChange(it)
            },
            thumbContent = {
                if (checked) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                } else null
            }
        )
    }
}