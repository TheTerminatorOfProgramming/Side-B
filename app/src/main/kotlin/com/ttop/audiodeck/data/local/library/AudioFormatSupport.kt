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

package com.ttop.audiodeck.data.local.library

import java.util.Locale

/**
 * Centralized registry of supported audio file extensions, MIME types, lossless classification,
 * and human-readable format names used across library scanning, playback, metadata, Cast,
 * and Song Info.
 */
object AudioFormatSupport {

    /**
     * All major audio file extensions supported for discovery and playback/metadata handling.
     */
    val AUDIO_EXTENSIONS: Set<String> = setOf(
        // MPEG / MP3 family
        "mp3", "mp2", "mp1", "mpga",
        // Lossless & Hi-Res PCM / DSD
        "flac", "alac", "wav", "wave", "aiff", "aif", "aifc", "pcm",
        "wv", "ape", "dsf", "dff", "tta", "tak", "ofr", "ofs", "shn",
        // Opus / Ogg / Xiph
        "opus", "ogg", "oga", "ogx", "spx",
        // AAC / M4A / Apple
        "m4a", "m4b", "m4p", "m4r", "aac", "adts", "caf",
        // Matroska / WebM audio
        "mka", "weba",
        // Windows Media / Musepack / RealAudio
        "wma", "mpc", "mpp", "mp+", "ra",
        // Dolby / DTS / Surround
        "ac3", "eac3", "ec3", "ac4", "dts", "thd", "mlp",
        // Mobile / Voice audio
        "3ga", "amr", "awb",
        // MIDI
        "mid", "midi", "xmf", "mxmf", "rtttl", "rtx", "ota", "imy"
    )

    /**
     * Extensions representing lossless or uncompressed audio formats.
     */
    val LOSSLESS_EXTENSIONS: Set<String> = setOf(
        "flac", "alac", "wav", "wave", "aiff", "aif", "aifc", "pcm",
        "wv", "ape", "dsf", "dff", "tta", "tak", "mlp", "thd",
        "ofr", "ofs", "shn"
    )

    /**
     * Extensions that must never be indexed as audio even if a document provider reports
     * an ambiguous or audio-like MIME type (e.g., playlists, lyrics, images, video containers).
     */
    val NON_AUDIO_EXTENSIONS: Set<String> = setOf(
        // Playlists & cue sheets
        "m3u", "m3u8", "pls", "xspf", "cue",
        // Lyrics & subtitles
        "lrc", "ttml", "srt", "vtt", "ass", "ssa",
        // Images
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif", "svg", "ico",
        // Video containers
        "mp4", "mkv", "webm", "m4v", "mov", "avi", "wmv", "flv", "f4v",
        "mpg", "mpeg", "mpe", "m2v", "ts", "mts", "m2ts", "vob", "ogv",
        "3gp", "3g2", "asf", "rm", "rmvb", "divx", "mp4v", "qt", "mxf",
        // Documents, archives, metadata, backups
        "txt", "nfo", "pdf", "md", "json", "xml", "html", "htm", "csv", "log",
        "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "apk", "adbf", "nomedia"
    )

    /**
     * Non-`audio/` MIME types commonly used by Android, SAF providers, and file managers
     * for audio files.
     */
    val AUDIO_APPLICATION_MIME_TYPES: Set<String> = setOf(
        "application/ogg",
        "application/x-ogg",
        "application/flac",
        "application/x-flac",
        "application/opus",
        "application/x-opus",
        "application/itunes",
        "application/x-wav",
        "application/x-aiff"
    )

