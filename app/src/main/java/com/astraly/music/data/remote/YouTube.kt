package com.astraly.music.data.remote

import com.astraly.music.domain.model.Track
import com.astraly.music.domain.model.PlaybackTarget
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import com.astraly.music.domain.repository.MusicProvider
import java.io.IOException
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONException
import org.json.JSONObject

private val videoId = Regex("[A-Za-z0-9_-]{11}")
private val link = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
private val youtubeHosts = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com",
    "youtube-nocookie.com", "www.youtube-nocookie.com")

fun sharedVideo(text: String): String? = link.findAll(text).firstNotNullOfOrNull { match ->
    val url = match.value.trimEnd('.', ',', ')', ']').toHttpUrlOrNull() ?: return@firstNotNullOfOrNull null
    if (url.username.isNotEmpty() || url.password.isNotEmpty()) return@firstNotNullOfOrNull null
    val parts = url.pathSegments
    val id = when {
        url.host == "youtu.be" || url.host == "www.youtu.be" -> parts.firstOrNull()
        url.host !in youtubeHosts -> null
        parts.firstOrNull() == "watch" -> url.queryParameter("v")
        parts.firstOrNull() in setOf("embed", "shorts", "live") -> parts.getOrNull(1)
        else -> null
    }
    id?.takeIf(videoId::matches)
}

internal fun officialVideo(track: Track) =
    track.id.takeIf(videoId::matches)?.let { PlaybackTarget.OfficialVideo(it) }

class SearchFailure(message: String) : IOException(message)

internal fun providerFailure(code: Int, body: String): SearchFailure {
    val reason = runCatching {
        JSONObject(body).optJSONObject("error")?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason")
    }.getOrNull()
    return SearchFailure(when {
        reason == "quotaExceeded" || reason == "dailyLimitExceeded" -> "Cota do YouTube esgotada. Tente mais tarde."
        code == 429 || reason == "rateLimitExceeded" -> "Muitas consultas. Aguarde e tente novamente."
        code == 401 || code == 403 -> "Consulta negada pelo YouTube. Verifique a autorização da Data API v3."
        code == 400 -> "Consulta inválida. Confira o termo de pesquisa e a chave da API."
        else -> "YouTube indisponível (HTTP $code)."
    })
}

internal fun decodeVideo(item: JSONObject): Track? {
    val id = item.optString("id")
    val snippet = item.optJSONObject("snippet") ?: return null
    val status = item.optJSONObject("status")
    if (status?.optBoolean("embeddable", true) == false || status?.optString("privacyStatus") == "private") return null
    val title = (snippet.opt("title") as? String)?.trim() ?: return null
    if (!videoId.matches(id) || title.isBlank()) return null
    val images = snippet.optJSONObject("thumbnails")
    val cover = listOf("medium", "high", "default").firstNotNullOfOrNull {
        images?.optJSONObject(it)?.optString("url")?.takeIf { url -> url.startsWith("https://") }
    }
    val duration = item.optJSONObject("contentDetails")?.optString("duration")
    val seconds = runCatching { Duration.parse(duration).seconds }.getOrNull()?.takeIf { it > 0 }
    return Track(id, title, (snippet.opt("channelTitle") as? String).orEmpty(), cover, seconds)
}

class YouTube(private val key: () -> String) : MusicProvider {
    override suspend fun resolve(track: Track) = officialVideo(track)

    private val http = OkHttpClient.Builder().callTimeout(18, TimeUnit.SECONDS)
        .followRedirects(false).build()

    private suspend fun request(path: String, token: String, vararg params: Pair<String,String>): List<JSONObject> {
        val url = "https://www.googleapis.com/youtube/v3/$path".toHttpUrl().newBuilder()
        params.forEach { (k,v) -> url.addQueryParameter(k,v) }
        val call = http.newCall(Request.Builder().url(url.build()).header("X-Goog-Api-Key", token).build())
        return suspendCancellableCoroutine { result ->
            result.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    result.resumeWith(Result.failure(e))
                }
                override fun onResponse(call: Call, response: Response) {
                    result.resumeWith(runCatching {
                        response.use {
                            val body = it.body?.string().orEmpty()
                            if (!it.isSuccessful) throw providerFailure(it.code, body)
                            try {
                                val items = JSONObject(body).getJSONArray("items")
                                List(items.length()) { index -> items.getJSONObject(index) }
                            } catch (_: JSONException) {
                                throw SearchFailure("Resposta inválida do YouTube. Tente novamente.")
                            }
                        }
                    })
                }
            })
        }
    }

    override suspend fun search(query: String): List<Track> = withContext(Dispatchers.Default) {
        val token = key().trim()
        if (token.isEmpty()) throw SearchFailure("Informe sua chave da YouTube Data API v3 em Configurações ou pesquise no YouTube.")
        val matches = request("search", token, "part" to "snippet", "q" to query, "type" to "video",
            "videoEmbeddable" to "true", "videoSyndicated" to "true",
            "maxResults" to "20", "relevanceLanguage" to "pt")
        if (matches.isEmpty()) return@withContext emptyList()
        val ids = matches.mapNotNull {
            it.optJSONObject("id")?.optString("videoId")?.takeIf(videoId::matches)
        }.distinct()
        if (ids.isEmpty()) throw SearchFailure("O YouTube retornou resultados sem identificadores válidos.")
        val videos = request("videos", token, "part" to "snippet,contentDetails,status", "id" to ids.joinToString(","))
            .mapNotNull(::decodeVideo).associateBy { it.id }
        ids.mapNotNull(videos::get).ifEmpty {
            throw SearchFailure("Os vídeos encontrados estão indisponíveis para reprodução incorporada.")
        }
    }
}
