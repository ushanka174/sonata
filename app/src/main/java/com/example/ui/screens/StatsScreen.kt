package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ListeningStats
import com.example.data.model.formatHoursMinutes
import com.example.ui.components.TeslaActionButton
import com.example.ui.components.TeslaButtonVariant
import com.example.ui.components.TeslaDialogOverlay
import com.example.ui.components.TeslaHairline
import com.example.ui.components.TeslaIcon
import com.example.ui.components.TeslaIconButton
import com.example.ui.components.TeslaListRow
import com.example.ui.components.TeslaProgressBar
import com.example.ui.components.TeslaText
import com.example.ui.theme.SonataUI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    stats: ListeningStats,
    onClearStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    var confirmClear by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("stats_screen"),
        contentPadding = PaddingValues(bottom = 52.dp),
    ) {
        item {
            TeslaListRow(
                title = "Listening summary",
                subtitle = "Stored strictly on this device",
                trailingContent = if (stats.totalPlays > 0) {
                    {
                        TeslaIconButton(
                            onClick = { confirmClear = true },
                            modifier = Modifier.testTag("clear_stats_button"),
                        ) {
                            TeslaIcon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Clear listening history",
                                tint = colors.accentRed,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                } else null,
            )
            TeslaHairline()
        }

        // Architectural 2x2 hairline metric grid
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    MetricCell(formatHoursMinutes(stats.totalListeningMs), "Time listened", Modifier.weight(1f))
                    Box(modifier = Modifier.width(0.8.dp).height(88.dp).background(colors.divider))
                    MetricCell(stats.totalPlays.toString(), "Total plays", Modifier.weight(1f))
                }
                TeslaHairline()
                Row(modifier = Modifier.fillMaxWidth()) {
                    MetricCell(stats.uniqueTracksPlayed.toString(), "Unique tracks", Modifier.weight(1f))
                    Box(modifier = Modifier.width(0.8.dp).height(88.dp).background(colors.divider))
                    MetricCell("${stats.streakDays}d", "Active streak", Modifier.weight(1f))
                }
                TeslaHairline()
            }
        }

        if (stats.totalPlays == 0) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TeslaText("No playback records yet", style = SonataUI.type.rowTitle)
                    TeslaText(
                        "Play any track for 5 seconds or more and your local listening statistics will appear here.",
                        style = SonataUI.type.bodyMuted,
                        color = colors.textSecondary,
                    )
                }
            }
        } else {
            if (stats.topSongs.isNotEmpty()) {
                item {
                    val maxPlays = stats.topSongs.maxOf { it.playCount }.coerceAtLeast(1)
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        TeslaText("Top tracks", style = SonataUI.type.sectionTitle)
                        stats.topSongs.forEachIndexed { idx, song ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TeslaText(
                                        text = "%02d".format(idx + 1),
                                        style = SonataUI.type.mono,
                                        color = colors.accentBlue,
                                        modifier = Modifier.width(32.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        TeslaText(song.title, style = SonataUI.type.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        TeslaText(song.artist, style = SonataUI.type.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    TeslaText("${song.playCount}×", style = SonataUI.type.mono, color = colors.textPrimary)
                                }
                                TeslaProgressBar(
                                    progress = song.playCount.toFloat() / maxPlays.toFloat(),
                                    height = 2.dp,
                                    activeColor = if (idx == 0) colors.accentGreen else colors.textPrimary,
                                    trackColor = colors.divider,
                                )
                            }
                        }
                    }
                    TeslaHairline()
                }
            }

            if (stats.recentHistory.isNotEmpty()) {
                item {
                    val recent = stats.recentHistory.take(12)
                    Column {
                        TeslaText(
                            text = "Recent plays",
                            style = SonataUI.type.sectionTitle,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
                        )
                        recent.forEachIndexed { idx, item ->
                            TeslaListRow(
                                title = item.title,
                                subtitle = item.artist,
                                trailingText = dateFmt.format(Date(item.playedAtMs)),
                            )
                            if (idx < recent.lastIndex) {
                                TeslaHairline(horizontalPadding = 20.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        TeslaDialogOverlay(
            title = "Clear listening history?",
            onDismiss = { confirmClear = false },
            content = {
                TeslaText(
                    "This deletes your local play telemetry stored on this device.",
                    style = SonataUI.type.bodyMuted,
                    color = colors.textSecondary,
                )
            },
            actions = {
                TeslaActionButton(
                    label = "Cancel",
                    variant = TeslaButtonVariant.SUBTLE,
                    onClick = { confirmClear = false },
                )
                TeslaActionButton(
                    label = "Clear",
                    variant = TeslaButtonVariant.DANGER,
                    onClick = {
                        onClearStats()
                        confirmClear = false
                    },
                )
            },
        )
    }
}

@Composable
private fun MetricCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    Column(
        modifier = modifier
            .height(88.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        TeslaText(text = value, style = SonataUI.type.metricLarge, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        TeslaText(text = label, style = SonataUI.type.caption, color = colors.textSecondary)
    }
}
