package com.ttop.audiodeck.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import com.ttop.audiodeck.R

@OptIn(UnstableApi::class)
class AudioDeckNotificationProvider(
    context: Context,
    notificationId: Int,
    channelId: String,
    channelDescriptionRes: Int
) : DefaultMediaNotificationProvider(context, { session -> notificationId }, channelId, channelDescriptionRes) {

    init {
        setSmallIcon(R.drawable.notification_web)
    }
}