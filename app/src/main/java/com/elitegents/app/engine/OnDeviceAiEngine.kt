package com.elitegents.app.engine

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class OnDeviceAiEngine(private val context: Context) {

    @Volatile
    private var llmInference: LlmInference? = null

    @Volatile
    private var loadedModelPath: String? = null

    val isExternalModelLoaded: Boolean
        get() = llmInference != null

    val activeEngineLabel: String
        get() = loadedModelPath?.let { File(it).name } ?: "Built-in Offline Planner"

    suspend fun loadModel(modelPath: String?): Result<String> = withContext(Dispatchers.IO) {
        unloadModel()
        if (modelPath.isNullOrBlank()) {
            return@withContext Result.success("Built-in Offline Planner")
        }
        val file = File(modelPath)
        if (!file.exists()) {
            return@withContext Result.failure(IllegalStateException("Model file not found: $modelPath"))
        }
        val ext = file.extension.lowercase()
        if (ext !in setOf("task", "bin")) {
            // Keep metadata selected while informing the user that GGUF requires a llama.cpp runtime library.
            loadedModelPath = null
            return@withContext Result.failure(
                IllegalStateException("'.$ext' models are stored locally. MediaPipe Tasks GenAI runs .task and .bin models directly on-device.")
            )
        }

        runCatching {
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(file.absolutePath)
                .setMaxTokens(512)
                .setTemperature(0.4f)
                .build()
            llmInference = LlmInference.createFromOptions(context, options)
            loadedModelPath = file.absolutePath
            file.name
        }
    }

    fun unloadModel() {
        runCatching { llmInference?.close() }
        llmInference = null
        loadedModelPath = null
    }

    suspend fun generateResponse(
        systemPrompt: String,
        memoryContext: String,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val inference = llmInference
        if (inference != null) {
            val prompt = buildString {
                appendLine("<system>")
                appendLine(systemPrompt)
                if (memoryContext.isNotBlank()) {
                    appendLine("Agent memory:")
                    appendLine(memoryContext)
                }
                appendLine("</system>")
                appendLine("User: $userPrompt")
                append("Assistant:")
            }
            val result = runCatching { inference.generateResponse(prompt) }.getOrNull()
            if (!result.isNullOrBlank()) {
                return@withContext result.trim()
            }
        }
        buildOfflineFallbackSummary(userPrompt)
    }

    private fun buildOfflineFallbackSummary(userPrompt: String): String {
        return "Processed offline with Elitegents local planner for: \"$userPrompt\". " +
            "Import a MediaPipe .task or .bin model in Settings to enable full generative on-device reasoning."
    }
}
