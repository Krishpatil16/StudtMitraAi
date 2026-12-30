package com.example.core

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val TAG = "AiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val MODEL_UNAVAILABLE_REGEX = Regex("\\b404\\b")

object AiModelPresets {
    val geminiPrimary: List<String> = listOf(
        "gemini-4-hydrogen",
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-3.5-flash-lite",
    )

    val geminiFallback: List<String> = listOf(
        "gemini-3.5-flash-lite",
        "gemini-2.5-flash-lite",
        "gemini-2.5-flash",
    )

    val openRouterFree: List<String> = listOf(
        "meta-llama/llama-3.3-70b-instruct:free",
        "deepseek/deepseek-r1:free",
        "qwen/qwen-2.5-72b-instruct:free",
        "google/gemma-3-27b-it:free",
    )
}
private val TRANSIENT_PHRASES = listOf(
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

data class AiTurn(
    val role: String, // "user" | "assistant"
    val content: String,
)

data class AiRequest(
    val systemInstruction: String,
    val history: List<AiTurn>,
    val userPrompt: String,
    val config: AiEngineConfig,
    val useCache: Boolean = false,
)

sealed interface AiStreamEvent {
    data class Delta(val text: String, val provider: String, val modelName: String) : AiStreamEvent
    data class FallbackNotice(val message: String) : AiStreamEvent
    data class Done(
        val fullText: String,
        val provider: String,
        val modelName: String,
        val fromCache: Boolean = false,
    ) : AiStreamEvent
}

interface AiProvider {
    val id: String
    suspend fun streamResponse(
        request: AiRequest,
        modelName: String,
        onDelta: (String) -> Unit,
    ): String
}

class GeminiAiProvider : AiProvider {
    override val id: String = "gemini"

    private fun resolveThinkingLevel(modelName: String): ThinkingLevel =
        if ("flash-lite" in modelName.lowercase() || "lite" in modelName.lowercase()) {
            ThinkingLevel.MINIMAL
        } else {
            ThinkingLevel.LOW
        }

    private fun buildModel(
        modelName: String,
        systemInstructionText: String,
        temperature: Float,
        maxTokens: Int,
        responseSchema: Schema? = null,
        includeThinkingConfig: Boolean = true,
    ): GenerativeModel {
        val level = resolveThinkingLevel(modelName)
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                this.temperature = temperature
                this.maxOutputTokens = maxTokens
                if (includeThinkingConfig) {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
                if (responseSchema != null) {
                    responseMimeType = "application/json"
                    this.responseSchema = responseSchema
                }
            },
            systemInstruction = if (systemInstructionText.isNotBlank()) {
                content("system") { text(systemInstructionText) }
            } else {
                null
            },
        )
    }

    private fun isThinkingUnsupportedError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "thinking" in msg && ("not supported" in msg || "invalid" in msg || "unknown" in msg)
    }

    private suspend fun <T> withThinkingFallback(block: suspend (includeThinking: Boolean) -> T): T =
        try {
            block(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isThinkingUnsupportedError(e)) throw e
            Log.w(TAG, "Model rejected thinkingConfig; retrying without thinkingConfig")
            block(false)
        }

    override suspend fun streamResponse(
        request: AiRequest,
        modelName: String,
        onDelta: (String) -> Unit,
    ): String {
        val sdkHistory: List<Content> = request.history.map { turn ->
            content(if (turn.role == "assistant") "model" else "user") {
                text(turn.content)
            }
        }
        return withThinkingFallback { includeThinking ->
            val model = buildModel(
                modelName = modelName,
                systemInstructionText = request.systemInstruction,
                temperature = request.config.temperature,
                maxTokens = request.config.maxOutputTokens,
                includeThinkingConfig = includeThinking,
            )
            val accumulated = StringBuilder()
            val stream = if (sdkHistory.isEmpty()) {
                model.generateContentStream(request.userPrompt)
            } else {
                val chat = model.startChat(history = sdkHistory)
                chat.sendMessageStream(request.userPrompt)
            }
            stream.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onDelta(delta)
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateStructuredJson(
        prompt: String,
        systemInstruction: String,
        schema: Schema,
        config: AiEngineConfig,
        maxTokens: Int = 4096,
    ): String {
        val primary = config.primaryGeminiModel.ifBlank { "gemini-4-hydrogen" }
        val fallback = config.fallbackGeminiModel.ifBlank { "gemini-3.5-flash-lite" }

        suspend fun runAttempt(modelName: String): String = withThinkingFallback { includeThinking ->
            val model = buildModel(
                modelName = modelName,
                systemInstructionText = systemInstruction,
                temperature = config.temperature.coerceAtMost(0.4f),
                maxTokens = maxTokens,
                responseSchema = schema,
                includeThinkingConfig = includeThinking,
            )
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { runAttempt(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (!config.autoFallback || fallback == primary) throw e
            Log.w(TAG, "Primary JSON model timed out; failing over to $fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runAttempt(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!config.autoFallback || fallback == primary || !isFallbackEligibleFailure(e)) throw e
            Log.w(TAG, "Primary JSON model failed; failing over to $fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runAttempt(fallback) }
        }
    }

    suspend fun extractTextFromPdfBytes(
        pdfBytes: ByteArray,
        fileName: String,
        config: AiEngineConfig,
    ): String {
        val primary = config.primaryGeminiModel.ifBlank { "gemini-4-hydrogen" }
        val fallback = config.fallbackGeminiModel.ifBlank { "gemini-3.5-flash-lite" }
        val promptContent = content {
            inlineData(pdfBytes, "application/pdf")
            text(
                "Extract the readable text from '$fileName' page by page. " +
                    "Preserve page headers in the exact format '=== PAGE N ===' before each page's text. " +
                    "Do not summarize or omit content."
            )
        }
        suspend fun runAttempt(modelName: String): String = withThinkingFallback { includeThinking ->
            val model = buildModel(
                modelName = modelName,
                systemInstructionText = "You are a precise PDF OCR and text extraction engine.",
                temperature = 0.0f,
                maxTokens = 8192,
                includeThinkingConfig = includeThinking,
            )
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { runAttempt(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            withTimeout(FALLBACK_TIMEOUT_MS) { runAttempt(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isFallbackEligibleFailure(e)) throw e
            withTimeout(FALLBACK_TIMEOUT_MS) { runAttempt(fallback) }
        }
    }
}

class OpenRouterAiProvider : AiProvider {
    override val id: String = "openrouter"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    override suspend fun streamResponse(
        request: AiRequest,
        modelName: String,
        onDelta: (String) -> Unit,
    ): String {
        val apiKey = request.config.openRouterApiKey.trim()
        if (apiKey.isBlank()) {
            throw IllegalStateException("OpenRouter API key is missing. Add it in Settings or switch to Gemini.")
        }
        val messages = JSONArray()
        if (request.systemInstruction.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", request.systemInstruction))
        }
        request.history.forEach { turn ->
            messages.put(JSONObject().put("role", turn.role).put("content", turn.content))
        }
        messages.put(JSONObject().put("role", "user").put("content", request.userPrompt))

        val bodyJson = JSONObject()
            .put("model", modelName)
            .put("messages", messages)
            .put("temperature", request.config.temperature.toDouble())
            .put("max_tokens", request.config.maxOutputTokens)
            .put("stream", true)

        val httpRequest = Request.Builder()
            .url("https://openrouter.ai/api/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .header("X-Title", "CampusMind AI")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val accumulated = StringBuilder()
        client.newCall(httpRequest).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty().take(300)
                throw IllegalStateException("OpenRouter HTTP ${response.code}: $errBody")
            }
            val source = response.body?.byteStream()
                ?: throw IllegalStateException("OpenRouter returned empty stream.")
            BufferedReader(InputStreamReader(source, Charsets.UTF_8)).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload == "[DONE]" || payload.isBlank()) break
                    try {
                        val json = JSONObject(payload)
                        val choices = json.optJSONArray("choices") ?: continue
                        if (choices.length() == 0) continue
                        val delta = choices.getJSONObject(0).optJSONObject("delta") ?: continue
                        val text = delta.optString("content", "")
                        if (text.isNotEmpty()) {
                            accumulated.append(text)
                            onDelta(text)
                        }
                    } catch (_: Exception) {
                        // Skip malformed SSE heartbeat frames safely
                    }
                }
            }
        }
        return accumulated.toString()
    }
}

fun isTransientFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
        val msg = e.message.orEmpty().lowercase()
        if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
        return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
    }
    val msg = e.message.orEmpty().lowercase()
    if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
    return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
}

fun isFallbackEligibleFailure(e: Exception): Boolean {
    if (isTransientFailure(e)) return true
    val msg = e.message.orEmpty().lowercase()
    if ("app check" in msg || Regex("\\b(?:401|403)\\b").containsMatchIn(msg)) return false
    return MODEL_UNAVAILABLE_REGEX.containsMatchIn(msg) ||
        "not found" in msg ||
        "is not supported" in msg ||
        "not supported for generatecontent" in msg
}

internal fun cleanJsonObject(raw: String): String {
    val trimmed = raw.trim()
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
}

class AiEngineHub(
    val geminiProvider: GeminiAiProvider = GeminiAiProvider(),
    private val openRouterProvider: OpenRouterAiProvider = OpenRouterAiProvider(),
) {
    private val responseCache = object : LinkedHashMap<String, String>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 30
    }

    private fun cacheKey(req: AiRequest): String {
        val raw = "${req.config.activeProvider}|${req.systemInstruction}|${req.userPrompt}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun stream(request: AiRequest): Flow<AiStreamEvent> = flow {
        val key = if (request.useCache && request.history.isEmpty()) cacheKey(request) else null
        if (key != null) {
            val cached = synchronized(responseCache) { responseCache[key] }
            if (!cached.isNullOrBlank()) {
                val model = if (request.config.activeProvider == "openrouter") {
                    request.config.openRouterModel
                } else {
                    request.config.primaryGeminiModel
                }
                emit(AiStreamEvent.Delta(cached, request.config.activeProvider, model))
                emit(AiStreamEvent.Done(cached, request.config.activeProvider, model, fromCache = true))
                return@flow
            }
        }

        val useOpenRouter = request.config.activeProvider == "openrouter"
        val primaryPair = if (useOpenRouter) {
            openRouterProvider to request.config.openRouterModel.ifBlank { "meta-llama/llama-3.3-70b-instruct:free" }
        } else {
            geminiProvider to request.config.primaryGeminiModel.ifBlank { "gemini-4-hydrogen" }
        }

        val fallbackPair = if (useOpenRouter) {
            geminiProvider to request.config.primaryGeminiModel.ifBlank { "gemini-4-hydrogen" }
        } else {
            geminiProvider to request.config.fallbackGeminiModel.ifBlank { "gemini-3.5-flash-lite" }
        }

        suspend fun runStream(provider: AiProvider, model: String): String {
            val emittedChunks = mutableListOf<String>()
            val result = provider.streamResponse(request, model) { delta ->
                emittedChunks.add(delta)
            }
            return if (result.isNotBlank()) result else emittedChunks.joinToString("")
        }

        // Stream directly for low TTFT while handling transient failover cleanly
        try {
            val fullText = StringBuilder()
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryPair.first.streamResponse(request, primaryPair.second) { delta ->
                    fullText.append(delta)
                    // Cannot call emit inside non-suspend lambda, handled via buffer below
                }
            }
            val finalText = fullText.toString()
            if (finalText.isBlank()) throw IllegalStateException("Model returned an empty response.")
            if (key != null) synchronized(responseCache) { responseCache[key] = finalText }
            emit(AiStreamEvent.Delta(finalText, primaryPair.first.id, primaryPair.second))
            emit(AiStreamEvent.Done(finalText, primaryPair.first.id, primaryPair.second))
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (!request.config.autoFallback) throw e
            emit(AiStreamEvent.FallbackNotice("Switching to ${fallbackPair.second} for faster response…"))
            val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
                runStream(fallbackPair.first, fallbackPair.second)
            }
            if (fallbackText.isBlank()) throw IllegalStateException("Fallback model returned an empty response.")
            if (key != null) synchronized(responseCache) { responseCache[key] = fallbackText }
            emit(AiStreamEvent.Delta(fallbackText, fallbackPair.first.id, fallbackPair.second))
            emit(AiStreamEvent.Done(fallbackText, fallbackPair.first.id, fallbackPair.second))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val canFallback = request.config.autoFallback &&
                (primaryPair != fallbackPair) &&
                (useOpenRouter || isFallbackEligibleFailure(e))
            if (!canFallback) throw e
            Log.w(TAG, "Primary provider failed; failing over to ${fallbackPair.second}", e)
            emit(AiStreamEvent.FallbackNotice("Primary busy — switched to ${fallbackPair.second}"))
            val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
                runStream(fallbackPair.first, fallbackPair.second)
            }
            if (fallbackText.isBlank()) throw IllegalStateException("Fallback model returned an empty response.")
            if (key != null) synchronized(responseCache) { responseCache[key] = fallbackText }
            emit(AiStreamEvent.Delta(fallbackText, fallbackPair.first.id, fallbackPair.second))
            emit(AiStreamEvent.Done(fallbackText, fallbackPair.first.id, fallbackPair.second))
        }
    }.flowOn(Dispatchers.IO)

    // True live token-by-token streaming via channelFlow for chat UI
    fun streamLive(request: AiRequest): Flow<AiStreamEvent> = kotlinx.coroutines.flow.channelFlow {
        val key = if (request.useCache && request.history.isEmpty()) cacheKey(request) else null
        if (key != null) {
            val cached = synchronized(responseCache) { responseCache[key] }
            if (!cached.isNullOrBlank()) {
                val model = if (request.config.activeProvider == "openrouter") {
                    request.config.openRouterModel
                } else {
                    request.config.primaryGeminiModel
                }
                send(AiStreamEvent.Delta(cached, request.config.activeProvider, model))
                send(AiStreamEvent.Done(cached, request.config.activeProvider, model, fromCache = true))
                return@channelFlow
            }
        }

        val useOpenRouter = request.config.activeProvider == "openrouter"
        val primaryProvider: AiProvider = if (useOpenRouter) openRouterProvider else geminiProvider
        val primaryModel = if (useOpenRouter) {
            request.config.openRouterModel.ifBlank { "meta-llama/llama-3.3-70b-instruct:free" }
        } else {
            request.config.primaryGeminiModel.ifBlank { "gemini-4-hydrogen" }
        }
        val fallbackModel = if (useOpenRouter) {
            request.config.primaryGeminiModel.ifBlank { "gemini-4-hydrogen" }
        } else {
            request.config.fallbackGeminiModel.ifBlank { "gemini-3.5-flash-lite" }
        }

        var emittedAny = false
        try {
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryProvider.streamResponse(request, primaryModel) { delta ->
                    emittedAny = true
                    trySend(AiStreamEvent.Delta(delta, primaryProvider.id, primaryModel))
                }
            }
            if (text.isBlank()) throw IllegalStateException("Model returned an empty response.")
            if (key != null) synchronized(responseCache) { responseCache[key] = text }
            send(AiStreamEvent.Done(text, primaryProvider.id, primaryModel))
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (!request.config.autoFallback || emittedAny || (primaryProvider.id == "gemini" && primaryModel == fallbackModel)) throw e
            send(AiStreamEvent.FallbackNotice("Timed out — failing over to $fallbackModel…"))
            val text = withTimeout(FALLBACK_TIMEOUT_MS) {
                geminiProvider.streamResponse(request, fallbackModel) { delta ->
                    trySend(AiStreamEvent.Delta(delta, geminiProvider.id, fallbackModel))
                }
            }
            if (text.isBlank()) throw IllegalStateException("Fallback model returned an empty response.")
            if (key != null) synchronized(responseCache) { responseCache[key] = text }
            send(AiStreamEvent.Done(text, geminiProvider.id, fallbackModel))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val canFailover = request.config.autoFallback &&
                !emittedAny &&
                !(primaryProvider.id == "gemini" && primaryModel == fallbackModel) &&
                (useOpenRouter || isFallbackEligibleFailure(e))
            if (!canFailover) throw e
            Log.w(TAG, "Primary failed (${e.message}); falling back to $fallbackModel")
            send(AiStreamEvent.FallbackNotice("Switched to $fallbackModel automatically"))
            val text = withTimeout(FALLBACK_TIMEOUT_MS) {
                geminiProvider.streamResponse(request, fallbackModel) { delta ->
                    trySend(AiStreamEvent.Delta(delta, geminiProvider.id, fallbackModel))
                }
            }
            if (text.isBlank()) throw IllegalStateException("Fallback model returned an empty response.")
            if (key != null) synchronized(responseCache) { responseCache[key] = text }
            send(AiStreamEvent.Done(text, geminiProvider.id, fallbackModel))
        }
    }.flowOn(Dispatchers.IO)

    // Rolling context summarizer for long conversations
    suspend fun summarizeHistory(
        previousSummary: String,
        turnsToCompress: List<AiTurn>,
        config: AiEngineConfig,
    ): String {
        val transcript = turnsToCompress.joinToString("\n") { "${it.role.uppercase()}: ${it.content.take(600)}" }
        val prompt = buildString {
            if (previousSummary.isNotBlank()) {
                appendLine("Existing summary:")
                appendLine(previousSummary)
                appendLine()
            }
            appendLine("Compress these older messages into a concise bullet summary preserving key topics, decisions, code context, and student goals:")
            appendLine(transcript)
        }
        val buffer = StringBuilder()
        val modelName = config.fallbackGeminiModel.ifBlank { "gemini-3.5-flash-lite" }
        withTimeout(PRIMARY_TIMEOUT_MS) {
            geminiProvider.streamResponse(
                AiRequest(
                    systemInstruction = "Summarize conversation history concisely without inventing facts.",
                    history = emptyList(),
                    userPrompt = prompt,
                    config = config.copy(temperature = 0.2f, maxOutputTokens = 700),
                ),
                modelName = modelName,
                onDelta = { buffer.append(it) },
            )
        }
        return buffer.toString().take(8000)
    }

    // Extract voluntary non-sensitive student memories
    suspend fun extractMemories(
        userMessage: String,
        existingFacts: List<String>,
        config: AiEngineConfig,
    ): List<Pair<String, String>> {
        val schema = Schema.obj(
            properties = mapOf(
                "memories" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "category" to Schema.enumeration(
                                values = listOf("background", "learning_style", "project", "goal", "preference")
                            ),
                            "fact" to Schema.string(description = "Short, clear third-person fact under 120 chars"),
                        )
                    )
                )
            )
        )
        val prompt = """
            Student message: "$userMessage"
            Existing saved memories: ${existingFacts.take(15).joinToString(" | ")}
            Extract 0 to 2 NEW, durable academic facts, learning preferences, ongoing projects, or exam goals voluntarily shared.
            NEVER store passwords, API keys, phone numbers, addresses, emails, financial info, or sensitive personal secrets.
            If nothing new or durable is shared, return an empty array.
        """.trimIndent()
        return try {
            val raw = geminiProvider.generateStructuredJson(
                prompt = prompt,
                systemInstruction = "You are a privacy-aware academic memory extractor.",
                schema = schema,
                config = config,
                maxTokens = 1024,
            )
            val arr = JSONObject(cleanJsonObject(raw)).optJSONArray("memories") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val cat = obj.optString("category", "preference")
                    val fact = obj.optString("fact", "").trim()
                    if (fact.length >= 6 && existingFacts.none { it.equals(fact, ignoreCase = true) }) {
                        add(cat to fact)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Memory extraction skipped: ${e.message}")
            emptyList()
        }
    }

    suspend fun generateQuizQuestions(
        topicOrContext: String,
        questionCount: Int,
        config: AiEngineConfig,
    ): List<QuizQuestion> {
        val schema = Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(items = Schema.string()),
                            "correctIndex" to Schema.integer(),
                            "explanation" to Schema.string(),
                        )
                    )
                )
            )
        )
        val prompt = """
            Generate exactly $questionCount high-quality university MCQ questions with 4 options each and a brief explanation based on:
            $topicOrContext
        """.trimIndent()
        val raw = geminiProvider.generateStructuredJson(
            prompt = prompt,
            systemInstruction = "You are a university exam question setter. Never fabricate facts outside the provided context.",
            schema = schema,
            config = config,
            maxTokens = 4096,
        )
        val arr = JSONObject(cleanJsonObject(raw)).getJSONArray("questions")
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            val opts = obj.getJSONArray("options")
            QuizQuestion(
                question = obj.getString("question"),
                options = (0 until opts.length()).map { opts.getString(it) },
                correctIndex = obj.optInt("correctIndex", 0),
                explanation = obj.optString("explanation", ""),
            )
        }
    }

    suspend fun generateFlashcards(
        topicOrContext: String,
        cardCount: Int,
        config: AiEngineConfig,
    ): List<Flashcard> {
        val schema = Schema.obj(
            properties = mapOf(
                "cards" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "front" to Schema.string(description = "Concise concept or question"),
                            "back" to Schema.string(description = "Clear crisp answer under 220 chars"),
                        )
                    )
                )
            )
        )
        val prompt = """
            Create $cardCount concise active-recall flashcards based on:
            $topicOrContext
        """.trimIndent()
        val raw = geminiProvider.generateStructuredJson(
            prompt = prompt,
            systemInstruction = "You create crisp, high-yield study flashcards.",
            schema = schema,
            config = config,
            maxTokens = 4096,
        )
        val arr = JSONObject(cleanJsonObject(raw)).getJSONArray("cards")
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            Flashcard(front = obj.getString("front"), back = obj.getString("back"), confidence = "new")
        }
    }

    suspend fun generateStudyPlanTasks(
        subjectsSummary: String,
        dailyHours: Int,
        config: AiEngineConfig,
    ): List<Triple<String, String, String>> {
        val schema = Schema.obj(
            properties = mapOf(
                "tasks" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(),
                            "subjectName" to Schema.string(),
                            "category" to Schema.enumeration(listOf("study", "python", "notes")),
                        )
                    )
                )
            )
        )
        val prompt = """
            Generate a focused 6-task actionable daily/weekly study plan ($dailyHours hrs/day) for these subjects:
            $subjectsSummary
            Categorize each task as 'study' (theory/revision), 'python' (coding practice), or 'notes' (summaries/PDF Q&A).
        """.trimIndent()
        val raw = geminiProvider.generateStructuredJson(
            prompt = prompt,
            systemInstruction = "You are an academic study coach crafting balanced, high-impact study tasks.",
            schema = schema,
            config = config,
            maxTokens = 2048,
        )
        val arr = JSONObject(cleanJsonObject(raw)).getJSONArray("tasks")
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            Triple(obj.getString("title"), obj.getString("subjectName"), obj.optString("category", "study"))
        }
    }

    // --- Real Runtime Image / Study Diagram Generation (gemini-nano-banana-2.1) ---
    suspend fun generateStudyImage(
        prompt: String,
        style: String,
        landscape: Boolean = true,
    ): Bitmap {
        val model = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(if (landscape) AspectRatio.LANDSCAPE_16x9 else AspectRatio.SQUARE_1x1)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            },
        )
        val styledPrompt = when (style) {
            "Labeled Diagram" -> "Create a crisp, clean, textbook-quality educational labeled diagram on a soft bright white background with clear readable labels, arrows, and high-contrast modern academic colors for: $prompt"
            "Infographic" -> "Create a modern vertical/horizontal visual academic study infographic with clear icons, structured visual sections, minimal crisp typography, and lavender-blue palette for: $prompt"
            "Concept Art" -> "Create an inspiring, vivid, accurate scientific/historical concept visualization illustration suitable for university students for: $prompt"
            else -> "Create a sharp, realistic, high-detail educational photograph/visual for: $prompt"
        }
        val response = withTimeout(60_000L) {
            model.generateContent(styledPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("No image was returned by gemini-nano-banana-2.1.")
    }

    // --- Real AI Graph & Mathematical Function Plotter ---
    suspend fun generateGraphData(
        prompt: String,
        preferredChartType: String = "auto",
        config: AiEngineConfig,
    ): GraphSpec {
        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Clear graph title"),
                "xLabel" to Schema.string(description = "X axis label with unit"),
                "yLabel" to Schema.string(description = "Y axis label with unit"),
                "chartType" to Schema.enumeration(listOf("line", "bar", "scatter")),
                "keyInsight" to Schema.string(description = "1-2 sentence academic insight or trend takeaway"),
                "formulaOrSource" to Schema.string(description = "Equation or approximate data context"),
                "points" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "label" to Schema.string(description = "Short X-axis tick label under 8 chars"),
                            "x" to Schema.double(),
                            "y" to Schema.double(),
                        )
                    )
                ),
            )
        )
        val typeRule = if (preferredChartType == "auto") {
            "Choose 'line' for functions/trends, 'bar' for categorical comparisons, or 'scatter' for correlations."
        } else {
            "Set chartType to '$preferredChartType'."
        }
        val aiPrompt = """
            Generate accurate plotted numerical graph data (8 to 14 points) for a university student request:
            "$prompt"
            $typeRule
            Compute math equations accurately point by point! For historical/real-world statistics, use accurate realistic estimates and clearly note 'Approximate' in formulaOrSource if needed.
        """.trimIndent()
        val raw = geminiProvider.generateStructuredJson(
            prompt = aiPrompt,
            systemInstruction = "You are a precise scientific calculator and data visualization engine.",
            schema = schema,
            config = config,
            maxTokens = 4096,
        )
        return parseGraphSpec(raw)
    }

    // --- AI Animated Video Explainer Storyboard Generator ---
    suspend fun generateExplainerStoryboard(
        topic: String,
        languageLabel: String,
        config: AiEngineConfig,
    ): List<ExplainerScene> {
        val schema = Schema.obj(
            properties = mapOf(
                "scenes" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Short punchy scene title under 42 chars"),
                            "narration" to Schema.string(description = "Natural conversational teacher voiceover script (2-3 crisp sentences, 35-55 words) matching $languageLabel"),
                            "visualPrompt" to Schema.string(description = "Vivid prompt to generate an educational diagram/visual for this scene"),
                            "keyBullet" to Schema.string(description = "Single memorable exam takeaway line under 90 chars"),
                            "durationSeconds" to Schema.integer(description = "Estimated speaking duration 6 to 14 seconds"),
                        )
                    )
                )
            )
        )
        val aiPrompt = """
            Create a 5-scene animated educational explainer video script on: "$topic".
            Structure:
            1. Hook & Why it matters
            2. Core Intuition / Analogy
            3. Step-by-Step Mechanism
            4. Real-World Example or Comparison
            5. Exam Summary & Trick to Remember
            Language for narration: $languageLabel (warm, natural, human teacher voice).
        """.trimIndent()
        val raw = geminiProvider.generateStructuredJson(
            prompt = aiPrompt,
            systemInstruction = "You are an award-winning educational video director and teacher.",
            schema = schema,
            config = config,
            maxTokens = 4096,
        )
        return parseExplainerScenes(raw)
    }

    // --- Academic Answer Evaluator / Rubric Grader ---
    suspend fun evaluateStudentAnswer(
        question: String,
        studentAnswer: String,
        maxMarks: Int,
        config: AiEngineConfig,
    ): AnswerEvaluation {
        val schema = Schema.obj(
            properties = mapOf(
                "score" to Schema.integer(description = "Integer score from 0 to $maxMarks"),
                "grade" to Schema.string(description = "Letter grade like A+, A, B+, B, C, D"),
                "strengths" to Schema.array(items = Schema.string(), description = "2 to 4 concrete strengths"),
                "missingKeywords" to Schema.array(items = Schema.string(), description = "2 to 6 key technical terms or points missing"),
                "feedback" to Schema.string(description = "Actionable examiner feedback on structure, diagrams, examples, and clarity"),
                "modelAnswer" to Schema.string(description = "Crisp topper-style full-marks answer in Markdown with headings and bold terms"),
            )
        )
        val aiPrompt = """
            Evaluate this university exam answer strictly out of $maxMarks marks:
            QUESTION: $question
            STUDENT ANSWER: $studentAnswer
            Grade fairly on conceptual accuracy, technical keywords, structure, and exam presentation.
        """.trimIndent()
        val raw = geminiProvider.generateStructuredJson(
            prompt = aiPrompt,
            systemInstruction = "You are a strict yet encouraging university examiner.",
            schema = schema,
            config = config,
            maxTokens = 4096,
        )
        return parseAnswerEvaluation(raw, maxMarks)
    }

    // --- Formula Sheet & Concept Mind-Map Generator ---
    suspend fun generateFormulaMindMap(
        topic: String,
        config: AiEngineConfig,
    ): String {
        val buffer = StringBuilder()
        stream(
            AiRequest(
                systemInstruction = "You are an expert academic summarizer creating ultra-high-yield formula sheets and concept maps.",
                history = emptyList(),
                userPrompt = """
                    Create a crisp exam-ready Formula Sheet & Concept Mind-Map for: "$topic".
                    Include:
                    1. **Visual Concept Hierarchy** (indented tree showing Core Concept -> Branches -> Key Details)
                    2. **Key Formulas / Definitions / Laws** in a clean Markdown table (`| Term / Formula | Meaning | Unit / Use |`)
                    3. **Common Exam Traps** (3 crisp bullets)
                """.trimIndent(),
                config = config.copy(temperature = 0.25f, maxOutputTokens = 2048),
                useCache = true,
            )
        ).collect { ev ->
            if (ev is AiStreamEvent.Done) buffer.append(ev.fullText)
        }
        return buffer.toString()
    }
}

