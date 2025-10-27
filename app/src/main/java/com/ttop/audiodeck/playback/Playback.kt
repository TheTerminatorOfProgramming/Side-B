package com.ttop.audiodeck.playback

object Playback {
    // Custom commands
    const val TOGGLE_SHUFFLE = "com.ttop.audiodeck.command.shuffle.toggle"
    const val SHUFFLE_OFF = "com.ttop.audiodeck.command.shuffle.off"
    const val SHUFFLE_ON = "com.ttop.audiodeck.command.shuffle.on"

    const val CYCLE_REPEAT = "com.ttop.audiodeck.command.repeat.cycle"
    const val REPEAT_OFF = "com.ttop.audiodeck.command.repeat.off"
    const val REPEAT_ALL = "com.ttop.audiodeck.command.repeat.all"
    const val REPEAT_ONE = "com.ttop.audiodeck.command.repeat.one"

    const val TOGGLE_FAVORITE = "com.ttop.audiodeck.command.toggle_favorite"

    const val RESTORE_PLAYBACK = "com.ttop.audiodeck.command.restore_playback"

    const val SET_UNSHUFFLED_ORDER = "com.ttop.audiodeck.command.set.unshuffled_order"
    const val SET_STOP_POSITION = "com.ttop.audiodeck.command.set.stop_position"

    // Custom events
    const val EVENT_MEDIA_CONTENT_CHANGED = "com.ttop.audiodeck.event.media_content_changed"
    const val EVENT_FAVORITE_CONTENT_CHANGED = "com.ttop.audiodeck.event.favorite_content_changed"
    const val EVENT_PLAYBACK_RESTORED = "com.ttop.audiodeck.event.playback_restored"
    const val EVENT_PLAYBACK_STARTED = "com.ttop.audiodeck.event.playback_started"
}