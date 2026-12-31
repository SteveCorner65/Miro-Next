package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ContentStatus
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.SourceIdentity
import com.stevecorner65.miro.core.model.TrackerLink
import com.stevecorner65.miro.core.model.TrackerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Real AniList GraphQL client.
 * - Public Anime & Manga discovery works with ZERO authentication.
 * - Authenticated `SaveMediaListEntry` syncs user progress when an AniList OAuth token is provided.
 */
class AniListClient(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun searchMedia(
        query: String,
        isAnime: Boolean,
        perPage: Int = 15,
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val typeStr = if (isAnime) "ANIME" else "MANGA"
            val graphql = """
                query (${'$'}search: String, ${'$'}type: MediaType, ${'$'}perPage: Int) {
                  Page(perPage: ${'$'}perPage) {
                    media(search: ${'$'}search, type: ${'$'}type, sort: POPULARITY_DESC) {
                      id
                      type
                      status
                      episodes
                      chapters
                      averageScore
                      genres
                      description(asHtml: false)
                      title { romaji english native }
                      coverImage { large }
                    }
                  }
                }
            """.trimIndent()

            val bodyJson = buildJsonObject {
                put("query", graphql)
                put(
                    "variables",
                    buildJsonObject {
                        if (query.isNotBlank()) put("search", query.trim())
                        put("type", typeStr)
                        put("perPage", perPage.coerceIn(1, 30))
                    },
                )
            }
            val raw = executePost(Json.encodeToString(bodyJson), bearerToken = null)
            parseSearchResponse(raw, json)
        }
    }

    suspend fun syncProgress(
        aniListMediaId: Int,
        progress: Int,
        bearerToken: String,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(bearerToken.isNotBlank()) { "AniList OAuth token is required for syncing progress." }
            val mutation = """
                mutation (${'$'}mediaId: Int, ${'$'}progress: Int) {
                  SaveMediaListEntry(mediaId: ${'$'}mediaId, progress: ${'$'}progress) {
                    id
                    progress
                  }
                }
            """.trimIndent()
            val bodyJson = buildJsonObject {
                put("query", mutation)
                put(
                    "variables",
                    buildJsonObject {
                        put("mediaId", aniListMediaId)
                        put("progress", progress.coerceAtLeast(0))
                    },
                )
            }
            val raw = executePost(Json.encodeToString(bodyJson), bearerToken = bearerToken.trim())
            val root = json.parseToJsonElement(raw).jsonObject
            val errors = root["errors"]?.jsonArray
            if (!errors.isNullOrEmpty()) {
                val msg = errors.first().jsonObject["message"]?.jsonPrimitive?.contentOrNull ?: "GraphQL error"
                error("AniList sync error: $msg")
            }
            root["data"]?.jsonObject
                ?.get("SaveMediaListEntry")?.jsonObject
                ?.get("progress")?.jsonPrimitive?.intOrNull
                ?: progress
        }
    }

    private fun executePost(payloadJson: String, bearerToken: String?): String {
        val builder = Request.Builder()
            .url(ENDPOINT)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (!bearerToken.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $bearerToken")
        }
        httpClient.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                error("AniList HTTP ${response.code}: ${response.message}")
            }
            return response.body?.string() ?: error("Empty AniList response")
        }
    }

    companion object {
        const val ENDPOINT = "https://graphql.anilist.co"
        const val SOURCE_ID = "anilist_graphql"

        internal fun parseSearchResponse(
            rawJson: String,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<MediaItem> {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val mediaList = root["data"]?.jsonObject
                ?.get("Page")?.jsonObject
                ?.get("media")?.jsonArray
                ?: return emptyList()

            return mediaList.mapNotNull { el ->
                val obj = el.jsonObject
                val idInt = obj["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val titleObj = obj["title"]?.jsonObject ?: return@mapNotNull null
                val titleEn = titleObj["english"]?.jsonPrimitive?.contentOrNull
                    ?: titleObj["romaji"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val titleNative = titleObj["native"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val rawType = obj["type"]?.jsonPrimitive?.contentOrNull ?: "MANGA"
                val type = if (rawType == "ANIME") MediaType.ANIME else MediaType.MANGA

                val status = when (obj["status"]?.jsonPrimitive?.contentOrNull) {
                    "FINISHED" -> ContentStatus.COMPLETED
                    "HIATUS" -> ContentStatus.HIATUS
                    "NOT_YET_RELEASED" -> ContentStatus.UPCOMING
                    else -> ContentStatus.ONGOING
                }

                val total = if (type == MediaType.ANIME) {
                    obj["episodes"]?.jsonPrimitive?.intOrNull ?: 0
                } else {
                    obj["chapters"]?.jsonPrimitive?.intOrNull ?: 0
                }
                val score = (obj["averageScore"]?.jsonPrimitive?.intOrNull ?: 0) / 10.0
                val genres = obj["genres"]?.jsonArray.orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull }.take(6)
                val desc = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    .replace(Regex("<[^>]*>"), "")
                    .trim()
                val coverUrl = obj["coverImage"]?.jsonObject?.get("large")?.jsonPrimitive?.contentOrNull.orEmpty()

                MediaItem(
                    id = "anilist_$idInt",
                    canonicalKey = "anilist_${rawType.lowercase()}_$idInt",
                    titleAr = titleEn,
                    titleEn = titleEn,
                    titleOriginal = titleNative,
                    type = type,
                    status = status,
                    genres = genres,
                    synopsisAr = desc,
                    synopsisEn = desc,
                    totalUnits = total,
                    rating = score,
                    accentColorHex = if (type == MediaType.ANIME) 0xFFE11D48 else 0xFF6366F1,
                    sources = listOf(SourceIdentity(SOURCE_ID, "AniList", idInt.toString())),
                    trackerLinks = listOf(TrackerLink(TrackerService.ANILIST, idInt.toString())),
                    coverUrl = coverUrl,
                    isRealSource = true,
                )
            }
        }
    }
}
