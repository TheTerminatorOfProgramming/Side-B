package com.ttop.audiodeck.ui.screen.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun `isEmbedRestrictionError matches embed-blocked YouTube error codes`() {
        assertTrue(isEmbedRestrictionError(101))
        assertTrue(isEmbedRestrictionError(150))
        assertTrue(isEmbedRestrictionError(152))
        assertTrue(isEmbedRestrictionError(153))

        assertFalse(isEmbedRestrictionError(2))
        assertFalse(isEmbedRestrictionError(5))
        assertFalse(isEmbedRestrictionError(100))
    }

    @Test
    fun `buildWatchPageUrl builds clean mobile watch url with optional start offset`() {
        assertEquals(
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ",
            buildWatchPageUrl("dQw4w9WgXcQ", 0L)
        )
        assertEquals(
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ&t=42s",
            buildWatchPageUrl("dQw4w9WgXcQ", 42L)
        )
    }

    @Test
    fun `sanitizeMobileUserAgent strips webview marker`() {
        val ua = "Mozilla/5.0 (Linux; Android 16; Pixel 9; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/135.0.0.0 Mobile Safari/537.36"
        val sanitized = sanitizeMobileUserAgent(ua)
        assertFalse(sanitized.contains("; wv)"))
        assertFalse(sanitized.contains("Version/4.0 "))
        assertTrue(sanitized.contains("Chrome/135.0.0.0 Mobile Safari/537.36"))
    }

    @Test
    fun `classifyWatchPageNavigation keeps active video and consent in webview while blocking autonav`() {
        assertEquals(
            WatchPageNavDecision.ALLOW_IN_WEBVIEW,
            classifyWatchPageNavigation("m.youtube.com", "/watch", "dQw4w9WgXcQ", "dQw4w9WgXcQ")
        )
        assertEquals(
            WatchPageNavDecision.ALLOW_IN_WEBVIEW,
            classifyWatchPageNavigation("consent.youtube.com", "/m", null, "dQw4w9WgXcQ")
        )
        assertEquals(
            WatchPageNavDecision.BLOCK_SILENTLY,
            classifyWatchPageNavigation("m.youtube.com", "/watch", "otherVideo1", "dQw4w9WgXcQ")
        )
        assertEquals(
            WatchPageNavDecision.BLOCK_SILENTLY,
            classifyWatchPageNavigation("m.youtube.com", "/shorts/abc123", null, "dQw4w9WgXcQ")
        )
        assertEquals(
            WatchPageNavDecision.OPEN_EXTERNAL,
            classifyWatchPageNavigation("example.com", "/artist", null, "dQw4w9WgXcQ")
        )
    }

    @Test
    fun `buildWatchPageControllerScript wires bridge commands and respects autoplay`() {
        val script = buildWatchPageControllerScript(
            videoId = "dQw4w9WgXcQ",
            startSeconds = 30L,
            autoPlay = false,
            originErrorCode = 150
        )

        assertTrue(script.contains("var targetVideoId = 'dQw4w9WgXcQ';"))
        assertTrue(script.contains("var pendingStartSeconds = 30;"))
        assertTrue(script.contains("var autoPlay = false;"))
        assertTrue(script.contains("window.playYouTubeVideo"))
        assertTrue(script.contains("window.pauseYouTubeVideo"))
        assertTrue(script.contains("window.toggleYouTubeVideo"))
        assertTrue(script.contains("window.seekYouTubeVideo"))
        assertTrue(script.contains("onVideoAspectRatio"))
        assertTrue(script.contains("onPlayerError"))
        assertTrue(script.contains("ad-watch-player-active"))
        assertTrue(script.contains("LOGIN_REQUIRED"))
        assertTrue(script.contains("reportWatchError($YT_ERROR_SIGN_IN_REQUIRED)"))
        assertTrue(script.contains("CONTENT_CHECK_REQUIRED"))
    }

    @Test
    fun `buildYouTubeSignInUrl encodes target watch url`() {
        val url = buildYouTubeSignInUrl("ZxgMGk9JPVA")
        assertTrue(url.startsWith("https://accounts.google.com/ServiceLogin?service=youtube"))
        assertTrue(url.contains("ZxgMGk9JPVA"))
    }

    @Test
    fun `isYouTubeSignInCompleteUrl detects watch return and ignores auth routes`() {
        assertTrue(isYouTubeSignInCompleteUrl("m.youtube.com", "/watch"))
        assertTrue(isYouTubeSignInCompleteUrl("www.youtube.com", "/"))
        assertFalse(isYouTubeSignInCompleteUrl("accounts.google.com", "/ServiceLogin"))
        assertFalse(isYouTubeSignInCompleteUrl("m.youtube.com", "/signin"))
        assertFalse(isYouTubeSignInCompleteUrl("www.youtube.com", "/logout"))
    }

    @Test
    fun `hasYouTubeAuthCookies detects signed-in session cookies only`() {
        assertFalse(hasYouTubeAuthCookies(null))
        assertFalse(hasYouTubeAuthCookies("SOCS=abc; PREF=f6=40000000"))
        assertTrue(hasYouTubeAuthCookies("SOCS=abc; SID=xyz123; PREF=f6=40000000"))
        assertTrue(hasYouTubeAuthCookies("SAPISID=token; YSC=123"))
        assertTrue(hasYouTubeAuthCookies("__Secure-3PSID=token"))
        assertTrue(hasYouTubeAuthCookies("LOGIN_INFO=AFmmF2sw"))
    }
}
