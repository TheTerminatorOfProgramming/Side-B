package com.ttop.audiodeck.core.appwidgets.widget

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.ttop.audiodeck.core.appwidgets.SideBWidget
import com.ttop.audiodeck.core.appwidgets.WidgetColors
import com.ttop.audiodeck.core.appwidgets.WidgetData
import com.ttop.audiodeck.core.appwidgets.WidgetUpdater
import com.ttop.audiodeck.core.appwidgets.component.*
import com.ttop.audiodeck.core.appwidgets.config.WidgetAction
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfig
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfigStore
import com.ttop.audiodeck.core.appwidgets.config.WidgetSetting
import com.ttop.audiodeck.core.appwidgets.openApp
import com.ttop.audiodeck.core.appwidgets.playLibrarySong
import com.ttop.audiodeck.core.appwidgets.state.PlaybackState

class TracklistWidget : SideBWidget() {

    override val settings = listOf(
        WidgetSetting.DynamicColors,
        WidgetSetting.ShowProgress,
        WidgetSetting.ShowControls,
        WidgetSetting.ShowNavigation,
        WidgetSetting.LeadingAction,
        WidgetSetting.TrailingAction
    )

    override val requiredData: Set<WidgetData> = setOf(WidgetData.AllSongs)

    override val sizeMode = SizeMode.Exact

    @Composable
    override fun Content(playbackState: PlaybackState, colors: WidgetColors, config: WidgetConfig) {
        val size = LocalSize.current
        if (size.height < STACK_FROM) {
            SingleRow(playbackState, colors, config)
        } else {
            Stacked(playbackState, colors, config)
        }
    }

    @Composable
    private fun trackWidth(): Dp = LocalSize.current.width - GAP * 2

