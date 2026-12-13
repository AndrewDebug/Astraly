package com.astraly.music.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.astraly.music.domain.model.clock
import com.astraly.music.playback.*
import com.astraly.music.ui.components.*

@Composable
fun FullPlayer(s: PlaybackState, player: Playback, queue: () -> Unit) {
    val item = s.current
    if (item == null) {
        Text("A fila está vazia.", Modifier.padding(24.dp))
        return
    }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.surfaceContainerHigh,
        colors.background))).verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Cover(item, Modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1f), s.artwork)
        Spacer(Modifier.height(24.dp))
        Text(item.title, style = MaterialTheme.typography.headlineSmall)
        Text(item.artist, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        var drag by remember(item.id) { mutableStateOf<Float?>(null) }
        if (s.buffering) LinearProgressIndicator(Modifier.fillMaxWidth())
        Slider(value = drag ?: s.fraction, onValueChange = { drag = it },
            enabled = s.seekable, onValueChangeFinished = {
                drag?.let(player::seek)
                drag = null
            })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(clock((drag?.let { (s.duration * it).toLong() } ?: s.position) / 1000))
            Text(clock(s.duration / 1000))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Action(Icons.Default.Shuffle, if (s.shuffle) "Desativar aleatório" else "Ativar aleatório",
                active = s.shuffle, click = player::shuffle)
            Action(Icons.Default.SkipPrevious, "Anterior", click = player::previous)
            Transport(s, player, true)
            Action(Icons.Default.SkipNext, "Próxima", s.next, click = player::next)
            Action(if (s.repeat == 1) Icons.Default.RepeatOne else Icons.Default.Repeat,
                listOf("Ativar repetição", "Repetir fila", "Desativar repetição")[s.repeat],
                active = s.repeat != 0, click = player::repeat)
        }
        FilledTonalButton(onClick = queue) { Text("Fila • ${s.queue.size}") }
    }
}

@Composable
fun QueueScreen(s: PlaybackState, player: Playback) {
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (s.queue.isEmpty()) item { Text("A fila está vazia.") }
        itemsIndexed(s.queue, key = { _, track -> track.id }) { index, track ->
            Surface(onClick = { player.select(index) }, shape = MaterialTheme.shapes.medium,
                color = if (index == s.index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(track, Modifier.size(54.dp), s.artwork.takeIf { index == s.index })
                    TrackLabel(track, Modifier.weight(1f).padding(horizontal = 12.dp))
                    Action(Icons.Default.Close, "Remover ${track.title}") { player.remove(index) }
                }
            }
        }
    }
}
