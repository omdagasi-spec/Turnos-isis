package com.personal.taskai.features.ai.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.personal.taskai.core.utils.PreferencesKeys
import com.personal.taskai.features.tasks.domain.EisenhowerQuad
import com.personal.taskai.features.tasks.domain.Priority
import com.personal.taskai.features.tasks.domain.Task
import com.google.gson.Gson
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val api: AnthropicApiService,
    private val dataStore: DataStore<Preferences>,
    private val gson: Gson
) {
    private val apiKeyFlow = dataStore.data.map {
        it[PreferencesKeys.ANTHROPIC_API_KEY] ?: ""
    }

    suspend fun getApiKey(): String = apiKeyFlow.first()

    suspend fun saveApiKey(key: String) {
        dataStore.edit { it[PreferencesKeys.ANTHROPIC_API_KEY] = key }
    }

    suspend fun parseTask(text: String): Result<ParsedTask> = runCatching {
        val apiKey = getApiKey()
        check(apiKey.isNotBlank()) { "API Key no configurada" }
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val systemPrompt = """
Eres un parser de tareas. Conviertes lenguaje natural en JSON estructurado.
Fecha actual: $today. Idioma: español mexicano.
Responde ÚNICAMENTE con JSON válido, sin markdown ni explicaciones.
Campos: title(str), dueDate("YYYY-MM-DD"|""), dueTime("HH:MM"|""),
priority("alta"|"media"|"baja"), eisenhower("do"|"schedule"|"delegate"|"eliminate"),
listId("work"|"personal"|"inbox"|"health"), tags(string[]).
Infiere el cuadrante de Eisenhower: urgente+importante=do,
no_urgente+importante=schedule, urgente+no_importante=delegate,
no_urgente+no_importante=eliminate.
        """.trimIndent()

        val response = api.sendMessage(
            apiKey = apiKey,
            request = AnthropicRequest(
                system = systemPrompt,
                messages = listOf(AnthropicMessage("user", text))
            )
        )
        val json = response.content.firstOrNull()?.text ?: "{}"
        gson.fromJson(json.trim(), ParsedTask::class.java)
    }

    suspend fun generateDailySummary(tasks: List<Task>): Result<String> = runCatching {
        val apiKey = getApiKey()
        check(apiKey.isNotBlank()) { "API Key no configurada" }
        val todayTasks = tasks.filter { !it.completed }
        val systemPrompt = """
Eres un asistente personal motivador. Genera un resumen del día en español mexicano.
Máximo 3 oraciones. Tono positivo y directo. Menciona las tareas más importantes.
Si hay tareas vencidas, menciónalas brevemente.
        """.trimIndent()

        val tasksSummary = todayTasks.joinToString("\n") { "- ${it.title} (${it.priority.name})" }
        val prompt = "Mis tareas de hoy:\n$tasksSummary\n\nGenera mi resumen del día."

        val response = api.sendMessage(
            apiKey = apiKey,
            request = AnthropicRequest(
                system = systemPrompt,
                messages = listOf(AnthropicMessage("user", prompt))
            )
        )
        response.content.firstOrNull()?.text ?: "¡Buen día! Tienes ${todayTasks.size} tareas pendientes."
    }

    suspend fun chat(
        history: List<ChatMessage>,
        tasks: List<Task>,
        userMessage: String
    ): Result<String> = runCatching {
        val apiKey = getApiKey()
        check(apiKey.isNotBlank()) { "API Key no configurada" }
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val pendingTasks = tasks.filter { !it.completed }
        val taskContext = pendingTasks.joinToString("\n") { task ->
            "- ${task.title} | ${task.priority.name} | ${task.eisenhower.name} | ${task.dueDate ?: "sin fecha"}"
        }

        val systemPrompt = """
Eres el asistente personal de TaskAI. Fecha actual: $today.
Hablas en español mexicano natural, eres amigable y conciso.
Puedes consultar, crear y priorizar tareas. Si el usuario pide crear una tarea,
responde con el formato JSON: {"action":"create_task","title":"...", "priority":"...","eisenhower":"..."}.

Tareas pendientes del usuario:
$taskContext
        """.trimIndent()

        val messages = buildList {
            history.takeLast(10).forEach { msg ->
                if (msg.role == ChatRole.USER || msg.role == ChatRole.ASSISTANT) {
                    add(AnthropicMessage(
                        role = if (msg.role == ChatRole.USER) "user" else "assistant",
                        content = msg.content
                    ))
                }
            }
            add(AnthropicMessage("user", userMessage))
        }

        val response = api.sendMessage(
            apiKey = apiKey,
            request = AnthropicRequest(
                system = systemPrompt,
                messages = messages,
                maxTokens = 500
            )
        )
        response.content.firstOrNull()?.text ?: "Lo siento, no pude procesar tu solicitud."
    }

    fun parsedTaskToTask(parsed: ParsedTask): Task {
        val dueDate = if (parsed.dueDate.isNotBlank())
            runCatching { LocalDate.parse(parsed.dueDate) }.getOrNull()
        else null
        val dueTime = if (parsed.dueTime.isNotBlank())
            runCatching { LocalTime.parse(parsed.dueTime) }.getOrNull()
        else null
        val priority = when (parsed.priority.lowercase()) {
            "alta" -> Priority.ALTA
            "baja" -> Priority.BAJA
            else -> Priority.MEDIA
        }
        val eisenhower = when (parsed.eisenhower.lowercase()) {
            "do" -> EisenhowerQuad.DO
            "delegate" -> EisenhowerQuad.DELEGATE
            "eliminate" -> EisenhowerQuad.ELIMINATE
            else -> EisenhowerQuad.SCHEDULE
        }
        return Task(
            id = java.util.UUID.randomUUID().toString(),
            title = parsed.title,
            listId = parsed.listId.ifBlank { "inbox" },
            priority = priority,
            eisenhower = eisenhower,
            dueDate = dueDate,
            dueTime = dueTime,
            tags = parsed.tags
        )
    }
}
