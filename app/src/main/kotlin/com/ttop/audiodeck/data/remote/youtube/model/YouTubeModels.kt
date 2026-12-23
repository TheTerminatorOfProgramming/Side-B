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

package com.ttop.audiodeck.data.remote.youtube.model

import kotlinx.serialization.Serializable

@Serializable
data class YouTubeSearchResponse(
    val items: List<YouTubeSearchItem> = emptyList(),
    val error: YouTubeApiError? = null
)

@Serializable
data class YouTubeSearchItem(
    val id: YouTubeResourceId? = null,
    val snippet: YouTubeSearchSnippet? = null
)

@Serializable
data class YouTubeResourceId(
    val kind: String? = null,
    val videoId: String? = null
)

@Serializable
data class YouTubeSearchSnippet(
    val title: String? = null,
    val channelTitle: String? = null,
    val description: String? = null,
    val publishedAt: String? = null,
    val thumbnails: YouTubeThumbnails? = null
)

@Serializable
data class YouTubeThumbnails(
    val default: YouTubeThumbnail? = null,
    val medium: YouTubeThumbnail? = null,
    val high: YouTubeThumbnail? = null
) {
    fun bestUrl(): String? = high?.url ?: medium?.url ?: default?.url
}

@Serializable
data class YouTubeThumbnail(
    val url: String? = null,
    val width: Int? = null,
    val height: Int? = null
)

@Serializable
data class YouTubeVideosResponse(
    val items: List<YouTubeVideoDetailItem> = emptyList(),
    val error: YouTubeApiError? = null
)

@Serializable
data class YouTubeVideoDetailItem(
    val id: String? = null,
    val contentDetails: YouTubeContentDetails? = null,
    val status: YouTubeVideoStatus? = null,
    val statistics: YouTubeVideoStatistics? = null
)

@Serializable
data class YouTubeContentDetails(
    val duration: String? = null
)

@Serializable
data class YouTubeVideoStatus(
    val embeddable: Boolean? = null,
    val privacyStatus: String? = null
)

@Serializable
data class YouTubeVideoStatistics(
    val viewCount: String? = null
)

@Serializable
data class YouTubeApiErrorEnvelope(
    val error: YouTubeApiError? = null
)

@Serializable
data class YouTubeApiError(
    val code: Int? = null,
    val message: String? = null,
    val errors: List<YouTubeApiErrorDetail> = emptyList()
)

@Serializable
data class YouTubeApiErrorDetail(
    val reason: String? = null,
    val message: String? = null,
    val domain: String? = null
)

@Serializable
data class MusicVideoCandidate(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String? = null,
    val durationMs: Long? = null,
    val viewCount: Long? = null,
    val embeddable: Boolean = true,
    val score: Int = 0,
    val localUri: String? = null
) {
    val isLocal: Boolean
        get() = !localUri.isNullOrBlank()
}

sealed class YouTubeSearchException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class MissingApiKey : YouTubeSearchException("YouTube Data API v3 key is not configured.")
    class InvalidApiKey(detail: String? = null) : YouTubeSearchException(detail ?: "Invalid YouTube API key.")
    class QuotaExceeded(detail: String? = null) : YouTubeSearchException(detail ?: "YouTube API daily quota exceeded.")
    class ApiDisabled(detail: String? = null) : YouTubeSearchException(detail ?: "YouTube Data API v3 is not enabled for this key.")
    class NetworkFailure(detail: String? = null, cause: Throwable? = null) : YouTubeSearchException(detail ?: "Failed to reach YouTube.", cause)
}
