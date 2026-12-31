package com.stevecorner65.miro.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class AdminOverviewMetrics(
    val totalUsers: Long = 0L,
    val activeUsers24h: Long = 0L,
    val translationsToday: Long = 0L,
    val rewardedAdCompletionsToday: Long = 0L,
    val crashReports24h: Long = 0L,
    val minSupportedVersion: String = "0.1.0",
    val maintenanceNotice: String? = null,
)

@Serializable
data class AdminAuditEntry(
    val id: String,
    val actorId: String,
    val action: String,
    val target: String,
    val timestampIso: String,
)

/**
 * HTTPS-only client for the server-side RBAC Developer Administration backend.
 * - Requires a valid server-issued admin Bearer token.
 * - NEVER embeds hardcoded credentials or fakes local admin metrics as production data.
 */
class AdminApiClient(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchOverview(
        baseUrl: String,
        adminBearerToken: String,
    ): Result<AdminOverviewMetrics> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateConfig(baseUrl, adminBearerToken)
            val req = Request.Builder()
                .url("$cleanBase/v1/admin/overview")
                .header("Authorization", "Bearer ${adminBearerToken.trim()}")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Admin API HTTP ${resp.code}: ${resp.message}")
                val raw = resp.body?.string() ?: error("Empty admin overview response")
                json.decodeFromString<AdminOverviewMetrics>(raw)
            }
        }
    }

    suspend fun fetchAuditLogs(
        baseUrl: String,
        adminBearerToken: String,
    ): Result<List<AdminAuditEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateConfig(baseUrl, adminBearerToken)
            val req = Request.Builder()
                .url("$cleanBase/v1/admin/audit-logs")
                .header("Authorization", "Bearer ${adminBearerToken.trim()}")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Admin Audit HTTP ${resp.code}: ${resp.message}")
                val raw = resp.body?.string() ?: error("Empty audit log response")
                json.decodeFromString<List<AdminAuditEntry>>(raw)
            }
        }
    }

    private fun validateConfig(baseUrl: String, token: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        require(clean.startsWith("https://")) { "Admin API backend URL must use HTTPS." }
        require(token.isNotBlank()) { "Server-issued developer RBAC Bearer token is required." }
        return clean
    }
}
