package com.personal.taskai.features.tasks.domain

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.personal.taskai.core.database.Converters
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class Priority { ALTA, MEDIA, BAJA }

enum class EisenhowerQuad { DO, SCHEDULE, DELEGATE, ELIMINATE }

@Entity(tableName = "tasks")
@TypeConverters(Converters::class)
data class Task(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val listId: String = "inbox",
    val priority: Priority = Priority.MEDIA,
    val eisenhower: EisenhowerQuad = EisenhowerQuad.SCHEDULE,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val tags: List<String> = emptyList(),
    val completed: Boolean = false,
    val completedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val reminderMinutesBefore: Int = 0
)

data class TaskList(
    val id: String,
    val name: String,
    val color: String,
    val emoji: String
)

val defaultTaskLists = listOf(
    TaskList("inbox", "Entrada", "#818CF8", "📥"),
    TaskList("work", "Trabajo", "#FB923C", "💼"),
    TaskList("personal", "Personal", "#34D399", "🏠"),
    TaskList("health", "Salud", "#F472B6", "❤️")
)
