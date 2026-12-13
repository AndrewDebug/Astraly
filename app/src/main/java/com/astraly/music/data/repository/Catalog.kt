package com.astraly.music.data.repository

import com.astraly.music.domain.model.Track
import com.astraly.music.domain.repository.*

class Catalog(private val provider: MusicProvider) : MusicRepository {
    override suspend fun resolve(track: Track) = provider.resolve(track)

    override suspend fun search(query: String): List<Track> = firstPage(query).items

    override suspend fun firstPage(query: String): SearchPage =
        if (query.isBlank()) SearchPage(emptyList())
        else unique(provider.firstPage(query.trim()), emptySet())

    private fun unique(page: SearchPage, seen: Set<String>): SearchPage {
        val items = page.items.distinctBy { it.id }.filterNot { it.id in seen }
        val more = page.next ?: return SearchPage(items)
        val ids = seen + items.map { it.id }
        return SearchPage(items) { unique(more(), ids) }
    }
}
