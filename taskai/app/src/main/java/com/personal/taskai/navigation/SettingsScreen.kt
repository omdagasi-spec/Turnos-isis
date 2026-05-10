package com.personal.taskai.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.taskai.core.utils.PreferencesKeys
import com.personal.taskai.features.ai.data.LocalLlmInference
import com.personal.taskai.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val llm: LocalLlmInference
) : ViewModel() {

    val modelPath = dataStore.data.map { it[PreferencesKeys.MODEL_PATH] ?: "" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), "")

    val notificationsEnabled = dataStore.data.map { it[PreferencesKeys.NOTIFICATIONS_ENABLED] != false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), true)

    val habitRemindersEnabled = dataStore.data.map { it[PreferencesKeys.HABIT_REMINDERS_ENABLED] != false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), true)

    val isModelLoaded: Boolean get() = llm.isLoaded

    fun saveModelPath(path: String) = viewModelScope.launch {
        dataStore.edit { it[PreferencesKeys.MODEL_PATH] = path }
    }

    fun loadModel(path: String, onResult: (Boolean, String?) -> Unit) = viewModelScope.launch {
        llm.load(path).fold(
            onSuccess = { onResult(true, null) },
            onFailure = { e -> onResult(false, e.message) }
        )
    }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        dataStore.edit { it[PreferencesKeys.NOTIFICATIONS_ENABLED] = enabled }
    }

    fun setHabitRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        dataStore.edit { it[PreferencesKeys.HABIT_REMINDERS_ENABLED] = enabled }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val modelPath by viewModel.modelPath.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val habitRemindersEnabled by viewModel.habitRemindersEnabled.collectAsState()

    var modelPathInput by remember(modelPath) { mutableStateOf(modelPath) }
    var loadStatus by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    // File picker for .bin / .task model files
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            // Convert URI to real path (works for files:// URIs and some content:// URIs)
            modelPathInput = it.path ?: it.toString()
        }
    }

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
            // ─── IA local ───────────────────────────────────────────
            SettingsSection(title = "IA local (on-device)") {
                // Status chip
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val loaded = viewModel.isModelLoaded
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(8.dp)
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(color = if (loaded) android.graphics.Color.parseColor("#34D399").let {
                                androidx.compose.ui.graphics.Color(it)
                            } else androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor("#F87171")))
                        }
                    }
                    Text(
                        if (viewModel.isModelLoaded) "Modelo cargado ✓" else "Modelo no cargado",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (viewModel.isModelLoaded) Success else PriorityHigh
                    )
                }
                Spacer(Modifier.height(8.dp))

                Text(
                    "Ruta del modelo (.bin / .task)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))

                // Info box
                Surface(
                    color = AccentViolet.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Descarga un modelo compatible con MediaPipe:\n" +
                                "• Gemma 2B IT (INT4) — ~800 MB recomendado\n" +
                                "• Disponible en: ai.google.dev/edge/mediapipe/solutions/genai\n" +
                                "Copia el archivo al almacenamiento interno y pega la ruta abajo.",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentViolet.copy(alpha = 0.9f)
                    )
                }
                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = modelPathInput,
                        onValueChange = { modelPathInput = it },
                        placeholder = { Text("/storage/emulated/0/Download/gemma2b.bin", color = TextMuted, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AccentViolet,
                            unfocusedBorderColor = Border
                        )
                    )
                    IconButton(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Seleccionar archivo", tint = AccentViolet)
                    }
                }
                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        val path = modelPathInput.trim()
                        if (path.isBlank()) return@Button
                        viewModel.saveModelPath(path)
                        isLoading = true
                        loadStatus = null
                        viewModel.loadModel(path) { ok, err ->
                            isLoading = false
                            loadStatus = if (ok) "✅ Modelo cargado correctamente" else "❌ Error: $err"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isLoading
                ) {
                    if (isLoading)
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else
                        Text("Guardar y cargar modelo", color = Color.White)
                }

                loadStatus?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = if (it.startsWith("✅")) Success else PriorityHigh, modifier = Modifier.padding(top = 4.dp))
                }
            }

            // ─── Notificaciones ─────────────────────────────────────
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

            // ─── Información ────────────────────────────────────────
            SettingsSection(title = "Aplicación") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Versión", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("1.0.0", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Motor IA", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("MediaPipe LLM (on-device)", style = MaterialTheme.typography.bodyMedium, color = AccentViolet)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PriorityHigh),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PriorityHigh.copy(alpha = 0.4f))
                ) { Text("Borrar todos los datos") }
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
                ) { Text("Borrar", color = Color.White) }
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
            Text(title, style = MaterialTheme.typography.titleSmall, color = AccentViolet, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AccentViolet)
        )
    }
}
