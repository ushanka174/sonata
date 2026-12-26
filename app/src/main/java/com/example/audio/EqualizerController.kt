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
    private var cachedMinMb: Int = -1500
    private var cachedMaxMb: Int = 1500
    private var cachedNumBands: Int = 0
    private val lastSentBandMb = HashMap<Int, Int>()
    private var lastSentBassMb: Int = -1
    private var lastSentVirtMb: Int = -1

    fun attachAudioSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == attachedSessionId) return
        releaseEffects()
        attachedSessionId = sessionId

        var hardwareBands = 0
        var hardwareAvailable = false

        runCatching {
            val eq = Equalizer(0, sessionId).apply { enabled = _state.value.enabled }
            hardwareBands = eq.numberOfBands.toInt()
            cachedNumBands = hardwareBands
            val range = eq.bandLevelRange
            cachedMinMb = range[0].toInt()
            cachedMaxMb = range[1].toInt()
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
        applyBandsToHardware()
    }

    fun setBassBoost(strength: Float) {
        _state.update { it.copy(bassBoostStrength = strength.coerceIn(0f, 1f)) }
        applyBassToHardware()
    }

    fun setVirtualizer(strength: Float) {
        _state.update { it.copy(virtualizerStrength = strength.coerceIn(0f, 1f)) }
        applyVirtualizerToHardware()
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

    private fun applyBandsToHardware() {
        val current = _state.value
        val combined = effectiveBands()
        runCatching {
            equalizer?.let { eq ->
                if (eq.enabled != current.enabled) eq.enabled = current.enabled
                val numBands = cachedNumBands
                for (b in 0 until numBands) {
                    val mappedIdx = if (numBands <= 1) 0 else {
                        ((b.toFloat() / (numBands - 1)) * 9f).roundToInt().coerceIn(0, 9)
                    }
                    val targetMb = (combined[mappedIdx] * 100f).roundToInt().coerceIn(cachedMinMb, cachedMaxMb)
                    if (lastSentBandMb[b] != targetMb) {
                        eq.setBandLevel(b.toShort(), targetMb.toShort())
                        lastSentBandMb[b] = targetMb
                    }
                }
            }
        }
    }

    private fun applyBassToHardware() {
        val current = _state.value
        runCatching {
            bassBoost?.let { bb ->
                val shouldEnable = current.enabled && current.bassBoostStrength > 0.01f
                if (bb.enabled != shouldEnable) bb.enabled = shouldEnable
                val targetStrength = (current.bassBoostStrength * 1000f).roundToInt()
                if (bb.strengthSupported && lastSentBassMb != targetStrength) {
                    bb.setStrength(targetStrength.toShort())
                    lastSentBassMb = targetStrength
                }
            }
        }
    }

    private fun applyVirtualizerToHardware() {
        val current = _state.value
        runCatching {
            virtualizer?.let { v ->
                val shouldEnable = current.enabled && current.virtualizerStrength > 0.01f
                if (v.enabled != shouldEnable) v.enabled = shouldEnable
                val targetStrength = (current.virtualizerStrength * 1000f).roundToInt()
                if (v.strengthSupported && lastSentVirtMb != targetStrength) {
                    v.setStrength(targetStrength.toShort())
                    lastSentVirtMb = targetStrength
                }
            }
        }
    }

    private fun applyAllToHardware() {
        applyBandsToHardware()
        applyBassToHardware()
        applyVirtualizerToHardware()
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        attachedSessionId = -1
        cachedNumBands = 0
        lastSentBandMb.clear()
        lastSentBassMb = -1
        lastSentVirtMb = -1
    }
}
