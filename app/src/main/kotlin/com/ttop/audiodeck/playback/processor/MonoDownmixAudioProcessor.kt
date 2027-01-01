package com.ttop.audiodeck.playback.processor

import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.exp

/**
 * Click-free stereo/multi-channel to mono downmix audio processor.
 *
 * Sums all active channels equally (`mean = sum / channelCount`) and writes the resulting
 * mono sample to every output channel while smoothly ramping the wet/dry mix over ~10 ms
 * to avoid clicks when toggling during playback.
 *
 * When disabled and settled, input buffers are copied through bit-exactly.
 */
@OptIn(UnstableApi::class)
class MonoDownmixAudioProcessor(
    initialEnabled: Boolean = false
) : BaseAudioProcessor() {

    @Volatile
    private var targetEnabled: Boolean = initialEnabled

    // Audio-thread state
    private var currentMix: Double = if (initialEnabled) 1.0 else 0.0
    private var rampCoefficient: Double = 1.0
    private var frameScratch: FloatArray = FloatArray(0)

    val isEnabled: Boolean
        get() = targetEnabled

    fun setEnabled(enabled: Boolean) {
        targetEnabled = enabled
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

        // Mono or unsupported formats pass through untouched.
        if (channelCount < 2 ||
            bytesPerFrame <= 0 ||
            !ByteUtils.isSupportedEncoding(encoding)
        ) {
            copyThrough(inputBuffer, remaining)
            return
        }

        val desired = targetEnabled
        val targetMix = if (desired) 1.0 else 0.0

        // Bit-exact bypass once disabled and ramp settled.
        if (!desired && currentMix == 0.0) {
            copyThrough(inputBuffer, remaining)
            return
        }

        if (frameScratch.size < channelCount) {
            frameScratch = FloatArray(channelCount)
        }
        val scratch = frameScratch
        val invChannels = 1.0 / channelCount.toDouble()

        val outputBuffer = replaceOutputBuffer(remaining)
        val frameCount = remaining / bytesPerFrame
        val ramp = rampCoefficient
        var mix = currentMix

        repeat(frameCount) {
            mix = nextMix(mix, targetMix, ramp)
            val dry = 1.0 - mix

            var sum = 0.0
            for (ch in 0 until channelCount) {
                val sample = ByteUtils.readSample(inputBuffer, encoding)
                scratch[ch] = sample
                sum += sample.toDouble()
            }
            val mono = sum * invChannels
            for (ch in 0 until channelCount) {
                val out = (scratch[ch].toDouble() * dry + mono * mix).toFloat()
                ByteUtils.writeSample(outputBuffer, out, encoding)
            }
        }

        currentMix = mix

        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        val sampleRate = inputAudioFormat.sampleRate
        rampCoefficient = if (sampleRate > 0) {
            1.0 - exp(-1.0 / (RAMP_SECONDS * sampleRate))
        } else {
            1.0
        }
        currentMix = if (targetEnabled) 1.0 else 0.0
    }

    override fun onReset() {
        currentMix = 0.0
        rampCoefficient = 1.0
        frameScratch = FloatArray(0)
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
        private const val RAMP_SECONDS = 0.010
        private const val MIX_EPSILON = 1.0e-5
    }
}
