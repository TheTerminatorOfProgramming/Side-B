package com.ttop.audiodeck.data.remote.trivia

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongTriviaRepositoryTest {

    @Test
    fun cleanQueryTitle_stripsRemasterAndFeaturingTags() {
        assertEquals(
            "Bohemian Rhapsody",
            SongTriviaRepository.cleanQueryTitle("Bohemian Rhapsody (Remastered 2011)")
        )
        assertEquals(
            "Get Lucky",
            SongTriviaRepository.cleanQueryTitle("Get Lucky (feat. Pharrell Williams) [Radio Edit]")
        )
    }

    @Test
    fun cleanLastFmWiki_stripsHtmlAndReadMoreFooter() {
        val raw = "Written by Freddie Mercury. <a href=\"https://last.fm\">Read more on Last.fm</a>."
        assertEquals("Written by Freddie Mercury.", SongTriviaRepository.cleanLastFmWiki(raw))
    }

    @Test
    fun splitIntoTriviaSentences_extractsCleanFacts() {
        val text = "Bohemian Rhapsody is a song by the British rock band Queen. " +
            "It was written by Freddie Mercury for the band's 1975 album A Night at the Opera. " +
            "Short."
        val sentences = SongTriviaRepository.splitIntoTriviaSentences(text)
        assertEquals(2, sentences.size)
        assertTrue(sentences[0].contains("Queen"))
        assertTrue(sentences[1].contains("1975"))
    }

    @Test
    fun pickBestWikipediaPageId_prefersMatchingSongArticle() {
        val results = Json.parseToJsonElement(
            """
            [
              {"pageid": 100, "title": "Yellow (disambiguation)", "snippet": "Yellow may refer to:"},
              {"pageid": 200, "title": "Yellow (Coldplay song)", "snippet": "Yellow is a song by the British rock band Coldplay."},
              {"pageid": 300, "title": "Yellow", "snippet": "Yellow is the color between green and orange."}
            ]
            """.trimIndent()
        ).jsonArray

        assertEquals(
            "200",
            SongTriviaRepository.pickBestWikipediaPageId(results, "Yellow", "Coldplay")
        )
    }

    @Test
    fun pickBestWikipediaPageId_returnsNullWhenUnrelated() {
        val results = Json.parseToJsonElement(
            """
            [
              {"pageid": 300, "title": "Completely Unrelated Topic", "snippet": "A geography article about rivers."}
            ]
            """.trimIndent()
        ).jsonArray

        assertNull(SongTriviaRepository.pickBestWikipediaPageId(results, "Yellow", "Coldplay"))
    }
}
