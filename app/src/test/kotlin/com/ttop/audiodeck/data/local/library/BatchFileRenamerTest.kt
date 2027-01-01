package com.ttop.audiodeck.data.local.library

import org.junit.Assert.assertEquals
import org.junit.Test

class BatchFileRenamerTest {

    @Test
    fun `extracts disc and track numbers from encoded Side-B trackNumber`() {
        assertEquals(0, BatchFileRenamer.extractDiscNumber(7))
        assertEquals(7, BatchFileRenamer.extractTrackNumber(7))

        assertEquals(2, BatchFileRenamer.extractDiscNumber(2005))
        assertEquals(5, BatchFileRenamer.extractTrackNumber(2005))
    }

    @Test
    fun `formats standard templates while sanitizing illegal characters and preserving extension`() {
        val input = BatchRenameInput(
            id = 1L,
            currentFileName = "raw_rip_01.flac",
            folderPath = "/music/Album",
            title = "Hello: World? / Live*",
            artistName = "AC/DC",
            albumName = "Back in Black",
            year = 1980,
            trackNumber = 1003
        )

        assertEquals(
            "03 - Hello World Live.flac",
            BatchFileRenamer.formatFileName(input, RenameTemplatePreset.TRACK_TITLE.template)
        )
        assertEquals(
            "1-03 - Hello World Live.flac",
            BatchFileRenamer.formatFileName(input, RenameTemplatePreset.DISC_TRACK_TITLE.template)
        )
        assertEquals(
            "03 - AC DC - Hello World Live.flac",
            BatchFileRenamer.formatFileName(input, RenameTemplatePreset.TRACK_ARTIST_TITLE.template)
        )
    }

    @Test
    fun `cleans up empty optional tokens without leaving dangling dashes`() {
        val input = BatchRenameInput(
            id = 2L,
            currentFileName = "untitled.mp3",
            folderPath = "/music",
            title = "Midnight",
            artistName = "Artist",
            albumName = "Album",
            year = 0,
            trackNumber = 0
        )

        assertEquals(
            "Midnight.mp3",
            BatchFileRenamer.formatFileName(input, "%track% - %title%")
        )
        assertEquals(
            "Artist - Midnight.mp3",
            BatchFileRenamer.formatFileName(input, "%artist% - %year% - %title%")
        )
    }

    @Test
    fun `planRenames flags intra-folder collisions case-insensitively and allows same name in different folders`() {
        val sameFolderA = BatchRenameInput(
            id = 1L,
            currentFileName = "a.flac",
            folderPath = "/music/Folder1",
            title = "Intro",
            artistName = "Band",
            albumName = "LP",
            trackNumber = 1
        )
        val sameFolderB = BatchRenameInput(
            id = 2L,
            currentFileName = "b.flac",
            folderPath = "/music/Folder1",
            title = "intro",
            artistName = "Band",
            albumName = "LP",
            trackNumber = 1
        )
        val otherFolder = BatchRenameInput(
            id = 3L,
            currentFileName = "c.flac",
            folderPath = "/music/Folder2",
            title = "Intro",
            artistName = "Band",
            albumName = "LP 2",
            trackNumber = 1
        )
        val alreadyFormatted = BatchRenameInput(
            id = 4L,
            currentFileName = "02 - Outro.flac",
            folderPath = "/music/Folder2",
            title = "Outro",
            artistName = "Band",
            albumName = "LP 2",
            trackNumber = 2
        )

        val plan = BatchFileRenamer.planRenames(
            listOf(sameFolderA, sameFolderB, otherFolder, alreadyFormatted),
            RenameTemplatePreset.TRACK_TITLE.template
        )

        val byId = plan.items.associateBy { it.input.id }
        assertEquals(RenameItemStatus.CONFLICT, byId[1L]?.status)
        assertEquals(RenameItemStatus.CONFLICT, byId[2L]?.status)
        assertEquals(RenameItemStatus.READY, byId[3L]?.status)
        assertEquals("01 - Intro.flac", byId[3L]?.proposedFileName)
        assertEquals(RenameItemStatus.UNCHANGED, byId[4L]?.status)
        assertEquals(1, plan.readyItems.size)
        assertEquals(2, plan.conflictCount)
        assertEquals(1, plan.unchangedCount)
    }

    @Test
    fun `planRenames flags conflict against an existing unchanged sibling file`() {
        val existingUnchanged = BatchRenameInput(
            id = 10L,
            currentFileName = "01 - Track.mp3",
            folderPath = "/music/Album",
            title = "Track",
            artistName = "Artist",
            albumName = "Album",
            trackNumber = 1
        )
        val wouldCollide = BatchRenameInput(
            id = 11L,
            currentFileName = "duplicate_copy.mp3",
            folderPath = "/music/Album",
            title = "Track",
            artistName = "Artist",
            albumName = "Album",
            trackNumber = 1
        )

        val plan = BatchFileRenamer.planRenames(
            listOf(existingUnchanged, wouldCollide),
            RenameTemplatePreset.TRACK_TITLE.template
        )
        val byId = plan.items.associateBy { it.input.id }
        assertEquals(RenameItemStatus.UNCHANGED, byId[10L]?.status)
        assertEquals(RenameItemStatus.CONFLICT, byId[11L]?.status)
    }
}
