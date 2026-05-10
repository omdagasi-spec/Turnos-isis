package com.personal.taskai.features.tasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personal.taskai.features.tasks.domain.*
import com.personal.taskai.ui.theme.*
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewTaskBottomSheet(
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    initialTitle: String = "",
    initialDate: LocalDate? = null,
    initialTime: LocalTime? = null,
    initialPriority: Priority = Priority.MEDIA,
    initialEisenhower: EisenhowerQuad = EisenhowerQuad.SCHEDULE,
    initialListId: String = "inbox"
) {
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf("") }
    var selectedList by remember { mutableStateOf(initialListId) }
    var priority by remember { mutableStateOf(initialPriority) }
    var eisenhower by remember { mutableStateOf(initialEisenhower) }
    var dueDate by remember { mutableStateOf(initialDate) }
    var dueTime by remember { mutableStateOf(initialTime) }
    var reminderMinutes by remember { mutableStateOf(0) }
    var tagInput by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf(listOf<String>()) }
    var showDescription by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BackgroundSecondary,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            // Title
            Text(
                "Nueva Tarea",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("¿Qué necesitas hacer?", color = TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = AccentViolet,
                    unfocusedBorderColor = Border,
                    cursorColor = AccentViolet
                )
            )
            Spacer(Modifier.height(12.dp))

            // List selector
            Text("Lista", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(defaultTaskLists) { list ->
                    val isSelected = selectedList == list.id
                    val listColor = Color(android.graphics.Color.parseColor(list.color))
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedList = list.id },
                        label = { Text("${list.emoji} ${list.name}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = listColor.copy(alpha = 0.2f),
                            selectedLabelColor = listColor,
                            containerColor = BackgroundTertiary,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            // Priority
            Text("Prioridad", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Priority.ALTA to "Alta", Priority.MEDIA to "Media", Priority.BAJA to "Baja").forEach { (p, label) ->
                    val color = when (p) {
                        Priority.ALTA -> PriorityHigh
                        Priority.MEDIA -> PriorityMedium
                        Priority.BAJA -> PriorityLow
                    }
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.2f),
                            selectedLabelColor = color,
                            containerColor = BackgroundTertiary,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            // Eisenhower quadrant
            Text("Cuadrante Eisenhower", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(EisenhowerQuad.DO to "🔴 Hazlo ya", EisenhowerQuad.SCHEDULE to "🔵 Programa").forEach { (q, label) ->
                        FilterChip(
                            selected = eisenhower == q,
                            onClick = { eisenhower = q },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentViolet.copy(alpha = 0.2f),
                                selectedLabelColor = AccentViolet,
                                containerColor = BackgroundTertiary,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(EisenhowerQuad.DELEGATE to "🟡 Delega", EisenhowerQuad.ELIMINATE to "⚫ Elimina").forEach { (q, label) ->
                        FilterChip(
                            selected = eisenhower == q,
                            onClick = { eisenhower = q },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentViolet.copy(alpha = 0.2f),
                                selectedLabelColor = AccentViolet,
                                containerColor = BackgroundTertiary,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // Tags
            Text("Etiquetas", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    placeholder = { Text("Agregar etiqueta", color = TextMuted) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentViolet,
                        unfocusedBorderColor = Border
                    )
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (tagInput.isNotBlank()) {
                            tags = tags + tagInput.trim().lowercase()
                            tagInput = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar", tint = AccentViolet)
                }
            }
            if (tags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    items(tags) { tag ->
                        AssistChip(
                            onClick = { tags = tags - tag },
                            label = { Text("#$tag", color = AccentViolet) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = AccentViolet.copy(alpha = 0.1f))
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Save button
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            Task(
                                id = UUID.randomUUID().toString(),
                                title = title.trim(),
                                description = description.trim(),
                                listId = selectedList,
                                priority = priority,
                                eisenhower = eisenhower,
                                dueDate = dueDate,
                                dueTime = dueTime,
                                tags = tags,
                                reminderMinutesBefore = reminderMinutes
                            )
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Guardar tarea", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
