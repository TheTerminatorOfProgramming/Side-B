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

enum class LocalMusicVideoLocation(
    val prefValue: String,
    @param:StringRes val titleRes: Int
) {
    SameAsSong(
        prefValue = "same_as_song",
        titleRes = R.string.local_music_video_location_same_folder
    ),
    CustomFolder(
        prefValue = "custom_folder",
        titleRes = R.string.local_music_video_location_custom_folder
    );

    companion object {
        fun fromPrefValue(value: String?): LocalMusicVideoLocation {
            return entries.firstOrNull { it.prefValue.equals(value, ignoreCase = true) }
                ?: SameAsSong
        }
    }
}
