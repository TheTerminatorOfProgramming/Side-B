@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.dialogs.compose.radiustest

import android.annotation.SuppressLint
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import org.koin.compose.viewmodel.koinActivityViewModel
import kotlin.math.roundToInt

internal const val MIN_CORNER_RADIUS = 0
internal const val MAX_CORNER_RADIUS = 30

@Composable
fun RadiusTestBottomSheet(
    initialRadius: Int,
    onConfirm: (Int) -> Unit,
    onCancel: () -> Unit,
    playerViewModel: PlayerViewModel = koinActivityViewModel()
) {
    val context = LocalContext.current
    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(context)
    )

    val primaryColor = Color(context.primaryColor())
    val surfaceColor = Color(context.surfaceColor())

    val clampedInitial = initialRadius.coerceIn(MIN_CORNER_RADIUS, MAX_CORNER_RADIUS)
    var radiusValue by remember(clampedInitial) { mutableFloatStateOf(clampedInitial.toFloat()) }
    val displayRadius = radiusValue.roundToInt().coerceIn(MIN_CORNER_RADIUS, MAX_CORNER_RADIUS)
    val animatedBottomCorner by animateDpAsState(
        targetValue = displayRadius.dp,
        animationSpec = tween(durationMillis = 75),
        label = "bottom_sheet_corner_radius"
    )

    BottomSheetDialogSurface(
        isFromPlayer = false,
        playerColorScheme = playerColorScheme,
        columnGap = 8.dp,
        bottomCornerRadiusOverride = animatedBottomCorner,
        title = {
            Text(
                text = stringResource(R.string.dialog_bottom_radius_title),
                color = primaryColor
            )
        },
        titleStyle = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold
        )
    ) {
        RadiusEditorContent(
            radiusValue = radiusValue,
            displayRadius = displayRadius,
            primaryColor = primaryColor,
            surfaceColor = surfaceColor,
            onRadiusChanged = { radiusValue = it },
            onConfirm = { onConfirm(displayRadius) },
            onCancel = onCancel
        )
    }
}

@Composable
private fun RadiusEditorContent(
    radiusValue: Float,
    displayRadius: Int,
    primaryColor: Color,
    surfaceColor: Color,
    onRadiusChanged: (Float) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val sliderState = rememberSliderState(
        value = radiusValue,
        steps = MAX_CORNER_RADIUS - MIN_CORNER_RADIUS - 1,
        trackRange = MIN_CORNER_RADIUS.toFloat()..MAX_CORNER_RADIUS.toFloat()
    )
    if (sliderState.value != radiusValue && !sliderState.isDragging) {
        sliderState.value = radiusValue
    }

    fun stepTo(target: Int) {
        val clamped = target.coerceIn(MIN_CORNER_RADIUS, MAX_CORNER_RADIUS)
        if (clamped != displayRadius) {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            sliderState.value = clamped.toFloat()
            onRadiusChanged(clamped.toFloat())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.dialog_bottom_radius_summary),
            style = MaterialTheme.typography.bodyMedium,
            color = primaryColor.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )

        // Live value readout with 1 dp fine-tuning controls and quick reset
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = primaryColor.copy(alpha = 0.08f),
            border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedIconButton(
                    onClick = { stepTo(displayRadius - 1) },
                    enabled = displayRadius > MIN_CORNER_RADIUS,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.5.dp,
                        primaryColor.copy(alpha = if (displayRadius > MIN_CORNER_RADIUS) 0.7f else 0.25f)
                    ),
                    modifier = Modifier.size(38.dp)
                ) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor.copy(alpha = if (displayRadius > MIN_CORNER_RADIUS) 1f else 0.35f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_rounded_corner_24dp),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "$displayRadius dp",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }

                OutlinedIconButton(
                    onClick = { stepTo(displayRadius + 1) },
                    enabled = displayRadius < MAX_CORNER_RADIUS,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.5.dp,
                        primaryColor.copy(alpha = if (displayRadius < MAX_CORNER_RADIUS) 0.7f else 0.25f)
                    ),
                    modifier = Modifier.size(38.dp)
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor.copy(alpha = if (displayRadius < MAX_CORNER_RADIUS) 1f else 0.35f)
                    )
                }
            }
        }

        // Real-time slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Slider(
                state = sliderState,
                onValueChange = { newVal ->
                    val clamped = newVal.coerceIn(
                        MIN_CORNER_RADIUS.toFloat(),
                        MAX_CORNER_RADIUS.toFloat()
                    )
                    val rounded = clamped.roundToInt()
                    if (rounded != displayRadius) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    }
                    sliderState.value = clamped
                    onRadiusChanged(clamped)
                },
                onValueChangeFinished = {
                    val snapped = displayRadius.toFloat()
                    sliderState.value = snapped
                    onRadiusChanged(snapped)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = primaryColor,
                    activeTrackColor = primaryColor,
                    inactiveTrackColor = primaryColor.copy(alpha = 0.25f),
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$MIN_CORNER_RADIUS dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = primaryColor.copy(alpha = 0.65f)
                )
                TextButton(
                    onClick = { stepTo(MIN_CORNER_RADIUS) },
                    enabled = displayRadius != MIN_CORNER_RADIUS
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_restart_alt_24dp),
                        contentDescription = null,
                        tint = primaryColor.copy(alpha = if (displayRadius != MIN_CORNER_RADIUS) 0.9f else 0.35f),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.reset_action),
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor.copy(alpha = if (displayRadius != MIN_CORNER_RADIUS) 0.9f else 0.35f)
                    )
                }
                Text(
                    text = "$MAX_CORNER_RADIUS dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = primaryColor.copy(alpha = 0.65f)
                )
            }
        }

        // Action footer matching ColorPickerBottomSheet
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onCancel()
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(2.dp, primaryColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor)
            ) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = primaryColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onConfirm()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                )
            ) {
                Text(
                    text = stringResource(R.string.color_picker_apply),
                    color = surfaceColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RadiusEditorPreview() {
    MaterialTheme {
        val primary = MaterialTheme.colorScheme.primary
        val surface = MaterialTheme.colorScheme.surface
        Surface(
            color = surface,
            border = BorderStroke(4.dp, primary),
            shape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            )
        ) {
            RadiusEditorContent(
                radiusValue = 18f,
                displayRadius = 18,
                primaryColor = primary,
                surfaceColor = surface,
                onRadiusChanged = {},
                onConfirm = {},
                onCancel = {}
            )
        }
    }
}
