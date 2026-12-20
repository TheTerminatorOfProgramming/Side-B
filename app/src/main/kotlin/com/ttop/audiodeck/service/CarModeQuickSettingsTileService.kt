package com.ttop.audiodeck.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.screen.dashboard.DashboardActivity

/**
 * Android Quick Settings tile that launches AudioDeck's fullscreen Car Mode ([DashboardActivity]).
 */
class CarModeQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            icon = Icon.createWithResource(this@CarModeQuickSettingsTileService, R.drawable.ic_qs_car_mode_24dp)
            label = getString(R.string.qs_tile_car_mode_label)
            subtitle = getString(R.string.dashboard_title)
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, DashboardActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        startActivityAndCollapse(pendingIntent)
    }
}
