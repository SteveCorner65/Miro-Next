package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ChapterUnit
import com.stevecorner65.miro.core.model.ContentStatus
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.SourceIdentity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Real MangaDex Public API v5 client supporting Manga, Manhwa, Manhua, and Webtoons
 * (no authentication required for public catalog search, chapter lists, and @Home pages).
 */
class MangaDexSourceClient(
    private val httpClient: OkHttpClient = defaultHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun searchManga(
        query: String,
        limit: Int = 20,
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val urlBuilder = "$BASE_API/manga".toHttpUrl().newBuilder()
                .addQueryParameter("limit", limit.coerceIn(1, 50).toString())
                .addQueryParameter("includes[]", "cover_art")
                .addQueryParameter("contentRating[]", "safe")
                .addQueryParameter("contentRating[]", "suggestive")
            if (query.isNotBlank()) {
                urlBuilder.addQueryParameter("title", query.trim())
            } else {
                urlBuilder.addQueryParameter("order[followedCount]", "desc")
            }

            val body = executeGet(urlBuilder.build().toString())
            parseMangaSearchResponse(body, json)
        }
    }

    suspend fun fetchChapters(
        mangaId: String,
        languages: List<String> = listOf("ar", "en"),
        limit: Int = 100,
    ): Result<List<ChapterUnit>> = withContext(Dispatchers.IO) {
        runCatching {
            val urlBuilder = "$BASE_API/manga/$mangaId/feed".toHttpUrl().newBuilder()
                .addQueryParameter("limit", limit.coerceIn(1, 100).toString())
                .addQueryParameter("order[chapter]", "desc")
                .addQueryParameter("contentRating[]", "safe")
                .addQueryParameter("contentRating[]", "suggestive")
            languages.forEach { lang ->
                urlBuilder.addQueryParameter("translatedLanguage[]", lang)
            }
            val body = executeGet(urlBuilder.build().toString())
            parseChaptersResponse(mangaId, body, json)
        }
    }

    suspend fun fetchChapterPages(
        chapterId: String,
        dataSaver: Boolean = true,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = executeGet("$BASE_API/at-home/server/$chapterId")
            parseAtHomePagesResponse(body, dataSaver, json)
        }
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "MIRO-Android/0.2.0 (https://github.com/SteveCorner65/Miro-Next)")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("MangaDex HTTP ${response.code}: ${response.message}")
            }
            return response.body?.string() ?: error("Empty response body from MangaDex")
        }
    }

    companion object {
        const val BASE_API = "https://api.mangadex.org"
        const val UPLOADS_BASE = "https://uploads.mangadex.org"
        const val SOURCE_ID = "mangadex_api_v5"

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        internal fun parseMangaSearchResponse(
            rawJson: String,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<MediaItem> {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val data = root["data"]?.jsonArray ?: return emptyList()
            return data.mapNotNull { element ->
                val obj = element.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val attrs = obj["attributes"]?.jsonObject ?: return@mapNotNull null
                val titleObj = attrs["title"]?.jsonObject
                val altTitles = attrs["altTitles"]?.jsonArray.orEmpty()

                val titleEn = titleObj?.get("en")?.jsonPrimitive?.contentOrNull
                    ?: findAltTitle(altTitles, "en")
                    ?: titleObj?.values?.firstOrNull()?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val titleAr = findAltTitle(altTitles, "ar")
                    ?: titleObj?.get("ar")?.jsonPrimitive?.contentOrNull
                    ?: titleEn
                val originalLang = attrs["originalLanguage"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val titleOriginal = findAltTitle(altTitles, originalLang)
                    ?: titleObj?.get(originalLang)?.jsonPrimitive?.contentOrNull
                    ?: ""

                val descObj = attrs["description"]?.jsonObject
                val synopsisEn = descObj?.get("en")?.jsonPrimitive?.contentOrNull.orEmpty()
                val synopsisAr = descObj?.get("ar")?.jsonPrimitive?.contentOrNull ?: synopsisEn

                val status = when (attrs["status"]?.jsonPrimitive?.contentOrNull) {
                    "completed" -> ContentStatus.COMPLETED
                    "hiatus" -> ContentStatus.HIATUS
                    "cancelled" -> ContentStatus.HIATUS
                    else -> ContentStatus.ONGOING
                }

                val genres = attrs["tags"]?.jsonArray.orEmpty().mapNotNull { tag ->
                    tag.jsonObject["attributes"]?.jsonObject
                        ?.get("name")?.jsonObject
                        ?.get("en")?.jsonPrimitive?.contentOrNull
                }.take(6)

                val isLongStrip = genres.any { it.equals("Long Strip", ignoreCase = true) || it.equals("Web Comic", ignoreCase = true) }
                val mediaType = when {
                    isLongStrip -> MediaType.WEBTOON
                    originalLang == "ko" -> MediaType.MANHWA
                    originalLang == "zh" || originalLang == "zh-hk" -> MediaType.MANHWA
                    else -> MediaType.MANGA
                }

                val coverFileName = obj["relationships"]?.jsonArray.orEmpty().firstOrNull { rel ->
                    rel.jsonObject["type"]?.jsonPrimitive?.contentOrNull == "cover_art"
                }?.jsonObject?.get("attributes")?.jsonObject?.get("fileName")?.jsonPrimitive?.contentOrNull

                val coverUrl = if (!coverFileName.isNullOrBlank()) {
                    "$UPLOADS_BASE/covers/$id/$coverFileName.256.jpg"
                } else {
                    ""
                }

                MediaItem(
                    id = id,
                    canonicalKey = "mangadex_$id",
                    titleAr = titleAr,
                    titleEn = titleEn,
                    titleOriginal = titleOriginal,
                    type = mediaType,
                    status = status,
                    genres = genres,
                    synopsisAr = synopsisAr,
                    synopsisEn = synopsisEn,
                    accentColorHex = if (mediaType == MediaType.MANHWA) 0xFF0EA5E9 else 0xFF7C3AED,
                    sources = listOf(SourceIdentity(SOURCE_ID, "MangaDex", id)),
                    preferredSourceId = SOURCE_ID,
                    coverUrl = coverUrl,
                    isRealSource = true,
                )
            }
        }

        internal fun parseChaptersResponse(
            mangaId: String,
            rawJson: String,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<ChapterUnit> {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val data = root["data"]?.jsonArray ?: return emptyList()
            return data.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val attrs = obj["attributes"]?.jsonObject ?: return@mapNotNull null
                val numStr = attrs["chapter"]?.jsonPrimitive?.contentOrNull ?: "0"
                val num = numStr.toDoubleOrNull() ?: 0.0
                val lang = attrs["translatedLanguage"]?.jsonPrimitive?.contentOrNull ?: "en"
                val title = attrs["title"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val pages = attrs["pages"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
                if (pages <= 0) return@mapNotNull null

                val labelSuffix = if (title.isBlank()) "" else " — $title"
                ChapterUnit(
                    id = id,
                    mediaId = mangaId,
                    number = num,
                    titleAr = "[$lang] الفصل $numStr$labelSuffix",
                    titleEn = "[$lang] Ch. $numStr$labelSuffix",
                    pageCount = pages,
                    sourceId = SOURCE_ID,
                )
            }
        }

        internal fun parseAtHomePagesResponse(
            rawJson: String,
            dataSaver: Boolean,
            json: Json = Json { ignoreUnknownKeys = true },
        ): List<String> {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val baseUrl = root["baseUrl"]?.jsonPrimitive?.contentOrNull ?: return emptyList()
            val chapter = root["chapter"]?.jsonObject ?: return emptyList()
            val hash = chapter["hash"]?.jsonPrimitive?.contentOrNull ?: return emptyList()
            val folder = if (dataSaver) "data-saver" else "data"
            val files = chapter[if (dataSaver) "dataSaver" else "data"]?.jsonArray ?: return emptyList()
            return files.mapNotNull { file ->
                val name = file.jsonPrimitive.contentOrNull ?: return@mapNotNull null
                "$baseUrl/$folder/$hash/$name"
            }
        }

        private fun findAltTitle(altTitles: List<kotlinx.serialization.json.JsonElement>, lang: String): String? {
            if (lang.isBlank()) return null
            return altTitles.firstNotNullOfOrNull { item ->
                (item as? JsonObject)?.get(lang)?.jsonPrimitive?.contentOrNull
            }
        }
    }
}
