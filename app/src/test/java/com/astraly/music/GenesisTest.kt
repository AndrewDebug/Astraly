package com.astraly.music

import com.astraly.music.data.remote.*
import com.astraly.music.data.repository.Catalog
import com.astraly.music.domain.model.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GenesisTest {
    private val item = Track("abcdefghijk", "Título", "Canal")

    @Test fun normalizesQueryAndSkipsBlanks() = runBlocking {
        val queries = mutableListOf<String>()
        val catalog = Catalog {
            queries.add(it)
            listOf(item, item)
        }
        assertTrue(catalog.search("  ").isEmpty())
        assertEquals(listOf(item), catalog.search("  Red Hot Chili Peppers  "))
        assertEquals(listOf("Red Hot Chili Peppers"), queries)
    }

    @Test fun convertsMetadata() {
        val data = JSONObject("""{"id":"abcdefghijk","snippet":{"title":"Título","channelTitle":"Canal",
            "thumbnails":{"medium":{"url":"https://example.org/image"}}},"contentDetails":{"duration":"PT1H3M2S"}}""")
        assertEquals(item.copy(cover = "https://example.org/image", seconds = 3782), decodeVideo(data))
        data.remove("contentDetails")
        assertNull(decodeVideo(data)?.seconds)
        assertNull(decodeVideo(JSONObject()))
        assertEquals("1:03:02", clock(3782))
    }

    @Test fun missingCredentialReportsBlockedSearch() {
        val failure = assertThrows(SearchFailure::class.java) {
            runBlocking { Catalog(YouTube { "" }).search("Red Hot Chili Peppers I Could Die for You") }
        }
        assertTrue(failure.message.orEmpty().contains("Data API"))
    }

    @Test fun distinguishesQuotaFromAccessAndServiceFailures() {
        val quota = """{"error":{"errors":[{"reason":"quotaExceeded"}]}}"""
        assertTrue(providerFailure(403, quota).message.orEmpty().contains("Cota"))
        assertTrue(providerFailure(403, "{}").message.orEmpty().contains("negada"))
        assertTrue(providerFailure(503, "<html>").message.orEmpty().contains("503"))
    }

    @Test fun youtubeMetadataStaysOutOfAudioQueue() {
        val data = JSONObject("""{"id":"abcdefghijk","snippet":{"title":"Título","channelTitle":"Canal"},
            "status":{"embeddable":true,"privacyStatus":"public"}}""")
        val track = requireNotNull(decodeVideo(data))
        assertTrue(audioQueue(listOf(track)).isEmpty())
        assertEquals(track.id, sharedVideo("https://www.youtube.com/watch?v=" + track.id))
        val status = data.getJSONObject("status")
        status.put("embeddable", false)
        assertNull(decodeVideo(data))
        status.put("embeddable", true).put("privacyStatus", "private")
        assertNull(decodeVideo(data))
        status.put("privacyStatus", "public")
        data.getJSONObject("snippet").put("title", JSONObject.NULL)
        assertNull(decodeVideo(data))
    }

    @Test fun acceptsOnlyVideoLinks() {
        assertEquals(item.id, sharedVideo("Veja https://youtu.be/abcdefghijk?t=3"))
        assertEquals(item.id, sharedVideo("https://music.youtube.com/watch?v=abcdefghijk&list=x"))
        assertNull(sharedVideo("https://youtube.com.example.org/watch?v=abcdefghijk"))
    }

    @Test fun keepsOrderAndExcludesEmbeddedVideo() {
        val first = item.copy(id = "a", audioUri = "content://media/1")
        val second = first.copy(id = "b", audioUri = "content://media/2")
        assertEquals(listOf(first, second), audioQueue(listOf(item, first, second, first)))
    }
}
