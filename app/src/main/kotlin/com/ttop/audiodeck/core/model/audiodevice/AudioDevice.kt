/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.core.model.audiodevice

import android.content.Context
import android.os.Build
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class AudioDevice(
    val type: AudioDeviceType,
    val productName: String?,
    val address: String? = null,
    val isPending: Boolean = false
) {

    /**
     * Stable identifier for a specific connected hardware output device (such as a particular
     * Bluetooth headphone or USB DAC), or null when the output is generic/unknown.
     */
    val specificDeviceKey: String?
        get() {
            if (!type.isProduct) return null
            val normalizedAddress = address
                ?.trim()
                ?.takeIf { it.isNotEmpty() && it != "00:00:00:00:00:00" }
            val normalizedName = productName?.trim()?.takeIf { it.isNotEmpty() }
            val identifier = normalizedAddress ?: normalizedName ?: return null
            return "${type.name}:$identifier"
        }

    fun getDeviceName(context: Context, renameDeviceOutput: Boolean = true): String {
        if (type.isProduct && !productName.isNullOrEmpty()) {
            return productName
        }
        if (type.isThisDeviceOutput && renameDeviceOutput) {
            return "${Build.MANUFACTURER} ${Build.MODEL}"
        }
        return context.getString(type.nameRes)
    }

    fun toKnownDevice(context: Context): KnownAudioDevice? {
        val key = specificDeviceKey ?: return null
        return KnownAudioDevice(
            key = key,
            name = getDeviceName(context, renameDeviceOutput = false),
            type = type
        )
    }

    companion object {
        /**
         * Constant describing an unknown audio device.
         */
        val Unknown = AudioDevice(AudioDeviceType.Unknown, null)
    }
}

@Serializable
data class KnownAudioDevice(
    @SerialName("key")
    val key: String,
    @SerialName("name")
    val name: String,
    @SerialName("type")
    val type: AudioDeviceType
)

@Serializable
data class DeviceAudioProfileSettings(
    @SerialName("device_key")
    val deviceKey: String,
    @SerialName("device_name")
    val deviceName: String,
    @SerialName("device_type")
    val deviceType: AudioDeviceType,
    @SerialName("preferred_volume")
    val preferredVolume: Float? = null,
    @SerialName("bit_perfect_enabled")
    val bitPerfectEnabled: Boolean? = null
)
