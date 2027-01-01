package com.ttop.audiodeck.playback.processor

import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.ttop.audiodeck.core.model.equalizer.CrossfeedMode
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/**
 * BS2B (Bauer Stereophonic-to-Binaural) headphone crossfeed processor.
 *
 * Feeds a low-passed fraction of each stereo channel into the opposite ear while applying a
 * complementary high-shelf to the direct channel:
 *
 * ```
 * lpL[n] = (1 - alpha) * L[n] + alpha * lpL[n - 1]
 * lpR[n] = (1 - alpha) * R[n] + alpha * lpR[n - 1]
 * outL[n] = L[n] + g * (lpR[n] - lpL[n])
 * outR[n] = R[n] + g * (lpL[n] - lpR[n])
 * ```
 *
 * Properties:
 * - Centered / mono signals (L == R) pass with exact unity gain (0 dB) at every frequency.
 * - At DC, the ratio of direct to crossfed channel equals `10^(feedDb / 20)`.
 * - High frequencies above [CrossfeedMode.cutoffHz] retain natural stereo separation.
 * - Since `0 <= g < 0.5`, full-scale signals cannot clip.
 * - When [CrossfeedMode.Off] is settled, input buffers are copied through bit-exactly.
 * - Smoothly ramps [currentMix] over ~10 ms to prevent clicks when toggling or changing presets.
 */
@OptIn(UnstableApi::class)
class CrossfeedAudioProcessor(
    initialMode: CrossfeedMode = CrossfeedMode.Off
) : BaseAudioProcessor() {

    @Volatile
    private var targetMode: CrossfeedMode = initialMode

    // Audio-thread state (only touched in onConfigure/onFlush/onReset/queueInput).
    private var activeFilterMode: CrossfeedMode = initialMode
    private var alpha: Double = 0.0
    private var oneMinusAlpha: Double = 1.0
    private var lpL: Double = 0.0
    private var lpR: Double = 0.0
    private var currentMix: Double = mixForMode(initialMode)
    private var rampCoefficient: Double = 1.0

    val mode: CrossfeedMode
        get() = targetMode

    fun setMode(mode: CrossfeedMode) {
        targetMode = mode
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

        // Crossfeed only applies to stereo (or multi-channel front L/R). Pass mono/unsupported through.
        if (channelCount < 2 ||
            bytesPerFrame <= 0 ||
            !ByteUtils.isSupportedEncoding(encoding)
        ) {
            copyThrough(inputBuffer, remaining)
            return
        }

        val desiredMode = targetMode
        val targetMix = mixForMode(desiredMode)

        // Update filter cutoff coefficient if switching to a different active preset.
        if (desiredMode.isOn && desiredMode != activeFilterMode) {
            activeFilterMode = desiredMode
            updateFilterCoefficients(desiredMode, inputAudioFormat.sampleRate)
        }

        // Bit-exact bypass when Off and ramp has settled to zero.
        if (!desiredMode.isOn && currentMix == 0.0) {
            copyThrough(inputBuffer, remaining)
            return
        }

        val outputBuffer = replaceOutputBuffer(remaining)
        val frameCount = remaining / bytesPerFrame
        val a = alpha
        val oneMinusA = oneMinusAlpha
        val ramp = rampCoefficient

        var mix = currentMix
        var stateL = lpL
        var stateR = lpR

        repeat(frameCount) {
            mix = nextMix(mix, targetMix, ramp)

            val inL = ByteUtils.readSample(inputBuffer, encoding).toDouble()
            val inR = ByteUtils.readSample(inputBuffer, encoding).toDouble()

            stateL = oneMinusA * inL + a * stateL
            stateR = oneMinusA * inR + a * stateR

            val delta = mix * (stateR - stateL)
            val outL = (inL + delta).toFloat()
            val outR = (inR - delta).toFloat()

            ByteUtils.writeSample(outputBuffer, outL, encoding)
            ByteUtils.writeSample(outputBuffer, outR, encoding)

            // Pass any channels beyond front L/R through untouched.
            repeat(channelCount - 2) {
                ByteUtils.writeSample(
                    outputBuffer,
                    ByteUtils.readSample(inputBuffer, encoding),
                    encoding
                )
            }
        }

        currentMix = mix
        lpL = if (desiredMode.isOn || mix > 0.0) stateL else 0.0
        lpR = if (desiredMode.isOn || mix > 0.0) stateR else 0.0

        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        val sampleRate = inputAudioFormat.sampleRate
        rampCoefficient = if (sampleRate > 0) {
            1.0 - exp(-1.0 / (CROSSFEED_RAMP_SECONDS * sampleRate))
        } else {
            1.0
        }
        val mode = targetMode
        activeFilterMode = mode
        updateFilterCoefficients(mode, sampleRate)
        currentMix = mixForMode(mode)
        lpL = 0.0
        lpR = 0.0
    }

    override fun onReset() {
        activeFilterMode = CrossfeedMode.Off
        alpha = 0.0
        oneMinusAlpha = 1.0
        lpL = 0.0
        lpR = 0.0
        currentMix = 0.0
        rampCoefficient = 1.0
    }

    private fun updateFilterCoefficients(mode: CrossfeedMode, sampleRate: Int) {
        if (!mode.isOn || sampleRate <= 0) {
            alpha = 0.0
            oneMinusAlpha = 1.0
            return
        }
        val a = exp(-2.0 * PI * mode.cutoffHz.toDouble() / sampleRate.toDouble())
            .coerceIn(0.0, 0.999999)
        alpha = a
        oneMinusAlpha = 1.0 - a
    }

    private fun nextMix(current: Double, target: Double, coefficient: Double): Double {
        if (current == target) return target
        val next = current + (target - current) * coefficient
        return if (abs(target - next) <= MIX_EPSILON) target else next
    }

    private fun copyThrough(inputBuffer: ByteBuffer, remaining: Int) {
        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
    }

    companion object {
        private const val CROSSFEED_RAMP_SECONDS = 0.010
        private const val MIX_EPSILON = 1.0e-5

        /**
         * Returns the BS2B low-frequency crossfeed mix factor `g` such that
         * `(1 - g) / g = 10^(feedDb / 20)`.
         */
        internal fun mixForMode(mode: CrossfeedMode): Double {
            if (!mode.isOn) return 0.0
            val ratio = 10.0.pow(mode.feedDb.toDouble() / 20.0)
            return 1.0 / (1.0 + ratio)
        }
    }
}
