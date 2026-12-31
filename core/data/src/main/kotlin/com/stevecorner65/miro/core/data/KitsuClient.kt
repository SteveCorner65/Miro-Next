package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ContentStatus
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.SourceIdentity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Real Kitsu public JSON:API client (`https://kitsu.io/api/edge`) for Anime & Manga discovery
 * with zero authentication required.
 */
class KitsuClient(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun searchAnime(
        query: String,
        limit: Int = 15,
    ): Result<List<MediaItem>> = search("anime", MediaType.ANIME, query, limit)

    suspend fun searchManga(
        query: String,
        limit: Int = 15,
    ): Result<List<MediaItem>> = search("manga", MediaType.MANGA, query, limit)

    private suspend fun search(
        resource: String,
        type: MediaType,
        query: String,
        limit: Int,
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val builder = "$BASE_API/$resource".toHttpUrl().newBuilder()
                .addQueryParameter("page[limit]", limit.coerceIn(1, 20).toString())
            if (query.isNotBlank()) {
                builder.addQueryParameter("filter[text]", query.trim())
            } else {
                builder.addQueryParameter("sort", "popularityRank")
            }
            val request = Request.Builder()
                .url(builder.build())
                .header("Accept", "application/vnd.api+json")
                .header("User-Agent", "MIRO-Android/0.3.0")
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("Kitsu HTTP ${resp.code}: ${resp.message}")
                val raw = resp.body?.string() ?: error("Empty response from Kitsu")
                parseSearchResponse(raw, type, json)
            }
        }
    }

    companion object {
        const val BASE_API = "https://kitsu.io/api/edge"
        const val SOURCE_ID = "kitsu_api"

        internal fun parseSearchResponse(
            rawJson: String,
            type: MediaType,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<MediaItem> {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val data = root["data"]?.jsonArray ?: return emptyList()
            return data.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val attrs = obj["attributes"]?.jsonObject ?: return@mapNotNull null
                val titles = attrs["titles"]?.jsonObject
                val titleEn = titles?.get("en")?.jsonPrimitive?.contentOrNull
                    ?: titles?.get("en_jp")?.jsonPrimitive?.contentOrNull
                    ?: attrs["canonicalTitle"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val titleOriginal = titles?.get("ja_jp")?.jsonPrimitive?.contentOrNull.orEmpty()
                val synopsis = attrs["synopsis"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val rating = (attrs["averageRating"]?.jsonPrimitive?.doubleOrNull ?: 0.0) / 10.0
                val status = when (attrs["status"]?.jsonPrimitive?.contentOrNull) {
                    "finished" -> ContentStatus.COMPLETED
                    "upcoming", "tba", "unreleased" -> ContentStatus.UPCOMING
                    else -> ContentStatus.ONGOING
                }
                val totalUnits = if (type == MediaType.ANIME) {
                    attrs["episodeCount"]?.jsonPrimitive?.intOrNull ?: 0
                } else {
                    attrs["chapterCount"]?.jsonPrimitive?.intOrNull ?: 0
                }
                val coverUrl = attrs["posterImage"]?.jsonObject?.get("medium")?.jsonPrimitive?.contentOrNull
                    ?: attrs["posterImage"]?.jsonObject?.get("large")?.jsonPrimitive?.contentOrNull
                    ?: ""

                MediaItem(
                    id = "kitsu_${type.name.lowercase()}_$id",
                    canonicalKey = "kitsu_${type.name.lowercase()}_$id",
                    titleAr = titleEn,
                    titleEn = titleEn,
                    titleOriginal = titleOriginal,
                    type = type,
                    status = status,
                    synopsisAr = synopsis,
                    synopsisEn = synopsis,
                    totalUnits = totalUnits,
                    rating = rating,
                    accentColorHex = if (type == MediaType.ANIME) 0xFFEA580C else 0xFF9333EA,
                    sources = listOf(SourceIdentity(SOURCE_ID, "Kitsu", id)),
                    coverUrl = coverUrl,
                    isRealSource = true,
                )
            }
        }
    }
}
