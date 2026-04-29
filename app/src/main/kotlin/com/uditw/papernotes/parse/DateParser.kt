package com.uditw.papernotes.parse

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/**
 * Parses the first non-empty line of an OCR string as a date in `dd-MM-yyyy` format.
 * On success, returns the date plus the remaining non-empty lines (in original order)
 * as the body. On failure, returns Result with no date and the full set of non-empty
 * lines as the proposed body — caller is expected to surface a date-picker.
 */
object DateParser {

    private val FMT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT)

    data class Parsed(val date: LocalDate?, val bodyLines: List<String>)

    fun parse(ocrText: String): Parsed {
        val nonEmpty = ocrText
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (nonEmpty.isEmpty()) return Parsed(null, emptyList())

        val first = nonEmpty.first()
        val date = tryParse(first)
        return if (date != null) {
            Parsed(date, nonEmpty.drop(1))
        } else {
            Parsed(null, nonEmpty)
        }
    }

    private fun tryParse(line: String): LocalDate? = runCatching {
        LocalDate.parse(line, FMT)
    }.getOrNull()
}
