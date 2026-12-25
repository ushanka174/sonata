package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.SonataSettings
import com.example.data.model.ThemeMode
import com.example.ui.components.TeslaHairline
import com.example.ui.components.TeslaIcon
import com.example.ui.components.TeslaIconButton
import com.example.ui.components.TeslaListRow
import com.example.ui.components.TeslaSegmentedBar
import com.example.ui.components.TeslaText
import com.example.ui.components.TeslaToggle
import com.example.ui.components.TeslaTopBar
import com.example.ui.theme.SonataUI

@Composable
fun SettingsCreditsScreen(
    settings: SonataSettings,
    sleepTimerRemainingSec: Int,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onOpenStudio: () -> Unit,
    onSleepTimerSelect: (Int) -> Unit,
    onRescanLibrary: () -> Unit,
    onImportAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("settings_screen"),
    ) {
        TeslaTopBar(
            title = "Settings",
            navigationContent = {
                TeslaIconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    TeslaIcon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(22.dp))
                }
            },
        )
        TeslaHairline()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 52.dp),
        ) {
            // Appearance section
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TeslaText("Appearance", style = SonataUI.type.sectionTitle)
                    TeslaSegmentedBar(
                        options = ThemeMode.entries.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                        selectedIndex = ThemeMode.entries.indexOf(settings.themeMode),
                        onSelect = { idx -> onThemeModeChange(ThemeMode.entries[idx]) },
                        optionTestTag = { idx -> "theme_mode_${ThemeMode.entries[idx].name.lowercase()}" },
                    )
                }
                TeslaHairline()
            }

            // Playback & timer section
            item {
                TeslaListRow(
                    title = "Gapless playback",
                    subtitle = "Eliminate silence between sequential tracks",
                    trailingContent = {
                        TeslaToggle(
                            checked = settings.gaplessPlayback,
                            onCheckedChange = onGaplessChange,
                        )
                    },
                )
                TeslaHairline(horizontalPadding = 20.dp)
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TeslaText("Sleep timer", style = SonataUI.type.rowTitle)
                        TeslaText(
                            text = if (sleepTimerRemainingSec > 0) {
                                "${sleepTimerRemainingSec / 60}:${"%02d".format(sleepTimerRemainingSec % 60)} left"
                            } else "Off",
                            style = SonataUI.type.mono,
                            color = if (sleepTimerRemainingSec > 0) colors.accentAmber else colors.textMuted,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
                            val selected = mins == 0 && sleepTimerRemainingSec == 0
                            TeslaPillChip(
                                label = label,
                                selected = selected,
                                onClick = { onSleepTimerSelect(mins) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                TeslaHairline()
            }

            // Audio & library section
            item {
                TeslaText(
                    text = "Audio & library",
                    style = SonataUI.type.sectionTitle,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
                )
                TeslaListRow(
                    title = "Sound Studio",
                    subtitle = "10-band equalizer, profiles, and statistics",
                    leadingIcon = Icons.Rounded.Tune,
                    showChevron = true,
                    onClick = onOpenStudio,
                )
                TeslaHairline(horizontalPadding = 20.dp)
                TeslaListRow(
                    title = "Rescan device audio",
                    subtitle = "Index songs via Android MediaStore",
                    leadingIcon = Icons.Rounded.Refresh,
                    showChevron = true,
                    onClick = onRescanLibrary,
                )
                TeslaHairline(horizontalPadding = 20.dp)
                TeslaListRow(
                    title = "Import audio files",
                    subtitle = "Add MP3, FLAC, WAV, OGG, or M4A via picker",
                    leadingIcon = Icons.Rounded.CreateNewFolder,
                    showChevron = true,
                    onClick = onImportAudio,
                )
                TeslaHairline()
            }

            // About & Credits section (Eldar strictly inside Settings → Credits)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                        .testTag("credits_card"),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_sonata_v0_mark_1798165506859),
                            contentDescription = stringResource(R.string.cd_app_icon),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.6.dp, colors.divider, RoundedCornerShape(8.dp)),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            TeslaText("Sonata", style = SonataUI.type.screenTitle)
                            TeslaText(
                                text = "Version ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}",
                                style = SonataUI.type.monoSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        TeslaText("Credits", style = SonataUI.type.caption, color = colors.accentBlue)
                        TeslaText("Eldar", style = SonataUI.type.screenTitle)
                        TeslaText(
                            "Creator & Project Lead",
                            style = SonataUI.type.rowSubtitle,
                            color = colors.textSecondary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TeslaIcon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.accentGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        TeslaText(
                            text = stringResource(R.string.privacy_tagline),
                            style = SonataUI.type.caption,
                            color = colors.textSecondary,
                        )
                    }

                    Spacer(Modifier.height(2.dp))
                    TeslaText(
                        text = "Jetpack Compose · Media3 ExoPlayer · Room · DataStore · Coil · OkHttp · LRCLib",
                        style = SonataUI.type.monoSmall,
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
}
