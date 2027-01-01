/*
 * Copyright (c) 2026 Side-B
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
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import android.util.LruCache
import com.ttop.audiodeck.playback.extractor.AiffPcmDecoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Extracts and caches real audio waveform amplitudes from local tracks using
 * [MediaExtractor] + [MediaCodec], sampling evenly spaced windows across the track
 * so extraction finishes quickly even for long lossless files.
 */
object WaveformExtractor {

    private const val TAG = "WaveformExtractor"
    private const val CACHE_DIR_NAME = "waveforms"
    private const val CACHE_VERSION = 1
    private const val DEFAULT_BUCKETS = 96
    private const val MAX_DISK_CACHE_FILES = 300

    private val memoryCache = LruCache<String, FloatArray>(64)
    private val extractionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap<String, Deferred<FloatArray?>>()

    private fun cacheKey(songId: Long, dateModified: Long, bucketCount: Int): String =
        "${songId}_${dateModified}_$bucketCount"

    /**
     * Synchronous in-memory cache lookup so UI can render cached waveforms on frame 0
     * without flashing a placeholder waveform.
     */
    fun getCachedWaveform(
        songId: Long,
        dateModified: Long,
        bucketCount: Int = DEFAULT_BUCKETS
    ): FloatArray? {
        if (songId <= 0L || bucketCount <= 0) return null
        return memoryCache.get(cacheKey(songId, dateModified, bucketCount))
    }

    suspend fun extractWaveform(
        context: Context,
        songId: Long,
        uri: Uri,
        dateModified: Long,
        bucketCount: Int = DEFAULT_BUCKETS
    ): FloatArray? {
        if (songId <= 0L || bucketCount <= 0) return null

        val key = cacheKey(songId, dateModified, bucketCount)
        memoryCache.get(key)?.let { return it }

        val appContext = context.applicationContext
        val deferred = inFlight.computeIfAbsent(key) {
            extractionScope.async {
                try {
                    memoryCache.get(key)?.let { return@async it }

                    val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
                    val cacheFile = File(cacheDir, "$key.bin")
                    readFromDisk(cacheFile)?.let { cached ->
                        memoryCache.put(key, cached)
                        return@async cached
                    }

                    val extracted = runCatching {
                        decodeWaveformSampled(appContext, uri, bucketCount)
                    }.onFailure {
                        Log.w(TAG, "Failed to extract waveform via MediaExtractor for song=$songId uri=$uri", it)
                    }.getOrNull() ?: runCatching {
                        decodeWaveformFromAiff(appContext, uri, bucketCount)
                    }.onFailure {
                        Log.w(TAG, "Failed AIFF waveform fallback for song=$songId uri=$uri", it)
                    }.getOrNull()

                    if (extracted != null) {
                        memoryCache.put(key, extracted)
                        writeToDisk(cacheFile, extracted)
                        trimDiskCache(cacheDir)
                    }
                    extracted
                } finally {
                    inFlight.remove(key)
                }
            }
        }
        return deferred.await()
    }

