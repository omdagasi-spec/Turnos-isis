package com.personal.taskai.features.ai.data

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

@Singleton
class LocalLlmInference @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var llm: LlmInference? = null
    private var loadedPath: String = ""

    val isLoaded: Boolean get() = llm != null

    suspend fun load(modelPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (llm != null && loadedPath == modelPath) return@runCatching
            llm?.close()
            llm = null

            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelPath)
                .setMaxTokens(512)
                .setTopK(40)
                .setTemperature(0.8f)
                .setRandomSeed(42)
                .build()

            llm = LlmInference.createFromOptions(context, options)
            loadedPath = modelPath
        }
    }

    suspend fun generate(prompt: String): String = suspendCoroutine { cont ->
        val inference = llm
        if (inference == null) {
            cont.resumeWithException(IllegalStateException("Modelo no cargado. Configura la ruta en Ajustes."))
            return@suspendCoroutine
        }
        val sb = StringBuilder()
        try {
            inference.generateResponseAsync(prompt) { partial, done ->
                if (partial != null) sb.append(partial)
                if (done) cont.resumeWith(Result.success(sb.toString().trim()))
            }
        } catch (e: Exception) {
            cont.resumeWithException(e)
        }
    }

    fun unload() {
        llm?.close()
        llm = null
        loadedPath = ""
    }
}
