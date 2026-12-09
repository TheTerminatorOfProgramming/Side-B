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

package com.ttop.audiodeck.data.remote.discogs

import android.net.Uri
import android.util.Log
import com.ttop.audiodeck.data.remote.discogs.model.DiscogsReleaseDetails
import com.ttop.audiodeck.data.remote.discogs.model.DiscogsSearchResponse
import com.ttop.audiodeck.util.Constants.USER_AGENT
import com.ttop.audiodeck.util.Preferences
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType

data class DiscogsRequestToken(
    val token: String,
    val tokenSecret: String
)

object DiscogsOAuth {
    const val CONSUMER_KEY = "JWLGrxcsQovxBENJDGgE"
    const val CONSUMER_SECRET = "odSSGoiPDrrOUENLUbOBLXbolXZAzext"
    const val CALLBACK_URL = "https://www.discogs.com"
}

class DiscogsService(private val client: HttpClient) {

    suspend fun fetchRequestToken(): DiscogsRequestToken? {
        val timestamp = (System.currentTimeMillis() / 1000).toString()
        val nonce = System.currentTimeMillis().toString()
        val authHeader = "OAuth " +
                "oauth_consumer_key=\"${DiscogsOAuth.CONSUMER_KEY}\", " +
                "oauth_nonce=\"$nonce\", " +
                "oauth_signature=\"${DiscogsOAuth.CONSUMER_SECRET}&\", " +
                "oauth_signature_method=\"PLAINTEXT\", " +
                "oauth_timestamp=\"$timestamp\", " +
                "oauth_callback=\"${DiscogsOAuth.CALLBACK_URL}\""

        return try {
            val responseText = client.post("${BASE_URL}oauth/request_token") {
                header("User-Agent", USER_AGENT)
                header("Authorization", authHeader)
                contentType(ContentType.Application.FormUrlEncoded)
            }.bodyAsText()

            val params = parseFormUrlEncoded(responseText)
            val token = params["oauth_token"]
            val tokenSecret = params["oauth_token_secret"]
            if (!token.isNullOrEmpty() && !tokenSecret.isNullOrEmpty()) {
                DiscogsRequestToken(token, tokenSecret)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("DiscogsService", "Error requesting Discogs OAuth token", e)
            null
        }
    }

    suspend fun fetchAccessToken(
        requestToken: String,
        requestTokenSecret: String,
        verifier: String
    ): String? {
        val timestamp = (System.currentTimeMillis() / 1000).toString()
        val nonce = System.currentTimeMillis().toString()
        val signature = "${DiscogsOAuth.CONSUMER_SECRET}&$requestTokenSecret"
        val authHeader = "OAuth " +
                "oauth_consumer_key=\"${DiscogsOAuth.CONSUMER_KEY}\", " +
                "oauth_nonce=\"$nonce\", " +
                "oauth_signature=\"$signature\", " +
                "oauth_signature_method=\"PLAINTEXT\", " +
                "oauth_timestamp=\"$timestamp\", " +
                "oauth_token=\"$requestToken\", " +
                "oauth_verifier=\"$verifier\""

        return try {
            val responseText = client.post("${BASE_URL}oauth/access_token") {
                header("User-Agent", USER_AGENT)
                header("Authorization", authHeader)
                contentType(ContentType.Application.FormUrlEncoded)
            }.bodyAsText()

            val params = parseFormUrlEncoded(responseText)
            params["oauth_token"] ?: params["oauth_token_secret"]
        } catch (e: Exception) {
            Log.e("DiscogsService", "Error fetching Discogs access token", e)
            null
        }
    }

    private fun parseFormUrlEncoded(raw: String): Map<String, String> {
        return raw.split("&").mapNotNull {
            val parts = it.split("=", limit = 2)
            if (parts.size == 2) {
                parts[0] to Uri.decode(parts[1])
            } else null
        }.toMap()
    }

    suspend fun searchReleases(query: String, userToken: String = Preferences.discogsApiKey): DiscogsSearchResponse {
        val token = userToken.trim()
        return client.get("${BASE_URL}database/search") {
            parameter("q", query)
            parameter("type", "release")
            parameter("per_page", 15)
            if (token.isNotEmpty()) {
                parameter("token", token)
            }
            header("User-Agent", USER_AGENT)
        }.body()
    }

    suspend fun getReleaseDetails(releaseId: Long, userToken: String = Preferences.discogsApiKey): DiscogsReleaseDetails {
        val token = userToken.trim()
        return client.get("${BASE_URL}releases/$releaseId") {
            if (token.isNotEmpty()) {
                parameter("token", token)
            }
            header("User-Agent", USER_AGENT)
        }.body()
    }

    companion object {
        const val BASE_URL = "https://api.discogs.com/"
    }
}
