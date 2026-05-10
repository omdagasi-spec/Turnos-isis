package com.personal.taskai.features.ai.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.google.gson.Gson
import com.personal.taskai.core.utils.PreferencesKeys
import com.personal.taskai.features.tasks.domain.EisenhowerQuad
import com.personal.taskai.features.tasks.domain.Priority
import com.personal.taskai.features.tasks.domain.Task
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val llm: LocalLlmInference,
    private val dataStore: DataStore<Preferences>,
    private val gson: Gson
) {
    val modelPath = dataStore.data.map { it[PreferencesKeys.MODEL_PATH] ?: "" }

    suspend fun getModelPath(): String = modelPath.first()

    suspend fun saveModelPath(path: String) {
        dataStore.edit { it[PreferencesKeys.MODEL_PATH] = path }
    }

    suspend fun ensureLoaded(): Result<Unit> {
        val path = getModelPath()
        if (path.isBlank()) return Result.failure(IllegalStateException("Ruta del modelo no configurada. Ve a Ajustes."))
        return llm.load(path)
    }

    suspend fun parseTask(text: String): Result<ParsedTask> = runCatching {
        ensureLoaded().getOrThrow()
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val prompt = buildGemmaPrompt(
            system = """Eres un parser de tareas. Fecha actual: $today. Idioma: español mexicano.
Responde ÚNICAMENTE con JSON válido. Sin texto extra, sin markdown.
Campos: title(str), dueDate("YYYY-MM-DD" o ""), dueTime("HH:MM" o ""),
priority("alta"|"media"|"baja"), eisenhower("do"|"schedule"|"delegate"|"eliminate"),
listId("work"|"personal"|"inbox"|"health"), tags(array de strings).
do=urgente+importante, schedule=no_urgente+importante, delegate=urgente+no_importante, eliminate=no_urgente+no_importante.
Ejemplo entrada: "junta con el cliente mañana a las 4pm es urgente"
Ejemplo salida: {"title":"Junta con el cliente","dueDate":"${today}","dueTime":"16:00","priority":"alta","eisenhower":"do","listId":"work","tags":[]}""",
            userMessage = text
        )
        val raw = llm.generate(prompt)
        extractJson(raw)?.let { json ->
            gson.fromJson(json, ParsedTask::class.java)
        } ?: ParsedTask(title = text.take(60).trim())
    }

    suspend fun generateDailySummary(tasks: List<Task>): Result<String> = runCatching {
        ensureLoaded().getOrThrow()
        val pending = tasks.filter { !it.completed }
        val taskList = pending.take(8).joinToString("\n") { "- ${it.title} (${it.priority.name})" }
        val prompt = buildGemmaPrompt(
            system = "Eres un asistente personal motivador. Responde en español mexicano. Máximo 3 oraciones, tono positivo y directo.",
            userMessage = "Mis tareas de hoy:\n${taskList.ifBlank { "(Sin tareas)" }}\n\nGenera mi resumen del día en 2-3 oraciones."
        )
        llm.generate(prompt).let { response ->
            if (response.isBlank()) "¡Hoy tienes ${pending.size} tarea(s) pendiente(s). ¡Vamos a por ello!" else response
        }
    }

    suspend fun chat(
        history: List<ChatMessage>,
        tasks: List<Task>,
        userMessage: String
    ): Result<String> = runCatching {
        ensureLoaded().getOrThrow()
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val pending = tasks.filter { !it.completed }
        val taskContext = pending.take(15).joinToString("\n") {
            "- ${it.title} | ${it.priority.name} | ${it.eisenhower.name}" +
                    (it.dueDate?.let { d -> " | $d" } ?: "")
        }
        val systemContext = """Eres el asistente personal de TaskAI. Fecha: $today.
Hablas en español mexicano natural, eres amigable y conciso (máx 3 párrafos).
Tareas pendientes del usuario:
${taskContext.ifBlank { "(Sin tareas pendientes)" }}"""

        val prompt = buildMultiTurnGemmaPrompt(
            systemContext = systemContext,
            history = history.takeLast(6),
            userMessage = userMessage
        )
        llm.generate(prompt).let { r ->
            if (r.isBlank()) "Lo siento, no pude procesar tu solicitud." else r
        }
    }

    fun parsedTaskToTask(parsed: ParsedTask): Task {
        val dueDate = parsed.dueDate.takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val dueTime = parsed.dueTime.takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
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
            title = parsed.title.ifBlank { "Nueva tarea" },
            listId = parsed.listId.ifBlank { "inbox" },
            priority = priority,
            eisenhower = eisenhower,
            dueDate = dueDate,
            dueTime = dueTime,
            tags = parsed.tags
        )
    }

    // Gemma instruct prompt format
    private fun buildGemmaPrompt(system: String, userMessage: String): String =
        "<start_of_turn>user\n$system\n\n$userMessage<end_of_turn>\n<start_of_turn>model\n"

    private fun buildMultiTurnGemmaPrompt(
        systemContext: String,
        history: List<ChatMessage>,
        userMessage: String
    ): String {
        val sb = StringBuilder()
        // Inject system context into the first user turn
        var firstTurn = true
        for (msg in history) {
            when (msg.role) {
                ChatRole.USER -> {
                    val content = if (firstTurn) "$systemContext\n\n${msg.content}" else msg.content
                    sb.append("<start_of_turn>user\n$content<end_of_turn>\n")
                    firstTurn = false
                }
                ChatRole.ASSISTANT -> sb.append("<start_of_turn>model\n${msg.content}<end_of_turn>\n")
                else -> {}
            }
        }
        val finalUserContent = if (firstTurn) "$systemContext\n\n$userMessage" else userMessage
        sb.append("<start_of_turn>user\n$finalUserContent<end_of_turn>\n<start_of_turn>model\n")
        return sb.toString()
    }

    // Extracts the first JSON object from LLM output (handles markdown fences etc.)
    private fun extractJson(raw: String): String? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start == -1 || end == -1 || end <= start) return null
        return try {
            val candidate = raw.substring(start, end + 1)
            JSONObject(candidate) // validate
            candidate
        } catch (e: Exception) {
            null
        }
    }
}
