package com.example.data

import android.net.Uri
import com.example.data.local.FavoriteEntity
import com.example.data.local.HiddenTrackEntity
import com.example.data.local.MediaLibraryScanner
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.SonataDao
import com.example.data.local.StarterAudioGenerator
import com.example.data.local.TrackMetadataOverrideEntity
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

    val metadataOverrides: Flow<Map<String, TrackMetadataOverrideEntity>> =
        dao.observeMetadataOverrides().map { list -> list.associateBy { it.trackId } }

    val hiddenTrackIds: Flow<Set<String>> = dao.observeHiddenTrackIds().map { it.toSet() }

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

    suspend fun saveTrackMetadata(track: Track, title: String, artist: String, album: String) {
        val cleanTitle = title.trim().ifBlank { track.title }
        val cleanArtist = artist.trim().ifBlank { track.artist }
        val cleanAlbum = album.trim().ifBlank { track.album }
        dao.upsertMetadataOverride(
            TrackMetadataOverrideEntity(
                trackId = track.id,
                title = cleanTitle,
                artist = cleanArtist,
                album = cleanAlbum,
            ),
        )
        if (track.id.startsWith("saf_")) {
            dao.updateImportedTrackMetadata(track.id, cleanTitle, cleanArtist, cleanAlbum)
        }
    }

    suspend fun saveBatchTrackMetadata(tracks: List<Track>, artist: String?, album: String?) {
        val cleanArtist = artist?.trim()?.takeIf { it.isNotEmpty() }
        val cleanAlbum = album?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanArtist == null && cleanAlbum == null) return
        tracks.forEach { track ->
            saveTrackMetadata(
                track = track,
                title = track.title,
                artist = cleanArtist ?: track.artist,
                album = cleanAlbum ?: track.album,
            )
        }
    }

    suspend fun resetTrackMetadata(trackId: String) {
        dao.deleteMetadataOverride(trackId)
    }

    suspend fun removeTracksLocally(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val ids = tracks.map { it.id }
        dao.removeFavoritesByIds(ids)
        dao.removeTracksFromAllPlaylists(ids)
        dao.deleteMetadataOverridesByIds(ids)
        tracks.forEach { track ->
            when {
                track.id.startsWith("saf_") -> {
                    dao.deleteImportedTrack(track.id)
                    scanner.releaseSafPermission(Uri.parse(track.uri))
                }
                track.isBuiltInStarter -> {
                    dao.hideTrack(HiddenTrackEntity(track.id))
                }
                else -> {
                    // Device tracks that were already deleted from MediaStore don't need hiding,
                    // though calling removeFavorites/Playlists cleans references.
                }
            }
        }
    }

    suspend fun hideTrackIds(ids: List<String>) {
        ids.forEach { id -> dao.hideTrack(HiddenTrackEntity(id)) }
    }

    suspend fun unhideStarterTracks(ids: List<String>) {
        if (ids.isNotEmpty()) dao.unhideTracks(ids)
    }

    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<String>) {
        var pos = dao.nextPositionInPlaylist(playlistId)
        trackIds.forEach { trackId ->
            dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, trackId, pos++))
        }
    }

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
