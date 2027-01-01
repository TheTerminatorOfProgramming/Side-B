package com.ttop.audiodeck.data.local

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataWriterPropertyMapTest {

    @Test
    fun `mergePropertyMap replaces and clears lowercase case-variant tags without duplicates`() {
        val existing = hashMapOf(
            "title" to arrayOf("Old Title"),
            "artist" to arrayOf("Old Artist"),
            "lyrics" to arrayOf("Old Lyrics"),
            "unsyncedlyrics" to arrayOf("Old Unsynced"),
            "replaygain_track_gain" to arrayOf("-6.50 dB"),
            "REPLAYGAIN_TRACK_GAIN" to arrayOf("-6.50 dB"),
            "CUSTOM_TAG" to arrayOf("keep-me")
        )

        val merged = MetadataWriter.mergePropertyMap(
            currentProperties = existing,
            propertiesToWrite = mapOf(
                MetadataReader.TITLE to "New Title",
                MetadataReader.LYRICS to "",
                "UNSYNCEDLYRICS" to null
            )
        )

        assertArrayEquals(arrayOf("New Title"), merged[MetadataReader.TITLE])
        assertFalse("Lowercase 'title' duplicate must be removed", merged.containsKey("title"))
        assertFalse("Lowercase 'lyrics' must be cleared", merged.containsKey("lyrics"))
        assertFalse("Uppercase 'LYRICS' must not be written when blank", merged.containsKey(MetadataReader.LYRICS))
        assertFalse("Lowercase 'unsyncedlyrics' must be cleared", merged.containsKey("unsyncedlyrics"))
        assertArrayEquals(arrayOf("Old Artist"), merged["artist"])
        assertArrayEquals(arrayOf("keep-me"), merged["CUSTOM_TAG"])
        assertTrue(merged.containsKey("REPLAYGAIN_TRACK_GAIN"))
        assertFalse(merged.containsKey("replaygain_track_gain"))
    }
}
