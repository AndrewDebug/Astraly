package com.astraly.music.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.astraly.music.R
import com.astraly.music.domain.model.Track
import com.astraly.music.playback.*

@Composable
fun Action(icon: ImageVector, label: String, enabled: Boolean = true, active: Boolean = true, click: () -> Unit) {
    IconButton(onClick = click, enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(contentColor = with(MaterialTheme.colorScheme) {
            if (active) primary else onSurfaceVariant
        })) { Icon(icon, label) }
}

@Composable
fun Cover(track: Track, modifier: Modifier, artwork: ByteArray? = null) {
    val star = painterResource(R.drawable.star)
    AsyncImage(artwork ?: track.cover, null, modifier.clip(MaterialTheme.shapes.medium)
        .background(MaterialTheme.colorScheme.primaryContainer),
        placeholder = star, error = star, fallback = star, contentScale = ContentScale.Crop)
}

@Composable
fun TrackLabel(track: Track, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Transport(s: PlaybackState, player: Playback, large: Boolean = false) {
    val radius by animateDpAsState(if (s.playing) 18.dp else 28.dp, label = "Cantos")
    val label = if (s.playRequested) "Pausar" else "Reproduzir"
    val icon = if (s.playRequested) Icons.Default.Pause else Icons.Default.PlayArrow
    if (large) {
        FilledIconButton(onClick = player::toggle, shape = RoundedCornerShape(radius),
            modifier = Modifier.size(72.dp)) { Icon(icon, label, Modifier.size(38.dp)) }
    } else Action(icon, label, click = player::toggle)
}

@Composable
fun Mini(s: PlaybackState, player: Playback, expand: () -> Unit) {
    val item = s.current ?: return
    Surface(onClick = expand, shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
        Column {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Cover(item, Modifier.size(52.dp), s.artwork)
                TrackLabel(item, Modifier.weight(1f).padding(horizontal = 10.dp))
                Transport(s, player)
                Action(Icons.Default.SkipNext, "Próxima", s.next, click = player::next)
            }
            if (s.buffering) LinearProgressIndicator(Modifier.fillMaxWidth())
            else LinearProgressIndicator(progress = { s.fraction }, modifier = Modifier.fillMaxWidth())
        }
    }
}
