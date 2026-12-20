/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.screen.video

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

import com.ttop.audiodeck.playback.MusicVideoPlaybackBridge

/**
 * WebView subclass that keeps HTML5 video/audio playing when the player panel is collapsed
 * to the mini player, when the app moves into the background, or when the screen locks.
 */
private class BackgroundPlayWebView(context: Context) : WebView(context) {
    var allowBackgroundPlayback: Boolean = true

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (allowBackgroundPlayback && visibility != VISIBLE) {
            super.onWindowVisibilityChanged(VISIBLE)
        } else {
            super.onWindowVisibilityChanged(visibility)
        }
    }

    override fun dispatchWindowVisibilityChanged(visibility: Int) {
        if (allowBackgroundPlayback && visibility != VISIBLE) {
            super.dispatchWindowVisibilityChanged(VISIBLE)
        } else {
            super.dispatchWindowVisibilityChanged(visibility)
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        if (allowBackgroundPlayback && visibility != VISIBLE) {
            super.onVisibilityChanged(changedView, VISIBLE)
        } else {
            super.onVisibilityChanged(changedView, visibility)
        }
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        if (allowBackgroundPlayback && !isVisible) {
            super.onVisibilityAggregated(true)
        } else {
            super.onVisibilityAggregated(isVisible)
        }
    }
}