    @Composable
    private fun SingleRow(playbackState: PlaybackState, colors: WidgetColors, config: WidgetConfig) {
        val size = LocalSize.current
        val content = size.height - GAP * 2
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .fillBackground(colors.surface, WidgetShape.Card)
                .openApp()
                .padding(GAP),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtwork(playbackState.songId, colors, GlanceModifier.size(min(ROW_ART, content)))
            Details(playbackState, colors)
            if (config.showControls && size.height >= 110.dp) {
                val button = min(ROW_BUTTON, content)
                if (size.width >= FOUR_COLUMNS) {
                    NextButton(GlanceModifier.size(button), colors, WidgetShape.Scallop)
                    Spacer(GlanceModifier.width(GAP))
                }
                PlayPauseButton(GlanceModifier.size(button), playbackState, colors, WidgetShape.Stadium)
            }
        }
    }

    @Composable
    private fun Stacked(
        playbackState: PlaybackState,
        colors: WidgetColors,
        config: WidgetConfig
    ) {
        val allSongs = playbackState.allSongIds
        val songPerPage = 50
        val songPages = if (allSongs.isNotEmpty()) ((allSongs.size + songPerPage - 1) / songPerPage).coerceAtLeast(1) else 1
        val songPage = if (songPages > 0) config.page.mod(songPages) else 0
        val pagedSongs = if (allSongs.isNotEmpty()) allSongs.drop(songPage * songPerPage).take(songPerPage) else emptyList()

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .fillBackground(colors.surface, WidgetShape.Card)
                .openApp()
                .padding(GAP),
            verticalAlignment = Alignment.Vertical.Top
        ) {
            Column(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetArtwork(playbackState.songId, colors, GlanceModifier.size(ROW_ART))
                    Details(playbackState, colors)
                }
                if (config.showProgress) {
                    Spacer(GlanceModifier.height(GAP))
                    WavyProgress(playbackState, colors, trackWidth = trackWidth())
                }
                if (config.showControls) {
                    Spacer(GlanceModifier.height(GAP))
                    Transport(playbackState, colors, config)
                }
            }

            Spacer(GlanceModifier.height(GAP))

            Column(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (config.showNavigation && songPages > 1) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().height(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StepButton(-1, com.ttop.audiodeck.R.drawable.ic_back_24dp, com.ttop.audiodeck.R.string.widget_page_previous, colors)
                        Box(
                            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "All Songs (${songPage + 1}/$songPages)",
                                style = TextStyle(color = colors.onSurface, fontSize = 12.sp, fontWeight = androidx.glance.text.FontWeight.Bold, textAlign = TextAlign.Center)
                            )
                        }
                        StepButton(1, com.ttop.audiodeck.R.drawable.ic_arrow_forward_24dp, com.ttop.audiodeck.R.string.widget_page_next, colors)
                    }
                    Spacer(GlanceModifier.height(4.dp))
                }

                LazyColumn(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                ) {
                    items(pagedSongs) { songId ->
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .playLibrarySong(songId)
                        ) {
                            Text(
                                text = playbackState.songTitleFor(songId),
                                style = TextStyle(color = colors.onSurface, fontSize = 12.sp)
                            )
                            Text(
                                text = playbackState.songArtistFor(songId),
                                style = TextStyle(color = colors.artist, fontSize = 10.sp)
                            )
                            Text(
                                text = playbackState.songAlbumFor(songId),
                                style = TextStyle(color = colors.artist, fontSize = 9.sp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun StepButton(
        step: Int,
        @DrawableRes icon: Int,
        @StringRes description: Int,
        colors: WidgetColors
    ) {
        WidgetIconButton(
            modifier = GlanceModifier.size(NAV_BUTTON),
            action = actionRunCallback<TracklistCyclePageAction>(
                actionParametersOf(TracklistCyclePageAction.STEP to step)
            ),
            backgroundColor = colors.control,
            iconColor = colors.onControl,
            icon = icon,
            contentDescription = LocalContext.current.getString(description),
            shape = WidgetShape.Button
        )
    }

    @Composable
    private fun RowScope.Details(playbackState: PlaybackState, colors: WidgetColors) {
        Column(modifier = GlanceModifier.defaultWeight().padding(horizontal = GAP)) {
            TrackText(playbackState, colors, 16.sp, 13.sp, titleLines = 2)
        }
    }

    @Composable
    private fun Transport(playbackState: PlaybackState, colors: WidgetColors, config: WidgetConfig) {
        val width = LocalSize.current.width
        val flanked = width >= FIVE_FROM
        val skips = width >= THREE_FROM
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(CONTROL_HEIGHT),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (flanked && config.leading != WidgetAction.None) {
                Control(config.leading, playbackState, colors)
                Spacer(GlanceModifier.width(CONTROL_GAP))
            }
            if (skips) {
                PreviousButton(GlanceModifier.size(CONTROL_HEIGHT), colors, WidgetShape.Scallop)
                Spacer(GlanceModifier.width(CONTROL_GAP))
            }
            PlayPauseButton(
                modifier = GlanceModifier.width(PLAY_WIDTH).fillMaxHeight(),
                playbackState = playbackState,
                colors = colors,
                shape = WidgetShape.Stadium
            )
            if (skips) {
                Spacer(GlanceModifier.width(CONTROL_GAP))
                NextButton(GlanceModifier.size(CONTROL_HEIGHT), colors, WidgetShape.Scallop)
            }
            if (flanked && config.trailing != WidgetAction.None) {
                Spacer(GlanceModifier.width(CONTROL_GAP))
                Control(config.trailing, playbackState, colors)
            }
        }
    }

    @Composable
    private fun Control(action: WidgetAction, playbackState: PlaybackState, colors: WidgetColors) {
        ActionButton(action, GlanceModifier.size(CONTROL_HEIGHT), playbackState, colors, WidgetShape.Scallop)
    }

    private companion object {
        val ROW_ART = 80.dp
        val ROW_BUTTON = 56.dp
        val FOUR_COLUMNS = 300.dp
        val GAP = 12.dp
        val CONTROL_HEIGHT = 48.dp
        val PLAY_WIDTH = 96.dp
        val CONTROL_GAP = 8.dp
        val STACK_FROM = 170.dp
        val NAV_BUTTON = 28.dp

        val THREE_FROM = CONTROL_HEIGHT * 2 + CONTROL_GAP * 2 + PLAY_WIDTH + GAP * 2
        val FIVE_FROM = CONTROL_HEIGHT * 4 + CONTROL_GAP * 4 + PLAY_WIDTH + GAP * 2
    }
}

class TracklistCyclePageAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val step = parameters[STEP] ?: return
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        WidgetConfigStore.stepPage(context, appWidgetId, step)
        WidgetUpdater.render(context, TracklistWidget(), glanceId)
    }

    companion object {
        val STEP = ActionParameters.Key<Int>("step")
    }
}
