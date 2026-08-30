package com.ttop.audiodeck.ui.component.compose

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialSwitch(
    title: String,
    isChecked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
    switchColors: SwitchColors,
    playerColorScheme: PlayerColorScheme
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hapticFeedback = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(playerColorScheme.surface)
            .toggleable(
                value = isChecked,
                enabled = enabled,
                onValueChange = { onClick() },
                interactionSource = interactionSource,
                indication = LocalIndication.current,
            )
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 8.dp, end = 16.dp)
                    .size(24.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = if (icon == null) 12.dp else 0.dp, end = 12.dp)
        ) {
            Text(
                text = title,
                maxLines = 2,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                color = playerColorScheme.primary,
            )
            subtitle?.let {
                Text(
                    text = it,
                    maxLines = 2,
                    style = MaterialTheme.typography.bodySmall,
                    color = playerColorScheme.primary.copy(0.6f)
                )
            }
        }
        Switch(
            checked = isChecked,
            interactionSource = interactionSource,
            onCheckedChange = { newValue ->
                if (newValue) {
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.ToggleOn
                    )
                } else {
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.ToggleOff
                    )
                }
            },
            modifier = Modifier.padding(start = 12.dp, end = 6.dp),
            colors =  switchColors,
            thumbContent = {
                if (isChecked) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                } else {
                    if (!enabled) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                }
            }
        )
    }
}