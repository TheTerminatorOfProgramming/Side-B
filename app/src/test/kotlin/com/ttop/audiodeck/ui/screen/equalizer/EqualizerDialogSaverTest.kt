package com.ttop.audiodeck.ui.screen.equalizer

import androidx.compose.runtime.saveable.SaverScope
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.autoeq.AutoEqProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EqualizerDialogSaverTest {

    private val saverScope = SaverScope { true }

    private fun roundTrip(dialog: EqualizerDialog?): EqualizerDialog? {
        val saved = with(EqualizerDialog.Saver) { saverScope.save(dialog) }
        return saved?.let { EqualizerDialog.Saver.restore(it) }
    }

    @Test
    fun `all persistable dialog states survive save and restore`() {
        val persistable = listOf(
            EqualizerDialog.MenuBottomSheet,
            EqualizerDialog.ProfileSelector(),
            EqualizerDialog.ProfileSaver,
            EqualizerDialog.ExportProfiles,
            EqualizerDialog.ShareProfiles,
            EqualizerDialog.SetEngine,
            EqualizerDialog.ResetEqualizer,
            EqualizerDialog.ChangeBandCount(10),
            EqualizerDialog.ChangeBandCount(5)
        )

        for (dialog in persistable) {
            assertEquals(dialog, roundTrip(dialog))
        }
    }

    @Test
    fun `ProfileSelector drops transient subDialog on restore`() {
        val profile = EqProfile(name = "Rock", levels = floatArrayOf(1f, 0f, -1f))
        val dialog = EqualizerDialog.ProfileSelector(subDialog = ProfileSelectorSubDialog.Edit(profile))

        assertEquals(EqualizerDialog.ProfileSelector(subDialog = null), roundTrip(dialog))
    }

    @Test
    fun `transient payload dialogs and null restore to null`() {
        val eqProfile = EqProfile(name = "Jazz", levels = floatArrayOf(0f, 0f, 0f))
        val autoEqProfile = AutoEqProfile(name = "HD650", preamp = -5f, points = emptyList())

        assertNull(roundTrip(null))
        assertNull(roundTrip(EqualizerDialog.ImportProfiles(listOf(eqProfile))))
        assertNull(roundTrip(EqualizerDialog.ImportAutoEqProfile(autoEqProfile)))
        assertNull(roundTrip(EqualizerDialog.DeleteProfile(eqProfile)))
    }

    @Test
    fun `unknown or malformed saved tokens restore to null`() {
        assertNull(EqualizerDialog.Saver.restore(""))
        assertNull(EqualizerDialog.Saver.restore("unknown_dialog"))
        assertNull(EqualizerDialog.Saver.restore("change_band_count:not_an_int"))
    }
}
