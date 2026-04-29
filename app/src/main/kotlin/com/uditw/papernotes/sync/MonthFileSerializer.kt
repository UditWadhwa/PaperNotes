package com.uditw.papernotes.sync

import com.uditw.papernotes.data.db.NoteEntity
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Parser, renderer, and merger for `notes/YYYY-MM.md`.
 *
 * Invariants enforced on render:
 *   - File starts with one `#` header naming the month and year.
 *   - Each day block starts with `## dd-MM-YYYY`.
 *   - Day blocks listed newest-first.
 *   - Body lines are bullet-prefixed with `- `; empty lines dropped.
 *   - The whole day block is rewritten on each merge — no in-line patching.
 */
object MonthFileSerializer {

    private val MONTH_FILE_FMT = DateTimeFormatter.ofPattern("yyyy-MM")
    private val DAY_HEADER_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    val MONTH_FILE_RX = Regex("""^\d{4}-\d{2}\.md$""")
    private val DAY_HEADER_RX = Regex("""^## (\d{2}-\d{2}-\d{4})\s*$""")

    data class ParsedDay(val date: LocalDate, val bodyLines: List<String>)

    fun parse(text: String): List<ParsedDay> {
        val out = mutableListOf<ParsedDay>()
        var currentDate: LocalDate? = null
        val currentLines = mutableListOf<String>()

        fun flush() {
            val d = currentDate
            if (d != null) out += ParsedDay(d, currentLines.toList())
            currentLines.clear()
        }

        for (rawLine in text.split('\n')) {
            val line = rawLine.trimEnd()
            if (line.isEmpty()) continue
            if (line.startsWith("# ")) continue   // file-level header
            val dayMatch = DAY_HEADER_RX.matchEntire(line)
            if (dayMatch != null) {
                flush()
                currentDate = runCatching { LocalDate.parse(dayMatch.groupValues[1], DAY_HEADER_FMT) }.getOrNull()
                continue
            }
            // body line — strip leading `- ` if present
            val body = line.removePrefix("- ").removePrefix("-")
            if (body.isNotBlank()) currentLines += body.trim()
        }
        flush()
        return out
    }

    fun render(ym: YearMonth, days: List<ParsedDay>): String {
        val monthName = ym.month.name.lowercase().replaceFirstChar { it.uppercase() }
        val sorted = days.sortedByDescending { it.date }
        val sb = StringBuilder()
        sb.append("# ").append(monthName).append(' ').append(ym.year).append("\n\n")
        for ((i, d) in sorted.withIndex()) {
            sb.append("## ").append(d.date.format(DAY_HEADER_FMT)).append('\n')
            for (line in d.bodyLines) {
                if (line.isBlank()) continue
                sb.append("- ").append(line.trim()).append('\n')
            }
            if (i != sorted.lastIndex) sb.append('\n')
        }
        return sb.toString()
    }

    /**
     * Merge existing parsed days with updates. For each date present in `updates`,
     * the entire day block is replaced by `updates`'s body (which itself was produced
     * by the repository's append-or-create logic against the local DB). For dates
     * only in `existing`, they pass through unchanged. Result is sorted newest-first.
     */
    fun merge(existing: List<ParsedDay>, updates: List<NoteEntity>): List<ParsedDay> {
        val byDate = existing.associateBy { it.date }.toMutableMap()
        for (u in updates) {
            val lines = u.body.split('\n').filter { it.isNotBlank() }.map { it.trim() }
            byDate[u.noteDate] = ParsedDay(u.noteDate, dedup(lines))
        }
        return byDate.values.sortedByDescending { it.date }
    }

    private fun dedup(lines: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        for (l in lines) seen += l
        return seen.toList()
    }

    fun monthFileName(ym: YearMonth): String = "${ym.format(MONTH_FILE_FMT)}.md"

    /** Build a `ParsedDay` snapshot from a `NoteEntity` for round-trip use. */
    fun fromEntity(n: NoteEntity): ParsedDay = ParsedDay(
        n.noteDate,
        n.body.split('\n').filter { it.isNotBlank() }.map { it.trim() }
    )

    /** Convert a `ParsedDay` back into a NoteEntity — used by the first-run ingest. */
    fun toEntity(p: ParsedDay, now: Instant): NoteEntity = NoteEntity(
        noteDate = p.date,
        body = p.bodyLines.joinToString("\n"),
        sourceImagePath = null,
        createdAt = now,
        updatedAt = now,
        syncedAt = now
    )
}
