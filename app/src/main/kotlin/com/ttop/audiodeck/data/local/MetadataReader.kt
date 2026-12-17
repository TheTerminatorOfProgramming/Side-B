package com.ttop.audiodeck.data.local

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.kyant.taglib.AudioProperties
import com.kyant.taglib.Metadata
import com.kyant.taglib.Picture
import com.kyant.taglib.TagLib
import com.ttop.audiodeck.data.model.ChannelMode
import org.jaudiotagger.tag.reference.GenreTypes
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

fun Picture.toBitmap(): Bitmap? = BitmapFactory.decodeByteArray(data, 0, data.size)

class MetadataReader(uri: Uri, readPictures: Boolean = false) : KoinComponent {

    private var metadata: Metadata? = null
    private var audioProperties: AudioProperties? = null
    private var fallbackTags: Map<String, Array<String>>? = null
    private var fallbackBitrateKbps: Int = 0
    private var fallbackSampleRateHz: Int = 0
    private var fallbackPicture: Picture? = null

    private val pictures get() = metadata?.pictures
    private val tags get() = metadata?.propertyMap ?: fallbackTags

    val hasMetadata get() = metadata != null || !fallbackTags.isNullOrEmpty()
    val hasAudioProperties
        get() = (audioProperties != null && (audioProperties!!.bitrate > 0 || audioProperties!!.sampleRate > 0 || audioProperties!!.channels > 0)) ||
            fallbackBitrateKbps > 0 || fallbackSampleRateHz > 0

    init {
        try {
            get<ContentResolver>().openFileDescriptor(uri, "r")?.use {
                metadata = TagLib.getMetadata(it.dup().detachFd(), readPictures = readPictures)
                audioProperties = TagLib.getAudioProperties(it.dup().detachFd())
            }
        } catch (t: Throwable) {
            Log.e("MetadataWorker", "Error reading file $uri", t)
        }

        val needsFallback = metadata == null ||
            audioProperties == null ||
            audioProperties!!.bitrate <= 0 ||
            audioProperties!!.sampleRate <= 0 ||
            (readPictures && pictures.isNullOrEmpty())

        if (needsFallback && uri != Uri.EMPTY) {
            loadFallbackWithMediaMetadataRetriever(uri, readPictures)
        }
    }

