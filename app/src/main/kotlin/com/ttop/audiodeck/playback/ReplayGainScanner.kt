/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.playback

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import com.kyant.taglib.TagLib
import com.ttop.audiodeck.data.local.ReplayGainTagExtractor
import com.ttop.audiodeck.data.model.replaygain.ReplayGain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

data class ReplayGainScanState(
    val isScanning: Boolean = false,
    val isPreparing: Boolean = false,
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val currentTitle: String = "",
    val taggedCount: Int = 0,
    val skippedCount: Int = 0,
    val pendingWriteUris: List<Uri> = emptyList(),
    val statusMessage: String? = null
) {
    val progress: Float
        get() = if (totalCount > 0) (currentIndex.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Built-in ITU-R BS.1770-4 / EBU R128 loudness and peak scanner that writes
 * standard ReplayGain 2.0 (-18 LUFS reference) tags directly to audio files via TagLib.
 */
object ReplayGainScanner {

    private const val TAG = "ReplayGainScanner"
    const val REPLAYGAIN_REFERENCE_LUFS = -18.0
    private const val ABSOLUTE_GATE_LUFS = -70.0
    private const val RELATIVE_GATE_OFFSET_LU = -10.0

    private const val TAG_TRACK_GAIN = "REPLAYGAIN_TRACK_GAIN"
    private const val TAG_TRACK_PEAK = "REPLAYGAIN_TRACK_PEAK"

    suspend fun scanSong(context: Context, uri: Uri): ReplayGain? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return@withContext null

            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return@withContext null
            var sampleRate = if (audioFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44100
            }
            var channelCount = if (audioFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                2
            }

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            var accumulator = LoudnessAccumulator(sampleRate, channelCount)
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var scratch = ShortArray(8192)

            while (!outputDone) {
                currentCoroutineContext().ensureActive()

                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(10_000L)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                        if (inputBuffer != null) {
                            val readSize = extractor.readSampleData(inputBuffer, 0)
                            if (readSize < 0) {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    readSize,
                                    extractor.sampleTime.coerceAtLeast(0L),
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                when (val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)) {
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = codec.outputFormat
                        val newRate = if (outFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            outFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        } else sampleRate
                        val newChannels = if (outFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            outFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        } else channelCount
                        if (newRate != sampleRate || newChannels != channelCount) {
                            sampleRate = newRate
                            channelCount = newChannels
                            accumulator = LoudnessAccumulator(sampleRate, channelCount)
                        }
                    }

                    MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        // Continue pumping buffers
                    }

                    else -> if (outputIndex >= 0) {
                        val outputBuffer = codec.getOutputBuffer(outputIndex)
                        if (outputBuffer != null && bufferInfo.size > 0) {
                            outputBuffer.position(bufferInfo.offset)
                            outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outputBuffer.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val count = shortBuf.remaining()
                            if (scratch.size < count) {
                                scratch = ShortArray(count)
                            }
                            shortBuf.get(scratch, 0, count)
                            accumulator.processInterleavedPcm16(scratch, count)
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            accumulator.finish()
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            Log.w(TAG, "Failed to scan loudness for $uri", t)
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    suspend fun writeReplayGainTags(
        context: Context,
        uri: Uri,
        gain: ReplayGain
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "rw")?.use { fd ->
                val props = TagLib.getMetadata(fd.dup().detachFd(), false)
                    ?.propertyMap ?: hashMapOf()

                // Remove any duplicate case variants before writing canonical keys
                val toRemove = props.keys.filter {
                    it.equals(TAG_TRACK_GAIN, ignoreCase = true) ||
                        it.equals(TAG_TRACK_PEAK, ignoreCase = true)
                }
                toRemove.forEach { props.remove(it) }

                props[TAG_TRACK_GAIN] = arrayOf(String.format(Locale.US, "%+.2f dB", gain.trackGain))
                props[TAG_TRACK_PEAK] = arrayOf(String.format(Locale.US, "%.6f", gain.trackPeak))

                val cleaned = props.filterValues { it.isNotEmpty() }
                    .mapValuesTo(hashMapOf()) { it.value }

                val saved = TagLib.savePropertyMap(fd.dup().detachFd(), cleaned)
                if (saved) {
                    ReplayGainTagExtractor.clearCache()
                }
                saved
            } ?: false
        }.onFailure {
            Log.w(TAG, "Failed to write ReplayGain tags to $uri", it)
        }.getOrDefault(false)
    }

    /**
     * Pure JVM ITU-R BS.1770-4 K-weighted loudness & sample peak accumulator.
     */
    internal class LoudnessAccumulator(
        sampleRate: Int,
        channelCount: Int
    ) {
        private val safeRate = sampleRate.coerceIn(8000, 384000)
        private val safeChannels = channelCount.coerceIn(1, 8)

        private val preFilters = Array(safeChannels) { createPreFilter(safeRate) }
        private val rlbFilters = Array(safeChannels) { createRlbFilter(safeRate) }

        // 100 ms hop, 400 ms block = 4 hops
        private val hopFrames = (safeRate / 10).coerceAtLeast(1)
        private val hopChannelEnergies = DoubleArray(safeChannels)
        private var framesInHop = 0

        // Ring buffer of last 4 hops (each hop holds mean-square energy summed across weighted channels)
        private val recentHopWeightedMeans = DoubleArray(4)
        private var totalCompletedHops = 0

        private val blockEnergies = ArrayList<Double>(256)
        private var samplePeak = 0.0
        private var totalFrames = 0L
        private var fallbackSumEnergy = 0.0

        fun processInterleavedPcm16(samples: ShortArray, sampleCount: Int = samples.size) {
            val frames = (sampleCount.coerceAtMost(samples.size)) / safeChannels
            var idx = 0
            repeat(frames) {
                for (ch in 0 until safeChannels) {
                    val raw = samples[idx++].toDouble() / 32768.0
                    val absVal = abs(raw)
                    if (absVal > samplePeak) samplePeak = absVal

                    val filtered = rlbFilters[ch].process(preFilters[ch].process(raw))
                    val sq = filtered * filtered
                    hopChannelEnergies[ch] += sq
                    fallbackSumEnergy += sq * channelWeight(ch, safeChannels)
                }
                framesInHop++
                totalFrames++

                if (framesInHop >= hopFrames) {
                    flushHop()
                }
            }
        }

        private fun flushHop() {
            var weightedMean = 0.0
            for (ch in 0 until safeChannels) {
                val chMean = hopChannelEnergies[ch] / framesInHop.toDouble()
                weightedMean += chMean * channelWeight(ch, safeChannels)
                hopChannelEnergies[ch] = 0.0
            }
            framesInHop = 0

            recentHopWeightedMeans[totalCompletedHops % 4] = weightedMean
            totalCompletedHops++

            if (totalCompletedHops >= 4) {
                val blockMean = (recentHopWeightedMeans[0] +
                    recentHopWeightedMeans[1] +
                    recentHopWeightedMeans[2] +
                    recentHopWeightedMeans[3]) / 4.0
                blockEnergies.add(blockMean)
            }
        }

        fun finish(): ReplayGain? {
            if (totalFrames == 0L) return null

            val integratedEnergy = if (blockEnergies.isNotEmpty()) {
                // Step 1: Absolute gate at -70 LKFS
                val absThreshold = 10.0.pow((ABSOLUTE_GATE_LUFS + 0.691) / 10.0)
                val absGated = blockEnergies.filter { it > absThreshold }
                if (absGated.isEmpty()) {
                    return null
                }
                val ungatedMean = absGated.average()
                val ungatedLoudness = -0.691 + 10.0 * log10(ungatedMean)

                // Step 2: Relative gate at -10 LU below ungated loudness
                val relThreshold = 10.0.pow(((ungatedLoudness + RELATIVE_GATE_OFFSET_LU) + 0.691) / 10.0)
                val relGated = absGated.filter { it > relThreshold }
                if (relGated.isEmpty()) ungatedMean else relGated.average()
            } else {
                // Short clip (<400ms): fall back to overall weighted mean energy
                val mean = fallbackSumEnergy / totalFrames.toDouble()
                if (mean <= 1e-12) return null
                mean
            }

            if (integratedEnergy <= 1e-12) return null
            val integratedLufs = -0.691 + 10.0 * log10(integratedEnergy)
            val trackGain = (REPLAYGAIN_REFERENCE_LUFS - integratedLufs)
                .toFloat()
                .coerceIn(-24f, 24f)
            val trackPeak = samplePeak.toFloat().coerceIn(0f, 1f)

            return ReplayGain(
                albumGain = 0f,
                trackGain = trackGain,
                albumPeak = 1f,
                trackPeak = trackPeak
            )
        }
    }

    private fun channelWeight(channelIndex: Int, channelCount: Int): Double {
        // ITU-R BS.1770-4 channel weights: L/R/C = 1.0, LFE (idx 3 in 5.1) = 0.0, Ls/Rs = 1.41
        return when {
            channelCount <= 2 -> 1.0
            channelCount == 6 && channelIndex == 3 -> 0.0 // LFE
            channelCount >= 5 && channelIndex >= 4 -> 1.41
            else -> 1.0
        }
    }

    private class BiquadFilter(
        private val b0: Double,
        private val b1: Double,
        private val b2: Double,
        private val a1: Double,
        private val a2: Double
    ) {
        private var z1 = 0.0
        private var z2 = 0.0

        fun process(input: Double): Double {
            val out = input * b0 + z1
            z1 = input * b1 - out * a1 + z2
            z2 = input * b2 - out * a2
            return out
        }
    }

    /**
     * ITU-R BS.1770-4 Stage 1 high-shelf pre-filter (+4 dB above ~1.68 kHz),
     * generalized via bilinear transform for any sample rate.
     */
    private fun createPreFilter(sampleRate: Int): BiquadFilter {
        val db = 3.999843853973347
        val f0 = 1681.974450955533
        val q = 0.7071752369554196
        val k = kotlin.math.tan(PI * f0 / sampleRate.toDouble())
        val vh = 10.0.pow(db / 20.0)
        val vb = vh.pow(0.4996667741545416)
        val a0 = 1.0 + k / q + k * k
        val b0 = (vh + vb * k / q + k * k) / a0
        val b1 = 2.0 * (k * k - vh) / a0
        val b2 = (vh - vb * k / q + k * k) / a0
        val a1 = 2.0 * (k * k - 1.0) / a0
        val a2 = (1.0 - k / q + k * k) / a0
        return BiquadFilter(b0, b1, b2, a1, a2)
    }

    /**
     * ITU-R BS.1770-4 Stage 2 RLB high-pass weighting filter (~38 Hz),
     * generalized via bilinear transform for any sample rate.
     */
    private fun createRlbFilter(sampleRate: Int): BiquadFilter {
        val f0 = 38.13547087602444
        val q = 0.5003270373238773
        val k = kotlin.math.tan(PI * f0 / sampleRate.toDouble())
        val a0 = 1.0 + k / q + k * k
        val b0 = 1.0 / a0
        val b1 = -2.0 / a0
        val b2 = 1.0 / a0
        val a1 = 2.0 * (k * k - 1.0) / a0
        val a2 = (1.0 - k / q + k * k) / a0
        return BiquadFilter(b0, b1, b2, a1, a2)
    }
}
