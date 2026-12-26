package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.BUILT_IN_EQ_PRESETS
import com.example.data.model.EqUiState
import com.example.data.model.HEADPHONE_PROFILES
import com.example.ui.components.TeslaHairline
import com.example.ui.components.TeslaListRow
import com.example.ui.components.TeslaSlider
import com.example.ui.components.TeslaText
import com.example.ui.components.TeslaToggle
import com.example.ui.theme.SonataUI
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    eqState: EqUiState,
    effectiveBands: List<Float>,
    playbackSpeed: Float,
    crossfadeSeconds: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onSelectHeadphoneProfile: (String) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onVirtualizerChange: (Float) -> Unit,
    onCommitEq: () -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onCommitPlaybackSpeed: () -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onCommitCrossfade: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("equalizer_screen"),
        contentPadding = PaddingValues(bottom = 52.dp),
    ) {
        // Master toggle row
        item {
            TeslaListRow(
                title = "10-band equalizer",
                subtitle = if (eqState.isHardwareAvailable) {
                    "${eqState.hardwareBandCount}-band hardware DSP ready"
                } else {
                    "Attaches automatically on playback"
                },
                trailingContent = {
                    TeslaToggle(
                        checked = eqState.enabled,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.testTag("eq_master_switch"),
                    )
                },
            )
            TeslaHairline()
        }

        // Preset strip
        item {
            Column(
                modifier = Modifier.padding(top = 18.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TeslaText(
                    text = "Presets",
                    style = SonataUI.type.sectionTitle,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(BUILT_IN_EQ_PRESETS, key = { it.id }) { preset ->
                        val active = eqState.activePresetId == preset.id
                        TeslaPillChip(
                            label = preset.name,
                            selected = active,
                            onClick = { onSelectPreset(preset.id) },
                            modifier = Modifier.testTag("eq_preset_${preset.id}"),
                        )
                    }
                }
            }
            TeslaHairline()
        }

        // Precision frequency bands
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TeslaText("Frequency response", style = SonataUI.type.sectionTitle)
                    TeslaText(
                        text = if (eqState.enabled) "Active" else "Bypassed",
                        style = SonataUI.type.monoSmall,
                        color = if (eqState.enabled) colors.accentGreen else colors.textMuted,
                    )
                }
                eqState.bandLevelsDb.forEachIndexed { idx, value ->
                    val effective = effectiveBands.getOrElse(idx) { value }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TeslaText(
                            text = eqState.bandLabels.getOrElse(idx) { "" },
                            style = SonataUI.type.monoSmall,
                            color = colors.textSecondary,
                            modifier = Modifier.width(44.dp),
                        )
                        TeslaSlider(
                            value = value,
                            onValueChange = { onBandChange(idx, it) },
                            onValueChangeFinished = onCommitEq,
                            valueRange = -12f..12f,
                            enabled = eqState.enabled,
                            activeColor = if (eqState.enabled) colors.accentBlue else colors.textMuted,
                            modifier = Modifier.weight(1f),
                        )
                        TeslaText(
                            text = "%+.1f".format(effective),
                            style = SonataUI.type.monoSmall,
                            textAlign = TextAlign.End,
                            color = if (effective != 0f && eqState.enabled) colors.accentBlue else colors.textMuted,
                            modifier = Modifier.width(44.dp),
                        )
                    }
                }
            }
            TeslaHairline()
        }

        // Headphone compensation profiles
        item {
            Column(
                modifier = Modifier.padding(top = 18.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TeslaText(
                    text = "Headphone profiles",
                    style = SonataUI.type.sectionTitle,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(HEADPHONE_PROFILES, key = { it.id }) { profile ->
                        TeslaPillChip(
                            label = if (profile.id == "none") "Bypass" else "${profile.brand} ${profile.model}",
                            selected = eqState.activeHeadphoneId == profile.id,
                            onClick = { onSelectHeadphoneProfile(profile.id) },
                        )
                    }
                }
            }
            TeslaHairline()
        }

        // Dynamics & playback engine sliders
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TeslaText(
                    text = "Dynamics & engine",
                    style = SonataUI.type.sectionTitle,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                LabeledTeslaSlider(
                    label = "Bass boost",
                    valueLabel = "${(eqState.bassBoostStrength * 100).roundToInt()}%",
                    value = eqState.bassBoostStrength,
                    range = 0f..1f,
                    enabled = eqState.enabled,
                    onValueChange = onBassBoostChange,
                    onValueChangeFinished = onCommitEq,
                )
                LabeledTeslaSlider(
                    label = "Soundstage virtualizer",
                    valueLabel = "${(eqState.virtualizerStrength * 100).roundToInt()}%",
                    value = eqState.virtualizerStrength,
                    range = 0f..1f,
                    enabled = eqState.enabled,
                    onValueChange = onVirtualizerChange,
                    onValueChangeFinished = onCommitEq,
                )
                LabeledTeslaSlider(
                    label = "Playback speed",
                    valueLabel = "%.2f×".format(playbackSpeed),
                    value = playbackSpeed,
                    range = 0.5f..2.0f,
                    enabled = true,
                    onValueChange = { onPlaybackSpeedChange((it * 20f).roundToInt() / 20f) },
                    onValueChangeFinished = onCommitPlaybackSpeed,
                )
                LabeledTeslaSlider(
                    label = "Smooth crossfade",
                    valueLabel = if (crossfadeSeconds == 0) "Off" else "${crossfadeSeconds}s",
                    value = crossfadeSeconds.toFloat(),
                    range = 0f..12f,
                    enabled = true,
                    onValueChange = { onCrossfadeChange(it.roundToInt()) },
                    onValueChangeFinished = onCommitCrossfade,
                )
            }
        }
    }
}

@Composable
internal fun TeslaPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) colors.controlFillActive else colors.surface)
            .border(
                width = 0.7.dp,
                color = if (selected) colors.controlFillActive else colors.divider,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        TeslaText(
            text = label,
            style = SonataUI.type.label,
            color = if (selected) colors.onControlActive else colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun LabeledTeslaSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val colors = SonataUI.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TeslaText(label, style = SonataUI.type.rowTitle, color = if (enabled) colors.textPrimary else colors.textMuted)
            TeslaText(
                text = valueLabel,
                style = SonataUI.type.mono,
                color = if (enabled) colors.accentBlue else colors.textMuted,
            )
        }
        TeslaSlider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            enabled = enabled,
            activeColor = if (enabled) colors.textPrimary else colors.textMuted,
        )
        Spacer(Modifier.height(2.dp))
    }
}