    private suspend fun decodeWaveformSampled(
        context: Context,
        uri: Uri,
        bucketCount: Int
    ): FloatArray? {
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
            if (audioTrackIndex < 0 || audioFormat == null) return null

            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return null
            val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            if (durationUs <= 0L) return null

            extractor.selectTrack(audioTrackIndex)
            codec = createAudioDecoder(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            var pcmEncoding = if (audioFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                audioFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else {
                AudioFormat.ENCODING_PCM_16BIT
            }

            val rawPeaks = FloatArray(bucketCount)
            val bufferInfo = MediaCodec.BufferInfo()
            val stepUs = durationUs / bucketCount

            for (bucket in 0 until bucketCount) {
                currentCoroutineContext().ensureActive()

                val targetUs = (bucket * stepUs + stepUs / 2L).coerceIn(0L, (durationUs - 1L).coerceAtLeast(0L))
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var sumSquares = 0.0
                var sampleCount = 0
                var decodedFrames = 0
                var inputDone = false
                var attempts = 0

                while (decodedFrames < 2 && attempts < 48) {
                    attempts++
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

                    val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val outFormat = codec.outputFormat
                        if (outFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    } else if (outputIndex >= 0) {
                        val outputBuffer = codec.getOutputBuffer(outputIndex)
                        if (outputBuffer != null && bufferInfo.size > 0) {
                            outputBuffer.position(bufferInfo.offset)
                            outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            val slice = outputBuffer.slice().order(ByteOrder.LITTLE_ENDIAN)
                            when (pcmEncoding) {
                                AudioFormat.ENCODING_PCM_FLOAT -> {
                                    val floatBuf = slice.asFloatBuffer()
                                    val count = floatBuf.remaining()
                                    var idx = 0
                                    while (idx < count) {
                                        val rawSample = floatBuf.get(idx).toDouble()
                                        val s = if (rawSample.isFinite()) rawSample.coerceIn(-1.0, 1.0) else 0.0
                                        sumSquares += s * s
                                        sampleCount++
                                        idx += 4
                                    }
                                }

                                AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
                                    val count = slice.remaining() / 3
                                    var idx = 0
                                    while (idx < count) {
                                        val p = idx * 3
                                        val b0 = slice.get(p).toInt() and 0xFF
                                        val b1 = slice.get(p + 1).toInt() and 0xFF
                                        val b2 = slice.get(p + 2).toInt()
                                        val s = ((b2 shl 16) or (b1 shl 8) or b0).toDouble() / 8388608.0
                                        sumSquares += s * s
                                        sampleCount++
                                        idx += 4
                                    }
                                }

                                AudioFormat.ENCODING_PCM_32BIT -> {
                                    val intBuf = slice.asIntBuffer()
                                    val count = intBuf.remaining()
                                    var idx = 0
                                    while (idx < count) {
                                        val s = intBuf.get(idx).toDouble() / 2147483648.0
                                        sumSquares += s * s
                                        sampleCount++
                                        idx += 4
                                    }
                                }

                                AudioFormat.ENCODING_PCM_8BIT -> {
                                    val count = slice.remaining()
                                    var idx = 0
                                    while (idx < count) {
                                        val s = ((slice.get(idx).toInt() and 0xFF) - 128) / 128.0
                                        sumSquares += s * s
                                        sampleCount++
                                        idx += 4
                                    }
                                }

                                else -> {
                                    val shortBuf = slice.asShortBuffer()
                                    val count = shortBuf.remaining()
                                    // Sub-sample every 4th PCM sample for speed while keeping RMS accurate
                                    var idx = 0
                                    while (idx < count) {
                                        val s = shortBuf.get(idx).toDouble() / 32768.0
                                        sumSquares += s * s
                                        sampleCount++
                                        idx += 4
                                    }
                                }
                            }
                            decodedFrames++
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    } else if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                        break
                    }
                }

                rawPeaks[bucket] = if (sampleCount > 0) {
                    sqrt(sumSquares / sampleCount).toFloat()
                } else {
                    0f
                }
            }

            if (rawPeaks.all { it == 0f }) return null
            return normalizePeaks(interpolateMissingPeaks(rawPeaks))
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun decodeWaveformFromAiff(
        context: Context,
        uri: Uri,
        bucketCount: Int
    ): FloatArray? {
        val rawPeaks = context.contentResolver.openInputStream(uri)?.buffered()?.use { stream ->
            AiffPcmDecoder.extractRawRmsPeaks(stream, bucketCount)
        } ?: return null
        return normalizePeaks(interpolateMissingPeaks(rawPeaks))
    }

    /**
     * Fills isolated single-bucket zero dips caused by decoder priming/seek misses
     * without smoothing away genuine multi-bucket silent passages.
     */
    internal fun interpolateMissingPeaks(raw: FloatArray): FloatArray {
        if (raw.size < 3) return raw.copyOf()
        val result = raw.copyOf()
        for (i in 1 until raw.lastIndex) {
            if (raw[i] == 0f && raw[i - 1] > 0f && raw[i + 1] > 0f) {
                result[i] = (raw[i - 1] + raw[i + 1]) * 0.5f
            }
        }
        return result
    }

    private fun createAudioDecoder(mime: String): MediaCodec {
        if (mime.equals("audio/alac", ignoreCase = true)) {
            val softwareName = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
                .firstOrNull { info ->
                    !info.isEncoder &&
                        info.isSoftwareOnly &&
                        info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
                }?.name
            if (softwareName != null) {
                return MediaCodec.createByCodecName(softwareName)
            }
        }
        return MediaCodec.createDecoderByType(mime)
    }

    /**
     * Computes RMS peaks from a raw 16-bit PCM array split into [bucketCount] buckets.
     */
    internal fun computeRmsPeaks(
        samples: ShortArray,
        sampleCount: Int = samples.size,
        bucketCount: Int
    ): FloatArray {
        if (bucketCount <= 0 || sampleCount <= 0) return FloatArray(bucketCount.coerceAtLeast(0))
        val safeCount = sampleCount.coerceAtMost(samples.size)
        val raw = FloatArray(bucketCount)
        val samplesPerBucket = safeCount.toDouble() / bucketCount.toDouble()
        for (b in 0 until bucketCount) {
            val start = floor(b * samplesPerBucket).toInt().coerceIn(0, safeCount - 1)
            val end = floor((b + 1) * samplesPerBucket).toInt().coerceIn(start + 1, safeCount)
            var sumSq = 0.0
            for (i in start until end) {
                val normalized = samples[i].toDouble() / 32768.0
                sumSq += normalized * normalized
            }
            raw[b] = sqrt(sumSq / (end - start)).toFloat()
        }
        return normalizePeaks(raw)
    }

    /**
     * Normalizes raw RMS peak magnitudes into visual bar heights in [minHeight, 1.0f]
     * using 95th-percentile scaling and a gentle perceptual curve so dynamic tracks
     * remain readable without pegging every bar at maximum height.
     */
    internal fun normalizePeaks(raw: FloatArray, minHeight: Float = 0.14f): FloatArray {
        if (raw.isEmpty()) return raw
        val sanitized = FloatArray(raw.size) { i ->
            val value = raw[i]
            if (value.isFinite() && value > 0f) value else 0f
        }
        val sorted = sanitized.sortedArray()
        val refIndex = ((sorted.size - 1) * 0.95f).toInt().coerceIn(0, sorted.lastIndex)
        val reference = sorted[refIndex].takeIf { it > 1e-5f }
            ?: sorted.last().takeIf { it > 1e-5f }
            ?: return FloatArray(raw.size) { minHeight }

        val span = (1f - minHeight).coerceAtLeast(0f)
        return FloatArray(raw.size) { i ->
            val ratio = (sanitized[i] / reference).coerceIn(0f, 1f)
            val curved = ratio.toDouble().pow(0.75).toFloat()
            (minHeight + curved * span).coerceIn(minHeight, 1f)
        }
    }

    /**
     * Resamples a peak array of arbitrary length into [targetCount] bars using linear interpolation
     * when upsampling and max/average blending when downsampling.
     */
    internal fun resamplePeaks(peaks: FloatArray, targetCount: Int): FloatArray {
        if (targetCount <= 0) return FloatArray(0)
        if (peaks.isEmpty()) return FloatArray(targetCount) { 0.2f }
        val sanitized = FloatArray(peaks.size) { i ->
            val v = peaks[i]
            if (v.isFinite()) v.coerceIn(0.05f, 1f) else 0.05f
        }
        if (sanitized.size == targetCount) return sanitized
        if (sanitized.size == 1) return FloatArray(targetCount) { sanitized[0] }

        val result = FloatArray(targetCount)
        if (sanitized.size > targetCount) {
            val ratio = sanitized.size.toDouble() / targetCount.toDouble()
            for (i in 0 until targetCount) {
                val start = floor(i * ratio).toInt().coerceIn(0, sanitized.lastIndex)
                val end = floor((i + 1) * ratio).toInt().coerceIn(start + 1, sanitized.size)
                var maxVal = 0f
                var sum = 0f
                for (j in start until end) {
                    val v = sanitized[j]
                    if (v > maxVal) maxVal = v
                    sum += v
                }
                val avg = sum / (end - start)
                result[i] = (maxVal * 0.65f + avg * 0.35f).coerceIn(0.05f, 1f)
            }
        } else {
            val scale = (sanitized.size - 1).toFloat() / (targetCount - 1).coerceAtLeast(1).toFloat()
            for (i in 0 until targetCount) {
                val pos = i * scale
                val left = floor(pos).toInt().coerceIn(0, sanitized.lastIndex)
                val right = (left + 1).coerceAtMost(sanitized.lastIndex)
                val frac = pos - left
                result[i] = (sanitized[left] * (1f - frac) + sanitized[right] * frac).coerceIn(0.05f, 1f)
            }
        }
        return result
    }

    private fun readFromDisk(file: File): FloatArray? {
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            DataInputStream(file.inputStream().buffered()).use { input ->
                val version = input.readInt()
                if (version != CACHE_VERSION) return null
                val count = input.readInt()
                if (count <= 0 || count > 2048) return null
                FloatArray(count) {
                    val value = input.readFloat()
                    if (value.isFinite()) value.coerceIn(0.05f, 1f) else 0.05f
                }
            }
        }.getOrNull()
    }

    private fun writeToDisk(file: File, peaks: FloatArray) {
        runCatching {
            DataOutputStream(file.outputStream().buffered()).use { output ->
                output.writeInt(CACHE_VERSION)
                output.writeInt(peaks.size)
                for (value in peaks) {
                    output.writeFloat(value)
                }
            }
        }
    }

    private fun trimDiskCache(cacheDir: File) {
        runCatching {
            val files = cacheDir.listFiles() ?: return
            if (files.size <= MAX_DISK_CACHE_FILES) return
            files.sortBy { it.lastModified() }
            val toDelete = files.size - MAX_DISK_CACHE_FILES
            for (i in 0 until toDelete) {
                files[i].delete()
            }
        }
    }
}
