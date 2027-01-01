package com.ttop.audiodeck.core.audio

import androidx.compose.runtime.Immutable
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.BitPerfectState
import com.ttop.audiodeck.core.model.equalizer.EqualizerSettings
import com.ttop.audiodeck.core.model.equalizer.SoundSettings
import java.util.Locale
import kotlin.math.abs

enum class SignalPathQuality {
    BitPerfect,
    Lossless,
    Enhanced,
    Standard
}

enum class SignalStageKind {
    Source,
    ReplayGain,
    Dsp,
    Equalizer,
    Output
}

@Immutable
data class SignalPathStage(
    val kind: SignalStageKind,
    val title: String,
    val primaryDetail: String,
    val secondaryDetail: String? = null,
    val badge: String? = null,
    val isActive: Boolean = true,
    val isBypassed: Boolean = false
)

@Immutable
data class AudioSignalPathSnapshot(
    val quality: SignalPathQuality,
    val stages: List<SignalPathStage>
)

object AudioSignalPathBuilder {

    fun build(
        format: ActiveAudioFormat,
        soundSettings: SoundSettings,
        equalizerSettings: EqualizerSettings,
        outputDevice: AudioDevice,
        outputDeviceName: String,
        bitPerfectState: BitPerfectState,
        currentReplayGainDb: Float,
        eqProfileName: String?,
        hasSavedDeviceProfile: Boolean
    ): AudioSignalPathSnapshot {
        val bitPerfectActive = soundSettings.bitPerfect && bitPerfectState.isActive
        val offloadActive = soundSettings.audioOffload && !bitPerfectActive
        val dspBypassed = bitPerfectActive || offloadActive

        val hasDspModification = !dspBypassed && (
            soundSettings.crossfeed.isOn ||
                soundSettings.monoDownmix ||
                soundSettings.clipGuard ||
                abs(soundSettings.balance.center) > 0.01f ||
                abs(soundSettings.tempo.speed - 1f) > 0.005f ||
                abs(soundSettings.tempo.actualPitch - 1f) > 0.005f ||
                soundSettings.skipSilence
            )
        val eqActive = !dspBypassed && equalizerSettings.eqState.enabled && equalizerSettings.eqState.supported
        val replayGainActive = !bitPerfectActive && soundSettings.replayGain.mode.isOn

        val quality = when {
            bitPerfectActive -> SignalPathQuality.BitPerfect
            eqActive || hasDspModification || replayGainActive -> SignalPathQuality.Enhanced
            format.isValid && format.isLosslessCodec -> SignalPathQuality.Lossless
            else -> SignalPathQuality.Standard
        }

        val stages = buildList {
            // 1. Source stage
            val sourceParts = listOfNotNull(
                format.codecLabel.takeIf { format.isValid },
                format.bitDepthLabel,
                format.sampleRateLabel,
                format.channelLabel
            )
            add(
                SignalPathStage(
                    kind = SignalStageKind.Source,
                    title = "Source",
                    primaryDetail = if (sourceParts.isNotEmpty()) {
                        sourceParts.joinToString(" • ")
                    } else {
                        "No active audio stream"
                    },
                    secondaryDetail = format.bitrateLabel,
                    badge = if (format.isValid && format.isLosslessCodec) "LOSSLESS" else null,
                    isActive = format.isValid
                )
            )

            // 2. ReplayGain stage
            val rgDetail = when {
                bitPerfectActive -> "Bypassed (Bit-Perfect active)"
                !soundSettings.replayGain.mode.isOn -> "Off (Unity 0.0 dB)"
                else -> {
                    val gainText = String.format(Locale.US, "%+.1f dB", currentReplayGainDb)
                    "${soundSettings.replayGain.mode.name} mode • $gainText"
                }
            }
            val rgSecondary = if (replayGainActive) {
                String.format(
                    Locale.US,
                    "Preamp %+.1f dB (Untagged %+.1f dB)",
                    soundSettings.replayGain.preamp,
                    soundSettings.replayGain.preampWithoutGain
                )
            } else null
            add(
                SignalPathStage(
                    kind = SignalStageKind.ReplayGain,
                    title = "ReplayGain",
                    primaryDetail = rgDetail,
                    secondaryDetail = rgSecondary,
                    badge = if (replayGainActive) "ACTIVE" else null,
                    isActive = replayGainActive,
                    isBypassed = bitPerfectActive
                )
            )

            // 3. DSP stage (Crossfeed, Balance, Speed/Pitch, Skip Silence)
            val activeDspItems = buildList {
                if (!dspBypassed) {
                    if (soundSettings.crossfeed.isOn) {
                        val cf = soundSettings.crossfeed
                        add("BS2B ${cf.name} (${cf.cutoffHz} Hz / ${cf.feedDb} dB)")
                    }
                    if (soundSettings.monoDownmix) {
                        add("Mono Downmix")
                    }
                    if (abs(soundSettings.balance.center) > 0.01f) {
                        val dir = if (soundSettings.balance.center < 0f) "L" else "R"
                        add("Balance $dir ${abs(soundSettings.balance.center * 100).toInt()}%")
                    }
                    if (abs(soundSettings.tempo.speed - 1f) > 0.005f ||
                        abs(soundSettings.tempo.actualPitch - 1f) > 0.005f
                    ) {
                        add(
                            String.format(
                                Locale.US,
                                "Speed %.2fx • Pitch %+.1f st",
                                soundSettings.tempo.speed,
                                soundSettings.tempo.semitones
                            )
                        )
                    }
                    if (soundSettings.skipSilence) {
                        add("Skip Silence")
                    }
                    if (soundSettings.clipGuard) {
                        add("Clip-Guard Limiter (-0.35 dBFS)")
                    }
                }
            }
            add(
                SignalPathStage(
                    kind = SignalStageKind.Dsp,
                    title = "DSP Processing",
                    primaryDetail = when {
                        bitPerfectActive -> "Bypassed (Bit-Perfect USB)"
                        offloadActive -> "Bypassed (Hardware Offload)"
                        activeDspItems.isEmpty() -> "Bit-exact passthrough"
                        else -> activeDspItems.joinToString(" • ")
                    },
                    secondaryDetail = if (!dspBypassed && soundSettings.audioFloatOutput) {
                        "32-bit float internal output enabled"
                    } else null,
                    badge = when {
                        dspBypassed -> "BYPASS"
                        activeDspItems.isNotEmpty() -> "DSP"
                        else -> "DIRECT"
                    },
                    isActive = activeDspItems.isNotEmpty(),
                    isBypassed = dspBypassed
                )
            )

            // 4. Equalizer stage
            val eqDetail = when {
                bitPerfectActive -> "Bypassed (Bit-Perfect)"
                offloadActive -> "Bypassed (Hardware Offload)"
                !equalizerSettings.eqState.supported -> "Unavailable on current output"
                !equalizerSettings.eqState.enabled -> "Off"
                else -> {
                    val bands = equalizerSettings.eqState.preferredBandCount
                    val mode = equalizerSettings.eqState.engineMode.name
                    val name = eqProfileName ?: "Custom"
                    "$name • ${bands}-band ($mode)"
                }
            }
            val extraFx = buildList {
                if (eqActive) {
                    if (equalizerSettings.bassBoost.enabled) add("Bass Boost")
                    if (equalizerSettings.virtualizer.enabled) add("Virtualizer")
                    if (equalizerSettings.loudnessGain.enabled) add("Loudness")
                    if (equalizerSettings.compressor.enabled) add("Compressor")
                    if (equalizerSettings.limiter.enabled) add("Limiter")
                }
            }
            add(
                SignalPathStage(
                    kind = SignalStageKind.Equalizer,
                    title = "Equalizer",
                    primaryDetail = eqDetail,
                    secondaryDetail = extraFx.takeIf { it.isNotEmpty() }?.joinToString(" • "),
                    badge = if (eqActive) "EQ" else null,
                    isActive = eqActive,
                    isBypassed = dspBypassed
                )
            )

            // 5. Audio Output stage
            val outputSecondaryParts = buildList {
                if (bitPerfectActive) {
                    add("USB Bit-Perfect (${bitPerfectState.encodingLabel} / ${bitPerfectState.sampleRateLabel})")
                } else if (offloadActive) {
                    add("Hardware Audio Offload")
                } else if (soundSettings.audioFloatOutput) {
                    add("Android AudioTrack (Float PCM)")
                } else {
                    add("Android AudioTrack Mixer")
                }
                if (hasSavedDeviceProfile) {
                    add("Auto-Switch Profile Active")
                }
            }
            add(
                SignalPathStage(
                    kind = SignalStageKind.Output,
                    title = "Output",
                    primaryDetail = "$outputDeviceName (${outputDevice.type.name})",
                    secondaryDetail = outputSecondaryParts.joinToString(" • "),
                    badge = when {
                        bitPerfectActive -> "BIT-PERFECT"
                        offloadActive -> "OFFLOAD"
                        else -> null
                    },
                    isActive = true
                )
            )
        }

        return AudioSignalPathSnapshot(quality = quality, stages = stages)
    }
}
