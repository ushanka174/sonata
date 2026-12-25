package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueOnDark
import com.example.ui.theme.OnDark
import com.example.ui.theme.SonataMotion
import com.example.ui.theme.SurfaceDark

/**
 * Sharp 0.dp BMW-style toggle switch replacing Material 3's rounded pill Switch.
 */
@Composable
fun PrecisionSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val trackWidth = 46.dp
    val trackHeight = 24.dp
    val thumbSize = 18.dp
    val pad = 3.dp

    val targetTrack = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHigh
        checked -> BrandBlue
        else -> MaterialTheme.colorScheme.background
    }
    val targetBorder = when {
        !enabled -> MaterialTheme.colorScheme.outlineVariant
        checked -> BrandBlue
        else -> MaterialTheme.colorScheme.outline
    }
    val targetThumb = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        checked -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    val trackColor by animateColorAsState(
        targetValue = targetTrack,
        animationSpec = tween(160, easing = SonataMotion.EaseOut),
        label = "sw_track",
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(160, easing = SonataMotion.EaseOut),
        label = "sw_border",
    )
    val thumbColor by animateColorAsState(
        targetValue = targetThumb,
        animationSpec = tween(160, easing = SonataMotion.EaseOut),
        label = "sw_thumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - pad else pad,
        animationSpec = SonataMotion.snappySpring(),
        label = "sw_offset",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .background(trackColor)
                .border(1.dp, borderColor),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .background(thumbColor),
            )
        }
    }
}

/**
 * Sharp machined horizontal fader (0.dp corners, 2.dp hairline track, rectangular thumb)
 * replacing Material 3's rounded pill Slider.
 */
@Composable
fun PrecisionHorizontalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.7f else 0.35f)
    val thumbColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
    val thumbInner = MaterialTheme.colorScheme.background

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val haptics = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    val grabScale by animateFloatAsState(
        targetValue = if (isDragging) 1.24f else 1f,
        animationSpec = SonataMotion.microSpring(),
        label = "slider_grab_scale",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    latestOnChange(valueRange.start + f * span)
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                ) { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    latestOnChange(valueRange.start + f * span)
                }
            },
    ) {
        val w = size.width
        val cy = size.height / 2f
        val trackH = 2.dp.toPx()
        val thumbW = (10.dp * grabScale).toPx()
        val thumbH = (22.dp * grabScale).toPx()
        val usableW = (w - thumbW).coerceAtLeast(1f)
        val thumbX = fraction * usableW

        // Full base track
        drawRect(
            color = trackColor,
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(w, trackH),
        )
        // Active fill
        drawRect(
            color = activeColor,
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(thumbX + thumbW / 2f, trackH),
        )
        // Machined rectangular knob
        drawRect(
            color = thumbColor,
            topLeft = Offset(thumbX, cy - thumbH / 2f),
            size = Size(thumbW, thumbH),
        )
        // Center hairline notch on knob
        drawRect(
            color = thumbInner,
            topLeft = Offset(thumbX + thumbW / 2f - 0.75.dp.toPx(), cy - thumbH / 2f + 4.dp.toPx()),
            size = Size(1.5.dp.toPx(), thumbH - 8.dp.toPx()),
        )
    }
}

/**
 * Sharp machined vertical EQ fader (0.dp corners, bipolar center-zero fill)
 * replacing rotated Material 3 Sliders.
 */
@Composable
fun PrecisionVerticalFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = -12f..12f,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.75f else 0.35f)
    val zeroTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val thumbColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
    val thumbNotch = MaterialTheme.colorScheme.background

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)

    Canvas(
        modifier = modifier
            .width(34.dp)
            .height(144.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val f = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    latestOnChange(valueRange.start + f * span)
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val f = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    latestOnChange(valueRange.start + f * span)
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val midY = h / 2f
        val trackW = 2.dp.toPx()
        val thumbW = 18.dp.toPx()
        val thumbH = 9.dp.toPx()
        val pad = thumbH / 2f
        val usableH = (h - thumbH).coerceAtLeast(1f)
        val thumbCenterY = h - pad - fraction * usableH

        // Center 0 dB hairline tick
        drawRect(
            color = zeroTickColor,
            topLeft = Offset(cx - 10.dp.toPx(), midY - 0.5.dp.toPx()),
            size = Size(20.dp.toPx(), 1.dp.toPx()),
        )
        // Base vertical track
        drawRect(
            color = trackColor,
            topLeft = Offset(cx - trackW / 2f, pad),
            size = Size(trackW, usableH),
        )
        // Bipolar fill from 0 dB center to knob
        val fillTop = minOf(midY, thumbCenterY)
        val fillBottom = maxOf(midY, thumbCenterY)
        drawRect(
            color = activeColor,
            topLeft = Offset(cx - trackW / 2f, fillTop),
            size = Size(trackW, (fillBottom - fillTop).coerceAtLeast(1.dp.toPx())),
        )
        // Sharp rectangular fader cap
        drawRect(
            color = thumbColor,
            topLeft = Offset(cx - thumbW / 2f, thumbCenterY - thumbH / 2f),
            size = Size(thumbW, thumbH),
        )
        // Center indicator notch
        drawRect(
            color = thumbNotch,
            topLeft = Offset(cx - thumbW / 2f + 3.dp.toPx(), thumbCenterY - 0.75.dp.toPx()),
            size = Size(thumbW - 6.dp.toPx(), 1.5.dp.toPx()),
        )
    }
}

/**
 * Sharp 0.dp dark-navy toast/snackbar bar with left BMW Blue accent rule.
 */
@Composable
fun PrecisionSnackbarBar(
    message: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .background(SurfaceDark)
            .border(1.dp, Color.White.copy(alpha = 0.14f))
            .testTag("precision_snackbar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(44.dp)
                .background(BrandBlueOnDark),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
            ),
            color = OnDark,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp, horizontal = 2.dp),
        )
    }
}

/**
 * Sharp rectangular 0.dp drag handle replacing Material 3's rounded pill sheet handle.
 */
@Composable
fun PrecisionSheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(2.dp)
                .background(MaterialTheme.colorScheme.outline),
        )
    }
}
