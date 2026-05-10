package com.personal.taskai.features.matrix.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.personal.taskai.features.tasks.domain.EisenhowerQuad
import com.personal.taskai.features.tasks.domain.Task
import com.personal.taskai.features.tasks.ui.NewTaskBottomSheet
import com.personal.taskai.features.tasks.ui.TaskViewModel
import com.personal.taskai.ui.theme.*

data class QuadrantInfo(
    val quad: EisenhowerQuad,
    val title: String,
    val subtitle: String,
    val color: Color,
    val emoji: String
)

val quadrants = listOf(
    QuadrantInfo(EisenhowerQuad.DO, "Hazlo ya", "Urgente · Importante", QuadDo, "🔴"),
    QuadrantInfo(EisenhowerQuad.SCHEDULE, "Programa", "No urgente · Importante", QuadSchedule, "🔵"),
    QuadrantInfo(EisenhowerQuad.DELEGATE, "Delega", "Urgente · No importante", QuadDelegate, "🟡"),
    QuadrantInfo(EisenhowerQuad.ELIMINATE, "Elimina", "No urgente · No importante", QuadEliminate, "⚫")
)

@Composable
fun MatrixScreen(viewModel: TaskViewModel = hiltViewModel()) {
    val allTasks by viewModel.tasks.collectAsState()
    var showNewTask by remember { mutableStateOf(false) }
    var newTaskQuad by remember { mutableStateOf(EisenhowerQuad.SCHEDULE) }

    val tasksByQuad = EisenhowerQuad.entries.associateWith { quad ->
        allTasks.filter { it.eisenhower == quad && !it.completed }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            "Matriz de Eisenhower",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(Modifier.height(12.dp))

        // 2x2 grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quadrants.chunked(2).forEach { rowQuads ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowQuads.forEach { quadInfo ->
                        val tasks = tasksByQuad[quadInfo.quad] ?: emptyList()
                        MatrixQuadrant(
                            info = quadInfo,
                            tasks = tasks,
                            onAddTask = {
                                newTaskQuad = quadInfo.quad
                                showNewTask = true
                            },
                            onToggleTask = { viewModel.toggleComplete(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(80.dp))
    }

    if (showNewTask) {
        NewTaskBottomSheet(
            onDismiss = { showNewTask = false },
            onSave = { task ->
                viewModel.addTask(task.copy(eisenhower = newTaskQuad))
                showNewTask = false
            },
            initialEisenhower = newTaskQuad
        )
    }
}

@Composable
private fun MatrixQuadrant(
    info: QuadrantInfo,
    tasks: List<Task>,
    onAddTask: () -> Unit,
    onToggleTask: (Task) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundSecondary),
        border = BorderStroke(1.dp, info.color.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(info.emoji, style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            info.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = info.color,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        info.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                IconButton(
                    onClick = onAddTask,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Agregar",
                        tint = info.color,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HorizontalDivider(
                color = info.color.copy(alpha = 0.2f),
                modifier = Modifier.padding(vertical = 6.dp)
            )

            // Tasks (max 5 visible)
            if (tasks.isEmpty()) {
                Text(
                    "Sin tareas",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                tasks.take(5).forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleTask(task) }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(info.color.copy(alpha = 0.6f))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            task.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (tasks.size > 5) {
                    Text(
                        "+${tasks.size - 5} más",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}
