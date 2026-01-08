package com.ttop.audiodeck.ui.component.compose

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel

@Composable
fun ShapedText(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    textColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
    shape: Shape = RoundedCornerShape(50),
    shapeColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = textColor,
        style = style,
        modifier = modifier
            .clip(shape)
            .background(shapeColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
fun TitleShapedText(playerViewModel: PlayerViewModel, text: String, onClick: (() -> Unit)? = null) {
    ShapedText(
        text = text,
        textColor = Color (playerViewModel.colorScheme.surfaceColor),
        style = MaterialTheme.typography.bodySmall,
        shapeColor = Color (playerViewModel.colorScheme.secondaryTextColor),
        modifier = Modifier.clickable(
            enabled = onClick != null,
            onClick = { onClick?.invoke() }
        )
    )
}

@Composable
fun EqualizerTitleShapedText(context: Context, text: String, onClick: (() -> Unit)? = null) {
    ShapedText(
        text = text,
        textColor = Color (context.surfaceColor()),
        style = MaterialTheme.typography.bodySmall,
        shapeColor = Color (context.primaryColor()),
        modifier = Modifier.clickable(
            enabled = onClick != null,
            onClick = { onClick?.invoke() }
        )
    )
}