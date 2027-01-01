/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.core.model.equalizer

import androidx.compose.runtime.Immutable
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import kotlin.math.log2
import kotlin.math.pow

@Immutable
data class BalanceState(
    val center: Float,
    val range: ClosedFloatingPointRange<Float>
) {
    val left  = (1f - center).coerceIn(0f, 1f)
    val right = (1f + center).coerceIn(0f, 1f)

    companion object {
        val Unspecified = BalanceState(0f, -1f..1f)
    }
}

@Immutable
data class TempoState(
    val speed: Float,
    val speedRange: ClosedFloatingPointRange<Float>,
    val pitch: Float,
    val pitchRange: ClosedFloatingPointRange<Float>,
    val isFixedPitch: Boolean
) {
    val actualPitch: Float
        get() = if (isFixedPitch) speed else pitch

    val semitones: Float
        get() = pitchToSemitones(actualPitch)

    val tuningHz: Float
        get() = CONCERT_A_HZ * actualPitch

    companion object {
        const val CONCERT_A_HZ = 440f
        const val TUNING_432_HZ_PITCH = 432f / CONCERT_A_HZ
        val Unspecified = TempoState(1f, 1f..1f, 1f, 1f..1f, false)

        fun semitonesToPitch(semitones: Float): Float =
            2.0.pow(semitones.toDouble() / 12.0).toFloat()

        fun pitchToSemitones(pitch: Float): Float =
            if (pitch > 0f && pitch.isFinite()) (12.0 * log2(pitch.toDouble())).toFloat() else 0f
    }
}

@Immutable
data class VolumeState(
    val currentVolume: Float,
    val volumeRange: ClosedFloatingPointRange<Float>,
    val isFixed: Boolean = false
) {

    companion object {
        val Unspecified = VolumeState(0f, 0f..1f)
    }
}

@Immutable
data class ReplayGainState(
    val mode: ReplayGainMode,
    val preamp: Float,
    val preampWithoutGain: Float
) {
    val availableModes = ReplayGainMode.entries.toTypedArray()

    companion object {
        val Unspecified = ReplayGainState(ReplayGainMode.Off, 0f, 0f)
    }
}
