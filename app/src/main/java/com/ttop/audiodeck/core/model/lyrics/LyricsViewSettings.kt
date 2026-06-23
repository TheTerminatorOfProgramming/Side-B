package com.ttop.audiodeck.core.model.lyrics

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

@Immutable
class LyricsViewSettings(
    val syncedStyle: TextStyle,
    val unsyncedStyle: TextStyle,
    val lineSpacing: Int
) {

    val contentPadding: PaddingValues = PaddingValues(vertical = 72.dp, horizontal = 8.dp)

    interface Key {
        companion object {
            const val LINE_SPACING = "lyrics_line_spacing"
            const val SYNCED_FONT_SIZE= "synced_lyrics_font_size"
            const val UNSYNCED_FONT_SIZE = "unsynced_lyrics_font_size"
            const val SYNCED_BOLD_FONT = "synced_lyrics_bold_font"
            const val UNSYNCED_BOLD_FONT = "unsynced_lyrics_bold_font"
        }
    }
}