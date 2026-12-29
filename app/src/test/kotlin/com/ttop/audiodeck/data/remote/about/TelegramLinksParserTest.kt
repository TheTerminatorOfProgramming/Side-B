package com.ttop.audiodeck.data.remote.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramLinksParserTest {

    @Test
    fun parsesValidLinksAndIgnoresUnknownFields() {
        val raw = """
            {
              "schemaVersion": 1,
              "futureField": "ignored",
              "links": [
                {
                  "label": "Side-B Channel",
                  "url": "https://t.me/SideBUpdates",
                  "subtitle": "Release announcements",
                  "active": true,
                  "extra": 42
                },
                {
                  "label": "Community Chat",
                  "url": "https://telegram.me/+AbCdEfGhIjK",
                  "subtitle": "  "
                }
              ]
            }
        """.trimIndent()

        val links = TelegramLinksParser.parsePayload(raw)
        assertEquals(2, links.size)
        assertEquals("Side-B Channel", links[0].label)
        assertEquals("https://t.me/SideBUpdates", links[0].url)
        assertEquals("Release announcements", links[0].subtitle)
        assertEquals("Community Chat", links[1].label)
        assertEquals("https://telegram.me/+AbCdEfGhIjK", links[1].url)
        assertNull(links[1].subtitle)
    }

    @Test
    fun filtersOutInactiveBlankInvalidAndDuplicateLinks() {
        val raw = """
            {
              "schemaVersion": 1,
              "links": [
                { "label": "Valid Channel", "url": "https://t.me/sideb" },
                { "label": "Duplicate Trailing Slash", "url": "https://T.ME/sideb/" },
                { "label": "Inactive", "url": "https://t.me/inactive_group", "active": false },
                { "label": "   ", "url": "https://t.me/missing_label" },
                { "label": "Not HTTPS", "url": "http://t.me/insecure" },
                { "label": "Wrong Domain", "url": "https://example.com/t.me/phishing" },
                { "label": "No Path", "url": "https://t.me/" },
                { "label": "Telegram Dog", "url": "https://telegram.dog/sideb_beta" }
              ]
            }
        """.trimIndent()

        val links = TelegramLinksParser.parsePayload(raw)
        assertEquals(2, links.size)
        assertEquals("Valid Channel", links[0].label)
        assertEquals("Telegram Dog", links[1].label)
    }

    @Test
    fun rejectsMalformedOrEmptyPayloadsGracefully() {
        assertTrue(TelegramLinksParser.parsePayload(null).isEmpty())
        assertTrue(TelegramLinksParser.parsePayload("").isEmpty())
        assertTrue(TelegramLinksParser.parsePayload("{not json").isEmpty())
        assertTrue(TelegramLinksParser.parsePayload("""{"schemaVersion": 1, "links": []}""").isEmpty())
    }

    @Test
    fun roundTripsCachedPayload() {
        val original = listOf(
            TelegramLink(
                label = "Updates",
                url = "https://t.me/SideBNews",
                subtitle = "Latest builds"
            )
        )
        val encoded = TelegramLinksParser.encodePayload(original)
        val decoded = TelegramLinksParser.parsePayload(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun validatesTelegramUrlsStrictly() {
        assertTrue(TelegramLinksParser.isValidTelegramUrl("https://t.me/sideb"))
        assertTrue(TelegramLinksParser.isValidTelegramUrl("https://www.t.me/+InviteHash123"))
        assertTrue(TelegramLinksParser.isValidTelegramUrl("https://telegram.me/sideb_chat"))
        assertTrue(TelegramLinksParser.isValidTelegramUrl("https://telegram.dog/sideb"))

        assertFalse(TelegramLinksParser.isValidTelegramUrl("http://t.me/sideb"))
        assertFalse(TelegramLinksParser.isValidTelegramUrl("https://t.me"))
        assertFalse(TelegramLinksParser.isValidTelegramUrl("https://t.me/"))
        assertFalse(TelegramLinksParser.isValidTelegramUrl("https://evil-t.me/sideb"))
        assertFalse(TelegramLinksParser.isValidTelegramUrl("tg://resolve?domain=sideb"))
        assertFalse(TelegramLinksParser.isValidTelegramUrl(""))
        assertFalse(TelegramLinksParser.isValidTelegramUrl(null))
    }
}
