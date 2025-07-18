package com.ttop.audiodeck.service.constants

import com.ttop.audiodeck.service.constants.ServiceAction.Companion.AUDIODECK_PACKAGE_NAME

interface SessionEvent {
    companion object {
        const val PLAYBACK_RESTORED = "$AUDIODECK_PACKAGE_NAME.event.playback_restored"
        const val PLAYBACK_STARTED = "$AUDIODECK_PACKAGE_NAME.event.playback_started"
        const val MEDIA_CONTENT_CHANGED = "$AUDIODECK_PACKAGE_NAME.event.media_content_changed"
        const val FAVORITE_CONTENT_CHANGED = "$AUDIODECK_PACKAGE_NAME.event.favorite_content_changed"
    }
}