package com.ttop.audiodeck.data.remote.musicbrainz

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicBrainzServiceTest {

    @Test
    fun `escapeLucenePhrase escapes quotes and backslashes`() {
        assertEquals("""\"Heroes\"""", MusicBrainzService.escapeLucenePhrase("\"Heroes\""))
        assertEquals("""AC\\DC""", MusicBrainzService.escapeLucenePhrase("""AC\DC"""))
        assertEquals("""Say \"Hi\" \\ Bye""", MusicBrainzService.escapeLucenePhrase("""Say "Hi" \ Bye"""))
    }

    @Test
    fun `buildRecordingQuery produces valid Lucene phrase query with escaped terms`() {
        val query = MusicBrainzService.buildRecordingQuery("\"Heroes\"", "David Bowie")
        assertEquals("""recording:"\"Heroes\"" AND artist:"David Bowie"""", query)
    }

    @Test
    fun `recording details inc parameter uses spaces rather than literal plus signs`() {
        val inc = MusicBrainzService.RECORDING_DETAILS_INC
        assertEquals(false, inc.contains('+'))
        assertEquals(
            listOf(
                "artist-credits",
                "releases",
                "genres",
                "work-rels",
                "artist-rels",
                "work-level-rels",
                "media"
            ),
            inc.split(' ')
        )
    }
}
