package com.personal.taskai.features.tasks.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.personal.taskai.features.ai.ui.AiViewModel
import com.personal.taskai.features.habits.domain.HabitWithStats
import com.personal.taskai.features.habits.ui.HabitViewModel
import com.personal.taskai.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    onNavigateToSettings: () -> Unit,
    taskViewModel: TaskViewModel = hiltViewModel(),
    habitViewModel: HabitViewModel = hiltViewModel(),
    aiViewModel: AiViewModel = hiltViewModel()
) {
    val todayTasks by taskViewModel.todayTasks.collectAsState()
    val overdueTasks by taskViewModel.overdueTasks.collectAsState()
    val habitsWithStats by habitViewModel.habitsWithStats.collectAsState()
    val aiState by aiViewModel.uiState.collectAsState()

    var showNewTask by remember { mutableStateOf(false) }
    var quickInputText by remember { mutableStateOf("") }
    var showOverdue by remember { mutableStateOf(true) }
    var showSummary by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val dateStr = today.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es")))
    val pendingCount = todayTasks.count { !it.completed } + overdueTasks.size
    val todayHabits = habitsWithStats.filter { today.dayOfWeek in it.habit.targetDays }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewTask = true },
                containerColor = AccentViolet
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nueva tarea")
            }
        },
        containerColor = Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            dateStr.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                        Text(
                            "Hoy",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (pendingCount > 0) {
                            Text(
                                "$pendingCount pendiente${if (pendingCount != 1) "s" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentViolet
                            )
                        }
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = TextSecondary)
                    }
                }
            }

            // AI Quick Input
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = BackgroundSecondary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Border)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "✨ Crear con IA",
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentViolet,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = quickInputText,
                                onValueChange = { quickInputText = it },
                                placeholder = {
                                    Text(
                                        "\"Junta con el cliente el viernes a las 4pm\"",
                                        color = TextMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = AccentViolet,
                                    unfocusedBorderColor = Border
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        if (quickInputText.isNotBlank()) {
                                            aiViewModel.parseAndAddTask(quickInputText)
                                            quickInputText = ""
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.SmartToy,
                                        contentDescription = "Crear con IA",
                                        tint = AccentViolet
                                    )
                                }
                                IconButton(onClick = { /* Voice input */ }) {
                                    Icon(Icons.Default.Mic, contentDescription = "Voz", tint = TextSecondary)
                                }
                            }
                        }
                        if (aiState.isLoading) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                color = AccentViolet,
                                trackColor = Border
                            )
                        }
                    }
                }
            }

            // Pending parsed task
            aiState.pendingParsedTask?.let { task ->
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = BackgroundSecondary),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AccentViolet.copy(0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("¿Guardar esta tarea?", style = MaterialTheme.typography.labelLarge, color = AccentViolet)
                            Text(task.title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
                            Text(
                                "${task.priority.name} · ${task.eisenhower.name}" + (task.dueDate?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.labelSmall, color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                                Button(
                                    onClick = { aiViewModel.confirmParsedTask() },
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                                ) { Text("Guardar", color = Color.White) }
                                TextButton(onClick = { aiViewModel.dismissParsedTask() }) {
                                    Text("Cancelar", color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // AI Daily Summary
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = BackgroundSecondary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Border)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("☀️ Resumen IA del día", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            TextButton(
                                onClick = {
                                    if (!showSummary) {
                                        aiViewModel.generateDailySummary()
                                    }
                                    showSummary = !showSummary
                                }
                            ) {
                                Text(if (showSummary) "Ocultar" else "Ver", color = AccentViolet, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        AnimatedVisibility(showSummary) {
                            if (aiState.isSummaryLoading) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = AccentViolet)
                            } else {
                                Text(
                                    aiState.dailySummary ?: "Genera tu resumen del día.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Overdue tasks
            if (overdueTasks.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = PriorityHigh.copy(alpha = 0.08f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PriorityHigh.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "⚠️ Vencidas (${overdueTasks.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PriorityHigh,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { showOverdue = !showOverdue }) {
                                    Text(if (showOverdue) "Ocultar" else "Ver", color = PriorityHigh, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            AnimatedVisibility(showOverdue) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    overdueTasks.take(5).forEach { task ->
                                        TaskCard(
                                            task = task,
                                            onToggleComplete = { taskViewModel.toggleComplete(it) },
                                            onDelete = { taskViewModel.deleteTask(it) },
                                            onClick = {}
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's tasks
            item {
                Text(
                    "Tareas de hoy (${todayTasks.count { !it.completed }})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }

            val pending = todayTasks.filter { !it.completed }
            if (pending.isEmpty()) {
                item {
                    Text(
                        "Sin tareas para hoy 🎉",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(pending, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        onToggleComplete = { taskViewModel.toggleComplete(it) },
                        onDelete = { taskViewModel.deleteTask(it) },
                        onClick = {}
                    )
                }
            }

            // Habits of the day
            if (todayHabits.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Hábitos de hoy",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
                item {
                    HabitsGrid(habits = todayHabits, onToggle = { habitViewModel.toggleCompletion(it) })
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    if (showNewTask) {
        NewTaskBottomSheet(
            onDismiss = { showNewTask = false },
            onSave = { task ->
                taskViewModel.addTask(task.copy(dueDate = today))
                showNewTask = false
            },
            initialDate = today
        )
    }
}

@Composable
private fun HabitsGrid(habits: List<HabitWithStats>, onToggle: (String) -> Unit) {
    val chunked = habits.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        chunked.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { habitStats ->
                    HabitMiniCard(
                        habitStats = habitStats,
                        onToggle = { onToggle(habitStats.habit.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HabitMiniCard(
    habitStats: HabitWithStats,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val habitColor = try {
        androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(habitStats.habit.color))
    } catch (e: Exception) { AccentViolet }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (habitStats.isCompletedToday)
                habitColor.copy(alpha = 0.15f)
            else
                BackgroundSecondary
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (habitStats.isCompletedToday) habitColor.copy(alpha = 0.4f) else Border
        ),
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(habitStats.habit.emoji)
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    habitStats.habit.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    "🔥 ${habitStats.currentStreak}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            if (habitStats.isCompletedToday) {
                Text("✓", color = habitColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}
