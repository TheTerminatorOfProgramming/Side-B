package com.ttop.audiodeck.core.appwidgets.widget

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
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
import com.ttop.audiodeck.core.appwidgets.AudioDeckWidget
import com.ttop.audiodeck.core.appwidgets.WidgetColors
import com.ttop.audiodeck.core.appwidgets.WidgetUpdater
import com.ttop.audiodeck.core.appwidgets.widgetColors
import com.ttop.audiodeck.core.appwidgets.component.*
import com.ttop.audiodeck.core.appwidgets.config.WidgetAction
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfig
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfigStore
import com.ttop.audiodeck.core.appwidgets.config.WidgetSetting
import com.ttop.audiodeck.core.appwidgets.openApp
import com.ttop.audiodeck.core.appwidgets.playLibrarySong
import com.ttop.audiodeck.core.appwidgets.playSong
import com.ttop.audiodeck.core.appwidgets.state.PlaybackState

class CardLibraryWidget : AudioDeckWidget() {

    override val settings = listOf(
        WidgetSetting.ShowProgress,
        WidgetSetting.ShowControls,
        WidgetSetting.ShowNavigation,
        WidgetSetting.TransparentBackground,
        WidgetSetting.ShowBottomSection,
        WidgetSetting.Source
    )

    override val sizeMode = SizeMode.Exact

    @Composable
    override fun Content(playbackState: PlaybackState, colors: WidgetColors, config: WidgetConfig) {
        val effectiveColors = playbackState.widgetColors(true)
        val size = LocalSize.current
        val allSongs = playbackState.allSongIds
        val songPerPage = 50
        val songPages = if (allSongs.isNotEmpty()) ((allSongs.size + songPerPage - 1) / songPerPage).coerceAtLeast(1) else 1
        val songPage = if (songPages > 0) config.page.mod(songPages) else 0
        val pagedSongs = if (allSongs.isNotEmpty()) allSongs.drop(songPage * songPerPage).take(songPerPage) else emptyList()

        val recentSongs = playbackState.songIdsFor(config.source)

        val modifier = if (config.transparentBackground) {
            GlanceModifier.fillMaxSize().padding(GAP)
        } else {
            GlanceModifier.fillMaxSize().fillBackground(effectiveColors.surface, WidgetShape.Card).padding(GAP)
        }

        val isCompactHeight = size.height < 175.dp

        Column(
            modifier = modifier,
            verticalAlignment = Alignment.Vertical.Top
        ) {
            // 1. Top Section: Card Header / Now Playing (FIXED, always shown)
            Column(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetArtwork(playbackState.songId, effectiveColors, GlanceModifier.size(ROW_ART).openApp(), shape = WidgetShape.Stadium)
                    Details(playbackState, effectiveColors)
                }
                if (config.showProgress) {
                    Spacer(GlanceModifier.height(GAP))
                    WavyProgress(playbackState, effectiveColors, trackWidth = size.width - GAP * 2)
                }
                if (config.showControls) {
                    Spacer(GlanceModifier.height(GAP))
                    Transport(playbackState, effectiveColors, config)
                }
            }

            if (!isCompactHeight) {
                Spacer(GlanceModifier.height(GAP))

                // 2. Middle Section: Scrollable LazyColumn (50 songs per page) with 3 lines per song (Title, Artist, Album)
                Column(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.showNavigation && songPages > 1) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().height(28.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StepButton(-1, com.ttop.audiodeck.R.drawable.ic_back_24dp, com.ttop.audiodeck.R.string.widget_page_previous, effectiveColors)
                            Box(
                                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "All Songs (${songPage + 1}/$songPages)",
                                    style = TextStyle(color = effectiveColors.onSurface, fontSize = 12.sp, fontWeight = androidx.glance.text.FontWeight.Bold, textAlign = TextAlign.Center)
                                )
                            }
                            StepButton(1, com.ttop.audiodeck.R.drawable.ic_arrow_forward_24dp, com.ttop.audiodeck.R.string.widget_page_next, effectiveColors)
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
                                    style = TextStyle(color = effectiveColors.onSurface, fontSize = 12.sp)
                                )
                                Text(
                                    text = playbackState.songArtistFor(songId),
                                    style = TextStyle(color = effectiveColors.artist, fontSize = 10.sp)
                                )
                                Text(
                                    text = playbackState.songAlbumFor(songId),
                                    style = TextStyle(color = effectiveColors.artist, fontSize = 9.sp)
                                )
                            }
                        }
                    }
                }

                // 3. Bottom Section: Library Recent Songs (hidden at minimum height)
                if (config.showBottomSection) {
                    Spacer(GlanceModifier.height(GAP))
                    Column(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = LocalContext.current.getString(config.source.label),
                            style = TextStyle(
                                color = effectiveColors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = androidx.glance.text.FontWeight.Bold,
                                textAlign = TextAlign.Center
                            ),
                            modifier = GlanceModifier.fillMaxWidth()
                        )
                        Spacer(GlanceModifier.height(4.dp))
                        val itemWidth = 58.dp
                        val availableWidth = size.width.value - (GAP.value * 2)
                        val calculatedCount = ((availableWidth + 6.dp.value) / (itemWidth.value + 6.dp.value)).toInt()
                        val maxRecentCount = calculatedCount.coerceIn(3, 6)
                        val pagedRecent = recentSongs.take(maxRecentCount)

                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            pagedRecent.forEachIndexed { index, songId ->
                                if (index > 0) Spacer(GlanceModifier.width(6.dp))
                                WidgetArtwork(songId, effectiveColors, GlanceModifier.size(52.dp).playSong(songId, config.source))
                            }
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
            action = actionRunCallback<CardLibraryCyclePageAction>(
                actionParametersOf(CardLibraryCyclePageAction.STEP to step)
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
        val ROW_ART = 70.dp
        val GAP = 8.dp
        val CONTROL_HEIGHT = 44.dp
        val PLAY_WIDTH = 84.dp
        val CONTROL_GAP = 6.dp
        val NAV_BUTTON = 28.dp
        val THREE_FROM = CONTROL_HEIGHT * 2 + CONTROL_GAP * 2 + PLAY_WIDTH + GAP * 2
        val FIVE_FROM = CONTROL_HEIGHT * 4 + CONTROL_GAP * 4 + PLAY_WIDTH + GAP * 2
    }
}

class CardLibraryCyclePageAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val step = parameters[STEP] ?: return
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        WidgetConfigStore.stepPage(context, appWidgetId, step)
        WidgetUpdater.render(context, CardLibraryWidget(), glanceId)
    }

    companion object {
        val STEP = ActionParameters.Key<Int>("step")
    }
}
