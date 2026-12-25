package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SonataMotion
import kotlin.math.abs
import kotlin.math.sin

/**
 * Sharp, machined rectangular waveform scrubber rendered on Canvas (0px bar corners)
 * with spring-expanded grab head and haptic feedback.
 */
@Composable
fun WaveformScrubber(
    trackId: String,
    progress: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int = 56,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.outline
    val restingHeadColor = MaterialTheme.colorScheme.onSurface
    val haptics = LocalHapticFeedback.current

    val amplitudes = remember(trackId, barCount) {
        val seed = trackId.hashCode()
        List(barCount) { idx ->
            val phase = (idx.toFloat() / barCount) * Math.PI.toFloat()
            val envelope = 0.25f + 0.75f * sin(phase)
            val ripple = abs(sin((idx * 1.73f) + (seed % 97) * 0.19f))
            val detail = abs(sin((idx * 0.58f) + (seed % 31) * 0.41f))
            (0.16f + (ripple * 0.54f + detail * 0.30f) * envelope).coerceIn(0.14f, 1f)
        }
    }

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = SonataMotion.snappySpring(),
        label = "wave_progress",
    )
    val shownProgress = if (isDragging) dragFraction else smoothProgress
    val headScale by animateFloatAsState(
        targetValue = if (isDragging) 1.0f else 0.0f,
        animationSpec = SonataMotion.microSpring(),
        label = "wave_head_scale",
    )
    val headColor by animateColorAsState(
        targetValue = if (isDragging) activeColor else restingHeadColor,
        animationSpec = SonataMotion.microSpring(),
        label = "wave_head_color",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("waveform_scrubber")
            .pointerInput(trackId) {
                detectTapGestures { offset ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(trackId) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        isDragging = false
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeekFraction(dragFraction)
                    },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                )
            },
    ) {
        val totalW = size.width
        val totalH = size.height
        val slotW = totalW / barCount
        val barW = (slotW * 0.52f).coerceAtLeast(1.5.dp.toPx())
        val centerY = totalH / 2f
        val barScale = 0.78f + headScale * 0.14f

        amplitudes.forEachIndexed { idx, amp ->
            val x = idx * slotW + (slotW - barW) / 2f
            val barFrac = idx.toFloat() / (barCount - 1).coerceAtLeast(1)
            val isPlayed = barFrac <= shownProgress
            val barH = (amp * totalH * barScale).coerceAtLeast(3.dp.toPx())
            drawRect(
                color = if (isPlayed) activeColor else inactiveColor,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barW, barH),
            )
        }

        val headW = (2.dp + (2.dp * headScale)).toPx()
        val headInset = (4.dp - (3.dp * headScale)).toPx()
        val headX = (shownProgress * totalW).coerceIn(headW, totalW - headW)
        drawLine(
            color = headColor,
            start = Offset(headX, headInset),
            end = Offset(headX, totalH - headInset),
            strokeWidth = headW,
        )
    }
}
