package com.personal.taskai.features.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.taskai.features.ai.data.ChatMessage
import com.personal.taskai.features.ai.data.ChatRepository
import com.personal.taskai.features.ai.data.ChatRole
import com.personal.taskai.features.tasks.data.TaskRepository
import com.personal.taskai.features.tasks.domain.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class AiUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val dailySummary: String? = null,
    val isSummaryLoading: Boolean = false,
    val pendingParsedTask: Task? = null
)

@HiltViewModel
class AiViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val allTasks: StateFlow<List<Task>> = taskRepository.getPendingTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sendMessage(text: String) {
        val userMsg = ChatMessage(UUID.randomUUID().toString(), ChatRole.USER, text)
        _uiState.update { it.copy(messages = it.messages + userMsg, isLoading = true, error = null) }
        viewModelScope.launch {
            chatRepository.chat(
                history = _uiState.value.messages,
                tasks = allTasks.value,
                userMessage = text
            ).fold(
                onSuccess = { reply ->
                    val assistantMsg = ChatMessage(UUID.randomUUID().toString(), ChatRole.ASSISTANT, reply)
                    _uiState.update {
                        it.copy(messages = it.messages + assistantMsg, isLoading = false)
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }
            )
        }
    }

    fun parseAndAddTask(text: String) = viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, error = null) }
        chatRepository.parseTask(text).fold(
            onSuccess = { parsed ->
                val task = chatRepository.parsedTaskToTask(parsed)
                _uiState.update { it.copy(isLoading = false, pendingParsedTask = task) }
            },
            onFailure = { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        )
    }

    fun confirmParsedTask() = viewModelScope.launch {
        _uiState.value.pendingParsedTask?.let { task ->
            taskRepository.insertTask(task)
            _uiState.update { it.copy(pendingParsedTask = null) }
            val confirmMsg = ChatMessage(
                UUID.randomUUID().toString(),
                ChatRole.ASSISTANT,
                "✅ Tarea \"${task.title}\" guardada correctamente."
            )
            _uiState.update { it.copy(messages = it.messages + confirmMsg) }
        }
    }

    fun dismissParsedTask() {
        _uiState.update { it.copy(pendingParsedTask = null) }
    }

    fun generateDailySummary() = viewModelScope.launch {
        _uiState.update { it.copy(isSummaryLoading = true) }
        chatRepository.generateDailySummary(allTasks.value).fold(
            onSuccess = { summary ->
                _uiState.update { it.copy(dailySummary = summary, isSummaryLoading = false) }
            },
            onFailure = { e ->
                _uiState.update { it.copy(isSummaryLoading = false, error = e.message) }
            }
        )
    }

    fun clearError() { _uiState.update { it.copy(error = null) } }
}
