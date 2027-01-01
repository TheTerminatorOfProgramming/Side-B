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

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.ParserException
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekPoint
import androidx.media3.extractor.TrackOutput
import kotlin.math.roundToInt

/**
 * Media3 [Extractor] for AIFF and AIFF-C (`.aiff`, `.aif`, `.aifc`) audio containers.
 *
 * Supports standard big-endian PCM (`NONE`, `twos`), little-endian PCM (`sowt`),
 * unsigned 8-bit PCM (`raw `), 32-bit IEEE float (`fl32`/`FL32`), and u-law/a-law (`ulaw`/`alaw`).
 */
@OptIn(UnstableApi::class)
class AiffExtractor : Extractor {

    private var extractorOutput: ExtractorOutput? = null
    private var trackOutput: TrackOutput? = null

    private var state: Int = STATE_READING_HEADER
    private var isAifc: Boolean = false
    private var commInfo: CommInfo? = null
    private var dataStartPosition: Long = -1L
    private var dataEndPosition: Long = -1L
    private var currentSamplePosition: Long = 0L
    private var bytesPerFrame: Int = 0
    private var totalFrames: Long = 0L

    private val scratch = ParsableByteArray(BUFFER_SIZE)

    override fun sniff(input: ExtractorInput): Boolean {
        val header = ByteArray(12)
        if (!input.peekFully(header, 0, 12, true)) return false
        val formId = readFourCc(header, 0)
        val formType = readFourCc(header, 8)
        return formId == CHUNK_FORM && (formType == TYPE_AIFF || formType == TYPE_AIFC)
    }

    override fun init(output: ExtractorOutput) {
        extractorOutput = output
        trackOutput = output.track(0, C.TRACK_TYPE_AUDIO)
        output.endTracks()
    }

    override fun seek(position: Long, timeUs: Long) {
        if (position == 0L && state != STATE_READING_SAMPLES) {
            state = STATE_READING_HEADER
            commInfo = null
            dataStartPosition = -1L
            dataEndPosition = -1L
            currentSamplePosition = 0L
            return
        }
        val info = commInfo
        if (info != null && dataStartPosition >= 0L && bytesPerFrame > 0) {
            val targetFrame = ((timeUs * info.sampleRate) / C.MICROS_PER_SECOND)
                .coerceIn(0L, totalFrames)
            currentSamplePosition = dataStartPosition + targetFrame * bytesPerFrame
            state = STATE_READING_SAMPLES
        }
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        return when (state) {
            STATE_READING_HEADER -> readFormHeader(input)
            STATE_READING_CHUNKS -> readChunks(input)
            STATE_READING_SAMPLES -> readSamples(input, seekPosition)
            else -> Extractor.RESULT_END_OF_INPUT
        }
    }

    override fun release() {
        // No native resources to release.
    }

    private fun readFormHeader(input: ExtractorInput): Int {
        val header = ByteArray(12)
        if (!input.readFully(header, 0, 12, true)) {
            return Extractor.RESULT_END_OF_INPUT
        }
        val formId = readFourCc(header, 0)
        val formType = readFourCc(header, 8)
        if (formId != CHUNK_FORM || (formType != TYPE_AIFF && formType != TYPE_AIFC)) {
            throw ParserException.createForMalformedContainer("Not a valid AIFF/AIFF-C file", null)
        }
        isAifc = (formType == TYPE_AIFC)
        state = STATE_READING_CHUNKS
        return Extractor.RESULT_CONTINUE
    }

