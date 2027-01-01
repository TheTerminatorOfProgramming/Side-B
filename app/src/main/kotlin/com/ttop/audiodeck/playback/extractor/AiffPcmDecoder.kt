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

package com.ttop.audiodeck.playback.extractor

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure JVM streaming PCM decoder for AIFF and AIFF-C files (`NONE`, `twos`, `sowt`, `raw `,
 * `fl32`/`FL32`), used as a fallback by WaveformExtractor and ReplayGainScanner when Android's
 * framework [android.media.MediaExtractor] does not support AIFF containers.
 */
internal object AiffPcmDecoder {

    private const val CHUNK_BUFFER_BYTES = 32 * 1024

    private enum class SampleFormat {
        INT8_SIGNED,
        INT8_UNSIGNED,
        INT16_BE,
        INT16_LE,
        INT24_BE,
        INT24_LE,
        INT32_BE,
        INT32_LE,
        FLOAT32_BE
    }

    private data class AiffSpec(
        val channels: Int,
        val sampleRate: Int,
        val numSampleFrames: Long,
        val bytesPerSample: Int,
        val sampleFormat: SampleFormat
    ) {
        val bytesPerFrame: Int get() = channels * bytesPerSample
    }

    /**
     * Streams normalized `[-1.0, 1.0]` interleaved PCM chunks from an AIFF/AIFF-C [input] stream.
     * Returns `true` if the stream was a supported AIFF/AIFF-C file and at least one chunk was decoded.
     */
    fun decodePcmChunks(
        input: InputStream,
        onChunk: (samples: DoubleArray, sampleCount: Int, sampleRate: Int, channels: Int) -> Unit
    ): Boolean {
        val header = readExact(input, 12) ?: return false
        val formId = fourCc(header, 0)
        val formType = fourCc(header, 8)
        if (formId != "FORM" || (formType != "AIFF" && formType != "AIFC")) {
            return false
        }
        val isAifc = formType == "AIFC"

        var spec: AiffSpec? = null
        val chunkHeader = ByteArray(8)

        while (readExactInto(input, chunkHeader, 8)) {
            val chunkId = fourCc(chunkHeader, 0)
            val chunkSize = readUInt32BE(chunkHeader, 4)
            val paddedSize = chunkSize + (chunkSize and 1L)

            when (chunkId) {
                "COMM" -> {
                    val toRead = chunkSize.coerceAtMost(256L).toInt()
                    val data = readExact(input, toRead) ?: return false
                    val remaining = paddedSize - toRead
                    if (remaining > 0L && !skipExact(input, remaining)) return false
                    spec = parseComm(data, isAifc) ?: return false
                }

                "SSND" -> {
                    if (chunkSize < 8L) return false
                    val ssndHeader = readExact(input, 8) ?: return false
                    val offset = readUInt32BE(ssndHeader, 0)
                    if (offset > 0L && !skipExact(input, offset)) return false

                    val resolvedSpec = spec ?: return false
                    val availableBytes = (chunkSize - 8L - offset).coerceAtLeast(0L)
                    val framesFromData = availableBytes / resolvedSpec.bytesPerFrame
                    val totalFrames = if (resolvedSpec.numSampleFrames in 1..framesFromData) {
                        resolvedSpec.numSampleFrames
                    } else {
                        framesFromData
                    }
                    var remainingBytes = totalFrames * resolvedSpec.bytesPerFrame
                    if (remainingBytes <= 0L) return false

                    val maxChunkBytes = (CHUNK_BUFFER_BYTES / resolvedSpec.bytesPerFrame)
                        .coerceAtLeast(1) * resolvedSpec.bytesPerFrame
                    val rawBuf = ByteArray(maxChunkBytes)
                    val doubleBuf = DoubleArray(maxChunkBytes / resolvedSpec.bytesPerSample)
                    var decodedAny = false

                    while (remainingBytes > 0L) {
                        val toRead = minOf(remainingBytes, maxChunkBytes.toLong()).toInt()
                        val actuallyRead = readUpToAligned(input, rawBuf, toRead, resolvedSpec.bytesPerFrame)
                        if (actuallyRead <= 0) break

                        val sampleCount = decodeSamples(rawBuf, actuallyRead, resolvedSpec, doubleBuf)
                        if (sampleCount > 0) {
                            onChunk(doubleBuf, sampleCount, resolvedSpec.sampleRate, resolvedSpec.channels)
                            decodedAny = true
                        }
                        remainingBytes -= actuallyRead
                    }
                    return decodedAny
                }

                else -> {
                    if (paddedSize > 0L && !skipExact(input, paddedSize)) {
                        return false
                    }
                }
            }
        }
        return false
    }

