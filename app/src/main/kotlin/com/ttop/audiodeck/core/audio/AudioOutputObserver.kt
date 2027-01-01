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

package com.ttop.audiodeck.core.audio

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import androidx.core.content.IntentCompat
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.media.AudioManagerCompat.getStreamMaxVolume
import androidx.media.AudioManagerCompat.getStreamMinVolume
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouter
import androidx.mediarouter.media.MediaRouterParams
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import com.ttop.audiodeck.core.model.audiodevice.BitPerfectState
import com.ttop.audiodeck.core.model.audiodevice.getDeviceType
import com.ttop.audiodeck.core.model.audiodevice.getMediaRouteType
import com.ttop.audiodeck.core.model.equalizer.VolumeState
import com.ttop.audiodeck.util.oem.SystemMediaControlResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AudioOutputObserver(private val context: Context) : BroadcastReceiver() {

    private val _audioDevice = MutableStateFlow(AudioDevice.Unknown)
    val audioDevice = _audioDevice.asStateFlow()

    private val _systemVolumeState = MutableStateFlow(VolumeState.Unspecified)
    val systemVolumeState = _systemVolumeState.asStateFlow()

    private val _bitPerfectState = MutableStateFlow<BitPerfectState>(BitPerfectState.Inactive(false))
    val bitPerfectState = _bitPerfectState.asStateFlow()

    private val _availableBitPerfectDevices = MutableStateFlow<List<AudioDeviceInfo>>(emptyList())
    val availableBitPerfectDevices = _availableBitPerfectDevices.asStateFlow()

    private val _activeAudioFormat = MutableStateFlow(ActiveAudioFormat.Empty)
    val activeAudioFormat = _activeAudioFormat.asStateFlow()

    private var mediaRouter: MediaRouter? = try {
        MediaRouter.getInstance(context).apply {
            routerParams = MediaRouterParams.Builder()
                .setOutputSwitcherEnabled(true)
                .setTransferToLocalEnabled(true)
                .build()
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error getting MediaRouter instance", e)
        null
    }
    var audioManager = context.getSystemService<AudioManager>()
        private set

    private data class ActiveBitPerfectConfig(
        val deviceId: Int,
        val sampleRate: Int,
        val channelCount: Int,
        val encoding: Int
    )

    private val bitPerfectLock = Any()
    private var bitPerfectDevice: AudioDeviceInfo? = null
    private var activeBitPerfectConfig: ActiveBitPerfectConfig? = null
    private var isObserving = false

    private var userEnabledBitPerfect = false
    private var activeSampleRate: Int = -1
    private var activeChannelCount: Int = -1
    private var activePcmEncoding: Int = -1

    var onBluetoothA2dpConnected: ((BluetoothDevice?) -> Unit)? = null
    var onBluetoothA2dpDisconnected: (() -> Unit)? = null
    var onHeadsetPlugged: (() -> Unit)? = null

    init {
        requestVolume()
        requestAudioDevice()
        scanForBitPerfectDevices()
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            /*
            UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                scanForBitPerfectDevices()
                checkAndConfigureBitPerfect()
            }
            UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                scanForBitPerfectDevices()
                if (availableBitPerfectDevices.value.none { it == bitPerfectDevice }) {
                    disableBitPerfect()
                }
            }
            */
            Intent.ACTION_HEADSET_PLUG -> {
                val state = intent.getIntExtra("state", -1)
                if (shouldTriggerHeadsetPlugged(state, isInitialStickyBroadcast)) {
                    onHeadsetPlugged?.invoke()
                }
                requestVolume()
            }
            VOLUME_CHANGED_ACTION -> {
                requestVolume()
            }
            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_DISCONNECTED)
                val previousState = intent.getIntExtra(
                    BluetoothProfile.EXTRA_PREVIOUS_STATE,
                    BluetoothProfile.STATE_DISCONNECTED
                )
                if (shouldTriggerBluetoothConnected(state, previousState, isInitialStickyBroadcast)) {
                    val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    onBluetoothA2dpConnected?.invoke(device)
                } else if (shouldTriggerBluetoothDisconnected(state, previousState, isInitialStickyBroadcast)) {
                    onBluetoothA2dpDisconnected?.invoke()
                }
            }
        }
    }

    fun startObserver() {
        if (!isObserving) try {
            val filter = IntentFilter().apply {
                addAction(VOLUME_CHANGED_ACTION)
                addAction(Intent.ACTION_HEADSET_PLUG)
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                //addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                //addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            ContextCompat.registerReceiver(context, this, filter, ContextCompat.RECEIVER_EXPORTED)
            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, null)
            this.isObserving = true
        } catch (e: Throwable) {
            Log.e(TAG, "Unable to start audio output observer", e)
        }
    }

    fun stopObserver() {
        disableBitPerfect()
        if (isObserving) try {
            context.unregisterReceiver(this)
            audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
            this.isObserving = false
        } catch (e: Throwable) {
            Log.e(TAG, "Unable to stop audio output observer", e)
        }
    }

    fun showOutputDeviceSelector(context: Context) {
        SystemMediaControlResolver.openMediaOutputSwitcher(context)
    }

    fun setBitPerfectEnabled(enabled: Boolean) {
        synchronized(bitPerfectLock) {
            if (userEnabledBitPerfect != enabled) {
                userEnabledBitPerfect = enabled
                if (enabled) {
                    scanForBitPerfectDevices()
                    checkAndConfigureBitPerfectLocked()
                } else {
                    disableBitPerfectLocked()
                }
            }
        }
    }

    fun updatePlaybackFormat(
        sampleRate: Int,
        channelCount: Int,
        pcmEncoding: Int = -1,
        bitrate: Int = -1,
        mimeType: String? = null,
        codecs: String? = null
    ) {
        _activeAudioFormat.value = ActiveAudioFormat(
            sampleRate = sampleRate,
            channelCount = channelCount,
            pcmEncoding = pcmEncoding,
            bitrate = bitrate,
            mimeType = mimeType,
            codecs = codecs
        )
        synchronized(bitPerfectLock) {
            if (activeSampleRate != sampleRate ||
                activeChannelCount != channelCount ||
                activePcmEncoding != pcmEncoding
            ) {
                activeSampleRate = sampleRate
                activeChannelCount = channelCount
                activePcmEncoding = pcmEncoding
                if (userEnabledBitPerfect) {
                    checkAndConfigureBitPerfectLocked()
                }
            }
        }
    }

    /**
     * Scan and update the list of available bit-perfect capable USB DAC devices.
     */
    private fun scanForBitPerfectDevices(): List<AudioDeviceInfo> {
        return try {
            val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) ?: emptyArray()
            val bitPerfectCapable = devices.filter { device ->
                isDeviceUsbAudio(device) && hasBitPerfectSupport(device)
            }
            _availableBitPerfectDevices.value = bitPerfectCapable
            bitPerfectCapable
        } catch (e: Exception) {
            Log.e(TAG, "Error scanning for bit-perfect devices", e)
            _availableBitPerfectDevices.value = emptyList()
            emptyList()
        }
    }

    private fun checkAndConfigureBitPerfectLocked() {
        if (!userEnabledBitPerfect) {
            return
        }

        val capableDevices = scanForBitPerfectDevices()
        val targetDevice = capableDevices.firstOrNull { it.id == bitPerfectDevice?.id }
            ?: capableDevices.firstOrNull()

        if (targetDevice != null) {
            configureBitPerfectLocked(targetDevice)
        } else {
            disableBitPerfectLocked()
        }
    }

    private fun configureBitPerfectLocked(device: AudioDeviceInfo): Boolean {
        try {
            val supportedAttributes = audioManager?.getSupportedMixerAttributes(device)
            if (supportedAttributes.isNullOrEmpty()) {
                Log.w(TAG, "No mixer attributes supported for device: ${device.productName}")
                disableBitPerfectLocked()
                return false
            }

            val bitPerfectAttributes = supportedAttributes
                .filter { it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }

            if (bitPerfectAttributes.isEmpty()) {
                Log.w(TAG, "No bit-perfect mixer attributes found for device: ${device.productName}")
                disableBitPerfectLocked()
                return false
            }

            val candidates = bitPerfectAttributes.mapIndexed { index, attr ->
                MixerFormatCandidate(
                    index = index,
                    sampleRate = attr.format.sampleRate,
                    channelCount = attr.format.channelCount,
                    encoding = attr.format.encoding
                )
            }
            val chosenIndex = selectBestBitPerfectCandidateIndex(
                candidates = candidates,
                targetSampleRate = activeSampleRate,
                targetChannelCount = activeChannelCount,
                targetEncoding = activePcmEncoding
            )
            val bitPerfectAttribute = chosenIndex?.let { bitPerfectAttributes[it] }

            if (bitPerfectAttribute == null) {
                Log.w(TAG, "No bit-perfect mixer attribute found for device: ${device.productName}")
                disableBitPerfectLocked()
                return false
            }

            val desiredConfig = ActiveBitPerfectConfig(
                deviceId = device.id,
                sampleRate = bitPerfectAttribute.format.sampleRate,
                channelCount = bitPerfectAttribute.format.channelCount,
                encoding = bitPerfectAttribute.format.encoding
            )
            if (activeBitPerfectConfig == desiredConfig && bitPerfectDevice?.id == device.id) {
                return true
            }

            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            // Clear any previous preferred mixer attributes when switching USB DACs.
            bitPerfectDevice?.takeIf { it.id != device.id }?.let { previous ->
                runCatching { audioManager?.clearPreferredMixerAttributes(attributes, previous) }
            }

            val success = audioManager?.setPreferredMixerAttributes(attributes, device, bitPerfectAttribute)
            if (success == true) {
                bitPerfectDevice = device
                activeBitPerfectConfig = desiredConfig
                _bitPerfectState.value = BitPerfectState.Active(
                    deviceName = device.productName?.toString() ?: "Unknown",
                    sampleRate = bitPerfectAttribute.format.sampleRate,
                    channelCount = bitPerfectAttribute.format.channelCount,
                    encoding = bitPerfectAttribute.format.encoding,
                    isVolumeFixed = audioManager?.isVolumeFixed == true
                )
                requestVolume()
                Log.i(TAG, "Bit-perfect configured: ${device.productName}, ${bitPerfectAttribute.format.sampleRate}Hz, ${bitPerfectAttribute.format.channelCount}ch, enc=${bitPerfectAttribute.format.encoding}")
                return true
            } else {
                Log.w(TAG, "Failed to set preferred mixer attributes for ${device.productName}")
                disableBitPerfectLocked()
                return false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error configuring bit-perfect mode", e)
            disableBitPerfectLocked()
            return false
        }
    }

    private fun disableBitPerfect() {
        synchronized(bitPerfectLock) {
            disableBitPerfectLocked()
        }
    }

    private fun disableBitPerfectLocked() {
        try {
            val audioAttributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            bitPerfectDevice?.let { device ->
                audioManager?.clearPreferredMixerAttributes(audioAttributes, device)
                Log.i(TAG, "Bit-perfect cleared for device: ${device.productName}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing preferred mixer attributes", e)
        } finally {
            bitPerfectDevice = null
            activeBitPerfectConfig = null
            _bitPerfectState.value = BitPerfectState.Inactive(audioManager?.isVolumeFixed == true)
        }
    }

    private fun isDeviceUsbAudio(device: AudioDeviceInfo): Boolean {
        return device.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                device.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
    }

    private fun hasBitPerfectSupport(device: AudioDeviceInfo): Boolean {
        return try {
            val attributes = audioManager?.getSupportedMixerAttributes(device)
            attributes?.any { it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT } == true
        } catch (e: Exception) {
            false
        }
    }

    private fun getCurrentAudioDevice(): AudioDevice {
        return try {
            val outputDevices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) ?: emptyArray()
            var audioDevice: AudioDevice? = null
            val route = mediaRouter?.selectedRoute
            val isConnected = route?.connectionState == MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTED
            if (isConnected && route.isEnabled && route.supportsControlCategory(MediaControlIntent.CATEGORY_LIVE_AUDIO)) {
                val routeType = route.getMediaRouteType()
                val matchingInfo = outputDevices.firstOrNull { info ->
                    info.getDeviceType() == routeType &&
                        info.productName?.toString().equals(route.name, ignoreCase = true)
                } ?: outputDevices.firstOrNull { info ->
                    info.getDeviceType() == routeType
                }
                audioDevice = AudioDevice(
                    type = routeType,
                    productName = route.name,
                    address = matchingInfo?.address?.takeIf { it.isNotBlank() }
                )
            }
            audioDevice ?: outputDevices
                .minByOrNull { info ->
                    AudioDeviceType.entries.indexOf(info.getDeviceType())
                }
                ?.let { chosen ->
                    AudioDevice(
                        type = chosen.getDeviceType(),
                        productName = chosen.productName?.toString(),
                        address = chosen.address.takeIf { it.isNotBlank() }
                    )
                } ?: AudioDevice.Unknown
        } catch (e: Exception) {
            Log.e(TAG, "Error getting current audio device", e)
            AudioDevice.Unknown
        }
    }

    private fun requestVolume() {
        try {
            audioManager?.let {
                val maxVolume = getStreamMaxVolume(it, AudioManager.STREAM_MUSIC).toFloat()
                val minVolume = getStreamMinVolume(it, AudioManager.STREAM_MUSIC).toFloat()
                _systemVolumeState.value = VolumeState(
                    currentVolume = it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat(),
                    volumeRange = minVolume..maxVolume,
                    isFixed = it.isVolumeFixed
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting volume", e)
        }
    }

    private fun requestAudioDevice() {
        _audioDevice.value = getCurrentAudioDevice()
        _systemVolumeState.update {
            it.copy(isFixed = audioManager?.isVolumeFixed == true)
        }
    }

    private val audioDeviceCallback: AudioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            synchronized(bitPerfectLock) {
                scanForBitPerfectDevices()
                if (userEnabledBitPerfect) {
                    checkAndConfigureBitPerfectLocked()
                }
            }
            requestAudioDevice()
            requestVolume()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            synchronized(bitPerfectLock) {
                val remaining = scanForBitPerfectDevices()
                val activeDeviceId = bitPerfectDevice?.id
                if (activeDeviceId != null && remaining.none { it.id == activeDeviceId }) {
                    disableBitPerfectLocked()
                }
                if (userEnabledBitPerfect && bitPerfectDevice == null && remaining.isNotEmpty()) {
                    checkAndConfigureBitPerfectLocked()
                }
            }
            requestAudioDevice()
            requestVolume()
        }
    }

    internal data class MixerFormatCandidate(
        val index: Int,
        val sampleRate: Int,
        val channelCount: Int,
        val encoding: Int
    )

    companion object {
        private const val TAG = "AudioOutputObserver"
        private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"

        internal fun shouldTriggerHeadsetPlugged(
            state: Int,
            isInitialSticky: Boolean
        ): Boolean = !isInitialSticky && state == 1

        internal fun shouldTriggerBluetoothConnected(
            state: Int,
            previousState: Int,
            isInitialSticky: Boolean
        ): Boolean = !isInitialSticky &&
            state == BluetoothProfile.STATE_CONNECTED &&
            previousState != BluetoothProfile.STATE_CONNECTED

        internal fun shouldTriggerBluetoothDisconnected(
            state: Int,
            previousState: Int,
            isInitialSticky: Boolean
        ): Boolean = !isInitialSticky &&
            state == BluetoothProfile.STATE_DISCONNECTED &&
            previousState != BluetoothProfile.STATE_DISCONNECTED

        private fun encodingPriority(encoding: Int): Int = when (encoding) {
            AudioFormat.ENCODING_PCM_32BIT -> 4
            AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3
            AudioFormat.ENCODING_PCM_FLOAT -> 2
            AudioFormat.ENCODING_PCM_16BIT -> 1
            else -> 0
        }

        /**
         * Selects the best USB DAC bit-perfect mixer attribute for the active playback format:
         * 1. Exact `(sampleRate, channelCount, encoding)` match.
         * 2. Exact `(sampleRate, channelCount)` match preferring highest PCM precision.
         * 3. Exact `sampleRate` match with closest channel count (preferring stereo).
         * 4. Closest sample rate >= `targetSampleRate` (avoiding extreme 384kHz jumps for 44.1/48kHz),
         *    or standard 48kHz/44.1kHz when no active track format is known yet.
         */
        internal fun selectBestBitPerfectCandidateIndex(
            candidates: List<MixerFormatCandidate>,
            targetSampleRate: Int,
            targetChannelCount: Int,
            targetEncoding: Int = -1
        ): Int? {
            if (candidates.isEmpty()) return null

            val desiredChannels = if (targetChannelCount > 0) targetChannelCount else 2

            if (targetSampleRate > 0) {
                if (targetEncoding > 0) {
                    candidates.firstOrNull {
                        it.sampleRate == targetSampleRate &&
                            it.channelCount == desiredChannels &&
                            it.encoding == targetEncoding
                    }?.let { return it.index }
                }

                val exactRateAndChannels = candidates.filter {
                    it.sampleRate == targetSampleRate && it.channelCount == desiredChannels
                }
                if (exactRateAndChannels.isNotEmpty()) {
                    return exactRateAndChannels.maxByOrNull { encodingPriority(it.encoding) }?.index
                }

                val exactRate = candidates.filter { it.sampleRate == targetSampleRate }
                if (exactRate.isNotEmpty()) {
                    return exactRate
                        .sortedWith(
                            compareBy<MixerFormatCandidate> { kotlin.math.abs(it.channelCount - desiredChannels) }
                                .thenByDescending { encodingPriority(it.encoding) }
                        )
                        .firstOrNull()?.index
                }

                // Prefer the smallest supported rate >= targetSampleRate (preferring integer multiples first)
                val channelMatched = candidates.filter { it.channelCount == desiredChannels }.ifEmpty { candidates }
                val higherOrEqual = channelMatched.filter { it.sampleRate >= targetSampleRate }
                if (higherOrEqual.isNotEmpty()) {
                    return higherOrEqual
                        .sortedWith(
                            compareBy<MixerFormatCandidate> { it.sampleRate % targetSampleRate != 0 }
                                .thenBy { it.sampleRate }
                                .thenByDescending { encodingPriority(it.encoding) }
                        )
                        .firstOrNull()?.index
                }

                // Target rate exceeds DAC max; pick highest supported rate <= target.
                return channelMatched
                    .sortedWith(
                        compareByDescending<MixerFormatCandidate> { it.sampleRate }
                            .thenByDescending { encodingPriority(it.encoding) }
                    )
                    .firstOrNull()?.index
            }

            // No active track format yet: prefer standard 48kHz or 44.1kHz stereo rather than 384kHz.
            val stereoCandidates = candidates.filter { it.channelCount == desiredChannels }.ifEmpty { candidates }
            val standardRates = stereoCandidates.filter { it.sampleRate == 48000 || it.sampleRate == 44100 }
            if (standardRates.isNotEmpty()) {
                return standardRates
                    .sortedWith(
                        compareByDescending<MixerFormatCandidate> { it.sampleRate == 48000 }
                            .thenByDescending { encodingPriority(it.encoding) }
                    )
                    .firstOrNull()?.index
            }

            return stereoCandidates
                .sortedWith(
                    compareBy<MixerFormatCandidate> { it.sampleRate }
                        .thenByDescending { encodingPriority(it.encoding) }
                )
                .firstOrNull()?.index
        }
    }
}