package com.ttop.audiodeck.data.local.lyrics.lrc

import com.ttop.audiodeck.data.local.lyrics.LyricsInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcTapSyncEngineTest {

    @Test
    fun `parseFromText strips blank lines and parses both plain and existing LRC lines while preserving headers`() {
        val raw = """
            [ar:Boards of Canada]
            [ti:Roygbiv]
            [offset:250]

            [00:12.50] First synced line
            Plain second line
            [01:02.345] Third millisecond line
        """.trimIndent()

        val session = LrcTapSyncEngine.parseFromText(raw)
        assertEquals(listOf("[ar:Boards of Canada]", "[ti:Roygbiv]"), session.metadataHeaders)
        assertEquals(3, session.lines.size)
        assertEquals(12_500L, session.lines[0].timestampMs)
        assertEquals("First synced line", session.lines[0].text)
        assertNull(session.lines[1].timestampMs)
        assertEquals("Plain second line", session.lines[1].text)
        assertEquals(62_345L, session.lines[2].timestampMs)
        assertEquals("Third millisecond line", session.lines[2].text)
        // Cursor starts at first untimed line
        assertEquals(1, session.activeIndex)
    }

    @Test
    fun `stampCurrentLine advances cursor and undo restores previous state cleanly`() {
        var session = LrcTapSyncEngine.parseFromText("Line one\nLine two\nLine three")
        assertEquals(0, session.activeIndex)
        assertFalse(session.canUndo)

        session = LrcTapSyncEngine.stampCurrentLine(session, 5_120L)
        assertEquals(5_120L, session.lines[0].timestampMs)
        assertEquals(1, session.activeIndex)
        assertTrue(session.canUndo)

        session = LrcTapSyncEngine.stampCurrentLine(session, 10_840L)
        assertEquals(10_840L, session.lines[1].timestampMs)
        assertEquals(2, session.activeIndex)

        session = LrcTapSyncEngine.undo(session)
        assertNull(session.lines[1].timestampMs)
        assertEquals(5_120L, session.lines[0].timestampMs)
        assertEquals(1, session.activeIndex)
    }

    @Test
    fun `nudgeAllTimedLines and nudgeLine clamp safely at zero and support undo`() {
        var session = LrcTapSyncEngine.parseFromText("A\nB\nC")
        session = LrcTapSyncEngine.stampCurrentLine(session, 150L)
        session = LrcTapSyncEngine.stampCurrentLine(session, 2_000L)

        // Global negative nudge clamps line 0 to 0ms and shifts line 1 to 1750ms while keeping line 2 untimed
        val nudged = LrcTapSyncEngine.nudgeAllTimedLines(session, -250L)
        assertEquals(0L, nudged.lines[0].timestampMs)
        assertEquals(1_750L, nudged.lines[1].timestampMs)
        assertNull(nudged.lines[2].timestampMs)

        // Per-line positive nudge shifts only target line
        val fineNudged = LrcTapSyncEngine.nudgeLine(nudged, 1, 100L)
        assertEquals(0L, fineNudged.lines[0].timestampMs)
        assertEquals(1_850L, fineNudged.lines[1].timestampMs)

        val undone = LrcTapSyncEngine.undo(fineNudged)
        assertEquals(1_750L, undone.lines[1].timestampMs)
    }

    @Test
    fun `exportLrc generates standard LRC valid in Side-B LrcLyricsParser`() {
        var session = LrcTapSyncEngine.parseFromText(
            """
            [ti:Test Song]
            First verse line
            Second verse line
            """.trimIndent()
        )
        session = LrcTapSyncEngine.stampCurrentLine(session, 3_456L)
        session = LrcTapSyncEngine.stampCurrentLine(session, 65_004L)

        val exported = LrcTapSyncEngine.exportLrc(session)
        assertEquals(
            """
            [ti:Test Song]
            [00:03.46] First verse line
            [01:05.00] Second verse line
            """.trimIndent(),
            exported
        )

        val parser = LrcLyricsParser()
        val info = parser.getInfo(exported)
        assertTrue("Expected valid synced LRC, got $info", info is LyricsInfo.Valid && info.actuallySynced)
        val parsed = requireNotNull(parser.parse(exported, 180_000L, 0L, false))
        assertEquals(2, parsed.lines.size)
        assertEquals("First verse line", parsed.lines[0].content.content)
        assertEquals(3_460L, parsed.lines[0].start)
        assertEquals("Second verse line", parsed.lines[1].content.content)
        assertEquals(65_000L, parsed.lines[1].start)
    }

    @Test
    fun `activePlayingLineIndex tracks latest timed line at or before playback position`() {
        var session = LrcTapSyncEngine.parseFromText("One\nTwo\nThree")
        session = LrcTapSyncEngine.stampCurrentLine(session, 5_000L)
        session = LrcTapSyncEngine.stampCurrentLine(session, 12_000L)
        session = LrcTapSyncEngine.stampCurrentLine(session, 20_000L)

        assertEquals(-1, LrcTapSyncEngine.activePlayingLineIndex(session, 4_999L))
        assertEquals(0, LrcTapSyncEngine.activePlayingLineIndex(session, 5_000L))
        assertEquals(0, LrcTapSyncEngine.activePlayingLineIndex(session, 11_999L))
        assertEquals(1, LrcTapSyncEngine.activePlayingLineIndex(session, 12_500L))
        assertEquals(2, LrcTapSyncEngine.activePlayingLineIndex(session, 45_000L))
    }

    @Test
    fun `clearLineTimestamp and clearAllTimestamps work with undo`() {
        var session = LrcTapSyncEngine.parseFromText("One\nTwo")
        session = LrcTapSyncEngine.stampCurrentLine(session, 1_000L)
        session = LrcTapSyncEngine.stampCurrentLine(session, 2_000L)

        val clearedOne = LrcTapSyncEngine.clearLineTimestamp(session, 0)
        assertNull(clearedOne.lines[0].timestampMs)
        assertEquals(2_000L, clearedOne.lines[1].timestampMs)
        assertEquals(0, clearedOne.activeIndex)

        val clearedAll = LrcTapSyncEngine.clearAllTimestamps(session)
        assertEquals(0, clearedAll.timedCount)
        assertEquals(0, clearedAll.activeIndex)

        val restored = LrcTapSyncEngine.undo(clearedAll)
        assertEquals(2, restored.timedCount)
        assertEquals(1_000L, restored.lines[0].timestampMs)
        assertEquals(2_000L, restored.lines[1].timestampMs)
    }
}
