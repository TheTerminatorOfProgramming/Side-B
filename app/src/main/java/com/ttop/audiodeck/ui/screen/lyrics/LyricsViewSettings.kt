package com.ttop.audiodeck.ui.screen.lyrics

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

@Immutable
class LyricsViewSettings(
    val enableSyllableLyrics: Boolean,
    val progressiveColoring: Boolean,
    val syncedStyle: TextStyle,
    val unsyncedStyle: TextStyle
) {

    val contentPadding: PaddingValues = PaddingValues(vertical = 72.dp, horizontal = 8.dp)
    }

    interface Key {
        companion object {
            const val ENABLE_SYLLABLE_LYRICS = "enable_syllable_lyrics"
            const val LINE_SPACING = "lyrics_line_spacing"
            const val PROGRESSIVE_COLORING = "lyrics_progressive_coloring"
            const val SYNCED_FONT_SIZE= "synced_lyrics_font_size_player"
            const val UNSYNCED_FONT_SIZE = "unsynced_lyrics_font_size_player"
        }
    }