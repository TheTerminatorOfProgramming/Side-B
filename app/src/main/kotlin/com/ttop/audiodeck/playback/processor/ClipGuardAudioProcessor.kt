package com.ttop.audiodeck.playback.processor

import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sign
import kotlin.math.tanh

/**
 * Transparent soft-knee peak limiter & headroom guard ("Clip-Guard").
 *
 * Placed at the end of Side-B's software DSP chain to prevent digital clipping when
 * ReplayGain preamp, EQ boost, or hot masters push peaks near or above 0 dBFS:
 *
 * - Below [KNEE_START] (~ -1.5 dBFS), signals pass at exact unity gain (`1.0`).
 * - Above [KNEE_START], a linked-channel peak envelope applies smooth gain reduction
 *   (fast ~0.5 ms attack, ~60 ms release) so stereo imaging stays locked.
 * - A final soft-saturation safety stage (`tanh`) guarantees samples never exceed
 *   [HARD_CEILING] (~ -0.15 dBFS), preventing hard digital clipping on sudden transients.
 * - When disabled, buffers are copied through bit-exactly.
 */
@OptIn(UnstableApi::class)
class ClipGuardAudioProcessor(
    initialEnabled: Boolean = false
) : BaseAudioProcessor() {

    @Volatile
    private var targetEnabled: Boolean = initialEnabled

    @Volatile
    private var latestGainReductionDb: Float = 0f

    // Audio-thread state
    private var envelopeGain: Double = 1.0
    private var attackCoeff: Double = 1.0
    private var releaseCoeff: Double = 1.0
    private var frameScratch: FloatArray = FloatArray(0)

    val isEnabled: Boolean
        get() = targetEnabled

    /** Most recent peak gain reduction in dB (0f when idle, negative when actively limiting). */
    val gainReductionDb: Float
        get() = latestGainReductionDb

    fun setEnabled(enabled: Boolean) {
        targetEnabled = enabled
        if (!enabled) {
            latestGainReductionDb = 0f
        }
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount <= 0 ||
            inputAudioFormat.bytesPerFrame <= 0 ||
            !ByteUtils.isSupportedEncoding(inputAudioFormat.encoding)
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val channelCount = inputAudioFormat.channelCount
        val bytesPerFrame = inputAudioFormat.bytesPerFrame
        val encoding = inputAudioFormat.encoding

        if (!targetEnabled ||
            channelCount <= 0 ||
            bytesPerFrame <= 0 ||
            !ByteUtils.isSupportedEncoding(encoding)
        ) {
            copyThrough(inputBuffer, remaining)
            return
        }

        if (frameScratch.size < channelCount) {
            frameScratch = FloatArray(channelCount)
        }
        val scratch = frameScratch

        val outputBuffer = replaceOutputBuffer(remaining)
        val frameCount = remaining / bytesPerFrame
        val attack = attackCoeff
        val release = releaseCoeff

        var gain = envelopeGain
        var minGainInBuffer = 1.0

        repeat(frameCount) {
            var framePeak = 0.0
            for (ch in 0 until channelCount) {
                val sample = ByteUtils.readSample(inputBuffer, encoding)
                scratch[ch] = sample
                framePeak = max(framePeak, abs(sample.toDouble()))
            }

            val desiredGain = computeDesiredGain(framePeak)
            gain = if (desiredGain < gain) {
                gain + (desiredGain - gain) * attack
            } else {
                gain + (desiredGain - gain) * release
            }
            if (gain > 0.99999 && desiredGain == 1.0) {
                gain = 1.0
            }
            if (gain < minGainInBuffer) {
                minGainInBuffer = gain
            }

            for (ch in 0 until channelCount) {
                val scaled = scratch[ch].toDouble() * gain
                val safeSample = softCeiling(scaled).toFloat()
                ByteUtils.writeSample(outputBuffer, safeSample, encoding)
            }
        }

        envelopeGain = gain
        latestGainReductionDb = if (minGainInBuffer < 0.999) {
            (20.0 * log10(minGainInBuffer)).toFloat()
        } else {
            0f
        }

        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        val sampleRate = inputAudioFormat.sampleRate
        if (sampleRate > 0) {
            attackCoeff = 1.0 - exp(-1.0 / (ATTACK_SECONDS * sampleRate))
            releaseCoeff = 1.0 - exp(-1.0 / (RELEASE_SECONDS * sampleRate))
        } else {
            attackCoeff = 1.0
            releaseCoeff = 1.0
        }
        envelopeGain = 1.0
        latestGainReductionDb = 0f
    }

    override fun onReset() {
        envelopeGain = 1.0
        attackCoeff = 1.0
        releaseCoeff = 1.0
        latestGainReductionDb = 0f
        frameScratch = FloatArray(0)
    }

    private fun copyThrough(inputBuffer: ByteBuffer, remaining: Int) {
        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
    }

    companion object {
        /** -1.5 dBFS soft-knee onset; below this level the limiter is bit-exact unity. */
        internal const val KNEE_START = 0.841395

        /** -0.35 dBFS target ceiling for envelope gain reduction. */
        internal const val TARGET_CEILING = 0.960505

        /** -0.15 dBFS absolute soft-clipped ceiling for transient safety. */
        internal const val HARD_CEILING = 0.982879

        private const val ATTACK_SECONDS = 0.0005
        private const val RELEASE_SECONDS = 0.060

        internal fun computeDesiredGain(peak: Double): Double {
            if (peak <= KNEE_START) return 1.0
            val excess = peak - KNEE_START
            val headroom = TARGET_CEILING - KNEE_START
            val compressedPeak = KNEE_START + headroom * tanh(excess / headroom)
            return (compressedPeak / peak).coerceIn(0.05, 1.0)
        }

        internal fun softCeiling(sample: Double): Double {
            val magnitude = abs(sample)
            if (magnitude <= TARGET_CEILING) return sample
            val span = HARD_CEILING - TARGET_CEILING
            val shaped = TARGET_CEILING + span * tanh((magnitude - TARGET_CEILING) / span)
            return sign(sample) * shaped.coerceAtMost(HARD_CEILING)
        }
    }
}
