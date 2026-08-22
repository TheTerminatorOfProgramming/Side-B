package com.ttop.audiodeck.ui.component.compose

import android.content.Context
import android.view.RoundedCorner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.Preferences

@Composable
fun BottomSheetDialogSurface(
    playerColorScheme: PlayerColorScheme,
    isFromPlayer: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)
) {
    val context = LocalContext.current

    Surface(
        modifier = modifier,
        color = if (isFromPlayer) playerColorScheme.surface else Color(context.surfaceColor()),
        border = BorderStroke(4.dp, if (isFromPlayer) playerColorScheme.primary else Color(context.primaryColor())),
        shape = RoundedCornerShape(bottomStart = Preferences.bottomSheetCornerRadius.dp, bottomEnd = Preferences.bottomSheetCornerRadius.dp),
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
        border = BorderStroke(4.dp, Color(context.primaryColor())),
        shape = RoundedCornerShape(bottomStart = Preferences.bottomSheetCornerRadius.dp, bottomEnd = Preferences.bottomSheetCornerRadius.dp),
        content = content
    )
}