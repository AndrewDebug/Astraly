package com.astraly.music

import com.astraly.music.data.remote.*
import com.astraly.music.data.repository.Catalog
import com.astraly.music.domain.model.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ResolutionTest {
    @Test fun youtubeRequiresAnExplicitVideoTarget() = runBlocking {
        val track = Track("5hEjkH2DF5c", "I Could Die for You", "Red Hot Chili Peppers")
        val target = PlaybackTarget.OfficialVideo(track.id)
        assertEquals(target, Catalog(NewPipeProvider()).resolve(track))
        assertEquals(target, Catalog(YouTube { "" }).resolve(track))
        assertNull(Catalog(NewPipeProvider()).resolve(track.copy(id = "not-a-video-id")))
        assertTrue(audioQueue(listOf(track)).isEmpty())
    }

    @Test fun parsesOnlySupportedLinks() {
        assertEquals("5hEjkH2DF5c", sharedVideo("https://www.youtube.com/watch?list=RD&v=5hEjkH2DF5c&t=8"))
        assertEquals("5hEjkH2DF5c", sharedVideo("https://youtu.be/5hEjkH2DF5c?si=abc"))
        assertNull(sharedVideo("https://example.org/?next=https://youtu.be/5hEjkH2DF5c"))
        assertNull(sharedVideo("https://youtube.com/watch?v=5hEjkH2DF5c.extra"))
        assertNull(audioUrl("https://music.youtube.com/watch?v=5hEjkH2DF5c"))
        assertNull(audioUrl("https://example.googlevideo.com/sound.mp3"))
        assertNull(audioUrl("http://example.org/test.wav"))
        assertNull(audioUrl("file:///data/test.wav"))
    }

    @Test fun rejectsUnverifiedLinksAndHtml() {
        val link = AudioResolver().directLink("https://example.org/file.mp3?test=1#part")
        assertEquals("https://example.org/file.mp3?test=1", link.audioUri)
        assertFalse(link.id.contains("test=1"))
        assertTrue(audioQueue(listOf(link)).isEmpty())
        assertNull(audioType("audio/mpeg", "<html>Access denied</html>".toByteArray()))
        assertNull(audioType("text/html", "RIFF0000WAVE".toByteArray()))
    }

    @Test fun resolvesNativeUrisWithOriginalIds() = runBlocking {
        val resolver = AudioResolver()
        val track = Track("orbita", "Órbita", "Astraly", audioUri = "android.resource://com.astraly.music/1")
        val file = track.copy(id = "file", audioUri = "content://media/2")
        val tracks = listOf(track, file).map { resolver.resolve(it).track }
        assertEquals(listOf("orbita", "file"), audioQueue(tracks).map { it.id })
    }
}
