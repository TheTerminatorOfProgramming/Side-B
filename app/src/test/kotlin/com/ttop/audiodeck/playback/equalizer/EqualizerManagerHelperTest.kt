package com.ttop.audiodeck.playback.equalizer

import com.ttop.audiodeck.core.model.equalizer.EqEngineMode
import com.ttop.audiodeck.core.model.equalizer.EqState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerManagerHelperTest {

    private fun baseEqState(
        supported: Boolean = true,
        enabled: Boolean = false,
        disableReason: EqState.DisableReason? = null
    ) = EqState(
        supported = supported,
        enabled = enabled,
        disableReason = disableReason,
        preferredBandCount = 10,
        engineMode = EqEngineMode.DynamicsProcessing,
        proMode = false
    )

    @Test
    fun `creates engine when session id arrives even if equalizer is disabled`() {
        assertTrue(
            shouldCreateEqEngine(
                sessionId = 42,
                currentEngineSessionId = null,
                eqState = baseEqState(enabled = false)
            )
        )
    }

    @Test
    fun `creates engine when session id changes to a new valid session`() {
        assertTrue(
            shouldCreateEqEngine(
                sessionId = 99,
                currentEngineSessionId = 42,
                eqState = baseEqState(enabled = true)
            )
        )
    }

    @Test
    fun `skips engine creation when already attached to the same session`() {
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                currentEngineSessionId = 42,
                eqState = baseEqState(enabled = true)
            )
        )
    }

    @Test
    fun `skips engine creation for unset or non-positive session ids`() {
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 0,
                currentEngineSessionId = null,
                eqState = baseEqState(enabled = true)
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = -1,
                currentEngineSessionId = null,
                eqState = baseEqState(enabled = true)
            )
        )
    }

    @Test
    fun `skips engine creation when eq state is unspecified or disabled by reason`() {
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                currentEngineSessionId = null,
                eqState = EqState.Unspecified
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                currentEngineSessionId = null,
                eqState = baseEqState(
                    enabled = true,
                    disableReason = EqState.DisableReason.BitPerfect
                )
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                currentEngineSessionId = null,
                eqState = baseEqState(
                    enabled = true,
                    disableReason = EqState.DisableReason.AudioOffload
                )
            )
        )
    }
}
