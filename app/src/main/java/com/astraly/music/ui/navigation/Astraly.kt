package com.astraly.music.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import com.astraly.music.core.AstralyModel
import com.astraly.music.ui.components.*
import com.astraly.music.ui.screens.*
import com.astraly.music.ui.theme.SpaceTheme

private val tabs = mapOf("Início" to Icons.Default.Home, "Pesquisa" to Icons.Default.Search,
    "Biblioteca" to Icons.Default.LibraryMusic)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Astraly(model: AstralyModel) {
    val black by model.amoled.collectAsStateWithLifecycle()
    val s by model.player.state.collectAsStateWithLifecycle()
    val video by model.video.collectAsStateWithLifecycle()
    val choice by model.videoChoice.collectAsStateWithLifecycle()
    val notice by model.notice.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "Início"
    val snack = remember { SnackbarHostState() }
    fun tab(name: String) {
        nav.navigate(name) {
            popUpTo("Início") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    LaunchedEffect(notice) {
        notice?.let {
            snack.showSnackbar(it)
            model.notice.value = null
        }
    }
    LaunchedEffect(video, s.playRequested) {
        if (video != null && s.playRequested) model.player.pause()
    }
    SpaceTheme(black) {
        Box {
            Scaffold(modifier = Modifier.imePadding(), snackbarHost = { SnackbarHost(snack) },
                topBar = {
                    TopAppBar(title = { Text(route) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                        navigationIcon = {
                            if (route !in tabs) Action(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") { nav.popBackStack() }
                        },
                        actions = {
                            if (route in tabs) Action(Icons.Default.Settings, "Configurações") {
                                nav.navigate("Configurações") { launchSingleTop = true }
                            }
                        })
                },
                bottomBar = {
                    Column {
                        s.error?.let { Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error) }
                        if (route in tabs) {
                            Mini(s, model.player) { nav.navigate("Tocando agora") { launchSingleTop = true } }
                            NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                                tabs.forEach { (name, image) ->
                                    NavigationBarItem(route == name, { tab(name) }, { Icon(image, null) },
                                        label = { Text(name) })
                                }
                            }
                        } else Spacer(Modifier.navigationBarsPadding())
                    }
                }) { padding ->
                NavHost(nav, startDestination = "Início", modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
                    composable("Início") { Home(model, s.ready) { tab("Pesquisa") } }
                    composable("Pesquisa") { Search(model) }
                    composable("Biblioteca") { Library() }
                    composable("Configurações") { Settings(model, black) }
                    composable("Tocando agora") { FullPlayer(s, model.player) { nav.navigate("Fila") } }
                    composable("Fila") { QueueScreen(s, model.player) }
                }
            }
            choice?.let { item ->
                val dismiss = { model.videoChoice.value = null }
                AlertDialog(onDismissRequest = dismiss,
                    title = { Text(item.title, maxLines = 3) },
                    text = { Text("Esta mídia exige o player oficial do YouTube com vídeo visível. O áudio atual só será pausado se você abrir o vídeo.") },
                    confirmButton = { TextButton(onClick = model::openVideo) { Text("Assistir no Astraly") } },
                    dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
            }
            video?.let { Video(it) { model.video.value = null } }
        }
    }
}
