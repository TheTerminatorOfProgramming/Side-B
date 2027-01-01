package com.ttop.audiodeck.playback.equalizer

import com.ttop.audiodeck.core.model.equalizer.EqEngineMode
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.EqState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class EqualizerManagerHelperTest {

    private val virtualizerUuid = UUID.fromString("37cc2c00-dddd-11db-8577-0002a5d5c51b")
    private val bassBoostUuid = UUID.fromString("0634f220-ddd4-11db-a0fc-0002a5d5c51b")
    private val loudnessUuid = UUID.fromString("fe3199be-aed0-413f-87bb-11260eb63cf1")

    private fun baseEqState(
        supported: Boolean = true,
        enabled: Boolean = true,
        disableReason: EqState.DisableReason? = null,
        preferredBandCount: Int = 10,
        engineMode: EqEngineMode = EqEngineMode.DynamicsProcessing
    ) = EqState(
        supported = supported,
        enabled = enabled,
        disableReason = disableReason,
        preferredBandCount = preferredBandCount,
        engineMode = engineMode,
        proMode = false
    )

    @Test
    fun `skips engine creation when equalizer is disabled or unsupported`() {
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(enabled = false),
                isSessionActive = true,
                currentEngineSessionId = null,
                currentEngineMode = null,
                currentEngineBandCount = null,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(supported = false, enabled = true),
                isSessionActive = true,
                currentEngineSessionId = null,
                currentEngineMode = null,
                currentEngineBandCount = null,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
    }

    @Test
    fun `creates engine when equalizer is usable and no engine exists`() {
        assertTrue(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(enabled = true),
                isSessionActive = false,
                currentEngineSessionId = null,
                currentEngineMode = null,
                currentEngineBandCount = null,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
    }

    @Test
    fun `creates engine when session id changes to a new valid session`() {
        assertTrue(
            shouldCreateEqEngine(
                sessionId = 99,
                eqState = baseEqState(enabled = true),
                isSessionActive = true,
                currentEngineSessionId = 42,
                currentEngineMode = EqEngineMode.DynamicsProcessing,
                currentEngineBandCount = 10,
                currentEngineReady = true,
                currentEngineHasControl = true
            )
        )
    }

    @Test
    fun `recreates engine when existing engine is not ready`() {
        assertTrue(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(enabled = true),
                isSessionActive = false,
                currentEngineSessionId = 42,
                currentEngineMode = EqEngineMode.DynamicsProcessing,
                currentEngineBandCount = 10,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
    }

    @Test
    fun `recreates engine when active session loses audio effect control`() {
        assertTrue(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(enabled = true),
                isSessionActive = true,
                currentEngineSessionId = 42,
                currentEngineMode = EqEngineMode.DynamicsProcessing,
                currentEngineBandCount = 10,
                currentEngineReady = true,
                currentEngineHasControl = false
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(enabled = true),
                isSessionActive = false,
                currentEngineSessionId = 42,
                currentEngineMode = EqEngineMode.DynamicsProcessing,
                currentEngineBandCount = 10,
                currentEngineReady = true,
                currentEngineHasControl = false
            )
        )
    }

    @Test
    fun `recreates engine when engine mode or dynamics processing band count mismatches`() {
        assertTrue(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(engineMode = EqEngineMode.Basic, preferredBandCount = 5),
                isSessionActive = true,
                currentEngineSessionId = 42,
                currentEngineMode = EqEngineMode.DynamicsProcessing,
                currentEngineBandCount = 10,
                currentEngineReady = true,
                currentEngineHasControl = true
            )
        )
        assertTrue(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(engineMode = EqEngineMode.DynamicsProcessing, preferredBandCount = 15),
                isSessionActive = true,
                currentEngineSessionId = 42,
                currentEngineMode = EqEngineMode.DynamicsProcessing,
                currentEngineBandCount = 10,
                currentEngineReady = true,
                currentEngineHasControl = true
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(engineMode = EqEngineMode.Basic, preferredBandCount = 10),
                isSessionActive = true,
                currentEngineSessionId = 42,
                currentEngineMode = EqEngineMode.Basic,
                currentEngineBandCount = 5,
                currentEngineReady = true,
                currentEngineHasControl = true
            )
        )
    }

    @Test
    fun `skips engine creation when healthy engine already matches session and state`() {
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(enabled = true, preferredBandCount = 10),
                isSessionActive = true,
                currentEngineSessionId = 42,
                currentEngineMode = EqEngineMode.DynamicsProcessing,
                currentEngineBandCount = 10,
                currentEngineReady = true,
                currentEngineHasControl = true
            )
        )
    }

    @Test
    fun `skips engine creation for unset or non-positive session ids`() {
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 0,
                eqState = baseEqState(enabled = true),
                isSessionActive = true,
                currentEngineSessionId = null,
                currentEngineMode = null,
                currentEngineBandCount = null,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = -1,
                eqState = baseEqState(enabled = true),
                isSessionActive = true,
                currentEngineSessionId = null,
                currentEngineMode = null,
                currentEngineBandCount = null,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
    }

    @Test
    fun `skips engine creation when eq state is unspecified or disabled by reason`() {
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = EqState.Unspecified,
                isSessionActive = true,
                currentEngineSessionId = null,
                currentEngineMode = null,
                currentEngineBandCount = null,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(
                    enabled = true,
                    disableReason = EqState.DisableReason.BitPerfect
                ),
                isSessionActive = true,
                currentEngineSessionId = null,
                currentEngineMode = null,
                currentEngineBandCount = null,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
        assertFalse(
            shouldCreateEqEngine(
                sessionId = 42,
                eqState = baseEqState(
                    enabled = true,
                    disableReason = EqState.DisableReason.AudioOffload
                ),
                isSessionActive = true,
                currentEngineSessionId = null,
                currentEngineMode = null,
                currentEngineBandCount = null,
                currentEngineReady = false,
                currentEngineHasControl = false
            )
        )
    }

    @Test
    fun `preserves previously known support flags when effect query returns empty`() {
        val resolved = resolveEqualizerSupport(
            requestedEngineMode = null,
            persistedEngineMode = EqEngineMode.DynamicsProcessing,
            availableEffectTypes = emptySet(),
            previouslyEqSupported = true,
            previouslyVirtualizerSupported = true,
            previouslyBassBoostSupported = false,
            previouslyLoudnessSupported = true,
            virtualizerType = virtualizerUuid,
            bassBoostType = bassBoostUuid,
            loudnessType = loudnessUuid
        )

        assertFalse(resolved.hasQueriedEffects)
        assertEquals(EqEngineMode.DynamicsProcessing, resolved.engineMode)
        assertTrue(resolved.eqSupported)
        assertTrue(resolved.virtualizerSupported)
        assertFalse(resolved.bassBoostSupported)
        assertTrue(resolved.loudnessSupported)
    }

    @Test
    fun `falls back to basic engine during auto initialization when only basic eq is reported`() {
        val resolved = resolveEqualizerSupport(
            requestedEngineMode = null,
            persistedEngineMode = null,
            availableEffectTypes = setOf(EqEngineMode.Basic.type, bassBoostUuid),
            previouslyEqSupported = false,
            previouslyVirtualizerSupported = false,
            previouslyBassBoostSupported = false,
            previouslyLoudnessSupported = false,
            virtualizerType = virtualizerUuid,
            bassBoostType = bassBoostUuid,
            loudnessType = loudnessUuid
        )

        assertTrue(resolved.hasQueriedEffects)
        assertEquals(EqEngineMode.Basic, resolved.engineMode)
        assertTrue(resolved.eqSupported)
        assertFalse(resolved.virtualizerSupported)
        assertTrue(resolved.bassBoostSupported)
        assertFalse(resolved.loudnessSupported)
    }

    @Test
    fun `respects explicitly requested engine mode when querying support`() {
        val resolved = resolveEqualizerSupport(
            requestedEngineMode = EqEngineMode.DynamicsProcessing,
            persistedEngineMode = EqEngineMode.Basic,
            availableEffectTypes = setOf(EqEngineMode.Basic.type),
            previouslyEqSupported = true,
            previouslyVirtualizerSupported = false,
            previouslyBassBoostSupported = false,
            previouslyLoudnessSupported = false,
            virtualizerType = virtualizerUuid,
            bassBoostType = bassBoostUuid,
            loudnessType = loudnessUuid
        )

        assertTrue(resolved.hasQueriedEffects)
        assertEquals(EqEngineMode.DynamicsProcessing, resolved.engineMode)
        assertFalse(resolved.eqSupported)
    }

    @Test
    fun `marks dynamics processing and ancillary effects supported when reported by audio effects`() {
        val resolved = resolveEqualizerSupport(
            requestedEngineMode = null,
            persistedEngineMode = null,
            availableEffectTypes = setOf(
                EqEngineMode.DynamicsProcessing.type,
                EqEngineMode.Basic.type,
                virtualizerUuid,
                bassBoostUuid,
                loudnessUuid
            ),
            previouslyEqSupported = false,
            previouslyVirtualizerSupported = false,
            previouslyBassBoostSupported = false,
            previouslyLoudnessSupported = false,
            virtualizerType = virtualizerUuid,
            bassBoostType = bassBoostUuid,
            loudnessType = loudnessUuid
        )

        assertTrue(resolved.hasQueriedEffects)
        assertEquals(EqEngineMode.DynamicsProcessing, resolved.engineMode)
        assertTrue(resolved.eqSupported)
        assertTrue(resolved.virtualizerSupported)
        assertTrue(resolved.bassBoostSupported)
        assertTrue(resolved.loudnessSupported)
    }

    @Test
    fun `parseEqProfilesJson decodes profile arrays larger than 1KB`() {
        val profiles = List(30) { index ->
            EqProfile(
                name = "Exported Profile Number $index",
                levels = FloatArray(10) { band -> (band - 5).toFloat() * 0.5f }
            )
        }
        val json = Json.encodeToString(profiles)
        assertTrue("Serialized payload must exceed legacy 1KB mark limit", json.length > 2048)

        val parsed = parseEqProfilesJson(json)
        assertEquals(30, parsed.size)
        assertEquals("Exported Profile Number 0", parsed.first().name)
        assertEquals("Exported Profile Number 29", parsed.last().name)
    }

    @Test
    fun `parseEqProfilesJson rejects non-array JSON`() {
        assertThrows(IllegalArgumentException::class.java) {
            parseEqProfilesJson("""{"name":"NotAnArray"}""")
        }
    }
}
