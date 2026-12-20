package com.ttop.audiodeck.core.model.lyrics

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle

@Immutable
data class LyricsViewSettings(
    val syncedStyle: TextStyle,
    val unsyncedStyle: TextStyle
) {

    interface Key {
        companion object {
            const val SYNCED_FONT_SIZE = "synced_lyrics_font_size"
            const val SYNCED_FONT_SIZE_FOLDABLE = "synced_lyrics_font_size_foldable"
            const val UNSYNCED_FONT_SIZE = "unsynced_lyrics_font_size"
            const val UNSYNCED_FONT_SIZE_FOLDABLE = "unsynced_lyrics_font_size_foldable"
        }
    }

    companion object {
        const val MIN_FONT_SIZE = 12
        const val MAX_FONT_SIZE = 48
        const val DEFAULT_PHONE_FONT_SIZE = 24
        const val DEFAULT_TABLET_FONT_SIZE = 30
    }
}