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
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.ttop.audiodeck.R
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

private class YouTubePlayerControllerState {
    var loadedVideoId: String? = null
    var lastReloadNonce: Int = 0
    var isPlayerReady: Boolean = false
    var isWatchPageMode: Boolean = false
    var watchFallbackAttemptedVideoId: String? = null
    var fallbackOriginErrorCode: Int = YT_ERROR_EMBED_NOT_ALLOWED_150
}

/**
 * YouTube player host inside an Android [WebView].
 *
 * Uses the official YouTube IFrame Player API for embeddable videos (setting an HTTPS `baseUrl`,
 * `strict-origin-when-cross-origin` referrer policy, and matching `origin` / `widget_referrer`
 * parameters). When a video disallows embedded playback (Error 101 / 150 / 152 / 153) or is
 * already known to be non-embeddable, automatically falls back to YouTube's mobile watch page
 * (`https://m.youtube.com/watch?v=...`) styled to show only the player and wired to the same
 * [MusicVideoPlaybackBridge] controls.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeIFramePlayer(
    videoId: String,
    modifier: Modifier = Modifier,
    embeddable: Boolean = true,
    reloadNonce: Int = 0,
    isPaused: Boolean = false,
    autoPlay: Boolean = true,
    onPlayerPlaying: () -> Unit = {},
    onPlayerBuffering: () -> Unit = {},
    onPlayerPaused: () -> Unit = {},
    onPlayerProgress: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onPlayerError: (Int) -> Unit = {},
    onVideoAspectRatioChanged: (Float) -> Unit = {},
    onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit = { _, _ -> },
    onExitFullscreen: () -> Unit = {}
) {
    val currentIsPaused by rememberUpdatedState(isPaused)
    val currentAutoPlay by rememberUpdatedState(autoPlay)
    val currentOnPlaying by rememberUpdatedState(onPlayerPlaying)
    val currentOnBuffering by rememberUpdatedState(onPlayerBuffering)
    val currentOnPaused by rememberUpdatedState(onPlayerPaused)
    val currentOnProgress by rememberUpdatedState(onPlayerProgress)
    val currentOnError by rememberUpdatedState(onPlayerError)
    val currentOnAspectRatioChanged by rememberUpdatedState(onVideoAspectRatioChanged)
    val currentOnEnterFullscreen by rememberUpdatedState(onEnterFullscreen)
    val currentOnExitFullscreen by rememberUpdatedState(onExitFullscreen)

    var webViewRef by remember { mutableStateOf<BackgroundPlayWebView?>(null) }
    val controllerState = remember { YouTubePlayerControllerState() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val bridgeOwner = remember { Any() }

    fun loadWatchPage(
        webView: BackgroundPlayWebView,
        targetVideoId: String,
        originErrorCode: Int
    ) {
        controllerState.isWatchPageMode = true
        controllerState.isPlayerReady = false
        controllerState.watchFallbackAttemptedVideoId = targetVideoId
        controllerState.fallbackOriginErrorCode = originErrorCode
        configureWatchPageCookies(webView)
        val resumeSeconds = resolveResumeStartSeconds(targetVideoId)
        currentOnBuffering()
        webView.stopLoading()
        webView.loadUrl(buildWatchPageUrl(targetVideoId, resumeSeconds))
    }

    fun loadIFrameEmbed(
        webView: BackgroundPlayWebView,
        targetVideoId: String
    ) {
        controllerState.isWatchPageMode = false
        controllerState.isPlayerReady = false
        controllerState.watchFallbackAttemptedVideoId = null
        val appOrigin = "https://${webView.context.packageName}"
        val resumeSeconds = resolveResumeStartSeconds(targetVideoId)
        webView.stopLoading()
        webView.loadDataWithBaseURL(
            appOrigin,
            buildIFrameHtml(targetVideoId, appOrigin, resumeSeconds, currentAutoPlay && !currentIsPaused),
            "text/html",
            "utf-8",
            null
        )
    }

    fun injectWatchPageController(webView: BackgroundPlayWebView) {
        if (!controllerState.isWatchPageMode) return
        val activeId = controllerState.loadedVideoId?.takeIf { it.isNotEmpty() } ?: return
        val resumeSeconds = resolveResumeStartSeconds(activeId)
        val shouldAutoPlay = currentAutoPlay && !currentIsPaused
        webView.evaluateJavascript(
            buildWatchPageControllerScript(
                videoId = activeId,
                startSeconds = resumeSeconds,
                autoPlay = shouldAutoPlay,
                originErrorCode = controllerState.fallbackOriginErrorCode
            ),
            null
        )
    }

    LaunchedEffect(isPaused, webViewRef) {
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
            val sanitizedInitialId = sanitizeVideoId(videoId)
            val bridge = AudioDeckYouTubeBridge(
                mainHandler = mainHandler,
                onReady = {
                    controllerState.isPlayerReady = true
                    if (!controllerState.isWatchPageMode) {
                        val target = controllerState.loadedVideoId
                        if (target != null && target != sanitizedInitialId) {
                            val resumeSeconds = resolveResumeStartSeconds(target)
                            webViewRef?.evaluateJavascript(
                                "if (window.loadYouTubeVideo) { window.loadYouTubeVideo('$target', $resumeSeconds); }",
                                null
                            )
                        }
                    } else if (currentIsPaused) {
                        webViewRef?.evaluateJavascript(
                            "if (window.pauseYouTubeVideo) { window.pauseYouTubeVideo(); }",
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
                            MusicVideoPlaybackBridge.markVideoEnded(controllerState.loadedVideoId.orEmpty())
                            currentOnPaused()
                        }
                    }
                },
                onProgress = { positionMs, durationMs ->
                    currentOnProgress(positionMs, durationMs)
                },
                onAspectRatio = { ratio ->
                    if (ratio.isFinite() && ratio > 0f) {
                        currentOnAspectRatioChanged(ratio)
                    }
                },
                onError = { code ->
                    val activeId = controllerState.loadedVideoId
                    val wv = webViewRef
                    if (!controllerState.isWatchPageMode &&
                        !activeId.isNullOrEmpty() &&
                        controllerState.watchFallbackAttemptedVideoId != activeId &&
                        wv != null &&
                        isEmbedRestrictionError(code)
                    ) {
                        loadWatchPage(wv, activeId, code)
                    } else {
                        currentOnError(code)
                    }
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
                    userAgentString = sanitizeMobileUserAgent(userAgentString)
                }
                configureWatchPageCookies(this)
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
                    override fun onPageCommitVisible(view: WebView?, url: String?) {
                        super.onPageCommitVisible(view, url)
                        (view as? BackgroundPlayWebView)?.let { injectWatchPageController(it) }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        (view as? BackgroundPlayWebView)?.let { injectWatchPageController(it) }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        if (request != null && !request.isForMainFrame) {
                            return false
                        }
                        val uri = request?.url ?: return false
                        val scheme = uri.scheme.orEmpty().lowercase()
                        if (scheme == "intent" || scheme == "vnd.youtube" || scheme == "market") {
                            return true
                        }
                        if (controllerState.isWatchPageMode) {
                            return when (classifyWatchPageNavigation(uri, controllerState.loadedVideoId)) {
                                WatchPageNavDecision.ALLOW_IN_WEBVIEW -> false
                                WatchPageNavDecision.BLOCK_SILENTLY -> true
                                WatchPageNavDecision.OPEN_EXTERNAL -> {
                                    if (scheme == "http" || scheme == "https") {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                }
                            }
                        }

                        val host = uri.host.orEmpty().lowercase()
                        val isEmbedResource = host.endsWith("youtube.com") &&
                            (uri.path.orEmpty().startsWith("/embed/") || uri.path.orEmpty().startsWith("/iframe_api"))
                        if (isEmbedResource || host == context.packageName) {
                            return false
                        }
                        if (scheme == "http" || scheme == "https") {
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
                controllerState.loadedVideoId = sanitizedInitialId
                controllerState.lastReloadNonce = reloadNonce
                webViewRef = this
                if (!embeddable && sanitizedInitialId.isNotEmpty()) {
                    loadWatchPage(this, sanitizedInitialId, YT_ERROR_EMBED_NOT_ALLOWED_150)
                } else {
                    loadIFrameEmbed(this, sanitizedInitialId)
                }
            }
        },
        update = { webView ->
            val sanitizedId = sanitizeVideoId(videoId)
            val reloadRequested = reloadNonce != controllerState.lastReloadNonce
            if (sanitizedId.isNotEmpty() && (sanitizedId != controllerState.loadedVideoId || reloadRequested)) {
                val videoChanged = sanitizedId != controllerState.loadedVideoId
                controllerState.loadedVideoId = sanitizedId
                controllerState.lastReloadNonce = reloadNonce
                if (videoChanged) {
                    controllerState.watchFallbackAttemptedVideoId = null
                }
                if (reloadRequested && controllerState.isWatchPageMode) {
                    loadWatchPage(webView, sanitizedId, controllerState.fallbackOriginErrorCode)
                } else if (!embeddable) {
                    loadWatchPage(webView, sanitizedId, YT_ERROR_EMBED_NOT_ALLOWED_150)
                } else if (!controllerState.isWatchPageMode && controllerState.isPlayerReady && !reloadRequested) {
                    val resumeSeconds = resolveResumeStartSeconds(sanitizedId)
                    webView.evaluateJavascript(
                        "if (window.loadYouTubeVideo) { window.loadYouTubeVideo('$sanitizedId', $resumeSeconds); }",
                        null
                    )
                } else {
                    loadIFrameEmbed(webView, sanitizedId)
                }
            }
        }
    )
}

/**
 * Full-screen in-app YouTube sign-in dialog sharing the application's [CookieManager] so
 * age-restricted or sign-in-required music videos can play directly inside [YouTubeIFramePlayer].
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeSignInDialog(
    videoId: String,
    surfaceColor: ComposeColor,
    primaryColor: ComposeColor,
    onSignedIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentOnSignedIn by rememberUpdatedState(onSignedIn)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    var isLoading by remember { mutableStateOf(true) }
    var signInCompleted by remember { mutableStateOf(false) }
    var signInWebView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            signInWebView?.let { wv ->
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
            signInWebView = null
        }
    }

    Dialog(
        onDismissRequest = { currentOnDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = surfaceColor,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.music_video_sign_in_action),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryColor,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { currentOnDismiss() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = stringResource(android.R.string.cancel),
                            tint = primaryColor
                        )
                    }
                }
                if (isLoading) {
                    LinearProgressIndicator(
                        color = primaryColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { context ->
                        WebView(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                userAgentString = sanitizeMobileUserAgent(userAgentString)
                            }
                            runCatching {
                                val cm = CookieManager.getInstance()
                                cm.setAcceptCookie(true)
                                cm.setAcceptThirdPartyCookies(this, true)
                            }
                            webViewClient = object : WebViewClient() {
                                private fun checkSignInCompletion(url: String?) {
                                    if (signInCompleted || url.isNullOrBlank()) return
                                    val parsed = runCatching { url.toUri() }.getOrNull() ?: return
                                    val host = parsed.host.orEmpty()
                                    val path = parsed.path.orEmpty()
                                    if (!isYouTubeSignInCompleteUrl(host, path)) return
                                    val cookies = runCatching {
                                        CookieManager.getInstance().getCookie("https://m.youtube.com")
                                    }.getOrNull()
                                    if (hasYouTubeAuthCookies(cookies)) {
                                        signInCompleted = true
                                        runCatching { CookieManager.getInstance().flush() }
                                        currentOnSignedIn()
                                    }
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: android.graphics.Bitmap?
                                ) {
                                    super.onPageStarted(view, url, favicon)
                                    isLoading = true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    isLoading = false
                                    checkSignInCompletion(url)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return false
                                    val scheme = uri.scheme.orEmpty().lowercase()
                                    if (scheme != "http" && scheme != "https") {
                                        return true
                                    }
                                    checkSignInCompletion(uri.toString())
                                    return signInCompleted
                                }
                            }
                            signInWebView = this
                            loadUrl(buildYouTubeSignInUrl(videoId))
                        }
                    }
                )
            }
        }
    }
}

internal enum class WatchPageNavDecision {
    ALLOW_IN_WEBVIEW,
    BLOCK_SILENTLY,
    OPEN_EXTERNAL
}

internal class AudioDeckYouTubeBridge(
    private val mainHandler: Handler,
    private val onReady: () -> Unit,
    private val onStateChange: (Int) -> Unit,
    private val onProgress: (Long, Long) -> Unit,
    private val onAspectRatio: (Float) -> Unit,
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

    @Suppress("unused")
    @JavascriptInterface
    fun onVideoAspectRatio(ratio: Float) {
        mainHandler.post { onAspectRatio(ratio) }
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

internal const val YT_ERROR_EMBED_NOT_ALLOWED_101 = 101
internal const val YT_ERROR_EMBED_NOT_ALLOWED_150 = 150
internal const val YT_ERROR_EMBED_RESTRICTED_152 = 152
internal const val YT_ERROR_EMBED_REFERER_153 = 153
internal const val YT_ERROR_SIGN_IN_REQUIRED = 1001

private const val CONSENT_COOKIE = "SOCS=CAESEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg; domain=.youtube.com; path=/; Secure; SameSite=None"

internal fun isEmbedRestrictionError(errorCode: Int): Boolean {
    return errorCode == YT_ERROR_EMBED_NOT_ALLOWED_101 ||
        errorCode == YT_ERROR_EMBED_NOT_ALLOWED_150 ||
        errorCode == YT_ERROR_EMBED_RESTRICTED_152 ||
        errorCode == YT_ERROR_EMBED_REFERER_153
}

internal fun buildWatchPageUrl(videoId: String, startSeconds: Long = 0L): String {
    val safeId = sanitizeVideoId(videoId)
    val safeStart = startSeconds.coerceAtLeast(0L)
    return if (safeStart > 0L) {
        "https://m.youtube.com/watch?v=$safeId&t=${safeStart}s"
    } else {
        "https://m.youtube.com/watch?v=$safeId"
    }
}

internal fun buildYouTubeSignInUrl(videoId: String): String {
    val safeId = sanitizeVideoId(videoId)
    val nextUrl = if (safeId.isNotEmpty()) {
        "https://m.youtube.com/watch?v=$safeId"
    } else {
        "https://m.youtube.com/"
    }
    val encodedNext = java.net.URLEncoder.encode(nextUrl, Charsets.UTF_8.name())
    return "https://accounts.google.com/ServiceLogin?service=youtube&uilel=3&passive=true&continue=$encodedNext"
}

internal fun isYouTubeSignInCompleteUrl(host: String, path: String): Boolean {
    val normalizedHost = host.lowercase()
    if (normalizedHost != "m.youtube.com" && normalizedHost != "www.youtube.com" && normalizedHost != "youtube.com") {
        return false
    }
    val normalizedPath = path.lowercase()
    return !normalizedPath.startsWith("/signin") && !normalizedPath.startsWith("/logout")
}

internal fun hasYouTubeAuthCookies(cookieHeader: String?): Boolean {
    if (cookieHeader.isNullOrBlank()) return false
    return cookieHeader.split(';').any { part ->
        val name = part.substringBefore('=').trim()
        name == "SID" ||
            name == "SAPISID" ||
            name == "__Secure-3PSID" ||
            name == "__Secure-1PSID" ||
            name == "LOGIN_INFO"
    }
}

internal fun sanitizeMobileUserAgent(rawUserAgent: String?): String {
    if (rawUserAgent.isNullOrBlank()) return ""
    return rawUserAgent
        .replace("; wv)", ")")
        .replace("Version/4.0 ", "")
}

internal fun classifyWatchPageNavigation(
    uri: Uri,
    activeVideoId: String?
): WatchPageNavDecision {
    return classifyWatchPageNavigation(
        host = uri.host.orEmpty(),
        path = uri.path.orEmpty(),
        videoParam = uri.getQueryParameter("v"),
        activeVideoId = activeVideoId
    )
}

internal fun classifyWatchPageNavigation(
    host: String,
    path: String,
    videoParam: String?,
    activeVideoId: String?
): WatchPageNavDecision {
    val normalizedHost = host.lowercase()
    if (normalizedHost == "consent.youtube.com" || normalizedHost == "consent.google.com") {
        return WatchPageNavDecision.ALLOW_IN_WEBVIEW
    }
    val isYouTubeHost = normalizedHost == "youtube.com" ||
        normalizedHost.endsWith(".youtube.com") ||
        normalizedHost == "youtu.be"
    if (!isYouTubeHost) {
        return WatchPageNavDecision.OPEN_EXTERNAL
    }
    if (path.startsWith("/embed/") || path.startsWith("/iframe_api") || path.startsWith("/s/")) {
        return WatchPageNavDecision.ALLOW_IN_WEBVIEW
    }
    if (path == "/watch" || path.startsWith("/watch/")) {
        return if (!activeVideoId.isNullOrEmpty() && videoParam == activeVideoId) {
            WatchPageNavDecision.ALLOW_IN_WEBVIEW
        } else {
            WatchPageNavDecision.BLOCK_SILENTLY
        }
    }
    if (normalizedHost == "youtu.be") {
        val targetId = path.trimStart('/').substringBefore('/')
        return if (!activeVideoId.isNullOrEmpty() && targetId == activeVideoId) {
            WatchPageNavDecision.ALLOW_IN_WEBVIEW
        } else {
            WatchPageNavDecision.BLOCK_SILENTLY
        }
    }
    // Block other in-site YouTube navigation (e.g., related videos, home, shorts, app promos).
    return WatchPageNavDecision.BLOCK_SILENTLY
}

private fun configureWatchPageCookies(webView: WebView) {
    runCatching {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(webView, true)
        val existing = cm.getCookie("https://m.youtube.com").orEmpty()
        if (!existing.contains("SOCS=")) {
            cm.setCookie("https://m.youtube.com", CONSENT_COOKIE)
            cm.setCookie("https://www.youtube.com", CONSENT_COOKIE)
        }
    }
}

private fun sanitizeVideoId(raw: String): String {
    return raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(20)
}

private fun resolveResumeStartSeconds(videoId: String): Long {
    return (MusicVideoPlaybackBridge.getResumePositionMs(videoId) / 1000L).coerceAtLeast(0L)
}

internal fun buildWatchPageControllerScript(
    videoId: String,
    startSeconds: Long = 0L,
    autoPlay: Boolean = true,
    originErrorCode: Int = YT_ERROR_EMBED_NOT_ALLOWED_150
): String {
    val safeVideoId = sanitizeVideoId(videoId)
    val safeStartSeconds = startSeconds.coerceAtLeast(0L)
    return """
        (function() {
            var host = (window.location && window.location.hostname) ? window.location.hostname.toLowerCase() : '';
            if (host.indexOf('consent.') === 0) {
                return;
            }

            var STYLE_ID = 'audiodeck-watch-style';
            var CSS_TEXT = '' +
                'html, body { margin: 0 !important; padding: 0 !important; width: 100% !important; height: 100% !important; overflow: hidden !important; background: #000000 !important; overscroll-behavior: none !important; }' +
                'ytm-mobile-topbar-renderer, #header-bar, .mobile-topbar-header, .watch-below-the-player, ytm-single-column-watch-next-results-renderer, ytm-item-section-renderer, ytm-pivot-bar-renderer, ytm-mealbar-promo-renderer, ytm-app-banner-renderer, ytm-promoted-sparkles-web-renderer, ytm-engagement-panel-section-list-renderer, .ytm-autonav-bar, .ytp-pause-overlay, .ytp-ce-element, .ytp-watermark, .ytp-youtube-button, .player-controls-top, .slim-video-information-renderer, .related-chips-slot-wrapper, c3-overlay, tp-yt-iron-overlay-backdrop, ytm-dialog-container, ytm-bottom-sheet-renderer, .ytp-caption-window-container, .caption-window { display: none !important; visibility: hidden !important; opacity: 0 !important; pointer-events: none !important; }' +
                'html.ad-watch-player-active #player-container-id { position: fixed !important; top: 0 !important; left: 0 !important; right: 0 !important; bottom: 0 !important; width: 100vw !important; height: 100vh !important; max-width: 100vw !important; max-height: 100vh !important; min-height: 100vh !important; margin: 0 !important; padding: 0 !important; z-index: 2147483640 !important; background: #000000 !important; overflow: hidden !important; }' +
                'html.ad-watch-player-active #player, html.ad-watch-player-active #movie_player, html.ad-watch-player-active .html5-video-player { position: absolute !important; top: 0 !important; left: 0 !important; right: 0 !important; bottom: 0 !important; width: 100% !important; height: 100% !important; max-width: 100% !important; max-height: 100% !important; min-height: 100% !important; margin: 0 !important; padding: 0 !important; background: #000000 !important; overflow: hidden !important; }' +
                'html.ad-watch-player-active .html5-video-container { position: absolute !important; top: 0 !important; left: 0 !important; width: 100% !important; height: 100% !important; }' +
                'html.ad-watch-player-active video.html5-main-video, html.ad-watch-player-active #movie_player video, html.ad-watch-player-active #player video { position: absolute !important; top: 0 !important; left: 0 !important; width: 100% !important; height: 100% !important; object-fit: contain !important; background: #000000 !important; }' +
                'html.ad-watch-player-active:not(.ad-watch-ad-showing) #player-control-overlay, html.ad-watch-player-active:not(.ad-watch-ad-showing) .player-controls-middle, html.ad-watch-player-active:not(.ad-watch-ad-showing) .player-controls-bottom, html.ad-watch-player-active:not(.ad-watch-ad-showing) .ytp-chrome-bottom, html.ad-watch-player-active:not(.ad-watch-ad-showing) .ytp-chrome-top, html.ad-watch-player-active:not(.ad-watch-ad-showing) .ytp-gradient-top, html.ad-watch-player-active:not(.ad-watch-ad-showing) .ytp-gradient-bottom, html.ad-watch-player-active:not(.ad-watch-ad-showing) .ytp-bezel-text-hide { opacity: 0 !important; pointer-events: none !important; }';

            function ensureStyles() {
                if (document.getElementById(STYLE_ID)) return;
                var style = document.createElement('style');
                style.id = STYLE_ID;
                style.textContent = CSS_TEXT;
                var parent = document.head || document.documentElement;
                if (parent) parent.appendChild(style);
            }
            ensureStyles();

            if (!window.__adVisibilityPatched) {
                window.__adVisibilityPatched = true;
                try {
                    Object.defineProperty(document, 'hidden', { get: function() { return false; }, configurable: true });
                    Object.defineProperty(document, 'visibilityState', { get: function() { return 'visible'; }, configurable: true });
                } catch (e) {}
                document.addEventListener('visibilitychange', function(e) {
                    e.stopImmediatePropagation();
                }, true);
            }

            if (window.__adWatchController && window.__adWatchController.videoId === '$safeVideoId') {
                window.__adWatchController.syncAutoPlay($autoPlay);
                return;
            }

            if (window.__adWatchController && typeof window.__adWatchController.destroy === 'function') {
                window.__adWatchController.destroy();
            }

            var targetVideoId = '$safeVideoId';
            var originErrorCode = $originErrorCode;
            var autoPlay = $autoPlay;
            var userPaused = !autoPlay;
            var pendingStartSeconds = $safeStartSeconds;
            var pendingSeekTargetSeconds = -1;
            var pendingSeekExpiresAt = 0;
            var boundVideo = null;
            var boundClickTarget = null;
            var progressTimer = null;
            var readyNotified = false;
            var errorReported = false;
            var hasStartedMainPlayback = false;
            var errorVisibleTicks = 0;
            var lastReportedRatio = 0;

            function getMoviePlayer() {
                return document.getElementById('movie_player') || document.querySelector('.html5-video-player');
            }

            function getVideoElement() {
                return document.querySelector('video.html5-main-video') ||
                    document.querySelector('#movie_player video') ||
                    document.querySelector('video');
            }

            function isAdShowing() {
                var mp = getMoviePlayer();
                if (!mp) return false;
                return mp.classList.contains('ad-showing') || mp.classList.contains('ad-interrupting');
            }

            function disableExtras() {
                var mp = getMoviePlayer();
                if (!mp) return;
                try {
                    if (typeof mp.setAutonav === 'function') mp.setAutonav(false);
                    if (typeof mp.unloadModule === 'function') {
                        mp.unloadModule('captions');
                        mp.unloadModule('cc');
                    }
                } catch (e) {}
            }

            function unmutePlayback(video) {
                try {
                    if (video) {
                        if (video.muted) video.muted = false;
                        if (video.volume < 0.99) video.volume = 1.0;
                    }
                    var mp = getMoviePlayer();
                    if (mp && typeof mp.unMute === 'function') {
                        mp.unMute();
                    }
                    var unmuteBtn = document.querySelector('.ytp-unmute, button[aria-label*="Unmute"], button[aria-label*="unmute"]');
                    if (unmuteBtn && unmuteBtn.offsetParent !== null) {
                        unmuteBtn.click();
                    }
                } catch (e) {}
            }

            function reportAspectRatio(video) {
                if (!video || !window.$JS_BRIDGE_NAME || isAdShowing()) return;
                var w = video.videoWidth || 0;
                var h = video.videoHeight || 0;
                if (w > 0 && h > 0) {
                    var ratio = w / h;
                    if (Math.abs(ratio - lastReportedRatio) > 0.01) {
                        lastReportedRatio = ratio;
                        window.$JS_BRIDGE_NAME.onVideoAspectRatio(ratio);
                    }
                }
            }

            function reportProgress() {
                if (!boundVideo || !window.$JS_BRIDGE_NAME || isAdShowing()) return;
                var currentSeconds = boundVideo.currentTime || 0;
                var durationSeconds = (isFinite(boundVideo.duration) && boundVideo.duration > 0) ? boundVideo.duration : 0;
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
                window.$JS_BRIDGE_NAME.onPlayerProgress(
                    Math.round(currentSeconds * 1000),
                    Math.round(durationSeconds * 1000)
                );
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

            function attemptPlay(video) {
                if (!video) return;
                unmutePlayback(video);
                try {
                    var mp = getMoviePlayer();
                    if (mp && typeof mp.playVideo === 'function') {
                        mp.playVideo();
                    }
                    var p = video.play();
                    if (p && typeof p.catch === 'function') {
                        p.catch(function() {});
                    }
                } catch (e) {}
            }

            function attemptPause(video) {
                try {
                    var mp = getMoviePlayer();
                    if (mp && typeof mp.pauseVideo === 'function') {
                        mp.pauseVideo();
                    }
                    if (video) video.pause();
                } catch (e) {}
            }

            function isNodeVisible(node) {
                if (!node || typeof node.getBoundingClientRect !== 'function') return false;
                var rect = node.getBoundingClientRect();
                if (rect.width <= 0 || rect.height <= 0) return false;
                var cs = window.getComputedStyle ? window.getComputedStyle(node) : null;
                if (cs && (cs.display === 'none' || cs.visibility === 'hidden' || cs.opacity === '0')) {
                    return false;
                }
                return true;
            }

            function reportWatchError(code) {
                if (errorReported) return;
                errorReported = true;
                stopProgressTimer();
                if (document.documentElement) {
                    document.documentElement.classList.remove('ad-watch-player-active');
                }
                if (window.$JS_BRIDGE_NAME) {
                    window.$JS_BRIDGE_NAME.onPlayerError(code);
                }
            }

            function tryAutoConfirmContentWarning() {
                var overlay = document.querySelector('.player-error-overlay, .error-screen-interstitial, yt-interstitial-view-model');
                if (!overlay) return false;
                var buttons = overlay.querySelectorAll('button, [role="button"]');
                for (var i = 0; i < buttons.length; i++) {
                    var label = ((buttons[i].textContent || '') + ' ' + (buttons[i].getAttribute('aria-label') || '')).toLowerCase();
                    if (label.indexOf('understand') >= 0 || label.indexOf('proceed') >= 0 || label.indexOf('continue') >= 0) {
                        buttons[i].click();
                        return true;
                    }
                }
                return false;
            }

            function syncPlayerVisibilityClass() {
                if (!document.documentElement) return;
                var adActive = isAdShowing();
                document.documentElement.classList.toggle('ad-watch-ad-showing', adActive);
                var playerEl = document.getElementById('player');
                var playerVisible = !!playerEl && window.getComputedStyle(playerEl).display !== 'none';
                var errOverlay = document.querySelector('.player-error-overlay, .error-screen-interstitial');
                var hasBlockingOverlay = isNodeVisible(errOverlay);
                document.documentElement.classList.toggle('ad-watch-player-active', playerVisible && !hasBlockingOverlay && !errorReported);
            }

            function checkWatchPlayability() {
                if (errorReported || hasStartedMainPlayback) return;

                try {
                    var initResp = window.ytInitialPlayerResponse;
                    if (initResp && initResp.playabilityStatus) {
                        var respVid = initResp.videoDetails && initResp.videoDetails.videoId;
                        if (!respVid || respVid === targetVideoId) {
                            var psStatus = initResp.playabilityStatus.status || '';
                            if (psStatus === 'LOGIN_REQUIRED') {
                                reportWatchError($YT_ERROR_SIGN_IN_REQUIRED);
                                return;
                            }
                            if (psStatus === 'CONTENT_CHECK_REQUIRED') {
                                tryAutoConfirmContentWarning();
                                return;
                            }
                            if (psStatus === 'UNPLAYABLE' || psStatus === 'ERROR') {
                                errorVisibleTicks++;
                                if (errorVisibleTicks >= 2) {
                                    reportWatchError(originErrorCode);
                                }
                                return;
                            }
                        }
                    }
                } catch (e) {}

                try {
                    var mp = getMoviePlayer();
                    if (mp && typeof mp.getVideoData === 'function') {
                        var vData = mp.getVideoData();
                        if (vData && vData.errorCode === 'auth') {
                            reportWatchError($YT_ERROR_SIGN_IN_REQUIRED);
                            return;
                        }
                    }
                } catch (e) {}

                var errorNode = document.querySelector(
                    '.player-error-overlay, .error-screen-interstitial, yt-interstitial-view-model, .ytp-error-content-wrap-reason, .ytp-error .ytp-error-content, ytm-player-error-message-renderer'
                );
                if (errorNode && isNodeVisible(errorNode)) {
                    var text = (errorNode.textContent || '').trim();
                    var lower = text.toLowerCase();
                    if (lower.indexOf('sign in') >= 0 || errorNode.querySelector('[id="id.interstitial_sign_in_button"], a[href*="accounts.google.com"]')) {
                        reportWatchError($YT_ERROR_SIGN_IN_REQUIRED);
                        return;
                    }
                    if (lower.indexOf('understand') >= 0 || lower.indexOf('proceed') >= 0) {
                        tryAutoConfirmContentWarning();
                        return;
                    }
                    if (text.length > 0) {
                        errorVisibleTicks++;
                        if (errorVisibleTicks >= 4) {
                            reportWatchError(originErrorCode);
                        }
                        return;
                    }
                }
                errorVisibleTicks = 0;
            }

            function bindPlayerTapTarget() {
                var target = document.getElementById('player-container-id') || getMoviePlayer();
                if (!target || target === boundClickTarget) return;
                boundClickTarget = target;
                target.addEventListener('click', function(e) {
                    if (isAdShowing() || errorReported) return;
                    var el = e.target;
                    if (el && el.closest && el.closest('.ytp-skip-ad-button, .ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-fullscreen-button, .player-error-overlay, .error-screen-interstitial')) {
                        return;
                    }
                    e.preventDefault();
                    e.stopPropagation();
                    if (typeof window.toggleYouTubeVideo === 'function') {
                        window.toggleYouTubeVideo();
                    }
                }, true);
            }

            function bindVideo(video) {
                if (!video || video === boundVideo) return;
                boundVideo = video;
                disableExtras();

                video.addEventListener('loadedmetadata', function() {
                    disableExtras();
                    reportAspectRatio(video);
                    if (!isAdShowing() && pendingStartSeconds > 0) {
                        try { video.currentTime = pendingStartSeconds; } catch (e) {}
                    }
                    if (autoPlay && !userPaused) {
                        attemptPlay(video);
                    } else if (userPaused && !video.paused) {
                        attemptPause(video);
                    }
                });

                video.addEventListener('canplay', function() {
                    if (autoPlay && !userPaused && video.paused && !video.ended) {
                        attemptPlay(video);
                    }
                });

                video.addEventListener('playing', function() {
                    disableExtras();
                    unmutePlayback(video);
                    syncPlayerVisibilityClass();
                    if (!isAdShowing()) {
                        if (video.readyState >= 2) {
                            hasStartedMainPlayback = true;
                        }
                        errorVisibleTicks = 0;
                        reportAspectRatio(video);
                        if (pendingStartSeconds > 0 && Math.abs((video.currentTime || 0) - pendingStartSeconds) > 1.5) {
                            try { video.currentTime = pendingStartSeconds; } catch (e) {}
                        } else if (pendingStartSeconds > 0) {
                            pendingStartSeconds = 0;
                        }
                        startProgressTimer();
                    }
                    if (window.$JS_BRIDGE_NAME) {
                        window.$JS_BRIDGE_NAME.onPlayerStateChange(1);
                    }
                });

                video.addEventListener('waiting', function() {
                    if (window.$JS_BRIDGE_NAME) {
                        window.$JS_BRIDGE_NAME.onPlayerStateChange(3);
                    }
                });

                video.addEventListener('pause', function() {
                    stopProgressTimer();
                    reportProgress();
                    if (!video.ended && window.$JS_BRIDGE_NAME) {
                        window.$JS_BRIDGE_NAME.onPlayerStateChange(2);
                    }
                });

                video.addEventListener('ended', function() {
                    stopProgressTimer();
                    if (!isAdShowing()) {
                        attemptPause(video);
                        if (window.$JS_BRIDGE_NAME) {
                            window.$JS_BRIDGE_NAME.onPlayerStateChange(0);
                        }
                    }
                });

                if (!readyNotified) {
                    readyNotified = true;
                    if (window.$JS_BRIDGE_NAME) {
                        window.$JS_BRIDGE_NAME.onPlayerReady();
                    }
                }

                if (autoPlay && !userPaused) {
                    attemptPlay(video);
                } else if (userPaused && !video.paused) {
                    attemptPause(video);
                }
            }

            function tick() {
                ensureStyles();
                disableExtras();
                bindPlayerTapTarget();
                checkWatchPlayability();
                syncPlayerVisibilityClass();
                if (isAdShowing()) {
                    var skipBtn = document.querySelector('.ytp-skip-ad-button, .ytp-ad-skip-button, .ytp-ad-skip-button-modern');
                    if (skipBtn && isNodeVisible(skipBtn)) {
                        skipBtn.click();
                    }
                }
                var video = getVideoElement();
                if (video) {
                    bindVideo(video);
                    if (autoPlay && !userPaused && video.paused && !video.ended && !errorReported) {
                        var playBtn = document.querySelector('.ytp-large-play-button, .ytm-play-button');
                        if (playBtn && isNodeVisible(playBtn)) {
                            playBtn.click();
                        }
                        attemptPlay(video);
                    } else if (!video.paused) {
                        if (!isAdShowing() && video.readyState >= 2) {
                            hasStartedMainPlayback = true;
                        }
                        unmutePlayback(video);
                        reportAspectRatio(video);
                    }
                }
            }

            window.playYouTubeVideo = function() {
                autoPlay = true;
                userPaused = false;
                var video = getVideoElement() || boundVideo;
                if (video) {
                    bindVideo(video);
                    attemptPlay(video);
                }
            };

            window.pauseYouTubeVideo = function() {
                autoPlay = false;
                userPaused = true;
                var video = getVideoElement() || boundVideo;
                attemptPause(video);
            };

            window.toggleYouTubeVideo = function() {
                var video = getVideoElement() || boundVideo;
                if (!video) return;
                if (video.paused || video.ended) {
                    window.playYouTubeVideo();
                } else {
                    window.pauseYouTubeVideo();
                }
            };

            window.seekYouTubeVideo = function(seconds) {
                if (isAdShowing()) return;
                var targetSeconds = Math.max(0, Number(seconds) || 0);
                pendingStartSeconds = 0;
                pendingSeekTargetSeconds = targetSeconds;
                pendingSeekExpiresAt = Date.now() + 1500;
                var mp = getMoviePlayer();
                var video = getVideoElement() || boundVideo;
                try {
                    if (mp && typeof mp.seekTo === 'function') {
                        mp.seekTo(targetSeconds, true);
                    } else if (video) {
                        video.currentTime = targetSeconds;
                    }
                } catch (e) {}
                if (window.$JS_BRIDGE_NAME && video) {
                    var dur = (isFinite(video.duration) && video.duration > 0) ? Math.round(video.duration * 1000) : 0;
                    window.$JS_BRIDGE_NAME.onPlayerProgress(Math.round(targetSeconds * 1000), dur);
                }
            };

            var observer = new MutationObserver(function() {
                ensureStyles();
                var video = getVideoElement();
                if (video && video !== boundVideo) {
                    bindVideo(video);
                }
            });
            if (document.documentElement) {
                observer.observe(document.documentElement, { childList: true, subtree: true });
            }
            var pollTimer = setInterval(tick, 350);
            tick();

            window.__adWatchController = {
                videoId: targetVideoId,
                syncAutoPlay: function(nextAutoPlay) {
                    autoPlay = !!nextAutoPlay;
                    userPaused = !autoPlay;
                    if (!autoPlay) {
                        window.pauseYouTubeVideo();
                    }
                },
                destroy: function() {
                    stopProgressTimer();
                    clearInterval(pollTimer);
                    try { observer.disconnect(); } catch (e) {}
                }
            };
        })();
    """.trimIndent()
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