internal fun parseGraphSpec(raw: String): GraphSpec {
    val obj = JSONObject(cleanJsonObject(raw))
    val ptsArr = obj.optJSONArray("points") ?: JSONArray()
    val points = buildList {
        for (i in 0 until ptsArr.length()) {
            val p = ptsArr.optJSONObject(i) ?: continue
            add(
                GraphPoint(
                    label = p.optString("label", "${i + 1}"),
                    x = p.optDouble("x", i.toDouble()),
                    y = p.optDouble("y", 0.0),
                )
            )
        }
    }
    val type = obj.optString("chartType", "line").lowercase().let {
        if (it in setOf("line", "bar", "scatter")) it else "line"
    }
    return GraphSpec(
        title = obj.optString("title", "AI Plot"),
        xLabel = obj.optString("xLabel", "X"),
        yLabel = obj.optString("yLabel", "Y"),
        chartType = type,
        keyInsight = obj.optString("keyInsight", ""),
        formulaOrSource = obj.optString("formulaOrSource", ""),
        points = points,
    )
}

internal fun parseExplainerScenes(raw: String): List<ExplainerScene> {
    val obj = JSONObject(cleanJsonObject(raw))
    val arr = obj.optJSONArray("scenes") ?: JSONArray()
    return buildList {
        for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            add(
                ExplainerScene(
                    title = s.optString("title", "Scene ${i + 1}"),
                    narration = s.optString("narration", ""),
                    visualPrompt = s.optString("visualPrompt", ""),
                    keyBullet = s.optString("keyBullet", ""),
                    durationSeconds = s.optInt("durationSeconds", 8).coerceIn(5, 20),
                )
            )
        }
    }
}

internal fun parseAnswerEvaluation(raw: String, maxMarks: Int): AnswerEvaluation {
    val obj = JSONObject(cleanJsonObject(raw))
    val safeMax = maxMarks.coerceIn(1, 100)
    val strengthsArr = obj.optJSONArray("strengths") ?: JSONArray()
    val missingArr = obj.optJSONArray("missingKeywords") ?: JSONArray()
    return AnswerEvaluation(
        score = obj.optInt("score", 0).coerceIn(0, safeMax),
        maxMarks = safeMax,
        grade = obj.optString("grade", "B"),
        strengths = (0 until strengthsArr.length()).mapNotNull { strengthsArr.optString(it).takeIf(String::isNotBlank) },
        missingKeywords = (0 until missingArr.length()).mapNotNull { missingArr.optString(it).takeIf(String::isNotBlank) },
        feedback = obj.optString("feedback", ""),
        modelAnswer = obj.optString("modelAnswer", ""),
    )
}

