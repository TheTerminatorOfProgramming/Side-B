package com.ttop.audiodeck.core.audio

import android.media.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BitPerfectSelectionTest {

    private val dacCandidates = listOf(
        AudioOutputObserver.MixerFormatCandidate(0, 44100, 2, AudioFormat.ENCODING_PCM_16BIT),
        AudioOutputObserver.MixerFormatCandidate(1, 44100, 2, AudioFormat.ENCODING_PCM_24BIT_PACKED),
        AudioOutputObserver.MixerFormatCandidate(2, 48000, 2, AudioFormat.ENCODING_PCM_16BIT),
        AudioOutputObserver.MixerFormatCandidate(3, 48000, 2, AudioFormat.ENCODING_PCM_32BIT),
        AudioOutputObserver.MixerFormatCandidate(4, 96000, 2, AudioFormat.ENCODING_PCM_32BIT),
        AudioOutputObserver.MixerFormatCandidate(5, 192000, 2, AudioFormat.ENCODING_PCM_32BIT),
        AudioOutputObserver.MixerFormatCandidate(6, 384000, 2, AudioFormat.ENCODING_PCM_32BIT),
    )

    @Test
    fun `empty candidate list returns null`() {
        assertNull(
            AudioOutputObserver.selectBestBitPerfectCandidateIndex(
                candidates = emptyList(),
                targetSampleRate = 44100,
                targetChannelCount = 2
            )
        )
    }

    @Test
    fun `matches exact sample rate, channel count, and PCM encoding`() {
        val selected = AudioOutputObserver.selectBestBitPerfectCandidateIndex(
            candidates = dacCandidates,
            targetSampleRate = 44100,
            targetChannelCount = 2,
            targetEncoding = AudioFormat.ENCODING_PCM_16BIT
        )
        assertEquals(0, selected)
    }

    @Test
    fun `prefers highest PCM bit depth when encoding is unspecified`() {
        val selected = AudioOutputObserver.selectBestBitPerfectCandidateIndex(
            candidates = dacCandidates,
            targetSampleRate = 44100,
            targetChannelCount = 2,
            targetEncoding = -1
        )
        assertEquals(1, selected)
    }

    @Test
    fun `prefers smallest integer multiple higher rate instead of jumping to 384kHz`() {
        val subset = listOf(
            AudioOutputObserver.MixerFormatCandidate(0, 88200, 2, AudioFormat.ENCODING_PCM_24BIT_PACKED),
            AudioOutputObserver.MixerFormatCandidate(1, 96000, 2, AudioFormat.ENCODING_PCM_32BIT),
            AudioOutputObserver.MixerFormatCandidate(2, 384000, 2, AudioFormat.ENCODING_PCM_32BIT),
        )
        val selected = AudioOutputObserver.selectBestBitPerfectCandidateIndex(
            candidates = subset,
            targetSampleRate = 44100,
            targetChannelCount = 2
        )
        assertEquals(0, selected)
    }

    @Test
    fun `falls back to highest supported rate when track exceeds DAC maximum`() {
        val limitedDac = listOf(
            AudioOutputObserver.MixerFormatCandidate(0, 44100, 2, AudioFormat.ENCODING_PCM_16BIT),
            AudioOutputObserver.MixerFormatCandidate(1, 96000, 2, AudioFormat.ENCODING_PCM_24BIT_PACKED),
        )
        val selected = AudioOutputObserver.selectBestBitPerfectCandidateIndex(
            candidates = limitedDac,
            targetSampleRate = 192000,
            targetChannelCount = 2
        )
        assertEquals(1, selected)
    }

    @Test
    fun `when no active track format is known prefers 48kHz stereo over 384kHz`() {
        val selected = AudioOutputObserver.selectBestBitPerfectCandidateIndex(
            candidates = dacCandidates,
            targetSampleRate = -1,
            targetChannelCount = -1
        )
        assertEquals(3, selected)
    }
}
