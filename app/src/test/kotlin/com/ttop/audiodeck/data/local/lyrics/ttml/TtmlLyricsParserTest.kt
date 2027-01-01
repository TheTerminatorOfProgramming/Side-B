package com.ttop.audiodeck.data.local.lyrics.ttml

import org.junit.Assert.assertEquals
import org.junit.Test
import org.xmlpull.v1.XmlPullParser
import java.lang.reflect.Proxy

class TtmlLyricsParserTest {

    private val parser = TtmlLyricsParser()

    @Test
    fun `parseTimeExpression pads 1 and 2 digit fractional seconds in complex clock times`() {
        assertEquals(62_500L, parser.parseTimeExpression("01:02.5"))
        assertEquals(62_500L, parser.parseTimeExpression("01:02.50"))
        assertEquals(62_500L, parser.parseTimeExpression("01:02.500"))
        assertEquals(62_050L, parser.parseTimeExpression("01:02.05"))
        assertEquals(3_662_500L, parser.parseTimeExpression("01:01:02.5"))
        assertEquals(3_662_125L, parser.parseTimeExpression("01:01:02.125"))
    }

    @Test
    fun `parseAsPlain preserves inter-word spaces across span tags`() {
        val events = listOf(
            XmlEvent(XmlPullParser.START_TAG, name = "body"),
            XmlEvent(XmlPullParser.START_TAG, name = "div"),
            XmlEvent(XmlPullParser.START_TAG, name = "p"),
            XmlEvent(XmlPullParser.START_TAG, name = "span"),
            XmlEvent(XmlPullParser.TEXT, text = "Hello "),
            XmlEvent(XmlPullParser.END_TAG, name = "span"),
            XmlEvent(XmlPullParser.START_TAG, name = "span"),
            XmlEvent(XmlPullParser.TEXT, text = "world"),
            XmlEvent(XmlPullParser.END_TAG, name = "span"),
            XmlEvent(XmlPullParser.END_TAG, name = "p"),
            XmlEvent(XmlPullParser.START_TAG, name = "p"),
            XmlEvent(XmlPullParser.START_TAG, name = "span"),
            XmlEvent(XmlPullParser.TEXT, text = "Second"),
            XmlEvent(XmlPullParser.END_TAG, name = "span"),
            XmlEvent(XmlPullParser.TEXT, text = " "),
            XmlEvent(XmlPullParser.START_TAG, name = "span"),
            XmlEvent(XmlPullParser.TEXT, text = "line"),
            XmlEvent(XmlPullParser.END_TAG, name = "span"),
            XmlEvent(XmlPullParser.END_TAG, name = "p"),
            XmlEvent(XmlPullParser.END_TAG, name = "div"),
            XmlEvent(XmlPullParser.END_TAG, name = "body"),
            XmlEvent(XmlPullParser.END_DOCUMENT)
        )

        val fakePullParser = fakeXmlPullParser(events)
        val plain = parser.parseAsPlain(fakePullParser)
        assertEquals("Hello world\nSecond line", plain?.replace("\r\n", "\n"))
    }

    private data class XmlEvent(
        val type: Int,
        val name: String? = null,
        val text: String? = null
    )

    private fun fakeXmlPullParser(events: List<XmlEvent>): XmlPullParser {
        var idx = 0
        return Proxy.newProxyInstance(
            XmlPullParser::class.java.classLoader,
            arrayOf(XmlPullParser::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getEventType" -> events[idx].type
                "getName" -> events[idx].name
                "getText" -> events[idx].text
                "next" -> {
                    if (idx < events.lastIndex) idx++
                    events[idx].type
                }
                else -> null
            }
        } as XmlPullParser
    }
}
