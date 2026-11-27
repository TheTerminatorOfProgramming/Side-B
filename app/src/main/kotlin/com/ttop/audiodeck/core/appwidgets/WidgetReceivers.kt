package com.ttop.audiodeck.core.appwidgets

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfigStore
import com.ttop.audiodeck.core.appwidgets.widget.CardLibraryWidget
import com.ttop.audiodeck.core.appwidgets.widget.CardWidget
import com.ttop.audiodeck.core.appwidgets.widget.GridWidget
import com.ttop.audiodeck.core.appwidgets.widget.LibraryWidget

/** Refresh ony any change so Widgets dont go stale */
abstract class AudioDeckWidgetReceiver : GlanceAppWidgetReceiver() {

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

class CardWidgetReceiver : AudioDeckWidgetReceiver()

class GridWidgetReceiver : AudioDeckWidgetReceiver()

class LibraryWidgetReceiver : AudioDeckWidgetReceiver()

class CardLibraryWidgetReceiver : AudioDeckWidgetReceiver()

internal val widgetsByReceiver: Map<String, AudioDeckWidget> = mapOf(
    CardWidgetReceiver::class.java.name to CardWidget(),
    GridWidgetReceiver::class.java.name to GridWidget(),
    LibraryWidgetReceiver::class.java.name to LibraryWidget(),
    CardLibraryWidgetReceiver::class.java.name to CardLibraryWidget()
)

internal fun widgetFor(receiver: AudioDeckWidgetReceiver): GlanceAppWidget =
    widgetsByReceiver.getValue(receiver.javaClass.name)
