package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.data.model.BUILT_IN_EQ_PRESETS
import com.example.data.model.DEFAULT_EQ_LABELS
import com.example.data.model.EqUiState
import com.example.data.model.HEADPHONE_PROFILES
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Hardware audio effects engine wrapping Android's Equalizer, BassBoost, and Virtualizer.
 * Exposes a clean 10-band studio UI and interpolates seamlessly onto whatever hardware
 * band count (typically 5 or 10) the device audio HAL supports.
 */
class EqualizerController {

    private val _state = MutableStateFlow(EqUiState())
    val state: StateFlow<EqUiState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var attachedSessionId: Int = -1

    fun attachAudioSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == attachedSessionId) return
        releaseEffects()
        attachedSessionId = sessionId

        var hardwareBands = 0
        var hardwareAvailable = false

        runCatching {
            val eq = Equalizer(0, sessionId).apply { enabled = _state.value.enabled }
            hardwareBands = eq.numberOfBands.toInt()
            hardwareAvailable = hardwareBands > 0
            equalizer = eq
        }
        runCatching {
            bassBoost = BassBoost(0, sessionId).apply { enabled = _state.value.enabled }
        }
        runCatching {
            @Suppress("DEPRECATION")
            virtualizer = Virtualizer(0, sessionId).apply { enabled = _state.value.enabled }
        }

        _state.update {
            it.copy(
                isHardwareAvailable = hardwareAvailable,
                hardwareBandCount = hardwareBands,
            )
        }
        applyAllToHardware()
    }

    fun restore(
        enabled: Boolean,
        presetId: String,
        headphoneId: String,
        bands: List<Float>,
        bass: Float,
        virt: Float,
    ) {
        val safeBands = if (bands.size == 10) bands else List(10) { 0f }
        _state.value = EqUiState(
            enabled = enabled,
            activePresetId = presetId,
            activeHeadphoneId = headphoneId,
            bandLabels = DEFAULT_EQ_LABELS,
            bandLevelsDb = safeBands,
            bassBoostStrength = bass.coerceIn(0f, 1f),
            virtualizerStrength = virt.coerceIn(0f, 1f),
            isHardwareAvailable = _state.value.isHardwareAvailable,
            hardwareBandCount = _state.value.hardwareBandCount,
        )
        applyAllToHardware()
    }

    fun setEnabled(enabled: Boolean) {
        _state.update { it.copy(enabled = enabled) }
        applyAllToHardware()
    }

    fun selectPreset(presetId: String) {
        val preset = BUILT_IN_EQ_PRESETS.firstOrNull { it.id == presetId } ?: return
        _state.update {
            it.copy(
                activePresetId = preset.id,
                bandLevelsDb = preset.bandsDb,
            )
        }
        applyAllToHardware()
    }

    fun selectHeadphoneProfile(profileId: String) {
        val profile = HEADPHONE_PROFILES.firstOrNull { it.id == profileId } ?: return
        _state.update { it.copy(activeHeadphoneId = profile.id) }
        applyAllToHardware()
    }

    fun setBandDb(index: Int, db: Float) {
        if (index !in 0..9) return
        val clamped = db.coerceIn(-12f, 12f)
        _state.update { current ->
            val updated = current.bandLevelsDb.toMutableList().also { it[index] = clamped }
            current.copy(activePresetId = "custom", bandLevelsDb = updated)
        }
        applyAllToHardware()
    }

    fun setBassBoost(strength: Float) {
        _state.update { it.copy(bassBoostStrength = strength.coerceIn(0f, 1f)) }
        applyAllToHardware()
    }

    fun setVirtualizer(strength: Float) {
        _state.update { it.copy(virtualizerStrength = strength.coerceIn(0f, 1f)) }
        applyAllToHardware()
    }

    fun effectiveBands(): List<Float> {
        val current = _state.value
        val comp = HEADPHONE_PROFILES.firstOrNull { it.id == current.activeHeadphoneId }
            ?.compensationDb ?: List(10) { 0f }
        return List(10) { idx ->
            (current.bandLevelsDb.getOrElse(idx) { 0f } + comp.getOrElse(idx) { 0f })
                .coerceIn(-12f, 12f)
        }
    }

    private fun applyAllToHardware() {
        val current = _state.value
        val combined = effectiveBands()

        runCatching {
            equalizer?.let { eq ->
                eq.enabled = current.enabled
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val numBands = eq.numberOfBands.toInt()
                for (b in 0 until numBands) {
                    val mappedIdx = if (numBands <= 1) 0 else {
                        ((b.toFloat() / (numBands - 1)) * 9f).roundToInt().coerceIn(0, 9)
                    }
                    val targetMb = (combined[mappedIdx] * 100f).roundToInt().coerceIn(minMb, maxMb)
                    eq.setBandLevel(b.toShort(), targetMb.toShort())
                }
            }
        }

        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = current.enabled && current.bassBoostStrength > 0.01f
                if (bb.strengthSupported) {
                    bb.setStrength((current.bassBoostStrength * 1000f).roundToInt().toShort())
                }
            }
        }

        runCatching {
            virtualizer?.let { v ->
                v.enabled = current.enabled && current.virtualizerStrength > 0.01f
                if (v.strengthSupported) {
                    v.setStrength((current.virtualizerStrength * 1000f).roundToInt().toShort())
                }
            }
        }
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        attachedSessionId = -1
    }
}