    private val EXTENSION_TO_MIME_TYPE: Map<String, String> = mapOf(
        "mp3" to "audio/mpeg",
        "mp2" to "audio/mpeg",
        "mp1" to "audio/mpeg",
        "mpga" to "audio/mpeg",
        "flac" to "audio/flac",
        "opus" to "audio/opus",
        "ogg" to "audio/ogg",
        "oga" to "audio/ogg",
        "ogx" to "audio/ogg",
        "spx" to "audio/ogg",
        "m4a" to "audio/mp4",
        "m4b" to "audio/mp4",
        "m4p" to "audio/mp4",
        "m4r" to "audio/mp4",
        "alac" to "audio/mp4",
        "aac" to "audio/aac",
        "adts" to "audio/aac",
        "wav" to "audio/wav",
        "wave" to "audio/wav",
        "aiff" to "audio/aiff",
        "aif" to "audio/aiff",
        "aifc" to "audio/aiff",
        "wma" to "audio/x-ms-wma",
        "mka" to "audio/x-matroska",
        "weba" to "audio/webm",
        "3ga" to "audio/3gpp",
        "amr" to "audio/amr",
        "awb" to "audio/amr-wb",
        "ac3" to "audio/ac3",
        "eac3" to "audio/eac3",
        "ec3" to "audio/eac3",
        "ac4" to "audio/ac4",
        "dts" to "audio/vnd.dts",
        "thd" to "audio/true-hd",
        "mlp" to "audio/true-hd",
        "ape" to "audio/x-ape",
        "wv" to "audio/x-wavpack",
        "mpc" to "audio/x-musepack",
        "mpp" to "audio/x-musepack",
        "mp+" to "audio/x-musepack",
        "dsf" to "audio/x-dsf",
        "dff" to "audio/x-dff",
        "caf" to "audio/x-caf",
        "tta" to "audio/x-tta",
        "tak" to "audio/x-tak",
        "mid" to "audio/midi",
        "midi" to "audio/midi",
        "xmf" to "audio/midi",
        "mxmf" to "audio/midi"
    )

    private val EXTENSION_DISPLAY_NAMES: Map<String, String> = mapOf(
        "mp3" to "MP3",
        "mp2" to "MP2",
        "mp1" to "MP1",
        "mpga" to "MP3",
        "flac" to "FLAC",
        "opus" to "Opus",
        "ogg" to "Ogg Vorbis",
        "oga" to "Ogg Audio",
        "ogx" to "Ogg",
        "spx" to "Speex",
        "m4a" to "AAC / M4A",
        "m4b" to "M4B Audiobook",
        "m4p" to "M4P Audio",
        "m4r" to "M4R Audio",
        "alac" to "ALAC",
        "aac" to "AAC",
        "adts" to "AAC (ADTS)",
        "wav" to "WAV",
        "wave" to "WAV",
        "aiff" to "AIFF",
        "aif" to "AIFF",
        "aifc" to "AIFF-C",
        "pcm" to "PCM",
        "wma" to "WMA",
        "mka" to "Matroska Audio",
        "weba" to "WebM Audio",
        "3ga" to "3GPP Audio",
        "amr" to "AMR-NB",
        "awb" to "AMR-WB",
        "ac3" to "AC-3",
        "eac3" to "E-AC-3",
        "ec3" to "E-AC-3",
        "ac4" to "AC-4",
        "dts" to "DTS",
        "thd" to "Dolby TrueHD",
        "mlp" to "MLP",
        "ape" to "Monkey's Audio",
        "wv" to "WavPack",
        "mpc" to "Musepack",
        "mpp" to "Musepack",
        "mp+" to "Musepack",
        "dsf" to "DSD (DSF)",
        "dff" to "DSD (DFF)",
        "caf" to "CAF",
        "tta" to "True Audio",
        "tak" to "TAK",
        "ofr" to "OptimFROG",
        "ofs" to "OptimFROG",
        "shn" to "Shorten",
        "mid" to "MIDI",
        "midi" to "MIDI",
        "xmf" to "MIDI (XMF)",
        "mxmf" to "MIDI (MXMF)"
    )

    private val MIME_DISPLAY_NAMES: Map<String, String> = mapOf(
        "audio/mpeg" to "MP3",
        "audio/mp3" to "MP3",
        "audio/flac" to "FLAC",
        "application/flac" to "FLAC",
        "application/x-flac" to "FLAC",
        "audio/opus" to "Opus",
        "application/opus" to "Opus",
        "application/x-opus" to "Opus",
        "audio/ogg" to "Ogg Vorbis",
        "audio/vorbis" to "Ogg Vorbis",
        "application/ogg" to "Ogg Vorbis",
        "application/x-ogg" to "Ogg Vorbis",
        "audio/mp4" to "AAC / M4A",
        "audio/mp4a-latm" to "AAC",
        "audio/aac" to "AAC",
        "audio/alac" to "ALAC",
        "audio/wav" to "WAV",
        "audio/x-wav" to "WAV",
        "audio/vnd.wave" to "WAV",
        "audio/aiff" to "AIFF",
        "audio/x-aiff" to "AIFF",
        "audio/x-ms-wma" to "WMA",
        "audio/x-matroska" to "Matroska Audio",
        "audio/webm" to "WebM Audio",
        "audio/ac3" to "AC-3",
        "audio/eac3" to "E-AC-3",
        "audio/ac4" to "AC-4",
        "audio/vnd.dts" to "DTS",
        "audio/true-hd" to "Dolby TrueHD",
        "audio/amr" to "AMR-NB",
        "audio/amr-wb" to "AMR-WB",
        "audio/midi" to "MIDI",
        "audio/x-midi" to "MIDI"
    )

