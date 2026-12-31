package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ContentStatus
import com.stevecorner65.miro.core.model.EpisodeUnit
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.SourceIdentity
import com.stevecorner65.miro.core.model.TrackerLink
import com.stevecorner65.miro.core.model.TrackerService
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
 * Real Jikan API v4 client (public unofficial MyAnimeList REST gateway, no auth required).
 * Supports Anime discovery, Manga/Manhwa/Light Novel discovery, and Anime episode listings.
 */
class JikanAnimeClient(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun searchAnime(
        query: String,
        limit: Int = 15,
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_API/anime".toHttpUrl().newBuilder()
                .addQueryParameter("limit", limit.coerceIn(1, 25).toString())
                .addQueryParameter("sfw", "true")
                .apply {
                    if (query.isNotBlank()) addQueryParameter("q", query.trim())
                    else addQueryParameter("order_by", "popularity")
                }
                .build()
                .toString()
            parseAnimeSearchResponse(executeGet(url), json)
        }
    }

    suspend fun searchLightNovels(
        query: String,
        limit: Int = 15,
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_API/manga".toHttpUrl().newBuilder()
                .addQueryParameter("type", "lightnovel")
                .addQueryParameter("limit", limit.coerceIn(1, 25).toString())
                .addQueryParameter("sfw", "true")
                .apply {
                    if (query.isNotBlank()) addQueryParameter("q", query.trim())
                    else addQueryParameter("order_by", "popularity")
                }
                .build()
                .toString()
            parseMangaOrNovelSearchResponse(executeGet(url), MediaType.LIGHT_NOVEL, json)
        }
    }

    suspend fun fetchAnimeEpisodes(
        malId: Int,
        page: Int = 1,
    ): Result<List<EpisodeUnit>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_API/anime/$malId/episodes?page=${page.coerceAtLeast(1)}"
            parseEpisodesResponse("jikan_anime_$malId", executeGet(url), json)
        }
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "MIRO-Android/0.3.0")
            .header("Accept", "application/json")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Jikan HTTP ${response.code}: ${response.message}")
            }
            return response.body?.string() ?: error("Empty response from Jikan")
        }
    }

    companion object {
        const val BASE_API = "https://api.jikan.moe/v4"
        const val SOURCE_ID = "jikan_mal_v4"

        internal fun parseAnimeSearchResponse(
            rawJson: String,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<MediaItem> {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val data = root["data"]?.jsonArray ?: return emptyList()
            return data.mapNotNull { el ->
                val obj = el.jsonObject
                val malId = obj["mal_id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val title = obj["title_english"]?.jsonPrimitive?.contentOrNull
                    ?: obj["title"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val titleJp = obj["title_japanese"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val episodes = obj["episodes"]?.jsonPrimitive?.intOrNull ?: 0
                val score = obj["score"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val statusStr = obj["status"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val status = when {
                    statusStr.contains("Finished", ignoreCase = true) -> ContentStatus.COMPLETED
                    statusStr.contains("Not yet", ignoreCase = true) -> ContentStatus.UPCOMING
                    else -> ContentStatus.ONGOING
                }
                val synopsis = obj["synopsis"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val genres = obj["genres"]?.jsonArray.orEmpty().mapNotNull {
                    it.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                }.take(6)
                val coverUrl = obj["images"]?.jsonObject
                    ?.get("jpg")?.jsonObject
                    ?.get("large_image_url")?.jsonPrimitive?.contentOrNull
                    ?: obj["images"]?.jsonObject
                        ?.get("jpg")?.jsonObject
                        ?.get("image_url")?.jsonPrimitive?.contentOrNull
                    ?: ""

                MediaItem(
                    id = "jikan_anime_$malId",
                    canonicalKey = "mal_anime_$malId",
                    titleAr = title,
                    titleEn = title,
                    titleOriginal = titleJp,
                    type = MediaType.ANIME,
                    status = status,
                    genres = genres,
                    synopsisAr = synopsis,
                    synopsisEn = synopsis,
                    totalUnits = episodes,
                    rating = score,
                    accentColorHex = 0xFF2563EB,
                    sources = listOf(SourceIdentity(SOURCE_ID, "Jikan (MAL)", malId.toString())),
                    trackerLinks = listOf(TrackerLink(TrackerService.MYANIMELIST, malId.toString())),
                    coverUrl = coverUrl,
                    isRealSource = true,
                )
            }
        }

        internal fun parseMangaOrNovelSearchResponse(
            rawJson: String,
            type: MediaType,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<MediaItem> {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val data = root["data"]?.jsonArray ?: return emptyList()
            return data.mapNotNull { el ->
                val obj = el.jsonObject
                val malId = obj["mal_id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val title = obj["title_english"]?.jsonPrimitive?.contentOrNull
                    ?: obj["title"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val titleJp = obj["title_japanese"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val chapters = obj["chapters"]?.jsonPrimitive?.intOrNull ?: 0
                val score = obj["score"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val statusStr = obj["status"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val status = when {
                    statusStr.contains("Finished", ignoreCase = true) -> ContentStatus.COMPLETED
                    statusStr.contains("Hiatus", ignoreCase = true) -> ContentStatus.HIATUS
                    else -> ContentStatus.ONGOING
                }
                val synopsis = obj["synopsis"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val genres = obj["genres"]?.jsonArray.orEmpty().mapNotNull {
                    it.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                }.take(6)
                val coverUrl = obj["images"]?.jsonObject
                    ?.get("jpg")?.jsonObject
                    ?.get("image_url")?.jsonPrimitive?.contentOrNull.orEmpty()

                MediaItem(
                    id = "jikan_${type.name.lowercase()}_$malId",
                    canonicalKey = "mal_${type.name.lowercase()}_$malId",
                    titleAr = title,
                    titleEn = title,
                    titleOriginal = titleJp,
                    type = type,
                    status = status,
                    genres = genres,
                    synopsisAr = synopsis,
                    synopsisEn = synopsis,
                    totalUnits = chapters,
                    rating = score,
                    accentColorHex = 0xFF0D9488,
                    sources = listOf(SourceIdentity(SOURCE_ID, "Jikan (MAL)", malId.toString())),
                    trackerLinks = listOf(TrackerLink(TrackerService.MYANIMELIST, malId.toString())),
                    coverUrl = coverUrl,
                    isRealSource = true,
                )
            }
        }

        internal fun parseEpisodesResponse(
            mediaId: String,
            rawJson: String,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<EpisodeUnit> {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val data = root["data"]?.jsonArray ?: return emptyList()
            return data.mapNotNull { el ->
                val obj = el.jsonObject
                val num = obj["mal_id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "Episode $num"
                EpisodeUnit(
                    id = "${mediaId}_ep_$num",
                    mediaId = mediaId,
                    number = num,
                    titleAr = "الحلقة $num — $title",
                    titleEn = "Ep. $num — $title",
                    durationMs = 24L * 60L * 1000L,
                    streamUrl = "", // Honest: Jikan provides metadata & episodes only, NOT streaming URLs
                    availableQualities = emptyList(),
                    availableSubtitles = emptyList(),
                    availableAudio = emptyList(),
                )
            }
        }
    }
}
