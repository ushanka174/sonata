package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.model.LyricLine
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Generates three real, playable, stereo 16-bit PCM WAV ambient piano-like compositions
 * into app-private storage so Sonata works with genuine audio playback, EQ, waveform
 * scrubbing, queue management, and synchronized lyrics right out of the box even when a
 * device/emulator has no local MP3 library yet. Clearly tagged as Built-in Starter audio.
 */
class StarterAudioGenerator(private val context: Context) {

    private data class StarterSpec(
        val id: String,
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val durationSec: Int,
        val tempoBpm: Double,
        val chordProgressionMidi: List<List<Int>>,
        val melodyPattern: List<Int>,
        val warmth: Double,
        val lyrics: List<LyricLine>,
    )

    private val specs = listOf(
        StarterSpec(
            id = "starter_nocturne",
            fileName = "sonata_nocturne_in_c.wav",
            title = "Nocturne in Obsidian",
            artist = "Sonata Synth (Built-in)",
            album = "Built-in Starter Suite",
            durationSec = 40,
            tempoBpm = 72.0,
            chordProgressionMidi = listOf(
                listOf(48, 55, 60, 64, 67), // Cmaj
                listOf(45, 52, 57, 60, 64), // Am
                listOf(41, 48, 53, 57, 60), // Fmaj
                listOf(43, 50, 55, 59, 62), // Gmaj
            ),
            melodyPattern = listOf(72, 76, 79, 76, 74, 72, 69, 72, 71, 74, 76, 79),
            warmth = 0.72,
            lyrics = listOf(
                LyricLine(0, "♪ Opening arpeggio — Nocturne in Obsidian"),
                LyricLine(4000, "Warm sine harmonics drifting through the studio"),
                LyricLine(8500, "Test the 10-band EQ to sculpt lows & highs"),
                LyricLine(13500, "Tap any line below to jump smoothly in time"),
                LyricLine(19000, "Drag across the waveform bar to scrub anywhere"),
                LyricLine(24500, "Built-in 44.1 kHz • 16-bit Stereo PCM WAV"),
                LyricLine(30000, "Import your own MP3, FLAC, or WAV anytime"),
                LyricLine(35500, "♪ Final cadence — Sonata by Eldar"),
            ),
        ),
        StarterSpec(
            id = "starter_solstice",
            fileName = "sonata_amber_prelude.wav",
            title = "Amber Prelude",
            artist = "Sonata Synth (Built-in)",
            album = "Built-in Starter Suite",
            durationSec = 36,
            tempoBpm = 88.0,
            chordProgressionMidi = listOf(
                listOf(50, 57, 62, 66, 69), // Dmaj
                listOf(47, 54, 59, 62, 66), // Bm
                listOf(43, 50, 55, 59, 62), // Gmaj
                listOf(45, 52, 57, 61, 64), // Amaj
            ),
            melodyPattern = listOf(74, 78, 81, 78, 76, 74, 71, 74, 73, 76, 79, 81),
            warmth = 0.65,
            lyrics = listOf(
                LyricLine(0, "♪ Amber Prelude — D Major"),
                LyricLine(4000, "Bright overtones crafted in real-time PCM"),
                LyricLine(9000, "Try Bass Boost or Virtualizer in Sound Studio"),
                LyricLine(14500, "Toggle Shuffle or Repeat from Now Playing"),
                LyricLine(20000, "Every play is tracked locally in Sonata Stats"),
                LyricLine(26000, "Zero cloud accounts • Zero ads • Zero trackers"),
                LyricLine(31500, "♪ Resolving chord — fading gently"),
            ),
        ),
        StarterSpec(
            id = "starter_velvet",
            fileName = "sonata_midnight_etude.wav",
            title = "Midnight Etude",
            artist = "Sonata Synth (Built-in)",
            album = "Built-in Starter Suite",
            durationSec = 38,
            tempoBpm = 64.0,
            chordProgressionMidi = listOf(
                listOf(44, 51, 56, 60, 63), // Abmaj
                listOf(41, 48, 53, 56, 60), // Fm
                listOf(49, 56, 61, 65, 68), // Dbmaj
                listOf(46, 53, 58, 61, 65), // Bbm
            ),
            melodyPattern = listOf(68, 72, 75, 79, 75, 72, 70, 68, 73, 77, 75, 72),
            warmth = 0.80,
            lyrics = listOf(
                LyricLine(0, "♪ Midnight Etude — A-flat Major"),
                LyricLine(4500, "Deep sub-bass pad for late-night listening"),
                LyricLine(9500, "Switch to the Late Night EQ preset for warmth"),
                LyricLine(15000, "Auto-scroll stays locked to ExoPlayer time"),
                LyricLine(21000, "Create custom playlists right from the Library"),
                LyricLine(27000, "Set a Sleep Timer before drifting off"),
                LyricLine(33000, "♪ Quiet resolve — goodnight from Sonata"),
            ),
        ),
    )

