package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ExtensionInfo
import com.stevecorner65.miro.core.model.ExtensionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Real HTTPS repository index fetcher/parser compatible with Mihon/Keiyoushi and Aniyomi
 * `index.min.json` manifests. Reads metadata safely WITHOUT installing or executing untrusted APKs.
 */
class ExtensionRepoClient(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchIndex(
        repoId: String,
        repoUrl: String,
        type: ExtensionType,
    ): Result<List<ExtensionInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val security = ExtensionSecurityValidator.validateRepoUrl(repoUrl)
            require(security.allowedToFetchMetadata) {
                security.reasons.joinToString(" ").ifBlank { "Invalid extension repository URL." }
            }
            val request = Request.Builder()
                .url(repoUrl)
                .header("User-Agent", "MIRO-Android/0.2.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Repo HTTP ${response.code}: ${response.message}")
                }
                val body = response.body?.string() ?: error("Empty repository manifest")
                parseIndexMinJson(repoId, type, body, json)
            }
        }
    }

    companion object {
        internal fun parseIndexMinJson(
            repoId: String,
            type: ExtensionType,
            rawJson: String,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<ExtensionInfo> {
            val array = json.parseToJsonElement(rawJson).jsonArray
            return array.mapNotNull { el ->
                val obj = el.jsonObject
                val pkg = obj["pkg"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: pkg
                val version = obj["version"]?.jsonPrimitive?.contentOrNull ?: "0.0.0"
                val lang = obj["lang"]?.jsonPrimitive?.contentOrNull ?: "all"
                ExtensionInfo(
                    id = pkg,
                    name = name,
                    version = version,
                    type = type,
                    repoId = repoId,
                    language = lang,
                    installed = false,
                    enabled = false,
                    compatibilityNote = "Metadata fetched via HTTPS. External APK execution requires isolated runtime + signature verification.",
                    signatureVerified = false,
                )
            }
        }
    }
}
