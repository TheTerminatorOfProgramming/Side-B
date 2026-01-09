package com.ttop.audiodeck.ui.component.compose

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel

@Composable
fun BottomSheetDialogSurface(
    playerViewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)
) {
    Surface(
        modifier = modifier,
        color = Color(playerViewModel.colorScheme.surfaceColor),
        border = BorderStroke(4.dp, Color (playerViewModel.colorScheme.secondaryTextColor)),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        content = content
    )
}

@Composable
fun ShuffleBottomSheetDialogSurface(
    context: Context,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)
) {
    Surface(
        modifier = modifier,
        color = Color(context.surfaceColor()),
        border = BorderStroke(4.dp, Color (context.primaryColor())),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        content = content
    )
}

@Composable
fun SleepTimerBottomSheetDialogSurface(
    playerViewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)
) {
    Surface(
        modifier = modifier,
        color = Color(playerViewModel.colorScheme.surfaceColor),
        border = BorderStroke(4.dp, Color (playerViewModel.colorScheme.primaryTextColor)),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        content = content
    )
}