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
import com.ttop.audiodeck.core.model.equalizer.CrossfeedMode
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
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

    /**
     * Stable profile identifier for any known output device, including wired headphones, HDMI,
     * and the built-in speaker (falling back to a device-type key when no product ID exists).
     */
    val profileKey: String?
        get() = specificDeviceKey ?: if (type != AudioDeviceType.Unknown) "TYPE:${type.name}" else null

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

    fun toProfileTarget(context: Context): KnownAudioDevice? {
        val key = profileKey ?: return null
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
    @SerialName("max_volume_cap")
    val maxVolumeCap: Float? = null,
    @SerialName("bit_perfect_enabled")
    val bitPerfectEnabled: Boolean? = null,
    @SerialName("replay_gain_mode")
    val replayGainMode: ReplayGainMode? = null,
    @SerialName("balance_center")
    val balanceCenter: Float? = null,
    @SerialName("crossfeed_mode")
    val crossfeedMode: CrossfeedMode? = null,
    @SerialName("skip_silence_enabled")
    val skipSilenceEnabled: Boolean? = null,
    @SerialName("mono_downmix_enabled")
    val monoDownmixEnabled: Boolean? = null,
    @SerialName("clip_guard_enabled")
    val clipGuardEnabled: Boolean? = null
) {
    val hasAnySetting: Boolean
        get() = preferredVolume != null ||
            maxVolumeCap != null ||
            bitPerfectEnabled != null ||
            replayGainMode != null ||
            balanceCenter != null ||
            crossfeedMode != null ||
            skipSilenceEnabled != null ||
            monoDownmixEnabled != null ||
            clipGuardEnabled != null
}
