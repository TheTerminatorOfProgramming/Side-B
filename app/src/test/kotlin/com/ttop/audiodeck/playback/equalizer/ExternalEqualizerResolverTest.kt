package com.ttop.audiodeck.playback.equalizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalEqualizerResolverTest {

    @Test
    fun `deduplicateAndSortApps excludes self prefers panel apps and sorts by label`() {
        val panelApps = listOf(
            ExternalEqualizerApp(
                packageName = "com.ttop.audiodeck",
                activityName = "com.ttop.audiodeck.EqActivity",
                label = "AudioDeck",
                supportsAudioEffectPanel = true
            ),
            ExternalEqualizerApp(
                packageName = "com.sec.android.app.soundalive",
                activityName = "com.sec.android.app.soundalive.SoundAlive",
                label = "SoundAlive",
                supportsAudioEffectPanel = true
            ),
            ExternalEqualizerApp(
                packageName = "com.pittvandewitt.wavelet",
                activityName = "com.pittvandewitt.wavelet.PanelActivity",
                label = "Wavelet",
                supportsAudioEffectPanel = true
            ),
            ExternalEqualizerApp(
                packageName = "com.example.blanklabel",
                activityName = "com.example.blanklabel.Eq",
                label = "   ",
                supportsAudioEffectPanel = true
            )
        )
        val standaloneApps = listOf(
            ExternalEqualizerApp(
                packageName = "com.pittvandewitt.wavelet",
                activityName = null,
                label = "Wavelet Duplicate",
                supportsAudioEffectPanel = false
            ),
            ExternalEqualizerApp(
                packageName = "com.maxmpz.equalizer",
                activityName = null,
                label = "Poweramp Equalizer",
                supportsAudioEffectPanel = false
            )
        )

        val result = ExternalEqualizerResolver.deduplicateAndSortApps(
            panelApps = panelApps,
            standaloneApps = standaloneApps,
            selfPackageName = "com.ttop.audiodeck"
        )

        assertEquals(
            listOf(
                "com.example.blanklabel",
                "com.maxmpz.equalizer",
                "com.sec.android.app.soundalive",
                "com.pittvandewitt.wavelet"
            ),
            result.map { it.packageName }
        )
        val wavelet = result.first { it.packageName == "com.pittvandewitt.wavelet" }
        assertTrue(wavelet.supportsAudioEffectPanel)
        assertEquals("Wavelet", wavelet.label)
        assertEquals("com.example.blanklabel", result.first().label)
    }

    @Test
    fun `selectTargetApp returns null for blank or uninstalled package and matches installed package`() {
        val available = listOf(
            ExternalEqualizerApp(
                packageName = "com.maxmpz.equalizer",
                activityName = null,
                label = "Poweramp Equalizer",
                supportsAudioEffectPanel = false
            ),
            ExternalEqualizerApp(
                packageName = "com.pittvandewitt.wavelet",
                activityName = null,
                label = "Wavelet",
                supportsAudioEffectPanel = true
            )
        )

        assertNull(ExternalEqualizerResolver.selectTargetApp(available, ""))
        assertNull(ExternalEqualizerResolver.selectTargetApp(available, "   "))
        assertNull(ExternalEqualizerResolver.selectTargetApp(available, "com.removed.eq"))
        assertEquals(
            "com.pittvandewitt.wavelet",
            ExternalEqualizerResolver.selectTargetApp(available, "COM.PITTVANDEWITT.WAVELET")?.packageName
        )
    }
}
