package com.ttop.audiodeck.service

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.ttop.audiodeck.R
import com.ttop.audiodeck.playback.PlaybackService
import com.ttop.audiodeck.ui.screen.MainActivity

/**
 * Android Quick Settings tile for toggling AudioDeck playback directly from the notification shade.
 */
class PlaybackQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, sessionToken).buildAsync()
        future.addListener({
            try {
                val controller = future.get()
                try {
                    val title = controller.currentMediaItem?.mediaMetadata?.title?.toString()
                    if (controller.isPlaying) {
                        controller.pause()
                        updateTile(isPlaying = false, trackTitle = title)
                    } else if (controller.mediaItemCount > 0) {
                        controller.prepare()
                        controller.play()
                        updateTile(isPlaying = true, trackTitle = title)
                    } else {
                        launchMainActivity()
                    }
                } finally {
                    MediaController.releaseFuture(future)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to toggle playback from Quick Settings tile", e)
                launchMainActivity()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun syncTileState() {
        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, sessionToken).buildAsync()
        future.addListener({
            try {
                val controller = future.get()
                try {
                    val title = controller.currentMediaItem?.mediaMetadata?.title?.toString()
                    updateTile(isPlaying = controller.isPlaying, trackTitle = title)
                } finally {
                    MediaController.releaseFuture(future)
                }
            } catch (_: Exception) {
                updateTile(isPlaying = false, trackTitle = null)
            }
        }, ContextCompat.getMainExecutor(this))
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
