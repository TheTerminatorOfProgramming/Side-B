/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.service.notification

import android.content.Context
import androidx.core.app.NotificationCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.model.Song
import com.ttop.audiodeck.service.notification.PlayingNotificationManager.Companion.NOTIFICATION_CHANNEL_ID

abstract class PlayingNotification(protected val context: Context, channelId: String) :
    NotificationCompat.Builder(context, channelId) {

    abstract fun updateMetadata(song: Song, onUpdate: () -> Unit)

    abstract fun setPlaying(isPlaying: Boolean)

    abstract fun updateFavorite(isFavorite: Boolean)

    init {
        setSmallIcon(R.drawable.ic_stat_music_playback)
    }
}