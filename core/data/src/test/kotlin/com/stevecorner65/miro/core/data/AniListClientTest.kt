package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ContentStatus
import com.stevecorner65.miro.core.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AniListClientTest {

    @Test
    fun parseSearchResponse_extractsAnimeMetadataAndStripsHtml() {
        val sample = """
            {
              "data": {
                "Page": {
                  "media": [
                    {
                      "id": 21,
                      "type": "ANIME",
                      "status": "RELEASING",
                      "episodes": 1100,
                      "averageScore": 87,
                      "genres": ["Action", "Adventure"],
                      "description": "<p>Great voyage.</p>",
                      "title": { "romaji": "One Piece", "english": "One Piece", "native": "ワンピース" },
                      "coverImage": { "large": "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/21.jpg" }
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val result = AniListClient.parseSearchResponse(sample)
        assertEquals(1, result.size)
        val item = result.first()
        assertEquals("anilist_21", item.id)
        assertEquals(MediaType.ANIME, item.type)
        assertEquals(ContentStatus.ONGOING, item.status)
        assertEquals(1100, item.totalUnits)
        assertEquals(8.7, item.rating, 0.01)
        assertEquals("Great voyage.", item.synopsisEn)
        assertTrue(item.coverUrl.contains("anilist.co"))
        assertTrue(item.isRealSource)
    }
}
