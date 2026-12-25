# Sonata

A privacy-first, offline Android music player crafted with Kotlin, Jetpack Compose, Material 3, and Media3 ExoPlayer. Zero ads, zero trackers, and no account required.

## Highlights

- **Local Audio Playback:** Background playback via Media3 `MediaSessionService`, gapless transitions, smooth crossfade, playback speed (0.5×–2.0×), shuffle, repeat modes, and sleep timer.
- **Sound Studio Equalizer:** 10-band studio EQ with live frequency response curve, built-in presets, AutoEQ-style headphone compensation profiles, bass boost, and soundstage virtualizer.
- **Synced Lyrics:** Supports sidecar `.lrc` files, built-in starter lyrics, and optional online lookup via LRCLib.
- **Library & Playlists:** Scans local device music via `MediaStore`, supports multi-file import via the system file picker, search, sorting, favorites, and custom local playlists persisted in Room.
- **Listening Stats:** Device-local play history, total listening time, active streak, and top songs.
- **Adaptive Material 3 Design:** Warm obsidian dark theme, linen light theme, optional Material You dynamic color, floating mini-player, and responsive navigation for phones and tablets.
- **Built-in Starter Suite:** Includes three offline synthesized stereo WAV tracks with synchronized lyrics so playback, EQ, and scrubbing can be tested immediately.

## Download the APK (GitHub Actions)

1. Open the **Actions** tab in this repository.
2. Select **Build Sonata APK** (runs automatically on every push to `main`/`master`, or click **Run workflow** manually).
3. Once the run completes, download **`Sonata-debug-apk`** under **Artifacts**, unzip it, and install `app-debug.apk` on your Android device.

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Coil, custom bundled fonts (`Fraunces`, `Plus Jakarta Sans`, `JetBrains Mono`)
- **Audio:** Media3 ExoPlayer & MediaSession, Android AudioEffect (`Equalizer`, `BassBoost`, `Virtualizer`)
- **Data:** Room, DataStore Preferences, OkHttp (opt-in LRCLib lyrics only)
