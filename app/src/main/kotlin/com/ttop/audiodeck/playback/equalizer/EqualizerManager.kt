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

package com.ttop.audiodeck.playback.equalizer

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.util.UnstableApi
import com.ttop.audiodeck.core.audio.AudioOutputObserver
import com.ttop.audiodeck.core.audio.AutoEqParser
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import com.ttop.audiodeck.core.model.audiodevice.BitPerfectState
import com.ttop.audiodeck.core.model.audiodevice.DeviceAudioProfileSettings
import com.ttop.audiodeck.core.model.audiodevice.KnownAudioDevice
import com.ttop.audiodeck.core.model.equalizer.BalanceState
import com.ttop.audiodeck.core.model.equalizer.BassBoostState
import com.ttop.audiodeck.core.model.equalizer.CompressorState
import com.ttop.audiodeck.core.model.equalizer.EqBandCapabilities
import com.ttop.audiodeck.core.model.equalizer.EqEngineMode
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.EqSession
import com.ttop.audiodeck.core.model.equalizer.EqSession.SessionType
import com.ttop.audiodeck.core.model.equalizer.EqState
import com.ttop.audiodeck.core.model.equalizer.EqualizerSettings
import com.ttop.audiodeck.core.model.equalizer.LimiterState
import com.ttop.audiodeck.core.model.equalizer.LoudnessGainState
import com.ttop.audiodeck.core.model.equalizer.ReplayGainState
import com.ttop.audiodeck.core.model.equalizer.SoundSettings
import com.ttop.audiodeck.core.model.equalizer.TempoState
import com.ttop.audiodeck.core.model.equalizer.VirtualizerState
import com.ttop.audiodeck.core.model.equalizer.VolumeState
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqProfile
import com.ttop.audiodeck.data.local.room.AutoEqEntity
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import com.ttop.audiodeck.data.repository.RealAutoEqRepository
import com.ttop.audiodeck.extensions.MIME_TYPE_PLAIN_TEXT
import com.ttop.audiodeck.extensions.files.getFormattedFileName
import com.ttop.audiodeck.extensions.utilities.toEnum
import com.ttop.audiodeck.playback.equalizer.engine.BasicEQEngine
import com.ttop.audiodeck.playback.equalizer.engine.DynamicsProcessingEngine
import com.ttop.audiodeck.playback.equalizer.engine.EQEngine
import com.ttop.audiodeck.core.model.equalizer.CrossfeedMode
import com.ttop.audiodeck.playback.processor.BalanceAudioProcessor
import com.ttop.audiodeck.playback.processor.ClipGuardAudioProcessor
import com.ttop.audiodeck.playback.processor.CrossfeedAudioProcessor
import com.ttop.audiodeck.playback.processor.MonoDownmixAudioProcessor
import com.ttop.audiodeck.playback.processor.ReplayGainAudioProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

val Context.eqDataStore by preferencesDataStore("equalizer")

