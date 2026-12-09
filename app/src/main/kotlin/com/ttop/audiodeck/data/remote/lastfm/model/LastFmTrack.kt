package com.ttop.audiodeck.data.remote.lastfm.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LastFmTrackResponse(
    val track: Track? = null
) {
    @Serializable
    data class Track(
        val name: String? = null,
        val listeners: String? = null,
        val playcount: String? = null,
        val toptags: TopTags? = null,
        val wiki: Wiki? = null
    ) {
        @Serializable
        data class TopTags(
            val tag: List<Tag> = emptyList()
        ) {
            @Serializable
            data class Tag(
                val name: String? = null
            )
        }

        @Serializable
        data class Wiki(
            val published: String? = null,
            val summary: String? = null,
            @SerialName("content")
            val content: String? = null
        )
    }
}
