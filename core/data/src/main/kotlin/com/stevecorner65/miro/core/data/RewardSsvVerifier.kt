package com.stevecorner65.miro.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Serializable
data class RewardSsvRequest(
    val rewardEventId: String,
    val adUnitId: String,
    val userId: String,
    val customData: String = "",
    val signature: String = "",
)

@Serializable
data class RewardSsvResponse(
    val verified: Boolean,
    val grantedUnlocks: Int = 0,
    val newAuthoritativeBalance: Int = 0,
    val rejectReason: String? = null,
)

/**
 * HTTPS Server-Side Verification (SSV) client for Google AdMob rewarded ads.
 * Client counters are NEVER authoritative in production once the backend endpoint is configured.
 */
class RewardSsvVerifier(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun verifyReward(
        endpointUrl: String,
        bearerToken: String,
        payload: RewardSsvRequest,
    ): Result<RewardSsvResponse> = withContext(Dispatchers.IO) {
        runCatching {
            require(endpointUrl.startsWith("https://")) { "SSV endpoint must use HTTPS." }
            require(bearerToken.isNotBlank()) { "Authenticated session token is required for SSV." }
            require(payload.rewardEventId.isNotBlank()) { "Reward event ID is required." }

            val request = Request.Builder()
                .url(endpointUrl.trim())
                .header("Authorization", "Bearer ${bearerToken.trim()}")
                .header("Content-Type", "application/json")
                .post(json.encodeToString(payload).toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("SSV HTTP ${resp.code}: ${resp.message}")
                val raw = resp.body?.string() ?: error("Empty SSV response")
                json.decodeFromString<RewardSsvResponse>(raw)
            }
        }
    }
}
