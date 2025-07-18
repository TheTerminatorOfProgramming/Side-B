package com.ttop.audiodeck.viewmodels.player.model

import com.ttop.audiodeck.service.constants.SessionEvent

enum class MediaEvent(val code: String) {
    MediaContentChanged(SessionEvent.MEDIA_CONTENT_CHANGED),
    FavoriteContentChanged(SessionEvent.FAVORITE_CONTENT_CHANGED),
    PlaybackRestored(SessionEvent.PLAYBACK_RESTORED),
    PlaybackStarted(SessionEvent.PLAYBACK_STARTED);

    companion object {
        fun fromSessionEvent(sessionEvent: String?) =
            entries.firstOrNull { event -> event.code == sessionEvent }
    }
}
