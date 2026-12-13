package com.astraly.music

import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import com.astraly.music.core.AstralyModel
import com.astraly.music.playback.PlaybackState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTest {
    @Test fun servicePlaysGenesisAndAdvancesQueue() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var model: AstralyModel
            scenario.onActivity { model = ViewModelProvider(it)[AstralyModel::class.java] }
            val player = model.player

            fun await(condition: (PlaybackState) -> Boolean) = runBlocking {
                withTimeout(15_000) {
                    player.state.first {
                        check(it.error == null) { it.error.orEmpty() }
                        condition(it)
                    }
                }
            }

            try {
                await { it.ready }
                scenario.onActivity { model.genesis() }
                val started = await { it.current?.id == "orbita" && it.playing && it.position > 500 && it.seekable }
                assertEquals(listOf("orbita", "aurora"), started.queue.map { it.id })
                scenario.onActivity { player.pause() }
                await { !it.playRequested && !it.playing }
                scenario.onActivity { player.seek(0.5f) }
                await { it.position in 17_000L..19_000L }
                scenario.onActivity { player.toggle() }
                await { it.playing && it.position > 19_000 }
                scenario.onActivity { player.next() }
                await { it.current?.id == "aurora" && it.playing && it.position > 500 }
                scenario.onActivity { player.previous() }
                await { it.current?.id == "orbita" && it.playing }
            } finally {
                scenario.onActivity { player.pause() }
            }
        }
    }
}