    private fun readChunks(input: ExtractorInput): Int {
        val chunkHeader = ByteArray(8)
        while (true) {
            if (!input.readFully(chunkHeader, 0, 8, true)) {
                break
            }
            val chunkId = readFourCc(chunkHeader, 0)
            val chunkSize = readUnsignedInt32BE(chunkHeader, 4)
            val paddedSize = chunkSize + (chunkSize and 1L)

            when (chunkId) {
                CHUNK_COMM -> {
                    val toRead = chunkSize.coerceAtMost(256L).toInt()
                    val data = ByteArray(toRead)
                    if (!input.readFully(data, 0, toRead, true)) {
                        return Extractor.RESULT_END_OF_INPUT
                    }
                    val remaining = paddedSize - toRead
                    if (remaining > 0L) {
                        skipFullySafe(input, remaining)
                    }
                    commInfo = parseCommChunk(data, isAifc)
                }

                CHUNK_SSND -> {
                    if (chunkSize < 8L) {
                        throw ParserException.createForMalformedContainer("Invalid AIFF SSND chunk size: $chunkSize", null)
                    }
                    val ssndHeader = ByteArray(8)
                    if (!input.readFully(ssndHeader, 0, 8, true)) {
                        return Extractor.RESULT_END_OF_INPUT
                    }
                    val offset = readUnsignedInt32BE(ssndHeader, 0)
                    if (offset > 0L) {
                        skipFullySafe(input, offset)
                    }
                    val audioBytes = (chunkSize - 8L - offset).coerceAtLeast(0L)
                    dataStartPosition = input.position
                    dataEndPosition = dataStartPosition + audioBytes

                    if (commInfo != null) {
                        configureTrackAndSeekMap()
                        currentSamplePosition = dataStartPosition
                        state = STATE_READING_SAMPLES
                        return Extractor.RESULT_CONTINUE
                    } else {
                        // SSND appeared before COMM; skip audio payload to locate COMM first
                        val skipAfterOffset = (paddedSize - 8L - offset).coerceAtLeast(0L)
                        if (skipAfterOffset > 0L) {
                            skipFullySafe(input, skipAfterOffset)
                        }
                    }
                }

                else -> {
                    if (paddedSize > 0L) {
                        if (!skipFullySafe(input, paddedSize)) {
                            break
                        }
                    }
                }
            }
        }

        val info = commInfo
        if (info != null && dataStartPosition >= 0L) {
            configureTrackAndSeekMap()
            currentSamplePosition = dataStartPosition
            state = STATE_READING_SAMPLES
            return Extractor.RESULT_CONTINUE
        }

        throw ParserException.createForMalformedContainer("AIFF file missing COMM or SSND chunk", null)
    }

    private fun configureTrackAndSeekMap() {
        val info = requireNotNull(commInfo)
        val output = requireNotNull(extractorOutput)
        val track = requireNotNull(trackOutput)

        bytesPerFrame = info.bytesPerFrame
        val dataLength = (dataEndPosition - dataStartPosition).coerceAtLeast(0L)
        val framesFromData = if (bytesPerFrame > 0) dataLength / bytesPerFrame else 0L
        totalFrames = if (info.numSampleFrames > 0L && info.numSampleFrames <= framesFromData) {
            info.numSampleFrames
        } else {
            framesFromData
        }
        // Clamp dataEndPosition to exact frame boundary
        dataEndPosition = dataStartPosition + totalFrames * bytesPerFrame

        val bitrate = if (info.sampleRate > 0 && bytesPerFrame > 0) {
            info.sampleRate * bytesPerFrame * 8
        } else {
            Format.NO_VALUE
        }

        val formatBuilder = Format.Builder()
            .setSampleMimeType(info.mimeType)
            .setChannelCount(info.channels)
            .setSampleRate(info.sampleRate)
            .setAverageBitrate(bitrate)
            .setPeakBitrate(bitrate)
            .setMaxInputSize(BUFFER_SIZE)

        if (info.pcmEncoding != Format.NO_VALUE) {
            formatBuilder.setPcmEncoding(info.pcmEncoding)
        }
        track.format(formatBuilder.build())

        val durationUs = if (info.sampleRate > 0) {
            (totalFrames * C.MICROS_PER_SECOND) / info.sampleRate
        } else {
            C.TIME_UNSET
        }
        output.seekMap(
            AiffSeekMap(
                dataStartPosition = dataStartPosition,
                bytesPerFrame = bytesPerFrame,
                sampleRate = info.sampleRate,
                totalFrames = totalFrames,
                durationUs = durationUs
            )
        )
    }

