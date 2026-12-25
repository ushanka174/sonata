package com.example.data.local

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaLibraryScanner(private val context: Context) {

    suspend fun scanDeviceAudio(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA,
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 3000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                val albumArtBase = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, mediaId)
                    val albumId = cursor.getLong(albumIdCol)
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBase, albumId).toString()
                    } else null

                    val rawTitle = cursor.getString(titleCol).orEmpty().ifBlank { "Untitled Track" }
                    val rawArtist = cursor.getString(artistCol).orEmpty()
                        .let { if (it.isBlank() || it == "<unknown>") "Unknown Artist" else it }
                    val rawAlbum = cursor.getString(albumCol).orEmpty()
                        .let { if (it.isBlank() || it == "<unknown>") "Singles" else it }
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val dateAdded = cursor.getLong(dateAddedCol).coerceAtLeast(0L)
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val folder = path.substringBeforeLast('/', "").substringAfterLast('/', "")
                    val format = resolveFormat(mime, path)
                    val bitrateKbps = if (durationMs > 0 && sizeBytes > 0) {
                        ((sizeBytes * 8L) / durationMs).toInt()
                    } else 0

                    tracks.add(
                        Track(
                            id = "ms_$mediaId",
                            title = rawTitle,
                            artist = rawArtist,
                            album = rawAlbum,
                            albumId = albumId,
                            durationMs = durationMs,
                            uri = contentUri.toString(),
                            artUri = artUri,
                            format = format,
                            bitrateKbps = bitrateKbps,
                            sampleRateHz = if (format in listOf("FLAC", "WAV", "ALAC")) 48000 else 44100,
                            sizeBytes = sizeBytes,
                            dateAddedSec = dateAdded,
                            folder = folder,
                        )
                    )
                }
            }
        }

        tracks
    }

    suspend fun extractSafTrack(uri: Uri): ImportedTrackEntity? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }

        val displayName = queryDisplayName(uri) ?: "Imported Audio"
        val sizeBytes = queryFileSize(uri)
        val mime = context.contentResolver.getType(uri).orEmpty()

        val retriever = MediaMetadataRetriever()
        var title = displayName.substringBeforeLast('.')
        var artist = "Local Import"
        var album = "Imported Files"
        var durationMs = 0L
        var bitrateKbps = 0
        var sampleRateHz = 44100

        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.let { durationMs = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull()?.let { bitrateKbps = it / 1000 }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                ?.toIntOrNull()?.let { sampleRateHz = it }
        } catch (_: Exception) {
            // Fall back to display name metadata when container tags are absent.
        } finally {
            runCatching { retriever.release() }
        }

        if (bitrateKbps == 0 && durationMs > 0 && sizeBytes > 0) {
            bitrateKbps = ((sizeBytes * 8L) / durationMs).toInt()
        }

        ImportedTrackEntity(
            id = "saf_${uri.toString().hashCode().toUInt()}",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs.coerceAtLeast(1000L),
            uri = uri.toString(),
            format = resolveFormat(mime, displayName),
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            sizeBytes = sizeBytes,
        )
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    private fun queryFileSize(uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else 0L
            } ?: 0L
    }.getOrDefault(0L)

    fun releaseSafPermission(uri: Uri) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    private fun resolveFormat(mime: String, pathOrName: String): String {
        val ext = File(pathOrName).extension.uppercase()
        if (ext in KNOWN_FORMATS) return ext
        return when {
            mime.contains("flac", true) -> "FLAC"
            mime.contains("wav", true) || mime.contains("x-wav", true) -> "WAV"
            mime.contains("opus", true) -> "OPUS"
            mime.contains("ogg", true) -> "OGG"
            mime.contains("mp4", true) || mime.contains("m4a", true) || mime.contains("aac", true) -> "M4A"
            mime.contains("mpeg", true) || mime.contains("mp3", true) -> "MP3"
            else -> "AUDIO"
        }
    }

    companion object {
        private val KNOWN_FORMATS = setOf("FLAC", "WAV", "MP3", "M4A", "AAC", "OGG", "OPUS", "ALAC", "APE", "AIFF")
    }
}
