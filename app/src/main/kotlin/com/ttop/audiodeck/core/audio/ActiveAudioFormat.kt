package com.ttop.audiodeck.core.audio

import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import java.util.Locale

@Immutable
data class ActiveAudioFormat(
    val sampleRate: Int = -1,
    val channelCount: Int = -1,
    val pcmEncoding: Int = -1,
    val bitrate: Int = -1,
    val mimeType: String? = null,
    val codecs: String? = null
) {
    val isValid: Boolean
        get() = sampleRate > 0 || channelCount > 0 || !mimeType.isNullOrBlank()

    val codecLabel: String
        get() {
            val raw = (mimeType ?: codecs).orEmpty().lowercase(Locale.ROOT)
            return when {
                "flac" in raw -> "FLAC"
                "alac" in raw -> "ALAC"
                "opus" in raw -> "Opus"
                "vorbis" in raw -> "Vorbis"
                "mpeg" in raw || "mp3" in raw -> "MP3"
                "mp4a" in raw || "aac" in raw -> "AAC"
                "wav" in raw || "raw" in raw -> "PCM / WAV"
                "aiff" in raw -> "AIFF"
                "dsd" in raw || "dsf" in raw -> "DSD"
                "ac3" in raw -> "AC-3"
                "eac3" in raw -> "E-AC-3"
                !codecs.isNullOrBlank() -> codecs.uppercase(Locale.ROOT)
                !mimeType.isNullOrBlank() -> mimeType.substringAfter('/').uppercase(Locale.ROOT)
                else -> "PCM"
            }
        }

    val isLosslessCodec: Boolean
        get() {
            val label = codecLabel
            return label == "FLAC" || label == "ALAC" || label == "PCM / WAV" ||
                label == "AIFF" || label == "DSD" || label == "PCM"
        }

    @get:OptIn(UnstableApi::class)
    val bitDepthLabel: String?
        get() = when (pcmEncoding) {
            C.ENCODING_PCM_8BIT -> "8-bit"
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> "16-bit"
            C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> "24-bit"
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN -> "32-bit"
            C.ENCODING_PCM_FLOAT -> "32-bit Float"
            else -> null
        }

    val sampleRateLabel: String?
        get() = if (sampleRate > 0) {
            val khz = sampleRate / 1000.0
            if (sampleRate % 1000 == 0) {
                "${sampleRate / 1000} kHz"
            } else {
                String.format(Locale.US, "%.1f kHz", khz)
            }
        } else null

    val channelLabel: String?
        get() = when (channelCount) {
            1 -> "Mono"
            2 -> "Stereo"
            6 -> "5.1"
            8 -> "7.1"
            else -> if (channelCount > 0) "${channelCount}ch" else null
        }

    val bitrateLabel: String?
        get() = if (bitrate > 0) "${bitrate / 1000} kbps" else null

    companion object {
        val Empty = ActiveAudioFormat()
    }
}
