package com.astraly.music.domain.model

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val cover: String? = null,
    val seconds: Long? = null,
    val audioUri: String? = null,
    val audioMime: String? = null
)

sealed interface PlaybackTarget {
    data class Audio(val track: Track) : PlaybackTarget
    data class OfficialVideo(val id: String) : PlaybackTarget
}

fun audioQueue(items: List<Track>) = items.filter {
    val uri = it.audioUri.orEmpty()
    it.id.isNotBlank() && (uri.startsWith("content://") || uri.startsWith("android.resource://") ||
        (uri.startsWith("https://") && it.audioMime?.startsWith("audio/") == true))
}.distinctBy { it.id }

fun clock(seconds: Long): String {
    val h = seconds / 3600
    val m = seconds / 60 % 60
    val prefix = if (h > 0) "$h:" + m.toString().padStart(2, '0') else m.toString()
    return prefix + ":" + (seconds % 60).toString().padStart(2, '0')
}
