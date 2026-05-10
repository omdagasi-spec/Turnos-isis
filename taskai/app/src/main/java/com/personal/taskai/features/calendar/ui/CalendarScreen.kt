package com.personal.taskai.features.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.personal.taskai.features.tasks.domain.Priority
import com.personal.taskai.features.tasks.domain.Task
import com.personal.taskai.features.tasks.ui.NewTaskBottomSheet
import com.personal.taskai.features.tasks.ui.TaskViewModel
import com.personal.taskai.ui.theme.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    taskViewModel: TaskViewModel = hiltViewModel()
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showNewTask by remember { mutableStateOf(false) }

    val allTasks by taskViewModel.tasks.collectAsState()

    val tasksForSelectedDate = allTasks.filter {
        it.dueDate == selectedDate && !it.completed
    }

    val tasksByDate = allTasks
        .filter { it.dueDate != null }
        .groupBy { it.dueDate!! }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        // Month navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior", tint = TextSecondary)
            }
            Text(
                text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es"))),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente", tint = TextSecondary)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Day of week headers
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("L", "M", "X", "J", "V", "S", "D").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Calendar grid
        CalendarGrid(
            yearMonth = currentMonth,
            selectedDate = selectedDate,
            tasksByDate = tasksByDate,
            onDateSelect = { selectedDate = it }
        )

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = Border)
        Spacer(Modifier.height(12.dp))

        // Selected date header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es"))),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            IconButton(onClick = { showNewTask = true }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar tarea", tint = AccentViolet)
            }
        }

        // Tasks for selected date
        if (tasksForSelectedDate.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Sin tareas para este día", color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tasksForSelectedDate, key = { it.id }) { task ->
                    CalendarTaskRow(task = task, onToggle = { taskViewModel.toggleComplete(it) })
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    if (showNewTask) {
        NewTaskBottomSheet(
            onDismiss = { showNewTask = false },
            onSave = { task ->
                taskViewModel.addTask(task.copy(dueDate = selectedDate))
                showNewTask = false
            },
            initialDate = selectedDate
        )
    }
}

@Composable
private fun CalendarGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    tasksByDate: Map<LocalDate, List<Task>>,
    onDateSelect: (LocalDate) -> Unit
) {
    val firstDay = yearMonth.atDay(1)
    val startOffset = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val daysInMonth = yearMonth.lengthOfMonth()
    val today = LocalDate.now()

    val cells = buildList {
        repeat(startOffset) { add(null) }
        for (day in 1..daysInMonth) add(yearMonth.atDay(day))
        val remainder = (size % 7).let { if (it == 0) 0 else 7 - it }
        repeat(remainder) { add(null) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    date == selectedDate -> AccentViolet
                                    date == today -> AccentViolet.copy(alpha = 0.15f)
                                    else -> Color.Transparent
                                }
                            )
                            .clickable(enabled = date != null) { date?.let { onDateSelect(it) } },
                        contentAlignment = Alignment.Center
                    ) {
                        if (date != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        date == selectedDate -> Color.White
                                        date == today -> AccentViolet
                                        else -> TextPrimary
                                    },
                                    fontWeight = if (date == today || date == selectedDate) FontWeight.Bold else FontWeight.Normal
                                )
                                val hasTasks = tasksByDate.containsKey(date)
                                if (hasTasks) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (date == selectedDate) Color.White.copy(alpha = 0.7f)
                                                else AccentViolet
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarTaskRow(task: Task, onToggle: (Task) -> Unit) {
    val priorityColor = when (task.priority) {
        Priority.ALTA -> PriorityHigh
        Priority.MEDIA -> PriorityMedium
        Priority.BAJA -> PriorityLow
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundSecondary, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(priorityColor)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            task.title,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        task.dueTime?.let {
            Text(
                it.format(DateTimeFormatter.ofPattern("HH:mm")),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
