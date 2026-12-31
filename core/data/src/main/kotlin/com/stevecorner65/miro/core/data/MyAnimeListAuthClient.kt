package com.stevecorner65.miro.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.SecureRandom
import java.util.Base64

data class MalTokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Int,
)

/**
 * Real MyAnimeList OAuth 2.0 PKCE client (`plain` challenge method per MAL API v2 docs).
 * Requires a user-registered MAL Client ID. Never invents credentials or fakes remote sync.
 */
class MyAnimeListAuthClient(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun generateCodeVerifier(length: Int = 64): String {
        val allowed = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
        val rng = SecureRandom()
        return buildString {
            repeat(length.coerceIn(43, 128)) {
                append(allowed[rng.nextInt(allowed.length)])
            }
        }
    }

    fun buildAuthorizeUrl(
        clientId: String,
        redirectUri: String,
        codeChallenge: String,
        state: String,
    ): String {
        require(clientId.isNotBlank()) { "MAL Client ID is required." }
        require(codeChallenge.length in 43..128) { "PKCE code challenge must be 43..128 characters." }
        return AUTHORIZE_URL.toHttpUrl().newBuilder()
            .addQueryParameter("response_type", "code")
            .addQueryParameter("client_id", clientId.trim())
            .addQueryParameter("code_challenge", codeChallenge)
            .addQueryParameter("code_challenge_method", "plain")
            .addQueryParameter("state", state)
            .addQueryParameter("redirect_uri", redirectUri.trim())
            .build()
            .toString()
    }

    suspend fun exchangeCodeForToken(
        clientId: String,
        code: String,
        codeVerifier: String,
        redirectUri: String,
    ): Result<MalTokenResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("grant_type", "authorization_code")
                .add("code", code.trim())
                .add("code_verifier", codeVerifier)
                .add("redirect_uri", redirectUri.trim())
                .build()
            executeTokenRequest(form)
        }
    }

    suspend fun refreshToken(
        clientId: String,
        refreshToken: String,
    ): Result<MalTokenResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("grant_type", "refresh_token")
                .add("refresh_token", refreshToken.trim())
                .build()
            executeTokenRequest(form)
        }
    }

    suspend fun syncProgress(
        malId: Int,
        isAnime: Boolean,
        progress: Int,
        accessToken: String,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(accessToken.isNotBlank()) { "MAL access token is required." }
            val endpoint = if (isAnime) {
                "$API_BASE/anime/$malId/my_list_status"
            } else {
                "$API_BASE/manga/$malId/my_list_status"
            }
            val progressField = if (isAnime) "num_watched_episodes" else "num_chapters_read"
            val body = FormBody.Builder()
                .add(progressField, progress.coerceAtLeast(0).toString())
                .build()
            val req = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${accessToken.trim()}")
                .patch(body)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("MAL sync HTTP ${resp.code}: ${resp.message}")
                val raw = resp.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                obj[progressField]?.jsonPrimitive?.intOrNull ?: progress
            }
        }
    }

    private fun executeTokenRequest(form: FormBody): MalTokenResponse {
        val req = Request.Builder()
            .url(TOKEN_URL)
            .post(form)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("MAL OAuth HTTP ${resp.code}: ${resp.message}")
            val raw = resp.body?.string() ?: error("Empty MAL token response")
            return parseTokenResponse(raw, json)
        }
    }

    companion object {
        const val AUTHORIZE_URL = "https://myanimelist.net/v1/oauth2/authorize"
        const val TOKEN_URL = "https://myanimelist.net/v1/oauth2/token"
        const val API_BASE = "https://api.myanimelist.net/v2"

        internal fun parseTokenResponse(
            rawJson: String,
            json: Json = Json { ignoreUnknownKeys = true },
        ): MalTokenResponse {
            val obj = json.parseToJsonElement(rawJson).jsonObject
            val access = obj["access_token"]?.jsonPrimitive?.contentOrNull
                ?: error("Missing access_token in MAL response")
            val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val expires = obj["expires_in"]?.jsonPrimitive?.intOrNull ?: 0
            return MalTokenResponse(access, refresh, expires)
        }
    }
}
