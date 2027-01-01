package com.ttop.audiodeck.core.model.equalizer

import androidx.compose.runtime.Immutable

@Immutable
data class SoundSettings(
    val volume: VolumeState,
    val balance: BalanceState,
    val tempo: TempoState,
    val replayGain: ReplayGainState,
    val crossfeed: CrossfeedMode = CrossfeedMode.Off,
    val monoDownmix: Boolean = false,
    val clipGuard: Boolean = false,
    val bitPerfect: Boolean,
    val audioOffload: Boolean,
    val audioFloatOutput: Boolean,
    val skipSilence: Boolean,
) {
    companion object {
        val Unspecified = SoundSettings(
            volume = VolumeState.Unspecified,
            balance = BalanceState.Unspecified,
            tempo = TempoState.Unspecified,
            replayGain = ReplayGainState.Unspecified,
            crossfeed = CrossfeedMode.Off,
            monoDownmix = false,
            clipGuard = false,
            bitPerfect = false,
            audioOffload = false,
            audioFloatOutput = false,
            skipSilence = false,
        )
    }
}
