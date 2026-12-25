package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.RepeatMode
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonataDataStore by preferencesDataStore(name = "sonata_prefs")

data class SonataSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val crossfadeSeconds: Int = 2,
    val playbackSpeed: Float = 1.0f,
    val eqEnabled: Boolean = true,
    val eqPresetId: String = "flat",
    val headphoneProfileId: String = "none",
    val eqBandsCsv: String = "0,0,0,0,0,0,0,0,0,0",
    val bassBoost: Float = 0f,
    val virtualizer: Float = 0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val starterTracksEnabled: Boolean = false,
    val gaplessPlayback: Boolean = true,
)

class AudioPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET_ID = stringPreferencesKey("eq_preset_id")
        val HEADPHONE_PROFILE_ID = stringPreferencesKey("headphone_profile_id")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val VIRTUALIZER = floatPreferencesKey("virtualizer")
        val SHUFFLE = booleanPreferencesKey("shuffle")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val STARTER_ENABLED = booleanPreferencesKey("starter_enabled")
        val GAPLESS = booleanPreferencesKey("gapless")
    }

    val settings: Flow<SonataSettings> = context.sonataDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val repeat = prefs[Keys.REPEAT_MODE]?.let { runCatching { RepeatMode.valueOf(it) }.getOrNull() }
            ?: RepeatMode.ALL
        SonataSettings(
            themeMode = theme,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            crossfadeSeconds = (prefs[Keys.CROSSFADE_SEC] ?: 2).coerceIn(0, 12),
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqPresetId = prefs[Keys.EQ_PRESET_ID] ?: "flat",
            headphoneProfileId = prefs[Keys.HEADPHONE_PROFILE_ID] ?: "none",
            eqBandsCsv = prefs[Keys.EQ_BANDS_CSV] ?: "0,0,0,0,0,0,0,0,0,0",
            bassBoost = (prefs[Keys.BASS_BOOST] ?: 0f).coerceIn(0f, 1f),
            virtualizer = (prefs[Keys.VIRTUALIZER] ?: 0f).coerceIn(0f, 1f),
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            repeatMode = repeat,
            starterTracksEnabled = prefs[Keys.STARTER_ENABLED] ?: false,
            gaplessPlayback = prefs[Keys.GAPLESS] ?: true,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sonataDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.sonataDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.sonataDataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 12) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.sonataDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setGaplessPlayback(enabled: Boolean) {
        context.sonataDataStore.edit { it[Keys.GAPLESS] = enabled }
    }

    suspend fun setEqState(
        enabled: Boolean,
        presetId: String,
        headphoneId: String,
        bands: List<Float>,
        bassBoost: Float,
        virtualizer: Float,
    ) {
        context.sonataDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = enabled
            prefs[Keys.EQ_PRESET_ID] = presetId
            prefs[Keys.HEADPHONE_PROFILE_ID] = headphoneId
            prefs[Keys.EQ_BANDS_CSV] = bands.joinToString(",") { "%.1f".format(it) }
            prefs[Keys.BASS_BOOST] = bassBoost.coerceIn(0f, 1f)
            prefs[Keys.VIRTUALIZER] = virtualizer.coerceIn(0f, 1f)
        }
    }

    suspend fun setShuffle(enabled: Boolean) {
        context.sonataDataStore.edit { it[Keys.SHUFFLE] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatMode) {
        context.sonataDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun setStarterTracksEnabled(enabled: Boolean) {
        context.sonataDataStore.edit { it[Keys.STARTER_ENABLED] = enabled }
    }
}
