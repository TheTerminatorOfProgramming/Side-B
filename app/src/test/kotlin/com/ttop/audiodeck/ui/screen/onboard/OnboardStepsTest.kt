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
            hasAllRequiredPermissions = false,
            hasAccessibleMusicFolders = false
        )

        assertEquals(
            listOf(
                OnboardStep.WELCOME,
                OnboardStep.WHATS_NEW,
                OnboardStep.PERMISSIONS,
                OnboardStep.MUSIC_FOLDERS,
                OnboardStep.EXPERIENCE,
                OnboardStep.CONTROLS,
                OnboardStep.CONFIGURATION
            ),
            steps
        )
    }

    @Test
    fun `permission request with only missing runtime permissions shows permissions step`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = true,
            isRerun = true,
            hasAllRequiredPermissions = false,
            hasAccessibleMusicFolders = true
        )

        assertEquals(listOf(OnboardStep.PERMISSIONS), steps)
    }

    @Test
    fun `permission request with only missing music folders shows music folders step`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = true,
            isRerun = true,
            hasAllRequiredPermissions = true,
            hasAccessibleMusicFolders = false
        )

        assertEquals(listOf(OnboardStep.MUSIC_FOLDERS), steps)
    }

    @Test
    fun `permission request with missing permissions and music folders shows both steps`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = true,
            isRerun = true,
            hasAllRequiredPermissions = false,
            hasAccessibleMusicFolders = false
        )

        assertEquals(listOf(OnboardStep.PERMISSIONS, OnboardStep.MUSIC_FOLDERS), steps)
    }

    @Test
    fun `rerun with all required permissions and folders skips permissions music folders and configuration`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = false,
            isRerun = true,
            hasAllRequiredPermissions = true,
            hasAccessibleMusicFolders = true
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
            hasAllRequiredPermissions = false,
            hasAccessibleMusicFolders = true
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
    fun `rerun with missing music folders keeps music folders and skips configuration`() {
        val steps = resolveOnboardSteps(
            isPermissionRequest = false,
            isRerun = true,
            hasAllRequiredPermissions = true,
            hasAccessibleMusicFolders = false
        )

        assertEquals(
            listOf(
                OnboardStep.WELCOME,
                OnboardStep.WHATS_NEW,
                OnboardStep.MUSIC_FOLDERS,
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
