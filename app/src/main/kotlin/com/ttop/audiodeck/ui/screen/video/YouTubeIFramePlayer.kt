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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Official YouTube IFrame Player API host inside an Android [WebView].
 *
 * Sets an HTTPS `baseUrl` (`https://<packageName>`), `strict-origin-when-cross-origin` referrer
 * policy, and matching `origin` / `widget_referrer` player parameters to comply with YouTube's
 * API Client Identity & Referer requirements (preventing Error 153). Automatically pauses playback
 * when the host lifecycle leaves the foreground to comply with YouTube ToS and Google Play policy.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeIFramePlayer(
    videoId: String,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    onPlayerPlaying: () -> Unit = {},
    onPlayerError: (Int) -> Unit = {},
    onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit = { _, _ -> },
    onExitFullscreen: () -> Unit = {}
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnPlaying by rememberUpdatedState(onPlayerPlaying)
    val currentOnError by rememberUpdatedState(onPlayerError)
    val currentOnEnterFullscreen by rememberUpdatedState(onEnterFullscreen)
    val currentOnExitFullscreen by rememberUpdatedState(onExitFullscreen)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPlayerReady by remember { mutableStateOf(false) }
    var loadedVideoId by remember { mutableStateOf<String?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    androidx.compose.runtime.LaunchedEffect(isPaused, isPlayerReady, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isPaused) {
            wv.evaluateJavascript("if (window.pauseYouTubeVideo) { window.pauseYouTubeVideo(); }", null)
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    wv.evaluateJavascript("if (window.pauseYouTubeVideo) { window.pauseYouTubeVideo(); }", null)
                    wv.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    wv.onResume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            webViewRef?.let { wv ->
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
            val bridge = AudioDeckYouTubeBridge(
                mainHandler = mainHandler,
                onReady = {
                    isPlayerReady = true
                    val target = loadedVideoId
                    if (target != null && target != sanitizedInitialId) {
                        webViewRef?.evaluateJavascript(
                            "if (window.loadYouTubeVideo) { window.loadYouTubeVideo('$target'); }",
                            null
                        )
                    }
                },
                onStateChange = { state ->
                    if (state == YT_STATE_PLAYING) {
                        currentOnPlaying()
                    }
                },
                onError = { code ->
                    currentOnError(code)
                }
            )

            WebView(context).apply {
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
                    buildIFrameHtml(sanitizedInitialId, appOrigin),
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
                if (isPlayerReady) {
                    webView.evaluateJavascript(
                        "if (window.loadYouTubeVideo) { window.loadYouTubeVideo('$sanitizedId'); }",
                        null
                    )
                } else {
                    val appOrigin = "https://${webView.context.packageName}"
                    webView.loadDataWithBaseURL(
                        appOrigin,
                        buildIFrameHtml(sanitizedId, appOrigin),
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
    fun onPlayerError(code: Int) {
        mainHandler.post { onError(code) }
    }
}

private const val JS_BRIDGE_NAME = "AudioDeckYouTube"
private const val YT_STATE_PLAYING = 1

private fun sanitizeVideoId(raw: String): String {
    return raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(20)
}

private fun buildIFrameHtml(videoId: String, origin: String): String {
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

                function onYouTubeIframeAPIReady() {
                    ytPlayer = new YT.Player('player', {
                        width: '100%',
                        height: '100%',
                        videoId: pendingVideoId,
                        playerVars: {
                            autoplay: 1,
                            playsinline: 1,
                            rel: 0,
                            modestbranding: 1,
                            fs: 1,
                            enablejsapi: 1,
                            origin: '$origin',
                            widget_referrer: '$origin'
                        },
                        events: {
                            onReady: function(event) {
                                var iframe = event.target.getIframe();
                                if (iframe) {
                                    iframe.setAttribute('referrerpolicy', 'strict-origin-when-cross-origin');
                                }
                                if (window.$JS_BRIDGE_NAME) {
                                    window.$JS_BRIDGE_NAME.onPlayerReady();
                                }
                                event.target.playVideo();
                            },
                            onStateChange: function(event) {
                                if (window.$JS_BRIDGE_NAME) {
                                    window.$JS_BRIDGE_NAME.onPlayerStateChange(event.data);
                                }
                            },
                            onError: function(event) {
                                if (window.$JS_BRIDGE_NAME) {
                                    window.$JS_BRIDGE_NAME.onPlayerError(event.data);
                                }
                            }
                        }
                    });
                }

                window.loadYouTubeVideo = function(videoId) {
                    pendingVideoId = videoId;
                    if (ytPlayer && typeof ytPlayer.loadVideoById === 'function') {
                        ytPlayer.loadVideoById(videoId);
                    }
                };

                window.pauseYouTubeVideo = function() {
                    if (ytPlayer && typeof ytPlayer.pauseVideo === 'function') {
                        ytPlayer.pauseVideo();
                    }
                };
            </script>
        </body>
        </html>
    """.trimIndent()
}
