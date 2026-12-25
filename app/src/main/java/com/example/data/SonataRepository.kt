package com.example.data

import android.net.Uri
import com.example.data.local.FavoriteEntity
import com.example.data.local.MediaLibraryScanner
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.SonataDao
import com.example.data.local.StarterAudioGenerator
import com.example.data.model.ArtistPlayCount
import com.example.data.model.ListeningStats
import com.example.data.model.LyricLine
import com.example.data.model.PlayHistoryItem
import com.example.data.model.PlaylistSummary
import com.example.data.model.SongPlayCount
import com.example.data.model.Track
import com.example.data.remote.LyricsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar

class SonataRepository(
    private val dao: SonataDao,
    private val scanner: MediaLibraryScanner,
    private val starterAudioGenerator: StarterAudioGenerator,
    private val lyricsRepository: LyricsRepository,
) {
    val favoriteIds: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    val playlists: Flow<List<PlaylistSummary>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks(),
    ) { entities, crossRefs ->
        val grouped = crossRefs.groupBy { it.playlistId }
        entities.map { entity ->
            PlaylistSummary(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                createdAtMs = entity.createdAtMs,
                trackIds = grouped[entity.id].orEmpty().map { it.trackId },
            )
        }
    }

    val importedTracks: Flow<List<Track>> = dao.observeImportedTracks().map { list ->
        list.map { e ->
            Track(
                id = e.id,
                title = e.title,
                artist = e.artist,
                album = e.album,
                durationMs = e.durationMs,
                uri = e.uri,
                format = e.format,
                bitrateKbps = e.bitrateKbps,
                sampleRateHz = e.sampleRateHz,
                sizeBytes = e.sizeBytes,
                dateAddedSec = e.addedAtMs / 1000L,
                folder = "Imported",
            )
        }
    }

    val listeningStats: Flow<ListeningStats> = dao.observePlayHistory().map { entries ->
        if (entries.isEmpty()) return@map ListeningStats()

        val totalPlays = entries.size
        val totalMs = entries.sumOf { it.durationListenedMs }
        val uniqueTracks = entries.map { it.trackId }.toSet().size

        val topSongs = entries.groupBy { it.trackId }
            .map { (id, list) ->
                val sample = list.first()
                SongPlayCount(
                    trackId = id,
                    title = sample.title,
                    artist = sample.artist,
                    playCount = list.size,
                    totalMs = list.sumOf { it.durationListenedMs },
                )
            }
            .sortedByDescending { it.playCount }
            .take(6)

        val topArtists = entries.groupBy { it.artist }
            .map { (artist, list) ->
                ArtistPlayCount(
                    artist = artist,
                    playCount = list.size,
                    totalMs = list.sumOf { it.durationListenedMs },
                )
            }
            .sortedByDescending { it.playCount }
            .take(5)

        val streakDays = computeStreakDays(entries.map { it.playedAtMs })

        ListeningStats(
            totalPlays = totalPlays,
            totalListeningMs = totalMs,
            uniqueTracksPlayed = uniqueTracks,
            streakDays = streakDays,
            topSongs = topSongs,
            topArtists = topArtists,
            recentHistory = entries.take(25).map {
                PlayHistoryItem(
                    id = it.id,
                    trackId = it.trackId,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    playedAtMs = it.playedAtMs,
                    durationListenedMs = it.durationListenedMs,
                )
            },
        )
    }

    suspend fun scanDeviceTracks(): List<Track> = scanner.scanDeviceAudio()

    suspend fun ensureStarterTracks(): List<Track> = starterAudioGenerator.ensureStarterTracks()

    suspend fun importAudioUris(uris: List<Uri>): Int {
        var count = 0
        uris.forEach { uri ->
            val entity = scanner.extractSafTrack(uri)
            if (entity != null) {
                dao.upsertImportedTrack(entity)
                count++
            }
        }
        return count
    }

    suspend fun toggleFavorite(trackId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.removeFavorite(trackId)
        else dao.addFavorite(FavoriteEntity(trackId))
    }

    suspend fun createPlaylist(name: String, description: String): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))

    suspend fun renamePlaylist(id: Long, name: String, description: String) =
        dao.updatePlaylist(id, name.trim(), description.trim())

    suspend fun deletePlaylist(id: Long) {
        dao.clearPlaylistTracks(id)
        dao.deletePlaylist(id)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: String) {
        val pos = dao.nextPositionInPlaylist(playlistId)
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, trackId, pos))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun recordPlay(track: Track, listenedMs: Long) {
        dao.insertPlayHistory(
            PlayHistoryEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationListenedMs = listenedMs.coerceAtLeast(1000L),
            )
        )
    }

    suspend fun clearHistory() = dao.clearPlayHistory()

    suspend fun getLocalLyrics(track: Track): List<LyricLine> = lyricsRepository.getLocalLyrics(track)

    suspend fun fetchOnlineLyrics(track: Track): Result<List<LyricLine>> =
        lyricsRepository.fetchFromLrcLib(track)

    private fun computeStreakDays(timestamps: List<Long>): Int {
        val dayKeys = timestamps.map { ts ->
            val cal = Calendar.getInstance().apply { timeInMillis = ts }
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }.toSortedSet().reversed().toList()
        if (dayKeys.isEmpty()) return 0

        val todayCal = Calendar.getInstance()
        val todayKey = todayCal.get(Calendar.YEAR) * 1000 + todayCal.get(Calendar.DAY_OF_YEAR)
        if (dayKeys.first() < todayKey - 1) return 0

        var streak = 1
        for (i in 0 until dayKeys.size - 1) {
            if (dayKeys[i] - dayKeys[i + 1] == 1) streak++ else break
        }
        return streak
    }
}
