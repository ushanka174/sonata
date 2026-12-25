package com.example

import android.app.Application
import com.example.audio.EqualizerController
import com.example.audio.PlaybackController
import com.example.data.SonataRepository
import com.example.data.local.AudioPreferences
import com.example.data.local.MediaLibraryScanner
import com.example.data.local.SonataDatabase
import com.example.data.local.StarterAudioGenerator
import com.example.data.remote.LyricsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database = SonataDatabase.getInstance(app)
    val preferences = AudioPreferences(app)
    val scanner = MediaLibraryScanner(app)
    val starterAudioGenerator = StarterAudioGenerator(app)
    val lyricsRepository = LyricsRepository(starterAudioGenerator)
    val equalizerController = EqualizerController()

    val repository = SonataRepository(
        dao = database.sonataDao(),
        scanner = scanner,
        starterAudioGenerator = starterAudioGenerator,
        lyricsRepository = lyricsRepository,
    )

    val playbackController = PlaybackController(
        context = app,
        onTrackPlayed = { track, listenedMs ->
            appScope.launch {
                repository.recordPlay(track, listenedMs)
            }
        },
    )
}

class SonataApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
