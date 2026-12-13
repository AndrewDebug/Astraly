package com.astraly.music.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.*
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner

@SuppressLint("SetJavaScriptEnabled")
private class VideoView(context: Context, private val id: String) : WebView(context), DefaultLifecycleObserver {
    init {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        webChromeClient = WebChromeClient()
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                // External navigation is only available through the explicit button.
                val uri = request.url
                if (uri.toString() == "about:blank") return false
                if (uri.scheme != "https") return true
                return request.isForMainFrame &&
                    (uri.host != "www.youtube.com" || uri.path != "/embed/$id")
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) unavailable()
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, error: WebResourceResponse) {
                if (request.isForMainFrame) unavailable()
            }

            private fun unavailable() {
                Toast.makeText(context, "Vídeo indisponível. Confira a conexão ou abra no YouTube.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        onResume()
        loadUrl("https://www.youtube.com/embed/$id?playsinline=1&controls=1",
            mapOf("Referer" to "https://${context.packageName}/"))
    }

    override fun onStop(owner: LifecycleOwner) {
        onPause()
        loadUrl("about:blank")
    }
}

@Composable
fun Video(id: String, close: () -> Unit) {
    BackHandler(onBack = close)
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = close) { Text("Voltar") }
                TextButton(onClick = { context.openLink("https://www.youtube.com/watch?v=$id") }) {
                    Text("Abrir no YouTube ↗")
                }
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                if (maxWidth < 200.dp || maxHeight < 200.dp) {
                    Text("Amplie a janela ou abra no YouTube.")
                } else key(id, owner) {
                    AndroidView(factory = { ctx ->
                        VideoView(ctx, id).also { owner.lifecycle.addObserver(it) }
                    }, modifier = Modifier.fillMaxSize(), onRelease = {
                        owner.lifecycle.removeObserver(it)
                        it.onPause()
                        it.stopLoading()
                        it.destroy()
                    })
                }
            }
        }
    }
}
