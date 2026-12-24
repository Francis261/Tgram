package com.example.data.ai

import android.util.Log
import com.example.domain.model.AiToolKind
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

const val FIREBASE_AI_NOTICE =
    "Generated with Gemini via Firebase AI Logic (protected by App Check, no API key required)."

data class AiResponse(
    val tool: AiToolKind,
    val output: String,
    val isPlaceholderPreview: Boolean = false,
    val notice: String = FIREBASE_AI_NOTICE,
)

interface AiRepository {
    suspend fun runTool(
        tool: AiToolKind,
        input: String,
        targetLanguage: String = "English",
    ): AiResponse

    fun streamTool(
        tool: AiToolKind,
        input: String,
        targetLanguage: String = "English",
    ): Flow<String> = flow {
        emit(runTool(tool, input, targetLanguage).output)
    }
}

/**
 * Production Gemini integration via Firebase AI Logic (`Firebase.ai`).
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) as primary and fails over cleanly
 * to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) on transient errors or timeouts.
 * Surfaces real errors transparently without swallowing failures or mocking outputs.
 */
class FirebaseAiRepository : AiRepository {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun buildPrompt(tool: AiToolKind, input: String, targetLanguage: String): String {
        val text = input.trim().ifBlank { "No text provided." }
        return when (tool) {
            AiToolKind.SUMMARIZE_CHAT ->
                "Summarize the following messaging conversation clearly into 3 to 5 concise bullet points with key decisions and action items:\n\n$text"
            AiToolKind.TRANSLATE ->
                "Translate the following text cleanly and naturally into $targetLanguage. Return only the translation:\n\n$text"
            AiToolKind.SUGGEST_REPLIES ->
                "Provide 3 concise, natural, distinct quick-reply suggestions (numbered 1-3) for this message:\n\n$text"
            AiToolKind.WRITE_ASSIST ->
                "Rewrite the following draft message to be clearer, polished, and concise while preserving its meaning:\n\n$text"
            AiToolKind.CHANNEL_DIGEST ->
                "Create a crisp, scannable digest summarizing the main takeaways from these channel posts:\n\n$text"
            AiToolKind.KNOWLEDGE_QUERY ->
                "Answer this question concisely and helpfully based on the provided notes/excerpt:\n\n$text"
        }
    }

    override fun streamTool(
        tool: AiToolKind,
        input: String,
        targetLanguage: String,
    ): Flow<String> = flow {
        val prompt = buildPrompt(tool, input, targetLanguage)
        val emittedAny = booleanArrayOf(false)

        suspend fun collectStream(model: GenerativeModel) {
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    emittedAny[0] = true
                    emit(delta)
                }
            }
        }

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) { collectStream(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAny[0]) {
                Log.w(TAG, "Primary stream timed out after partial output", e)
                return@flow
            }
            Log.w(TAG, "Primary stream timed out before first chunk; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAny[0] || !isTransientAiFailure(e)) {
                Log.e(TAG, "Firebase AI stream failed", e)
                throw e
            }
            Log.w(TAG, "Primary stream hit transient error before first chunk; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallbackModel) }
        }

        if (!emittedAny[0]) {
            throw IllegalStateException("Model returned an empty response.")
        }
    }

    override suspend fun runTool(
        tool: AiToolKind,
        input: String,
        targetLanguage: String,
    ): AiResponse {
        val prompt = buildPrompt(tool, input, targetLanguage)
        val fullText = try {
            runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini request timed out after fallback attempt", e)
            throw IllegalStateException("AI generation timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            throw e
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
        return AiResponse(tool = tool, output = fullText)
    }
}
