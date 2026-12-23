package com.ttop.audiodeck.data.local.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFormatSupportTest {

    @Test
    fun isAudioFile_acceptsAllMajorAudioFormats() {
        val majorFiles = listOf(
            "track.mp3", "TRACK.MP3", "track.mp2", "track.mp1",
            "album.flac", "ALBUM.FLAC",
            "podcast.opus", "PODCAST.OPUS",
            "song.ogg", "song.oga", "song.spx",
            "song.m4a", "book.m4b", "song.m4p", "song.aac", "song.adts", "song.alac",
            "master.wav", "master.wave",
            "studio.aiff", "studio.aif", "studio.aifc",
            "legacy.wma",
            "container.mka", "stream.weba",
            "lossless.ape", "lossless.wv", "lossy.mpc",
            "hires.dsf", "hires.dff",
            "surround.ac3", "surround.eac3", "surround.ec3", "surround.ac4", "surround.dts", "surround.thd",
            "voice.amr", "voice.awb", "clip.3ga",
            "apple.caf", "trueaudio.tta", "takfile.tak",
            "synth.mid", "synth.midi"
        )
        for (file in majorFiles) {
            assertTrue("Expected $file to be recognized as audio", AudioFormatSupport.isAudioFile(file, null))
            assertTrue(
                "Expected $file with application/octet-stream to be recognized as audio",
                AudioFormatSupport.isAudioFile(file, "application/octet-stream")
            )
        }
    }

    @Test
    fun isAudioFile_acceptsKnownAudioMimeTypesEvenWithUnknownExtension() {
        val mimes = listOf(
            "audio/mpeg",
            "audio/flac",
            "audio/opus",
            "audio/ogg",
            "audio/mp4",
            "audio/wav",
            "audio/aiff",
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
        for (mime in mimes) {
            assertTrue("Expected MIME $mime to be accepted", AudioFormatSupport.isAudioFile("file.bin", mime))
        }
    }

    @Test
    fun isAudioFile_rejectsHiddenPlaylistsLyricsImagesAndVideoContainers() {
        val rejected = listOf(
            ".hidden.mp3" to "audio/mpeg",
            ".nomedia" to null,
            "playlist.m3u" to "audio/x-mpegurl",
            "playlist.m3u8" to "audio/x-mpegurl",
            "lyrics.lrc" to "text/plain",
            "lyrics.ttml" to "application/xml",
            "cover.jpg" to "image/jpeg",
            "cover.png" to "image/png",
            "music_video.mp4" to "video/mp4",
            "music_video.mp4" to "audio/mp4",
            "music_video.mp4" to null,
            "music_video.MP4" to "application/octet-stream",
            "music_video.webm" to "video/webm",
            "music_video.webm" to "audio/webm",
            "music_video.webm" to null,
            "clip.3gp" to "video/3gpp",
            "clip.3gp" to "audio/3gpp",
            "clip.3gp" to null,
            "movie.mkv" to "video/x-matroska",
            "clip.avi" to "video/x-msvideo",
            "video.mov" to "video/quicktime",
            "video.m4v" to "video/mp4",
            "stream.ts" to "video/mp2t",
            "stream.ts" to null,
            "clip.wmv" to "video/x-ms-wmv",
            "clip.flv" to "video/x-flv",
            "clip.ogv" to "video/ogg",
            "clip.rm" to null,
            "unknown_video.bin" to "video/mp4",
            "unknown_video" to "video/x-matroska",
            "notes.txt" to "text/plain",
            "backup.adbf" to "application/octet-stream"
        )
        for (entry in rejected) {
            val name = entry.first
            val mime = entry.second
            assertFalse("Expected $name ($mime) to be rejected", AudioFormatSupport.isAudioFile(name, mime))
        }
    }

    @Test
    fun inferMimeType_returnsCanonicalMimeForMajorFormatsAndOverridesOctetStream() {
        assertEquals("audio/mpeg", AudioFormatSupport.inferMimeType("song.mp3", "application/octet-stream"))
        assertEquals("audio/flac", AudioFormatSupport.inferMimeType("track.flac", "application/octet-stream"))
        assertEquals("audio/opus", AudioFormatSupport.inferMimeType("voice.opus", "application/octet-stream"))
        assertEquals("audio/ogg", AudioFormatSupport.inferMimeType("track.ogg", null))
        assertEquals("audio/mp4", AudioFormatSupport.inferMimeType("track.m4a", null))
        assertEquals("audio/wav", AudioFormatSupport.inferMimeType("track.wav", null))
        assertEquals("audio/aiff", AudioFormatSupport.inferMimeType("track.aiff", null))
        assertEquals("audio/x-matroska", AudioFormatSupport.inferMimeType("track.mka", null))
        assertEquals("audio/webm", AudioFormatSupport.inferMimeType("track.weba", null))
        assertEquals("audio/flac", AudioFormatSupport.inferMimeType("noext", "application/x-flac"))
        assertEquals("audio/opus", AudioFormatSupport.inferMimeType("noext", "application/opus"))
    }

    @Test
    fun isLosslessPath_identifiesLosslessAndLossyFormatsAccurately() {
        val lossless = listOf("a.flac", "b.wav", "c.wave", "d.aiff", "e.aif", "f.aifc", "g.alac", "h.wv", "i.ape", "j.dsf", "k.dff", "l.tta", "m.tak", "n.thd")
        val lossy = listOf("a.mp3", "b.opus", "c.ogg", "d.aac", "e.m4a", "f.wma", "g.mpc", "h.ac3", "i.mid")

        lossless.forEach { assertTrue("Expected $it to be lossless", AudioFormatSupport.isLosslessPath(it)) }
        lossy.forEach { assertFalse("Expected $it to be lossy", AudioFormatSupport.isLosslessPath(it)) }
    }

    @Test
    fun displayFormatName_formatsMajorTypesCleanly() {
        assertEquals("MP3", AudioFormatSupport.displayFormatName("/music/track.mp3"))
        assertEquals("FLAC", AudioFormatSupport.displayFormatName("/music/track.flac"))
        assertEquals("Opus", AudioFormatSupport.displayFormatName("/music/track.opus"))
        assertEquals("Ogg Vorbis", AudioFormatSupport.displayFormatName("/music/track.ogg"))
        assertEquals("AAC / M4A", AudioFormatSupport.displayFormatName("/music/track.m4a"))
        assertEquals("AIFF", AudioFormatSupport.displayFormatName("/music/track.aiff"))
        assertEquals("WAV", AudioFormatSupport.displayFormatName("/music/track.wav"))
        assertEquals("DSD (DSF)", AudioFormatSupport.displayFormatName("/music/track.dsf"))
    }
}
