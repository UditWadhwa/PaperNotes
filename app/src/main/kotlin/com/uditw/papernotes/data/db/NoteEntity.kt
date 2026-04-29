package com.uditw.papernotes.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "note")
data class NoteEntity(
    @PrimaryKey val noteDate: LocalDate,
    val body: String,
    val sourceImagePath: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val syncedAt: Instant?
)