@OptIn(FlowPreview::class)
@androidx.annotation.OptIn(UnstableApi::class)
class EqualizerManager(
    private val context: Context,
    private val balanceProcessor: BalanceAudioProcessor,
    private val crossfeedProcessor: CrossfeedAudioProcessor,
    private val monoDownmixProcessor: MonoDownmixAudioProcessor,
    private val clipGuardProcessor: ClipGuardAudioProcessor,
    private val replayGainProcessor: ReplayGainAudioProcessor,
    private val eqRepository: RealAutoEqRepository,
    private val audioOutputObserver: AudioOutputObserver,
) {

    private val eqScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val configMutex = Mutex()
    private val sessionLock = Any()
    private var eqEngine: EQEngine? = null
    private var openedExternalSessionId: Int = NO_SESSION_ID
    private var externalHandoffCheckJob: Job? = null
    private var supportRecheckJob: Job? = null
    private var supportRecheckAttempts: Int = 0
    private var backgroundAutoEqSyncJob: Job? = null
    @Volatile
    private var pendingDevice: AudioDevice? = null

    private val _bandCapabilities = MutableStateFlow(EqBandCapabilities.Empty)

    val equalizerSettings: StateFlow<EqualizerSettings> =
        combine(
            audioOutputObserver.bitPerfectState,
            context.eqDataStore.data,
            _bandCapabilities
        ) { bitPerfectState, prefs, bandCapabilities ->
            buildEqualizerSettings(bitPerfectState, prefs, bandCapabilities)
        }
            .stateIn(eqScope, SharingStarted.Eagerly, EqualizerSettings.Unspecified)

    val soundSettings: StateFlow<SoundSettings> = context.eqDataStore.data
        .map { prefs -> buildSoundSettings(prefs) }
        .stateIn(eqScope, SharingStarted.Eagerly, SoundSettings.Unspecified)

    val knownAudioDevices: StateFlow<List<KnownAudioDevice>> = context.eqDataStore.data
        .map { prefs ->
            prefs[Keys.KNOWN_AUDIO_DEVICES]?.let { raw ->
                runCatching { Json.decodeFromString<List<KnownAudioDevice>>(raw) }.getOrNull()
            }.orEmpty()
        }
        .stateIn(eqScope, SharingStarted.Eagerly, emptyList())

    val deviceAudioSettings: StateFlow<Map<String, DeviceAudioProfileSettings>> = context.eqDataStore.data
        .map { prefs ->
            prefs[Keys.DEVICE_AUDIO_SETTINGS]?.let { raw ->
                runCatching {
                    deviceProfileJson.decodeFromString<List<DeviceAudioProfileSettings>>(raw)
                        .associateBy { it.deviceKey }
                }.getOrNull()
            }.orEmpty()
        }
        .stateIn(eqScope, SharingStarted.Eagerly, emptyMap())

    val autoSwitchDeviceProfiles: StateFlow<Boolean> = context.eqDataStore.data
        .map { prefs -> prefs[Keys.AUTO_SWITCH_DEVICE_PROFILES] ?: true }
        .stateIn(eqScope, SharingStarted.Eagerly, true)

    val currentReplayGainDb: Float
        get() = replayGainProcessor.gain

    val activeCrossfeedMode: CrossfeedMode
        get() = crossfeedProcessor.mode

    /**
     * Sound settings the player must apply right now. While the user is dragging a slider,
     * this returns the in-memory preview; otherwise it mirrors the persisted [soundSettings].
     */
    private val _liveSoundPreview = MutableStateFlow<SoundSettings?>(null)
    val liveSoundSettings: StateFlow<SoundSettings> =
        combine(soundSettings, _liveSoundPreview) { persisted, live -> live ?: persisted }
            .stateIn(eqScope, SharingStarted.Eagerly, SoundSettings.Unspecified)

    @Volatile
    var eqSession = EqSession(SessionType.Internal, NO_SESSION_ID, false)
        private set

    init {
        equalizerSettings.map { it.eqState }
            .filterNot { it == EqState.Unspecified }
            .distinctUntilChanged()
            .onEach { newState ->
                val deviceToApply = synchronized(sessionLock) {
                    syncSessionAndEngineLocked(
                        sessionId = eqSession.id,
                        isActive = eqSession.active,
                        eqState = newState
                    )
                }
                if (deviceToApply != null) {
                    setCurrentDevice(deviceToApply)
                }
            }
            .launchIn(eqScope)

        combine(
            liveSoundSettings.map { it.balance },
            audioOutputObserver.bitPerfectState.map { it.isActive }.distinctUntilChanged()
        ) { balanceState, bitPerfectActive ->
            if (bitPerfectActive) {
                balanceProcessor.setBalance(1f, 1f)
            } else {
                balanceProcessor.setBalance(balanceState.left, balanceState.right)
            }
        }
            .flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        combine(
            soundSettings.map { it.crossfeed }.distinctUntilChanged(),
            audioOutputObserver.bitPerfectState.map { it.isActive }.distinctUntilChanged()
        ) { crossfeedMode, bitPerfectActive ->
            crossfeedProcessor.setMode(if (bitPerfectActive) CrossfeedMode.Off else crossfeedMode)
        }
            .flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        combine(
            soundSettings.map { it.monoDownmix }.distinctUntilChanged(),
            audioOutputObserver.bitPerfectState.map { it.isActive }.distinctUntilChanged()
        ) { monoEnabled, bitPerfectActive ->
            monoDownmixProcessor.setEnabled(!bitPerfectActive && monoEnabled)
        }
            .flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        combine(
            soundSettings.map { it.clipGuard }.distinctUntilChanged(),
            audioOutputObserver.bitPerfectState.map { it.isActive }.distinctUntilChanged()
        ) { clipGuardEnabled, bitPerfectActive ->
            clipGuardProcessor.setEnabled(!bitPerfectActive && clipGuardEnabled)
        }
            .flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        combine(
            soundSettings.map { it.replayGain }.filterNot { it == ReplayGainState.Unspecified },
            audioOutputObserver.bitPerfectState.map { it.isActive }.distinctUntilChanged()
        ) { state, bitPerfectActive ->
            if (!bitPerfectActive && state.mode.isOn) {
                replayGainProcessor.mode = state.mode
                replayGainProcessor.preAmpGain = state.preamp
                replayGainProcessor.preAmpGainWithoutTag = state.preampWithoutGain
            } else {
                replayGainProcessor.mode = ReplayGainMode.Off
                replayGainProcessor.preAmpGain = 0f
                replayGainProcessor.preAmpGainWithoutTag = 0f
            }
        }
            .flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        soundSettings.map { it.bitPerfect }
            .distinctUntilChanged()
            .debounce(100.milliseconds)
            .onEach { bitPerfectEnabled ->
                audioOutputObserver.setBitPerfectEnabled(bitPerfectEnabled)
            }
            .flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        audioOutputObserver.audioDevice
            .onEach { setCurrentDevice(it) }
            .flowOn(IO)
            .launchIn(eqScope)

        initializeEqualizerInBackground()
    }

    fun initializeEqualizerInBackground() {
        eqScope.launch {
            initializeEqualizer()
        }
    }

    fun syncAutoEqDatabaseInBackground() {
        if (backgroundAutoEqSyncJob?.isActive == true) {
            return
        }
        backgroundAutoEqSyncJob = eqScope.launch(IO) {
            runCatching {
                if (getRemoteAutoEqProfilesCount() == 0) {
                    syncAutoEqDatabase().collect()
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Background AutoEq database sync failed", e)
            }
        }
    }

    @SuppressLint("NewApi")
    suspend fun initializeEqualizer(
        engineMode: EqEngineMode? = null
    ) = withContext(NonCancellable + IO) {
        configMutex.withLock {
            val availableEffectTypes = queryAvailableEffectTypes()
            var shouldRetryQuery = false
            try {
                context.eqDataStore.edit { prefs ->
                    val resolved = applyEqualizerInitialization(
                        prefs = prefs,
                        requestedEngineMode = engineMode,
                        availableEffectTypes = availableEffectTypes,
                        previousEqSupported = prefs[Keys.EQ_SUPPORTED] ?: false,
                        previousVirtualizerSupported = prefs[Keys.VIRTUALIZER_SUPPORTED] ?: false,
                        previousBassBoostSupported = prefs[Keys.BASS_BOOST_SUPPORTED] ?: false,
                        previousLoudnessSupported = prefs[Keys.LOUDNESS_SUPPORTED] ?: false,
                        forceResetProfiles = false
                    )
                    shouldRetryQuery = !resolved.hasQueriedEffects && !resolved.eqSupported
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "The EQ couldn't be initialized. Maybe audio effects aren't available on this device?", e)
            }
            if (shouldRetryQuery) {
                scheduleSupportRecheck()
            } else {
                supportRecheckAttempts = 0
            }
        }
    }

    private suspend fun queryAvailableEffectTypes(): Set<UUID> {
        for (attempt in EFFECT_QUERY_RETRY_DELAYS_MS.indices) {
            val retryDelayMs = EFFECT_QUERY_RETRY_DELAYS_MS[attempt]
            if (retryDelayMs > 0L) {
                delay(retryDelayMs.milliseconds)
            }
            val effects = try {
                AudioEffect.queryEffects()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "AudioEffect.queryEffects() failed on attempt ${attempt + 1}", e)
                null
            }
            if (!effects.isNullOrEmpty()) {
                return effects.mapTo(HashSet(effects.size)) { it.type }
            }
        }
        return emptySet()
    }

    private fun scheduleSupportRecheck() {
        if ((supportRecheckJob?.isActive == true) || (supportRecheckAttempts >= MAX_SUPPORT_RECHECK_ATTEMPTS)) {
            return
        }
        supportRecheckAttempts++
        supportRecheckJob = eqScope.launch {
            delay(SUPPORT_RECHECK_DELAY_MS.milliseconds)
            if (!equalizerSettings.value.eqState.supported) {
                initializeEqualizer()
            }
        }
    }

    private fun applyEqualizerInitialization(
        prefs: MutablePreferences,
        requestedEngineMode: EqEngineMode?,
        availableEffectTypes: Set<UUID>,
        previousEqSupported: Boolean,
        previousVirtualizerSupported: Boolean,
        previousBassBoostSupported: Boolean,
        previousLoudnessSupported: Boolean,
        forceResetProfiles: Boolean
    ): ResolvedEqualizerSupport {
        val persistedMode = prefs[Keys.EQ_ENGINE_MODE]?.toEnum<EqEngineMode>()
        val resolved = resolveEqualizerSupport(
            requestedEngineMode = requestedEngineMode,
            persistedEngineMode = persistedMode,
            availableEffectTypes = availableEffectTypes,
            previouslyEqSupported = previousEqSupported,
            previouslyVirtualizerSupported = previousVirtualizerSupported,
            previouslyBassBoostSupported = previousBassBoostSupported,
            previouslyLoudnessSupported = previousLoudnessSupported,
            virtualizerType = AudioEffect.EFFECT_TYPE_VIRTUALIZER,
            bassBoostType = AudioEffect.EFFECT_TYPE_BASS_BOOST,
            loudnessType = AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER
        )

        val eqInitialized = prefs[Keys.EQ_INITIALIZED]
        val engineChanged = persistedMode != null && persistedMode != resolved.engineMode
        if (forceResetProfiles || eqInitialized != true || prefs[Keys.PROFILES].isNullOrBlank() || engineChanged) {
            prefs[Keys.EQ_ENGINE_MODE] = resolved.engineMode.ordinal
            prefs[Keys.PROFILES] = Json.encodeToString(
                getProfilesByBandCount(resolved.engineMode.defaultBandCount)
            )
            prefs[Keys.EQ_INITIALIZED] = true
        }

        if (resolved.hasQueriedEffects || forceResetProfiles) {
            prefs[Keys.EQ_SUPPORTED] = resolved.eqSupported
            prefs[Keys.VIRTUALIZER_SUPPORTED] = resolved.virtualizerSupported
            prefs[Keys.BASS_BOOST_SUPPORTED] = resolved.bassBoostSupported
            prefs[Keys.LOUDNESS_SUPPORTED] = resolved.loudnessSupported
        }
        return resolved
    }

    fun release() {
        synchronized(sessionLock) {
            externalHandoffCheckJob?.cancel()
            externalHandoffCheckJob = null
            closeExternalSessionLocked()
            releaseEngineLocked()
            eqSession = EqSession(SessionType.Internal, NO_SESSION_ID, false)
        }
    }

    fun isProfileNameAvailable(profileName: String): Boolean {
        return equalizerSettings.value.profiles.none { it.name.equals(profileName, ignoreCase = true) }
    }

    fun isAutoEqProfileNameAvailable(profileName: String): Boolean {
        return equalizerSettings.value.autoEqProfiles.none { it.name.equals(profileName, ignoreCase = true) }
    }

    fun getNewExportName(): String = getFormattedFileName("Side-B_EQ", "json")

    fun getEmptyCustomProfile(bandCount: Int): EqProfile {
        return EqProfile(EqProfile.CUSTOM_PROFILE_NAME, FloatArray(bandCount), isCustom = true)
    }

    fun getNewProfileFromCustom(
        profileName: String,
        associatedDevices: Set<AudioDeviceType>,
        associatedDeviceKeys: Set<String> = emptySet()
    ): EqProfile {
        return equalizerSettings.value.customProfile.copy(
            name = profileName,
            associations = associatedDevices,
            associatedDeviceKeys = associatedDeviceKeys,
            isCustom = false,
            isAutoEq = false
        )
    }

    suspend fun editProfile(
        profile: EqProfile,
        newName: String,
        newAssociations: Set<AudioDeviceType>,
        newDeviceKeys: Set<String> = profile.associatedDeviceKeys
    ): Boolean {
        val trimmedName = newName.trim()
        if (trimmedName.isEmpty()) return false

        val currentProfiles = equalizerSettings.value.profiles
        if (profile.name != trimmedName &&
            currentProfiles.any { it.name.equals(trimmedName, ignoreCase = true) }) {
            return false
        }

        val targetIndex = currentProfiles.indexOfFirst { it.name == profile.name }
        if (targetIndex == -1) return false

        val newProfiles = currentProfiles.mapIndexedTo(mutableListOf()) { itemIndex, oldProfile ->
            when {
                itemIndex == targetIndex -> oldProfile.copy(
                    name = trimmedName,
                    associations = newAssociations,
                    associatedDeviceKeys = newDeviceKeys
                )
                else -> {
                    val conflictingTypes = oldProfile.associations.intersect(newAssociations)
                    val conflictingKeys = oldProfile.associatedDeviceKeys.intersect(newDeviceKeys)
                    if (conflictingTypes.isNotEmpty() || conflictingKeys.isNotEmpty()) {
                        oldProfile.copy(
                            associations = oldProfile.associations - conflictingTypes,
                            associatedDeviceKeys = oldProfile.associatedDeviceKeys - conflictingKeys
                        )
                    } else {
                        oldProfile
                    }
                }
            }
        }

        setEqualizerProfiles(newProfiles)
        if (profile == equalizerSettings.value.currentProfile) {
            setCurrentProfile(newProfiles[targetIndex])
        }
        return true
    }

    suspend fun bindProfileToDevice(profile: EqProfile, device: AudioDevice): Boolean {
        val deviceKey = device.specificDeviceKey ?: return false
        if (profile.isCustom) return false
        recordKnownDevice(device)
        val updatedKeys = profile.associatedDeviceKeys + deviceKey
        return editProfile(profile, profile.name, profile.associations, updatedKeys)
    }

    suspend fun unbindDeviceFromAllProfiles(deviceKey: String) {
        val currentProfiles = equalizerSettings.value.profiles
        val updatedProfiles = currentProfiles.map { profile ->
            if (deviceKey in profile.associatedDeviceKeys) {
                profile.copy(associatedDeviceKeys = profile.associatedDeviceKeys - deviceKey)
            } else {
                profile
            }
        }
        setEqualizerProfiles(updatedProfiles)
        val current = equalizerSettings.value.currentProfile
        if (deviceKey in current.associatedDeviceKeys) {
            setCurrentProfile(current.copy(associatedDeviceKeys = current.associatedDeviceKeys - deviceKey))
        }
    }

    suspend fun saveDeviceAudioSettings(
        device: AudioDevice,
        preferredVolume: Float?,
        bitPerfectEnabled: Boolean?
    ) {
        val target = device.toProfileTarget(context) ?: return
        val existing = deviceAudioSettings.value[target.key]
        saveDeviceAudioProfile(
            device = device,
            settings = DeviceAudioProfileSettings(
                deviceKey = target.key,
                deviceName = target.name,
                deviceType = target.type,
                preferredVolume = preferredVolume,
                maxVolumeCap = existing?.maxVolumeCap,
                bitPerfectEnabled = bitPerfectEnabled,
                replayGainMode = existing?.replayGainMode,
                balanceCenter = existing?.balanceCenter,
                crossfeedMode = existing?.crossfeedMode,
                skipSilenceEnabled = existing?.skipSilenceEnabled,
                monoDownmixEnabled = existing?.monoDownmixEnabled,
                clipGuardEnabled = existing?.clipGuardEnabled
            )
        )
    }

    suspend fun saveDeviceAudioProfile(
        device: AudioDevice,
        settings: DeviceAudioProfileSettings
    ) {
        recordKnownDevice(device)
        val current = deviceAudioSettings.value.toMutableMap()
        if (!settings.hasAnySetting) {
            current.remove(settings.deviceKey)
        } else {
            current[settings.deviceKey] = settings
        }
        context.eqDataStore.edit { prefs ->
            prefs[Keys.DEVICE_AUDIO_SETTINGS] = deviceProfileJson.encodeToString(current.values.toList())
        }
        // Enforce volume cap immediately if editing the currently connected device.
        if (device.profileKey == audioOutputObserver.audioDevice.value.profileKey) {
            settings.maxVolumeCap?.let { cap ->
                if (soundSettings.value.volume.currentVolume > cap) {
                    setVolume(cap, apply = true)
                }
            }
        }
    }

    suspend fun captureCurrentSoundProfileForDevice(
        device: AudioDevice,
        maxVolumeCap: Float? = null
    ) {
        val target = device.toProfileTarget(context) ?: return
        val sound = soundSettings.value
        val existing = deviceAudioSettings.value[target.key]
        val cap = maxVolumeCap ?: existing?.maxVolumeCap
        val clampedVolume = if (cap != null) {
            sound.volume.currentVolume.coerceAtMost(cap)
        } else {
            sound.volume.currentVolume
        }
        saveDeviceAudioProfile(
            device = device,
            settings = DeviceAudioProfileSettings(
                deviceKey = target.key,
                deviceName = target.name,
                deviceType = target.type,
                preferredVolume = clampedVolume,
                maxVolumeCap = cap,
                bitPerfectEnabled = if (device.type == AudioDeviceType.UsbDevice ||
                    device.type == AudioDeviceType.UsbHeadset
                ) sound.bitPerfect else existing?.bitPerfectEnabled,
                replayGainMode = sound.replayGain.mode,
                balanceCenter = sound.balance.center,
                crossfeedMode = sound.crossfeed,
                skipSilenceEnabled = sound.skipSilence,
                monoDownmixEnabled = sound.monoDownmix,
                clipGuardEnabled = sound.clipGuard
            )
        )
    }

    suspend fun clearDeviceAudioSettings(deviceKey: String) {
        val current = deviceAudioSettings.value.toMutableMap()
        if (current.remove(deviceKey) != null) {
            context.eqDataStore.edit { prefs ->
                prefs[Keys.DEVICE_AUDIO_SETTINGS] = deviceProfileJson.encodeToString(current.values.toList())
            }
        }
    }

    suspend fun setAutoSwitchDeviceProfiles(enabled: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.AUTO_SWITCH_DEVICE_PROFILES] = enabled
        }
    }

    fun activeDeviceVolumeCap(): Float? {
        if (!autoSwitchDeviceProfiles.value) return null
        val key = audioOutputObserver.audioDevice.value.profileKey ?: return null
        return deviceAudioSettings.value[key]?.maxVolumeCap
    }

    private suspend fun recordKnownDevice(device: AudioDevice) {
        val known = device.toKnownDevice(context) ?: return
        val existing = knownAudioDevices.value
        val existingMatch = existing.firstOrNull { it.key == known.key }
        if (existingMatch != null && existingMatch.name == known.name && existingMatch.type == known.type) {
            return
        }
        val updated = (listOf(known) + existing.filterNot { it.key == known.key }).take(25)
        context.eqDataStore.edit { prefs ->
            prefs[Keys.KNOWN_AUDIO_DEVICES] = Json.encodeToString(updated)
        }
    }

    suspend fun addProfile(profile: EqProfile, allowReplace: Boolean, useProfile: Boolean): Boolean {
        if (!profile.isValid) return false

        val currentProfiles = equalizerSettings.value.profiles.toMutableList()
        val index = currentProfiles.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
        if (index != -1) {
            if (allowReplace) {
                currentProfiles[index] = profile
                setEqualizerProfiles(currentProfiles)
                if (useProfile) {
                    setCurrentProfile(profile)
                }
                return true
            }
            return false
        }

        currentProfiles.add(profile)
        setEqualizerProfiles(currentProfiles)
        if (useProfile) {
            setCurrentProfile(profile)
        }
        return true
    }

    suspend fun removeProfile(profile: EqProfile): Boolean {
        val currentProfiles = equalizerSettings.value.profiles.toMutableList()
        val removed = currentProfiles.removeIf { it.name.trim().equals(profile.name.trim(), ignoreCase = true) }
        if (!removed) return false

        setEqualizerProfiles(currentProfiles)
        if (profile == equalizerSettings.value.currentProfile ||
            profile.name.trim().equals(equalizerSettings.value.currentProfile.name.trim(), ignoreCase = true)) {
            setCurrentProfile(equalizerSettings.value.customProfile)
        }

        if (profile.isAutoEq) {
            val currentAutoEqProfiles = equalizerSettings.value.autoEqProfiles.toMutableList()
            currentAutoEqProfiles.removeIf { it.name.trim().equals(profile.name.trim(), ignoreCase = true) }
            setAutoEqProfiles(currentAutoEqProfiles)
        }
        return true
    }

    suspend fun deleteAutoEqProfile(profile: AutoEqProfile): Boolean {
        val currentAutoEqProfiles = equalizerSettings.value.autoEqProfiles.toMutableList()
        val removed = currentAutoEqProfiles.removeIf {
            it.name.trim().equals(profile.name.trim(), ignoreCase = true)
        }

        val currentProfiles = equalizerSettings.value.profiles.toMutableList()
        val removedFromProfiles = currentProfiles.removeIf {
            it.isAutoEq && it.name.trim().equals(profile.name.trim(), ignoreCase = true)
        }

        if (!removed && !removedFromProfiles) return false

        if (removed) {
            setAutoEqProfiles(currentAutoEqProfiles)
        }
        if (removedFromProfiles) {
            setEqualizerProfiles(currentProfiles)
        }

        if (profile.name.trim().equals(equalizerSettings.value.currentProfile.name.trim(), ignoreCase = true)) {
            setCurrentProfile(equalizerSettings.value.customProfile)
        }
        return true
    }

    suspend fun importProfiles(toImport: List<EqProfile>): Int {
        if (toImport.isEmpty()) return 0

        val currentProfiles = equalizerSettings.value.profiles.toMutableList()
        val bandCapabilities = equalizerSettings.value.bandCapabilities

        var imported = 0
        for (profile in toImport) {
            if (!profile.isValid ||
                profile.isCustom ||
                !bandCapabilities.isBandCountSupported(profile.numberOfBands)) {
                continue
            }
            val existingIndex = currentProfiles.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
            if (existingIndex >= 0) {
                currentProfiles[existingIndex] = profile
                imported++
            } else {
                currentProfiles.add(profile)
                imported++
            }
        }
        if (imported > 0) {
            setEqualizerProfiles(currentProfiles)
        }
        return imported
    }

    suspend fun importAutoEqProfile(
        profile: AutoEqProfile,
        suggestedName: String,
        allowReplace: Boolean
    ): Boolean {
        val trimmedName = suggestedName.trim()
        val actualProfile = if (profile.name.trim() == trimmedName) {
            profile
        } else {
            profile.copy(name = trimmedName)
        }
        if (actualProfile.name.isNotEmpty() && actualProfile.points.isNotEmpty()) {
            val autoEqProfiles = this.equalizerSettings.value.autoEqProfiles.toMutableList()

            val existingIndex = autoEqProfiles.indexOfFirst {
                it.name.trim().equals(actualProfile.name, ignoreCase = true)
            }
            if (existingIndex != -1) {
                if (allowReplace) {
                    autoEqProfiles[existingIndex] = actualProfile
                    setAutoEqProfiles(autoEqProfiles)
                } else {
                    return false
                }
            } else {
                autoEqProfiles.add(actualProfile)
            }
            setAutoEqProfiles(autoEqProfiles)

            val currentBandCount = equalizerSettings.value.eqState.preferredBandCount
            val bandCapabilities = equalizerSettings.value.bandCapabilities
            if (bandCapabilities.isBandCountSupported(currentBandCount)) {
                val frequencies = bandCapabilities.getFrequencies(currentBandCount)
                val eqProfile = EqProfile(
                    name = actualProfile.name,
                    levels = actualProfile.getBandGains(frequencies, bandCapabilities.bandRange),
                    isCustom = false,
                    isAutoEq = true
                )
                val currentProfiles = equalizerSettings.value.profiles.toMutableList()
                val existingProfileIndex = currentProfiles.indexOfFirst { it.name.equals(eqProfile.name, ignoreCase = true) }
                if (existingProfileIndex >= 0) {
                    currentProfiles[existingProfileIndex] = eqProfile
                } else {
                    currentProfiles.add(eqProfile)
                }
                setEqualizerProfiles(currentProfiles)
            }

            return true
        }
        return false
    }

    private suspend fun setEqualizerProfiles(profiles: List<EqProfile>) {
        context.eqDataStore.edit {
            it[Keys.PROFILES] = Json.encodeToString(profiles)
        }
    }

    private suspend fun setAutoEqProfiles(profiles: List<AutoEqProfile>) {
        context.eqDataStore.edit {
            it[Keys.AUTO_EQ_PROFILES] = Json.encodeToString(profiles)
        }
    }

    suspend fun setCurrentProfile(eqProfile: EqProfile) {
        val targetBandCount = equalizerSettings.value.eqState.preferredBandCount
        if (eqProfile.numberOfBands != targetBandCount &&
            equalizerSettings.value.bandCapabilities.isBandCountSupported(eqProfile.numberOfBands) &&
            setBandCount(eqProfile.numberOfBands, eqProfile)
        ) {
            return
        }

        val adaptedProfile = if (eqProfile.numberOfBands == targetBandCount) {
            eqProfile
        } else {
            eqProfile.adaptToBandCount(targetBandCount)
        }

        val serializedProfile = Json.encodeToString(adaptedProfile)
        context.eqDataStore.edit {
            it[Keys.PROFILE] = serializedProfile
            if (adaptedProfile.isCustom) {
                it[Keys.CUSTOM_PROFILE] = serializedProfile
            }
        }
        applyChangesToEngine(profile = adaptedProfile)
    }

    suspend fun setCustomProfileBandGain(band: Int, gainInDb: Float) {
        val customProfile = equalizerSettings.value.customProfile
        val targetBandCount = equalizerSettings.value.eqState.preferredBandCount
        val adaptedProfile = customProfile.adaptToBandCount(targetBandCount)
        val levels = adaptedProfile.levels.copyOf()
        if (band in levels.indices) {
            levels[band] = gainInDb
        }
        val newCustomProfile = adaptedProfile.copy(
            name = EqProfile.CUSTOM_PROFILE_NAME,
            levels = levels,
            isAutoEq = false,
            isCustom = true
        )
        setCustomProfile(newCustomProfile, fromUser = true)
    }

    suspend fun flattenEqualizerBands() {
        val customProfile = equalizerSettings.value.customProfile
        val targetBandCount = equalizerSettings.value.eqState.preferredBandCount
        val adaptedProfile = customProfile.adaptToBandCount(targetBandCount)
        val levels = FloatArray(adaptedProfile.levels.size)
        val flatProfile = adaptedProfile.copy(
            name = EqProfile.CUSTOM_PROFILE_NAME,
            levels = levels,
            isAutoEq = false,
            isCustom = true
        )
        setCustomProfile(flatProfile, fromUser = true)
    }

    private suspend fun setCustomProfile(profile: EqProfile, fromUser: Boolean) {
        val targetBandCount = equalizerSettings.value.eqState.preferredBandCount
        val adaptedProfile = profile.adaptToBandCount(targetBandCount).copy(isCustom = true)
        val serializedProfile = Json.encodeToString(adaptedProfile)
        context.eqDataStore.edit {
            it[Keys.CUSTOM_PROFILE] = serializedProfile
            if (fromUser) {
                it[Keys.PROFILE] = serializedProfile
            }
        }
        if (fromUser) {
            applyChangesToEngine(profile = adaptedProfile)
        }
    }

    fun setSessionId(audioSessionId: Int, eqState: EqState = this.equalizerSettings.value.eqState) {
        val normalizedSessionId = if (audioSessionId > 0) audioSessionId else NO_SESSION_ID
        val deviceToApply = synchronized(sessionLock) {
            syncSessionAndEngineLocked(
                sessionId = normalizedSessionId,
                isActive = eqSession.active,
                eqState = eqState
            )
        }
        if (normalizedSessionId != NO_SESSION_ID && !eqState.supported) {
            initializeEqualizerInBackground()
        }
        if (deviceToApply != null) {
            eqScope.launch(IO) {
                setCurrentDevice(deviceToApply)
            }
        }
    }

    fun setSessionIsActive(isActive: Boolean, eqState: EqState = this.equalizerSettings.value.eqState) {
        val deviceToApply = synchronized(sessionLock) {
            syncSessionAndEngineLocked(
                sessionId = eqSession.id,
                isActive = isActive,
                eqState = eqState
            )
        }
        if (deviceToApply != null) {
            eqScope.launch(IO) {
                setCurrentDevice(deviceToApply)
            }
        }
    }

    private fun syncSessionAndEngineLocked(
        sessionId: Int,
        isActive: Boolean,
        eqState: EqState,
        profileOverride: EqProfile? = null
    ): AudioDevice? {
        if (eqSession.id != sessionId) {
            externalHandoffCheckJob?.cancel()
            externalHandoffCheckJob = null
        }

        if (eqState == EqState.Unspecified) {
            eqSession = eqSession.copy(id = sessionId, active = isActive)
            if (sessionId == NO_SESSION_ID) {
                externalHandoffCheckJob?.cancel()
                externalHandoffCheckJob = null
                closeExternalSessionLocked()
                releaseEngineLocked()
            }
            return null
        }

        eqSession = EqSession(
            type = if (eqState.isUsable) SessionType.Internal else SessionType.External,
            id = sessionId,
            active = isActive
        )

        publishBandCapabilitiesLocked(sessionId, eqState)

        if (sessionId == NO_SESSION_ID || eqState.isDisabledByReason) {
            externalHandoffCheckJob?.cancel()
            externalHandoffCheckJob = null
            closeExternalSessionLocked()
            releaseEngineLocked()
            return pendingDevice?.takeIf { eqState.supported }
        }

        if (eqState.isUsable) {
            val closedExternal = closeExternalSessionLocked()
            val engine = eqEngine
            if (shouldCreateEqEngine(
                    sessionId = sessionId,
                    eqState = eqState,
                    isSessionActive = isActive,
                    currentEngineSessionId = engine?.sessionId,
                    currentEngineMode = engine?.engineMode,
                    currentEngineBandCount = engine?.bandCount,
                    currentEngineReady = engine?.isReady == true,
                    currentEngineHasControl = engine?.hasControl == true
                )
            ) {
                recreateEngineLocked(sessionId, eqState)
            }

            if (isActive) {
                applyEngineWithRecoveryLocked(
                    sessionId = sessionId,
                    state = eqState,
                    profile = profileOverride ?: equalizerSettings.value.currentProfile
                )
                if (closedExternal) {
                    scheduleExternalHandoffCheckLocked(sessionId)
                }
            } else {
                externalHandoffCheckJob?.cancel()
                externalHandoffCheckJob = null
                disableEngineLocked(eqEngine)
            }
        } else {
            externalHandoffCheckJob?.cancel()
            externalHandoffCheckJob = null
            releaseEngineLocked()
            if (isActive) {
                openExternalSessionLocked(sessionId)
            } else {
                closeExternalSessionLocked()
            }
        }

        return pendingDevice?.takeIf { eqState.supported }
    }

    private fun publishBandCapabilitiesLocked(sessionId: Int, eqState: EqState) {
        if (eqState == EqState.Unspecified || !eqState.supported) {
            return
        }
        when (eqState.engineMode) {
            EqEngineMode.DynamicsProcessing -> {
                if (_bandCapabilities.value != DynamicsProcessingEngine.BAND_CAPABILITIES) {
                    setBandCapabilities(DynamicsProcessingEngine.BAND_CAPABILITIES)
                }
            }

            EqEngineMode.Basic -> {
                if (_bandCapabilities.value == EqBandCapabilities.Empty) {
                    val activeBasicEngine = eqEngine?.takeIf {
                        it.isReady && it.engineMode == EqEngineMode.Basic
                    }
                    if (activeBasicEngine != null) {
                        setBandCapabilities(activeBasicEngine.bandCapabilities)
                    } else if (sessionId != NO_SESSION_ID && !eqState.isDisabledByReason && !eqState.isUsable) {
                        runCatching {
                            val probe = BasicEQEngine(sessionId)
                            try {
                                if (probe.isReady) {
                                    setBandCapabilities(probe.bandCapabilities)
                                }
                            } finally {
                                probe.release()
                            }
                        }.onFailure {
                            Log.w(TAG, "Failed to probe Basic EQ capabilities", it)
                        }
                    }
                }
            }
        }
    }

    private fun openExternalSessionLocked(sessionId: Int) {
        if (sessionId == NO_SESSION_ID || openedExternalSessionId == sessionId) {
            return
        }
        closeExternalSessionLocked()
        val intent = Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
            .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
            .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        context.sendBroadcast(intent)
        openedExternalSessionId = sessionId
    }

    private fun closeExternalSessionLocked(): Boolean {
        val sessionToClose = openedExternalSessionId
        if (sessionToClose == NO_SESSION_ID) {
            return false
        }
        val intent = Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
            .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionToClose)
        context.sendBroadcast(intent)
        openedExternalSessionId = NO_SESSION_ID
        return true
    }

    private fun scheduleExternalHandoffCheckLocked(sessionId: Int) {
        externalHandoffCheckJob?.cancel()
        externalHandoffCheckJob = eqScope.launch {
            delay(EXTERNAL_HANDOFF_CHECK_DELAY_MS.milliseconds)
            synchronized(sessionLock) {
                val currentState = equalizerSettings.value.eqState
                if (!eqSession.active || eqSession.id != sessionId || !currentState.isUsable) {
                    return@synchronized
                }
                val engine = eqEngine
                if (engine == null || !engine.isReady || !engine.hasControl || !engine.isEnabled) {
                    Log.w(
                        TAG,
                        "EQ engine lost control after closing external session $sessionId; recreating"
                    )
                    recreateEngineLocked(sessionId, currentState)
                    applyEngineWithRecoveryLocked(sessionId = sessionId, state = currentState)
                }
            }
        }
    }

    private fun recreateEngineLocked(sessionId: Int, eqState: EqState) {
        releaseEngineLocked()
        val resolvedBandCount = eqState.preferredBandCount.takeIf { it > 0 }
            ?: eqState.engineMode.defaultBandCount
        eqEngine = createEngine(
            mode = eqState.engineMode,
            sessionId = sessionId,
            bandCount = resolvedBandCount
        )
    }

    private fun releaseEngineLocked() {
        eqEngine?.release()
        eqEngine = null
    }

    suspend fun setEqualizerState(state: EqState, newProfile: EqProfile? = null) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = state.enabled
            prefs[Keys.EQ_ENGINE_MODE] = state.engineMode.ordinal
            prefs[Keys.EQ_BAND_COUNT] = state.preferredBandCount
            prefs[Keys.EQ_PRO_MODE_ENABLED] = state.proMode
            if (newProfile != null) {
                val serializedProfile = Json.encodeToString(newProfile)
                prefs[Keys.PROFILE] = serializedProfile
                if (newProfile.isCustom) {
                    prefs[Keys.CUSTOM_PROFILE] = serializedProfile
                }
            }
        }
        val deviceToApply = synchronized(sessionLock) {
            syncSessionAndEngineLocked(
                sessionId = eqSession.id,
                isActive = eqSession.active,
                eqState = state,
                profileOverride = newProfile
            )
        }
        if (deviceToApply != null) {
            setCurrentDevice(deviceToApply)
        }
    }

    suspend fun setProMode(proModeEnabled: Boolean) {
        val currentSettings = equalizerSettings.value
        val currentState = currentSettings.eqState
        if (!proModeEnabled) {
            val newBandCount = minOf(
                currentState.preferredBandCount,
                currentSettings.bandCapabilities.maxBandCountInNormalMode
            )
            if (newBandCount != currentState.preferredBandCount &&
                currentSettings.bandCapabilities.hasMultipleBandConfigurations &&
                currentSettings.bandCapabilities.isBandCountSupported(newBandCount)
            ) {
                synchronized(sessionLock) {
                    eqEngine?.let { engine ->
                        if (!engine.setBandCount(newBandCount)) {
                            releaseEngineLocked()
                        }
                    }
                }
                setEqualizerState(
                    state = currentState.copy(
                        proMode = false,
                        preferredBandCount = newBandCount
                    ),
                    newProfile = getEmptyCustomProfile(bandCount = newBandCount)
                )
                return
            }
        }
        setEqualizerState(
            state = currentState.copy(
                proMode = proModeEnabled
            )
        )
    }

    suspend fun setLoudnessGain(state: LoudnessGainState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.LOUDNESS_ENABLED] = state.enabled
            prefs[Keys.LOUDNESS_GAIN] = state.gainInDb
        }
        applyChangesToEngine(loudnessGainState = state)
    }

    suspend fun setBassBoost(state: BassBoostState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.BASS_BOOST_ENABLED] = state.enabled
            prefs[Keys.BASS_BOOST_STRENGTH] = state.strength
        }
        applyChangesToEngine(bassBoostState = state)
    }

    suspend fun setVirtualizer(state: VirtualizerState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.VIRTUALIZER_ENABLED] = state.enabled
            prefs[Keys.VIRTUALIZER_STRENGTH] = state.strength
        }
        applyChangesToEngine(virtualizerState = state)
    }

    suspend fun setBandCount(
        bandCount: Int,
        profileAfterChange: EqProfile = getEmptyCustomProfile(bandCount = bandCount)
    ): Boolean {
        if (equalizerSettings.value.eqState.preferredBandCount == bandCount)
            return false

        val bandCapabilities = equalizerSettings.value.bandCapabilities
        if (bandCapabilities.hasMultipleBandConfigurations &&
            bandCapabilities.isBandCountSupported(bandCount)
        ) {
            synchronized(sessionLock) {
                eqEngine?.let { engine ->
                    if (!engine.setBandCount(bandCount)) {
                        releaseEngineLocked()
                    }
                }
            }
            setEqualizerState(
                state = equalizerSettings.value.eqState.copy(preferredBandCount = bandCount),
                newProfile = profileAfterChange
            )
            return true
        }
        return false
    }

    suspend fun setEnableBitPerfect(bitPerfect: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.BIT_PERFECT] = bitPerfect
        }
    }

    suspend fun setEnableAudioOffload(audioOffload: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.AUDIO_OFFLOAD] = audioOffload
        }
    }

    suspend fun setEnableAudioFloatOutput(audioFloatOutput: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.AUDIO_FLOAT_OUTPUT] = audioFloatOutput
        }
    }

    suspend fun setEnableSkipSilence(skipSilence: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.SKIP_SILENCE] = skipSilence
        }
    }

    suspend fun setCrossfeedMode(mode: CrossfeedMode) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.CROSSFEED_MODE] = mode.name
        }
    }

    suspend fun setEnableMonoDownmix(enabled: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.MONO_DOWNMIX] = enabled
        }
    }

    suspend fun setEnableClipGuard(enabled: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.CLIP_GUARD] = enabled
        }
    }

    suspend fun setVolume(volume: Float, apply: Boolean) {
        val cap = activeDeviceVolumeCap()
        val effectiveVolume = if (cap != null) volume.coerceIn(MIN_VOLUME, cap) else volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        if (apply) {
            context.eqDataStore.edit { prefs ->
                prefs[Keys.VOLUME] = effectiveVolume
            }
            clearLiveSoundPreview()
        } else {
            _liveSoundPreview.value = soundSettings.value.copy(
                volume = soundSettings.value.volume.copy(currentVolume = effectiveVolume)
            )
        }
    }

    suspend fun setBalance(balance: BalanceState, apply: Boolean) {
        if (apply) {
            context.eqDataStore.edit { prefs ->
                prefs[Keys.CENTER_BALANCE] = balance.center
            }
            clearLiveSoundPreview()
        } else {
            _liveSoundPreview.value = soundSettings.value.copy(
                balance = soundSettings.value.balance.copy(center = balance.center)
            )
        }
    }

    suspend fun setTempo(tempo: TempoState, apply: Boolean) {
        if (apply) {
            context.eqDataStore.edit { prefs ->
                prefs[Keys.SPEED] = tempo.speed
                prefs[Keys.PITCH] = tempo.pitch
                prefs[Keys.IS_FIXED_PITCH] = tempo.isFixedPitch
            }
            clearLiveSoundPreview()
        } else {
            _liveSoundPreview.value = soundSettings.value.copy(
                tempo = soundSettings.value.tempo.copy(
                    speed = tempo.speed,
                    pitch = tempo.pitch,
                    isFixedPitch = tempo.isFixedPitch
                )
            )
        }
    }

    suspend fun setReplayGain(replayGain: ReplayGainState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.REPLAYGAIN_PREAMP] = replayGain.preamp
            prefs[Keys.REPLAYGAIN_PREAMP_WITHOUT_GAIN] = replayGain.preampWithoutGain
            prefs[Keys.REPLAYGAIN_MODE] = replayGain.mode.name
        }
    }

    fun clearLiveSoundPreview() {
        _liveSoundPreview.value = null
    }

    suspend fun setCompressor(state: CompressorState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.COMPRESSOR_ENABLED] = state.enabled
            prefs[Keys.COMPRESSOR_ATTACK] = state.attackTimeMs
            prefs[Keys.COMPRESSOR_RELEASE] = state.releaseTimeMs
            prefs[Keys.COMPRESSOR_KNEE] = state.kneeWidth
            prefs[Keys.COMPRESSOR_NOISE_GATE] = state.noiseGateThreshold
            prefs[Keys.COMPRESSOR_PRE_GAIN] = state.preGain
            prefs[Keys.COMPRESSOR_POST_GAIN] = state.postGain
            prefs[Keys.COMPRESSOR_RATIO] = state.ratio
            prefs[Keys.COMPRESSOR_EXPANDER_RATIO] = state.expanderRatio
            prefs[Keys.COMPRESSOR_THRESHOLD] = state.threshold
        }
        applyChangesToEngine(compressorState = state)
    }

    suspend fun setLimiter(state: LimiterState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.LIMITER_ENABLED] = state.enabled
            prefs[Keys.LIMITER_ATTACK] = state.attackTimeMs
            prefs[Keys.LIMITER_RELEASE] = state.releaseTimeMs
            prefs[Keys.LIMITER_POST_GAIN] = state.postGain
            prefs[Keys.LIMITER_RATIO] = state.ratio
            prefs[Keys.LIMITER_THRESHOLD] = state.threshold
        }
        applyChangesToEngine(limiterState = state)
    }

    suspend fun setEngineMode(engineMode: EqEngineMode) {
        resetConfigurationWithNewEngineMode(engineMode)
    }

    private fun setBandCapabilities(bandCapabilities: EqBandCapabilities) {
        _bandCapabilities.value = bandCapabilities
    }

    private suspend fun setCurrentDevice(device: AudioDevice) {
        if (device != AudioDevice.Unknown) {
            recordKnownDevice(device)
        }
        val autoSwitch = autoSwitchDeviceProfiles.value
        val deviceKey = device.specificDeviceKey
        val profileKey = device.profileKey
        if (autoSwitch && profileKey != null) {
            val devicePrefs = deviceAudioSettings.value[profileKey]
                ?: deviceKey?.let { deviceAudioSettings.value[it] }
            if (devicePrefs != null) {
                val cap = devicePrefs.maxVolumeCap?.coerceIn(MIN_VOLUME, MAX_VOLUME)
                val targetVolume = when {
                    devicePrefs.preferredVolume != null && cap != null ->
                        devicePrefs.preferredVolume.coerceIn(MIN_VOLUME, cap)
                    devicePrefs.preferredVolume != null ->
                        devicePrefs.preferredVolume.coerceIn(MIN_VOLUME, MAX_VOLUME)
                    cap != null && soundSettings.value.volume.currentVolume > cap ->
                        cap
                    else -> null
                }
                context.eqDataStore.edit { prefs ->
                    targetVolume?.let { prefs[Keys.VOLUME] = it }
                    devicePrefs.bitPerfectEnabled?.let { prefs[Keys.BIT_PERFECT] = it }
                    devicePrefs.replayGainMode?.let { prefs[Keys.REPLAYGAIN_MODE] = it.name }
                    devicePrefs.balanceCenter?.let { prefs[Keys.CENTER_BALANCE] = it.coerceIn(-MAX_VOLUME, MAX_VOLUME) }
                    devicePrefs.crossfeedMode?.let { prefs[Keys.CROSSFEED_MODE] = it.name }
                    devicePrefs.skipSilenceEnabled?.let { prefs[Keys.SKIP_SILENCE] = it }
                    devicePrefs.monoDownmixEnabled?.let { prefs[Keys.MONO_DOWNMIX] = it }
                    devicePrefs.clipGuardEnabled?.let { prefs[Keys.CLIP_GUARD] = it }
                }
                clearLiveSoundPreview()
            }
        }

        if (!autoSwitch) return

        val eqState = equalizerSettings.value.eqState
        if (eqState == EqState.Unspecified || !eqState.supported || device == AudioDevice.Unknown) {
            if (device != AudioDevice.Unknown && !device.isPending) {
                pendingDevice = device.copy(isPending = true)
            }
            return
        }
        this.pendingDevice = null
        val profileBySpecificDevice = deviceKey?.let { key ->
            equalizerSettings.value.profiles.firstOrNull { profile ->
                key in profile.associatedDeviceKeys
            }
        }
        val profileByDeviceType = equalizerSettings.value.profiles.firstOrNull { profile ->
            profile.associations.contains(device.type)
        }
        (profileBySpecificDevice ?: profileByDeviceType)?.let { matchedProfile ->
            setCurrentProfile(matchedProfile)
        }
    }

    suspend fun setAutoEqProfile(profile: AutoEqProfile) {
        val currentBandCount = equalizerSettings.value.eqState.preferredBandCount
        val bandCapabilities = equalizerSettings.value.bandCapabilities
        if (bandCapabilities.isBandCountSupported(currentBandCount)) {
            val frequencies = bandCapabilities.getFrequencies(currentBandCount)
            val eqProfile = EqProfile(
                name = profile.name,
                levels = profile.getBandGains(frequencies, bandCapabilities.bandRange),
                isCustom = false,
                isAutoEq = true
            )

            val currentProfiles = equalizerSettings.value.profiles.toMutableList()
            val existingIndex = currentProfiles.indexOfFirst { it.name.equals(eqProfile.name, ignoreCase = true) }
            if (existingIndex >= 0) {
                currentProfiles[existingIndex] = eqProfile
            } else {
                currentProfiles.add(eqProfile)
            }
            setEqualizerProfiles(currentProfiles)
            setCurrentProfile(eqProfile)
        }
    }

    fun syncAutoEqDatabase() = eqRepository.syncAutoEqDatabase()

    suspend fun getRemoteAutoEqProfilesCount() = eqRepository.getRemoteProfilesCount()

    suspend fun setRemoteAutoEqProfile(entity: AutoEqEntity) = withContext(IO) {
        eqRepository.loadAutoEqProfile(entity)?.let { profile ->
            setAutoEqProfile(profile)
            importAutoEqProfile(
                profile = profile,
                suggestedName = profile.name,
                allowReplace = true
            )
        }
    }

    suspend fun searchAutoEqHeadphones(query: String) = eqRepository.searchHeadphones(query)

    suspend fun parseProfilesFromUri(uri: Uri): Result<List<EqProfile>> = withContext(IO) {
        runCatching {
            val mimeType = context.contentResolver.getType(uri)
            if (mimeType == null || (
                        mimeType != "application/json" &&
                                mimeType != "text/plain" &&
                                !mimeType.startsWith("application/"))) {
                throw IllegalArgumentException("Invalid MIME type: $mimeType")
            }

            val rawJson = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes().decodeToString()
            } ?: throw IllegalStateException("Could not open stream for $uri")
            parseEqProfilesJson(rawJson)
        }
    }

    suspend fun parseAutoEqProfileFromUri(uri: Uri): Result<AutoEqProfile> = withContext(IO) {
        runCatching {
            val mimeType = context.contentResolver.getType(uri)
            if (mimeType == null || mimeType != MIME_TYPE_PLAIN_TEXT) {
                throw IllegalArgumentException("Invalid MIME type: $mimeType")
            }
            AutoEqParser.parse(context, uri) ?: throw IllegalStateException("Failed to parse AutoEq profile")
        }
    }

    private fun getProfilesByBandCount(bandCount: Int) = when (bandCount) {
        5 -> listOf(
            EqProfile("Bass Boost", floatArrayOf(11f, 6f, -1f, -2.5f, -0.5f)),
            EqProfile("Classical", floatArrayOf(4f, 0.5f, 0.5f, 2.5f, 4.5f)),
            EqProfile("Flat", floatArrayOf(0f, 0f, 0f, 0f, 0f)),
            EqProfile("Jazz", floatArrayOf(4f, 2f, 1f, 3.5f, 1.5f)),
            EqProfile("Pop", floatArrayOf(0.5f, 6f, 2f, 0.5f, 4.5f)),
            EqProfile("Rock", floatArrayOf(7f, 2.5f, -2f, 3.5f, 7.5f)),
            EqProfile("Treble Boost", floatArrayOf(-2f, -0.5f, 2f, 7f, 11f)),
            EqProfile("Vocal", floatArrayOf(-2.5f, 2f, 9f, 4f, -0.5f))
        )

        15 -> listOf(
            EqProfile("Bass Boost", floatArrayOf(13f, 12f, 10f, 8f, 6f, 3f, 0f, -2f, -3f, -3f, -2f, -1f, 0f, 0f, 0f)),
            EqProfile("Classical", floatArrayOf(6f, 5f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 3f, 4f, 5f, 6f, 7f, 7f)),
            EqProfile("Flat", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
            EqProfile("Jazz", floatArrayOf(4f, 5f, 4f, 3f, 2f, 1f, 0f, 2f, 4f, 5f, 4f, 3f, 2f, 1f, 0f)),
            EqProfile("Pop", floatArrayOf(-1f, 0f, 3f, 5f, 7f, 5f, 2f, 0f, -1f, 0f, 2f, 4f, 5f, 6f, 6f)),
            EqProfile("Rock", floatArrayOf(9f, 8f, 6f, 4f, 2f, 0f, -2f, -3f, -2f, 0f, 3f, 6f, 8f, 9f, 10f)),
            EqProfile("Treble Boost", floatArrayOf(-3f, -2f, -1f, 0f, 1f, 2f, 3f, 4f, 6f, 8f, 10f, 12f, 13f, 14f, 14f)),
            EqProfile("Vocal", floatArrayOf(-4f, -3f, -2f, 0f, 4f, 8f, 11f, 12f, 9f, 6f, 3f, 1f, 0f, -1f, -1f))
        )

        else -> listOf(
            EqProfile("Bass Boost", floatArrayOf(12f, 10f, 8f, 4f, 0f, -2f, -3f, -2f, -1f, 0f)),
            EqProfile("Classical", floatArrayOf(5f, 3f, 1f, 0f, 0f, 1f, 2f, 3f, 4f, 5f)),
            EqProfile("Flat", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
            EqProfile("Jazz", floatArrayOf(3f, 5f, 3f, 1f, 0f, 2f, 4f, 3f, 2f, 1f)),
            EqProfile("Pop", floatArrayOf(-1f, 2f, 5f, 7f, 4f, 0f, -1f, 2f, 4f, 5f)),
            EqProfile("Rock", floatArrayOf(8f, 6f, 4f, 1f, -2f, -2f, 2f, 5f, 7f, 8f)),
            EqProfile("Treble Boost", floatArrayOf(-2f, -2f, -1f, 0f, 1f, 3f, 6f, 8f, 10f, 12f)),
            EqProfile("Vocal", floatArrayOf(-3f, -2f, 0f, 4f, 8f, 10f, 6f, 2f, 0f, -1f))
        )
    }

    private fun createEngine(
        mode: EqEngineMode,
        sessionId: Int,
        bandCount: Int
    ): EQEngine? {
        return runCatching {
            val candidate = if (EqEngineMode.isSwitchingSupported()) when (mode) {
                EqEngineMode.Basic -> BasicEQEngine(sessionId)
                EqEngineMode.DynamicsProcessing -> DynamicsProcessingEngine(sessionId, bandCount)
            } else {
                BasicEQEngine(sessionId)
            }
            if (!candidate.isReady) {
                Log.w(TAG, "Created EQ engine ($mode) on session $sessionId is not ready; releasing")
                candidate.release()
                null
            } else {
                setBandCapabilities(candidate.bandCapabilities)
                candidate
            }
        }.onFailure {
            Log.e(TAG, "Failed to open EQ session", it)
        }.getOrNull()
    }

    private fun applyChangesToEngine(
        state: EqState = this.equalizerSettings.value.eqState,
        profile: EqProfile = this.equalizerSettings.value.currentProfile,
        bassBoostState: BassBoostState = this.equalizerSettings.value.bassBoost,
        virtualizerState: VirtualizerState = this.equalizerSettings.value.virtualizer,
        loudnessGainState: LoudnessGainState = this.equalizerSettings.value.loudnessGain,
        compressorState: CompressorState = this.equalizerSettings.value.compressor,
        limiterState: LimiterState = this.equalizerSettings.value.limiter
    ) {
        synchronized(sessionLock) {
            val sessionId = eqSession.id
            if (!state.isUsable || !eqSession.active || sessionId == NO_SESSION_ID) {
                disableEngineLocked(eqEngine)
                return
            }
            val engine = eqEngine
            if (shouldCreateEqEngine(
                    sessionId = sessionId,
                    eqState = state,
                    isSessionActive = true,
                    currentEngineSessionId = engine?.sessionId,
                    currentEngineMode = engine?.engineMode,
                    currentEngineBandCount = engine?.bandCount,
                    currentEngineReady = engine?.isReady == true,
                    currentEngineHasControl = engine?.hasControl == true
                )
            ) {
                recreateEngineLocked(sessionId, state)
            }
            applyEngineWithRecoveryLocked(
                sessionId = sessionId,
                state = state,
                profile = profile,
                bassBoostState = bassBoostState,
                virtualizerState = virtualizerState,
                loudnessGainState = loudnessGainState,
                compressorState = compressorState,
                limiterState = limiterState
            )
        }
    }

    private fun applyEngineWithRecoveryLocked(
        sessionId: Int,
        state: EqState,
        profile: EqProfile = this.equalizerSettings.value.currentProfile,
        bassBoostState: BassBoostState = this.equalizerSettings.value.bassBoost,
        virtualizerState: VirtualizerState = this.equalizerSettings.value.virtualizer,
        loudnessGainState: LoudnessGainState = this.equalizerSettings.value.loudnessGain,
        compressorState: CompressorState = this.equalizerSettings.value.compressor,
        limiterState: LimiterState = this.equalizerSettings.value.limiter
    ): Boolean {
        val engine = this.eqEngine ?: return false
        if (applyEngine(
                engine = engine,
                state = state,
                profile = profile,
                bassBoostState = bassBoostState,
                virtualizerState = virtualizerState,
                loudnessGainState = loudnessGainState,
                compressorState = compressorState,
                limiterState = limiterState
            )
        ) {
            return true
        }

        Log.w(TAG, "EQ engine failed to activate on session $sessionId; recreating engine")
        recreateEngineLocked(sessionId, state)
        val recoveredEngine = this.eqEngine ?: return false
        return applyEngine(
            engine = recoveredEngine,
            state = state,
            profile = profile,
            bassBoostState = bassBoostState,
            virtualizerState = virtualizerState,
            loudnessGainState = loudnessGainState,
            compressorState = compressorState,
            limiterState = limiterState
        )
    }

    private fun disableEngineLocked(engine: EQEngine?) {
        if (engine == null) return
        runCatching {
            engine.setEnabled(false)
            engine.setVirtualizerState(VirtualizerState.Unspecified)
            engine.setBassBoostState(BassBoostState.Unspecified)
            engine.setLoudnessGainState(LoudnessGainState.Unspecified)
            engine.setCompressorState(CompressorState.Unspecified)
            engine.setLimiterState(LimiterState.Unspecified)
        }.onFailure {
            Log.w(TAG, "Error disabling EQ engine", it)
        }
    }

    private fun applyEngine(
        engine: EQEngine,
        state: EqState,
        profile: EqProfile,
        bassBoostState: BassBoostState,
        virtualizerState: VirtualizerState,
        loudnessGainState: LoudnessGainState,
        compressorState: CompressorState,
        limiterState: LimiterState
    ): Boolean {
        return runCatching {
            if (state.isUsable) {
                // Apply EQ
                if (!engine.setEnabled(true) || !engine.hasControl) {
                    return@runCatching false
                }
                engine.setProfile(profile)

                // Apply Bass Boost
                runCatching {
                    if (bassBoostState.isUsable) {
                        engine.setBassBoostState(bassBoostState)
                    } else {
                        engine.setBassBoostState(BassBoostState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up bass boost!", it) }

                // Apply Virtualizer
                runCatching {
                    if (virtualizerState.isUsable) {
                        engine.setVirtualizerState(virtualizerState)
                    } else {
                        engine.setVirtualizerState(VirtualizerState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up virtualizer!", it) }

                // Apply Loudness Enhancer
                runCatching {
                    if (loudnessGainState.isUsable) {
                        engine.setLoudnessGainState(loudnessGainState)
                    } else {
                        engine.setLoudnessGainState(LoudnessGainState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up loudness enhancer!", it) }

                // Apply Compressor
                runCatching {
                    if (engine.isMBCSupported && compressorState.enabled && state.proMode) {
                        engine.setCompressorState(compressorState)
                    } else {
                        engine.setCompressorState(CompressorState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up compressor!", it) }

                // Apply Limiter
                runCatching {
                    if (engine.isLimiterSupported && limiterState.enabled && state.proMode) {
                        engine.setLimiterState(limiterState)
                    } else {
                        engine.setLimiterState(LimiterState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up limiter!", it) }

                engine.isReady && engine.hasControl && engine.isEnabled
            } else {
                disableEngineLocked(engine)
                true
            }
        }.onFailure {
            Log.e(TAG, "Error setting up EQ engine", it)
        }.getOrDefault(false)
    }

    private fun buildEqualizerSettings(
        bitPerfectState: BitPerfectState,
        prefs: Preferences,
        bandCapabilities: EqBandCapabilities
    ): EqualizerSettings {
        val engineMode = prefs[Keys.EQ_ENGINE_MODE]
            ?.toEnum<EqEngineMode>()
            ?: EqEngineMode.Auto

        val eqState = EqState(
            supported = prefs[Keys.EQ_SUPPORTED] ?: false,
            enabled = prefs[Keys.EQ_ENABLED] ?: false,
            disableReason = when {
                bitPerfectState.isActive -> EqState.DisableReason.BitPerfect
                prefs[Keys.AUDIO_OFFLOAD] == true -> EqState.DisableReason.AudioOffload
                else -> null
            },
            preferredBandCount = prefs[Keys.EQ_BAND_COUNT]?.takeIf { it > 0 }
                ?: engineMode.defaultBandCount,
            engineMode = engineMode,
            proMode = prefs[Keys.EQ_PRO_MODE_ENABLED] ?: false
        )

        val customProfile = runCatching {
            Json.decodeFromString<EqProfile>(prefs[Keys.CUSTOM_PROFILE].orEmpty().trim())
        }.getOrNull()
            ?.takeIf { it.isValid }
            ?: getEmptyCustomProfile(eqState.preferredBandCount)

        val profiles = runCatching {
            Json.decodeFromString<List<EqProfile>>(prefs[Keys.PROFILES].orEmpty().trim())
        }.getOrElse {
            emptyList()
        }

        val currentProfile = runCatching {
            Json.decodeFromString<EqProfile>(prefs[Keys.PROFILE].orEmpty().trim())
        }.getOrNull()
            ?.takeIf { it.isValid }
            ?: profiles.firstOrNull()
            ?: getEmptyCustomProfile(eqState.preferredBandCount)

        val autoEqProfiles = runCatching {
            Json.decodeFromString<List<AutoEqProfile>>(prefs[Keys.AUTO_EQ_PROFILES].orEmpty().trim())
        }.getOrElse {
            emptyList()
        }

        return EqualizerSettings(
            eqState = eqState,
            currentProfile = currentProfile,
            customProfile = customProfile,
            profiles = profiles,
            autoEqProfiles = autoEqProfiles,
            bandCapabilities = bandCapabilities,
            bassBoost = BassBoostState(
                supported = prefs[Keys.BASS_BOOST_SUPPORTED] ?: false,
                enabled = prefs[Keys.BASS_BOOST_ENABLED] ?: false,
                strength = prefs[Keys.BASS_BOOST_STRENGTH] ?: 0f,
                strengthRange = BASSBOOST_MIN_STRENGTH..BASSBOOST_MAX_STRENGTH
            ),
            virtualizer = VirtualizerState(
                supported = prefs[Keys.VIRTUALIZER_SUPPORTED] ?: false,
                enabled = prefs[Keys.VIRTUALIZER_ENABLED] ?: false,
                strength = prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0f,
                strengthRange = VIRTUALIZER_MIN_STRENGTH..VIRTUALIZER_MAX_STRENGTH
            ),
            loudnessGain = LoudnessGainState(
                supported = prefs[Keys.LOUDNESS_SUPPORTED] ?: false,
                enabled = prefs[Keys.LOUDNESS_ENABLED] ?: false,
                gainInDb = prefs[Keys.LOUDNESS_GAIN] ?: MINIMUM_LOUDNESS_GAIN,
                gainRange = MINIMUM_LOUDNESS_GAIN..MAXIMUM_LOUDNESS_GAIN
            ),
            compressor = CompressorState(
                enabled = prefs[Keys.COMPRESSOR_ENABLED] ?: false,
                attackTimeMs = prefs[Keys.COMPRESSOR_ATTACK] ?: CompressorState.Unspecified.attackTimeMs,
                attackTimeRange = CompressorState.Unspecified.attackTimeRange,
                releaseTimeMs = prefs[Keys.COMPRESSOR_RELEASE] ?: CompressorState.Unspecified.releaseTimeMs,
                releaseTimeRange = CompressorState.Unspecified.releaseTimeRange,
                kneeWidth = prefs[Keys.COMPRESSOR_KNEE] ?: CompressorState.Unspecified.kneeWidth,
                kneeWidthRange = CompressorState.Unspecified.kneeWidthRange,
                noiseGateThreshold = prefs[Keys.COMPRESSOR_NOISE_GATE] ?: CompressorState.Unspecified.noiseGateThreshold,
                noiseGateThresholdRange = CompressorState.Unspecified.noiseGateThresholdRange,
                preGain = prefs[Keys.COMPRESSOR_PRE_GAIN] ?: CompressorState.Unspecified.preGain,
                preGainRange = CompressorState.Unspecified.preGainRange,
                postGain = prefs[Keys.COMPRESSOR_POST_GAIN] ?: CompressorState.Unspecified.postGain,
                postGainRange = CompressorState.Unspecified.postGainRange,
                ratio = prefs[Keys.COMPRESSOR_RATIO] ?: CompressorState.Unspecified.ratio,
                ratioRange = CompressorState.Unspecified.ratioRange,
                expanderRatio = prefs[Keys.COMPRESSOR_EXPANDER_RATIO] ?: CompressorState.Unspecified.expanderRatio,
                expanderRatioRange = CompressorState.Unspecified.expanderRatioRange,
                threshold = prefs[Keys.COMPRESSOR_THRESHOLD] ?: CompressorState.Unspecified.threshold,
                thresholdRange = CompressorState.Unspecified.thresholdRange
            ),
            limiter = LimiterState(
                enabled = prefs[Keys.LIMITER_ENABLED] ?: false,
                attackTimeMs = prefs[Keys.LIMITER_ATTACK] ?: LimiterState.Unspecified.attackTimeMs,
                attackTimeRange = LimiterState.Unspecified.attackTimeRange,
                releaseTimeMs = prefs[Keys.LIMITER_RELEASE] ?: LimiterState.Unspecified.releaseTimeMs,
                releaseTimeRange = LimiterState.Unspecified.releaseTimeRange,
                postGain = prefs[Keys.LIMITER_POST_GAIN] ?: LimiterState.Unspecified.postGain,
                postGainRange = LimiterState.Unspecified.postGainRange,
                ratio = prefs[Keys.LIMITER_RATIO] ?: LimiterState.Unspecified.ratio,
                ratioRange = LimiterState.Unspecified.ratioRange,
                threshold = prefs[Keys.LIMITER_THRESHOLD] ?: LimiterState.Unspecified.threshold,
                thresholdRange = LimiterState.Unspecified.thresholdRange
            )
        )
    }

    private fun buildSoundSettings(prefs: Preferences): SoundSettings {
        return SoundSettings(
            volume = VolumeState(
                currentVolume = prefs[Keys.VOLUME] ?: 1f,
                volumeRange = MIN_VOLUME..MAX_VOLUME
            ),
            balance = BalanceState(
                center = prefs[Keys.CENTER_BALANCE] ?: 0f,
                range = -MAX_VOLUME..MAX_VOLUME
            ),
            tempo = TempoState(
                speed = prefs[Keys.SPEED] ?: 1f,
                speedRange = MIN_SPEED..MAX_SPEED,
                pitch = prefs[Keys.PITCH] ?: 1f,
                pitchRange = MIN_PITCH..MAX_PITCH,
                isFixedPitch = prefs[Keys.IS_FIXED_PITCH] ?: true
            ),
            replayGain = ReplayGainState(
                mode = prefs[Keys.REPLAYGAIN_MODE]?.toEnum<ReplayGainMode>() ?: ReplayGainMode.Off,
                preamp = prefs[Keys.REPLAYGAIN_PREAMP] ?: 0f,
                preampWithoutGain = prefs[Keys.REPLAYGAIN_PREAMP_WITHOUT_GAIN] ?: 0f
            ),
            crossfeed = prefs[Keys.CROSSFEED_MODE]?.toEnum<CrossfeedMode>() ?: CrossfeedMode.Off,
            monoDownmix = prefs[Keys.MONO_DOWNMIX] ?: false,
            clipGuard = prefs[Keys.CLIP_GUARD] ?: false,
            bitPerfect = prefs[Keys.BIT_PERFECT] ?: false,
            audioOffload = prefs[Keys.BIT_PERFECT] != true && prefs[Keys.AUDIO_OFFLOAD] == true,
            audioFloatOutput = prefs[Keys.AUDIO_FLOAT_OUTPUT] ?: false,
            skipSilence = prefs[Keys.SKIP_SILENCE] ?: false
        )
    }

    suspend fun resetConfiguration() {
        resetConfigurationWithNewEngineMode(equalizerSettings.value.eqState.engineMode)
    }

    private suspend fun resetConfigurationWithNewEngineMode(newEngineMode: EqEngineMode) =
        withContext(NonCancellable + IO) {
            configMutex.withLock {
                setBandCapabilities(EqBandCapabilities.Empty)
                synchronized(sessionLock) {
                    externalHandoffCheckJob?.cancel()
                    externalHandoffCheckJob = null
                    closeExternalSessionLocked()
                    releaseEngineLocked()
                }
                val availableEffectTypes = queryAvailableEffectTypes()
                var shouldRetryQuery = false
                try {
                    context.eqDataStore.edit { prefs ->
                        val previousEqSupported = prefs[Keys.EQ_SUPPORTED] ?: false
                        val previousVirtualizerSupported = prefs[Keys.VIRTUALIZER_SUPPORTED] ?: false
                        val previousBassBoostSupported = prefs[Keys.BASS_BOOST_SUPPORTED] ?: false
                        val previousLoudnessSupported = prefs[Keys.LOUDNESS_SUPPORTED] ?: false
                        prefs.clear()
                        val resolved = applyEqualizerInitialization(
                            prefs = prefs,
                            requestedEngineMode = newEngineMode,
                            availableEffectTypes = availableEffectTypes,
                            previousEqSupported = previousEqSupported,
                            previousVirtualizerSupported = previousVirtualizerSupported,
                            previousBassBoostSupported = previousBassBoostSupported,
                            previousLoudnessSupported = previousLoudnessSupported,
                            forceResetProfiles = true
                        )
                        shouldRetryQuery = !resolved.hasQueriedEffects && !resolved.eqSupported
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.e(TAG, "The EQ couldn't be reset cleanly.", e)
                }
                if (shouldRetryQuery) {
                    scheduleSupportRecheck()
                } else {
                    supportRecheckAttempts = 0
                }
            }
        }

    interface Keys {
        companion object {
            val EQ_INITIALIZED = booleanPreferencesKey("eq.initialized")
            val EQ_ENABLED = booleanPreferencesKey("eq.enabled")
            val EQ_SUPPORTED = booleanPreferencesKey("eq.supported")
            val EQ_BAND_COUNT = intPreferencesKey("eq.band.count")
            val EQ_ENGINE_MODE = intPreferencesKey("eq.engine")
            val EQ_PRO_MODE_ENABLED = booleanPreferencesKey("eq.pro.enabled")
            val VIRTUALIZER_SUPPORTED = booleanPreferencesKey("eq.virtualizer.supported")
            val VIRTUALIZER_ENABLED = booleanPreferencesKey("eq.virtualizer.enabled")
            val VIRTUALIZER_STRENGTH = floatPreferencesKey("eq.virtualizer.strength")
            val BASS_BOOST_SUPPORTED = booleanPreferencesKey("eq.bassboost.supported")
            val BASS_BOOST_ENABLED = booleanPreferencesKey("eq.bassboost.enabled")
            val BASS_BOOST_STRENGTH = floatPreferencesKey("eq.bassboost.strength")
            val LOUDNESS_SUPPORTED = booleanPreferencesKey("eq.loudness.supported")
            val LOUDNESS_ENABLED = booleanPreferencesKey("eq.loudness.enabled")
            val LOUDNESS_GAIN = floatPreferencesKey("eq.loudness.gain")
            val AUTO_EQ_PROFILES = stringPreferencesKey("eq.profiles.autoeq")
            val PROFILES = stringPreferencesKey("eq.profiles")
            val PROFILE = stringPreferencesKey("eq.profile")
            val CUSTOM_PROFILE = stringPreferencesKey("eq.profile.custom")
            val BIT_PERFECT = booleanPreferencesKey("audio.bitperfect")
            val AUDIO_OFFLOAD = booleanPreferencesKey("audio.offload")
            val AUDIO_FLOAT_OUTPUT = booleanPreferencesKey("audio.float_output")
            val SKIP_SILENCE = booleanPreferencesKey("audio.skip_silence")
            val CROSSFEED_MODE = stringPreferencesKey("audio.crossfeed_mode")
            val MONO_DOWNMIX = booleanPreferencesKey("audio.mono_downmix")
            val CLIP_GUARD = booleanPreferencesKey("audio.clip_guard")
            val AUTO_SWITCH_DEVICE_PROFILES = booleanPreferencesKey("audio.auto_switch_device_profiles")
            val REPLAYGAIN_MODE = stringPreferencesKey("replaygain.mode")
            val REPLAYGAIN_PREAMP = floatPreferencesKey("replaygain.preamp")
            val REPLAYGAIN_PREAMP_WITHOUT_GAIN = floatPreferencesKey("replaygain.preamp.without_gain")
            val VOLUME = floatPreferencesKey("player.volume")
            val CENTER_BALANCE = floatPreferencesKey("eq.balance")
            val SPEED = floatPreferencesKey("eq.speed")
            val PITCH = floatPreferencesKey("eq.pitch")
            val IS_FIXED_PITCH = booleanPreferencesKey("eq.pitch.fixed")

            val COMPRESSOR_ENABLED = booleanPreferencesKey("eq.compressor.enabled")
            val COMPRESSOR_ATTACK = floatPreferencesKey("eq.compressor.attack")
            val COMPRESSOR_RELEASE = floatPreferencesKey("eq.compressor.release")
            val COMPRESSOR_KNEE = floatPreferencesKey("eq.compressor.knee")
            val COMPRESSOR_NOISE_GATE = floatPreferencesKey("eq.compressor.noisegate")
            val COMPRESSOR_PRE_GAIN = floatPreferencesKey("eq.compressor.pregain")
            val COMPRESSOR_POST_GAIN = floatPreferencesKey("eq.compressor.postgain")
            val COMPRESSOR_RATIO = floatPreferencesKey("eq.compressor.ratio")
            val COMPRESSOR_EXPANDER_RATIO = floatPreferencesKey("eq.compressor.expanderratio")
            val COMPRESSOR_THRESHOLD = floatPreferencesKey("eq.compressor.threshold")

            val LIMITER_ENABLED = booleanPreferencesKey("eq.limiter.enabled")
            val LIMITER_ATTACK = floatPreferencesKey("eq.limiter.attack")
            val LIMITER_RELEASE = floatPreferencesKey("eq.limiter.release")
            val LIMITER_POST_GAIN = floatPreferencesKey("eq.limiter.postgain")
            val LIMITER_RATIO = floatPreferencesKey("eq.limiter.ratio")
            val LIMITER_THRESHOLD = floatPreferencesKey("eq.limiter.threshold")

            val KNOWN_AUDIO_DEVICES = stringPreferencesKey("audio.known_devices")
            val DEVICE_AUDIO_SETTINGS = stringPreferencesKey("audio.device_profile_settings")
        }
    }

    companion object {
        private const val TAG = "EqualizerManager"
        private val deviceProfileJson = Json { ignoreUnknownKeys = true }

        private const val NO_SESSION_ID = 0
        private const val EXTERNAL_HANDOFF_CHECK_DELAY_MS = 200L
        private const val SUPPORT_RECHECK_DELAY_MS = 1000L
        private const val MAX_SUPPORT_RECHECK_ATTEMPTS = 5
        private val EFFECT_QUERY_RETRY_DELAYS_MS = longArrayOf(0L, 150L, 350L)

        const val MINIMUM_LOUDNESS_GAIN = 0f
        const val MAXIMUM_LOUDNESS_GAIN = 40f

        const val BASSBOOST_MIN_STRENGTH = 0f
        const val BASSBOOST_MAX_STRENGTH = 1000f

        const val VIRTUALIZER_MIN_STRENGTH = 0f
        const val VIRTUALIZER_MAX_STRENGTH = 1000f

        const val MIN_SPEED = .5f
        const val MAX_SPEED = 2f

        const val MIN_PITCH = .5f
        const val MAX_PITCH = 2f

        const val MIN_VOLUME = 0f
        const val MAX_VOLUME = 1f
    }
}

internal data class ResolvedEqualizerSupport(
    val engineMode: EqEngineMode,
    val eqSupported: Boolean,
    val virtualizerSupported: Boolean,
    val bassBoostSupported: Boolean,
    val loudnessSupported: Boolean,
    val hasQueriedEffects: Boolean
)

internal fun resolveEqualizerSupport(
    requestedEngineMode: EqEngineMode?,
    persistedEngineMode: EqEngineMode?,
    availableEffectTypes: Set<UUID>,
    previouslyEqSupported: Boolean,
    previouslyVirtualizerSupported: Boolean,
    previouslyBassBoostSupported: Boolean,
    previouslyLoudnessSupported: Boolean,
    virtualizerType: UUID,
    bassBoostType: UUID,
    loudnessType: UUID
): ResolvedEqualizerSupport {
    val preferredMode = requestedEngineMode ?: persistedEngineMode ?: EqEngineMode.Auto
    if (availableEffectTypes.isEmpty()) {
        return ResolvedEqualizerSupport(
            engineMode = preferredMode,
            eqSupported = previouslyEqSupported,
            virtualizerSupported = previouslyVirtualizerSupported,
            bassBoostSupported = previouslyBassBoostSupported,
            loudnessSupported = previouslyLoudnessSupported,
            hasQueriedEffects = false
        )
    }

    val effectiveMode = if (
        requestedEngineMode == null &&
        preferredMode == EqEngineMode.DynamicsProcessing &&
        preferredMode.type !in availableEffectTypes &&
        EqEngineMode.Basic.type in availableEffectTypes
    ) {
        EqEngineMode.Basic
    } else {
        preferredMode
    }

    return ResolvedEqualizerSupport(
        engineMode = effectiveMode,
        eqSupported = effectiveMode.type in availableEffectTypes,
        virtualizerSupported = virtualizerType in availableEffectTypes,
        bassBoostSupported = bassBoostType in availableEffectTypes,
        loudnessSupported = loudnessType in availableEffectTypes,
        hasQueriedEffects = true
    )
}

internal fun shouldCreateEqEngine(
    sessionId: Int,
    eqState: EqState,
    isSessionActive: Boolean,
    currentEngineSessionId: Int?,
    currentEngineMode: EqEngineMode?,
    currentEngineBandCount: Int?,
    currentEngineReady: Boolean,
    currentEngineHasControl: Boolean
): Boolean {
    if (sessionId <= 0 || eqState == EqState.Unspecified || !eqState.isUsable) {
        return false
    }
    if (currentEngineSessionId != sessionId || !currentEngineReady) {
        return true
    }
    if (currentEngineMode != eqState.engineMode) {
        return true
    }
    if (eqState.engineMode == EqEngineMode.DynamicsProcessing) {
        val expectedBandCount = eqState.preferredBandCount.takeIf { it > 0 }
            ?: eqState.engineMode.defaultBandCount
        if (currentEngineBandCount != expectedBandCount) {
            return true
        }
    }
    if (isSessionActive && !currentEngineHasControl) {
        return true
    }
    return false
}

internal fun parseEqProfilesJson(rawJson: String): List<EqProfile> {
    val trimmed = rawJson.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
    if (!trimmed.startsWith('[')) {
        throw IllegalArgumentException("Not a JSON array")
    }
    return Json.decodeFromString<List<EqProfile>>(trimmed)
}