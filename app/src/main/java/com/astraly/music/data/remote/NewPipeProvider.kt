package com.astraly.music.data.remote

import com.astraly.music.domain.model.Track
import com.astraly.music.domain.repository.MusicProvider
import com.astraly.music.domain.repository.SearchPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.exceptions.ExtractionException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchExtractor
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.ContentAvailability
import org.schabi.newpipe.extractor.stream.StreamInfoItem

// NewPipe uses one process-wide downloader and localization.
private val youtube by lazy {
    NewPipe.init(ExtractorDownloader(), Localization("pt", "BR"))
    ServiceList.YouTube
}

internal fun youtubeTrack(item: StreamInfoItem): Track? {
    if (item.contentAvailability != ContentAvailability.UNKNOWN &&
        item.contentAvailability != ContentAvailability.AVAILABLE) return null
    val id = sharedVideo(item.url) ?: return null
    val title = item.name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val cover = item.thumbnails.filter { it.url.startsWith("https://") }
        .maxByOrNull { it.width }?.url
    // A public listing does not grant permission to extract an audio stream.
    return Track(id, title, item.uploaderName.orEmpty(), cover, item.duration.takeIf { it > 0 })
}

class NewPipeProvider : MusicProvider {
    // YouTube search identifies a video, not a grant for standalone audio.
    override suspend fun resolve(track: Track) = officialVideo(track)

    override suspend fun search(query: String) = firstPage(query).items

    override suspend fun firstPage(query: String): SearchPage = load(query, null)

    private suspend fun load(query: String, cursor: Page?): SearchPage = runInterruptible(Dispatchers.IO) {
        try {
            val extractor = youtube.getSearchExtractor(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
            val page = if (cursor == null) {
                extractor.fetchPage()
                extractor.initialPage
            } else extractor.getPage(cursor)
            val tracks = page.items.filterIsInstance<StreamInfoItem>().mapNotNull(::youtubeTrack)
            if (tracks.isEmpty() && page.errors.isNotEmpty()) {
                throw SearchFailure("O YouTube retornou dados que o NewPipe não conseguiu interpretar.")
            }
            val next = page.nextPage
            if (next != null && Page.isValid(next) && (next.id != cursor?.id || next.url != cursor?.url)) {
                SearchPage(tracks) { load(query, next) }
            } else SearchPage(tracks)
        } catch (_: SearchExtractor.NothingFoundException) {
            SearchPage(emptyList())
        } catch (_: ReCaptchaException) {
            throw SearchFailure("O YouTube limitou as consultas ou solicitou verificação. Tente mais tarde.")
        } catch (_: ExtractionException) {
            throw SearchFailure("Falha ao ler os resultados do YouTube. O NewPipe pode precisar de atualização.")
        }
    }
}
