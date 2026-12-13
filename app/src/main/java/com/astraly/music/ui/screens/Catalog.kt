package com.astraly.music.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.astraly.music.BuildConfig
import com.astraly.music.R
import com.astraly.music.core.AstralyModel
import com.astraly.music.domain.model.clock
import com.astraly.music.ui.components.*

internal fun Context.openLink(url: String) {
    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    catch (_: ActivityNotFoundException) {
        Toast.makeText(this, "Nenhum aplicativo disponível para abrir o link.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun Home(model: AstralyModel, ready: Boolean, search: () -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments(), model::openFiles)
    val colors = MaterialTheme.colorScheme
    Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(colors.primaryContainer,
            colors.surface)), MaterialTheme.shapes.extraLarge).padding(24.dp)) {
            Image(painterResource(R.drawable.star), null, Modifier.size(96.dp))
            Text("Astraly", style = MaterialTheme.typography.displayMedium)
            Text("Your music, your universe.", color = colors.primary)
            Spacer(Modifier.height(24.dp))
            Button(onClick = search, modifier = Modifier.heightIn(min = 54.dp)) {
                Icon(Icons.Default.Search, null)
                Spacer(Modifier.width(10.dp))
                Text("Pesquisar músicas")
            }
        }
        Text("Áudio no dispositivo", style = MaterialTheme.typography.titleLarge)
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Genesis", style = MaterialTheme.typography.headlineSmall, color = colors.primary)
                Text("Órbita e Aurora • Dois instrumentais originais para ouvir offline.")
                FilledTonalButton(onClick = model::genesis, enabled = ready) {
                    Icon(Icons.Default.PlayArrow, null)
                    Text("Ouvir no Media3")
                }
            }
        }
        OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) },
            enabled = ready, modifier = Modifier.fillMaxWidth()) { Text("Abrir arquivos de áudio") }
        Text("Cada seleção substitui a fila atual.", color = colors.onSurfaceVariant)
    }
}

@Composable
fun Search(model: AstralyModel) {
    var query by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val resolving by model.resolving.collectAsStateWithLifecycle()
    val state by model.search.collectAsStateWithLifecycle()
    val key by model.apiKey.collectAsStateWithLifecycle()
    val submit = { focus.clearFocus(); model.submit(query) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            OutlinedTextField(value = query, onValueChange = { query = it },
                shape = MaterialTheme.shapes.large, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text("Música, canal ou link") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                trailingIcon = { Action(Icons.Default.Search, "Pesquisar", query.isNotBlank(), click = submit) })
        }
        item {
            if (query.contains("://")) {
                Text("Para áudio autorizado, toque no link abaixo para validar o formato e tocar na fila. Vídeos usam o player oficial.")
            } else {
                Text("YouTube", style = MaterialTheme.typography.titleLarge)
                Text(if (key.isBlank()) "Pesquisa pública via NewPipe" else "Pesquisa via YouTube Data API",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (query.isNotBlank()) {
                    TextButton(onClick = {
                        context.openLink("https://www.youtube.com/results?search_query=" + Uri.encode(query.trim()))
                    }) { Text("Pesquisar no YouTube ↗") }
                }
            }
        }
        if (state.items.isEmpty() && !state.loading && state.error == null && !state.hasMore) {
            item {
                Text(if (state.completed) "Nenhum vídeo encontrado. Tente outro termo."
                    else "Procure sua próxima música.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(state.items, key = { it.id }) { track ->
            Surface(onClick = { model.selectResult(track) }, shape = MaterialTheme.shapes.medium) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(track, Modifier.width(112.dp).height(68.dp))
                    TrackLabel(track, Modifier.weight(1f).padding(horizontal = 10.dp))
                    if (resolving == track.id) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else Column(horizontalAlignment = Alignment.End) {
                        Text(if (track.audioUri == null) "Vídeo" else "Verificar",
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        track.seconds?.let { Text(clock(it), style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
        }
        item {
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (!state.loading && state.hasMore && query.trim() == state.query) {
                FilledTonalButton(onClick = model::loadMore, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.error == null) "Carregar mais" else "Tentar novamente")
                }
            }
        }
    }
}

@Composable
fun Library() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Image(painterResource(R.drawable.star), null, Modifier.size(120.dp))
        Text("Seu espaço está vazio", style = MaterialTheme.typography.headlineSmall)
        Text("Favoritos e playlists virão em uma próxima versão.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Settings(model: AstralyModel, black: Boolean) {
    val key by model.apiKey.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (black) "Preto AMOLED" else "Roxo escuro", Modifier.weight(1f))
            Switch(checked = black, onCheckedChange = model::theme)
        }
        HorizontalDivider()
        Text("YouTube Data API v3 • opcional", style = MaterialTheme.typography.titleLarge)
        Text("Deixe vazio para usar o NewPipe. Uma chave ativa a Data API nesta sessão e é enviada somente ao Google.")
        OutlinedTextField(value = key, onValueChange = { model.apiKey.value = it.trim() },
            singleLine = true, label = { Text("Chave da sessão") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = { Action(Icons.Default.Close, "Apagar chave") { model.apiKey.value = "" } })
        Text("Ao usar o YouTube você concorda com os termos do serviço. O player e as imagens se conectam ao Google.")
        TextButton(onClick = { context.openLink("https://www.youtube.com/t/terms") }) { Text("Termos do YouTube") }
        TextButton(onClick = { context.openLink("https://policies.google.com/privacy") }) { Text("Privacidade do Google") }
        HorizontalDivider()
        Text("Astraly • ${BuildConfig.VERSION_NAME} Genesis", style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = { context.openLink("https://github.com/TeamNewPipe/NewPipeExtractor") }) {
            Text("NewPipe Extractor • Team NewPipe • GPL-3.0+")
        }
        Text("GPL-3.0 • AndroidX, Kotlin, OkHttp e Coil sob Apache 2.0.")
        TextButton(onClick = { context.openLink("https://github.com/AndrewDebug/Astraly/blob/main/LICENSE") }) {
            Text("Licença do Astraly")
        }
        TextButton(onClick = { context.openLink("https://www.apache.org/licenses/LICENSE-2.0") }) {
            Text("Licença Apache 2.0")
        }
    }
}
