package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val SonataDarkScheme = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = OnCoralDark,
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = OnCoralContainerDark,
    secondary = VioletSecondary,
    onSecondary = OnVioletDark,
    secondaryContainer = VioletContainerDark,
    onSecondaryContainer = OnVioletContainerDark,
    tertiary = AmberTertiary,
    onTertiary = OnAmberDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = ObsidianBackground,
    onBackground = IvoryOnSurface,
    surface = ObsidianSurface,
    onSurface = IvoryOnSurface,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = MutedOnSurfaceVariant,
    surfaceContainerLowest = ObsidianSurfaceLowest,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = SubtleOutline,
    outlineVariant = SoftOutlineVariant,
)

private val SonataLightScheme = lightColorScheme(
    primary = CoralPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = CoralContainerLight,
    onPrimaryContainer = OnCoralContainerLight,
    secondary = VioletSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = VioletContainerLight,
    onSecondaryContainer = OnVioletContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberContainerLight,
    background = LinenBackground,
    onBackground = EspressoOnSurface,
    surface = LinenSurface,
    onSurface = EspressoOnSurface,
    surfaceVariant = LinenSurfaceContainer,
    onSurfaceVariant = SlateOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LinenSurfaceLow,
    surfaceContainer = LinenSurfaceContainer,
    surfaceContainerHigh = LinenSurfaceHigh,
    surfaceContainerHighest = LinenSurfaceHighest,
    outline = LinenOutline,
    outlineVariant = LinenOutlineVariant,
)

private val SonataShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SonataTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> SonataDarkScheme
        else -> SonataLightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SonataTypography,
        shapes = SonataShapes,
        content = content,
    )
}