    private fun loadFallbackWithMediaMetadataRetriever(uri: Uri, readPictures: Boolean) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(get<Context>(), uri)
            val bitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
            if (bitrateBps > 0) {
                fallbackBitrateKbps = bitrateBps / 1000
            }
            val sampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            if (sampleRate > 0) {
                fallbackSampleRateHz = sampleRate
            }
            if (metadata == null) {
                val extracted = hashMapOf<String, Array<String>>()
                fun put(key: String, metadataKey: Int) {
                    val value = retriever.extractMetadata(metadataKey)?.trim()
                    if (!value.isNullOrEmpty()) {
                        extracted[key] = arrayOf(value)
                    }
                }
                put(TITLE, MediaMetadataRetriever.METADATA_KEY_TITLE)
                put(ARTIST, MediaMetadataRetriever.METADATA_KEY_ARTIST)
                put(ALBUM, MediaMetadataRetriever.METADATA_KEY_ALBUM)
                put(ALBUM_ARTIST, MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                put(GENRE, MediaMetadataRetriever.METADATA_KEY_GENRE)
                put(YEAR, MediaMetadataRetriever.METADATA_KEY_YEAR)
                put(TRACK_NUMBER, MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                put(DISC_NUMBER, MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
                put(COMPOSER, MediaMetadataRetriever.METADATA_KEY_COMPOSER)
                if (extracted.isNotEmpty()) {
                    fallbackTags = extracted
                }
            }
            if (readPictures && pictures.isNullOrEmpty()) {
                val artBytes = retriever.embeddedPicture
                if (artBytes != null && artBytes.isNotEmpty()) {
                    fallbackPicture = Picture(
                        data = artBytes,
                        description = "",
                        pictureType = "Front Cover",
                        mimeType = "image/jpeg"
                    )
                }
            }
        } catch (_: Throwable) {
            // Best-effort fallback for formats TagLib cannot parse (e.g., WebM, MKA, ADTS, MIDI)
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun bitrate(): String? {
        val kbps = audioProperties?.bitrate?.takeIf { it > 0 } ?: fallbackBitrateKbps.takeIf { it > 0 } ?: return null
        return "$kbps kbps"
    }

    fun sampleRate(): String? {
        val rate = audioProperties?.sampleRate?.takeIf { it > 0 } ?: fallbackSampleRateHz.takeIf { it > 0 } ?: return null
        return if (rate >= 1000) {
            "%.1f kHz".format(rate / 1000.0)
        } else {
            "$rate Hz"
        }
    }

    fun channelMode(): ChannelMode? {
        val channelCount = audioProperties?.channels ?: -1
        if (channelCount < 1) return null
        return ChannelMode.fromChannels(channelCount)
    }

    fun channelName(): String? {
        val mode = channelMode()
        return if (mode != null) {
            get<Context>().getString(mode.labelRes)
        } else null
    }

    /**
     * Returns a map containing all the metadata present in the file.
     *
     * If there is no metadata or if the file read failed, this returns an empty map.
     */
    fun all() = tags ?: emptyMap()

    /**
     * Returns all possible values associated with a particular tag.
     *
     * This takes an array of delimiters as a parameter, which can be used to
     * force multiple values to be read.
     */
    fun all(key: String, delimiters: Array<String> = DEFAULT_DELIMITERS): Array<String>? {
        val values = lookupTagValues(key)
        if (values?.size == 1 && delimiters.isNotEmpty()) {
            val single = values.single()
            for (delimiter in delimiters) {
                if (single.contains(delimiter)) {
                    return single.split(delimiter).toTypedArray()
                }
            }
        }
        return values
    }

    private fun lookupTagValues(key: String): Array<String>? {
        val tagMap = tags ?: return null
        val upper = key.uppercase()
        val candidates = TAG_ALIASES[upper] ?: listOf(upper)
        for (candidate in candidates) {
            tagMap[candidate]?.takeIf { it.isNotEmpty() }?.let { return it }
            tagMap.entries.firstOrNull { it.key.equals(candidate, ignoreCase = true) }
                ?.value
                ?.takeIf { it.isNotEmpty() }
                ?.let { return it }
        }
        return null
    }

    fun get(key: String, index: Int, delimiters: Array<String> = DEFAULT_DELIMITERS) =
        all(key, delimiters = delimiters)?.getOrNull(index)

    fun first(key: String) = get(key, 0)

    fun value(key: String) = get(key, 0, delimiters = emptyArray())

    fun frontCover() = pictures?.find { it.pictureType == "Front Cover" }
        ?: pictures?.firstOrNull()
        ?: fallbackPicture

    fun merge(key: String, separator: String = "; "): String? {
        val values = all(key)
        if (values.isNullOrEmpty()) {
            return null
        }
        return if (values.size == 1) {
            values.single()
        } else {
            values.joinToString(separator = separator)
        }
    }

    fun genre() = first(GENRE)?.normalizeGenre()
    fun genres() = all(GENRE)?.map { it.normalizeGenre() }

    private fun String.normalizeGenre(): String {
        val genreAsNumber = toIntOrNull()
        if (genreAsNumber != null) {
            val normalizedGenreName = GenreTypes.getInstanceOf().getValueForId(genreAsNumber)
            if (!normalizedGenreName.isNullOrEmpty()) {
                return normalizedGenreName
            }
        }
        return this
    }

    companion object {
        private val DEFAULT_DELIMITERS = arrayOf("/", ";")

        const val TITLE = "TITLE"
        const val ARTIST = "ARTIST"
        const val ALBUM = "ALBUM"
        const val ALBUM_ARTIST = "ALBUMARTIST"
        const val GENRE = "GENRE"
        const val TRACK_NUMBER = "TRACKNUMBER"
        const val TRACK_TOTAL = "TRACKTOTAL"
        const val DISC_NUMBER = "DISCNUMBER"
        const val DISC_TOTAL = "DISCTOTAL"
        const val YEAR = "DATE"
        const val LYRICS = "LYRICS"
        const val LYRICIST = "LYRICIST"
        const val ARRANGER = "ARRANGER"
        const val COMPOSER = "COMPOSER"
        const val PRODUCER = "PRODUCER"
        const val COMMENT = "COMMENT"
        const val COPYRIGHT = "COPYRIGHT"

        private val TAG_ALIASES: Map<String, List<String>> = mapOf(
            ALBUM_ARTIST to listOf(ALBUM_ARTIST, "ALBUM ARTIST", "BAND"),
            YEAR to listOf(YEAR, "YEAR", "ORIGINALDATE", "ORIGINALYEAR", "RELEASEDATE"),
            TRACK_NUMBER to listOf(TRACK_NUMBER, "TRACK"),
            DISC_NUMBER to listOf(DISC_NUMBER, "DISC", "PART_NUMBER"),
            LYRICS to listOf(LYRICS, "UNSYNCEDLYRICS", "USLT")
        )
    }
}
