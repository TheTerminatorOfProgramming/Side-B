/*
 * Copyright (c) 2026 AudioDeck
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.dialogs.compose.lyricsfontsize

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import org.koin.compose.viewmodel.koinActivityViewModel
import kotlin.math.roundToInt

internal const val MIN_LYRICS_FONT_SIZE = LyricsViewSettings.MIN_FONT_SIZE
internal const val MAX_LYRICS_FONT_SIZE = LyricsViewSettings.MAX_FONT_SIZE
internal const val DEFAULT_PHONE_LYRICS_FONT_SIZE = LyricsViewSettings.DEFAULT_PHONE_FONT_SIZE
internal const val DEFAULT_TABLET_LYRICS_FONT_SIZE = LyricsViewSettings.DEFAULT_TABLET_FONT_SIZE

@Composable
fun LyricsFontSizeBottomSheet(
    initialTab: Int,
    initialSyncedSize: Int,
    initialUnsyncedSize: Int,
    defaultSize: Int,
    onConfirm: (syncedSize: Int, unsyncedSize: Int) -> Unit,
    onCancel: () -> Unit,
    playerViewModel: PlayerViewModel = koinActivityViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
        initialValue = PlayerColorScheme.themeColorScheme(context)
    )

    val primaryColor = Color(context.primaryColor())
    val surfaceColor = Color(context.surfaceColor())

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var syncedSize by remember(initialSyncedSize) {
        mutableFloatStateOf(initialSyncedSize.coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE).toFloat())
    }
    var unsyncedSize by remember(initialUnsyncedSize) {
        mutableFloatStateOf(initialUnsyncedSize.coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE).toFloat())
    }

    val activeSizeFloat = if (selectedTab == LyricsFontSizeFragment.TAB_SYNCED) syncedSize else unsyncedSize
    val activeSizeSp = activeSizeFloat.roundToInt().coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE)

    val setActiveSize: (Float) -> Unit = { newVal ->
        val clamped = newVal.coerceIn(MIN_LYRICS_FONT_SIZE.toFloat(), MAX_LYRICS_FONT_SIZE.toFloat())
        if (selectedTab == LyricsFontSizeFragment.TAB_SYNCED) {
            syncedSize = clamped
        } else {
            unsyncedSize = clamped
        }
    }

    BottomSheetDialogSurface(
        isFromPlayer = false,
        playerColorScheme = playerColorScheme,
        columnGap = 12.dp,
        title = {
            Text(
                text = stringResource(R.string.lyrics_font_size_title),
                color = primaryColor
            )
        },
        titleStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Synced / Unsynced segmented toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    LyricsFontSizeFragment.TAB_SYNCED to R.string.lyrics_font_size_synced_tab,
                    LyricsFontSizeFragment.TAB_UNSYNCED to R.string.lyrics_font_size_unsynced_tab
                )
                tabs.forEach { (tabIndex, labelRes) ->
                    val isSelected = selectedTab == tabIndex
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            selectedTab = tabIndex
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) primaryColor else primaryColor.copy(alpha = 0.12f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) surfaceColor else primaryColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }

            // Live Lyrics Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = primaryColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 148.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_font_size_preview_header),
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor.copy(alpha = 0.65f),
                        fontWeight = FontWeight.SemiBold
                    )

                    if (selectedTab == LyricsFontSizeFragment.TAB_SYNCED) {
                        Text(
                            text = stringResource(R.string.lyrics_font_size_sample_past),
                            fontSize = (activeSizeSp * 0.78f).coerceAtLeast(10f).sp,
                            lineHeight = (activeSizeSp * 0.96f).coerceAtLeast(13f).sp,
                            color = primaryColor.copy(alpha = 0.42f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.lyrics_font_size_sample_active),
                            fontSize = activeSizeSp.sp,
                            lineHeight = (activeSizeSp * 1.18f).sp,
                            color = primaryColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.lyrics_font_size_sample_next),
                            fontSize = (activeSizeSp * 0.78f).coerceAtLeast(10f).sp,
                            lineHeight = (activeSizeSp * 0.96f).coerceAtLeast(13f).sp,
                            color = primaryColor.copy(alpha = 0.42f),
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "${stringResource(R.string.lyrics_font_size_sample_past)}\n" +
                                "${stringResource(R.string.lyrics_font_size_sample_active)}\n" +
                                stringResource(R.string.lyrics_font_size_sample_next),
                            fontSize = activeSizeSp.sp,
                            lineHeight = (activeSizeSp * 1.25f).sp,
                            color = primaryColor,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            // Size readout + Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = primaryColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_font_size_sp_value, activeSizeSp),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        setActiveSize(defaultSize.toFloat())
                    }
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_font_size_reset),
                        color = primaryColor
                    )
                }
            }

            // Stepper + Slider row
            val sliderState = rememberSliderState(
                value = activeSizeFloat,
                steps = MAX_LYRICS_FONT_SIZE - MIN_LYRICS_FONT_SIZE - 1,
                trackRange = MIN_LYRICS_FONT_SIZE.toFloat()..MAX_LYRICS_FONT_SIZE.toFloat()
            )
            if (sliderState.value != activeSizeFloat && !sliderState.isDragging) {
                sliderState.value = activeSizeFloat
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        val target = (activeSizeSp - 1).coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE).toFloat()
                        sliderState.value = target
                        setActiveSize(target)
                    },
                    enabled = activeSizeSp > MIN_LYRICS_FONT_SIZE,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor.copy(alpha = if (activeSizeSp > MIN_LYRICS_FONT_SIZE) 1f else 0.35f)
                    )
                }

                Slider(
                    state = sliderState,
                    onValueChange = { newVal ->
                        val clamped = newVal.coerceIn(
                            MIN_LYRICS_FONT_SIZE.toFloat(),
                            MAX_LYRICS_FONT_SIZE.toFloat()
                        )
                        val rounded = clamped.roundToInt()
                        if (rounded != activeSizeSp) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        }
                        sliderState.value = clamped
                        setActiveSize(clamped)
                    },
                    onValueChangeFinished = {
                        val snapped = activeSizeSp.toFloat()
                        sliderState.value = snapped
                        setActiveSize(snapped)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = primaryColor,
                        activeTrackColor = primaryColor,
                        inactiveTrackColor = primaryColor.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.weight(1f)
                )

                OutlinedIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        val target = (activeSizeSp + 1).coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE).toFloat()
                        sliderState.value = target
                        setActiveSize(target)
                    },
                    enabled = activeSizeSp < MAX_LYRICS_FONT_SIZE,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor.copy(alpha = if (activeSizeSp < MAX_LYRICS_FONT_SIZE) 1f else 0.35f)
                    )
                }
            }

            // Cancel / Apply footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onCancel()
                    },
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onConfirm(
                            syncedSize.roundToInt().coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE),
                            unsyncedSize.roundToInt().coerceIn(MIN_LYRICS_FONT_SIZE, MAX_LYRICS_FONT_SIZE)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.color_picker_apply),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
