package com.ttop.audiodeck.data.remote.about

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess

class TelegramLinksService(
    private val client: HttpClient,
    private val linksUrl: String = DEFAULT_TELEGRAM_LINKS_URL
) {

    suspend fun fetchLinks(): TelegramLinksPayload {
        val response = client.get(linksUrl) {
            headers {
                append(HttpHeaders.CacheControl, "no-cache")
            }
        }
        if (response.status == HttpStatusCode.NotFound) {
            return TelegramLinksPayload()
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to fetch Telegram links: HTTP ${response.status.value}")
        }
        val rawBody = response.bodyAsText()
        if (rawBody.isBlank()) {
            return TelegramLinksPayload()
        }
        return TelegramLinksJson.decodeFromString<TelegramLinksPayload>(rawBody)
    }

    companion object {
        const val DEFAULT_TELEGRAM_LINKS_URL =
            "https://raw.githubusercontent.com/TheTerminatorOfProgramming/AudioDeck/main/telegram_links.json"
    }
}
