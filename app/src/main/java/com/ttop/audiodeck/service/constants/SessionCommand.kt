package com.ttop.audiodeck.service.constants

import com.ttop.audiodeck.service.constants.ServiceAction.Companion.AUDIODECK_PACKAGE_NAME

interface SessionCommand {
    companion object {
        const val RESTORE_PLAYBACK = "$AUDIODECK_PACKAGE_NAME.command.restore_playback"
        const val CYCLE_REPEAT = "$AUDIODECK_PACKAGE_NAME.command.cycle_repeat"
        const val TOGGLE_SHUFFLE = "$AUDIODECK_PACKAGE_NAME.command.toggle_shuffle"
        const val TOGGLE_FAVORITE = "$AUDIODECK_PACKAGE_NAME.command.toggle_favorite"
        const val PLAY_SONG_AT = "$AUDIODECK_PACKAGE_NAME.command.play_song_at"
        const val NEXT_SONG = "$AUDIODECK_PACKAGE_NAME.command.next_song"
        const val PREVIOUS_SONG = "$AUDIODECK_PACKAGE_NAME.command.previous_song"
        const val BACK = "$AUDIODECK_PACKAGE_NAME.command.back"
    }

    interface Extras {
        companion object {
            const val POSITION = "$PLAY_SONG_AT.position"
            const val IS_NEW_PLAYBACK = "$PLAY_SONG_AT.is_new_playback"
        }
    }
}