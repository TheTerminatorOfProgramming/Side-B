package com.ttop.audiodeck.core.model.lyrics

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle

@Immutable
class LyricsViewSettings(
    val syncedStyle: TextStyle,
    val unsyncedStyle: TextStyle,
    val lineSpacing: Int
) {

    interface Key {
        companion object {
            const val SYNCED_FONT_SIZE= "synced_lyrics_font_size"
            const val UNSYNCED_FONT_SIZE = "unsynced_lyrics_font_size"
        }
    }
}