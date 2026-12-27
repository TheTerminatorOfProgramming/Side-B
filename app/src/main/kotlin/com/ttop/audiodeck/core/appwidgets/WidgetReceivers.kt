package com.ttop.audiodeck.core.appwidgets

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfigStore
import com.ttop.audiodeck.core.appwidgets.widget.CardWidget
import com.ttop.audiodeck.core.appwidgets.widget.GridWidget
import com.ttop.audiodeck.core.appwidgets.widget.LibraryWidget
import com.ttop.audiodeck.core.appwidgets.widget.TracklistWidget

/** Refresh ony any change so Widgets dont go stale */
abstract class SideBWidgetReceiver : GlanceAppWidgetReceiver() {

    final override val glanceAppWidget get() = widgetFor(this)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // The data itself is fetched inside the Glance session
        WidgetUpdater.notifyWidgetsChanged(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        WidgetConfigStore.clear(context, appWidgetIds)
    }
}

class CardWidgetReceiver : SideBWidgetReceiver()

class GridWidgetReceiver : SideBWidgetReceiver()

class LibraryWidgetReceiver : SideBWidgetReceiver()

class TracklistWidgetReceiver : SideBWidgetReceiver()

internal val widgetsByReceiver: Map<String, SideBWidget> = mapOf(
    CardWidgetReceiver::class.java.name to CardWidget(),
    GridWidgetReceiver::class.java.name to GridWidget(),
    LibraryWidgetReceiver::class.java.name to LibraryWidget(),
    TracklistWidgetReceiver::class.java.name to TracklistWidget()
)

internal fun widgetFor(receiver: SideBWidgetReceiver): GlanceAppWidget =
    widgetsByReceiver.getValue(receiver.javaClass.name)
