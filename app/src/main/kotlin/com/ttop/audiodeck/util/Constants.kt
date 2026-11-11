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

package com.ttop.audiodeck.util

import com.ttop.audiodeck.BuildConfig

object Constants {
    const val APP_GITHUB_URL = "https://www.github.com/TheTerminatorOfProgramming/AudioDeck"
    const val USER_AGENT = "AudioDeck/${BuildConfig.VERSION_NAME} ($APP_GITHUB_URL)"
    const val SIMPLE_USER_AGENT = "AudioDeck/${BuildConfig.VERSION_NAME}"
}
