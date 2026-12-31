package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ExtensionType
import com.stevecorner65.miro.core.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MiroNetworkParsersTest {

    @Test
    fun parseMangaSearchResponse_extractsTitleCoverAndMediaType() {
        val sampleJson = """
            {
              "data": [
                {
                  "id": "abc-123",
                  "attributes": {
                    "title": { "en": "Solo Blade" },
                    "altTitles": [{ "ar": "النصل الوحيد" }, { "ko": "솔로 블레이드" }],
                    "description": { "en": "Action story" },
                    "originalLanguage": "ko",
                    "status": "ongoing",
                    "tags": [
                      { "attributes": { "name": { "en": "Action" } } },
                      { "attributes": { "name": { "en": "Long Strip" } } }
                    ]
                  },
                  "relationships": [
                    { "type": "cover_art", "attributes": { "fileName": "cover1.jpg" } }
                  ]
                }
              ]
            }
        """.trimIndent()

        val items = MangaDexSourceClient.parseMangaSearchResponse(sampleJson)
        assertEquals(1, items.size)
        val item = items.first()
        assertEquals("abc-123", item.id)
        assertEquals("النصل الوحيد", item.titleAr)
        assertEquals("Solo Blade", item.titleEn)
        assertEquals(MediaType.WEBTOON, item.type)
        assertTrue(item.coverUrl.contains("cover1.jpg"))
        assertTrue(item.isRealSource)
    }

    @Test
    fun parseChaptersAndPagesResponse_buildsValidUrls() {
        val chapterJson = """
            {
              "data": [
                {
                  "id": "ch-99",
                  "attributes": {
                    "chapter": "12",
                    "translatedLanguage": "ar",
                    "title": "البداية",
                    "pages": 18
                  }
                }
              ]
            }
        """.trimIndent()

        val chapters = MangaDexSourceClient.parseChaptersResponse("abc-123", chapterJson)
        assertEquals(1, chapters.size)
        assertEquals("ch-99", chapters.first().id)
        assertEquals(18, chapters.first().pageCount)

        val atHomeJson = """
            {
              "baseUrl": "https://uploads.mangadex.org",
              "chapter": {
                "hash": "deadbeef",
                "dataSaver": ["p1.jpg", "p2.jpg"]
              }
            }
        """.trimIndent()
        val pages = MangaDexSourceClient.parseAtHomePagesResponse(atHomeJson, dataSaver = true)
        assertEquals(2, pages.size)
        assertEquals("https://uploads.mangadex.org/data-saver/deadbeef/p1.jpg", pages.first())
    }

    @Test
    fun parseExtensionIndexMinJson_extractsMetadata() {
        val repoJson = """
            [
              { "pkg": "eu.kanade.tachiyomi.extension.ar.sample", "name": "Arabic Reader", "version": "1.4.2", "lang": "ar" }
            ]
        """.trimIndent()

        val parsed = ExtensionRepoClient.parseIndexMinJson("repo_1", ExtensionType.MIHON, repoJson)
        assertEquals(1, parsed.size)
        assertEquals("eu.kanade.tachiyomi.extension.ar.sample", parsed.first().id)
        assertEquals("1.4.2", parsed.first().version)
        assertEquals("ar", parsed.first().language)
    }

    @Test
    fun cloudTranslationClient_buildsPayloadAndParsesReply() {
        val payload = CloudTranslationClient.buildChatCompletionPayload(
            lines = listOf("Let's go!"),
            contextSummary = "Chapter 1 battle",
            sourceLang = "en",
            targetLang = "ar",
            model = "gpt-4o-mini",
        )
        assertTrue(payload.contains("gpt-4o-mini"))
        assertTrue(payload.contains("Modern Standard Arabic"))

        val responseJson = """
            {
              "choices": [
                { "message": { "content": "لننطلق!" } }
              ]
            }
        """.trimIndent()
        assertEquals("لننطلق!", CloudTranslationClient.parseChatCompletionContent(responseJson))
    }
}
