package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.data.model.ThemeMode

val UniversalSans = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold),
)

val TelemetryMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
)

@Immutable
data class TeslaColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val iconActive: Color,
    val iconInactive: Color,
    val controlFill: Color,
    val controlFillActive: Color,
    val onControlActive: Color,
    val accentBlue: Color,
    val accentGreen: Color,
    val accentAmber: Color,
    val accentRed: Color,
    val scrim: Color,
)

private val TeslaDarkColors = TeslaColors(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF171A20),
    surfaceElevated = Color(0xFF1E2128),
    surfaceSubtle = Color(0xFF111317),
    divider = Color(0xFF23262C),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF9EA2AA),
    textMuted = Color(0xFF5C5E62),
    iconActive = Color(0xFFFFFFFF),
    iconInactive = Color(0xFF6E7177),
    controlFill = Color(0xFF1E2127),
    controlFillActive = Color(0xFFFFFFFF),
    onControlActive = Color(0xFF000000),
    accentBlue = Color(0xFF3E6AE1),
    accentGreen = Color(0xFF2BB673),
    accentAmber = Color(0xFFE5A93C),
    accentRed = Color(0xFFE31937),
    scrim = Color(0xB8000000),
)

private val TeslaLightColors = TeslaColors(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF4F4F4),
    surfaceElevated = Color(0xFFEAEAEB),
    surfaceSubtle = Color(0xFFF9F9FA),
    divider = Color(0xFFE1E2E5),
    textPrimary = Color(0xFF171A20),
    textSecondary = Color(0xFF5C5E62),
    textMuted = Color(0xFF8E9299),
    iconActive = Color(0xFF171A20),
    iconInactive = Color(0xFF8E9299),
    controlFill = Color(0xFFEEEEF0),
    controlFillActive = Color(0xFF171A20),
    onControlActive = Color(0xFFFFFFFF),
    accentBlue = Color(0xFF3E6AE1),
    accentGreen = Color(0xFF1D9E5E),
    accentAmber = Color(0xFFC98712),
    accentRed = Color(0xFFD91833),
    scrim = Color(0x7A000000),
)

@Immutable
data class TeslaTypography(
    val heroTitle: TextStyle,
    val screenTitle: TextStyle,
    val sectionTitle: TextStyle,
    val rowTitle: TextStyle,
    val rowSubtitle: TextStyle,
    val body: TextStyle,
    val bodyMuted: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
    val caption: TextStyle,
    val metricLarge: TextStyle,
    val metricMedium: TextStyle,
    val mono: TextStyle,
    val monoSmall: TextStyle,
)

private fun buildTypography(colors: TeslaColors): TeslaTypography = TeslaTypography(
    heroTitle = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        color = colors.textPrimary,
    ),
    screenTitle = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
        color = colors.textPrimary,
    ),
    sectionTitle = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        color = colors.textSecondary,
    ),
    rowTitle = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
        color = colors.textPrimary,
    ),
    rowSubtitle = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = colors.textSecondary,
    ),
    body = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = colors.textPrimary,
    ),
    bodyMuted = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = colors.textSecondary,
    ),
    label = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = colors.textSecondary,
    ),
    button = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
        color = colors.textPrimary,
    ),
    caption = TextStyle(
        fontFamily = UniversalSans,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = colors.textMuted,
    ),
    metricLarge = TextStyle(
        fontFamily = TelemetryMono,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
        color = colors.textPrimary,
    ),
    metricMedium = TextStyle(
        fontFamily = TelemetryMono,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
        color = colors.textPrimary,
    ),
    mono = TextStyle(
        fontFamily = TelemetryMono,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
        color = colors.textSecondary,
    ),
    monoSmall = TextStyle(
        fontFamily = TelemetryMono,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum",
        color = colors.textMuted,
    ),
)

object TeslaMotion {
    val fastFloat = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 700f,
    )
    val fastOffset = spring<IntOffset>(
        dampingRatio = 0.9f,
        stiffness = 620f,
    )
    val panelFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 560f,
    )
}

val LocalTeslaColors = staticCompositionLocalOf { TeslaDarkColors }
val LocalTeslaTypography = staticCompositionLocalOf { buildTypography(TeslaDarkColors) }

object SonataUI {
    val colors: TeslaColors
        @Composable get() = LocalTeslaColors.current
    val type: TeslaTypography
        @Composable get() = LocalTeslaTypography.current
}

@Composable
fun SonataTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colors = if (isDark) TeslaDarkColors else TeslaLightColors
    val typography = remember(colors) { buildTypography(colors) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    val selectionColors = remember(colors.accentBlue) {
        TextSelectionColors(
            handleColor = colors.accentBlue,
            backgroundColor = colors.accentBlue.copy(alpha = 0.28f),
        )
    }

    val indication = remember(colors.textPrimary) {
        TeslaPressIndication(colors.textPrimary)
    }

    // No MaterialTheme wrapper — pure custom monochrome Tesla design system
    CompositionLocalProvider(
        LocalTeslaColors provides colors,
        LocalTeslaTypography provides typography,
        LocalTextSelectionColors provides selectionColors,
        LocalIndication provides indication,
    ) {
        content()
    }
}

private class TeslaPressIndication(
    private val tintColor: Color,
) : androidx.compose.foundation.IndicationNodeFactory {
    override fun create(
        interactionSource: androidx.compose.foundation.interaction.InteractionSource,
    ): androidx.compose.ui.node.DelegatableNode = TeslaPressNode(interactionSource, tintColor)

    override fun hashCode(): Int = tintColor.hashCode()
    override fun equals(other: Any?): Boolean =
        other is TeslaPressIndication && other.tintColor == tintColor
}

private class TeslaPressNode(
    private val interactionSource: androidx.compose.foundation.interaction.InteractionSource,
    private val tintColor: Color,
) : androidx.compose.ui.Modifier.Node(), androidx.compose.ui.node.DrawModifierNode {
    private var isPressed = false
    private var isHovered = false

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is androidx.compose.foundation.interaction.PressInteraction.Press -> {
                        isPressed = true
                        invalidateDraw()
                    }
                    is androidx.compose.foundation.interaction.PressInteraction.Release,
                    is androidx.compose.foundation.interaction.PressInteraction.Cancel -> {
                        isPressed = false
                        invalidateDraw()
                    }
                    is androidx.compose.foundation.interaction.HoverInteraction.Enter -> {
                        isHovered = true
                        invalidateDraw()
                    }
                    is androidx.compose.foundation.interaction.HoverInteraction.Exit -> {
                        isHovered = false
                        invalidateDraw()
                    }
                }
            }
        }
    }

    override fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.draw() {
        drawContent()
        val alpha = when {
            isPressed -> 0.09f
            isHovered -> 0.04f
            else -> 0f
        }
        if (alpha > 0f) {
            drawRect(color = tintColor.copy(alpha = alpha))
        }
    }
}
