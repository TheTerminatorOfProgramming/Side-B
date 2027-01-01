package com.ttop.audiodeck.playback.extractor

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.DataReader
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
import androidx.media3.extractor.TrackOutput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
class AiffExtractorTest {

    @Test
    fun parseExtended80_decodesStandardAudioSampleRates() {
        // 44100 Hz = 0x400E AC44 0000 0000 0000
        val sr44100 = byteArrayOf(0x40, 0x0E, 0xAC.toByte(), 0x44, 0, 0, 0, 0, 0, 0)
        assertEquals(44100, AiffExtractor.parseExtended80(sr44100, 0).roundToInt())

        // 48000 Hz = 0x400E BB80 0000 0000 0000
        val sr48000 = byteArrayOf(0x40, 0x0E, 0xBB.toByte(), 0x80.toByte(), 0, 0, 0, 0, 0, 0)
        assertEquals(48000, AiffExtractor.parseExtended80(sr48000, 0).roundToInt())

        // 96000 Hz = 0x400F BB80 0000 0000 0000
        val sr96000 = byteArrayOf(0x40, 0x0F, 0xBB.toByte(), 0x80.toByte(), 0, 0, 0, 0, 0, 0)
        assertEquals(96000, AiffExtractor.parseExtended80(sr96000, 0).roundToInt())
    }

