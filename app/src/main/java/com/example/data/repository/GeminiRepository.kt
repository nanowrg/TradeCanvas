package com.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

enum class GeminiRole(val apiValue: String) {
    USER("user"),
    MODEL("model")
}

data class GeminiChatTurn(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: GeminiRole,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

sealed interface GeminiResult {
    data class Success(val text: String, val model: String) : GeminiResult
    data class QuotaExceeded(val message: String, val httpCode: Int = 429) : GeminiResult
    data class InvalidApiKey(val message: String, val httpCode: Int) : GeminiResult
    data class NetworkError(val message: String) : GeminiResult
    data class ApiError(val message: String, val httpCode: Int) : GeminiResult
}

/**
 * Unified Gemini REST API service reused across TradeCanvas AI features
 * (Chart Analyst in Module 1 and Pine Script Copilot in Module 2).
 */
class GeminiRepository(
    private val httpClient: OkHttpClient = defaultOkHttpClient(),
    private val baseUrl: String = DEFAULT_BASE_URL
) {

    suspend fun generateContent(
        apiKey: String,
        systemPrompt: String,
        conversation: List<GeminiChatTurn>,
        model: String = DEFAULT_MODEL,
        temperature: Double = 0.35,
        maxOutputTokens: Int = 2048
    ): GeminiResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext GeminiResult.InvalidApiKey("Gemini API key is missing.", 401)
        }
        val cleanTurns = conversation.filter { it.text.isNotBlank() }
        if (cleanTurns.isEmpty()) {
            return@withContext GeminiResult.ApiError("Conversation prompt cannot be empty.", 400)
        }

        val cleanModel = model.trim().ifBlank { DEFAULT_MODEL }
        val normalizedBase = baseUrl.trimEnd('/')
        val url = "$normalizedBase/v1beta/models/$cleanModel:generateContent"

        val payload = buildRequestPayload(
            systemPrompt = systemPrompt,
            conversation = cleanTurns,
            temperature = temperature,
            maxOutputTokens = maxOutputTokens
        )

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .addHeader("x-goog-api-key", cleanKey)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val answer = parseCandidateText(rawBody)
                    if (answer.isBlank()) {
                        return@withContext GeminiResult.ApiError(
                            message = "Empty response from Gemini model.",
                            httpCode = response.code
                        )
                    }
                    return@withContext GeminiResult.Success(
                        text = answer.trim(),
                        model = cleanModel
                    )
                }

                return@withContext mapHttpError(
                    httpCode = response.code,
                    rawBody = rawBody,
                    httpMessage = response.message
                )
            }
        } catch (ioe: IOException) {
            GeminiResult.NetworkError(ioe.message ?: "Network error while contacting Gemini API")
        } catch (t: Throwable) {
            GeminiResult.ApiError(t.message ?: "Unexpected error calling Gemini API", 0)
        }
    }

    internal fun buildRequestPayload(
        systemPrompt: String,
        conversation: List<GeminiChatTurn>,
        temperature: Double,
        maxOutputTokens: Int
    ): JSONObject {
        val root = JSONObject()
        val trimmedSystem = systemPrompt.trim()
        if (trimmedSystem.isNotEmpty()) {
            val sysParts = JSONArray().put(JSONObject().put("text", trimmedSystem))
            root.put("systemInstruction", JSONObject().put("parts", sysParts))
        }

        val contents = JSONArray()
        conversation.forEach { turn ->
            if (turn.text.isNotBlank()) {
                val parts = JSONArray().put(JSONObject().put("text", turn.text))
                contents.put(
                    JSONObject()
                        .put("role", turn.role.apiValue)
                        .put("parts", parts)
                )
            }
        }
        root.put("contents", contents)
        root.put(
            "generationConfig",
            JSONObject()
                .put("temperature", temperature.coerceIn(0.0, 2.0))
                .put("maxOutputTokens", maxOutputTokens.coerceIn(128, 8192))
        )
        return root
    }

    internal fun parseCandidateText(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        return runCatching {
            val json = JSONObject(rawBody)
            val candidates = json.optJSONArray("candidates") ?: return@runCatching ""
            if (candidates.length() == 0) return@runCatching ""
            val first = candidates.optJSONObject(0) ?: return@runCatching ""
            val content = first.optJSONObject("content") ?: return@runCatching ""
            val parts = content.optJSONArray("parts") ?: return@runCatching ""
            buildString {
                for (i in 0 until parts.length()) {
                    val partText = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                    if (partText.isNotBlank()) {
                        if (isNotEmpty()) append('\n')
                        append(partText)
                    }
                }
            }
        }.getOrDefault("")
    }

    internal fun mapHttpError(httpCode: Int, rawBody: String, httpMessage: String): GeminiResult {
        val errorObj = runCatching { JSONObject(rawBody).optJSONObject("error") }.getOrNull()
        val statusStr = errorObj?.optString("status", "").orEmpty()
        val message = errorObj?.optString("message", "").orEmpty()
            .ifBlank { httpMessage }
            .ifBlank { "HTTP $httpCode" }

        val isQuota = httpCode == 429 ||
            statusStr.equals("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            message.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            message.contains("quota", ignoreCase = true) ||
            message.contains("rate limit", ignoreCase = true)
        if (isQuota) {
            return GeminiResult.QuotaExceeded(message = message, httpCode = httpCode)
        }

        val isAuthFailure = httpCode == 401 ||
            httpCode == 403 ||
            statusStr.equals("UNAUTHENTICATED", ignoreCase = true) ||
            statusStr.equals("PERMISSION_DENIED", ignoreCase = true) ||
            message.contains("API_KEY_INVALID", ignoreCase = true) ||
            message.contains("API key not valid", ignoreCase = true)
        if (isAuthFailure) {
            return GeminiResult.InvalidApiKey(message = message, httpCode = httpCode)
        }

        return GeminiResult.ApiError(message = message, httpCode = httpCode)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com"
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
