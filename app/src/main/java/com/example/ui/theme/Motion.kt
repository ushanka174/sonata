package com.example.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Shared precision motion tokens for Sonata:
 * silky exponential ease-out curves paired with restrained, well-damped springs.
 */
object SonataMotion {
    val EaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseInOut = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    const val DurationFast = 180
    const val DurationMedium = 280
    const val DurationSlow = 400

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 460f,
    )

    fun <T> smoothSpring() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = 280f,
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = 320f,
    )

    /** Smooth cross-fade with subtle upward drift for primary screens & tabs. */
    fun screenTransition(): ContentTransform =
        (fadeIn(tween(DurationMedium, easing = EaseOut)) +
            slideInVertically(tween(DurationMedium, easing = EaseOut)) { it / 28 }) togetherWith
            fadeOut(tween(DurationFast, easing = EaseInOut))

    /** Crisp icon morph for play/pause, favorite heart, and toggle icons. */
    fun iconTransition(): ContentTransform =
        (fadeIn(tween(150, easing = EaseOut)) +
            scaleIn(tween(180, easing = EaseOut), initialScale = 0.72f)) togetherWith
            (fadeOut(tween(110, easing = EaseInOut)) +
                scaleOut(tween(130, easing = EaseInOut), targetScale = 0.72f))

    /** Horizontal slide-fade for segmented sub-tabs (e.g. Library filters, Studio tabs). */
    fun AnimatedContentTransitionScope<Int>.subTabTransition(): ContentTransform {
        val forward = targetState >= initialState
        val offsetSign = if (forward) 1 else -1
        return (fadeIn(tween(240, easing = EaseOut)) +
            slideInHorizontallyCompat(offsetSign)) togetherWith
            (fadeOut(tween(150, easing = EaseInOut)) +
                slideOutHorizontallyCompat(-offsetSign))
    }

    private fun slideInHorizontallyCompat(sign: Int) =
        androidx.compose.animation.slideInHorizontally(tween(240, easing = EaseOut)) { width ->
            (width * 0.08f * sign).toInt()
        }

    private fun slideOutHorizontallyCompat(sign: Int) =
        androidx.compose.animation.slideOutHorizontally(tween(160, easing = EaseInOut)) { width ->
            (width * 0.06f * sign).toInt()
        }
}

/**
 * Adds a subtle, silky spring scale response when a control is pressed.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = SonataMotion.snappySpring(),
        label = "press_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
