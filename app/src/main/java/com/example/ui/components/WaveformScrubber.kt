package com.example.ui.components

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Interactive Expressive waveform scrubber rendered on Canvas. Generates a deterministic
 * bar profile per trackId so each song displays a unique acoustic silhouette.
 */
@Composable
fun WaveformScrubber(
    trackId: String,
    progress: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int = 52,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    val thumbColor = MaterialTheme.colorScheme.onSurface

    val amplitudes = remember(trackId, barCount) {
        val seed = trackId.hashCode()
        List(barCount) { idx ->
            val phase = (idx.toFloat() / barCount) * Math.PI.toFloat()
            val envelope = 0.28f + 0.72f * sin(phase)
            val ripple = abs(sin((idx * 1.73f) + (seed % 97) * 0.19f))
            val detail = abs(sin((idx * 0.58f) + (seed % 31) * 0.41f))
            (0.18f + (ripple * 0.52f + detail * 0.30f) * envelope).coerceIn(0.16f, 1f)
        }
    }

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val shownProgress = if (isDragging) dragFraction else progress.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("waveform_scrubber")
            .pointerInput(trackId) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(trackId) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        isDragging = false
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
        val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
        val corner = CornerRadius(barW / 2f, barW / 2f)
        val centerY = totalH / 2f

        amplitudes.forEachIndexed { idx, amp ->
            val x = idx * slotW + (slotW - barW) / 2f
            val barFrac = idx.toFloat() / (barCount - 1).coerceAtLeast(1)
            val isPlayed = barFrac <= shownProgress
            val barH = (amp * totalH * 0.82f).coerceAtLeast(4.dp.toPx())
            drawRoundRect(
                color = if (isPlayed) activeColor else inactiveColor,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barW, barH),
                cornerRadius = corner,
            )
        }

        // Playhead indicator
        val headX = (shownProgress * totalW).coerceIn(3.dp.toPx(), totalW - 3.dp.toPx())
        drawLine(
            color = thumbColor,
            start = Offset(headX, 4.dp.toPx()),
            end = Offset(headX, totalH - 4.dp.toPx()),
            strokeWidth = 2.5.dp.toPx(),
        )
        drawCircle(
            color = thumbColor,
            radius = if (isDragging) 6.dp.toPx() else 4.dp.toPx(),
            center = Offset(headX, centerY),
        )
    }
}
