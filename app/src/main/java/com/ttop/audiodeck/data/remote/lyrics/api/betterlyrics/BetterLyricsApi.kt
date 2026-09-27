package com.ttop.audiodeck.data.remote.lyrics.api.betterlyrics

import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.lyrics.RawLyrics
import com.ttop.audiodeck.data.remote.RateLimiter
import com.ttop.audiodeck.data.remote.lyrics.api.LyricsApi
import com.ttop.audiodeck.data.remote.lyrics.api.LyricsProvider
import com.ttop.audiodeck.data.remote.lyrics.model.BetterLyricsResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode

class BetterLyricsApi(private val client: HttpClient) : LyricsApi {

    override val provider = LyricsProvider.BetterLyrics

    private val rateLimiter = RateLimiter("BetterLyricsApi")

    override suspend fun downloadLyrics(
        song: Song,
        title: String,
        artist: String
    ): RawLyrics.Remote? {
        if (rateLimiter.isRateLimited) return null

        val response = client.get("https://lyrics-api.boidu.dev/getLyrics") {
            parameter("s", title)
            parameter("a", artist)
            parameter("d", (song.duration / 1000))
            parameter("al", song.albumName)
            timeout {
                connectTimeoutMillis = 5000
                socketTimeoutMillis = 10000
                requestTimeoutMillis = 15000
            }
        }

        if (rateLimiter.handleResponse(response)) return null

        if (response.status == HttpStatusCode.OK) {
            val result = response.body<BetterLyricsResponse>()
            if (result.ttml.isNotEmpty()) {
                return RawLyrics.Remote(
                    synced = RawLyrics.Remote.Content(provider.displayName, result.ttml)
                )
            }
        }
        return null
    }
}