package com.personal.taskai.features.ai.data

// Shared data models for the AI chat feature

data class ParsedTask(
    val title: String = "",
    val dueDate: String = "",
    val dueTime: String = "",
    val priority: String = "media",
    val eisenhower: String = "schedule",
    val listId: String = "inbox",
    val tags: List<String> = emptyList()
)

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class ChatRole { USER, ASSISTANT, SYSTEM }
