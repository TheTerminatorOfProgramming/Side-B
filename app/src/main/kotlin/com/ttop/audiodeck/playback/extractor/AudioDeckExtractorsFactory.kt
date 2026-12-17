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

package com.ttop.audiodeck.playback.extractor

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import com.ttop.audiodeck.data.local.library.AudioFormatSupport

/**
 * [ExtractorsFactory] extending Media3's [DefaultExtractorsFactory] (MP3, FLAC, Ogg/Opus,
 * MP4/M4A/ALAC, Matroska/WebM, WAV, AAC/ADTS, AC-3, E-AC-3, AC-4, AMR, MIDI) with native
 * [AiffExtractor] support for AIFF/AIFF-C audio files.
 */
@OptIn(UnstableApi::class)
class AudioDeckExtractorsFactory(
    enableMp3IndexSeeking: Boolean = false
) : ExtractorsFactory {

    private val delegate = DefaultExtractorsFactory()
        .setConstantBitrateSeekingEnabled(true)
        .also { factory ->
            if (enableMp3IndexSeeking) {
                factory.setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)
            }
        }

    override fun createExtractors(): Array<Extractor> {
        return delegate.createExtractors() + AiffExtractor()
    }

    override fun createExtractors(
        uri: Uri,
        responseHeaders: Map<String, List<String>>
    ): Array<Extractor> {
        val base = delegate.createExtractors(uri, responseHeaders)
        val ext = AudioFormatSupport.extensionOf(uri.lastPathSegment ?: uri.path)
        val isAiffHint = ext == "aiff" || ext == "aif" || ext == "aifc" ||
            responseHeaders.entries.any { (k, values) ->
                k.equals("Content-Type", ignoreCase = true) &&
                    values.any { it.contains("aiff", ignoreCase = true) }
            }
        return if (isAiffHint) {
            arrayOf(AiffExtractor(), *base)
        } else {
            base + AiffExtractor()
        }
    }
}
