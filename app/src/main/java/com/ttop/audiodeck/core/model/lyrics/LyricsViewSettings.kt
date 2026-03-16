package com.ttop.audiodeck.core.model.lyrics

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

@Immutable
class LyricsViewSettings(
    val progressiveColoring: Boolean,
    val syncedStyle: TextStyle,
    val unsyncedStyle: TextStyle,
    val resumePlayback: Boolean
) {

    val contentPadding: PaddingValues = PaddingValues(vertical = 72.dp, horizontal = 8.dp)

    interface Key {
        companion object {
            const val LINE_SPACING = "lyrics_line_spacing"
            const val PROGRESSIVE_COLORING = "lyrics_progressive_coloring"
            const val SYNCED_FONT_SIZE= "synced_lyrics_font_size"
            const val UNSYNCED_FONT_SIZE = "unsynced_lyrics_font_size"
            const val RESUME_PLAYING = "resume_playing_on_lyric_selected"
        }
    }
}