package com.ttop.audiodeck.ui.screen.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardModeTest {

    @Test
    fun `fromPrefValue matches known modes case-insensitively`() {
        assertEquals(DashboardMode.Car, DashboardMode.fromPrefValue("car"))
        assertEquals(DashboardMode.Car, DashboardMode.fromPrefValue("CAR"))
        assertEquals(DashboardMode.Desk, DashboardMode.fromPrefValue("desk"))
        assertEquals(DashboardMode.Desk, DashboardMode.fromPrefValue("Desk"))
    }

    @Test
    fun `fromPrefValue defaults to Car for null or unknown values`() {
        assertEquals(DashboardMode.Car, DashboardMode.fromPrefValue(null))
        assertEquals(DashboardMode.Car, DashboardMode.fromPrefValue(""))
        assertEquals(DashboardMode.Car, DashboardMode.fromPrefValue("tablet"))
    }
}
