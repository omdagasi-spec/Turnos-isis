package com.personal.taskai.core.database

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.personal.taskai.features.tasks.domain.EisenhowerQuad
import com.personal.taskai.features.tasks.domain.Priority
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class Converters {
    private val gson = Gson()

    @TypeConverter fun fromInstant(value: Long?): Instant? = value?.let { Instant.ofEpochMilli(it) }
    @TypeConverter fun toInstant(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter fun fromLocalDate(value: Long?): LocalDate? =
        value?.let { LocalDate.ofEpochDay(it) }
    @TypeConverter fun toLocalDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter fun fromLocalTime(value: Int?): LocalTime? =
        value?.let { LocalTime.ofSecondOfDay(it.toLong()) }
    @TypeConverter fun toLocalTime(time: LocalTime?): Int? = time?.toSecondOfDay()

    @TypeConverter fun fromPriority(value: String?): Priority? =
        value?.let { Priority.valueOf(it) }
    @TypeConverter fun toPriority(priority: Priority?): String? = priority?.name

    @TypeConverter fun fromEisenhower(value: String?): EisenhowerQuad? =
        value?.let { EisenhowerQuad.valueOf(it) }
    @TypeConverter fun toEisenhower(quad: EisenhowerQuad?): String? = quad?.name

    @TypeConverter fun fromStringList(value: String?): List<String> {
        if (value == null) return emptyList()
        val type = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(value, type)
    }
    @TypeConverter fun toStringList(list: List<String>?): String =
        gson.toJson(list ?: emptyList<String>())

    @TypeConverter fun fromDayOfWeekList(value: String?): List<DayOfWeek> {
        if (value == null) return emptyList()
        val type = object : TypeToken<List<String>>() {}.type
        val names: List<String> = gson.fromJson(value, type)
        return names.map { DayOfWeek.valueOf(it) }
    }
    @TypeConverter fun toDayOfWeekList(list: List<DayOfWeek>?): String =
        gson.toJson((list ?: emptyList()).map { it.name })
}
