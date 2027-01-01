package com.ttop.audiodeck.core.model.audiodevice

import com.ttop.audiodeck.core.model.equalizer.CrossfeedMode
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioDeviceProfileTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `profileKey resolves specific key for bluetooth or usb and type fallback for wired or speaker`() {
        val bt = AudioDevice(AudioDeviceType.BluetoothA2dp, "WH-1000XM5", "AA:BB:CC:DD:EE:FF")
        assertEquals("BluetoothA2dp:AA:BB:CC:DD:EE:FF", bt.specificDeviceKey)
        assertEquals("BluetoothA2dp:AA:BB:CC:DD:EE:FF", bt.profileKey)

        val wired = AudioDevice(AudioDeviceType.Headset, null, null)
        assertNull(wired.specificDeviceKey)
        assertEquals("TYPE:Headset", wired.profileKey)

        val speaker = AudioDevice(AudioDeviceType.BuiltinSpeaker, null, null)
        assertNull(speaker.specificDeviceKey)
        assertEquals("TYPE:BuiltinSpeaker", speaker.profileKey)

        assertNull(AudioDevice.Unknown.profileKey)
    }

    @Test
    fun `device audio profile settings maintains backwards compatibility with legacy json`() {
        val legacyJson = """
            {
              "device_key": "BluetoothA2dp:AA:BB:CC",
              "device_name": "AirPods",
              "device_type": "BluetoothA2dp",
              "preferred_volume": 0.65,
              "bit_perfect_enabled": false
            }
        """.trimIndent()

        val decoded = json.decodeFromString<DeviceAudioProfileSettings>(legacyJson)
        assertEquals("BluetoothA2dp:AA:BB:CC", decoded.deviceKey)
        assertEquals(0.65f, decoded.preferredVolume)
        assertEquals(false, decoded.bitPerfectEnabled)
        assertNull(decoded.maxVolumeCap)
        assertNull(decoded.crossfeedMode)
        assertNull(decoded.replayGainMode)
        assertNull(decoded.balanceCenter)
        assertNull(decoded.skipSilenceEnabled)
        assertTrue(decoded.hasAnySetting)
    }

    @Test
    fun `hasAnySetting reflects presence of any extended audiophile setting`() {
        val empty = DeviceAudioProfileSettings(
            deviceKey = "TYPE:Headset",
            deviceName = "Headphones",
            deviceType = AudioDeviceType.Headset
        )
        assertFalse(empty.hasAnySetting)

        val withCrossfeed = empty.copy(crossfeedMode = CrossfeedMode.JMeier)
        assertTrue(withCrossfeed.hasAnySetting)

        val withCapAndRg = empty.copy(maxVolumeCap = 0.8f, replayGainMode = ReplayGainMode.Album)
        assertTrue(withCapAndRg.hasAnySetting)

        val withMono = empty.copy(monoDownmixEnabled = true)
        assertTrue(withMono.hasAnySetting)

        val withClipGuard = empty.copy(clipGuardEnabled = true)
        assertTrue(withClipGuard.hasAnySetting)

        val encoded = json.encodeToString(
            DeviceAudioProfileSettings.serializer(),
            empty.copy(monoDownmixEnabled = true, clipGuardEnabled = false)
        )
        val decoded = json.decodeFromString<DeviceAudioProfileSettings>(encoded)
        assertEquals(true, decoded.monoDownmixEnabled)
        assertEquals(false, decoded.clipGuardEnabled)
    }
}
