package com.personal.taskai.features.habits.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.taskai.features.habits.data.HabitRepository
import com.personal.taskai.features.habits.domain.Habit
import com.personal.taskai.features.habits.domain.HabitWithStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HabitViewModel @Inject constructor(
    private val repository: HabitRepository
) : ViewModel() {

    init {
        viewModelScope.launch { repository.seedDefaultHabits() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val habitsWithStats: StateFlow<List<HabitWithStats>> = repository.getAllHabits()
        .flatMapLatest { habits ->
            if (habits.isEmpty()) return@flatMapLatest flowOf(emptyList())
            val statsFlows = habits.map { repository.getHabitWithStats(it) }
            combine(statsFlows) { it.toList() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleCompletion(habitId: String, date: LocalDate = LocalDate.now()) =
        viewModelScope.launch { repository.toggleCompletion(habitId, date) }

    fun addHabit(habit: Habit) = viewModelScope.launch { repository.insertHabit(habit) }

    fun updateHabit(habit: Habit) = viewModelScope.launch { repository.updateHabit(habit) }

    fun deleteHabit(habit: Habit) = viewModelScope.launch { repository.deleteHabit(habit) }
}