    /**
     * Computes unnormalized RMS peak magnitudes per bucket across an AIFF/AIFF-C stream.
     * Returns `null` if [input] is not a supported AIFF/AIFF-C file or contains no audio frames.
     */
    fun extractRawRmsPeaks(input: InputStream, bucketCount: Int): FloatArray? {
        if (bucketCount <= 0) return null

        val header = readExact(input, 12) ?: return null
        val formId = fourCc(header, 0)
        val formType = fourCc(header, 8)
        if (formId != "FORM" || (formType != "AIFF" && formType != "AIFC")) {
            return null
        }
        val isAifc = formType == "AIFC"

        var spec: AiffSpec? = null
        val chunkHeader = ByteArray(8)

        while (readExactInto(input, chunkHeader, 8)) {
            val chunkId = fourCc(chunkHeader, 0)
            val chunkSize = readUInt32BE(chunkHeader, 4)
            val paddedSize = chunkSize + (chunkSize and 1L)

            when (chunkId) {
                "COMM" -> {
                    val toRead = chunkSize.coerceAtMost(256L).toInt()
                    val data = readExact(input, toRead) ?: return null
                    val remaining = paddedSize - toRead
                    if (remaining > 0L && !skipExact(input, remaining)) return null
                    spec = parseComm(data, isAifc) ?: return null
                }

                "SSND" -> {
                    if (chunkSize < 8L) return null
                    val ssndHeader = readExact(input, 8) ?: return null
                    val offset = readUInt32BE(ssndHeader, 0)
                    if (offset > 0L && !skipExact(input, offset)) return null

                    val resolvedSpec = spec ?: return null
                    val availableBytes = (chunkSize - 8L - offset).coerceAtLeast(0L)
                    val framesFromData = availableBytes / resolvedSpec.bytesPerFrame
                    val totalFrames = if (resolvedSpec.numSampleFrames in 1..framesFromData) {
                        resolvedSpec.numSampleFrames
                    } else {
                        framesFromData
                    }
                    if (totalFrames <= 0L) return null

                    val totalSamples = totalFrames * resolvedSpec.channels
                    val sumSq = DoubleArray(bucketCount)
                    val counts = LongArray(bucketCount)

                    val maxChunkBytes = (CHUNK_BUFFER_BYTES / resolvedSpec.bytesPerFrame)
                        .coerceAtLeast(1) * resolvedSpec.bytesPerFrame
                    val rawBuf = ByteArray(maxChunkBytes)
                    val doubleBuf = DoubleArray(maxChunkBytes / resolvedSpec.bytesPerSample)
                    var remainingBytes = totalFrames * resolvedSpec.bytesPerFrame
                    var sampleOffset = 0L

                    while (remainingBytes > 0L) {
                        val toRead = minOf(remainingBytes, maxChunkBytes.toLong()).toInt()
                        val actuallyRead = readUpToAligned(input, rawBuf, toRead, resolvedSpec.bytesPerFrame)
                        if (actuallyRead <= 0) break

                        val sampleCount = decodeSamples(rawBuf, actuallyRead, resolvedSpec, doubleBuf)
                        var idx = 0
                        while (idx < sampleCount) {
                            val globalIdx = sampleOffset + idx
                            val bucket = floor(
                                globalIdx.toDouble() * bucketCount.toDouble() / totalSamples.toDouble()
                            ).toInt().coerceIn(0, bucketCount - 1)
                            val s = doubleBuf[idx]
                            sumSq[bucket] += s * s
                            counts[bucket]++
                            idx += 4
                        }
                        sampleOffset += sampleCount
                        remainingBytes -= actuallyRead
                    }

                    val rawPeaks = FloatArray(bucketCount) { i ->
                        if (counts[i] > 0L) sqrt(sumSq[i] / counts[i]).toFloat() else 0f
                    }
                    return if (rawPeaks.all { it == 0f }) null else rawPeaks
                }

                else -> {
                    if (paddedSize > 0L && !skipExact(input, paddedSize)) {
                        return null
                    }
                }
            }
        }
        return null
    }

