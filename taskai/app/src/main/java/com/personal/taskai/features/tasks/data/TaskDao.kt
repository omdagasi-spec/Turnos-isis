package com.personal.taskai.features.tasks.data

import androidx.room.*
import com.personal.taskai.features.tasks.domain.EisenhowerQuad
import com.personal.taskai.features.tasks.domain.Priority
import com.personal.taskai.features.tasks.domain.Task
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE dueDate = :epochDay ORDER BY dueTime ASC")
    fun getTasksByDate(epochDay: Long): Flow<List<Task>>

    @Query("""
        SELECT * FROM tasks
        WHERE dueDate < :todayEpoch
        AND completed = 0
        ORDER BY dueDate ASC
    """)
    fun getOverdueTasks(todayEpoch: Long): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE listId = :listId ORDER BY createdAt DESC")
    fun getTasksByList(listId: String): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE eisenhower = :quad AND completed = 0 ORDER BY createdAt DESC")
    fun getTasksByEisenhower(quad: String): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE priority = :priority ORDER BY createdAt DESC")
    fun getTasksByPriority(priority: String): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    fun searchTasks(query: String): Flow<List<Task>>

    @Query("""
        SELECT * FROM tasks
        WHERE completed = 1
        AND completedAt >= :sinceEpochMilli
        ORDER BY completedAt DESC
    """)
    fun getCompletedTasksSince(sinceEpochMilli: Long): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: String): Task?

    @Query("SELECT * FROM tasks WHERE completed = 0 ORDER BY dueDate ASC, dueTime ASC")
    fun getPendingTasks(): Flow<List<Task>>
}
