package com.personal.taskai.features.habits.data

import com.personal.taskai.features.habits.domain.Habit
import com.personal.taskai.features.habits.domain.HabitCompletion
import com.personal.taskai.features.habits.domain.HabitWithStats
import com.personal.taskai.features.habits.domain.defaultHabits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(private val dao: HabitDao) {

    fun getAllHabits(): Flow<List<Habit>> = dao.getAllHabits()

    fun getCompletionsForDate(date: LocalDate): Flow<List<HabitCompletion>> =
        dao.getCompletionsForDate(date.toEpochDay())

    suspend fun insertHabit(habit: Habit) = dao.insertHabit(habit)

    suspend fun updateHabit(habit: Habit) = dao.updateHabit(habit)

    suspend fun deleteHabit(habit: Habit) = dao.deleteHabit(habit)

    suspend fun toggleCompletion(habitId: String, date: LocalDate) {
        val epochDay = date.toEpochDay()
        val completions = dao.getCompletionsForDate(epochDay).first()
        val existing = completions.find { it.habitId == habitId }
        if (existing != null) {
            dao.deleteCompletion(habitId, epochDay)
        } else {
            dao.insertCompletion(
                HabitCompletion(
                    id = UUID.randomUUID().toString(),
                    habitId = habitId,
                    date = date,
                    completedAt = Instant.now()
                )
            )
        }
    }

    fun getHabitWithStats(habit: Habit): Flow<HabitWithStats> {
        val today = LocalDate.now()
        val thirtyDaysAgo = today.minusDays(30)
        return dao.getCompletionsInRange(habit.id, thirtyDaysAgo.toEpochDay(), today.toEpochDay())
            .map { completions ->
                val completedDates = completions.map { it.date }.toSet()
                val currentStreak = calculateCurrentStreak(completedDates, habit.targetDays, today)
                val longestStreak = calculateLongestStreak(completedDates, habit.targetDays)
                val last7Days = (6 downTo 0).map { today.minusDays(it.toLong()) in completedDates }
                val targetDaysCount = (0L..29L).count {
                    today.minusDays(it).dayOfWeek in habit.targetDays
                }
                val completionRate = if (targetDaysCount > 0)
                    completions.size.toFloat() / targetDaysCount else 0f
                HabitWithStats(
                    habit = habit,
                    currentStreak = currentStreak,
                    longestStreak = longestStreak,
                    last7Days = last7Days,
                    completionRate30Days = completionRate,
                    isCompletedToday = today in completedDates
                )
            }
    }

    private fun calculateCurrentStreak(
        completedDates: Set<LocalDate>,
        targetDays: List<DayOfWeek>,
        today: LocalDate
    ): Int {
        var streak = 0
        var date = today
        while (true) {
            if (date.dayOfWeek in targetDays) {
                if (date in completedDates) streak++
                else if (date != today) break
            }
            date = date.minusDays(1)
            if (date.isBefore(today.minusDays(365))) break
        }
        return streak
    }

    private fun calculateLongestStreak(
        completedDates: Set<LocalDate>,
        targetDays: List<DayOfWeek>
    ): Int {
        if (completedDates.isEmpty()) return 0
        val sorted = completedDates.filter { it.dayOfWeek in targetDays }.sorted()
        var longest = 1
        var current = 1
        for (i in 1 until sorted.size) {
            val diff = sorted[i].toEpochDay() - sorted[i - 1].toEpochDay()
            if (diff == 1L) {
                current++
                if (current > longest) longest = current
            } else {
                current = 1
            }
        }
        return longest
    }

    suspend fun seedDefaultHabits() {
        val existing = dao.getAllHabits().first()
        if (existing.isEmpty()) {
            defaultHabits.forEach { dao.insertHabit(it) }
        }
    }
}
