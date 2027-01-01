/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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
package com.ttop.audiodeck.data.local

import android.net.Uri
import android.util.LruCache
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.replaygain.ReplayGain

object ReplayGainTagExtractor {

    private val cache = LruCache<Uri, ReplayGain>(128)

    private const val TAG_TRACK_GAIN = "REPLAYGAIN_TRACK_GAIN"
    private const val TAG_ALBUM_GAIN = "REPLAYGAIN_ALBUM_GAIN"
    private const val TAG_TRACK_PEAK = "REPLAYGAIN_TRACK_PEAK"
    private const val TAG_ALBUM_PEAK = "REPLAYGAIN_ALBUM_PEAK"

    private const val ITUNES_PREFIX = "----:com.apple.iTunes:"
    private const val OPUS_TRACK_GAIN = "R128_TRACK_GAIN"
    private const val OPUS_ALBUM_GAIN = "R128_ALBUM_GAIN"

    fun getReplayGain(song: Song): ReplayGain {
        if (song == Song.emptySong) {
            return ReplayGain.Empty
        }
        return getReplayGain(song.uri)
    }

    fun getReplayGain(uri: Uri): ReplayGain {
        var gainValues = cache.get(uri)
        if (gainValues == null) {
            val metadataReader = MetadataReader(uri)
            val rawTags = metadataReader.all()
            gainValues = parseFromTags(rawTags)

            cache.put(uri, gainValues)
        }
        return gainValues
    }

    internal fun parseFromTags(rawTags: Map<String, Array<String>>): ReplayGain {
        val gainTags = parseStandardTags(rawTags)
            .plus(parseItunesTags(rawTags))
            .plus(parseOpusR128(rawTags))

        return ReplayGain(
            albumGain = gainTags[TAG_ALBUM_GAIN] ?: 0f,
            trackGain = gainTags[TAG_TRACK_GAIN] ?: 0f,
            albumPeak = gainTags[TAG_ALBUM_PEAK] ?: 1f,
            trackPeak = gainTags[TAG_TRACK_PEAK] ?: 1f,
            hasAlbumGain = TAG_ALBUM_GAIN in gainTags,
            hasTrackGain = TAG_TRACK_GAIN in gainTags
        )
    }

    /** Cache-only, unlike [getReplayGain]. Safe on the audio thread. */
    fun peek(uri: Uri): ReplayGain? = cache.get(uri)

    fun clearCache() {
        cache.evictAll()
    }

    private fun findValueIgnoreCase(tags: Map<String, Array<String>>, key: String): String? {
        tags[key]?.firstOrNull()?.let { return it }
        return tags.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value?.firstOrNull()
    }

    private fun parseStandardTags(tags: Map<String, Array<String>>): Map<String, Float> {
        val result = mutableMapOf<String, Float>()
        findValueIgnoreCase(tags, TAG_TRACK_GAIN)?.let(::parseOrNull)?.let { result[TAG_TRACK_GAIN] = it }
        findValueIgnoreCase(tags, TAG_ALBUM_GAIN)?.let(::parseOrNull)?.let { result[TAG_ALBUM_GAIN] = it }
        findValueIgnoreCase(tags, TAG_TRACK_PEAK)?.let(::parseOrNull)?.takeIf { it >= 0f }?.let { result[TAG_TRACK_PEAK] = it }
        findValueIgnoreCase(tags, TAG_ALBUM_PEAK)?.let(::parseOrNull)?.takeIf { it >= 0f }?.let { result[TAG_ALBUM_PEAK] = it }
        return result
    }

    private fun parseItunesTags(tags: Map<String, Array<String>>): Map<String, Float> {
        val result = mutableMapOf<String, Float>()
        fun read(key: String, requireNonNegative: Boolean = false) {
            findValueIgnoreCase(tags, "$ITUNES_PREFIX$key")
                ?.let(::parseOrNull)
                ?.takeIf { !requireNonNegative || it >= 0f }
                ?.let { result[key] = it }
        }
        read(TAG_TRACK_GAIN)
        read(TAG_ALBUM_GAIN)
        read(TAG_TRACK_PEAK, requireNonNegative = true)
        read(TAG_ALBUM_PEAK, requireNonNegative = true)
        return result
    }

    private fun parseOpusR128(tags: Map<String, Array<String>>): Map<String, Float> {
        val result = mutableMapOf<String, Float>()

        fun convertR128ToDb(value: String?): Float? {
            return value?.trim()?.toIntOrNull()?.let { raw -> (raw / 256f) + 5f }
        }

        convertR128ToDb(findValueIgnoreCase(tags, OPUS_TRACK_GAIN))
            ?.let { result[TAG_TRACK_GAIN] = it }

        convertR128ToDb(findValueIgnoreCase(tags, OPUS_ALBUM_GAIN))
            ?.let { result[TAG_ALBUM_GAIN] = it }

        return result
    }

    private val NUMERIC_VALUE_REGEX = Regex("^[+-]?(?:\\d+(?:\\.\\d+)?|\\.\\d+)$")

    private fun parseOrNull(raw: String): Float? {
        val cleaned = raw
            .replace("dB", "", ignoreCase = true)
            .trim()
            .let { if ('.' !in it) it.replace(',', '.') else it }
        if (!NUMERIC_VALUE_REGEX.matches(cleaned)) return null
        return cleaned.toFloatOrNull()?.takeIf { it.isFinite() }
    }
}
