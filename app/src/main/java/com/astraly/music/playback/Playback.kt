package com.astraly.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.*
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.astraly.music.domain.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class PlaybackState(
    val ready: Boolean = false,
    val queue: List<Track> = emptyList(),
    val index: Int = -1,
    val playing: Boolean = false,
    val playRequested: Boolean = false,
    val seekable: Boolean = false,
    val artwork: ByteArray? = null,
    val buffering: Boolean = false,
    val position: Long = 0,
    val duration: Long = 0,
    val shuffle: Boolean = false,
    val repeat: Int = 0,
    val next: Boolean = false,
    val error: String? = null
) {
    val current get() = queue.getOrNull(index)
    val fraction get() = (position.toFloat() / duration.coerceAtLeast(1)).coerceIn(0f, 1f)
}

interface Playback {
    val state: StateFlow<PlaybackState>
    fun start(tracks: List<Track>)
    fun playResolved(track: Track)
    fun toggle()
    fun pause()
    fun seek(fraction: Float)
    fun next()
    fun previous()
    fun shuffle()
    fun repeat()
    fun select(index: Int)
    fun remove(index: Int)
    fun close()
}

class SessionPlayback(context: Context, scope: CoroutineScope) : Playback, Player.Listener {
    private val mutable = MutableStateFlow(PlaybackState())
    override val state = mutable.asStateFlow()
    private var player: MediaController? = null
    private val token = SessionToken(context, ComponentName(context, MusicService::class.java))
    private val future = MediaController.Builder(context, token).buildAsync()
    private var closed = false

    init {
        future.addListener({
            if (!closed) {
                runCatching { future.get() }.onSuccess {
                    player = it
                    it.addListener(this)
                    sync(it)
                }.onFailure {
                    mutable.value = PlaybackState(error = "Falha ao conectar ao serviço de áudio.")
                }
            }
        }, ContextCompat.getMainExecutor(context))
        scope.launch {
            while (isActive) {
                delay(400)
                player?.takeIf { it.isPlaying }?.let { p ->
                    mutable.update { it.copy(position = p.currentPosition.coerceAtLeast(0)) }
                }
            }
        }
    }

    override fun onEvents(player: Player, events: Player.Events) = sync(player)

    private fun sync(p: Player) {
        val queue = List(p.mediaItemCount) { index ->
            val item = p.getMediaItemAt(index)
            val meta = if (index == p.currentMediaItemIndex) p.mediaMetadata else item.mediaMetadata
            Track(item.mediaId, meta.title?.toString().orEmpty(), meta.artist?.toString().orEmpty(),
                meta.artworkUri?.toString(), audioUri = item.localConfiguration?.uri?.toString(),
                audioMime = item.localConfiguration?.mimeType)
        }
        mutable.value = PlaybackState(
            ready = true, queue = queue, index = p.currentMediaItemIndex,
            playing = p.isPlaying,
            playRequested = p.playWhenReady && p.playbackState != Player.STATE_ENDED && p.playerError == null,
            seekable = p.isCurrentMediaItemSeekable && p.duration > 0,
            artwork = p.mediaMetadata.artworkData,
            buffering = p.playbackState == Player.STATE_BUFFERING,
            position = p.currentPosition.coerceAtLeast(0), duration = p.duration.coerceAtLeast(0),
            shuffle = p.shuffleModeEnabled, repeat = p.repeatMode, next = p.hasNextMediaItem(),
            error = p.playerError?.let {
                when (it.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Falha na conexão. Toque em reproduzir para tentar novamente."
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "O servidor recusou o áudio ou o link expirou."
                    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                    PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> "Arquivo inacessível. Selecione-o novamente."
                    else -> "Falha no áudio (${it.errorCodeName}). Tente novamente ou escolha outra faixa."
                }
            }
        )
    }

    private fun mediaItem(track: Track): MediaItem {
        val metadata = MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist)
            .setArtworkUri(track.cover?.let(Uri::parse)).build()
        return MediaItem.Builder().setMediaId(track.id).setUri(requireNotNull(track.audioUri))
            .setMimeType(track.audioMime).setMediaMetadata(metadata).build()
    }

    override fun playResolved(track: Track) {
        val item = audioQueue(listOf(track)).singleOrNull()?.let(::mediaItem) ?: return
        player?.run {
            val found = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == item.mediaId }
            val index = found ?: mediaItemCount
            if (found == null) addMediaItem(item) else replaceMediaItem(index, item)
            seekToDefaultPosition(index)
            prepare()
            play()
        }
    }

    override fun start(tracks: List<Track>) {
        val items = audioQueue(tracks).map(::mediaItem)
        if (items.isEmpty()) return
        player?.run {
            setMediaItems(items)
            prepare()
            play()
        }
    }

    override fun toggle() {
        player?.run {
            if (state.value.playRequested) pause() else {
                if (playbackState == Player.STATE_ENDED) seekToDefaultPosition()
                if (playbackState == Player.STATE_IDLE) prepare()
                play()
            }
        }
    }
    override fun pause() { player?.pause() }
    override fun seek(fraction: Float) {
        val current = state.value
        if (current.seekable) player?.seekTo((current.duration * fraction.coerceIn(0f, 1f)).toLong())
    }
    override fun next() { player?.run { if (hasNextMediaItem()) select(nextMediaItemIndex) } }
    override fun previous() {
        player?.run {
            if (hasPreviousMediaItem()) select(previousMediaItemIndex)
            else if (isCurrentMediaItemSeekable) seekTo(0)
        }
    }
    override fun shuffle() { player?.run { shuffleModeEnabled = !shuffleModeEnabled } }
    override fun repeat() {
        player?.run {
            repeatMode = when (repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }
    override fun select(index: Int) {
        player?.run {
            if (index in 0 until mediaItemCount) {
                seekToDefaultPosition(index)
                prepare()
                play()
            }
        }
    }
    override fun remove(index: Int) {
        player?.run {
            if (index !in 0 until mediaItemCount) return
            if (mediaItemCount == 1) {
                pause()
                stop()
                clearMediaItems()
            } else removeMediaItem(index)
        }
    }
    override fun close() {
        closed = true
        player?.removeListener(this)
        MediaController.releaseFuture(future)
    }
}
