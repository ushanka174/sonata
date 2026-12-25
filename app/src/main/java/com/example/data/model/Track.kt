package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long = -1L,
    val durationMs: Long,
    val uri: String,
    val artUri: String? = null,
    val format: String = "AUDIO",
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 44100,
    val sizeBytes: Long = 0L,
    val dateAddedSec: Long = 0L,
    val folder: String = "",
    val isBuiltInStarter: Boolean = false,
)

@Immutable
data class AlbumSummary(
    val name: String,
    val artist: String,
    val artUri: String?,
    val trackCount: Int,
    val totalDurationMs: Long,
    val tracks: List<Track>,
)

@Immutable
data class ArtistSummary(
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
    val artUri: String?,
    val tracks: List<Track>,
)

@Immutable
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val description: String,
    val createdAtMs: Long,
    val trackIds: List<String>,
)

@Immutable
data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

enum class RepeatMode { OFF, ALL, ONE }

enum class ThemeMode { SYSTEM, DARK, LIGHT }

enum class LibrarySort { TITLE, ARTIST, ALBUM, RECENT, DURATION }

@Immutable
data class EqPreset(
    val id: String,
    val name: String,
    val bandsDb: List<Float>, // 10 bands: 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k
)

@Immutable
data class HeadphoneProfile(
    val id: String,
    val brand: String,
    val model: String,
    val compensationDb: List<Float>,
)

@Immutable
data class EqUiState(
    val enabled: Boolean = true,
    val activePresetId: String = "flat",
    val activeHeadphoneId: String = "none",
    val bandLabels: List<String> = DEFAULT_EQ_LABELS,
    val bandLevelsDb: List<Float> = List(10) { 0f },
    val bassBoostStrength: Float = 0f, // 0f..1f
    val virtualizerStrength: Float = 0f, // 0f..1f
    val isHardwareAvailable: Boolean = false,
    val hardwareBandCount: Int = 0,
)

@Immutable
data class SongPlayCount(
    val trackId: String,
    val title: String,
    val artist: String,
    val playCount: Int,
    val totalMs: Long,
)

@Immutable
data class ArtistPlayCount(
    val artist: String,
    val playCount: Int,
    val totalMs: Long,
)

@Immutable
data class PlayHistoryItem(
    val id: Long,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val playedAtMs: Long,
    val durationListenedMs: Long,
)

@Immutable
data class ListeningStats(
    val totalPlays: Int = 0,
    val totalListeningMs: Long = 0L,
    val uniqueTracksPlayed: Int = 0,
    val streakDays: Int = 0,
    val topSongs: List<SongPlayCount> = emptyList(),
    val topArtists: List<ArtistPlayCount> = emptyList(),
    val recentHistory: List<PlayHistoryItem> = emptyList(),
)

val DEFAULT_EQ_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

val BUILT_IN_EQ_PRESETS = listOf(
    EqPreset("flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    EqPreset("bass", "Deep Bass", listOf(6f, 5.5f, 4f, 2f, 0f, 0f, 0f, 0.5f, 1f, 1.5f)),
    EqPreset("vocal", "Vocal Clarity", listOf(-2f, -1.5f, -0.5f, 1f, 3f, 4f, 3.5f, 2f, 0.5f, 0f)),
    EqPreset("classical", "Classical", listOf(3f, 2.5f, 1.5f, 0.5f, -0.5f, -0.5f, 0f, 1.5f, 2.5f, 3f)),
    EqPreset("electronic", "Electronic", listOf(5f, 4.5f, 2.5f, 0f, -1.5f, 0f, 1.5f, 3.5f, 4.5f, 5f)),
    EqPreset("acoustic", "Acoustic", listOf(2.5f, 2f, 1f, 0.5f, 1f, 1.5f, 2.5f, 3f, 2.5f, 1.5f)),
    EqPreset("rock", "Rock", listOf(4.5f, 3.5f, 2f, -1f, -2f, -0.5f, 2f, 3.5f, 4f, 3.5f)),
    EqPreset("jazz", "Warm Jazz", listOf(3f, 2f, 1f, 1.5f, -1f, -1f, 0f, 1f, 2f, 2.5f)),
    EqPreset("night", "Late Night", listOf(3.5f, 2.5f, 1f, 0f, 0.5f, 1f, 0.5f, -1.5f, -2.5f, -3f)),
    EqPreset("studio", "Reference", listOf(0.5f, 0f, -0.5f, 0f, 0f, 0.5f, 1f, 0.5f, 0f, -0.5f)),
)

val HEADPHONE_PROFILES = listOf(
    HeadphoneProfile("none", "Bypass", "No Compensation", List(10) { 0f }),
    HeadphoneProfile("sony_xm5", "Sony", "WH-1000XM5", listOf(-2.5f, -3f, -2f, -0.5f, 1f, 1.5f, 2f, 2.5f, 1.5f, 1f)),
    HeadphoneProfile("senn_hd600", "Sennheiser", "HD 600", listOf(3.5f, 2.5f, 1f, 0f, -0.5f, -1f, -0.5f, 0f, 0.5f, 1f)),
    HeadphoneProfile("apple_apm", "Apple", "AirPods Max", listOf(-1f, -0.5f, 0f, 0.5f, 1f, 2f, 2.5f, 1f, -0.5f, 0f)),
    HeadphoneProfile("beyerd_dt770", "Beyerdynamic", "DT 770 Pro", listOf(-1.5f, -1f, 0.5f, 2f, 1f, 0.5f, -1f, -3f, -2f, -0.5f)),
    HeadphoneProfile("moondrop_aria", "Moondrop", "Aria IEM", listOf(-0.5f, 0f, 0.5f, 0.5f, 0f, -0.5f, 0.5f, 1.5f, 0.5f, 0f)),
    HeadphoneProfile("ath_m50x", "Audio-Technica", "ATH-M50x", listOf(-2f, -1.5f, -0.5f, 1f, 1.5f, 1f, 0.5f, -1f, -0.5f, 0.5f)),
)

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatHoursMinutes(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hours > 0 -> "${hours}h ${mins}m"
        totalMinutes > 0 -> "${totalMinutes}m"
        else -> "${(ms / 1000L).coerceAtLeast(0L)}s"
    }
}
