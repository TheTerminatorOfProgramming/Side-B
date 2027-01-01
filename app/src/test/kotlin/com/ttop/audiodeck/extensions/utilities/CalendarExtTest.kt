package com.ttop.audiodeck.extensions.utilities

import com.ttop.audiodeck.util.PlaylistCutoff
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class CalendarExtTest {

    private fun utcCalendar(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 12,
        minute: Int = 0,
        second: Int = 0,
        firstDayOfWeek: Int = Calendar.MONDAY
    ): Calendar {
        return GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            this.firstDayOfWeek = firstDayOfWeek
            set(year, month, day, hour, minute, second)
            set(Calendar.MILLISECOND, 0)
        }
    }

    @Test
    fun `getElapsedWeek handles both Monday and Sunday week starts including wrap-around`() {
        val msPerDay = 24L * 60L * 60L * 1000L
        val halfDay = 12L * 60L * 60L * 1000L

        // 2026-04-05 is a Sunday
        val sundayMondayFirst = utcCalendar(2026, Calendar.APRIL, 5, firstDayOfWeek = Calendar.MONDAY)
        assertEquals(6 * msPerDay + halfDay, sundayMondayFirst.getElapsedWeek())

        val sundaySundayFirst = utcCalendar(2026, Calendar.APRIL, 5, firstDayOfWeek = Calendar.SUNDAY)
        assertEquals(halfDay, sundaySundayFirst.getElapsedWeek())

        // 2026-04-06 is a Monday
        val mondaySundayFirst = utcCalendar(2026, Calendar.APRIL, 6, firstDayOfWeek = Calendar.SUNDAY)
        assertEquals(1 * msPerDay + halfDay, mondaySundayFirst.getElapsedWeek())

        val mondayMondayFirst = utcCalendar(2026, Calendar.APRIL, 6, firstDayOfWeek = Calendar.MONDAY)
        assertEquals(halfDay, mondayMondayFirst.getElapsedWeek())
    }

    @Test
    fun `getElapsedYear includes January days for February and later`() {
        val msPerDay = 24L * 60L * 60L * 1000L
        val feb1Noon = utcCalendar(2026, Calendar.FEBRUARY, 1, hour = 12)
        // Jan has 31 days + 12 hours of Feb 1
        val expected = 31 * msPerDay + 12L * 60L * 60L * 1000L
        assertEquals(expected, feb1Noon.getElapsedYear())

        val jan1Start = utcCalendar(2026, Calendar.JANUARY, 1, hour = 0)
        assertEquals(jan1Start.timeInMillis, feb1Noon.getCutoffTimeMillis(PlaylistCutoff.THIS_YEAR))
    }

    @Test
    fun `getCutoffTimeMillis uses receiver calendar timestamp rather than wall clock`() {
        val fixedNow = utcCalendar(2025, Calendar.MARCH, 15, hour = 8, minute = 30)
        val expectedStartOfMonth = utcCalendar(2025, Calendar.MARCH, 1, hour = 0, minute = 0)
        assertEquals(expectedStartOfMonth.timeInMillis, fixedNow.getCutoffTimeMillis(PlaylistCutoff.THIS_MONTH))

        val expectedStartOfToday = utcCalendar(2025, Calendar.MARCH, 15, hour = 0, minute = 0)
        assertEquals(expectedStartOfToday.timeInMillis, fixedNow.getCutoffTimeMillis(PlaylistCutoff.TODAY))
    }
}
