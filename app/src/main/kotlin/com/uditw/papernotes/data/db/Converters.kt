package com.uditw.papernotes.data.db

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate

class Converters {
    @TypeConverter fun localDateToString(d: LocalDate?): String? = d?.toString()
    @TypeConverter fun stringToLocalDate(s: String?): LocalDate? = s?.let(LocalDate::parse)

    @TypeConverter fun instantToEpoch(i: Instant?): Long? = i?.toEpochMilli()
    @TypeConverter fun epochToInstant(e: Long?): Instant? = e?.let(Instant::ofEpochMilli)
}
