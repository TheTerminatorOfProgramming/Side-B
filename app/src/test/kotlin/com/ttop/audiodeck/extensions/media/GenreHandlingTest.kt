package com.ttop.audiodeck.extensions.media

import com.ttop.audiodeck.data.local.library.LibraryIdGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenreHandlingTest {

    @Test
    fun `splitGenreNames handles common multi-genre delimiters`() {
        assertEquals(listOf("Rock", "Alternative", "Indie"), "Rock; Alternative; Indie".splitGenreNames())
        assertEquals(listOf("Jazz", "Blues", "Soul"), "Jazz, Blues, Soul".splitGenreNames())
        assertEquals(listOf("Electronic", "Ambient"), "Electronic | Ambient".splitGenreNames())
        assertEquals(listOf("House", "Techno"), "House\\Techno".splitGenreNames())
        assertEquals(listOf("Rock", "Metal"), "Rock/Metal".splitGenreNames())
        assertEquals(listOf("Folk", "Acoustic"), "Folk\u0000Acoustic".splitGenreNames())
    }

    @Test
    fun `splitGenreNames preserves standard compound genres containing slash`() {
        assertEquals(listOf("R&B/Soul", "Hip-Hop/Rap"), "R&B/Soul; Hip-Hop/Rap".splitGenreNames())
        assertEquals(listOf("Pop/Funk"), "Pop/Funk".splitGenreNames())
        assertEquals(listOf("Rock", "R&B/Soul"), "Rock / R&B/Soul".splitGenreNames())
        assertEquals(listOf("Film/TV", "Classical"), "Film/TV, Classical".splitGenreNames())
    }

    @Test
    fun `splitGenreNames decodes ID3v1 and ID3v2_3 TCON formats`() {
        assertEquals(listOf("Rock"), "17".splitGenreNames())
        assertEquals(listOf("Rock"), "(17)".splitGenreNames())
        assertEquals(listOf("Rock"), "(17)Rock".splitGenreNames())
        assertEquals(listOf("Rock"), "(17) Rock".splitGenreNames())
        assertEquals(listOf("Eurodisco"), "(4)Eurodisco".splitGenreNames())
        assertEquals(listOf("Rock", "Classical"), "(17)(32)".splitGenreNames())
        assertEquals(listOf("Remix"), "(RX)".splitGenreNames())
        assertEquals(listOf("Cover"), "(CR)".splitGenreNames())
        assertEquals(listOf("Rock", "Remix"), "(17)(RX)".splitGenreNames())
        assertEquals(listOf("Rock", "Techno"), "17; 18".splitGenreNames())
        assertEquals(listOf("Rock", "Alternative"), "(17)/(20)".splitGenreNames())
        assertTrue("(255)".splitGenreNames().isEmpty())
        assertTrue("255".splitGenreNames().isEmpty())
        assertEquals(listOf("(Custom)"), "((Custom)".splitGenreNames())
    }

    @Test
    fun `splitGenreNames collapses whitespace filters unknown and deduplicates case-insensitively`() {
        assertEquals(listOf("Hip Hop", "Rap"), "  Hip   Hop ; hip hop ; Rap ".splitGenreNames())
        assertTrue("<unknown>".splitGenreNames().isEmpty())
        assertTrue("   ".splitGenreNames().isEmpty())
        assertTrue((null as String?).splitGenreNames().isEmpty())
    }

    @Test
    fun `normalizeGenreValues merges multiple tag frames and deduplicates`() {
        val values = listOf("(17)Rock", "Alternative; Indie", "rock", "R&B/Soul")
        assertEquals(listOf("Rock", "Alternative", "Indie", "R&B/Soul"), normalizeGenreValues(values))
    }

    @Test
    fun `chooseCanonicalGenreName prefers most frequent then mixed case on ties`() {
        assertEquals(
            "Rock",
            chooseCanonicalGenreName(mapOf("rock" to 2, "Rock" to 5, "ROCK" to 1))
        )
        assertEquals(
            "Rock",
            chooseCanonicalGenreName(mapOf("rock" to 3, "ROCK" to 3, "Rock" to 3))
        )
        assertEquals(
            "EDM",
            chooseCanonicalGenreName(mapOf("edm" to 2, "EDM" to 2))
        )
    }

    @Test
    fun `appendGenreTag formats consistently with semicolon space and prevents duplicates`() {
        assertEquals("Rock", appendGenreTag("", "Rock"))
        assertEquals("Rock; Indie", appendGenreTag("Rock", "Indie"))
        assertEquals("Rock; Indie", appendGenreTag("Rock;Indie", "indie"))
        assertEquals("Rock; Alternative; Jazz", appendGenreTag("Rock;Alternative", "Jazz"))
    }

    @Test
    fun `titleCaseGenre handles hyphens acronyms and connectors`() {
        assertEquals("Post-Punk", "post-punk".titleCaseGenre())
        assertEquals("Hip Hop", "hip hop".titleCaseGenre())
        assertEquals("Hip-Hop", "hip-hop".titleCaseGenre())
        assertEquals("Drum and Bass", "drum and bass".titleCaseGenre())
        assertEquals("R&B", "r&b".titleCaseGenre())
        assertEquals("EDM", "edm".titleCaseGenre())
        assertEquals("Lo-Fi", "lo-fi".titleCaseGenre())
        assertEquals("J-Pop", "j-pop".titleCaseGenre())
        assertEquals("R&B/Soul", "r&b/soul".titleCaseGenre())
    }

    @Test
    fun `genreId collapses whitespace and matches case-insensitively`() {
        val id1 = LibraryIdGenerator.genreId("Hip Hop")
        val id2 = LibraryIdGenerator.genreId("  hip   hop ")
        assertTrue(id1 > 0L)
        assertEquals(id1, id2)
        assertEquals(-1L, LibraryIdGenerator.genreId("   "))
        assertEquals(-1L, LibraryIdGenerator.genreId(null))
    }
}
