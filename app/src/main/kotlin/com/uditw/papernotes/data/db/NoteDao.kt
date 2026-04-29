package com.uditw.papernotes.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

@Dao
interface NoteDao {

    @Query("""
        SELECT * FROM note
        WHERE noteDate >= :start AND noteDate <= :end
        ORDER BY noteDate DESC
    """)
    fun observeMonth(start: LocalDate, end: LocalDate): Flow<List<NoteEntity>>

    @Query("""
        SELECT DISTINCT substr(noteDate, 1, 7) AS yearMonth
        FROM note
        ORDER BY yearMonth DESC
    """)
    fun observeAvailableYearMonths(): Flow<List<String>>

    @Query("""
        SELECT substr(noteDate, 1, 7) AS yearMonth, COUNT(*) AS cnt
        FROM note
        GROUP BY yearMonth
        ORDER BY yearMonth DESC
    """)
    fun observeMonthCounts(): Flow<List<MonthCount>>

    @Query("SELECT * FROM note WHERE noteDate = :date LIMIT 1")
    suspend fun getByDate(date: LocalDate): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(note: NoteEntity): Long

    @Query("UPDATE note SET syncedAt = :at WHERE noteDate IN (:dates)")
    suspend fun markSynced(dates: List<LocalDate>, at: Instant)

    @Query("SELECT * FROM note WHERE syncedAt IS NULL OR updatedAt > syncedAt")
    suspend fun getDirty(): List<NoteEntity>
}

data class MonthCount(val yearMonth: String, val cnt: Int)
