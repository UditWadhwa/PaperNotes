package com.uditw.papernotes.data.repo

import com.uditw.papernotes.data.db.NoteDao
import com.uditw.papernotes.data.db.NoteEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

class NoteRepository(private val dao: NoteDao) {

    fun observeMonth(ym: YearMonth): Flow<List<NoteEntity>> =
        dao.observeMonth(ym.atDay(1), ym.atEndOfMonth())

    fun observeAvailableMonths(): Flow<List<YearMonth>> =
        kotlinx.coroutines.flow.flow {
            dao.observeAvailableYearMonths().collect { list ->
                emit(list.map { YearMonth.parse(it) })
            }
        }

    fun observeMonthCounts(): Flow<List<Pair<YearMonth, Int>>> =
        kotlinx.coroutines.flow.flow {
            dao.observeMonthCounts().collect { rows ->
                emit(rows.map { YearMonth.parse(it.yearMonth) to it.cnt })
            }
        }

    suspend fun getByDate(date: LocalDate): NoteEntity? = dao.getByDate(date)

    /**
     * Append-or-create. Implements F5: saving for an existing date appends new lines,
     * deduplicating identical lines (case-sensitive, exact match), and never overwrites
     * the existing body in full.
     */
    suspend fun appendOrCreate(date: LocalDate, newLines: List<String>, sourceImagePath: String?) {
        val now = Instant.now()
        val existing = dao.getByDate(date)
        val mergedBody = if (existing == null) {
            newLines.joinToString("\n")
        } else {
            val existingLines = existing.body.split('\n')
            val combined = existingLines + newLines.filter { it !in existingLines }
            combined.joinToString("\n")
        }
        val merged = NoteEntity(
            noteDate = date,
            body = mergedBody,
            sourceImagePath = sourceImagePath ?: existing?.sourceImagePath,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            syncedAt = null
        )
        dao.upsert(merged)
    }

    /**
     * Edit replaces the full body. Used by the Day screen.
     */
    suspend fun replaceBody(date: LocalDate, newBody: String) {
        val now = Instant.now()
        val existing = dao.getByDate(date) ?: NoteEntity(
            noteDate = date,
            body = newBody,
            sourceImagePath = null,
            createdAt = now,
            updatedAt = now,
            syncedAt = null
        )
        dao.upsert(existing.copy(body = newBody, updatedAt = now, syncedAt = null))
    }

    suspend fun bulkUpsertIfMissing(notes: List<NoteEntity>) {
        notes.forEach { dao.insertIfMissing(it) }
    }

    suspend fun getDirty(): List<NoteEntity> = dao.getDirty()

    suspend fun markSynced(dates: List<LocalDate>, at: Instant) = dao.markSynced(dates, at)
}
