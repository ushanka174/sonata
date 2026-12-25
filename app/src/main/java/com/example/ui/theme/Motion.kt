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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/**
 * Flagship physics-based motion tokens for Sonata:
 * velocity-preserving springs for interactive elements, gesture tracking,
 * and spatial depth transitions instead of rigid legacy duration tweens.
 */
object SonataMotion {
    val EaseOut = CubicBezierEasing(0.20f, 1.0f, 0.30f, 1.0f)
    val EaseInOut = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1.0f)

    const val DurationFast = 150
    const val DurationMedium = 240
    const val DurationSlow = 360

    /** Micro-feedback: switches, tab expansion, hearts, active indicators. */
    fun <T> microSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = 480f,
    )

    /** Snappy tactile response for buttons, indicators, and selection bars. */
    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 420f,
    )

    /** Fluid drag/gesture settling for sheets and mini-player reveal. */
    fun <T> gestureSpring() = spring<T>(
        dampingRatio = 0.86f,
        stiffness = 280f,
    )

    /** Weighty spatial motion for full-screen transitions & background depth recession. */
    fun <T> macroSpring() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = 240f,
    )

    /** Smooth general-purpose spring. */
    fun <T> smoothSpring() = spring<T>(
        dampingRatio = 0.86f,
        stiffness = 300f,
    )

    /** Subtle playful overshoot reserved exclusively for micro confirmations (like favorite heart). */
    fun <T> gentleSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = 360f,
    )

    /** IntOffset spring helper for sliding sheets/bars cleanly. */
    fun sheetSpring() = spring<IntOffset>(
        dampingRatio = 0.88f,
        stiffness = 290f,
    )

    /**
     * Directional spatial transition for primary screens:
     * subtle depth scale + crisp fade + physics-driven horizontal drift (no clunky vertical bounce).
     */
    fun screenTransition(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return (fadeIn(tween(180, easing = EaseOut)) +
            scaleIn(spring(dampingRatio = 0.9f, stiffness = 360f), initialScale = 0.975f) +
            slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 360f)) { (it * 0.05f * dir).toInt() }) togetherWith
            (fadeOut(tween(120, easing = EaseInOut)) +
                scaleOut(tween(140, easing = EaseInOut), targetScale = 0.985f) +
                slideOutHorizontally(tween(140, easing = EaseInOut)) { (-it * 0.03f * dir).toInt() })
    }

    /** Crisp icon morph with fast scale spring for play/pause, favorite heart, and toggles. */
    fun iconTransition(): ContentTransform =
        (fadeIn(tween(120, easing = EaseOut)) +
            scaleIn(spring(dampingRatio = 0.72f, stiffness = 520f), initialScale = 0.65f)) togetherWith
            (fadeOut(tween(90, easing = EaseInOut)) +
                scaleOut(tween(90, easing = EaseInOut), targetScale = 0.65f))

    /** Fluid horizontal spring-slide for segmented sub-tabs (Library filters, Studio tabs). */
    fun AnimatedContentTransitionScope<Int>.subTabTransition(): ContentTransform {
        val forward = targetState >= initialState
        val offsetSign = if (forward) 1 else -1
        return (fadeIn(tween(180, easing = EaseOut)) +
            slideInHorizontally(spring(dampingRatio = 0.88f, stiffness = 380f)) { width ->
                (width * 0.06f * offsetSign).toInt()
            }) togetherWith
            (fadeOut(tween(110, easing = EaseInOut)) +
                slideOutHorizontally(tween(130, easing = EaseInOut)) { width ->
                    (-width * 0.04f * offsetSign).toInt()
                })
    }
}

/**
 * Adds a crisp, GPU-only spring compression response when a control is pressed.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = SonataMotion.microSpring(),
        label = "press_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