    suspend fun ensureStarterTracks(): List<Track> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "sonata_starter").apply { mkdirs() }
        specs.map { spec ->
            val wavFile = File(dir, spec.fileName)
            if (!wavFile.exists() || wavFile.length() < 44L) {
                writeSynthesizedWav(wavFile, spec)
            }
            Track(
                id = spec.id,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                albumId = -100L,
                durationMs = spec.durationSec * 1000L,
                uri = Uri.fromFile(wavFile).toString(),
                artUri = null,
                format = "WAV",
                bitrateKbps = 1411,
                sampleRateHz = SAMPLE_RATE,
                sizeBytes = wavFile.length(),
                dateAddedSec = System.currentTimeMillis() / 1000L,
                folder = "Starter Suite",
                isBuiltInStarter = true,
            )
        }
    }

    fun getStarterLyrics(trackId: String): List<LyricLine>? =
        specs.firstOrNull { it.id == trackId }?.lyrics

    private fun writeSynthesizedWav(file: File, spec: StarterSpec) {
        val totalSamples = SAMPLE_RATE * spec.durationSec
        val numChannels = 2
        val dataSize = totalSamples * numChannels * 2
        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)

        val secondsPerBeat = 60.0 / spec.tempoBpm
        val chordDuration = secondsPerBeat * 4.0
        val noteDuration = secondsPerBeat * 1.0

        val chordFreqs = spec.chordProgressionMidi.map { notes -> notes.map(::midiToFreq) }
        val melodyFreqs = spec.melodyPattern.map(::midiToFreq)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()

            // Smooth overall fade-in & fade-out envelope
            val masterEnv = when {
                t < 1.2 -> t / 1.2
                t > spec.durationSec - 2.5 -> ((spec.durationSec - t) / 2.5).coerceAtLeast(0.0)
                else -> 1.0
            }

            // Chord pad
            val chordIdx = ((t / chordDuration).toInt()) % chordFreqs.size
            val chordT = t % chordDuration
            val chordEnv = (1.0 - exp(-chordT * 3.2)) * exp(-chordT * 0.45)
            var padL = 0.0
            var padR = 0.0
            val activeChord = chordFreqs[chordIdx]
            activeChord.forEachIndexed { idx, freq ->
                val detune = if (idx % 2 == 0) 1.0018 else 0.9982
                val osc = sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)
                val oscDet = sin(2.0 * PI * freq * detune * t)
                val pan = idx.toDouble() / (activeChord.size - 1).coerceAtLeast(1)
                padL += (osc * (1.0 - pan * 0.4) + oscDet * 0.35) * (0.12 * spec.warmth)
                padR += (osc * (0.6 + pan * 0.4) + oscDet * 0.35) * (0.12 * spec.warmth)
            }

            // Delicate Rhodes/piano arpeggio melody
            val noteIdx = ((t / noteDuration).toInt()) % melodyFreqs.size
            val noteT = t % noteDuration
            val melodyFreq = melodyFreqs[noteIdx]
            val noteEnv = (1.0 - exp(-noteT * 45.0)) * exp(-noteT * 2.8)
            val shimmer = sin(2.0 * PI * melodyFreq * t) +
                0.35 * sin(2.0 * PI * melodyFreq * 2.0 * t) * exp(-noteT * 5.0) +
                0.12 * sin(2.0 * PI * melodyFreq * 3.0 * t) * exp(-noteT * 9.0)
            val melL = shimmer * noteEnv * 0.20
            val melR = shimmer * noteEnv * 0.18

            // Gentle sub-bass heartbeat
            val bassFreq = activeChord.first() * 0.5
            val bassEnv = (1.0 - exp(-chordT * 6.0)) * exp(-chordT * 0.55)
            val bass = sin(2.0 * PI * bassFreq * t) * bassEnv * 0.18

            val left = ((padL * chordEnv + melL + bass) * masterEnv * 0.85).coerceIn(-0.98, 0.98)
            val right = ((padR * chordEnv + melR + bass) * masterEnv * 0.85).coerceIn(-0.98, 0.98)

            pcmBuffer.putShort((left * Short.MAX_VALUE).toInt().toShort())
            pcmBuffer.putShort((right * Short.MAX_VALUE).toInt().toShort())
        }

        FileOutputStream(file).use { out ->
            out.write(buildWavHeader(dataSize, SAMPLE_RATE, numChannels, 16))
            out.write(pcmBuffer.array())
        }
    }

    private fun buildWavHeader(dataSize: Int, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign)
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray())
        header.putInt(dataSize)
        return header.array()
    }

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
