package com.ttop.audiodeck.ui.screen.video

import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeIFramePlayerHtmlTest {

    @Test
    fun `buildIFrameHtml hides embedded controls and suppresses iframe built-in captions`() {
        val html = buildIFrameHtml(
            videoId = "dQw4w9WgXcQ",
            origin = "https://com.ttop.audiodeck",
            startSeconds = 0L,
            autoPlay = true
        )

        assertTrue(html.contains("controls: 0"))
        assertTrue(html.contains("cc_load_policy: 0"))
        assertTrue(html.contains("disableBuiltInCaptions"))
        assertTrue(html.contains("onApiChange"))
    }

    @Test
    fun `buildIFrameHtml disables autoplay when autoPlay is false`() {
        val html = buildIFrameHtml(
            videoId = "dQw4w9WgXcQ",
            origin = "https://com.ttop.audiodeck",
            startSeconds = 15L,
            autoPlay = false
        )

        assertTrue(html.contains("var autoPlay = false;"))
        assertTrue(html.contains("var pendingStartSeconds = 15;"))
        assertTrue(html.contains("autoplay: autoPlay ? 1 : 0"))
        assertTrue(html.contains("cueVideoById"))
    }
}