/**
 * Official YouTube IFrame Player API host inside an Android [WebView].
 *
 * Sets an HTTPS `baseUrl` (`https://<packageName>`), `strict-origin-when-cross-origin` referrer
 * policy, and matching `origin` / `widget_referrer` player parameters to comply with YouTube's
 * API Client Identity & Referer requirements (preventing Error 153). Continues playing when the
 * player sheet collapses to the mini player or when backgrounded, pausing only when explicitly
 * requested (e.g., when local audio playback resumes) or when disposed.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeIFramePlayer(
    videoId: String,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    autoPlay: Boolean = true,
    onPlayerPlaying: () -> Unit = {},
    onPlayerBuffering: () -> Unit = {},
    onPlayerPaused: () -> Unit = {},
    onPlayerProgress: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onPlayerError: (Int) -> Unit = {},
    onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit = { _, _ -> },
    onExitFullscreen: () -> Unit = {}
) {
    val currentOnPlaying by rememberUpdatedState(onPlayerPlaying)
    val currentOnBuffering by rememberUpdatedState(onPlayerBuffering)
    val currentOnPaused by rememberUpdatedState(onPlayerPaused)
    val currentOnProgress by rememberUpdatedState(onPlayerProgress)
    val currentOnError by rememberUpdatedState(onPlayerError)
    val currentOnEnterFullscreen by rememberUpdatedState(onEnterFullscreen)
    val currentOnExitFullscreen by rememberUpdatedState(onExitFullscreen)

    var webViewRef by remember { mutableStateOf<BackgroundPlayWebView?>(null) }
    var isPlayerReady by remember { mutableStateOf(false) }
    var loadedVideoId by remember { mutableStateOf<String?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val bridgeOwner = remember { Any() }

    androidx.compose.runtime.LaunchedEffect(isPaused, isPlayerReady, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isPaused) {
            wv.evaluateJavascript("if (window.pauseYouTubeVideo) { window.pauseYouTubeVideo(); }", null)
        }
    }

    DisposableEffect(Unit) {
        MusicVideoPlaybackBridge.registerCommandHandler(bridgeOwner) { command ->
            mainHandler.post {
                val wv = webViewRef ?: return@post
                when (command) {
                    MusicVideoPlaybackBridge.Command.Play -> {
                        wv.evaluateJavascript("if (window.playYouTubeVideo) { window.playYouTubeVideo(); }", null)
                    }
                    MusicVideoPlaybackBridge.Command.Pause -> {
                        wv.evaluateJavascript("if (window.pauseYouTubeVideo) { window.pauseYouTubeVideo(); }", null)
                    }
                    MusicVideoPlaybackBridge.Command.TogglePlayPause -> {
                        wv.evaluateJavascript("if (window.toggleYouTubeVideo) { window.toggleYouTubeVideo(); }", null)
                    }
                    is MusicVideoPlaybackBridge.Command.SeekTo -> {
                        val seconds = command.positionMs.coerceAtLeast(0L) / 1000.0
                        wv.evaluateJavascript(
                            "if (window.seekYouTubeVideo) { window.seekYouTubeVideo($seconds); }",
                            null
                        )
                    }
                }
            }
        }
        onDispose {
            MusicVideoPlaybackBridge.clear(bridgeOwner)
            mainHandler.removeCallbacksAndMessages(null)
            webViewRef?.let { wv ->
                wv.allowBackgroundPlayback = false
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.onPause()
                wv.removeJavascriptInterface(JS_BRIDGE_NAME)
                wv.destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            val appOrigin = "https://${context.packageName}"
            val sanitizedInitialId = sanitizeVideoId(videoId)
            val initialStartSeconds = resolveResumeStartSeconds(sanitizedInitialId)
            val bridge = AudioDeckYouTubeBridge(
                mainHandler = mainHandler,
                onReady = {
                    isPlayerReady = true
                    val target = loadedVideoId
                    if (target != null && target != sanitizedInitialId) {
                        val resumeSeconds = resolveResumeStartSeconds(target)
                        webViewRef?.evaluateJavascript(
                            "if (window.loadYouTubeVideo) { window.loadYouTubeVideo('$target', $resumeSeconds); }",
                            null
                        )
                    }
                },
                onStateChange = { state ->
                    when (state) {
                        YT_STATE_PLAYING -> currentOnPlaying()
                        YT_STATE_BUFFERING -> currentOnBuffering()
                        YT_STATE_PAUSED -> currentOnPaused()
                        YT_STATE_ENDED -> {
                            MusicVideoPlaybackBridge.markVideoEnded(loadedVideoId.orEmpty())
                            currentOnPaused()
                        }
                    }
                },
                onProgress = { positionMs, durationMs ->
                    currentOnProgress(positionMs, durationMs)
                },
                onError = { code ->
                    currentOnError(code)
                }
            )

            BackgroundPlayWebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.BLACK)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = false
                    displayZoomControls = false
                }
                addJavascriptInterface(bridge, JS_BRIDGE_NAME)
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (view != null && callback != null) {
                            currentOnEnterFullscreen(view, callback)
                        }
                    }

                    override fun onHideCustomView() {
                        currentOnExitFullscreen()
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val uri = request?.url ?: return false
                        val host = uri.host.orEmpty().lowercase()
                        val isEmbedResource = host.endsWith("youtube.com") &&
                            (uri.path.orEmpty().startsWith("/embed/") || uri.path.orEmpty().startsWith("/iframe_api"))
                        if (isEmbedResource || host == context.packageName) {
                            return false
                        }
                        if (uri.scheme == "http" || uri.scheme == "https") {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                            return true
                        }
                        return false
                    }
                }
                loadedVideoId = sanitizedInitialId
                loadDataWithBaseURL(
                    appOrigin,
                    buildIFrameHtml(sanitizedInitialId, appOrigin, initialStartSeconds, autoPlay),
                    "text/html",
                    "utf-8",
                    null
                )
                webViewRef = this
            }
        },
        update = { webView ->
            val sanitizedId = sanitizeVideoId(videoId)
            if (sanitizedId.isNotEmpty() && sanitizedId != loadedVideoId) {
                loadedVideoId = sanitizedId
                val resumeSeconds = resolveResumeStartSeconds(sanitizedId)
                if (isPlayerReady) {
                    webView.evaluateJavascript(
                        "if (window.loadYouTubeVideo) { window.loadYouTubeVideo('$sanitizedId', $resumeSeconds); }",
                        null
                    )
                } else {
                    val appOrigin = "https://${webView.context.packageName}"
                    webView.loadDataWithBaseURL(
                        appOrigin,
                        buildIFrameHtml(sanitizedId, appOrigin, resumeSeconds, autoPlay),
                        "text/html",
                        "utf-8",
                        null
                    )
                }
            }
        }
    )
}

internal class AudioDeckYouTubeBridge(
    private val mainHandler: Handler,
    private val onReady: () -> Unit,
    private val onStateChange: (Int) -> Unit,
    private val onProgress: (Long, Long) -> Unit,
    private val onError: (Int) -> Unit
) {
    @JavascriptInterface
    fun onPlayerReady() {
        mainHandler.post(onReady)
    }

    @JavascriptInterface
    fun onPlayerStateChange(state: Int) {
        mainHandler.post { onStateChange(state) }
    }

    @JavascriptInterface
    fun onPlayerProgress(positionMs: Long, durationMs: Long) {
        mainHandler.post { onProgress(positionMs, durationMs) }
    }

    @JavascriptInterface
    fun onPlayerError(code: Int) {
        mainHandler.post { onError(code) }
    }
}

private const val JS_BRIDGE_NAME = "AudioDeckYouTube"
private const val YT_STATE_ENDED = 0
private const val YT_STATE_PLAYING = 1
private const val YT_STATE_PAUSED = 2
private const val YT_STATE_BUFFERING = 3

private fun sanitizeVideoId(raw: String): String {
    return raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(20)
}

private fun resolveResumeStartSeconds(videoId: String): Long {
    return (MusicVideoPlaybackBridge.getResumePositionMs(videoId) / 1000L).coerceAtLeast(0L)
}

internal fun buildIFrameHtml(
    videoId: String,
    origin: String,
    startSeconds: Long = 0L,
    autoPlay: Boolean = true
): String {
    val safeStartSeconds = startSeconds.coerceAtLeast(0L)
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <meta name="referrer" content="strict-origin-when-cross-origin" />
            <style>
                html, body {
                    margin: 0;
                    padding: 0;
                    width: 100%;
                    height: 100%;
                    background-color: #000000;
                    overflow: hidden;
                }
                #player {
                    width: 100%;
                    height: 100%;
                }
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script src="https://www.youtube.com/iframe_api" referrerpolicy="strict-origin-when-cross-origin"></script>
            <script>
                var ytPlayer = null;
                var pendingVideoId = '$videoId';
                var pendingStartSeconds = $safeStartSeconds;
                var pendingSeekTargetSeconds = -1;
                var pendingSeekExpiresAt = 0;
                var progressTimer = null;
                var autoPlay = $autoPlay;

                function disableBuiltInCaptions() {
                    if (!ytPlayer) return;
                    try {
                        if (typeof ytPlayer.setOption === 'function') {
                            ytPlayer.setOption('captions', 'track', {});
                            ytPlayer.setOption('cc', 'track', {});
                        }
                        if (typeof ytPlayer.unloadModule === 'function') {
                            ytPlayer.unloadModule('captions');
                            ytPlayer.unloadModule('cc');
                        }
                    } catch (e) {}
                }

                function reportProgress() {
                    if (!ytPlayer || !window.$JS_BRIDGE_NAME) return;
                    if (typeof ytPlayer.getCurrentTime === 'function' && typeof ytPlayer.getDuration === 'function') {
                        var currentSeconds = ytPlayer.getCurrentTime() || 0;
                        if (pendingStartSeconds > 0) {
                            if (currentSeconds >= pendingStartSeconds - 2) {
                                pendingStartSeconds = 0;
                            } else {
                                return;
                            }
                        }
                        if (pendingSeekTargetSeconds >= 0) {
                            if (Math.abs(currentSeconds - pendingSeekTargetSeconds) <= 2 || Date.now() >= pendingSeekExpiresAt) {
                                pendingSeekTargetSeconds = -1;
                                pendingSeekExpiresAt = 0;
                            } else {
                                return;
                            }
                        }
                        var pos = Math.round(currentSeconds * 1000);
                        var dur = Math.round((ytPlayer.getDuration() || 0) * 1000);
                        window.$JS_BRIDGE_NAME.onPlayerProgress(pos, dur);
                    }
                }

                function startProgressTimer() {
                    stopProgressTimer();
                    reportProgress();
                    progressTimer = setInterval(reportProgress, 1000);
                }

                function stopProgressTimer() {
                    if (progressTimer !== null) {
                        clearInterval(progressTimer);
                        progressTimer = null;
                    }
                }

                function onYouTubeIframeAPIReady() {
                    var playerVars = {
                        autoplay: autoPlay ? 1 : 0,
                        controls: 0,
                        playsinline: 1,
                        rel: 0,
                        modestbranding: 1,
                        fs: 0,
                        disablekb: 1,
                        iv_load_policy: 3,
                        cc_load_policy: 0,
                        enablejsapi: 1,
                        origin: '$origin',
                        widget_referrer: '$origin'
                    };
                    if (pendingStartSeconds > 0) {
                        playerVars.start = Math.floor(pendingStartSeconds);
                    }
                    ytPlayer = new YT.Player('player', {
                        width: '100%',
                        height: '100%',
                        videoId: pendingVideoId,
                        playerVars: playerVars,
                        events: {
                            onReady: function(event) {
                                var iframe = event.target.getIframe();
                                if (iframe) {
                                    iframe.setAttribute('referrerpolicy', 'strict-origin-when-cross-origin');
                                }
                                if (window.$JS_BRIDGE_NAME) {
                                    window.$JS_BRIDGE_NAME.onPlayerReady();
                                }
                                if (autoPlay) {
                                    if (pendingStartSeconds > 0 && typeof event.target.seekTo === 'function') {
                                        var current = typeof event.target.getCurrentTime === 'function'
                                            ? (event.target.getCurrentTime() || 0)
                                            : 0;
                                        if (Math.abs(current - pendingStartSeconds) > 1.5) {
                                            event.target.seekTo(pendingStartSeconds, true);
                                        }
                                    }
                                    event.target.playVideo();
                                }
                                disableBuiltInCaptions();
                            },
                            onApiChange: function() {
                                disableBuiltInCaptions();
                            },
                            onStateChange: function(event) {
                                if (event.data === 1) {
                                    autoPlay = true;
                                    startProgressTimer();
                                    disableBuiltInCaptions();
                                } else {
                                    stopProgressTimer();
                                    reportProgress();
                                }
                                if (window.$JS_BRIDGE_NAME) {
                                    window.$JS_BRIDGE_NAME.onPlayerStateChange(event.data);
                                }
                            },
                            onError: function(event) {
                                stopProgressTimer();
                                if (window.$JS_BRIDGE_NAME) {
                                    window.$JS_BRIDGE_NAME.onPlayerError(event.data);
                                }
                            }
                        }
                    });
                }

                window.loadYouTubeVideo = function(videoId, startSeconds) {
                    pendingVideoId = videoId;
                    pendingStartSeconds = startSeconds || 0;
                    pendingSeekTargetSeconds = -1;
                    pendingSeekExpiresAt = 0;
                    stopProgressTimer();
                    if (!ytPlayer) return;
                    if (autoPlay && typeof ytPlayer.loadVideoById === 'function') {
                        if (pendingStartSeconds > 0) {
                            ytPlayer.loadVideoById({ videoId: videoId, startSeconds: pendingStartSeconds });
                        } else {
                            ytPlayer.loadVideoById(videoId);
                        }
                    } else if (typeof ytPlayer.cueVideoById === 'function') {
                        if (pendingStartSeconds > 0) {
                            ytPlayer.cueVideoById({ videoId: videoId, startSeconds: pendingStartSeconds });
                        } else {
                            ytPlayer.cueVideoById(videoId);
                        }
                    }
                };

                window.playYouTubeVideo = function() {
                    autoPlay = true;
                    if (ytPlayer && typeof ytPlayer.playVideo === 'function') {
                        ytPlayer.playVideo();
                    }
                };

                window.pauseYouTubeVideo = function() {
                    autoPlay = false;
                    if (ytPlayer && typeof ytPlayer.pauseVideo === 'function') {
                        ytPlayer.pauseVideo();
                    }
                };

                window.toggleYouTubeVideo = function() {
                    if (!ytPlayer || typeof ytPlayer.getPlayerState !== 'function') return;
                    var state = ytPlayer.getPlayerState();
                    if (state === 1 || state === 3) {
                        autoPlay = false;
                        ytPlayer.pauseVideo();
                    } else {
                        autoPlay = true;
                        ytPlayer.playVideo();
                    }
                };

                window.seekYouTubeVideo = function(seconds) {
                    var targetSeconds = Math.max(0, Number(seconds) || 0);
                    pendingStartSeconds = 0;
                    pendingSeekTargetSeconds = targetSeconds;
                    pendingSeekExpiresAt = Date.now() + 1500;
                    if (ytPlayer && typeof ytPlayer.seekTo === 'function') {
                        ytPlayer.seekTo(targetSeconds, true);
                        if (window.$JS_BRIDGE_NAME) {
                            var dur = typeof ytPlayer.getDuration === 'function'
                                ? Math.round((ytPlayer.getDuration() || 0) * 1000)
                                : 0;
                            window.$JS_BRIDGE_NAME.onPlayerProgress(Math.round(targetSeconds * 1000), dur);
                        }
                    }
                };
            </script>
        </body>
        </html>
    """.trimIndent()
}
