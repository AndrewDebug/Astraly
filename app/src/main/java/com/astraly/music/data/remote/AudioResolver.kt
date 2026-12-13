package com.astraly.music.data.remote

import com.astraly.music.domain.model.PlaybackTarget
import com.astraly.music.domain.model.Track
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private val videoHosts = setOf("youtube.com", "youtube-nocookie.com", "youtu.be", "googlevideo.com")

internal fun audioUrl(value: String): HttpUrl? = value.toHttpUrlOrNull()?.takeIf { url ->
    val host = url.host.trimEnd('.')
    url.isHttps && url.username.isEmpty() && url.password.isEmpty() &&
        videoHosts.none { host == it || host.endsWith(".$it") }
}?.newBuilder()?.fragment(null)?.build()

// Check the container as well as the header. The final decoder choice belongs to ExoPlayer.
internal fun audioType(type: String?, bytes: ByteArray): String? {
    val mime = type?.substringBefore(';')?.trim()?.lowercase().orEmpty()
    if (!mime.startsWith("audio/") && mime != "application/octet-stream" && mime != "application/ogg") return null
    if (bytes.size < 12) return null
    val header = bytes.toString(Charsets.ISO_8859_1)
    return when {
        header.startsWith("RIFF") && header.startsWith("WAVE", 8) -> "audio/wav"
        header.startsWith("fLaC") -> "audio/flac"
        header.startsWith("OggS") && ("OpusHead" in header || "vorbis" in header || "FLAC" in header) -> "audio/ogg"
        header.startsWith("ftyp", 4) && (mime == "audio/mp4" || mime == "audio/x-m4a" ||
            header.startsWith("M4A ", 8)) -> "audio/mp4"
        header.startsWith("ID3") -> if (mime == "audio/aac") mime else "audio/mpeg"
        bytes[0].toInt() == -1 && (bytes[1].toInt() and 0xe0) == 0xe0 ->
            if ((bytes[1].toInt() and 6) == 0) "audio/aac" else "audio/mpeg"
        else -> null
    }
}

class AudioResolver {
    private val client = OkHttpClient.Builder().followRedirects(false)
        .callTimeout(12, TimeUnit.SECONDS).build()

    fun directLink(value: String): Track {
        val url = audioUrl(value) ?: throw SearchFailure("Use um link HTTPS direto de áudio autorizado.")
        val id = "audio-" + UUID.nameUUIDFromBytes(url.toString().toByteArray())
        val title = url.pathSegments.lastOrNull()?.takeIf { it.isNotBlank() } ?: "Áudio online"
        return Track(id, title, url.host, audioUri = url.toString())
    }

    suspend fun resolve(track: Track): PlaybackTarget.Audio {
        val uri = track.audioUri.orEmpty()
        if (uri.startsWith("content://") || uri.startsWith("android.resource://")) {
            return PlaybackTarget.Audio(track)
        }
        var url = audioUrl(uri) ?: throw SearchFailure("Endereço de áudio inválido.")
        repeat(4) {
            val request = Request.Builder().url(url).header("Range", "bytes=0-63").build()
            val probe = inspect(request)
            if (probe.redirect != null) {
                url = url.resolve(probe.redirect)?.toString()?.let(::audioUrl)
                    ?: throw SearchFailure("Redirecionamento de áudio inválido.")
            } else {
                return PlaybackTarget.Audio(track.copy(audioUri = url.toString(), audioMime = probe.mime))
            }
        }
        throw SearchFailure("Muitos redirecionamentos na fonte de áudio.")
    }

    private data class Probe(val mime: String? = null, val redirect: String? = null)

    private suspend fun inspect(request: Request): Probe = suspendCancellableCoroutine { result ->
        val call = client.newCall(request)
        result.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = result.resumeWith(Result.failure(e))

            override fun onResponse(call: Call, response: Response) {
                result.resumeWith(runCatching {
                    response.use {
                        if (it.isRedirect) return@use Probe(redirect = it.header("Location")
                            ?: throw SearchFailure("Redirecionamento sem destino."))
                        if (it.code !in listOf(200, 206)) throw SearchFailure("Áudio indisponível (HTTP ${it.code}).")
                        val mime = audioType(it.header("Content-Type"), it.peekBody(64).bytes())
                            ?: throw SearchFailure("O link não contém áudio direto em formato compatível.")
                        Probe(mime = mime)
                    }
                })
            }
        })
    }
}
