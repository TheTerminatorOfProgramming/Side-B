package com.ttop.audiodeck.playback.processor

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Timeline
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.ttop.audiodeck.data.local.ReplayGainTagExtractor
import com.ttop.audiodeck.data.model.replaygain.ReplayGain
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import com.ttop.audiodeck.playback.contentUri
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow

@OptIn(UnstableApi::class)
class ReplayGainAudioProcessor(
    @Volatile var mode: ReplayGainMode = ReplayGainMode.Off,
    @Volatile var preAmpGain: Float = 0f,
    @Volatile var preAmpGainWithoutTag: Float = 0f
) : BaseAudioProcessor() {

    private val period = Timeline.Period()
    private val window = Timeline.Window()

    private var currentUri: Uri? = null

    @Volatile
    private var currentGain: ReplayGain? = null

    // Only touched on the audio thread (configure / flush / reset / queueInput).
    private var currentLinearGain: Float = 1.0f
    private var rampCoefficient: Float = 1.0f

    internal val gain: Float
        get() {
            if (mode == ReplayGainMode.Off) return 0f

            val rg = currentGain ?: return preAmpGainWithoutTag
            val hasTag: Boolean
            var adjustDB: Float
            var peak: Float

            when (mode) {
                ReplayGainMode.Album -> {
                    when {
                        rg.hasAlbumGain -> {
                            hasTag = true
                            adjustDB = rg.albumGain
                            peak = if (rg.albumPeak != 1f) rg.albumPeak else rg.trackPeak
                        }
                        rg.hasTrackGain -> {
                            hasTag = true
                            adjustDB = rg.trackGain
                            peak = if (rg.trackPeak != 1f) rg.trackPeak else rg.albumPeak
                        }
                        else -> {
                            hasTag = false
                            adjustDB = 0f
                            peak = 1f
                        }
                    }
                }

                ReplayGainMode.Track -> {
                    when {
                        rg.hasTrackGain -> {
                            hasTag = true
                            adjustDB = rg.trackGain
                            peak = if (rg.trackPeak != 1f) rg.trackPeak else rg.albumPeak
                        }
                        rg.hasAlbumGain -> {
                            hasTag = true
                            adjustDB = rg.albumGain
                            peak = if (rg.albumPeak != 1f) rg.albumPeak else rg.trackPeak
                        }
                        else -> {
                            hasTag = false
                            adjustDB = 0f
                            peak = 1f
                        }
                    }
                }

                ReplayGainMode.Off -> return 0f
            }

            if (!hasTag) {
                adjustDB = preAmpGainWithoutTag
            } else {
                adjustDB += preAmpGain

                if (peak > 0f) {
                    val peakDB = -20f * log10(peak.toDouble()).toFloat()
                    adjustDB = min(adjustDB, peakDB)
                }
            }

            return adjustDB
        }

    /** Ignored once the pipeline moved past [uri], so a late read cannot scale the wrong track. */
    @Synchronized
    fun submitGain(uri: Uri?, replayGain: ReplayGain) {
        val expectedUri = currentUri
        if (expectedUri == null || expectedUri == uri) {
            currentGain = replayGain
        }
    }

    /** Runs before the new item's first buffer, so the gain applies from its very first sample. */
    @Synchronized
    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        val uri = streamMetadata.resolveMediaUri()
        currentUri = uri
        // Peek only; a tag read would block the audio thread. Clear stale gain when URI is absent.
        currentGain = if (uri != null) ReplayGainTagExtractor.peek(uri) else null
        rampCoefficient = if (inputAudioFormat.sampleRate > 0) {
            1.0f - exp(-1.0f / (GAIN_RAMP_SECONDS * inputAudioFormat.sampleRate))
        } else {
            1.0f
        }
        currentLinearGain = targetLinearGain()
    }

    @Synchronized
    override fun onReset() {
        currentUri = null
        currentGain = null
        currentLinearGain = 1.0f
        rampCoefficient = 1.0f
    }

    private fun AudioProcessor.StreamMetadata.resolveMediaUri(): Uri? {
        val periodUid = periodUid ?: return null
        if (timeline.isEmpty || timeline.getIndexOfPeriod(periodUid) == C.INDEX_UNSET) return null
        val windowIndex = timeline.getPeriodByUid(periodUid, period).windowIndex
        if (windowIndex !in 0 until timeline.windowCount) return null
        return timeline.getWindow(windowIndex, window).mediaItem.contentUri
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
        if (channelCount <= 0 ||
            bytesPerFrame <= 0 ||
            !ByteUtils.isSupportedEncoding(encoding)
        ) {
            copyThrough(inputBuffer, remaining)
            return
        }

        val targetDelta = targetLinearGain()
        if (targetDelta == 1.0f && currentLinearGain == 1.0f) {
            copyThrough(inputBuffer, remaining)
            return
        }

        val frameCount = remaining / bytesPerFrame
        val outputBuffer = replaceOutputBuffer(remaining)
        val coefficient = rampCoefficient
        var linear = currentLinearGain

        repeat(frameCount) {
            linear = nextGain(linear, targetDelta, coefficient)
            repeat(channelCount) {
                val sample = ByteUtils.readSample(inputBuffer, encoding) * linear
                ByteUtils.writeSample(outputBuffer, sample, encoding)
            }
        }

        currentLinearGain = linear

        // Copy a trailing partial frame, if any.
        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
    }

    private fun targetLinearGain(): Float {
        val gainDB = gain
        if (gainDB == 0f) return 1.0f
        val delta = 10.0.pow(gainDB / 20.0).toFloat()
        return if (delta.isFinite() && delta >= 0f) delta else 1.0f
    }

    private fun nextGain(current: Float, target: Float, coefficient: Float): Float {
        if (current == target) return target
        val next = current + (target - current) * coefficient
        return if (abs(target - next) <= GAIN_EPSILON) target else next
    }

    private fun copyThrough(inputBuffer: ByteBuffer, remaining: Int) {
        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
    }

    private companion object {
        const val GAIN_RAMP_SECONDS = 0.010f
        const val GAIN_EPSILON = 1.0e-4f
    }
}
