package com.astraly.music.domain.repository

import com.astraly.music.domain.model.Track

class SearchPage(val items: List<Track>, val next: (suspend () -> SearchPage)? = null)

fun interface MusicProvider {
    suspend fun search(query: String): List<Track>
    suspend fun firstPage(query: String): SearchPage = SearchPage(search(query))
}

interface MusicRepository {
    suspend fun search(query: String): List<Track>
    suspend fun firstPage(query: String): SearchPage
}