    fun extensionOf(pathOrName: String?): String {
        if (pathOrName.isNullOrBlank()) return ""
        val clean = pathOrName.substringBefore('?').substringBefore('#')
        val name = clean.substringAfterLast('/').substringAfterLast('\\')
        val dotIdx = name.lastIndexOf('.')
        if (dotIdx <= 0 || dotIdx == name.lastIndex) return ""
        return name.substring(dotIdx + 1).lowercase(Locale.ROOT)
    }

    fun isAudioMimeType(mimeType: String?): Boolean {
        val mime = mimeType?.trim()?.lowercase(Locale.ROOT) ?: return false
        if (mime.isEmpty()) return false
        return mime.startsWith("audio/") || mime in AUDIO_APPLICATION_MIME_TYPES
    }

    fun isVideoMimeType(mimeType: String?): Boolean {
        val mime = mimeType?.trim()?.lowercase(Locale.ROOT) ?: return false
        return mime.startsWith("video/")
    }

    fun isNonAudioFile(displayName: String, mimeType: String?): Boolean {
        val cleanName = displayName.substringAfterLast('/').substringAfterLast('\\')
        if (cleanName.startsWith(".")) return true
        if (isVideoMimeType(mimeType)) return true
        val ext = extensionOf(cleanName)
        return ext in NON_AUDIO_EXTENSIONS
    }

    fun isAudioFile(displayName: String, mimeType: String?): Boolean {
        val cleanName = displayName.substringAfterLast('/').substringAfterLast('\\')
        if (cleanName.startsWith(".")) return false
        if (isVideoMimeType(mimeType)) return false
        val ext = extensionOf(cleanName)
        if (ext in NON_AUDIO_EXTENSIONS) return false
        if (ext in AUDIO_EXTENSIONS) return true
        return isAudioMimeType(mimeType)
    }

    fun isLosslessExtension(extension: String): Boolean {
        return extension.trim().lowercase(Locale.ROOT) in LOSSLESS_EXTENSIONS
    }

    fun isLosslessPath(pathOrName: String?): Boolean {
        return isLosslessExtension(extensionOf(pathOrName))
    }

    fun isOpus(pathOrName: String?, mimeType: String? = null): Boolean {
        if (extensionOf(pathOrName) == "opus") return true
        val mime = mimeType?.trim()?.lowercase(Locale.ROOT) ?: return false
        return mime == "audio/opus" || mime == "application/opus" || mime == "application/x-opus"
    }

    /**
     * Infers a canonical audio MIME type from the filename/extension and optional provider MIME type.
     * Avoids returning generic types such as `application/octet-stream` when the extension is known.
     */
    fun inferMimeType(pathOrName: String?, contentMimeType: String? = null): String {
        val ext = extensionOf(pathOrName)
        EXTENSION_TO_MIME_TYPE[ext]?.let { return it }

        val normalized = contentMimeType?.trim()?.lowercase(Locale.ROOT)
        if (!normalized.isNullOrEmpty() &&
            normalized != "application/octet-stream" &&
            normalized != "*/*"
        ) {
            when (normalized) {
                "application/x-flac", "application/flac" -> return "audio/flac"
                "application/opus", "application/x-opus" -> return "audio/opus"
                "application/ogg", "application/x-ogg" -> return "audio/ogg"
                "application/x-wav" -> return "audio/wav"
                "application/x-aiff" -> return "audio/aiff"
                "application/itunes" -> return "audio/mp4"
                else -> if (normalized.startsWith("audio/")) return normalized
            }
        }
        return "audio/mpeg"
    }

    /**
     * Returns a user-friendly display name for the audio format based on filename/extension
     * or MIME type (e.g., `"FLAC"`, `"Opus"`, `"MP3"`, `"AIFF"`).
     */
    fun displayFormatName(pathOrName: String?, mimeType: String? = null): String? {
        val ext = extensionOf(pathOrName)
        if (ext.isNotEmpty()) {
            EXTENSION_DISPLAY_NAMES[ext]?.let { return it }
            return ext.uppercase(Locale.ROOT)
        }
        val normalized = mimeType?.trim()?.lowercase(Locale.ROOT)
        if (!normalized.isNullOrEmpty()) {
            MIME_DISPLAY_NAMES[normalized]?.let { return it }
        }
        return null
    }
}
