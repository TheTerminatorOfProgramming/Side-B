package com.ttop.audiodeck.playback

object Playback {
    // Custom commands
    const val TOGGLE_SHUFFLE = "com.ttop.audiodeck.command.shuffle.toggle"
    const val CYCLE_REPEAT = "com.ttop.audiodeck.command.repeat.cycle"
    const val TOGGLE_FAVORITE = "com.ttop.audiodeck.command.toggle_favorite"
    const val RESTORE_PLAYBACK = "com.ttop.audiodeck.command.restore_playback"

    const val SET_UNSHUFFLED_ORDER = "com.ttop.audiodeck.command.set.unshuffled_order"
    const val SET_STOP_POSITION = "com.ttop.audiodeck.command.set.stop_position"

    // Result extras reported back by TOGGLE_SHUFFLE and CYCLE_REPEAT
    const val EXTRA_SHUFFLE_MODE = "com.ttop.audiodeck.extra.shuffle_mode"
    const val EXTRA_REPEAT_MODE = "com.ttop.audiodeck.extra.repeat_mode"

    // Custom events
    const val EVENT_MEDIA_CONTENT_CHANGED = "com.ttop.audiodeck.event.media_content_changed"
    const val EVENT_FAVORITE_CONTENT_CHANGED = "com.ttop.audiodeck.event.favorite_content_changed"
    const val EVENT_PLAYBACK_RESTORED = "com.ttop.audiodeck.event.playback_restored"
    const val EVENT_PLAYBACK_STARTED = "com.ttop.audiodeck.event.playback_started"
}