package com.ttop.audiodeck.ui.screen.sound

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.audio.AudioSignalPathSnapshot
import com.ttop.audiodeck.core.audio.SignalPathQuality
import com.ttop.audiodeck.core.audio.SignalPathStage
import com.ttop.audiodeck.core.audio.SignalStageKind
import com.ttop.audiodeck.core.model.player.PlayerColorScheme

@Composable
fun AudioSignalPathDialog(
    snapshot: AudioSignalPathSnapshot,
    playerColorScheme: PlayerColorScheme,
    onDismiss: () -> Unit
) {
    val qualityLabel = when (snapshot.quality) {
        SignalPathQuality.BitPerfect -> stringResource(R.string.signal_path_quality_bit_perfect)
        SignalPathQuality.Lossless -> stringResource(R.string.signal_path_quality_lossless)
        SignalPathQuality.Enhanced -> stringResource(R.string.signal_path_quality_enhanced)
        SignalPathQuality.Standard -> stringResource(R.string.signal_path_quality_standard)
    }
    val qualityColor = when (snapshot.quality) {
        SignalPathQuality.BitPerfect -> Color(0xFF4CAF50)
        SignalPathQuality.Lossless -> Color(0xFF42A5F5)
        SignalPathQuality.Enhanced -> Color(0xFFFFB300)
        SignalPathQuality.Standard -> playerColorScheme.primary
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = playerColorScheme.surface,
        titleContentColor = playerColorScheme.primary,
        textContentColor = playerColorScheme.primary,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_hub_24dp),
                contentDescription = null,
                tint = qualityColor,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.signal_path_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = qualityColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, qualityColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = qualityLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = qualityColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                snapshot.stages.forEachIndexed { index, stage ->
                    SignalPathStageRow(
                        stage = stage,
                        isLast = index == snapshot.stages.lastIndex,
                        accentColor = qualityColor,
                        primaryColor = playerColorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(android.R.string.ok),
                    color = playerColorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun SignalPathStageRow(
    stage: SignalPathStage,
    isLast: Boolean,
    accentColor: Color,
    primaryColor: Color
) {
    val iconRes = when (stage.kind) {
        SignalStageKind.Source -> R.drawable.ic_audio_file_24dp
        SignalStageKind.ReplayGain -> R.drawable.ic_graphic_eq_24dp
        SignalStageKind.Dsp -> R.drawable.ic_tune_24dp
        SignalStageKind.Equalizer -> R.drawable.ic_equalizer_24dp
        SignalStageKind.Output -> R.drawable.ic_headphones_24dp
    }
    val dotColor = when {
        stage.isBypassed -> primaryColor.copy(alpha = 0.35f)
        stage.isActive -> accentColor
        else -> primaryColor.copy(alpha = 0.5f)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(30.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .background(dotColor.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = dotColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(34.dp)
                        .background(primaryColor.copy(alpha = 0.22f))
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 4.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                stage.badge?.let { badge ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = dotColor.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (stage.isActive) dotColor else primaryColor.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = stage.primaryDetail,
                style = MaterialTheme.typography.bodySmall,
                color = primaryColor.copy(alpha = if (stage.isBypassed) 0.55f else 0.88f)
            )

            stage.secondaryDetail?.let { secondary ->
                Text(
                    text = secondary,
                    style = MaterialTheme.typography.labelSmall,
                    color = primaryColor.copy(alpha = 0.65f)
                )
            }
        }
    }
}
