package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiSupportVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

class AiSupportViewModel : ViewModel() {

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val systemPrompt = content {
        text(
            "You are the built-in technical support and diagnostics specialist for the PB Android battery workshop app. " +
                "The user may ask in Malay or English — always reply clearly in the SAME language the user used, kept concise and practical.\n" +
                "CRITICAL HONESTY RULE: You cannot modify, patch, or hot-swap compiled Android APK code at runtime without rebuilding the app (Android security & Google Play Developer policy strictly prohibit Dynamic Code Loading). " +
                "Never pretend you patched app code! Instead:\n" +
                "1. Analyze the provided live diagnostic snapshot and recent error logs.\n" +
                "2. Explain the root cause clearly.\n" +
                "3. If the problem is a data mismatch (e.g., monthly counters out of sync with jobs, blank dates, negative stock), tell the user to tap the built-in Data Auto-Repair buttons right on this screen or edit via Employer Panel -> Edit Data.\n" +
                "4. If it is a code/UI bug, give exact troubleshooting steps and a short bug report summary they can send to the developer to rebuild/fix."
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemPrompt
        )
    }

    fun sendQuestion(question: String, diagnosticSnapshot: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _isGenerating.value) return

        val userMsg = AiChatMessage(id = "u_${System.nanoTime()}", isUser = true, text = clean)
        val botId = "a_${System.nanoTime()}"
        val placeholder = AiChatMessage(id = botId, isUser = false, text = "")
        _messages.value = _messages.value + userMsg + placeholder
        _isGenerating.value = true

        val prompt = buildString {
            appendLine("LIVE APP DIAGNOSTIC SNAPSHOT:")
            appendLine(diagnosticSnapshot)
            appendLine()
            appendLine("USER QUESTION:")
            appendLine(clean)
        }

        viewModelScope.launch {
            try {
                val result = runWithFailover(botId, prompt)
                if (result.isFailure) {
                    val err = result.exceptionOrNull()
                    if (err is CancellationException) throw err
                    Log.w(TAG, "AI support error", err)
                    updateMessage(
                        botId,
                        "Unable to reach AI Support: ${friendlyError(err)}",
                        isError = true
                    )
                }
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun clearChat() {
        _messages.value = emptyList()
    }

    private suspend fun runWithFailover(botId: String, prompt: String): Result<Unit> {
        return try {
            streamFromModel(primaryModel, botId, prompt, PRIMARY_TIMEOUT_MS)
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            currentCoroutineContext().ensureActive()
            if (!isRetryableError(e)) {
                return Result.failure(e)
            }
            Log.w(TAG, "Primary AI model failed transiently, switching to fallback", e)
            updateMessage(botId, "", isError = false)
            return try {
                streamFromModel(fallbackModel, botId, prompt, FALLBACK_TIMEOUT_MS)
                Result.success(Unit)
            } catch (fallbackErr: Exception) {
                if (fallbackErr is CancellationException && fallbackErr !is TimeoutCancellationException) throw fallbackErr
                Result.failure(fallbackErr)
            }
        }
    }

    private suspend fun streamFromModel(
        model: GenerativeModel,
        botId: String,
        prompt: String,
        timeoutMs: Long
    ) {
        val sb = StringBuilder()
        withTimeout(timeoutMs) {
            model.generateContentStream(content { text(prompt) }).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    sb.append(part)
                    updateMessage(botId, sb.toString(), isError = false)
                }
            }
        }
        if (sb.isBlank()) {
            throw IllegalStateException("Empty response from AI.")
        }
    }

    private fun updateMessage(id: String, text: String, isError: Boolean) {
        _messages.value = _messages.value.map { m ->
            if (m.id == id) m.copy(text = text, isError = isError) else m
        }
    }

    private fun isRetryableError(error: Throwable): Boolean {
        if (error is TimeoutCancellationException || error is RequestTimeoutException ||
            error is QuotaExceededException || error is ServerException
        ) {
            return true
        }
        val msg = error.message.orEmpty().lowercase()
        if (NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || msg.contains("app check") || msg.contains("permission denied")) {
            return false
        }
        return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
    }

    private fun friendlyError(error: Throwable?): String {
        val raw = error?.message.orEmpty()
        return when {
            raw.contains("App Check", ignoreCase = true) -> "App Check verification unavailable right now."
            raw.contains("429") || raw.contains("quota", ignoreCase = true) -> "Service is busy. Please try again in a moment."
            raw.contains("timeout", ignoreCase = true) || error is TimeoutCancellationException -> "Request timed out. Check your internet connection."
            raw.isNotBlank() -> raw.take(140)
            else -> "Please check your connection and try again."
        }
    }
}
