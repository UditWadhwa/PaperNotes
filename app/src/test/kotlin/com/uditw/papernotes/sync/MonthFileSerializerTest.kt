package com.uditw.papernotes.sync

import com.uditw.papernotes.data.db.NoteEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

class MonthFileSerializerTest {

    private val ym = YearMonth.of(2026, 4)
    private val now = Instant.parse("2026-04-29T00:00:00Z")

    @Test fun `parse-render round trip is identity for a clean file`() {
        val source = """
            # April 2026

            ## 28-04-2026
            - Picked up groceries
            - Called mom

            ## 27-04-2026
            - Standup notes
            - Started reading DDIA
        """.trimIndent() + "\n"

        val parsed = MonthFileSerializer.parse(source)
        val rendered = MonthFileSerializer.render(ym, parsed)
        assertEquals(source, rendered)
    }

    @Test fun `render orders day blocks newest-first regardless of input order`() {
        val days = listOf(
            MonthFileSerializer.ParsedDay(LocalDate.of(2026, 4, 1), listOf("a")),
            MonthFileSerializer.ParsedDay(LocalDate.of(2026, 4, 28), listOf("b")),
            MonthFileSerializer.ParsedDay(LocalDate.of(2026, 4, 14), listOf("c"))
        )
        val rendered = MonthFileSerializer.render(ym, days)
        val firstHeader = rendered.lineSequence().first { it.startsWith("## ") }
        assertEquals("## 28-04-2026", firstHeader)
    }

    @Test fun `merge replaces existing day block from update entity`() {
        val existing = listOf(
            MonthFileSerializer.ParsedDay(LocalDate.of(2026, 4, 28), listOf("old line"))
        )
        val updates = listOf(
            NoteEntity(
                noteDate = LocalDate.of(2026, 4, 28),
                body = "old line\nnew line",
                sourceImagePath = null,
                createdAt = now, updatedAt = now, syncedAt = null
            )
        )
        val merged = MonthFileSerializer.merge(existing, updates)
        assertEquals(1, merged.size)
        assertEquals(listOf("old line", "new line"), merged[0].bodyLines)
    }

    @Test fun `merge keeps untouched existing days`() {
        val existing = listOf(
            MonthFileSerializer.ParsedDay(LocalDate.of(2026, 4, 1), listOf("untouched"))
        )
        val updates = listOf(
            NoteEntity(
                noteDate = LocalDate.of(2026, 4, 28),
                body = "fresh",
                sourceImagePath = null,
                createdAt = now, updatedAt = now, syncedAt = null
            )
        )
        val merged = MonthFileSerializer.merge(existing, updates)
        assertEquals(2, merged.size)
        // newest first
        assertEquals(LocalDate.of(2026, 4, 28), merged[0].date)
        assertEquals(LocalDate.of(2026, 4, 1), merged[1].date)
    }

    @Test fun `merge dedups identical body lines from update`() {
        val existing = emptyList<MonthFileSerializer.ParsedDay>()
        val updates = listOf(
            NoteEntity(
                noteDate = LocalDate.of(2026, 4, 28),
                body = "same\nsame\ndifferent\nsame",
                sourceImagePath = null,
                createdAt = now, updatedAt = now, syncedAt = null
            )
        )
        val merged = MonthFileSerializer.merge(existing, updates)
        assertEquals(listOf("same", "different"), merged[0].bodyLines)
    }

    @Test fun `parse drops empty lines and unrelated headers`() {
        val source = """
            # April 2026

            ## 28-04-2026

            - one

            -
            - two
        """.trimIndent() + "\n"

        val parsed = MonthFileSerializer.parse(source)
        assertEquals(1, parsed.size)
        assertEquals(listOf("one", "two"), parsed[0].bodyLines)
    }

    @Test fun `month file name is YYYY-MM dot md`() {
        assertEquals("2026-04.md", MonthFileSerializer.monthFileName(ym))
    }

    @Test fun `month file regex matches expected and rejects others`() {
        assertTrue(MonthFileSerializer.MONTH_FILE_RX.matches("2026-04.md"))
        assertTrue(!MonthFileSerializer.MONTH_FILE_RX.matches("README.md"))
        assertTrue(!MonthFileSerializer.MONTH_FILE_RX.matches("2026-4.md"))
    }
}
