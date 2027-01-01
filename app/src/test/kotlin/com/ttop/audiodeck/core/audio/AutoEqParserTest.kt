package com.ttop.audiodeck.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AutoEqParserTest {

    @Test
    fun `parseContent preserves first band regardless of GraphicEQ prefix casing`() {
        val lowercase = "graphiceq: 20 -1.5; 100 2.0; 1000 -0.5"
        val profile = AutoEqParser.parseContent("Test Headphone", lowercase)

        assertNotNull(profile)
        assertEquals(3, profile!!.points.size)
        assertEquals(20f, profile.points[0].frequency, 0.001f)
        assertEquals(-1.5f, profile.points[0].gain, 0.001f)
        assertEquals(100f, profile.points[1].frequency, 0.001f)
        assertEquals(1000f, profile.points[2].frequency, 0.001f)
    }

    @Test
    fun `parseContent parses standard GraphicEQ prefix`() {
        val standard = "GraphicEQ: 32 3.5; 64 1.2"
        val profile = AutoEqParser.parseContent("Standard", standard)

        assertNotNull(profile)
        assertEquals(2, profile!!.points.size)
        assertEquals(32f, profile.points[0].frequency, 0.001f)
        assertEquals(3.5f, profile.points[0].gain, 0.001f)
    }

    @Test
    fun `parseContent returns null for empty GraphicEQ payload`() {
        assertNull(AutoEqParser.parseContent("Empty", "GraphicEQ:   "))
        assertNull(AutoEqParser.parseContent("EmptyNoSpace", "GraphicEQ:"))
    }

    @Test
    fun `parseContent rejects NaN Infinity and non-positive frequencies`() {
        val text = "GraphicEQ: 0 1.0; -50 2.0; NaN 1.0; 100 NaN; Infinity 1.0; 200 -Infinity; 250 1.5"
        val profile = AutoEqParser.parseContent("Sanitized", text)

        assertNotNull(profile)
        assertEquals(1, profile!!.points.size)
        assertEquals(250f, profile.points[0].frequency, 0.001f)
        assertEquals(1.5f, profile.points[0].gain, 0.001f)
    }

    @Test
    fun `parseContent returns null when all points are invalid`() {
        val text = "GraphicEQ: 0 1.0; -20 2.0; NaN Infinity"
        assertNull(AutoEqParser.parseContent("Invalid", text))
    }
}