    private fun parseComm(data: ByteArray, isAifc: Boolean): AiffSpec? {
        if (data.size < 18) return null
        val channels = ((data[0].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
        val numSampleFrames = readUInt32BE(data, 2)
        val sampleSizeBits = ((data[6].toInt() and 0xFF) shl 8) or (data[7].toInt() and 0xFF)
        val rawSampleRate = AiffExtractor.parseExtended80(data, 8)
        if (!rawSampleRate.isFinite() || rawSampleRate <= 0.0 || rawSampleRate > Int.MAX_VALUE) {
            return null
        }
        val sampleRate = rawSampleRate.roundToInt()
        if (channels <= 0 || sampleRate <= 0 || sampleSizeBits <= 0) return null

        val compression = if (isAifc && data.size >= 22) fourCc(data, 18) else "NONE"
        val bytesPerSample = (sampleSizeBits + 7) / 8

        val format = when (compression) {
            "NONE", "twos" -> when (bytesPerSample) {
                1 -> SampleFormat.INT8_SIGNED
                2 -> SampleFormat.INT16_BE
                3 -> SampleFormat.INT24_BE
                4 -> SampleFormat.INT32_BE
                else -> return null
            }

            "sowt" -> when (bytesPerSample) {
                1 -> SampleFormat.INT8_SIGNED
                2 -> SampleFormat.INT16_LE
                3 -> SampleFormat.INT24_LE
                4 -> SampleFormat.INT32_LE
                else -> return null
            }

            "raw " -> if (bytesPerSample == 1) SampleFormat.INT8_UNSIGNED else return null

            "fl32", "FL32" -> if (bytesPerSample == 4) SampleFormat.FLOAT32_BE else return null

            else -> return null
        }

        return AiffSpec(
            channels = channels,
            sampleRate = sampleRate,
            numSampleFrames = numSampleFrames,
            bytesPerSample = bytesPerSample,
            sampleFormat = format
        )
    }

    private fun decodeSamples(
        raw: ByteArray,
        byteCount: Int,
        spec: AiffSpec,
        out: DoubleArray
    ): Int {
        val sampleCount = byteCount / spec.bytesPerSample
        when (spec.sampleFormat) {
            SampleFormat.INT8_SIGNED -> {
                for (i in 0 until sampleCount) {
                    out[i] = raw[i].toDouble() / 128.0
                }
            }

            SampleFormat.INT8_UNSIGNED -> {
                for (i in 0 until sampleCount) {
                    out[i] = ((raw[i].toInt() and 0xFF) - 128) / 128.0
                }
            }

            SampleFormat.INT16_BE -> {
                var p = 0
                for (i in 0 until sampleCount) {
                    val v = (raw[p].toInt() shl 8) or (raw[p + 1].toInt() and 0xFF)
                    out[i] = v.toDouble() / 32768.0
                    p += 2
                }
            }

            SampleFormat.INT16_LE -> {
                var p = 0
                for (i in 0 until sampleCount) {
                    val v = (raw[p + 1].toInt() shl 8) or (raw[p].toInt() and 0xFF)
                    out[i] = v.toDouble() / 32768.0
                    p += 2
                }
            }

            SampleFormat.INT24_BE -> {
                var p = 0
                for (i in 0 until sampleCount) {
                    val v = (raw[p].toInt() shl 16) or
                        ((raw[p + 1].toInt() and 0xFF) shl 8) or
                        (raw[p + 2].toInt() and 0xFF)
                    out[i] = v.toDouble() / 8388608.0
                    p += 3
                }
            }

            SampleFormat.INT24_LE -> {
                var p = 0
                for (i in 0 until sampleCount) {
                    val v = (raw[p + 2].toInt() shl 16) or
                        ((raw[p + 1].toInt() and 0xFF) shl 8) or
                        (raw[p].toInt() and 0xFF)
                    out[i] = v.toDouble() / 8388608.0
                    p += 3
                }
            }

            SampleFormat.INT32_BE -> {
                var p = 0
                for (i in 0 until sampleCount) {
                    val v = (raw[p].toInt() shl 24) or
                        ((raw[p + 1].toInt() and 0xFF) shl 16) or
                        ((raw[p + 2].toInt() and 0xFF) shl 8) or
                        (raw[p + 3].toInt() and 0xFF)
                    out[i] = v.toDouble() / 2147483648.0
                    p += 4
                }
            }

            SampleFormat.INT32_LE -> {
                var p = 0
                for (i in 0 until sampleCount) {
                    val v = (raw[p + 3].toInt() shl 24) or
                        ((raw[p + 2].toInt() and 0xFF) shl 16) or
                        ((raw[p + 1].toInt() and 0xFF) shl 8) or
                        (raw[p].toInt() and 0xFF)
                    out[i] = v.toDouble() / 2147483648.0
                    p += 4
                }
            }

            SampleFormat.FLOAT32_BE -> {
                val buf = ByteBuffer.wrap(raw, 0, byteCount).order(ByteOrder.BIG_ENDIAN).asFloatBuffer()
                for (i in 0 until sampleCount) {
                    val v = buf.get(i).toDouble()
                    out[i] = if (v.isFinite()) v.coerceIn(-1.0, 1.0) else 0.0
                }
            }
        }
        return sampleCount
    }

    private fun fourCc(buf: ByteArray, offset: Int): String =
        String(buf, offset, 4, Charsets.US_ASCII)

    private fun readUInt32BE(buf: ByteArray, offset: Int): Long =
        ((buf[offset].toLong() and 0xFFL) shl 24) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 8) or
            (buf[offset + 3].toLong() and 0xFFL)

    private fun readExact(input: InputStream, count: Int): ByteArray? {
        val out = ByteArray(count)
        return if (readExactInto(input, out, count)) out else null
    }

    private fun readExactInto(input: InputStream, dst: ByteArray, count: Int): Boolean {
        var offset = 0
        while (offset < count) {
            val read = input.read(dst, offset, count - offset)
            if (read < 0) return false
            offset += read
        }
        return true
    }

    private fun readUpToAligned(
        input: InputStream,
        dst: ByteArray,
        maxBytes: Int,
        frameSize: Int
    ): Int {
        var total = 0
        while (total < maxBytes) {
            val read = input.read(dst, total, maxBytes - total)
            if (read < 0) break
            total += read
        }
        return (total / frameSize) * frameSize
    }

    private fun skipExact(input: InputStream, bytes: Long): Boolean {
        var remaining = bytes
        val skipBuf = ByteArray(4096)
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val read = input.read(skipBuf, 0, minOf(remaining, skipBuf.size.toLong()).toInt())
                if (read < 0) return false
                remaining -= read
            }
        }
        return true
    }
}
