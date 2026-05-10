package com.personal.taskai.features.tasks.data

import com.personal.taskai.features.tasks.domain.EisenhowerQuad
import com.personal.taskai.features.tasks.domain.Priority
import com.personal.taskai.features.tasks.domain.Task
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(private val dao: TaskDao) {

    fun getAllTasks(): Flow<List<Task>> = dao.getAllTasks()

    fun getPendingTasks(): Flow<List<Task>> = dao.getPendingTasks()

    fun getTasksForDate(date: LocalDate): Flow<List<Task>> =
        dao.getTasksByDate(date.toEpochDay())

    fun getOverdueTasks(): Flow<List<Task>> =
        dao.getOverdueTasks(LocalDate.now().toEpochDay())

    fun getTasksByList(listId: String): Flow<List<Task>> = dao.getTasksByList(listId)

    fun getTasksByEisenhower(quad: EisenhowerQuad): Flow<List<Task>> =
        dao.getTasksByEisenhower(quad.name)

    fun getTasksByPriority(priority: Priority): Flow<List<Task>> =
        dao.getTasksByPriority(priority.name)

    fun searchTasks(query: String): Flow<List<Task>> = dao.searchTasks(query)

    suspend fun insertTask(task: Task) = dao.insertTask(task)

    suspend fun updateTask(task: Task) = dao.updateTask(task)

    suspend fun deleteTask(task: Task) = dao.deleteTask(task)

    suspend fun toggleComplete(task: Task) {
        val now = java.time.Instant.now()
        dao.updateTask(
            task.copy(
                completed = !task.completed,
                completedAt = if (!task.completed) now else null
            )
        )
    }
}
