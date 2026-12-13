package com.livetranslate.app.translate

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface GeminiResult {
    data class Success(val translatedText: String) : GeminiResult
    data class Failure(val reason: String, val isRateLimit: Boolean = false) : GeminiResult
}

/**
 * Online natural-speech translator using Google AI Studio's Gemini generateContent REST endpoint
 * for Tamil, Malayalam, Telugu, Kannada, and Hindi.
 */
class GeminiTranslator(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {

    suspend fun translate(
        englishText: String,
        targetLanguage: TargetLanguage,
        apiKey: String,
        model: String,
        previousContext: String = ""
    ): GeminiResult = withContext(Dispatchers.IO) {
        val clean = englishText.trim()
        if (clean.isEmpty()) return@withContext GeminiResult.Success("")
        if (apiKey.isBlank()) {
            return@withContext GeminiResult.Failure("Gemini API key is not configured.")
        }

        val prompt = buildString {
            append(
                "You are a live English-to-${targetLanguage.englishName} interpreter assistant. " +
                    "Translate the English speech into clear, natural spoken ${targetLanguage.englishName} (${targetLanguage.nativeName}) " +
                    "suitable for reading aloud immediately. " +
                    "Output ONLY the ${targetLanguage.englishName} translation—no quotes, no English, no explanations."
            )
            if (previousContext.isNotBlank()) {
                append("\nPrevious context (do not repeat, use only for pronoun/topic continuity): ")
                append(previousContext.takeLast(180))
            }
            append("\nEnglish to translate:\n")
            append(clean)
        }

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.2)
                    .put("maxOutputTokens", 256)
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/${model.trim()}:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey.trim())
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val isRateLimit = response.code == 429
                    return@withContext GeminiResult.Failure(
                        reason = "Gemini HTTP ${response.code}",
                        isRateLimit = isRateLimit
                    )
                }

                val root = JSONObject(bodyString)
                val candidates = root.optJSONArray("candidates")
                val text = candidates
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()
                    .orEmpty()

                if (text.isEmpty()) {
                    GeminiResult.Failure("Empty Gemini response")
                } else {
                    GeminiResult.Success(text)
                }
            }
        }.getOrElse { ex ->
            GeminiResult.Failure("Network error: ${ex.message ?: "unknown"}")
        }
    }
}
