package com.personal.taskai.features.habits.data

import androidx.room.*
import com.personal.taskai.features.habits.domain.Habit
import com.personal.taskai.features.habits.domain.HabitCompletion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface HabitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: Habit)

    @Update
    suspend fun updateHabit(habit: Habit)

    @Delete
    suspend fun deleteHabit(habit: Habit)

    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    fun getAllHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabitById(id: String): Habit?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: HabitCompletion)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND date = :epochDay")
    suspend fun deleteCompletion(habitId: String, epochDay: Long)

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId ORDER BY date DESC")
    fun getCompletionsForHabit(habitId: String): Flow<List<HabitCompletion>>

    @Query("SELECT * FROM habit_completions WHERE date = :epochDay")
    fun getCompletionsForDate(epochDay: Long): Flow<List<HabitCompletion>>

    @Query("""
        SELECT * FROM habit_completions
        WHERE habitId = :habitId
        AND date >= :startEpoch
        AND date <= :endEpoch
        ORDER BY date ASC
    """)
    fun getCompletionsInRange(habitId: String, startEpoch: Long, endEpoch: Long): Flow<List<HabitCompletion>>

    @Query("SELECT COUNT(*) FROM habit_completions WHERE date = :epochDay")
    fun getCompletionCountForDate(epochDay: Long): Flow<Int>
}