    @Test
    fun sniff_acceptsAiffAndAifcAndRejectsWavOrMp3() {
        val extractor = AiffExtractor()
        assertTrue(extractor.sniff(ByteArrayExtractorInput(buildMinimalAiff(isAifc = false, compression = null))))
        assertTrue(extractor.sniff(ByteArrayExtractorInput(buildMinimalAiff(isAifc = true, compression = "sowt"))))
        assertFalse(extractor.sniff(ByteArrayExtractorInput("RIFF\u0024\u0000\u0000\u0000WAVEfmt ".toByteArray())))
        assertFalse(extractor.sniff(ByteArrayExtractorInput("ID3\u0004\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray())))
    }

    @Test
    fun read_extractsPcmFormatSamplesAndSeekMapFromAiff() {
        val aiffBytes = buildMinimalAiff(isAifc = false, compression = null, numFrames = 100)
        val input = ByteArrayExtractorInput(aiffBytes)
        val output = CapturingExtractorOutput()
        val extractor = AiffExtractor()
        extractor.init(output)

        val positionHolder = PositionHolder()
        var result = Extractor.RESULT_CONTINUE
        var guard = 0
        while (result != Extractor.RESULT_END_OF_INPUT && guard++ < 32) {
            result = extractor.read(input, positionHolder)
            if (result == Extractor.RESULT_SEEK) {
                input.seekTo(positionHolder.position)
            }
        }

        val format = output.track.capturedFormat
        assertNotNull(format)
        assertEquals(MimeTypes.AUDIO_RAW, format!!.sampleMimeType)
        assertEquals(2, format.channelCount)
        assertEquals(44100, format.sampleRate)
        assertEquals(C.ENCODING_PCM_16BIT_BIG_ENDIAN, format.pcmEncoding)
        assertEquals(100 * 4, output.track.totalBytesWritten)

        val seekMap = output.capturedSeekMap
        assertNotNull(seekMap)
        assertTrue(seekMap!!.isSeekable)
        assertTrue(seekMap.durationUs > 0L)
    }

    @Test
    fun read_extractsLittleEndianSowtFromAifc() {
        val aifcBytes = buildMinimalAiff(isAifc = true, compression = "sowt", numFrames = 48)
        val input = ByteArrayExtractorInput(aifcBytes)
        val output = CapturingExtractorOutput()
        val extractor = AiffExtractor()
        extractor.init(output)

        val positionHolder = PositionHolder()
        var result = Extractor.RESULT_CONTINUE
        var guard = 0
        while (result != Extractor.RESULT_END_OF_INPUT && guard++ < 32) {
            result = extractor.read(input, positionHolder)
            if (result == Extractor.RESULT_SEEK) {
                input.seekTo(positionHolder.position)
            }
        }

        val format = output.track.capturedFormat
        assertNotNull(format)
        assertEquals(MimeTypes.AUDIO_RAW, format!!.sampleMimeType)
        assertEquals(C.ENCODING_PCM_16BIT, format.pcmEncoding)
        assertEquals(48 * 4, output.track.totalBytesWritten)
    }

    @Test
    fun read_handlesUnalignedShortReadsWithoutTruncationOrExtraSeeks() {
        val aiffBytes = buildMinimalAiff(isAifc = false, compression = null, numFrames = 32)
        for (chunkSize in listOf(1, 3, 5)) {
            val input = ByteArrayExtractorInput(aiffBytes, maxReadBytes = chunkSize)
            val output = CapturingExtractorOutput()
            val extractor = AiffExtractor()
            extractor.init(output)

            val positionHolder = PositionHolder()
            var result = Extractor.RESULT_CONTINUE
            var seekCount = 0
            var guard = 0
            while (result != Extractor.RESULT_END_OF_INPUT && guard++ < 512) {
                result = extractor.read(input, positionHolder)
                if (result == Extractor.RESULT_SEEK) {
                    seekCount++
                    input.seekTo(positionHolder.position)
                }
            }

            assertEquals("Expected all PCM bytes for chunkSize=$chunkSize", 32 * 4, output.track.totalBytesWritten)
            assertEquals("Expected no backward seeks for chunkSize=$chunkSize", 0, seekCount)
        }
    }

    @Test
    fun aiffPcmDecoder_streamsSamplesAndComputesWaveformPeaks() {
        val aiffBytes = buildMinimalAiff(isAifc = false, compression = null, numFrames = 256)
        var totalSamples = 0
        var detectedRate = 0
        var detectedChannels = 0
        val decoded = AiffPcmDecoder.decodePcmChunks(aiffBytes.inputStream()) { _, count, rate, channels ->
            totalSamples += count
            detectedRate = rate
            detectedChannels = channels
        }
        assertTrue(decoded)
        assertEquals(256 * 2, totalSamples)
        assertEquals(44100, detectedRate)
        assertEquals(2, detectedChannels)

        val peaks = AiffPcmDecoder.extractRawRmsPeaks(aiffBytes.inputStream(), bucketCount = 16)
        assertNotNull(peaks)
        assertEquals(16, peaks!!.size)
        assertTrue(peaks.any { it > 0f })
    }

    @Test
    fun malformedNanSampleRate_throwsParserException() {
        val aiffBytes = buildMinimalAiff(isAifc = false, compression = null, numFrames = 8).copyOf()
        // COMM chunk payload starts at offset 20 (12-byte FORM + 8-byte COMM header);
        // 80-bit extended sample rate starts at +8 inside COMM (offset 28).
        aiffBytes[28] = 0x7F
        aiffBytes[29] = 0xFF.toByte()

        val extractor = AiffExtractor()
        val output = CapturingExtractorOutput()
        extractor.init(output)
        val input = ByteArrayExtractorInput(aiffBytes)
        val positionHolder = PositionHolder()

        assertEquals(Extractor.RESULT_CONTINUE, extractor.read(input, positionHolder))
        assertThrows(ParserException::class.java) {
            extractor.read(input, positionHolder)
        }
    }

    @Test
    fun `aiffPcmDecoder rejects NaN sample rate and sanitizes NaN float samples`() {
        val nanRateBytes = buildMinimalAiff(isAifc = false, compression = null)
        // Overwrite COMM sample rate exponent bytes with 0x7FFF (NaN)
        nanRateBytes[28] = 0x7F
        nanRateBytes[29] = 0xFF.toByte()
        nanRateBytes[30] = 0xC0.toByte()

        assertFalse(AiffPcmDecoder.decodePcmChunks(nanRateBytes.inputStream()) { _, _, _, _ -> })
        assertNull(AiffPcmDecoder.extractRawRmsPeaks(nanRateBytes.inputStream(), 8))

        // Build minimal AIFC fl32 file containing a NaN float sample and a valid 0.5f sample
        val floatBuf = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN)
            .putFloat(Float.NaN)
            .putFloat(0.5f)
            .array()
        val commPayload = ByteArrayOutputStream().apply {
            write(shortBE(1))
            write(intBE(2))
            write(shortBE(32))
            write(byteArrayOf(0x40, 0x0E, 0xAC.toByte(), 0x44, 0, 0, 0, 0, 0, 0))
            write("fl32".toByteArray(Charsets.US_ASCII))
            write(0)
            write(0)
        }.toByteArray()
        val ssndPayload = ByteArrayOutputStream().apply {
            write(intBE(0))
            write(intBE(0))
            write(floatBuf)
        }.toByteArray()
        val body = ByteArrayOutputStream().apply {
            write("AIFC".toByteArray(Charsets.US_ASCII))
            write("COMM".toByteArray(Charsets.US_ASCII))
            write(intBE(commPayload.size))
            write(commPayload)
            write("SSND".toByteArray(Charsets.US_ASCII))
            write(intBE(ssndPayload.size))
            write(ssndPayload)
        }.toByteArray()
        val fl32File = ByteArrayOutputStream().apply {
            write("FORM".toByteArray(Charsets.US_ASCII))
            write(intBE(body.size))
            write(body)
        }.toByteArray()

        val decoded = mutableListOf<Double>()
        val ok = AiffPcmDecoder.decodePcmChunks(fl32File.inputStream()) { samples, count, _, _ ->
            for (i in 0 until count) decoded.add(samples[i])
        }
        assertTrue(ok)
        assertEquals(2, decoded.size)
        assertEquals(0.0, decoded[0], 1e-6)
        assertEquals(0.5, decoded[1], 1e-6)
    }

    private fun buildMinimalAiff(
        isAifc: Boolean,
        compression: String?,
        numFrames: Int = 16
    ): ByteArray {
        val channels = 2
        val sampleBits = 16
        val pcmBytes = ByteArray(numFrames * channels * (sampleBits / 8)) { (it % 127).toByte() }

        val commPayload = ByteArrayOutputStream().apply {
            write(shortBE(channels))
            write(intBE(numFrames))
            write(shortBE(sampleBits))
            // 44100 Hz as 80-bit extended float
            write(byteArrayOf(0x40, 0x0E, 0xAC.toByte(), 0x44, 0, 0, 0, 0, 0, 0))
            if (isAifc && compression != null) {
                write(compression.toByteArray(Charsets.US_ASCII))
                write(0) // empty pstring
                write(0) // pad to even
            }
        }.toByteArray()

        val ssndPayload = ByteArrayOutputStream().apply {
            write(intBE(0)) // offset
            write(intBE(0)) // blockSize
            write(pcmBytes)
        }.toByteArray()

        val body = ByteArrayOutputStream().apply {
            write((if (isAifc) "AIFC" else "AIFF").toByteArray(Charsets.US_ASCII))
            write("COMM".toByteArray(Charsets.US_ASCII))
            write(intBE(commPayload.size))
            write(commPayload)
            if (commPayload.size % 2 != 0) write(0)

            write("SSND".toByteArray(Charsets.US_ASCII))
            write(intBE(ssndPayload.size))
            write(ssndPayload)
            if (ssndPayload.size % 2 != 0) write(0)
        }.toByteArray()

        return ByteArrayOutputStream().apply {
            write("FORM".toByteArray(Charsets.US_ASCII))
            write(intBE(body.size))
            write(body)
        }.toByteArray()
    }

    private fun shortBE(value: Int): ByteArray =
        ByteBuffer.allocate(2).order(ByteOrder.BIG_ENDIAN).putShort(value.toShort()).array()

    private fun intBE(value: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(value).array()

    private class CapturingExtractorOutput : ExtractorOutput {
        val track = CapturingTrackOutput()
        var capturedSeekMap: SeekMap? = null

        override fun track(id: Int, type: Int): TrackOutput = track
        override fun endTracks() = Unit
        override fun seekMap(seekMap: SeekMap) {
            capturedSeekMap = seekMap
        }
    }

    private class CapturingTrackOutput : TrackOutput {
        var capturedFormat: Format? = null
        var totalBytesWritten: Int = 0

        override fun format(format: Format) {
            capturedFormat = format
        }

        override fun sampleData(input: DataReader, length: Int, allowEndOfInput: Boolean, sampleDataPart: Int): Int {
            val buf = ByteArray(length)
            val read = input.read(buf, 0, length)
            if (read > 0) totalBytesWritten += read
            return read
        }

        override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) {
            data.skipBytes(length)
            totalBytesWritten += length
        }

        override fun sampleMetadata(
            timeUs: Long,
            flags: Int,
            size: Int,
            offset: Int,
            cryptoData: TrackOutput.CryptoData?
        ) = Unit
    }

    private class ByteArrayExtractorInput(
        private val data: ByteArray,
        private val maxReadBytes: Int = Int.MAX_VALUE
    ) : ExtractorInput {
        private var pos = 0
        private var peekPos = 0

        fun seekTo(newPosition: Long) {
            pos = newPosition.toInt()
            peekPos = pos
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (pos >= data.size) return C.RESULT_END_OF_INPUT
            val toRead = minOf(length, maxReadBytes, data.size - pos)
            System.arraycopy(data, pos, buffer, offset, toRead)
            pos += toRead
            peekPos = pos
            return toRead
        }

        override fun readFully(target: ByteArray, offset: Int, length: Int, allowEndOfInput: Boolean): Boolean {
            if (pos + length > data.size) return false
            System.arraycopy(data, pos, target, offset, length)
            pos += length
            peekPos = pos
            return true
        }

        override fun readFully(target: ByteArray, offset: Int, length: Int) {
            check(readFully(target, offset, length, false))
        }

        override fun skip(length: Int): Int {
            if (pos >= data.size) return C.RESULT_END_OF_INPUT
            val skipped = minOf(length, data.size - pos)
            pos += skipped
            peekPos = pos
            return skipped
        }

        override fun skipFully(length: Int, allowEndOfInput: Boolean): Boolean {
            if (pos + length > data.size) return false
            pos += length
            peekPos = pos
            return true
        }

        override fun skipFully(length: Int) {
            check(skipFully(length, false))
        }

        override fun peek(target: ByteArray, offset: Int, length: Int): Int {
            if (peekPos >= data.size) return C.RESULT_END_OF_INPUT
            val toRead = minOf(length, data.size - peekPos)
            System.arraycopy(data, peekPos, target, offset, toRead)
            peekPos += toRead
            return toRead
        }

        override fun peekFully(target: ByteArray, offset: Int, length: Int, allowEndOfInput: Boolean): Boolean {
            if (peekPos + length > data.size) return false
            System.arraycopy(data, peekPos, target, offset, length)
            peekPos += length
            return true
        }

        override fun peekFully(target: ByteArray, offset: Int, length: Int) {
            check(peekFully(target, offset, length, false))
        }

        override fun advancePeekPosition(length: Int, allowEndOfInput: Boolean): Boolean {
            if (peekPos + length > data.size) return false
            peekPos += length
            return true
        }

        override fun advancePeekPosition(length: Int) {
            check(advancePeekPosition(length, false))
        }

        override fun resetPeekPosition() {
            peekPos = pos
        }

        override fun getPeekPosition(): Long = peekPos.toLong()
        override fun getPosition(): Long = pos.toLong()
        override fun getLength(): Long = data.size.toLong()
        override fun <E : Throwable> setRetryPosition(position: Long, e: E) = throw e
    }
}
