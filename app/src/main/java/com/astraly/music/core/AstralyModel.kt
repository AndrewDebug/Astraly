package com.astraly.music.core

import android.app.Application
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.astraly.music.R
import com.astraly.music.data.remote.*
import com.astraly.music.data.repository.Catalog
import com.astraly.music.domain.model.Track
import com.astraly.music.domain.model.PlaybackTarget
import com.astraly.music.domain.repository.MusicRepository
import com.astraly.music.domain.repository.SearchPage
import com.astraly.music.playback.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

private val Context.settings by preferencesDataStore("settings")
private val black = booleanPreferencesKey("amoled")

data class SearchState(
    val loading: Boolean = false,
    val completed: Boolean = false,
    val items: List<Track> = emptyList(),
    val error: String? = null,
    val hasMore: Boolean = false,
    val query: String = ""
)

class AstralyModel(private val app: Application) : AndroidViewModel(app) {
    val player: Playback = SessionPlayback(app, viewModelScope)
    val amoled = app.settings.data.catch { emit(emptyPreferences()) }
        .map { it[black] ?: false }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val apiKey = MutableStateFlow("")
    val video = MutableStateFlow<String?>(null)
    val videoChoice = MutableStateFlow<Track?>(null)
    val resolving = MutableStateFlow<String?>(null)
    private val audio by lazy { AudioResolver() }
    private var selection: Job? = null
    private var searchSource: MusicRepository? = null
    val notice = MutableStateFlow<String?>(null)
    private val repository: MusicRepository = Catalog(NewPipeProvider())
    private val dataApi: MusicRepository = Catalog(YouTube { apiKey.value })
    private var nextPage: (suspend () -> SearchPage)? = null
    private val results = MutableStateFlow(SearchState())
    val search = results.asStateFlow()
    private var pending: Job? = null

    fun theme(value: Boolean) {
        viewModelScope.launch {
            try { app.settings.edit { it[black] = value } }
            catch (_: java.io.IOException) { notice.value = "Não foi possível salvar o tema." }
        }
    }

    fun submit(query: String) {
        cancelSelection()
        pending?.cancel()
        searchSource = null
        nextPage = null
        val id = sharedVideo(query)
        if (id != null || query.isBlank()) {
            results.value = SearchState()
            if (id != null) offerVideo(id)
            return
        }
        if (query.contains("https://", true) || query.contains("http://", true)) {
            results.value = try {
                SearchState(completed = true, items = listOf(audio.directLink(query.trim())))
            } catch (e: SearchFailure) {
                SearchState(error = e.message)
            }
            return
        }
        val source = if (apiKey.value.isBlank()) repository else dataApi
        searchSource = source
        load(SearchState(query = query.trim())) { source.firstPage(query) }
    }

    fun loadMore() {
        val current = results.value
        val next = nextPage ?: return
        if (!current.loading) load(current, next)
    }

    private fun load(previous: SearchState, request: suspend () -> SearchPage) {
        results.value = previous.copy(loading = true, error = null)
        pending = viewModelScope.launch {
            try {
                val page = request()
                ensureActive()
                nextPage = page.next
                results.value = previous.copy(completed = true, items = previous.items + page.items,
                    error = null, hasMore = page.next != null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val message = when (e) {
                    is SearchFailure -> e.message
                    is java.io.IOException -> "Falha na conexão com o YouTube. Tente novamente."
                    else -> "Não foi possível interpretar a resposta do YouTube."
                }
                results.value = previous.copy(error = message)
            }
        }
    }

    private fun cancelSelection() {
        selection?.cancel()
        resolving.value = null
        videoChoice.value = null
    }

    fun offerVideo(id: String) {
        cancelSelection()
        videoChoice.value = Track(id, "Vídeo do YouTube", "")
    }

    fun openVideo() {
        val requested = videoChoice.value ?: return
        videoChoice.value = null
        player.pause()
        video.value = requested.id
    }

    fun selectResult(track: Track) {
        cancelSelection()
        val source = searchSource
        resolving.value = track.id
        selection = viewModelScope.launch {
            try {
                val target = withContext(Dispatchers.IO) {
                    if (source == null) audio.resolve(track) else when (val resolved = source.resolve(track)) {
                        is PlaybackTarget.Audio -> audio.resolve(resolved.track)
                        else -> resolved
                    }
                }
                ensureActive()
                when (target) {
                    is PlaybackTarget.OfficialVideo -> videoChoice.value = track.copy(id = target.id)
                    is PlaybackTarget.Audio -> {
                        if (player.state.value.ready) player.playResolved(target.track)
                        else notice.value = "Serviço de áudio indisponível. Tente novamente."
                    }
                    null -> notice.value = "Nenhuma fonte de reprodução disponível."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                notice.value = (e as? SearchFailure)?.message ?: "Não foi possível verificar a mídia. Confira a conexão."
            } finally {
                if (isActive) resolving.value = null
            }
        }
    }

    private fun startAudio(tracks: List<Track>) {
        if (!player.state.value.ready) {
            notice.value = "Serviço de áudio indisponível. Tente novamente."
        } else if (tracks.isEmpty()) {
            notice.value = "Nenhum arquivo de áudio acessível."
        } else {
            player.start(tracks)
        }
    }

    private fun resource(id: Int) = "android.resource://${app.packageName}/$id"
    fun genesis() {
        cancelSelection()
        startAudio(listOf(
            Track("orbita", "Órbita", "Astraly • Genesis", resource(R.raw.orbita_cover), 36, resource(R.raw.orbita)),
            Track("aurora", "Aurora", "Astraly • Genesis", resource(R.raw.aurora_cover), 36, resource(R.raw.aurora))
        ))
    }

    fun openFiles(files: List<Uri>) {
        if (files.isEmpty()) return
        cancelSelection()
        selection = viewModelScope.launch {
            val tracks = withContext(Dispatchers.IO) {
                files.filter { it.scheme == "content" }.map { uri ->
                    val label = runCatching {
                        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                            ?.use { if (it.moveToFirst()) it.getString(0) else null }
                    }.getOrNull() ?: uri.lastPathSegment.orEmpty()
                    val metadata = runCatching {
                        val reader = MediaMetadataRetriever()
                        try {
                            reader.setDataSource(app, uri)
                            reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) to
                                reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        } finally { reader.release() }
                    }.getOrNull()
                    val id = "local-" + java.util.UUID.nameUUIDFromBytes(uri.toString().toByteArray())
                    Track(id, metadata?.first ?: label, metadata?.second ?: "Arquivo local", audioUri = uri.toString())
                }
            }
            if (video.value == null) startAudio(tracks)
        }
    }
    override fun onCleared() { player.close() }
}
