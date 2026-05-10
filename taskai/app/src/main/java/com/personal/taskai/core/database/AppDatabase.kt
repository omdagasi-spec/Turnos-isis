package com.personal.taskai.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.personal.taskai.features.habits.data.HabitDao
import com.personal.taskai.features.habits.domain.Habit
import com.personal.taskai.features.habits.domain.HabitCompletion
import com.personal.taskai.features.tasks.data.TaskDao
import com.personal.taskai.features.tasks.domain.Task

@Database(
    entities = [Task::class, Habit::class, HabitCompletion::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao

    companion object {
        const val DATABASE_NAME = "taskai_db"
    }
}
