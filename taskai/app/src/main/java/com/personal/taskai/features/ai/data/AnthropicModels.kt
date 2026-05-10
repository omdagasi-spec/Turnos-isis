package com.personal.taskai.features.ai.data

import com.google.gson.annotations.SerializedName

data class AnthropicRequest(
    val model: String = "claude-sonnet-4-20250514",
    @SerializedName("max_tokens") val maxTokens: Int = 1000,
    val system: String,
    val messages: List<AnthropicMessage>
)

data class AnthropicMessage(
    val role: String,
    val content: String
)

data class AnthropicResponse(
    val content: List<ContentBlock>,
    val usage: Usage?
)

data class ContentBlock(
    val type: String,
    val text: String
)

data class Usage(
    @SerializedName("input_tokens") val inputTokens: Int,
    @SerializedName("output_tokens") val outputTokens: Int
)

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
