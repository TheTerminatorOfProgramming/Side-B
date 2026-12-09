package com.ttop.audiodeck.ui.screen.onboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardStepsTest {

    @Test
    fun `first launch includes all steps in order`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = false,
            isRerun = false,
            hasAllRequiredPermissions = false
        )

        assertEquals(
            listOf(
                OnboardStep.WELCOME,
                OnboardStep.WHATS_NEW,
                OnboardStep.PERMISSIONS,
                OnboardStep.EXPERIENCE,
                OnboardStep.CONTROLS,
                OnboardStep.CONFIGURATION
            ),
            steps
        )
    }

    @Test
    fun `permission request only shows permissions step`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = true,
            isRerun = true,
            hasAllRequiredPermissions = false
        )

        assertEquals(listOf(OnboardStep.PERMISSIONS), steps)
    }

    @Test
    fun `rerun with all required permissions granted skips permissions and configuration`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = false,
            isRerun = true,
            hasAllRequiredPermissions = true
        )

        assertEquals(
            listOf(
                OnboardStep.WELCOME,
                OnboardStep.WHATS_NEW,
                OnboardStep.EXPERIENCE,
                OnboardStep.CONTROLS
            ),
            steps
        )
    }

    @Test
    fun `rerun with missing required permissions keeps permissions and skips configuration`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = false,
            isRerun = true,
            hasAllRequiredPermissions = false
        )

        assertEquals(
            listOf(
                OnboardStep.WELCOME,
                OnboardStep.WHATS_NEW,
                OnboardStep.PERMISSIONS,
                OnboardStep.EXPERIENCE,
                OnboardStep.CONTROLS
            ),
            steps
        )
    }

    @Test
    fun `step navigation traverses sparse rerun step list cleanly`() {
        val steps = listOf(
            OnboardStep.WELCOME,
            OnboardStep.WHATS_NEW,
            OnboardStep.EXPERIENCE,
            OnboardStep.CONTROLS
        )

        assertEquals(OnboardStep.WHATS_NEW, nextOnboardStep(steps, OnboardStep.WELCOME))
        assertEquals(OnboardStep.EXPERIENCE, nextOnboardStep(steps, OnboardStep.WHATS_NEW))
        assertEquals(OnboardStep.CONTROLS, nextOnboardStep(steps, OnboardStep.EXPERIENCE))
        assertNull(nextOnboardStep(steps, OnboardStep.CONTROLS))

        assertNull(previousOnboardStep(steps, OnboardStep.WELCOME))
        assertEquals(OnboardStep.WELCOME, previousOnboardStep(steps, OnboardStep.WHATS_NEW))
        assertEquals(OnboardStep.WHATS_NEW, previousOnboardStep(steps, OnboardStep.EXPERIENCE))
        assertEquals(OnboardStep.EXPERIENCE, previousOnboardStep(steps, OnboardStep.CONTROLS))
    }
}
