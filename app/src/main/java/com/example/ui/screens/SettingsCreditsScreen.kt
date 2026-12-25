package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.annotation.DrawableRes
import com.example.data.local.SonataSettings
import com.example.data.model.ThemeMode
import com.example.ui.components.Lucide
import com.example.ui.components.TricolorStripeDivider
import com.example.ui.theme.BrandBlueOnDark
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnDarkSoft
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.pressScale

@Composable
fun SettingsCreditsScreen(
    settings: SonataSettings,
    sleepTimerRemainingSec: Int,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onStarterTracksToggle: (Boolean) -> Unit,
    onSleepTimerSelect: (Int) -> Unit,
    onRescanLibrary: () -> Unit,
    onImportAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(bottom = 64.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(
                        painter = painterResource(Lucide.ArrowLeft),
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // Appearance section
        item {
            SettingsBand(title = "APPEARANCE") {
                Text(
                    text = "Surface Theme",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        PrecisionFilterChip(
                            label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                SettingsToggleRow(
                    title = "Material You Dynamic Color",
                    subtitle = "Pull system wallpaper accents on Android 12+",
                    checked = settings.dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // Playback & Sleep Timer
        item {
            SettingsBand(title = "PLAYBACK & TIMER") {
                SettingsToggleRow(
                    title = "Gapless Playback",
                    subtitle = "Eliminate silence between sequential tracks",
                    checked = settings.gaplessPlayback,
                    onCheckedChange = onGaplessChange,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (sleepTimerRemainingSec > 0) {
                        "Sleep Timer  ·  ${sleepTimerRemainingSec / 60}:${"%02d".format(sleepTimerRemainingSec % 60)} left"
                    } else "Sleep Timer",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
                        PrecisionFilterChip(
                            label = label,
                            selected = mins == 0 && sleepTimerRemainingSec == 0,
                            onClick = { onSleepTimerSelect(mins) },
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // Library Controls
        item {
            SettingsBand(title = "LIBRARY") {
                SettingsToggleRow(
                    title = "Built-in Starter Suite",
                    subtitle = "Three synthesized stereo WAV tracks with synced lyrics",
                    checked = settings.starterTracksEnabled,
                    onCheckedChange = onStarterTracksToggle,
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    iconRes = Lucide.RefreshCw,
                    title = "Rescan Device Audio",
                    subtitle = "Index songs via Android MediaStore",
                    onClick = onRescanLibrary,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    iconRes = Lucide.FolderPlus,
                    title = "Import Audio Files",
                    subtitle = "Add MP3, FLAC, WAV, OGG, or M4A via picker",
                    onClick = onImportAudio,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // Dark Navy Credits Band honoring Eldar
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .testTag("credits_card"),
            ) {
                TricolorStripeDivider(height = 4.dp)
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_sonata_v0_mark_1798165506859),
                            contentDescription = stringResource(R.string.cd_app_icon),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "Sonata",
                                style = MaterialTheme.typography.headlineMedium,
                                color = OnDark,
                            )
                            Text(
                                text = "VERSION 1.0  ·  BUILD 1",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnDarkSoft,
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "CREDITS",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandBlueOnDark,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Eldar",
                                style = MaterialTheme.typography.headlineMedium,
                                color = OnDark,
                            )
                            Text(
                                text = "Creator & Project Lead",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnDarkSoft,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("E", style = MaterialTheme.typography.titleLarge, color = OnDark)
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(Lucide.ShieldCheck), contentDescription = null, tint = BrandBlueOnDark, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnDark,
                        )
                    }
                }
            }
        }

        // Soft grey footer band
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(24.dp),
            ) {
                Text(
                    text = "OPEN-SOURCE ARCHITECTURE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Jetpack Compose · Material 3 · Media3 ExoPlayer · Room · DataStore · Coil · Lucide · OkHttp · LRCLib",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsBand(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.98f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
