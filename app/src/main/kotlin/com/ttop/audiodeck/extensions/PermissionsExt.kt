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

package com.ttop.audiodeck.extensions

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.READ_MEDIA_AUDIO
import android.Manifest.permission.READ_MEDIA_IMAGES

const val EXTRA_IS_PERMISSION_REQUEST = "is_permission_request"
const val EXTRA_IS_ONBOARD_RERUN = "is_onboard_rerun"

fun getStoragePermissions() = buildSet {
    add(READ_MEDIA_AUDIO)
}

fun getNotificationsPermission() = setOf(POST_NOTIFICATIONS)

fun getImagesPermission() = setOf(READ_MEDIA_IMAGES)

fun getNearbyDevicesPermissions() = setOf(BLUETOOTH_CONNECT)

fun getRequiredOnboardPermissions(): List<String> = listOf(
    getStoragePermissions(),
    getNearbyDevicesPermissions(),
    getNotificationsPermission()
).flatten().distinct()