package com.ttop.audiodeck.core.audio

import android.media.AudioFormat
import androidx.media3.common.C
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import com.ttop.audiodeck.core.model.audiodevice.BitPerfectState
import com.ttop.audiodeck.core.model.equalizer.BalanceState
import com.ttop.audiodeck.core.model.equalizer.CrossfeedMode
import com.ttop.audiodeck.core.model.equalizer.EqState
import com.ttop.audiodeck.core.model.equalizer.EqualizerSettings
import com.ttop.audiodeck.core.model.equalizer.ReplayGainState
import com.ttop.audiodeck.core.model.equalizer.SoundSettings
import com.ttop.audiodeck.core.model.equalizer.TempoState
import com.ttop.audiodeck.data.model.replaygain.ReplayGainMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioSignalPathBuilderTest {

    private val flac2496 = ActiveAudioFormat(
        sampleRate = 96000,
        channelCount = 2,
        pcmEncoding = C.ENCODING_PCM_24BIT,
        bitrate = 2_800_000,
        mimeType = "audio/flac",
        codecs = "flac"
    )

    private val mp3Format = ActiveAudioFormat(
        sampleRate = 44100,
        channelCount = 2,
        pcmEncoding = C.ENCODING_PCM_16BIT,
        bitrate = 320_000,
        mimeType = "audio/mpeg",
        codecs = null
    )

    private val usbDac = AudioDevice(
        type = AudioDeviceType.UsbDevice,
        productName = "FiiO KA13",
        address = "usb:1"
    )

    @Test
    fun `bit perfect active over usb dac produces BitPerfect quality and bypassed DSP stages`() {
        val snapshot = AudioSignalPathBuilder.build(
            format = flac2496,
            soundSettings = SoundSettings.Unspecified.copy(
                bitPerfect = true,
                crossfeed = CrossfeedMode.Default
            ),
            equalizerSettings = EqualizerSettings.Unspecified.copy(
                eqState = EqState.Unspecified.copy(supported = true, enabled = true)
            ),
            outputDevice = usbDac,
            outputDeviceName = "FiiO KA13",
            bitPerfectState = BitPerfectState.Active(
                deviceName = "FiiO KA13",
                sampleRate = 96000,
                channelCount = 2,
                encoding = AudioFormat.ENCODING_PCM_24BIT_PACKED,
                isVolumeFixed = false
            ),
            currentReplayGainDb = -4.2f,
            eqProfileName = "Harman",
            hasSavedDeviceProfile = true
        )

        assertEquals(SignalPathQuality.BitPerfect, snapshot.quality)
        assertEquals(5, snapshot.stages.size)
        assertEquals("LOSSLESS", snapshot.stages.first { it.kind == SignalStageKind.Source }.badge)
        assertTrue(snapshot.stages.first { it.kind == SignalStageKind.Dsp }.primaryDetail.contains("Bypassed"))
        assertTrue(snapshot.stages.first { it.kind == SignalStageKind.Equalizer }.primaryDetail.contains("Bypassed"))
        assertEquals("BIT-PERFECT", snapshot.stages.first { it.kind == SignalStageKind.Output }.badge)
        assertTrue(
            snapshot.stages.first { it.kind == SignalStageKind.Output }.secondaryDetail?.contains("Auto-Switch Profile Active") == true
        )
    }

    @Test
    fun `unmodified lossless flac without bit perfect produces Lossless quality`() {
        val snapshot = AudioSignalPathBuilder.build(
            format = flac2496,
            soundSettings = SoundSettings.Unspecified.copy(
                replayGain = ReplayGainState.Unspecified.copy(mode = ReplayGainMode.Off),
                crossfeed = CrossfeedMode.Off,
                balance = BalanceState.Unspecified.copy(center = 0f),
                tempo = TempoState.Unspecified.copy(speed = 1f, pitch = 1f, isFixedPitch = false)
            ),
            equalizerSettings = EqualizerSettings.Unspecified.copy(
                eqState = EqState.Unspecified.copy(supported = true, enabled = false)
            ),
            outputDevice = usbDac,
            outputDeviceName = "FiiO KA13",
            bitPerfectState = BitPerfectState.Inactive(isVolumeFixed = false),
            currentReplayGainDb = 0f,
            eqProfileName = null,
            hasSavedDeviceProfile = false
        )

        assertEquals(SignalPathQuality.Lossless, snapshot.quality)
    }

    @Test
    fun `active crossfeed or replaygain produces Enhanced quality with detailed DSP info`() {
        val snapshot = AudioSignalPathBuilder.build(
            format = flac2496,
            soundSettings = SoundSettings.Unspecified.copy(
                replayGain = ReplayGainState.Unspecified.copy(mode = ReplayGainMode.Track),
                crossfeed = CrossfeedMode.CMoy,
                balance = BalanceState.Unspecified.copy(center = 0.25f),
                tempo = TempoState.Unspecified.copy(speed = 1.1f, pitch = 1.0f, isFixedPitch = false)
            ),
            equalizerSettings = EqualizerSettings.Unspecified.copy(
                eqState = EqState.Unspecified.copy(supported = true, enabled = true)
            ),
            outputDevice = usbDac,
            outputDeviceName = "FiiO KA13",
            bitPerfectState = BitPerfectState.Inactive(isVolumeFixed = false),
            currentReplayGainDb = -5.5f,
            eqProfileName = "Studio Flat",
            hasSavedDeviceProfile = false
        )

        assertEquals(SignalPathQuality.Enhanced, snapshot.quality)
        val dspStage = snapshot.stages.first { it.kind == SignalStageKind.Dsp }
        assertTrue(dspStage.primaryDetail.contains("BS2B CMoy"))
        assertTrue(dspStage.primaryDetail.contains("Balance"))
        assertTrue(dspStage.primaryDetail.contains("Speed 1.10x"))
        val rgStage = snapshot.stages.first { it.kind == SignalStageKind.ReplayGain }
        assertTrue(rgStage.primaryDetail.contains("-5.5 dB"))
    }

    @Test
    fun `lossy mp3 without DSP produces Standard quality`() {
        val snapshot = AudioSignalPathBuilder.build(
            format = mp3Format,
            soundSettings = SoundSettings.Unspecified,
            equalizerSettings = EqualizerSettings.Unspecified.copy(
                eqState = EqState.Unspecified.copy(supported = true, enabled = false)
            ),
            outputDevice = AudioDevice(AudioDeviceType.BuiltinSpeaker, null),
            outputDeviceName = "Speaker",
            bitPerfectState = BitPerfectState.Inactive(isVolumeFixed = false),
            currentReplayGainDb = 0f,
            eqProfileName = null,
            hasSavedDeviceProfile = false
        )

        assertEquals(SignalPathQuality.Standard, snapshot.quality)
        assertEquals("MP3", mp3Format.codecLabel)
        assertEquals("320 kbps", mp3Format.bitrateLabel)
    }

    @Test
    fun `mono downmix and clip guard report Enhanced quality and appear in DSP stage`() {
        val snapshot = AudioSignalPathBuilder.build(
            format = flac2496,
            soundSettings = SoundSettings.Unspecified.copy(
                monoDownmix = true,
                clipGuard = true
            ),
            equalizerSettings = EqualizerSettings.Unspecified.copy(
                eqState = EqState.Unspecified.copy(supported = true, enabled = false)
            ),
            outputDevice = usbDac,
            outputDeviceName = "FiiO KA13",
            bitPerfectState = BitPerfectState.Inactive(isVolumeFixed = false),
            currentReplayGainDb = 0f,
            eqProfileName = null,
            hasSavedDeviceProfile = false
        )

        assertEquals(SignalPathQuality.Enhanced, snapshot.quality)
        val dspStage = snapshot.stages.first { it.kind == SignalStageKind.Dsp }
        assertTrue(dspStage.primaryDetail.contains("Mono Downmix"))
        assertTrue(dspStage.primaryDetail.contains("Clip-Guard Limiter"))
    }
}
