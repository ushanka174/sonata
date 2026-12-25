package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.audio.PlaybackUiState
import com.example.data.local.SonataSettings
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistSummary
import com.example.data.model.EqUiState
import com.example.data.model.LibrarySort
import com.example.data.model.ListeningStats
import com.example.data.model.LyricLine
import com.example.data.model.PlaylistSummary
import com.example.data.model.RepeatMode
import com.example.data.model.ThemeMode
import com.example.data.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SonataTab { HOME, LIBRARY, EQUALIZER, STATS, SETTINGS }

enum class LibraryFilter { SONGS, ALBUMS, ARTISTS, PLAYLISTS }

data class LyricsUiState(
    val lines: List<LyricLine> = emptyList(),
    val isLoading: Boolean = false,
    val sourceLabel: String = "",
    val errorMessage: String? = null,
)

class SonataViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.repository
    private val prefs = container.preferences
    val playback = container.playbackController
    val equalizer = container.equalizerController

    private val _selectedTab = MutableStateFlow(SonataTab.HOME)
    val selectedTab: StateFlow<SonataTab> = _selectedTab.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.SONGS)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortMode = MutableStateFlow(LibrarySort.TITLE)
    val sortMode: StateFlow<LibrarySort> = _sortMode.asStateFlow()

    private val _deviceTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _starterTracks = MutableStateFlow<List<Track>>(emptyList())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasAudioPermission = MutableStateFlow(false)
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _isNowPlayingExpanded = MutableStateFlow(false)
    val isNowPlayingExpanded: StateFlow<Boolean> = _isNowPlayingExpanded.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val settings: StateFlow<SonataSettings> = prefs.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SonataSettings(),
    )

    val playbackState: StateFlow<PlaybackUiState> = playback.state
    val eqState: StateFlow<EqUiState> = equalizer.state

    val favoriteIds: StateFlow<Set<String>> = repo.favoriteIds.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    val playlists: StateFlow<List<PlaylistSummary>> = repo.playlists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val stats: StateFlow<ListeningStats> = repo.listeningStats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ListeningStats(),
    )

    private val _rawTracks: Flow<List<Track>> = combine(
        _deviceTracks,
        repo.importedTracks,
        _starterTracks,
        settings.map { it.starterTracksEnabled }.distinctUntilChanged(),
    ) { device, imported, starter, starterEnabled ->
        val combined = buildList {
            addAll(imported)
            addAll(device)
            if (starterEnabled) addAll(starter)
        }
        combined.distinctBy { it.id }
    }

    val editedTrackIds: StateFlow<Set<String>> = repo.metadataOverrides
        .map { it.keys }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val allTracks: StateFlow<List<Track>> = combine(
        _rawTracks,
        repo.metadataOverrides,
        repo.hiddenTrackIds,
    ) { tracks, overrides, hidden ->
        tracks
            .filterNot { it.id in hidden }
            .map { track ->
                val ov = overrides[track.id]
                if (ov != null) {
                    track.copy(title = ov.title, artist = ov.artist, album = ov.album)
                } else track
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTracks: StateFlow<List<Track>> = combine(
        allTracks,
        _searchQuery,
        _sortMode,
    ) { tracks, query, sort ->
        val trimmed = query.trim()
        val matched = if (trimmed.isEmpty()) tracks else {
            tracks.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.artist.contains(trimmed, ignoreCase = true) ||
                    it.album.contains(trimmed, ignoreCase = true) ||
                    it.format.contains(trimmed, ignoreCase = true)
            }
        }
        when (sort) {
            LibrarySort.TITLE -> matched.sortedBy { it.title.lowercase() }
            LibrarySort.ARTIST -> matched.sortedBy { it.artist.lowercase() }
            LibrarySort.ALBUM -> matched.sortedBy { it.album.lowercase() }
            LibrarySort.RECENT -> matched.sortedByDescending { it.dateAddedSec }
            LibrarySort.DURATION -> matched.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumSummary>> = filteredTracks.map { tracks ->
        tracks.groupBy { it.album }.map { (albumName, group) ->
            AlbumSummary(
                name = albumName,
                artist = group.first().artist,
                artUri = group.firstOrNull { it.artUri != null }?.artUri,
                trackCount = group.size,
                totalDurationMs = group.sumOf { it.durationMs },
                tracks = group,
            )
        }.sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistSummary>> = filteredTracks.map { tracks ->
        tracks.groupBy { it.artist }.map { (artistName, group) ->
            ArtistSummary(
                name = artistName,
                albumCount = group.map { it.album }.toSet().size,
                trackCount = group.size,
                artUri = group.firstOrNull { it.artUri != null }?.artUri,
                tracks = group,
            )
        }.sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        playback.connect()
        viewModelScope.launch {
            val saved = prefs.settings.first()
            val bands = saved.eqBandsCsv.split(",").mapNotNull { it.trim().toFloatOrNull() }
            equalizer.restore(
                enabled = saved.eqEnabled,
                presetId = saved.eqPresetId,
                headphoneId = saved.headphoneProfileId,
                bands = if (bands.size == 10) bands else List(10) { 0f },
                bass = saved.bassBoost,
                virt = saved.virtualizer,
            )
            playback.setShuffle(saved.shuffleEnabled)
            playback.setRepeatMode(saved.repeatMode)
            playback.setPlaybackSpeed(saved.playbackSpeed)
            playback.setCrossfadeSeconds(saved.crossfadeSeconds)

            if (saved.starterTracksEnabled) {
                val starter = repo.ensureStarterTracks()
                _starterTracks.value = starter
                if (playback.state.value.currentTrack == null && starter.isNotEmpty()) {
                    playback.playQueue(starter, 0, playNow = false)
                }
            }
        }

        // Automatically reload local lyrics whenever current track changes
        viewModelScope.launch {
            playback.state.map { it.currentTrack?.id }.distinctUntilChanged().collect {
                val track = playback.state.value.currentTrack
                if (track == null) {
                    _lyricsState.value = LyricsUiState()
                } else {
                    val local = repo.getLocalLyrics(track)
                    _lyricsState.value = LyricsUiState(
                        lines = local,
                        isLoading = false,
                        sourceLabel = when {
                            track.isBuiltInStarter && local.isNotEmpty() -> "Built-in Synced"
                            local.isNotEmpty() -> "Local .LRC"
                            else -> ""
                        },
                    )
                }
            }
        }
    }

    fun onPermissionStatusChanged(granted: Boolean) {
        val changed = _hasAudioPermission.value != granted
        _hasAudioPermission.value = granted
        if (granted && (changed || _deviceTracks.value.isEmpty())) {
            rescanDeviceLibrary(silent = true)
        }
    }

    fun rescanDeviceLibrary(silent: Boolean = false) {
        viewModelScope.launch {
            _isScanning.value = true
            val found = repo.scanDeviceTracks()
            _deviceTracks.value = found
            _isScanning.value = false
            if (!silent) {
                val msg = if (found.isEmpty()) "No local audio files found on device"
                else "Found ${found.size} tracks on device"
                _toastMessage.tryEmit(msg)
            }
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repo.importAudioUris(uris)
            _toastMessage.tryEmit(
                if (count == 1) "Imported 1 audio file" else "Imported $count audio files"
            )
        }
    }

    fun selectTab(tab: SonataTab) {
        _selectedTab.value = tab
    }

    fun selectLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortMode(sort: LibrarySort) {
        _sortMode.value = sort
    }

    fun setNowPlayingExpanded(expanded: Boolean) {
        _isNowPlayingExpanded.value = expanded
    }

    fun playTrack(track: Track, contextQueue: List<Track> = allTracks.value) {
        val queue = contextQueue.ifEmpty { listOf(track) }
        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playback.playQueue(queue, index, playNow = true)
    }

    fun playAllShuffled(tracks: List<Track> = allTracks.value) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        playback.setShuffle(true)
        viewModelScope.launch { prefs.setShuffle(true) }
        playback.playQueue(shuffled, 0, playNow = true)
    }

    fun playNext(track: Track) {
        playback.addToQueueNext(track)
        _toastMessage.tryEmit("Playing next: ${track.title}")
    }

    fun addToQueue(track: Track) {
        playback.appendToQueue(track)
        _toastMessage.tryEmit("Added to queue: ${track.title}")
    }

    fun toggleShuffle() {
        playback.toggleShuffle()
        viewModelScope.launch { prefs.setShuffle(playback.state.value.shuffleEnabled) }
    }

    fun cycleRepeat() {
        val next = playback.cycleRepeatMode()
        viewModelScope.launch { prefs.setRepeatMode(next) }
    }

    fun toggleFavorite(trackId: String) {
        viewModelScope.launch {
            val currentlyFav = trackId in favoriteIds.value
            repo.toggleFavorite(trackId, currentlyFav)
        }
    }

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createPlaylist(name, description)
            _toastMessage.tryEmit("Playlist \"${name.trim()}\" created")
        }
    }

    fun renamePlaylist(id: Long, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.renamePlaylist(id, name, description)
            _toastMessage.tryEmit("Playlist updated")
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            repo.deletePlaylist(id)
            _toastMessage.tryEmit("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: String, playlistName: String) {
        viewModelScope.launch {
            repo.addTrackToPlaylist(playlistId, trackId)
            _toastMessage.tryEmit("Added to $playlistName")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repo.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun addTracksToPlaylist(playlistId: Long, tracks: List<Track>, playlistName: String) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            repo.addTracksToPlaylist(playlistId, tracks.map { it.id })
            val label = if (tracks.size == 1) "Added 1 song to $playlistName" else "Added ${tracks.size} songs to $playlistName"
            _toastMessage.tryEmit(label)
        }
    }

    fun saveTrackMetadata(track: Track, title: String, artist: String, album: String) {
        val cleanTitle = title.trim().ifBlank { track.title }
        val cleanArtist = artist.trim().ifBlank { track.artist }
        val cleanAlbum = album.trim().ifBlank { track.album }
        viewModelScope.launch {
            repo.saveTrackMetadata(track, cleanTitle, cleanArtist, cleanAlbum)
            val updated = track.copy(title = cleanTitle, artist = cleanArtist, album = cleanAlbum)
            playback.updateTrackMetadata(mapOf(track.id to updated))
            _toastMessage.tryEmit("Metadata updated")
        }
    }

    fun saveBatchTrackMetadata(tracks: List<Track>, artist: String, album: String) {
        if (tracks.isEmpty()) return
        val cleanArtist = artist.trim().takeIf { it.isNotEmpty() }
        val cleanAlbum = album.trim().takeIf { it.isNotEmpty() }
        if (cleanArtist == null && cleanAlbum == null) {
            _toastMessage.tryEmit("Enter an artist or album to update")
            return
        }
        viewModelScope.launch {
            repo.saveBatchTrackMetadata(tracks, cleanArtist, cleanAlbum)
            val updates = tracks.associate { t ->
                t.id to t.copy(
                    artist = cleanArtist ?: t.artist,
                    album = cleanAlbum ?: t.album,
                )
            }
            playback.updateTrackMetadata(updates)
            _toastMessage.tryEmit("Updated ${tracks.size} songs")
        }
    }

    fun resetTrackMetadata(track: Track) {
        viewModelScope.launch {
            repo.resetTrackMetadata(track.id)
            if (track.id.startsWith("ms_")) {
                val found = repo.scanDeviceTracks()
                _deviceTracks.value = found
                found.firstOrNull { it.id == track.id }?.let { orig ->
                    playback.updateTrackMetadata(mapOf(track.id to orig))
                }
            } else if (track.isBuiltInStarter) {
                val starter = repo.ensureStarterTracks()
                _starterTracks.value = starter
                starter.firstOrNull { it.id == track.id }?.let { orig ->
                    playback.updateTrackMetadata(mapOf(track.id to orig))
                }
            }
            _toastMessage.tryEmit("Restored original metadata")
        }
    }

    fun finalizeTracksRemoved(tracks: List<Track>, message: String? = null) {
        if (tracks.isEmpty()) return
        val removedIds = tracks.map { it.id }.toSet()
        viewModelScope.launch {
            repo.removeTracksLocally(tracks)
            _deviceTracks.update { current -> current.filterNot { it.id in removedIds } }
            playback.removeTracksById(removedIds)
            _toastMessage.tryEmit(
                message ?: if (tracks.size == 1) "Removed 1 song" else "Removed ${tracks.size} songs",
            )
        }
    }

    fun hideTracksFromLibrary(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val ids = tracks.map { it.id }
        val removedIds = ids.toSet()
        viewModelScope.launch {
            repo.removeTracksLocally(tracks)
            repo.hideTrackIds(ids)
            playback.removeTracksById(removedIds)
            _toastMessage.tryEmit(
                if (tracks.size == 1) "Hidden from Sonata" else "${tracks.size} songs hidden from Sonata",
            )
        }
    }

    // Equalizer controls
    fun setEqEnabled(enabled: Boolean) {
        equalizer.setEnabled(enabled)
        persistEq()
    }

    fun selectEqPreset(presetId: String) {
        equalizer.selectPreset(presetId)
        persistEq()
    }

    fun selectHeadphoneProfile(profileId: String) {
        equalizer.selectHeadphoneProfile(profileId)
        persistEq()
    }

    fun setEqBand(index: Int, db: Float) {
        equalizer.setBandDb(index, db)
        persistEq()
    }

    fun setBassBoost(strength: Float) {
        equalizer.setBassBoost(strength)
        persistEq()
    }

    fun setVirtualizer(strength: Float) {
        equalizer.setVirtualizer(strength)
        persistEq()
    }

    private fun persistEq() {
        val eq = equalizer.state.value
        viewModelScope.launch {
            prefs.setEqState(
                enabled = eq.enabled,
                presetId = eq.activePresetId,
                headphoneId = eq.activeHeadphoneId,
                bands = eq.bandLevelsDb,
                bassBoost = eq.bassBoostStrength,
                virtualizer = eq.virtualizerStrength,
            )
        }
    }

    // Settings controls
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefs.setDynamicColor(enabled) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        playback.setCrossfadeSeconds(seconds)
        viewModelScope.launch { prefs.setCrossfadeSeconds(seconds) }
    }

    fun setPlaybackSpeed(speed: Float) {
        playback.setPlaybackSpeed(speed)
        viewModelScope.launch { prefs.setPlaybackSpeed(speed) }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        viewModelScope.launch { prefs.setGaplessPlayback(enabled) }
    }

    fun setStarterTracksEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setStarterTracksEnabled(enabled)
            if (enabled) {
                val starter = repo.ensureStarterTracks()
                repo.unhideStarterTracks(starter.map { it.id })
                _starterTracks.value = starter
                _toastMessage.tryEmit("Built-in starter tracks loaded")
            } else {
                _starterTracks.value = emptyList()
                _toastMessage.tryEmit("Built-in starter tracks hidden")
            }
        }
    }

    fun setSleepTimer(minutes: Int) {
        playback.startSleepTimer(minutes)
        _toastMessage.tryEmit(
            if (minutes <= 0) "Sleep timer turned off"
            else "Sleep timer set for $minutes min"
        )
    }

    fun fetchLyricsOnline() {
        val track = playback.state.value.currentTrack ?: return
        viewModelScope.launch {
            _lyricsState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repo.fetchOnlineLyrics(track)
            result.fold(
                onSuccess = { lines ->
                    if (lines.isEmpty()) {
                        _lyricsState.value = LyricsUiState(errorMessage = "No synced lyrics found on LRCLib.")
                    } else {
                        _lyricsState.value = LyricsUiState(lines = lines, sourceLabel = "LRCLib Online")
                    }
                },
                onFailure = { err ->
                    _lyricsState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to reach LRCLib right now.",
                        )
                    }
                },
            )
        }
    }

    fun clearStats() {
        viewModelScope.launch {
            repo.clearHistory()
            _toastMessage.tryEmit("Listening history cleared")
        }
    }

    fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SonataViewModel(container) as T
    }
}
