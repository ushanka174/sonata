package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

private val PrecisionLightScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = OnPrimary,
    primaryContainer = SurfaceDark,
    onPrimaryContainer = OnDark,
    secondary = Ink,
    onSecondary = OnPrimary,
    secondaryContainer = SurfaceStrong,
    onSecondaryContainer = Ink,
    tertiary = BrandBlueActive,
    onTertiary = OnPrimary,
    tertiaryContainer = SurfaceCard,
    onTertiaryContainer = Ink,
    background = CanvasWhite,
    onBackground = Ink,
    surface = CanvasWhite,
    onSurface = Ink,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = Muted,
    surfaceContainerLowest = CanvasWhite,
    surfaceContainerLow = SurfaceSoft,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceStrong,
    surfaceContainerHighest = SurfaceStrong,
    outline = HairlineStrong,
    outlineVariant = Hairline,
    error = SemanticError,
    onError = OnPrimary,
)

private val PrecisionDarkScheme = darkColorScheme(
    primary = BrandBlueOnDark,
    onPrimary = OnPrimary,
    primaryContainer = SurfaceDarkElevated,
    onPrimaryContainer = OnDark,
    secondary = OnDark,
    onSecondary = SurfaceDark,
    secondaryContainer = SurfaceDarkElevated,
    onSecondaryContainer = OnDark,
    tertiary = StripeBlueLight,
    onTertiary = OnPrimary,
    tertiaryContainer = SurfaceDarkElevated,
    onTertiaryContainer = OnDark,
    background = SurfaceDark,
    onBackground = OnDark,
    surface = SurfaceDark,
    onSurface = OnDark,
    surfaceVariant = SurfaceDarkElevated,
    onSurfaceVariant = OnDarkSoft,
    surfaceContainerLowest = SurfaceDark,
    surfaceContainerLow = SurfaceDarkDeep,
    surfaceContainer = SurfaceDarkElevated,
    surfaceContainerHigh = SurfaceDarkHighest,
    surfaceContainerHighest = SurfaceDarkHighest,
    outline = HairlineDark,
    outlineVariant = HairlineDark,
    error = SemanticErrorOnDark,
    onError = OnPrimary,
)

// Binary precision geometry: 0.dp rectangular everywhere (circles only explicitly on icon buttons/avatars).
private val PrecisionShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
)

@Composable
private fun ColorScheme.animated(): ColorScheme {
    val spec = tween<Color>(durationMillis = 260, easing = SonataMotion.EaseOut)
    val animPrimary by animateColorAsState(primary, spec, label = "c_primary")
    val animBackground by animateColorAsState(background, spec, label = "c_bg")
    val animOnBackground by animateColorAsState(onBackground, spec, label = "c_on_bg")
    val animSurface by animateColorAsState(surface, spec, label = "c_surface")
    val animOnSurface by animateColorAsState(onSurface, spec, label = "c_on_surface")
    val animOnSurfaceVariant by animateColorAsState(onSurfaceVariant, spec, label = "c_on_sv")
    val animContainer by animateColorAsState(surfaceContainer, spec, label = "c_container")
    val animContainerLow by animateColorAsState(surfaceContainerLow, spec, label = "c_container_low")
    val animOutline by animateColorAsState(outlineVariant, spec, label = "c_outline")
    return copy(
        primary = animPrimary,
        background = animBackground,
        onBackground = animOnBackground,
        surface = animSurface,
        onSurface = animOnSurface,
        onSurfaceVariant = animOnSurfaceVariant,
        surfaceContainer = animContainer,
        surfaceContainerLow = animContainerLow,
        outlineVariant = animOutline,
    )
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    val rawScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> PrecisionDarkScheme
        else -> PrecisionLightScheme
    }

    MaterialTheme(
        colorScheme = rawScheme.animated(),
        typography = SonataTypography,
        shapes = PrecisionShapes,
        content = content,
    )
}
