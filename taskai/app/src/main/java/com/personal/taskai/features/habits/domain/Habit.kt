package com.personal.taskai.features.habits.domain

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.personal.taskai.core.database.Converters
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "habits")
@TypeConverters(Converters::class)
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String,
    val color: String,
    val targetDays: List<DayOfWeek> = DayOfWeek.entries,
    val reminderTime: LocalTime? = null,
    val createdAt: Instant = Instant.now()
)

@Entity(tableName = "habit_completions")
@TypeConverters(Converters::class)
data class HabitCompletion(
    @PrimaryKey val id: String,
    val habitId: String,
    val date: LocalDate,
    val completedAt: Instant = Instant.now()
)

data class HabitWithStats(
    val habit: Habit,
    val currentStreak: Int,
    val longestStreak: Int,
    val last7Days: List<Boolean>,
    val completionRate30Days: Float,
    val isCompletedToday: Boolean
)

val defaultHabits = listOf(
    Habit(
        id = "default_exercise",
        name = "Ejercicio 30 min",
        emoji = "🏃",
        color = "#60A5FA",
        targetDays = DayOfWeek.entries
    ),
    Habit(
        id = "default_reading",
        name = "Leer 20 páginas",
        emoji = "📚",
        color = "#818CF8",
        targetDays = DayOfWeek.entries
    ),
    Habit(
        id = "default_water",
        name = "Beber 2L de agua",
        emoji = "💧",
        color = "#34D399",
        targetDays = DayOfWeek.entries
    ),
    Habit(
        id = "default_meditation",
        name = "Meditar 10 min",
        emoji = "🧘",
        color = "#F472B6",
        targetDays = DayOfWeek.entries
    )
)
