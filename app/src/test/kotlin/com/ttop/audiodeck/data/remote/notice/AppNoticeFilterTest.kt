package com.ttop.audiodeck.data.remote.notice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AppNoticeFilterTest {

    private val baseNowMillis = Instant.parse("2026-12-08T12:00:00Z").toEpochMilli()

    @Test
    fun parsesPayloadAndIgnoresUnknownFields() {
        val raw = """
            {
              "schemaVersion": 1,
              "futureField": "ignored",
              "notices": [
                {
                  "id": "yt-outage-2026-12",
                  "revision": 2,
                  "active": true,
                  "title": "Music video search issue",
                  "message": "We are working on a fix for **YouTube** search.",
                  "severity": "warning",
                  "publishedAt": "2026-12-08",
                  "minVersionCode": 300,
                  "maxVersionCode": 350,
                  "expiresAt": "2026-12-20",
                  "dismissible": true,
                  "actionLabel": "Status Page",
                  "actionUrl": "https://github.com/TheTerminatorOfProgramming/AudioDeck/issues",
                  "extraUnknownKey": 123
                }
              ]
            }
        """.trimIndent()

        val payload = AppNoticeJson.decodeFromString<AppNoticesPayload>(raw)
        assertEquals(1, payload.schemaVersion)
        assertEquals(1, payload.notices.size)
        val notice = payload.notices.first()
        assertEquals("yt-outage-2026-12", notice.id)
        assertEquals(2, notice.revision)
        assertEquals(AppNoticeSeverity.Warning, notice.parsedSeverity)
        assertEquals("yt-outage-2026-12#2", notice.dismissalKey())
    }

    @Test
    fun filtersByActiveBlankFieldsAndVersionBounds() {
        val notices = listOf(
            AppNotice(id = "inactive", active = false, title = "Off", message = "Hidden"),
            AppNotice(id = "blank-title", active = true, title = "   ", message = "Body"),
            AppNotice(id = "too-low", title = "Low", message = "Body", minVersionCode = 321),
            AppNotice(id = "too-high", title = "High", message = "Body", maxVersionCode = 319),
            AppNotice(id = "exact-match", title = "Match", message = "Body", minVersionCode = 320, maxVersionCode = 320)
        )

        val selected = AppNoticeFilter.selectApplicableNotices(
            notices = notices,
            currentVersionCode = 320,
            nowEpochMillis = baseNowMillis,
            dismissedKeys = emptySet(),
            includeDismissed = false
        )

        assertEquals(listOf("exact-match"), selected.map { it.id })
    }

    @Test
    fun filtersExpiredDateAndTimestampNotices() {
        val notices = listOf(
            AppNotice(id = "expired-date", title = "Old Date", message = "Body", expiresAt = "2026-12-07"),
            AppNotice(id = "today-date", title = "Today Date", message = "Body", expiresAt = "2026-12-08"),
            AppNotice(id = "expired-ts", title = "Old TS", message = "Body", expiresAt = "2026-12-08T11:59:59Z"),
            AppNotice(id = "future-ts", title = "Future TS", message = "Body", expiresAt = "2026-12-08T12:00:01Z")
        )

        val selected = AppNoticeFilter.selectApplicableNotices(
            notices = notices,
            currentVersionCode = 320,
            nowEpochMillis = baseNowMillis,
            dismissedKeys = emptySet(),
            includeDismissed = false
        )

        assertEquals(listOf("today-date", "future-ts"), selected.map { it.id })
    }

    @Test
    fun respectsDismissalRevisionIncludeDismissedAndNonDismissible() {
        val rev1Dismissed = AppNotice(id = "issue-1", revision = 1, title = "Rev 1", message = "Body")
        val rev2Updated = AppNotice(id = "issue-1", revision = 2, title = "Rev 2", message = "Updated body")
        val stickyNotice = AppNotice(id = "sticky", revision = 1, title = "Sticky", message = "Important", dismissible = false)

        val dismissedKeys = setOf("issue-1#1", "sticky#1")

        val autoSelected = AppNoticeFilter.selectApplicableNotices(
            notices = listOf(rev1Dismissed, rev2Updated, stickyNotice),
            currentVersionCode = 320,
            nowEpochMillis = baseNowMillis,
            dismissedKeys = dismissedKeys,
            includeDismissed = false
        )
        assertEquals(listOf("Rev 2", "Sticky"), autoSelected.map { it.title })

        val manualSelected = AppNoticeFilter.selectApplicableNotices(
            notices = listOf(rev1Dismissed, rev2Updated, stickyNotice),
            currentVersionCode = 320,
            nowEpochMillis = baseNowMillis,
            dismissedKeys = dismissedKeys,
            includeDismissed = true
        )
        assertEquals(listOf("Rev 1", "Rev 2", "Sticky"), manualSelected.map { it.title })
    }

    @Test
    fun sortsApplicableNoticesBySeverityPriority() {
        val notices = listOf(
            AppNotice(id = "resolved", title = "Resolved", message = "Fixed", severity = "resolved"),
            AppNotice(id = "info", title = "Info", message = "FYI", severity = "info"),
            AppNotice(id = "critical", title = "Critical", message = "Urgent", severity = "critical"),
            AppNotice(id = "warning", title = "Warning", message = "Degraded", severity = "warning")
        )

        val selected = AppNoticeFilter.selectApplicableNotices(
            notices = notices,
            currentVersionCode = 320,
            nowEpochMillis = baseNowMillis,
            dismissedKeys = emptySet(),
            includeDismissed = false
        )

        assertEquals(listOf("critical", "warning", "info", "resolved"), selected.map { it.id })
    }

    @Test
    fun validatesActionUrlsStrictlyToHttps() {
        assertTrue(AppNoticeFilter.isSafeActionUrl("https://github.com/TheTerminatorOfProgramming/AudioDeck/issues"))
        assertTrue(AppNoticeFilter.isSafeActionUrl("  HTTPS://example.com/status  "))
        assertFalse(AppNoticeFilter.isSafeActionUrl("http://example.com/status"))
        assertFalse(AppNoticeFilter.isSafeActionUrl("javascript:alert(1)"))
        assertFalse(AppNoticeFilter.isSafeActionUrl("file:///etc/passwd"))
        assertFalse(AppNoticeFilter.isSafeActionUrl("https://"))
        assertFalse(AppNoticeFilter.isSafeActionUrl(""))
        assertFalse(AppNoticeFilter.isSafeActionUrl(null))
    }
}
