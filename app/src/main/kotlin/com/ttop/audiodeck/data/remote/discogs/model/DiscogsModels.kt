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

package com.ttop.audiodeck.data.remote.discogs.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DiscogsSearchResponse(
    val results: List<DiscogsSearchResult> = emptyList()
)

@Serializable
data class DiscogsSearchResult(
    val id: Long = 0,
    val title: String = "",
    val year: String = "",
    val country: String = "",
    val format: List<String> = emptyList(),
    val label: List<String> = emptyList(),
    val genre: List<String> = emptyList(),
    val style: List<String> = emptyList(),
    @SerialName("cover_image") val coverImage: String = ""
)

@Serializable
data class DiscogsReleaseDetails(
    val id: Long = 0,
    val title: String = "",
    val year: Int = 0,
    @SerialName("released_formatted") val releasedFormatted: String = "",
    val artists: List<DiscogsArtist> = emptyList(),
    val genres: List<String> = emptyList(),
    val styles: List<String> = emptyList(),
    val labels: List<DiscogsLabel> = emptyList(),
    val tracklist: List<DiscogsTrack> = emptyList(),
    val images: List<DiscogsImage> = emptyList()
)

@Serializable
data class DiscogsArtist(
    val name: String = ""
)

@Serializable
data class DiscogsLabel(
    val name: String = "",
    @SerialName("catno") val catNo: String = ""
)

@Serializable
data class DiscogsTrack(
    val position: String = "",
    val title: String = "",
    val duration: String = ""
)

@Serializable
data class DiscogsImage(
    val uri: String = "",
    val type: String = ""
)
