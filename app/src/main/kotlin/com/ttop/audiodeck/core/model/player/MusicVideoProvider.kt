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

package com.ttop.audiodeck.core.model.player

import androidx.annotation.StringRes
import com.ttop.audiodeck.R

enum class MusicVideoProvider(
    val prefValue: String,
    @param:StringRes val titleRes: Int,
    val usesLocalVideos: Boolean,
    val isLocalOnly: Boolean,
    val usesInnerTube: Boolean,
    val usesOfficialApi: Boolean
) {
    LocalOnly(
        prefValue = "local_only",
        titleRes = R.string.music_video_provider_local_only,
        usesLocalVideos = true,
        isLocalOnly = true,
        usesInnerTube = false,
        usesOfficialApi = false
    ),
    LocalOrInnerTube(
        prefValue = "local_or_innertube",
        titleRes = R.string.music_video_provider_local_or_innertube,
        usesLocalVideos = true,
        isLocalOnly = false,
        usesInnerTube = true,
        usesOfficialApi = false
    ),
    LocalOrOfficial(
        prefValue = "local_or_official",
        titleRes = R.string.music_video_provider_local_or_official,
        usesLocalVideos = true,
        isLocalOnly = false,
        usesInnerTube = false,
        usesOfficialApi = true
    ),
    InnerTube(
        prefValue = "innertube",
        titleRes = R.string.music_video_provider_innertube,
        usesLocalVideos = false,
        isLocalOnly = false,
        usesInnerTube = true,
        usesOfficialApi = false
    ),
    Official(
        prefValue = "official",
        titleRes = R.string.music_video_provider_official,
        usesLocalVideos = false,
        isLocalOnly = false,
        usesInnerTube = false,
        usesOfficialApi = true
    );

    fun coerceForBuild(enableInnerTube: Boolean): MusicVideoProvider {
        if (enableInnerTube) return this
        return when (this) {
            InnerTube -> Official
            LocalOrInnerTube -> LocalOrOfficial
            LocalOnly, LocalOrOfficial, Official -> this
        }
    }

    fun withInnerTubeFallback(): MusicVideoProvider = when (this) {
        LocalOrOfficial -> LocalOrInnerTube
        Official -> InnerTube
        else -> this
    }

    companion object {
        fun defaultForBuild(enableInnerTube: Boolean): MusicVideoProvider {
            return LocalOrInnerTube.coerceForBuild(enableInnerTube)
        }

        fun fromPrefValue(value: String?, default: MusicVideoProvider): MusicVideoProvider {
            return entries.firstOrNull { it.prefValue.equals(value, ignoreCase = true) } ?: default
        }

        fun availableProviders(enableInnerTube: Boolean): List<MusicVideoProvider> {
            return if (enableInnerTube) {
                listOf(LocalOnly, LocalOrInnerTube, LocalOrOfficial, InnerTube, Official)
            } else {
                listOf(LocalOnly, LocalOrOfficial, Official)
            }
        }
    }
}
