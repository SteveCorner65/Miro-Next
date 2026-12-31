package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ExtensionInfo
import com.stevecorner65.miro.core.model.ExtensionType
import com.stevecorner65.miro.core.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiSourceAndAuthTest {

    @Test
    fun parsesJikanAnimeSearchAndEpisodesHonestly() {
        val searchJson = """
            {
              "data": [
                {
                  "mal_id": 52991,
                  "title": "Sousou no Frieren",
                  "title_english": "Frieren: Beyond Journey's End",
                  "title_japanese": "葬送のフリーレン",
                  "episodes": 28,
                  "score": 9.3,
                  "status": "Finished Airing",
                  "synopsis": "An elf mage reflects on friendship.",
                  "genres": [{"name": "Adventure"}, {"name": "Drama"}],
                  "images": {"jpg": {"large_image_url": "https://cdn.example/frieren.jpg"}}
                }
              ]
            }
        """.trimIndent()
        val items = JikanAnimeClient.parseAnimeSearchResponse(searchJson)
        assertEquals(1, items.size)
        assertEquals("jikan_anime_52991", items.first().id)
        assertEquals(MediaType.ANIME, items.first().type)
        assertEquals(28, items.first().totalUnits)
        assertEquals(9.3, items.first().rating, 0.01)

        val epJson = """
            {
              "data": [
                {"mal_id": 1, "title": "The Journey's End"},
                {"mal_id": 2, "title": "It Didn't Have to Be Magic"}
              ]
            }
        """.trimIndent()
        val episodes = JikanAnimeClient.parseEpisodesResponse("jikan_anime_52991", epJson)
        assertEquals(2, episodes.size)
        // Must NOT fabricate stream URLs or fake qualities
        assertTrue(episodes.first().streamUrl.isBlank())
        assertTrue(episodes.first().availableQualities.isEmpty())
    }

    @Test
    fun parsesKitsuAnimeResponse() {
        val kitsuJson = """
            {
              "data": [
                {
                  "id": "1",
                  "attributes": {
                    "canonicalTitle": "Cowboy Bebop",
                    "titles": {"en": "Cowboy Bebop", "ja_jp": "カウボーイビバップ"},
                    "synopsis": "Space bounty hunters.",
                    "averageRating": "82.5",
                    "status": "finished",
                    "episodeCount": 26,
                    "posterImage": {"medium": "https://media.kitsu.io/bebop.jpg"}
                  }
                }
              ]
            }
        """.trimIndent()
        val items = KitsuClient.parseSearchResponse(kitsuJson, MediaType.ANIME)
        assertEquals(1, items.size)
        assertEquals("Cowboy Bebop", items.first().titleEn)
        assertEquals(26, items.first().totalUnits)
        assertEquals(8.25, items.first().rating, 0.01)
    }

    @Test
    fun malPkceBuildsValidAuthorizeUrlAndParsesTokens() {
        val client = MyAnimeListAuthClient()
        val verifier = client.generateCodeVerifier(64)
        assertEquals(64, verifier.length)

        val url = client.buildAuthorizeUrl(
            clientId = "demo_client_id",
            redirectUri = "miro://oauth/mal",
            codeChallenge = verifier,
            state = "xyz123",
        )
        assertTrue(url.startsWith("https://myanimelist.net/v1/oauth2/authorize"))
        assertTrue(url.contains("code_challenge_method=plain"))
        assertTrue(url.contains("client_id=demo_client_id"))

        val token = MyAnimeListAuthClient.parseTokenResponse(
            """{"access_token":"abc","refresh_token":"def","expires_in":3600}""",
        )
        assertEquals("abc", token.accessToken)
        assertEquals("def", token.refreshToken)
        assertEquals(3600, token.expiresInSeconds)
    }

    @Test
    fun extensionSecurityValidatorRejectsHttpLocalhostAndInProcessExecution() {
        assertFalse(ExtensionSecurityValidator.validateRepoUrl("http://example.com/index.min.json").allowedToFetchMetadata)
        assertFalse(ExtensionSecurityValidator.validateRepoUrl("https://localhost/index.min.json").allowedToFetchMetadata)
        assertTrue(ExtensionSecurityValidator.validateRepoUrl("https://raw.githubusercontent.com/repo/index.min.json").allowedToFetchMetadata)

        val ext = ExtensionInfo("pkg.test", "Test", "1.0.0", ExtensionType.MIHON, "r1", "ar", signatureVerified = false)
        val exec = ExtensionSecurityValidator.validateExtensionExecution(ext)
        assertFalse(exec.allowedToExecuteInProcess)
        assertTrue(exec.reasons.isNotEmpty())
    }
}
