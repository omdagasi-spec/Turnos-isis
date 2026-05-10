package com.personal.taskai.features.tasks.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.personal.taskai.features.tasks.domain.Priority
import com.personal.taskai.features.tasks.domain.defaultTaskLists
import com.personal.taskai.ui.theme.*

@Composable
fun TasksScreen(viewModel: TaskViewModel = hiltViewModel()) {
    val tasks by viewModel.tasks.collectAsState()
    val filter by viewModel.filter.collectAsState()
    var showNewTask by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }

    val pending = tasks.filter { !it.completed }
    val completed = tasks.filter { it.completed }
    var showCompleted by remember { mutableStateOf(false) }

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Tareas",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { searchVisible = !searchVisible }) {
                    Icon(Icons.Default.Search, contentDescription = "Buscar", tint = TextSecondary)
                }
            }

            // Search bar
            AnimatedVisibility(searchVisible) {
                OutlinedTextField(
                    value = filter.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    placeholder = { Text("Buscar tareas...", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentViolet,
                        unfocusedBorderColor = Border
                    )
                )
            }

            // List filters
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter.listId == null && filter.priority == null,
                        onClick = { viewModel.setListFilter(null) },
                        label = { Text("Todas") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentViolet.copy(alpha = 0.2f),
                            selectedLabelColor = AccentViolet,
                            containerColor = BackgroundTertiary,
                            labelColor = TextSecondary
                        )
                    )
                }
                items(defaultTaskLists) { list ->
                    FilterChip(
                        selected = filter.listId == list.id,
                        onClick = { viewModel.setListFilter(list.id) },
                        label = { Text("${list.emoji} ${list.name}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentViolet.copy(alpha = 0.2f),
                            selectedLabelColor = AccentViolet,
                            containerColor = BackgroundTertiary,
                            labelColor = TextSecondary
                        )
                    )
                }
                items(Priority.entries) { p ->
                    FilterChip(
                        selected = filter.priority == p,
                        onClick = { viewModel.setPriorityFilter(p) },
                        label = { Text(p.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentViolet.copy(alpha = 0.2f),
                            selectedLabelColor = AccentViolet,
                            containerColor = BackgroundTertiary,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            // Task list
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pending.isNotEmpty()) {
                    item {
                        Text(
                            "Pendientes (${pending.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    items(pending, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            onToggleComplete = { viewModel.toggleComplete(it) },
                            onDelete = { viewModel.deleteTask(it) },
                            onClick = {}
                        )
                    }
                }

                if (completed.isNotEmpty()) {
                    item {
                        TextButton(onClick = { showCompleted = !showCompleted }) {
                            Text(
                                if (showCompleted) "Ocultar completadas (${completed.size})"
                                else "Ver completadas (${completed.size})",
                                color = TextSecondary
                            )
                        }
                    }
                    if (showCompleted) {
                        items(completed, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                onToggleComplete = { viewModel.toggleComplete(it) },
                                onDelete = { viewModel.deleteTask(it) },
                                onClick = {}
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    if (showNewTask) {
        NewTaskBottomSheet(
            onDismiss = { showNewTask = false },
            onSave = { task ->
                viewModel.addTask(task)
                showNewTask = false
            }
        )
    }
}
