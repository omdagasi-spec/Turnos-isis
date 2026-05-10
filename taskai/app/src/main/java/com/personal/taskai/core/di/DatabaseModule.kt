package com.personal.taskai.core.di

import android.content.Context
import androidx.room.Room
import com.personal.taskai.core.database.AppDatabase
import com.personal.taskai.features.habits.data.HabitDao
import com.personal.taskai.features.tasks.data.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .build()

    @Provides
    fun provideTaskDao(db: AppDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideHabitDao(db: AppDatabase): HabitDao = db.habitDao()
}
