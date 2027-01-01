package com.ttop.audiodeck.playback.equalizer.engine

import android.media.audiofx.AudioEffect
import android.media.audiofx.Equalizer
import android.util.Log
import com.ttop.audiodeck.core.model.equalizer.CompressorState
import com.ttop.audiodeck.core.model.equalizer.EqBandCapabilities
import com.ttop.audiodeck.core.model.equalizer.EqEngineMode
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.LimiterState
import kotlin.math.roundToInt

class BasicEQEngine(sessionId: Int) : EQEngine(sessionId) {

    private var equalizer: Equalizer? = execOpCatchingWithTag("Create Equalizer") {
        Equalizer(0, sessionId)
    }

    override val engineMode: EqEngineMode = EqEngineMode.Basic

    override val bandCount: Int
        get() = execOpCatching(equalizer, 0) { it.numberOfBands.toInt() }

    override val isReady: Boolean
        get() = equalizer != null

    override val hasControl: Boolean
        get() = execOpCatching(equalizer, false) { it.hasControl() }

    override val isEnabled: Boolean
        get() = execOpCatching(equalizer, false) { it.enabled }

    override val isMBCSupported: Boolean = false
    override val isLimiterSupported: Boolean = false

    override val bandCapabilities: EqBandCapabilities
        get() = execOpCatching(equalizer, EqBandCapabilities.Empty) { eq ->
            val bandCount = eq.numberOfBands.toInt()
            val bandLevelRange = eq.bandLevelRange.map { (it / MILLIBELS_FACTOR).toFloat() }
            val bandFrequenciesInHz = (0 until bandCount).map {
                val centerFreqInMilliHertz = eq.getCenterFreq(it.toShort())
                (centerFreqInMilliHertz / MILLIHERTZ_FACTOR) // convert to Hz
            }
            EqBandCapabilities(
                bandRange = bandLevelRange[0]..bandLevelRange[1],
                bandConfigurations = setOf(
                    EqBandCapabilities.BandConfiguration(
                        bandCount = bandCount,
                        bandFrequenciesInHz = bandFrequenciesInHz.toIntArray()
                    )
                ),
                maxBandCountInNormalMode = bandCount
            )
        }

    override fun setEnabled(isEnabled: Boolean): Boolean {
        return execOpCatching(equalizer, false) { eq ->
            if (isEnabled && !eq.hasControl()) {
                Log.w(TAG, "Basic Equalizer lost control on session $sessionId")
                return@execOpCatching false
            }
            if (eq.enabled != isEnabled) {
                val status = eq.setEnabled(isEnabled)
                if (status != AudioEffect.SUCCESS) {
                    Log.w(TAG, "Basic Equalizer setEnabled($isEnabled) failed with status=$status")
                    return@execOpCatching false
                }
            }
            true
        }
    }

    override fun setProfile(profile: EqProfile) {
        execOpCatching(equalizer, Unit) { eq ->
            val bandCount = eq.numberOfBands.toInt()
            if (bandCount > 0 && profile.isValid) {
                val adaptedLevels = profile.adaptToBandCount(bandCount).levels
                val minMillibels = eq.bandLevelRange[0]
                val maxMillibels = eq.bandLevelRange[1]
                for (i in 0 until bandCount) {
                    val bandGainInMillibels = (adaptedLevels[i] * MILLIBELS_FACTOR).roundToInt()
                        .coerceIn(minMillibels.toInt(), maxMillibels.toInt())
                    eq.setBandLevel(i.toShort(), bandGainInMillibels.toShort())
                }
            }
        }
    }

    override fun setBandGain(bandIndex: Int, bandGainInDecibels: Float) {
        execOpCatching(equalizer, Unit) { eq ->
            val minMillibels = eq.bandLevelRange[0]
            val maxMillibels = eq.bandLevelRange[1]
            val bandGainInMillibels = (bandGainInDecibels * MILLIBELS_FACTOR).roundToInt()
                .coerceIn(minMillibels.toInt(), maxMillibels.toInt())
            eq.setBandLevel(bandIndex.toShort(), bandGainInMillibels.toShort())
        }
    }

    override fun setBandCount(bandCount: Int): Boolean = false

    override fun setInputGain(inputGain: Float): Boolean = false

    override fun setCompressorState(state: CompressorState): Boolean = false

    override fun setLimiterState(state: LimiterState): Boolean = false

    override fun release() {
        super.release()
        execOpCatching(equalizer, Unit) {
            it.setEnabled(false)
            it.release()
        }
        equalizer = null
    }

    companion object {
        private const val TAG = "BasicEQEngine"
        private const val MILLIHERTZ_FACTOR = 1000
        private const val MILLIBELS_FACTOR = 100
    }
}