    private fun readSamples(input: ExtractorInput, seekPosition: PositionHolder): Int {
        val info = commInfo ?: return Extractor.RESULT_END_OF_INPUT
        val track = trackOutput ?: return Extractor.RESULT_END_OF_INPUT

        if (input.position != currentSamplePosition) {
            seekPosition.position = currentSamplePosition
            return Extractor.RESULT_SEEK
        }

        val bytesRemaining = dataEndPosition - currentSamplePosition
        if (bytesRemaining <= 0L) {
            return Extractor.RESULT_END_OF_INPUT
        }

        val maxChunkBytes = (BUFFER_SIZE / bytesPerFrame).coerceAtLeast(1) * bytesPerFrame
        val bytesToRead = minOf(bytesRemaining, maxChunkBytes.toLong()).toInt()
        val alignedBytesToRead = (bytesToRead / bytesPerFrame) * bytesPerFrame
        if (alignedBytesToRead <= 0) {
            return Extractor.RESULT_END_OF_INPUT
        }

        scratch.ensureCapacity(alignedBytesToRead)
        val data = scratch.data
        val firstRead = input.read(data, 0, alignedBytesToRead)
        if (firstRead == C.RESULT_END_OF_INPUT) {
            return Extractor.RESULT_END_OF_INPUT
        }

        var totalRead = firstRead
        // Finish any partial frame so input.position stays frame-aligned without extra seeks.
        val remainder = totalRead % bytesPerFrame
        if (remainder != 0) {
            val neededToAlign = bytesPerFrame - remainder
            if (totalRead + neededToAlign <= alignedBytesToRead) {
                var offset = totalRead
                var left = neededToAlign
                while (left > 0) {
                    val r = input.read(data, offset, left)
                    if (r == C.RESULT_END_OF_INPUT) {
                        break
                    }
                    offset += r
                    left -= r
                }
                totalRead = offset
            }
        }

        val alignedRead = (totalRead / bytesPerFrame) * bytesPerFrame
        if (alignedRead <= 0) {
            return Extractor.RESULT_END_OF_INPUT
        }

        when (info.sampleTransform) {
            Transform.SIGNED_TO_UNSIGNED_8BIT -> {
                for (i in 0 until alignedRead) {
                    data[i] = (data[i].toInt() xor 0x80).toByte()
                }
            }

            Transform.BYTE_SWAP_32BIT -> {
                var i = 0
                while (i + 3 < alignedRead) {
                    val b0 = data[i]
                    val b1 = data[i + 1]
                    data[i] = data[i + 3]
                    data[i + 1] = data[i + 2]
                    data[i + 2] = b1
                    data[i + 3] = b0
                    i += 4
                }
            }

            Transform.NONE -> Unit
        }

        val frameIndex = (currentSamplePosition - dataStartPosition) / bytesPerFrame
        val timeUs = (frameIndex * C.MICROS_PER_SECOND) / info.sampleRate

        scratch.reset(alignedRead)
        track.sampleData(scratch, alignedRead)
        track.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, alignedRead, 0, null)

