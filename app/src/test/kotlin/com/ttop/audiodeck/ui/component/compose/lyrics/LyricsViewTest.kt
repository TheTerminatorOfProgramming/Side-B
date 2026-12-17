package com.ttop.audiodeck.ui.component.compose.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsViewTest {

    @Test
    fun `centers lyric line with symmetric top and bottom content padding`() {
        // viewportHeight = 400, beforeContentPadding = 200, afterContentPadding = 200
        // viewportStartOffset = -200, viewportEndOffset = 200, itemSize = 60
        // Item placed at offset -30 spans [-30, +30], centered at 0 (y = 200 = viewportHeight / 2)
        val targetOffset = computeCenteredLyricTargetOffset(
            viewportStartOffset = -200,
            viewportEndOffset = 200,
            itemSize = 60
        )
        assertEquals(-30f, targetOffset, 0.01f)
    }

    @Test
    fun `centers lyric line with asymmetric content padding`() {
        // viewportHeight = 400, beforeContentPadding = 100, afterContentPadding = 200
        // viewportStartOffset = -100, viewportEndOffset = 300, itemSize = 60
        // viewportCenter = 100 (y = 200), item top at offset 70 -> spans [70, 130], centered at 100
        val targetOffset = computeCenteredLyricTargetOffset(
            viewportStartOffset = -100,
            viewportEndOffset = 300,
            itemSize = 60
        )
        assertEquals(70f, targetOffset, 0.01f)
    }
}
