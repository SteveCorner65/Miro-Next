package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.TranslationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Real OpenAI-compatible Cloud LLM translation client designed for natural Arabic manga dialogue.
 * Requires explicit user consent (`config.cloudConsentGranted`) and never logs API keys.
 */
class CloudTranslationClient(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun translateDialogue(
        lines: List<String>,
        contextSummary: String,
        config: TranslationConfig,
        apiKey: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.cloudConsentGranted) {
                "Cloud translation requires explicit user consent before sending content externally."
            }
            require(config.cloudEndpoint.startsWith("https://")) {
                "Cloud endpoint must use HTTPS."
            }
            require(apiKey.isNotBlank()) {
                "API key is required for cloud translation."
            }
            require(lines.isNotEmpty()) {
                "No text lines provided to translate."
            }

            val payload = buildChatCompletionPayload(
                lines = lines,
                contextSummary = contextSummary,
                sourceLang = config.sourceLanguage,
                targetLang = config.targetLanguage,
                model = config.cloudModel.ifBlank { "gpt-4o-mini" },
            )

            val request = Request.Builder()
                .url(config.cloudEndpoint.trim())
                .header("Authorization", "Bearer ${apiKey.trim()}")
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Translation API HTTP ${response.code}: ${response.message}")
                }
                val raw = response.body?.string() ?: error("Empty response from translation API")
                parseChatCompletionContent(raw, json)
            }
        }
    }

    /**
     * Translates ordered dialogue lines and validates the Arabic result via [ArabicTranslationQuality].
     * Performs at most 1 controlled retry if quality fails, never looping endlessly.
     */
    suspend fun translateDialogueWithQualityCheck(
        lines: List<String>,
        contextSummary: String,
        config: TranslationConfig,
        apiKey: String,
    ): Result<Pair<List<String>, com.stevecorner65.miro.core.model.TranslationQualityReport>> {
        val firstRaw = translateDialogue(lines, contextSummary, config, apiKey).getOrElse {
            return Result.failure(it)
        }
        val firstLines = ArabicTranslationQuality.parseOrderedTranslationLines(firstRaw)
        val firstReport = ArabicTranslationQuality.evaluate(
            sourceLines = lines,
            translatedLines = firstLines,
            requireArabicTarget = config.targetLanguage.startsWith("ar", ignoreCase = true),
        )
        if (firstReport.passed) {
            return Result.success(firstLines to firstReport)
        }

        // Single controlled retry with explicit issue feedback
        val retryContext = buildString {
            if (contextSummary.isNotBlank()) appendLine(contextSummary)
            appendLine("Previous attempt had quality issues: ${firstReport.issues.joinToString { it.name }}.")
            appendLine("Fix them: output EXACTLY ${lines.size} natural Arabic lines, no leftover English dialogue.")
        }.trim()

        val retryRaw = translateDialogue(lines, retryContext, config, apiKey).getOrElse {
            // Preserve first attempt if retry fails on network error
            return Result.success(firstLines to firstReport)
        }
        val retryLines = ArabicTranslationQuality.parseOrderedTranslationLines(retryRaw)
        val retryReport = ArabicTranslationQuality.evaluate(
            sourceLines = lines,
            translatedLines = retryLines,
            requireArabicTarget = config.targetLanguage.startsWith("ar", ignoreCase = true),
        )
        return if (retryReport.score >= firstReport.score) {
            Result.success(retryLines to retryReport)
        } else {
            Result.success(firstLines to firstReport)
        }
    }

    companion object {
        const val ARABIC_SYSTEM_PROMPT =
            "You are a professional manga/manhwa translator producing natural, idiomatic Modern Standard Arabic dialogue. " +
                "Preserve meaning, tone, punctuation, and character names consistently. " +
                "Use accurate pronouns when supported by context without inventing gender. " +
                "Handle sound effects concisely. Return ONLY the translated lines in matching order."

        internal fun buildChatCompletionPayload(
            lines: List<String>,
            contextSummary: String,
            sourceLang: String,
            targetLang: String,
            model: String,
        ): String {
            val userContent = buildString {
                appendLine("Source language: $sourceLang -> Target language: $targetLang")
                if (contextSummary.isNotBlank()) {
                    appendLine("Context: $contextSummary")
                }
                appendLine("Dialogue lines:")
                lines.forEachIndexed { idx, line ->
                    appendLine("${idx + 1}. $line")
                }
            }
            val obj = buildJsonObject {
                put("model", model)
                put("temperature", 0.3)
                putJsonArray("messages") {
                    addJsonObject {
                        put("role", "system")
                        put("content", ARABIC_SYSTEM_PROMPT)
                    }
                    addJsonObject {
                        put("role", "user")
                        put("content", userContent.trim())
                    }
                }
            }
            return Json.encodeToString(obj)
        }

        internal fun parseChatCompletionContent(
            rawJson: String,
            json: Json = Json { ignoreUnknownKeys = true },
        ): String {
            val root = json.parseToJsonElement(rawJson).jsonObject
            return root["choices"]?.jsonArray
                ?.firstOrNull()?.jsonObject
                ?.get("message")?.jsonObject
                ?.get("content")?.jsonPrimitive?.contentOrNull
                ?.trim()
                ?: error("Unexpected chat completion response format")
        }
    }
}
