package com.ziptoapk.build.data.ai

import com.ziptoapk.build.data.security.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * AI Auto-Heal: sends build log excerpts to any OpenAI-compatible endpoint
 * and returns suggested fixes.
 */
class AiHealService(private val secureStorage: SecureStorage) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    suspend fun analyzeLog(logExcerpt: String): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = secureStorage.getAiApiKey()
        if (apiKey.isNullOrBlank()) {
            return@withContext Result.failure(Exception("AI API Key not configured. Go to Settings."))
        }
        val baseUrl = secureStorage.getAiBaseUrl().trimEnd('/')
        val url = "$baseUrl/chat/completions"

        val systemPrompt = """
            You are an expert Android / Gradle build engineer.
            Analyze the provided build log and give:
            1. Root cause (short)
            2. Exact files / lines if possible
            3. Step-by-step fix commands or code changes
            Reply in the same language the user is using (Arabic or English).
            Be concise and actionable.
        """.trimIndent()

        val body = JSONObject().apply {
            put("model", "gpt-4o-mini")
            put("temperature", 0.2)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                put(JSONObject().put("role", "user").put("content", "Build log:\n\n$logExcerpt"))
            })
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        Exception("AI provider error: HTTP ${response.code} – ${response.message}")
                    )
                }
                val json = JSONObject(response.body?.string() ?: "")
                val content = json
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                Result.success(content)
            }
        } catch (e: Exception) {
            Result.failure(Exception("AI request failed: ${e.message}"))
        }
    }
}
