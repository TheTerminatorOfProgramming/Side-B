package com.ttop.audiodeck.ui.screen.widgets

import android.R
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.ttop.audiodeck.core.appwidgets.AudioDeckWidget
import com.ttop.audiodeck.core.appwidgets.WidgetUpdater
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfig
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfigStore
import com.ttop.audiodeck.core.appwidgets.config.WidgetSetting
import com.ttop.audiodeck.core.appwidgets.config.WidgetValue
import com.ttop.audiodeck.core.appwidgets.widgetsByReceiver
import com.ttop.audiodeck.ui.component.base.AbsThemeActivity
import com.ttop.audiodeck.ui.component.compose.CollapsibleAppBarScaffold
import com.ttop.audiodeck.ui.component.compose.DialogListItemWithRadio
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.collections.get
import kotlin.getValue

class WidgetSettingsActivity : AbsThemeActivity() {

    private val playerViewModel: PlayerViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)
        val widget = widgetsByReceiver[info?.provider?.className]
        if (widget == null) {
            finish()
            return
        }

        // Settings apply as they are changed
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))

        val stored = WidgetConfigStore.read(this, appWidgetId, widget.settings)

        setContent {
            AudioDeckTheme {
                CollapsibleAppBarScaffold(
                    title = info.loadLabel(packageManager),
                    colors =  TopAppBarColors(
                        containerColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                        scrolledContainerColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                        navigationIconContentColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                        titleContentColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                        actionIconContentColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                        subtitleContentColor = if (isSystemInDarkTheme()) Color.White else Color.Black
                    ),
                    onBackClick = { finish() }
                ) { padding ->
                    WidgetSettingsList(
                        settings = widget.settings,
                        stored = stored,
                        onChanged = { config -> apply(widget, appWidgetId, config) },
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
    }

    private fun apply(widget: AudioDeckWidget, appWidgetId: Int, config: WidgetConfig) {
        WidgetConfigStore.write(this, appWidgetId, widget.settings, config)
        lifecycleScope.launch {
            // What a widget collects depends on these settings, so the state is rebuilt first
            WidgetUpdater.refresh(this@WidgetSettingsActivity)
            val glanceId = GlanceAppWidgetManager(this@WidgetSettingsActivity).getGlanceIdBy(appWidgetId)
            WidgetUpdater.render(this@WidgetSettingsActivity, widget, glanceId)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WidgetSettingsList(
    settings: List<WidgetSetting>,
    stored: WidgetConfig,
    onChanged: (WidgetConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var config by remember { mutableStateOf(stored) }
    var choosing by remember { mutableStateOf<WidgetSetting.Choice?>(null) }

    fun change(next: WidgetConfig) {
        if (next == config) return
        config = next
        onChanged(next)
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        settings.forEachIndexed { index, setting ->
            val shapes = ListItemDefaults.segmentedShapes(index, settings.size).copy(
                shape = ListItemDefaults.segmentedShapes(index, settings.size).shape,
                selectedShape = ListItemDefaults.segmentedShapes(index, settings.size).shape,
                pressedShape = ListItemDefaults.segmentedShapes(index, settings.size).shape,
                focusedShape= ListItemDefaults.segmentedShapes(index, settings.size).shape,
                hoveredShape = ListItemDefaults.segmentedShapes(index, settings.size).shape,
                draggedShape = ListItemDefaults.segmentedShapes(index, settings.size).shape
            )
            when (setting) {
                is WidgetSetting.Switch -> {
                    val checked = setting.read(config)
                    SegmentedListItem(
                        checked = checked,
                        onCheckedChange = { change(setting.write(config, it)) },
                        shapes = shapes,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                            contentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            leadingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            trailingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            overlineContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            supportingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            disabledContainerColor = if (isSystemInDarkTheme()) Color.White else Color.Black.copy(0.5f),
                            disabledContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            disabledLeadingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            disabledTrailingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            disabledOverlineContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            disabledSupportingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            selectedContainerColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                            selectedContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            selectedLeadingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            selectedTrailingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            selectedOverlineContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            selectedSupportingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedContainerColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                            draggedContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedLeadingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedTrailingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedOverlineContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedSupportingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        leadingContent = { SettingIcon(setting.icon) },
                        trailingContent = { Switch(
                            checked = checked,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedIconColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                                checkedThumbColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                                checkedTrackColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                                uncheckedIconColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                                uncheckedThumbColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                                uncheckedTrackColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                                disabledCheckedIconColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                                disabledCheckedThumbColor = if (isSystemInDarkTheme()) Color.White else Color.Black.copy(0.5f),
                                disabledCheckedTrackColor = if (isSystemInDarkTheme()) Color.White else Color.Black.copy(0.5f),
                                disabledUncheckedIconColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                                disabledUncheckedThumbColor = if (isSystemInDarkTheme()) Color.White else Color.Black.copy(0.5f),
                                disabledUncheckedTrackColor = if (isSystemInDarkTheme()) Color.White else Color.Black.copy(0.5f),
                                checkedBorderColor = Color.Transparent,
                                uncheckedBorderColor = Color.Transparent,
                                disabledCheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            )) },
                        supportingContent = { Text(stringResource(setting.summary)) }
                    ) {
                        Text(stringResource(setting.title))
                    }
                }

                is WidgetSetting.Choice -> {
                    val available = setting.isAvailable(config)
                    SegmentedListItem(
                        onClick = { choosing = setting },
                        shapes = shapes,
                        enabled = available,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                            contentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            leadingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            trailingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            overlineContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            supportingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            disabledContainerColor = if (isSystemInDarkTheme()) Color.White else Color.Black.copy(0.5f),
                            disabledContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            disabledLeadingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            disabledTrailingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            disabledOverlineContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            disabledSupportingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White.copy(0.5f),
                            selectedContainerColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                            selectedContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            selectedLeadingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            selectedTrailingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            selectedOverlineContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            selectedSupportingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedContainerColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
                            draggedContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedLeadingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedTrailingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedOverlineContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                            draggedSupportingContentColor = if (isSystemInDarkTheme()) Color.Black else Color.White,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        leadingContent = { SettingIcon(setting.icon) },
                        supportingContent = { Text(stringResource(setting.read(config).label)) }
                    ) {
                        Text(stringResource(setting.title))
                    }
                }
            }
        }
    }

    choosing?.let { setting ->
        ChoiceDialog(
            setting = setting,
            selected = setting.read(config),
            onSelected = { value ->
                change(setting.write(config, value))
                choosing = null
            },
            onDismiss = { choosing = null }
        )
    }
}

@Composable
private fun ChoiceDialog(
    setting: WidgetSetting.Choice,
    selected: WidgetValue,
    onSelected: (WidgetValue) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { SettingIcon(setting.icon) },
        title = { Text(stringResource(setting.title)) },
        text = {
            Column {
                for (value in setting.values) {
                    DialogListItemWithRadio(
                        title = stringResource(value.label),
                        isSelected = value == selected,
                        color = if (isSystemInDarkTheme()) Color.White else Color.Black,
                        onClick = { onSelected(value) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = if (isSystemInDarkTheme()) Color.White else Color.Black)
            }
        }
    )
}

@Composable
private fun SettingIcon(icon: Int) {
    Icon(painter = painterResource(icon), contentDescription = null)
}
