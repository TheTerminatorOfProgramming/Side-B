package com.ttop.audiodeck.core.appwidgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfig
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfigStore
import com.ttop.audiodeck.core.appwidgets.config.WidgetSetting
import com.ttop.audiodeck.core.appwidgets.state.PlaybackState
import com.ttop.audiodeck.core.appwidgets.state.PlaybackStateDefinition

abstract class SideBWidget : GlanceAppWidget() {

    abstract val settings: List<WidgetSetting>

    open val requiredData: Set<WidgetData> = emptySet()

    final override val stateDefinition = PlaybackStateDefinition

    final override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        // Glance keeps the process alive for this
        WidgetUpdater.ensureData(
            context,
            WidgetConfigStore.read(context, appWidgetId, settings).dataNeeds(settings) + requiredData
        )
        provideContent {
            // Glance retains this composition. read settings from inside it.
            val playbackState = currentState<PlaybackState>()
            val config = WidgetConfigStore.read(context, appWidgetId, settings)
            GlanceTheme {
                Content(
                    playbackState = playbackState,
                    colors = playbackState.widgetColors(config.dynamicColors),
                    config = config
                )
            }
        }
    }

    @Composable
    protected abstract fun Content(
        playbackState: PlaybackState,
        colors: WidgetColors,
        config: WidgetConfig
    )
}
