package com.astraly.music

import com.astraly.music.data.remote.youtubeTrack
import com.astraly.music.data.repository.Catalog
import com.astraly.music.domain.model.Track
import com.astraly.music.domain.model.audioQueue
import com.astraly.music.domain.repository.MusicProvider
import com.astraly.music.domain.repository.SearchPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.stream.ContentAvailability
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

class NewPipeTest {
    private val video = StreamInfoItem(0, "https://www.youtube.com/watch?v=jNQXAC9IVRw",
        "Me at the zoo", StreamType.VIDEO_STREAM).apply {
        uploaderName = "jawed"
        duration = 19
        thumbnails = listOf(Image("https://i.ytimg.com/vi/jNQXAC9IVRw/hqdefault.jpg",
            360, 480, Image.ResolutionLevel.MEDIUM))
    }

    @Test fun mapsPublicVideoForEmbedOnly() {
        val track = requireNotNull(youtubeTrack(video))
        assertEquals("jNQXAC9IVRw", track.id)
        assertEquals(video.name, track.title)
        assertEquals(video.uploaderName, track.artist)
        assertEquals(video.thumbnails.single().url, track.cover)
        assertEquals(19L, track.seconds)
        assertTrue(audioQueue(listOf(track)).isEmpty())
        video.duration = -1
        assertNull(youtubeTrack(video)?.seconds)
    }

    @Test fun excludesRestrictedMedia() {
        for (availability in listOf(ContentAvailability.PAID, ContentAvailability.MEMBERSHIP,
                ContentAvailability.UPCOMING)) {
            video.contentAvailability = availability
            assertNull(youtubeTrack(video))
        }
    }

    @Test fun paginationIsLazyAndDeduplicatesAcrossPages() = runBlocking {
        val track = requireNotNull(youtubeTrack(video))
        var loads = 0
        val catalog = Catalog(object : MusicProvider {
            override suspend fun search(query: String): List<Track> = listOf(track)
            override suspend fun firstPage(query: String) = SearchPage(search(query)) {
                loads++
                SearchPage(listOf(track, track))
            }
        })
        val first = catalog.firstPage("Me at the zoo")
        assertEquals(0, loads)
        assertEquals(listOf(track), first.items)
        val last = requireNotNull(first.next).invoke()
        assertTrue(last.items.isEmpty())
        assertNull(last.next)
        assertEquals(1, loads)
    }
}