        currentSamplePosition += alignedRead
        return Extractor.RESULT_CONTINUE
    }

    private fun skipFullySafe(input: ExtractorInput, bytesToSkip: Long): Boolean {
        var remaining = bytesToSkip
        while (remaining > 0L) {
            val step = minOf(remaining, Int.MAX_VALUE.toLong()).toInt()
            try {
                input.skipFully(step)
            } catch (_: Exception) {
                return false
            }
            remaining -= step
        }
        return true
    }

    private class AiffSeekMap(
        private val dataStartPosition: Long,
        private val bytesPerFrame: Int,
        private val sampleRate: Int,
        private val totalFrames: Long,
        private val durationUs: Long
    ) : SeekMap {
        override fun isSeekable(): Boolean = sampleRate > 0 && bytesPerFrame > 0 && totalFrames > 0L

        override fun getDurationUs(): Long = durationUs

        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            if (!isSeekable()) {
                return SeekMap.SeekPoints(SeekPoint.START)
            }
            val frame = ((timeUs * sampleRate) / C.MICROS_PER_SECOND).coerceIn(0L, totalFrames)
            val actualTimeUs = (frame * C.MICROS_PER_SECOND) / sampleRate
            val position = dataStartPosition + frame * bytesPerFrame
            return SeekMap.SeekPoints(SeekPoint(actualTimeUs, position))
        }
    }

    private enum class Transform {
        NONE,
        SIGNED_TO_UNSIGNED_8BIT,
        BYTE_SWAP_32BIT
    }

    private data class CommInfo(
        val channels: Int,
        val numSampleFrames: Long,
        val sampleRate: Int,
        val bytesPerFrame: Int,
        val mimeType: String,
        val pcmEncoding: Int,
        val sampleTransform: Transform
    )

    companion object {
        private const val STATE_READING_HEADER = 0
        private const val STATE_READING_CHUNKS = 1
        private const val STATE_READING_SAMPLES = 2
        private const val BUFFER_SIZE = 32 * 1024

        private const val CHUNK_FORM = "FORM"
        private const val TYPE_AIFF = "AIFF"
        private const val TYPE_AIFC = "AIFC"
        private const val CHUNK_COMM = "COMM"
        private const val CHUNK_SSND = "SSND"

        private fun readFourCc(buf: ByteArray, offset: Int): String =
            String(buf, offset, 4, Charsets.US_ASCII)

        private fun readUnsignedInt16BE(buf: ByteArray, offset: Int): Int =
            ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)

        private fun readUnsignedInt32BE(buf: ByteArray, offset: Int): Long =
            ((buf[offset].toLong() and 0xFFL) shl 24) or
                ((buf[offset + 1].toLong() and 0xFFL) shl 16) or
                ((buf[offset + 2].toLong() and 0xFFL) shl 8) or
                (buf[offset + 3].toLong() and 0xFFL)

        /**
         * Parses an 80-bit IEEE 754 extended precision floating-point value (big-endian)
         * used by AIFF `COMM` chunks for the sample rate.
         */
        internal fun parseExtended80(buf: ByteArray, offset: Int): Double {
            val expRaw = readUnsignedInt16BE(buf, offset)
            val sign = if ((expRaw and 0x8000) != 0) -1.0 else 1.0
            val exponent = expRaw and 0x7FFF
            val hiMant = readUnsignedInt32BE(buf, offset + 2)
            val loMant = readUnsignedInt32BE(buf, offset + 6)

            if (exponent == 0 && hiMant == 0L && loMant == 0L) return 0.0
            if (exponent == 0x7FFF) return Double.NaN

            val expUnbiased = exponent - 16383
            val value = Math.scalb(hiMant.toDouble(), expUnbiased - 31) +
                Math.scalb(loMant.toDouble(), expUnbiased - 63)
            return sign * value
        }

        private fun parseCommChunk(data: ByteArray, isAifc: Boolean): CommInfo {
            if (data.size < 18) {
                throw ParserException.createForMalformedContainer("AIFF COMM chunk too small: ${data.size}", null)
            }
            val channels = readUnsignedInt16BE(data, 0)
            val numSampleFrames = readUnsignedInt32BE(data, 2)
            val sampleSizeBits = readUnsignedInt16BE(data, 6)
            val sampleRateRaw = parseExtended80(data, 8)
            if (!sampleRateRaw.isFinite() || sampleRateRaw <= 0.0 || sampleRateRaw > Int.MAX_VALUE) {
                throw ParserException.createForMalformedContainer(
                    "Invalid AIFF COMM sample rate: $sampleRateRaw",
                    null
                )
            }
            val sampleRate = sampleRateRaw.roundToInt()

            if (channels <= 0 || sampleRate <= 0) {
                throw ParserException.createForMalformedContainer(
                    "Invalid AIFF COMM parameters: channels=$channels sampleRate=$sampleRate",
                    null
                )
            }

            val compressionType = if (isAifc && data.size >= 22) {
                readFourCc(data, 18)
            } else {
                "NONE"
            }

            val bytesPerSample = ((sampleSizeBits + 7) / 8).coerceAtLeast(1)

            return when (compressionType) {
                "NONE", "twos" -> {
                    val (encoding, transform) = when (bytesPerSample) {
                        1 -> C.ENCODING_PCM_8BIT to Transform.SIGNED_TO_UNSIGNED_8BIT
                        2 -> C.ENCODING_PCM_16BIT_BIG_ENDIAN to Transform.NONE
                        3 -> C.ENCODING_PCM_24BIT_BIG_ENDIAN to Transform.NONE
                        4 -> C.ENCODING_PCM_32BIT_BIG_ENDIAN to Transform.NONE
                        else -> throw ParserException.createForUnsupportedContainerFeature(
                            "Unsupported AIFF PCM bit depth: $sampleSizeBits"
                        )
                    }
                    CommInfo(
                        channels = channels,
                        numSampleFrames = numSampleFrames,
                        sampleRate = sampleRate,
                        bytesPerFrame = channels * bytesPerSample,
                        mimeType = MimeTypes.AUDIO_RAW,
                        pcmEncoding = encoding,
                        sampleTransform = transform
                    )
                }

                "sowt" -> {
                    val encoding = when (bytesPerSample) {
                        1 -> C.ENCODING_PCM_8BIT
                        2 -> C.ENCODING_PCM_16BIT
                        3 -> C.ENCODING_PCM_24BIT
                        4 -> C.ENCODING_PCM_32BIT
                        else -> throw ParserException.createForUnsupportedContainerFeature(
                            "Unsupported AIFF-C sowt bit depth: $sampleSizeBits"
                        )
                    }
                    CommInfo(
                        channels = channels,
                        numSampleFrames = numSampleFrames,
                        sampleRate = sampleRate,
                        bytesPerFrame = channels * bytesPerSample,
                        mimeType = MimeTypes.AUDIO_RAW,
                        pcmEncoding = encoding,
                        sampleTransform = if (bytesPerSample == 1) Transform.SIGNED_TO_UNSIGNED_8BIT else Transform.NONE
                    )
                }

                "raw " -> {
                    if (bytesPerSample != 1) {
                        throw ParserException.createForUnsupportedContainerFeature(
                            "Unsupported AIFF-C raw bit depth: $sampleSizeBits"
                        )
                    }
                    CommInfo(
                        channels = channels,
                        numSampleFrames = numSampleFrames,
                        sampleRate = sampleRate,
                        bytesPerFrame = channels,
                        mimeType = MimeTypes.AUDIO_RAW,
                        pcmEncoding = C.ENCODING_PCM_8BIT,
                        sampleTransform = Transform.NONE
                    )
                }

                "fl32", "FL32" -> {
                    CommInfo(
                        channels = channels,
                        numSampleFrames = numSampleFrames,
                        sampleRate = sampleRate,
                        bytesPerFrame = channels * 4,
                        mimeType = MimeTypes.AUDIO_RAW,
                        pcmEncoding = C.ENCODING_PCM_FLOAT,
                        sampleTransform = Transform.BYTE_SWAP_32BIT
                    )
                }

                "ulaw", "ULAW" -> {
                    CommInfo(
                        channels = channels,
                        numSampleFrames = numSampleFrames,
                        sampleRate = sampleRate,
                        bytesPerFrame = channels,
                        mimeType = MimeTypes.AUDIO_MLAW,
                        pcmEncoding = Format.NO_VALUE,
                        sampleTransform = Transform.NONE
                    )
                }

                "alaw", "ALAW" -> {
                    CommInfo(
                        channels = channels,
                        numSampleFrames = numSampleFrames,
                        sampleRate = sampleRate,
                        bytesPerFrame = channels,
                        mimeType = MimeTypes.AUDIO_ALAW,
                        pcmEncoding = Format.NO_VALUE,
                        sampleTransform = Transform.NONE
                    )
                }

                else -> throw ParserException.createForUnsupportedContainerFeature(
                    "Unsupported AIFF-C compression type: $compressionType"
                )
            }
        }
    }
}
