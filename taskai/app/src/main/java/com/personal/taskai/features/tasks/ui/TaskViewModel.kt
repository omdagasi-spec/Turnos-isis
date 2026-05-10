package com.personal.taskai.features.tasks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.taskai.core.notifications.AlarmScheduler
import com.personal.taskai.features.tasks.data.TaskRepository
import com.personal.taskai.features.tasks.domain.EisenhowerQuad
import com.personal.taskai.features.tasks.domain.Priority
import com.personal.taskai.features.tasks.domain.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TaskFilter(
    val listId: String? = null,
    val priority: Priority? = null,
    val searchQuery: String = ""
)

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val _filter = MutableStateFlow(TaskFilter())
    val filter: StateFlow<TaskFilter> = _filter.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val tasks: StateFlow<List<Task>> = _filter.flatMapLatest { f ->
        when {
            f.searchQuery.isNotBlank() -> repository.searchTasks(f.searchQuery)
            f.listId != null -> repository.getTasksByList(f.listId)
            f.priority != null -> repository.getTasksByPriority(f.priority)
            else -> repository.getAllTasks()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayTasks: StateFlow<List<Task>> = repository
        .getTasksForDate(LocalDate.now())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overdueTasks: StateFlow<List<Task>> = repository
        .getOverdueTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(filter: TaskFilter) { _filter.value = filter }

    fun setSearchQuery(query: String) {
        _filter.update { it.copy(searchQuery = query) }
    }

    fun setListFilter(listId: String?) {
        _filter.update { it.copy(listId = listId, priority = null) }
    }

    fun setPriorityFilter(priority: Priority?) {
        _filter.update { it.copy(priority = priority, listId = null) }
    }

    fun addTask(task: Task) = viewModelScope.launch {
        repository.insertTask(task)
        if (task.dueDate != null && task.dueTime != null && task.reminderMinutesBefore > 0) {
            alarmScheduler.scheduleTaskReminder(task)
        }
    }

    fun updateTask(task: Task) = viewModelScope.launch {
        repository.updateTask(task)
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        alarmScheduler.cancelTaskReminder(task.id)
        repository.deleteTask(task)
    }

    fun toggleComplete(task: Task) = viewModelScope.launch {
        repository.toggleComplete(task)
    }
}
