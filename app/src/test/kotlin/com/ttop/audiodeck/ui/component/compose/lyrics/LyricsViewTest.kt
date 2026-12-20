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

    @Test
    fun `pinch zoom scales font size up and down proportionally`() {
        assertEquals(30f, computePinchedLyricsFontSize(currentSizeSp = 24f, zoomChange = 1.25f), 0.01f)
        assertEquals(18f, computePinchedLyricsFontSize(currentSizeSp = 24f, zoomChange = 0.75f), 0.01f)
    }

    @Test
    fun `pinch zoom clamps font size to min and max bounds`() {
        assertEquals(48f, computePinchedLyricsFontSize(currentSizeSp = 40f, zoomChange = 2.0f), 0.01f)
        assertEquals(12f, computePinchedLyricsFontSize(currentSizeSp = 16f, zoomChange = 0.5f), 0.01f)
    }

    @Test
    fun `pinch zoom ignores non-positive or non-finite zoom factors`() {
        assertEquals(24f, computePinchedLyricsFontSize(currentSizeSp = 24f, zoomChange = 0f), 0.01f)
        assertEquals(24f, computePinchedLyricsFontSize(currentSizeSp = 24f, zoomChange = -1.5f), 0.01f)
        assertEquals(24f, computePinchedLyricsFontSize(currentSizeSp = 24f, zoomChange = Float.NaN), 0.01f)
        assertEquals(24f, computePinchedLyricsFontSize(currentSizeSp = 24f, zoomChange = Float.POSITIVE_INFINITY), 0.01f)
    }
}
