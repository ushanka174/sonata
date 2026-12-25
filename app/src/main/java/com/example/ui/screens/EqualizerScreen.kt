package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
            .testTag("equalizer_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Header + Master Toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Sound Studio",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (eqState.isHardwareAvailable) {
                            "10-band studio UI • ${eqState.hardwareBandCount}-band DSP active"
                        } else {
                            "10-band DSP ready • Attaches on playback"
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
        }

        // Frequency Response Curve Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Frequency Response",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (eqState.enabled) "ACTIVE" else "BYPASSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (eqState.enabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    EqResponseCurveCanvas(
                        bandsDb = if (eqState.enabled) effectiveBands else List(10) { 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    )
                }
            }
        }

        // EQ Presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(BUILT_IN_EQ_PRESETS, key = { it.id }) { preset ->
                        FilterChip(
                            selected = eqState.activePresetId == preset.id,
                            onClick = { onSelectPreset(preset.id) },
                            label = { Text(preset.name) },
                            modifier = Modifier.testTag("eq_preset_${preset.id}"),
                        )
                    }
                }
            }
        }

        // 10-Band Vertical Sliders
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                    color = if (value != 0f) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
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
                }
            }
        }

        // Headphone Compensation (AutoEQ-inspired)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "Headphone Profiles (AutoEQ)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Applies gentle tonal compensation curves on top of your EQ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(HEADPHONE_PROFILES, key = { it.id }) { profile ->
                        FilterChip(
                            selected = eqState.activeHeadphoneId == profile.id,
                            onClick = { onSelectHeadphoneProfile(profile.id) },
                            label = { Text(if (profile.id == "none") "Bypass" else "${profile.brand} ${profile.model}") },
                        )
                    }
                }
            }
        }

        // Spatial & Dynamics Controls
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("Dynamics & Engine", style = MaterialTheme.typography.titleMedium)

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
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
        )
    }
}

@Composable
private fun EqResponseCurveCanvas(
    bandsDb: List<Float>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)
    val zeroColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val fillStart = lineColor.copy(alpha = 0.35f)
    val fillEnd = lineColor.copy(alpha = 0.02f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padH = 14.dp.toPx()
        val midY = h / 2f

        // Grid lines (+6, 0, -6 dB)
        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
            val y = h * frac
            drawLine(
                color = if (frac == 0.5f) zeroColor else gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (frac == 0.5f) 1.2.dp.toPx() else 0.8.dp.toPx(),
            )
        }

        if (bandsDb.isEmpty()) return@Canvas

        val pts = bandsDb.mapIndexed { idx, db ->
            val x = padH + (w - padH * 2f) * (idx.toFloat() / (bandsDb.size - 1).coerceAtLeast(1))
            val normalized = (db.coerceIn(-12f, 12f) / 12f)
            val y = midY - normalized * (midY - 12.dp.toPx())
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
            brush = Brush.verticalGradient(listOf(fillStart, fillEnd)),
        )
        drawPath(
            path = curvePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
        pts.forEach { p ->
            drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = p)
        }
    }
}
