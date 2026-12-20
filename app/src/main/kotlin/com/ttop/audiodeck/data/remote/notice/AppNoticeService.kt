package com.ttop.audiodeck.data.remote.notice

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess

class AppNoticeService(
    private val client: HttpClient,
    private val noticesUrl: String = DEFAULT_NOTICES_URL
) {

    suspend fun fetchNotices(): AppNoticesPayload {
        val response = client.get(noticesUrl) {
            headers {
                append(HttpHeaders.CacheControl, "no-cache")
            }
        }
        if (response.status == HttpStatusCode.NotFound) {
            return AppNoticesPayload()
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to fetch app notices: HTTP ${response.status.value}")
        }
        val rawBody = response.bodyAsText()
        if (rawBody.isBlank()) {
            return AppNoticesPayload()
        }
        return AppNoticeJson.decodeFromString<AppNoticesPayload>(rawBody)
    }

    companion object {
        const val DEFAULT_NOTICES_URL =
            "https://raw.githubusercontent.com/TheTerminatorOfProgramming/AudioDeck/main/app_notices.json"
    }
}
