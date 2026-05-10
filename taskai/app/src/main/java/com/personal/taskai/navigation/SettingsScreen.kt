package com.personal.taskai.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.taskai.core.utils.PreferencesKeys
import com.personal.taskai.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : ViewModel() {

    val apiKey = dataStore.data.map { it[PreferencesKeys.ANTHROPIC_API_KEY] ?: "" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), "")

    val notificationsEnabled = dataStore.data.map { it[PreferencesKeys.NOTIFICATIONS_ENABLED] != false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), true)

    val habitRemindersEnabled = dataStore.data.map { it[PreferencesKeys.HABIT_REMINDERS_ENABLED] != false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), true)

    val morningSummaryTime = dataStore.data.map { it[PreferencesKeys.MORNING_SUMMARY_TIME] ?: "08:00" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), "08:00")

    fun saveApiKey(key: String) = viewModelScope.launch {
        dataStore.edit { it[PreferencesKeys.ANTHROPIC_API_KEY] = key }
    }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        dataStore.edit { it[PreferencesKeys.NOTIFICATIONS_ENABLED] = enabled }
    }

    fun setHabitRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        dataStore.edit { it[PreferencesKeys.HABIT_REMINDERS_ENABLED] = enabled }
    }

    fun setMorningSummaryTime(time: String) = viewModelScope.launch {
        dataStore.edit { it[PreferencesKeys.MORNING_SUMMARY_TIME] = time }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val apiKey by viewModel.apiKey.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val habitRemindersEnabled by viewModel.habitRemindersEnabled.collectAsState()

    var apiKeyInput by remember(apiKey) { mutableStateOf(apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text("Ajustes", color = TextPrimary, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = TextSecondary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // API Key section
            SettingsSection(title = "Inteligencia Artificial") {
                Text(
                    "API Key de Anthropic",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    placeholder = { Text("sk-ant-...", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentViolet,
                        unfocusedBorderColor = Border
                    )
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.saveApiKey(apiKeyInput.trim()) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Guardar API Key", color = androidx.compose.ui.graphics.Color.White)
                }
                Text(
                    "Tu API Key se almacena localmente en tu dispositivo y nunca se comparte.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Notifications section
            SettingsSection(title = "Notificaciones") {
                SettingsToggle(
                    label = "Notificaciones activas",
                    checked = notificationsEnabled,
                    onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                )
                SettingsToggle(
                    label = "Recordatorios de hábitos",
                    checked = habitRemindersEnabled,
                    onCheckedChange = { viewModel.setHabitRemindersEnabled(it) }
                )
            }

            // App info section
            SettingsSection(title = "Aplicación") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Versión", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("1.0.0", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Modelo IA", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("claude-sonnet-4", style = MaterialTheme.typography.bodyMedium, color = AccentViolet)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PriorityHigh),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PriorityHigh.copy(alpha = 0.4f))
                ) {
                    Text("Borrar todos los datos")
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("¿Borrar todos los datos?", color = TextPrimary) },
            text = { Text("Esta acción es irreversible. Se eliminarán todas las tareas, hábitos y configuraciones.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showClearDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PriorityHigh)
                ) {
                    Text("Borrar", color = androidx.compose.ui.graphics.Color.White)
                }
            },
            containerColor = BackgroundSecondary
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundSecondary),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = AccentViolet,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                checkedTrackColor = AccentViolet
            )
        )
    }
}
