package com.astraly.music

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.astraly.music.core.AstralyModel
import com.astraly.music.data.remote.sharedVideo
import com.astraly.music.ui.navigation.Astraly

class MainActivity : ComponentActivity() {
    private val model by viewModels<AstralyModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) receive(intent)
        setContent { Astraly(model) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    private fun receive(intent: Intent) {
        if (intent.action != Intent.ACTION_SEND) return
        val id = sharedVideo(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        if (id != null) model.video.value = id
        else model.notice.value = "Compartilhe um link de vídeo do YouTube."
    }
}
