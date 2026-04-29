package com.uditw.papernotes.parse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DateParserTest {

    @Test fun `happy path parses dd-MM-yyyy and returns remaining lines as body`() {
        val parsed = DateParser.parse("28-04-2026\nPicked up groceries\nCalled mom")
        assertEquals(LocalDate.of(2026, 4, 28), parsed.date)
        assertEquals(listOf("Picked up groceries", "Called mom"), parsed.bodyLines)
    }

    @Test fun `unparseable first line returns null date and all lines as body`() {
        val parsed = DateParser.parse("April 28th 2026\nLine A\nLine B")
        assertNull(parsed.date)
        assertEquals(listOf("April 28th 2026", "Line A", "Line B"), parsed.bodyLines)
    }

    @Test fun `leap year parses correctly`() {
        val parsed = DateParser.parse("29-02-2024\nleap day note")
        assertEquals(LocalDate.of(2024, 2, 29), parsed.date)
    }

    @Test fun `non-leap year rejects 29 Feb`() {
        val parsed = DateParser.parse("29-02-2025\nshould fail date")
        assertNull(parsed.date)
        assertEquals(2, parsed.bodyLines.size)
    }

    @Test fun `leading and trailing whitespace on date line is stripped`() {
        val parsed = DateParser.parse("   01-01-2026   \nfirst note of year")
        assertEquals(LocalDate.of(2026, 1, 1), parsed.date)
        assertEquals(listOf("first note of year"), parsed.bodyLines)
    }

    @Test fun `empty lines before date are ignored`() {
        val parsed = DateParser.parse("\n\n   \n28-04-2026\nbody")
        assertEquals(LocalDate.of(2026, 4, 28), parsed.date)
        assertEquals(listOf("body"), parsed.bodyLines)
    }

    @Test fun `only first valid date counts and other date-shaped lines stay in body`() {
        val parsed = DateParser.parse("01-01-2026\n02-01-2026\nbody line")
        assertEquals(LocalDate.of(2026, 1, 1), parsed.date)
        assertEquals(listOf("02-01-2026", "body line"), parsed.bodyLines)
    }

    @Test fun `month boundary day 31 of 30-day month rejected`() {
        val parsed = DateParser.parse("31-04-2026\nlater notes")
        assertNull(parsed.date)
    }

    @Test fun `empty input returns empty result`() {
        val parsed = DateParser.parse("")
        assertNull(parsed.date)
        assertEquals(emptyList<String>(), parsed.bodyLines)
    }

    @Test fun `single date line with no body returns empty body`() {
        val parsed = DateParser.parse("28-04-2026")
        assertEquals(LocalDate.of(2026, 4, 28), parsed.date)
        assertEquals(emptyList<String>(), parsed.bodyLines)
    }
}
