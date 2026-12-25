package com.example.data.remote

import com.example.data.local.StarterAudioGenerator
import com.example.data.model.LyricLine
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class LyricsRepository(
    private val starterAudioGenerator: StarterAudioGenerator,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val memoryCache = mutableMapOf<String, List<LyricLine>>()

    suspend fun getLocalLyrics(track: Track): List<LyricLine> = withContext(Dispatchers.IO) {
        memoryCache[track.id]?.let { return@withContext it }

        starterAudioGenerator.getStarterLyrics(track.id)?.let {
            memoryCache[track.id] = it
            return@withContext it
        }

        // Attempt reading sidecar .lrc file when URI is a file:// path.
        if (track.uri.startsWith("file://")) {
            val lrcFile = File(track.uri.removePrefix("file://").substringBeforeLast('.') + ".lrc")
            if (lrcFile.exists() && lrcFile.canRead()) {
                val parsed = parseLrc(lrcFile.readText())
                if (parsed.isNotEmpty()) {
                    memoryCache[track.id] = parsed
                    return@withContext parsed
                }
            }
        }

        emptyList()
    }

    /**
     * Opt-in lookup against the public open-source LRCLib database (same API Rhythm uses).
     */
    suspend fun fetchFromLrcLib(track: Track): Result<List<LyricLine>> = withContext(Dispatchers.IO) {
        runCatching {
            val qTitle = URLEncoder.encode(track.title, "UTF-8")
            val qArtist = URLEncoder.encode(track.artist, "UTF-8")
            val durationSec = (track.durationMs / 1000L).coerceAtLeast(1L)
            val url = "https://lrclib.net/api/get?track_name=$qTitle&artist_name=$qArtist&duration=$durationSec"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SonataMusicPlayer/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("No lyrics found on LRCLib (${response.code})")
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val synced = json.optString("syncedLyrics", "")
                val plain = json.optString("plainLyrics", "")
                val lines = when {
                    synced.isNotBlank() -> parseLrc(synced)
                    plain.isNotBlank() -> plain.lines()
                        .filter { it.isNotBlank() }
                        .mapIndexed { idx, line -> LyricLine(idx * 4000L, line.trim()) }
                    else -> emptyList()
                }
                if (lines.isNotEmpty()) {
                    memoryCache[track.id] = lines
                }
                lines
            }
        }
    }

    fun parseLrc(raw: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
        val lines = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { line ->
            val match = regex.matchEntire(line.trim()) ?: return@forEach
            val min = match.groupValues[1].toLongOrNull() ?: return@forEach
            val sec = match.groupValues[2].toLongOrNull() ?: return@forEach
            val fracRaw = match.groupValues[3]
            val millis = when (fracRaw.length) {
                0 -> 0L
                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                else -> fracRaw.take(3).toLongOrNull() ?: 0L
            }
            val text = match.groupValues[4].trim()
            if (text.isNotEmpty()) {
                lines.add(LyricLine(min * 60_000L + sec * 1000L + millis, text))
            }
        }
        return lines.sortedBy { it.timestampMs }
    }
}
