package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.data.model.BUILT_IN_EQ_PRESETS
import com.example.data.model.EqUiState
import com.example.data.model.HEADPHONE_PROFILES
import com.example.ui.components.TricolorStripeDivider
import com.example.ui.theme.BrandBlueOnDark
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnDarkSoft
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceDarkElevated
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
    onPlaybackSpeedChange: (Float) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("equalizer_screen"),
        contentPadding = PaddingValues(bottom = 110.dp),
    ) {
        // Compact status + master toggle (parent StudioScreen provides the section tab bar)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "10-Band Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (eqState.isHardwareAvailable) {
                            "${eqState.hardwareBandCount}-band hardware DSP active"
                        } else {
                            "DSP attaches automatically on playback"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("eq_master_switch"),
                )
            }
            TricolorStripeDivider(height = 2.dp)
        }

        // Dark Navy Response Curve Band
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "FREQUENCY RESPONSE",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnDark,
                    )
                    Text(
                        text = if (eqState.enabled) "ACTIVE" else "BYPASSED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (eqState.enabled) BrandBlueOnDark else OnDarkSoft,
                    )
                }
                Spacer(Modifier.height(14.dp))
                EqResponseCurveCanvas(
                    bandsDb = if (eqState.enabled) effectiveBands else List(10) { 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .background(SurfaceDarkElevated),
                )
            }
        }

        // Sharp Rectangular Preset Chips
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "EQ PRESETS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(BUILT_IN_EQ_PRESETS, key = { it.id }) { preset ->
                        PrecisionFilterChip(
                            label = preset.name,
                            selected = eqState.activePresetId == preset.id,
                            onClick = { onSelectPreset(preset.id) },
                            modifier = Modifier.testTag("eq_preset_${preset.id}"),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // 10-Band Vertical Sliders
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 8.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                eqState.bandLevelsDb.forEachIndexed { idx, value ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "%+.0f".format(value),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (value != 0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        BoxSliderVertical(
                            value = value,
                            enabled = eqState.enabled,
                            onValueChange = { onBandChange(idx, it) },
                        )
                        Text(
                            text = eqState.bandLabels.getOrElse(idx) { "" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // AutoEQ Headphone Profiles
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "HEADPHONE PROFILES (AUTOEQ)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Applies reference tonal compensation on top of your EQ curve.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(HEADPHONE_PROFILES, key = { it.id }) { profile ->
                        PrecisionFilterChip(
                            label = if (profile.id == "none") "Bypass" else "${profile.brand} ${profile.model}",
                            selected = eqState.activeHeadphoneId == profile.id,
                            onClick = { onSelectHeadphoneProfile(profile.id) },
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // Dynamics & Engine
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "DYNAMICS & ENGINE",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                LabeledSliderRow(
                    label = "Bass Boost",
                    valueLabel = "${(eqState.bassBoostStrength * 100).roundToInt()}%",
                    value = eqState.bassBoostStrength,
                    range = 0f..1f,
                    enabled = eqState.enabled,
                    onValueChange = onBassBoostChange,
                )
                LabeledSliderRow(
                    label = "Soundstage Virtualizer",
                    valueLabel = "${(eqState.virtualizerStrength * 100).roundToInt()}%",
                    value = eqState.virtualizerStrength,
                    range = 0f..1f,
                    enabled = eqState.enabled,
                    onValueChange = onVirtualizerChange,
                )
                LabeledSliderRow(
                    label = "Playback Speed",
                    valueLabel = "%.2f×".format(playbackSpeed),
                    value = playbackSpeed,
                    range = 0.5f..2.0f,
                    enabled = true,
                    onValueChange = { onPlaybackSpeedChange((it * 20f).roundToInt() / 20f) },
                )
                LabeledSliderRow(
                    label = "Smooth Crossfade",
                    valueLabel = if (crossfadeSeconds == 0) "Off" else "${crossfadeSeconds}s",
                    value = crossfadeSeconds.toFloat(),
                    range = 0f..12f,
                    enabled = true,
                    onValueChange = { onCrossfadeChange(it.roundToInt()) },
                )
            }
        }
    }
}

@Composable
fun PrecisionFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.background
    val fg = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface
    val border = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = fg,
        maxLines = 1,
        modifier = modifier
            .background(bg)
            .border(1.dp, border)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
private fun BoxSliderVertical(
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = -12f..12f,
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .graphicsLayer {
                rotationZ = 270f
                transformOrigin = TransformOrigin(0f, 0f)
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    Constraints(
                        minWidth = constraints.minHeight,
                        maxWidth = constraints.maxHeight,
                        minHeight = constraints.minWidth,
                        maxHeight = constraints.maxWidth,
                    )
                )
                layout(placeable.height, placeable.width) {
                    placeable.place(-placeable.width, 0)
                }
            }
            .width(136.dp)
            .height(34.dp),
    )
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

@Composable
private fun EqResponseCurveCanvas(
    bandsDb: List<Float>,
    modifier: Modifier = Modifier,
) {
    val lineColor = BrandBlueOnDark
    val gridColor = Color.White.copy(alpha = 0.12f)
    val zeroColor = Color.White.copy(alpha = 0.30f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padH = 14.dp.toPx()
        val midY = h / 2f

        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
            val y = h * frac
            drawLine(
                color = if (frac == 0.5f) zeroColor else gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        if (bandsDb.isEmpty()) return@Canvas

        val pts = bandsDb.mapIndexed { idx, db ->
            val x = padH + (w - padH * 2f) * (idx.toFloat() / (bandsDb.size - 1).coerceAtLeast(1))
            val normalized = (db.coerceIn(-12f, 12f) / 12f)
            val y = midY - normalized * (midY - 14.dp.toPx())
            Offset(x, y)
        }

        val curvePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(pts.last().x, h)
            lineTo(pts.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.32f), Color.Transparent)
            ),
        )
        drawPath(
            path = curvePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Butt),
        )
        pts.forEach { p ->
            drawCircle(color = Color.White, radius = 3.dp.toPx(), center = p)
        }
    }
}
