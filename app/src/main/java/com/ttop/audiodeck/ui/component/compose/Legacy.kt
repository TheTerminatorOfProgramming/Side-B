package com.ttop.audiodeck.ui.component.compose

import android.content.Context
import android.view.RoundedCorner
import androidx.compose.foundation.BorderStroke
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
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel

@Composable
fun BottomSheetDialogSurface(
    playerViewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)
) {
    val context = LocalContext.current
    val view = LocalView.current
    var isScreenRounded by remember { mutableStateOf(false) }

    LaunchedEffect(view) {
        val insets = view.rootWindowInsets
        if (insets != null) {
            val bottomLeft = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)
            val bottomRight = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)
            // If radius > 0, screen is rounded
            isScreenRounded = (bottomLeft?.radius ?: 0) > 0 || (bottomRight?.radius ?: 0) > 0
        }
    }

    val bottomSheetShape = if (isScreenRounded && !context.isTablet()) {
        // Match screen curve
        RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    } else {
        // Square screen
        RoundedCornerShape(0.dp)
    }

    Surface(
        modifier = modifier,
        color = playerViewModel.colorScheme.surface,
        border = BorderStroke(4.dp, playerViewModel.colorScheme.primary),
        shape = bottomSheetShape,
        content = content
    )
}

@Composable
fun ShuffleBottomSheetDialogSurface(
    context: Context,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)
) {
    val view = LocalView.current
    var isScreenRounded by remember { mutableStateOf(false) }

    LaunchedEffect(view) {
        val insets = view.rootWindowInsets
        if (insets != null) {
            val bottomLeft = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)
            val bottomRight = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)
            // If radius > 0, screen is rounded
            isScreenRounded = (bottomLeft?.radius ?: 0) > 0 || (bottomRight?.radius ?: 0) > 0
        }
    }

    val bottomSheetShape = if (isScreenRounded && !context.isTablet()) {
        // Match screen curve
        RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    } else {
        // Square screen
        RoundedCornerShape(0.dp)
    }

    Surface(
        modifier = modifier,
        color = Color(context.surfaceColor()),
        border = BorderStroke(4.dp, Color(context.primaryColor())),
        shape = bottomSheetShape,
        content = content
    )
}

@Composable
fun QueueDialogSurface(
    playerViewModel: PlayerViewModel,
    fromPlayer: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)
) {
    val context = LocalContext.current
    val view = LocalView.current
    var isScreenRounded by remember { mutableStateOf(false) }

    LaunchedEffect(view) {
        val insets = view.rootWindowInsets
        if (insets != null) {
            val bottomLeft = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)
            val bottomRight = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)
            // If radius > 0, screen is rounded
            isScreenRounded = (bottomLeft?.radius ?: 0) > 0 || (bottomRight?.radius ?: 0) > 0
        }
    }

    val bottomSheetShape = if (isScreenRounded && !context.isTablet()) {
        // Match screen curve
        RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    } else {
        // Square screen
        RoundedCornerShape(0.dp)
    }

    Surface(
        modifier = modifier,
        color =  if (fromPlayer) playerViewModel.colorScheme.surface else Color(context.surfaceColor()),
        border = BorderStroke(4.dp, if (fromPlayer) playerViewModel.colorScheme.primary else Color(context.primaryColor())),
        shape = bottomSheetShape,
        content = content
    )
}