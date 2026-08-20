package com.ttop.audiodeck.ui.component.compose

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import kotlin.let

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SmallHeader(
    playerViewModel: PlayerViewModel,
    title: String,
    subtitle: String? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    imageModel: Any? = null,
    imagePlaceholderIconRes: Int = R.drawable.ic_music_note_24dp,
    showIndeterminateIndicator: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        imageModel?.let {
            MediaImage(
                model = imageModel,
                placeholderIcon = imagePlaceholderIconRes,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .size(72.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color(playerViewModel.colorScheme.primaryColor),
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(playerViewModel.colorScheme.primaryColor).copy(alpha = 0.8f),
                )
            }
        }

        trailingContent?.invoke()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QueueSmallHeader(
    playerViewModel: PlayerViewModel,
    fromPlayer: Boolean,
    context: Context,
    title: String,
    subtitle: String? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    imageModel: Any? = null,
    imagePlaceholderIconRes: Int = R.drawable.ic_music_note_24dp,
    showIndeterminateIndicator: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        imageModel?.let {
            MediaImage(
                model = imageModel,
                placeholderIcon = imagePlaceholderIconRes,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .size(72.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (fromPlayer) playerViewModel.colorScheme.primary else Color(context.primaryColor()),
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (fromPlayer) playerViewModel.colorScheme.primary.copy(0.8f) else Color(context.primaryColor()).copy(0.8f),
                )
            }
        }

        trailingContent?.invoke()
    }
}