package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class PlaybackPosition(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

data class PlaybackUiState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int = 0,
    val crossfadeSeconds: Int = 2,
    val isConnected: Boolean = false,
)

class PlaybackController(
    private val context: Context,
    private val onTrackPlayed: (Track, Long) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _position = MutableStateFlow(PlaybackPosition())
    val position: StateFlow<PlaybackPosition> = _position.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionJob: Job? = null
    private var queueJob: Job? = null
    private var sleepJob: Job? = null
    private var lastLoggedTrackId: String? = null
    private var listenedAccumulatedMs: Long = 0L
    private var lastTickMs: Long = 0L
    private var lastAppliedVolume: Float = -1f

    private val pendingQueueAction: MutableList<() -> Unit> = mutableListOf()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                lastTickMs = System.currentTimeMillis()
                startPositionTicker()
            } else {
                flushListenAccumulator()
                stopPositionTicker()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            flushListenAccumulator()
            lastLoggedTrackId = null
            listenedAccumulatedMs = 0L
            syncFromController()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode.toSonataRepeat()) }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, SonataPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    controller.repeatMode = _state.value.repeatMode.toMedia3Repeat()
                    controller.shuffleModeEnabled = _state.value.shuffleEnabled
                    controller.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
                    _state.update { it.copy(isConnected = true) }
                    pendingQueueAction.toList().forEach { it() }
                    pendingQueueAction.clear()
                    syncFromController()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0, playNow: Boolean = true) {
        if (tracks.isEmpty()) return
        val clampedIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val startTrack = tracks[clampedIndex]
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = clampedIndex,
                currentTrack = startTrack,
                durationMs = startTrack.durationMs,
                positionMs = 0L,
            )
        }
        _position.value = PlaybackPosition(positionMs = 0L, durationMs = startTrack.durationMs)
        queueJob?.cancel()
        queueJob = scope.launch {
            val mediaItems = withContext(Dispatchers.Default) {
                tracks.map { it.toMediaItem() }
            }
            val action = {
                val ctrl = mediaController
                if (ctrl != null) {
                    ctrl.setMediaItems(mediaItems, clampedIndex, 0L)
                    ctrl.prepare()
                    if (playNow) ctrl.play()
                    syncFromController()
                }
            }
            if (mediaController != null) action() else {
                pendingQueueAction.clear()
                pendingQueueAction.add(action)
                connect()
            }
        }
    }

    fun togglePlayPause() {
        val ctrl = mediaController ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            if (ctrl.mediaItemCount == 0 && _state.value.queue.isNotEmpty()) {
                playQueue(_state.value.queue, _state.value.currentIndex.coerceAtLeast(0), true)
            } else {
                ctrl.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val ctrl = mediaController ?: return
        val dur = _position.value.durationMs.coerceAtLeast(_state.value.durationMs).coerceAtLeast(1L)
        val safePos = positionMs.coerceIn(0L, dur)
        ctrl.seekTo(safePos)
        _position.value = PlaybackPosition(positionMs = safePos, durationMs = dur)
    }

    fun skipNext() {
        val ctrl = mediaController ?: return
        if (ctrl.hasNextMediaItem()) {
            ctrl.seekToNextMediaItem()
        } else if (ctrl.mediaItemCount > 0) {
            ctrl.seekTo(0, 0L)
        }
        ctrl.play()
    }

    fun skipPrevious() {
        val ctrl = mediaController ?: return
        if (ctrl.currentPosition > 3000L) {
            ctrl.seekTo(0L)
        } else if (ctrl.hasPreviousMediaItem()) {
            ctrl.seekToPreviousMediaItem()
        } else if (ctrl.mediaItemCount > 0) {
            ctrl.seekTo(ctrl.mediaItemCount - 1, 0L)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val ctrl = mediaController ?: return
        if (index in 0 until ctrl.mediaItemCount) {
            ctrl.seekTo(index, 0L)
            ctrl.play()
        }
    }

    fun addToQueueNext(track: Track) {
        val current = _state.value.queue.toMutableList()
        if (current.isEmpty()) {
            playQueue(listOf(track), 0, true)
            return
        }
        val insertAt = (_state.value.currentIndex + 1).coerceIn(0, current.size)
        current.add(insertAt, track)
        _state.update { it.copy(queue = current) }
        mediaController?.addMediaItem(insertAt, track.toMediaItem())
    }

    fun appendToQueue(track: Track) {
        val current = _state.value.queue.toMutableList()
        if (current.isEmpty()) {
            playQueue(listOf(track), 0, true)
            return
        }
        current.add(track)
        _state.update { it.copy(queue = current) }
        mediaController?.addMediaItem(track.toMediaItem())
    }

    fun removeFromQueue(index: Int) {
        val current = _state.value.queue.toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        _state.update { it.copy(queue = current) }
        mediaController?.removeMediaItem(index)
        syncFromController()
    }

    fun updateTrackMetadata(overrides: Map<String, Track>) {
        if (overrides.isEmpty()) return
        val currentQueue = _state.value.queue
        val updatedQueue = currentQueue.map { overrides[it.id] ?: it }
        val updatedCurrent = _state.value.currentTrack?.let { overrides[it.id] ?: it }
        _state.update {
            it.copy(
                queue = updatedQueue,
                currentTrack = updatedCurrent,
            )
        }
        val ctrl = mediaController ?: return
        updatedQueue.forEachIndexed { idx, track ->
            if (overrides.containsKey(track.id) && idx < ctrl.mediaItemCount) {
                ctrl.replaceMediaItem(idx, track.toMediaItem())
            }
        }
    }

    fun removeTracksById(ids: Set<String>) {
        if (ids.isEmpty()) return
        val ctrl = mediaController
        val currentQueue = _state.value.queue
        val indicesToRemove = currentQueue.mapIndexedNotNull { idx, t ->
            if (t.id in ids) idx else null
        }.sortedDescending()
        if (indicesToRemove.isEmpty()) return

        val remaining = currentQueue.filterNot { it.id in ids }
        if (remaining.isEmpty()) {
            ctrl?.stop()
            ctrl?.clearMediaItems()
            _state.update {
                it.copy(
                    queue = emptyList(),
                    currentIndex = -1,
                    currentTrack = null,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L,
                )
            }
            _position.value = PlaybackPosition()
        } else {
            indicesToRemove.forEach { idx ->
                if (ctrl != null && idx < ctrl.mediaItemCount) {
                    ctrl.removeMediaItem(idx)
                }
            }
            _state.update { it.copy(queue = remaining) }
            syncFromController()
        }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        _state.update { it.copy(shuffleEnabled = next) }
        mediaController?.shuffleModeEnabled = next
    }

    fun cycleRepeatMode(): RepeatMode {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        mediaController?.repeatMode = next.toMedia3Repeat()
        return next
    }

    fun setRepeatMode(mode: RepeatMode) {
        _state.update { it.copy(repeatMode = mode) }
        mediaController?.repeatMode = mode.toMedia3Repeat()
    }

    fun setShuffle(enabled: Boolean) {
        _state.update { it.copy(shuffleEnabled = enabled) }
        mediaController?.shuffleModeEnabled = enabled
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        mediaController?.playbackParameters = PlaybackParameters(clamped)
    }

    fun setCrossfadeSeconds(seconds: Int) {
        _state.update { it.copy(crossfadeSeconds = seconds.coerceIn(0, 12)) }
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        var remaining = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = remaining) }
        sleepJob = scope.launch {
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            mediaController?.pause()
        }
    }

    private fun startPositionTicker() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch {
            while (true) {
                val ctrl = mediaController
                if (ctrl != null && ctrl.isPlaying) {
                    val now = System.currentTimeMillis()
                    if (lastTickMs > 0L) {
                        val delta = (now - lastTickMs).coerceIn(0L, 1500L)
                        listenedAccumulatedMs += delta
                        val currentTrack = _state.value.currentTrack
                        if (currentTrack != null && listenedAccumulatedMs >= 5000L && lastLoggedTrackId != currentTrack.id) {
                            lastLoggedTrackId = currentTrack.id
                            onTrackPlayed(currentTrack, listenedAccumulatedMs)
                        }
                    }
                    lastTickMs = now

                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0L } ?: _position.value.durationMs

                    // Subtle volume fade near track end when crossfade > 0 (IPC only on real delta)
                    val cfMs = _state.value.crossfadeSeconds * 1000L
                    val targetVol = if (cfMs > 0L && dur > cfMs * 2) {
                        when {
                            pos < cfMs -> (pos.toFloat() / cfMs).coerceIn(0.25f, 1f)
                            dur - pos < cfMs -> ((dur - pos).toFloat() / cfMs).coerceIn(0.25f, 1f)
                            else -> 1f
                        }
                    } else 1f
                    if (abs(targetVol - lastAppliedVolume) >= 0.01f) {
                        ctrl.volume = targetVol
                        lastAppliedVolume = targetVol
                    }

                    // Emit ONLY to the lightweight position flow — never recomposes app root
                    val prev = _position.value
                    if (prev.positionMs != pos || prev.durationMs != dur) {
                        _position.value = PlaybackPosition(positionMs = pos, durationMs = dur)
                    }
                }
                delay(400L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun flushListenAccumulator() {
        val current = _state.value.currentTrack ?: return
        if (listenedAccumulatedMs >= 5000L && lastLoggedTrackId != current.id) {
            lastLoggedTrackId = current.id
            onTrackPlayed(current, listenedAccumulatedMs)
        }
        lastTickMs = 0L
    }

    private fun syncFromController() {
        val ctrl = mediaController ?: return
        val idx = ctrl.currentMediaItemIndex
        val q = _state.value.queue
        val track = q.getOrNull(idx)
        val pos = ctrl.currentPosition.coerceAtLeast(0L)
        val dur = ctrl.duration.takeIf { d -> d > 0L } ?: track?.durationMs ?: _position.value.durationMs
        _position.value = PlaybackPosition(positionMs = pos, durationMs = dur)
        _state.update {
            it.copy(
                currentIndex = if (idx in q.indices) idx else it.currentIndex,
                currentTrack = track ?: it.currentTrack,
                isPlaying = ctrl.isPlaying,
                positionMs = pos,
                durationMs = dur,
                shuffleEnabled = ctrl.shuffleModeEnabled,
                repeatMode = ctrl.repeatMode.toSonataRepeat(),
            )
        }
    }

    fun release() {
        queueJob?.cancel()
        stopPositionTicker()
        sleepJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .apply {
                artUri?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(uri))
            .setMediaMetadata(metadata)
            .build()
    }

    private fun RepeatMode.toMedia3Repeat(): Int = when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toSonataRepeat(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }
}
