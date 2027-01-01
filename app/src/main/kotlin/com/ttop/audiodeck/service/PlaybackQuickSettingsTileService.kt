package com.ttop.audiodeck.service

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Bundle
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.ttop.audiodeck.R
import com.ttop.audiodeck.playback.Playback
import com.ttop.audiodeck.playback.PlaybackService
import com.ttop.audiodeck.ui.screen.MainActivity

/**
 * Android Quick Settings tile for toggling Side-B playback directly from the notification shade.
 */
class PlaybackQuickSettingsTileService : TileService() {

    private val activeFutures = LinkedHashSet<ListenableFuture<MediaController>>()

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onStopListening() {
        releasePendingFutures()
        super.onStopListening()
    }

    override fun onDestroy() {
        releasePendingFutures()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        withController(
            onConnected = { controller, done ->
                val title = controller.currentMediaItem?.mediaMetadata?.title?.toString()
                if (controller.isPlaying) {
                    controller.pause()
                    updateTile(isPlaying = false, trackTitle = title)
                    done()
                } else if (controller.mediaItemCount > 0) {
                    if (controller.playbackState == Player.STATE_IDLE) {
                        controller.prepare()
                    }
                    controller.play()
                    updateTile(isPlaying = true, trackTitle = title)
                    done()
                } else {
                    val restoreFuture = controller.sendCustomCommand(
                        SessionCommand(Playback.RESTORE_PLAYBACK, Bundle.EMPTY),
                        Bundle.EMPTY
                    )
                    restoreFuture.addListener({
                        try {
                            val result = restoreFuture.get()
                            if (result.resultCode == SessionResult.RESULT_SUCCESS && controller.mediaItemCount > 0) {
                                if (controller.playbackState == Player.STATE_IDLE) {
                                    controller.prepare()
                                }
                                controller.play()
                                val restoredTitle = controller.currentMediaItem?.mediaMetadata?.title?.toString()
                                updateTile(isPlaying = true, trackTitle = restoredTitle)
                            } else {
                                launchMainActivity()
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Unable to restore playback from Quick Settings tile", e)
                            launchMainActivity()
                        } finally {
                            done()
                        }
                    }, ContextCompat.getMainExecutor(this))
                }
            },
            onError = { e ->
                Log.w(TAG, "Unable to toggle playback from Quick Settings tile", e)
                launchMainActivity()
            }
        )
    }

    private fun syncTileState() {
        withController(
            onConnected = { controller, done ->
                val title = controller.currentMediaItem?.mediaMetadata?.title?.toString()
                updateTile(isPlaying = controller.isPlaying, trackTitle = title)
                done()
            },
            onError = {
                updateTile(isPlaying = false, trackTitle = null)
            }
        )
    }

    private fun withController(
        onConnected: (MediaController, done: () -> Unit) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, sessionToken).buildAsync()
        activeFutures.add(future)
        future.addListener({
            if (!activeFutures.contains(future)) {
                MediaController.releaseFuture(future)
                return@addListener
            }
            var released = false
            val done = {
                if (!released) {
                    released = true
                    activeFutures.remove(future)
                    MediaController.releaseFuture(future)
                }
            }
            try {
                val controller = future.get()
                onConnected(controller, done)
            } catch (e: Exception) {
                done()
                onError(e)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun releasePendingFutures() {
        val futures = activeFutures.toList()
        activeFutures.clear()
        futures.forEach { MediaController.releaseFuture(it) }
    }

    private fun updateTile(isPlaying: Boolean, trackTitle: String?) {
        val tile = qsTile ?: return
        tile.icon = Icon.createWithResource(this, R.drawable.icon_web)
        tile.label = getString(R.string.qs_tile_playback_label)
        tile.subtitle = when {
            !trackTitle.isNullOrBlank() -> trackTitle
            isPlaying -> getString(R.string.qs_tile_playing)
            else -> getString(R.string.qs_tile_tap_to_play)
        }
        tile.state = if (isPlaying) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private fun launchMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        startActivityAndCollapse(pendingIntent)
    }

    companion object {
        private const val TAG = "PlaybackQsTileService"
    }
}
