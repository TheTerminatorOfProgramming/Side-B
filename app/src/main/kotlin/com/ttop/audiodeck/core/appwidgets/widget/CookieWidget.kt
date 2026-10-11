package com.ttop.audiodeck.core.appwidgets.widget

import androidx.compose.runtime.Composable
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.SizeMode
import androidx.glance.layout.Alignment
import androidx.glance.layout.fillMaxSize
import com.ttop.audiodeck.core.appwidgets.component.RoundWidget
import com.ttop.audiodeck.core.appwidgets.component.WidgetArtwork
import com.ttop.audiodeck.core.appwidgets.component.WidgetShape
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfig
import com.ttop.audiodeck.core.appwidgets.config.WidgetSetting
import com.ttop.audiodeck.core.appwidgets.state.PlaybackState
import com.ttop.audiodeck.core.appwidgets.WidgetColors
import com.ttop.audiodeck.core.appwidgets.AudioDeckWidget
import com.ttop.audiodeck.core.appwidgets.openApp

class CookieWidget : AudioDeckWidget() {

    override val settings = listOf(
        WidgetSetting.DynamicColors,
        WidgetSetting.ShowControls,
        WidgetSetting.SideButtons
    )

    override val sizeMode = SizeMode.Exact

    @Composable
    override fun Content(playbackState: PlaybackState, colors: WidgetColors, config: WidgetConfig) {
        RoundWidget(
            playbackState = playbackState,
            colors = colors,
            showControls = config.showControls,
            satellite = config.leading,
            controlsAt = Alignment.TopStart,
            playAt = Alignment.BottomEnd,
            playShape = WidgetShape.Button
        ) {
            WidgetArtwork(
                songId = playbackState.songId,
                colors = colors,
                modifier = GlanceModifier.fillMaxSize().openApp(),
                shape = WidgetShape.Scallop
            )
        }
    }
}
