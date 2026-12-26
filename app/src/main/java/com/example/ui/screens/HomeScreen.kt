package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.PlaybackPosition
import com.example.data.model.ListeningStats
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.data.model.formatHoursMinutes
import com.example.ui.components.AlbumArt
import com.example.ui.components.FormatBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TeslaActionButton
import com.example.ui.components.TeslaButtonVariant
import com.example.ui.components.TeslaHairline
import com.example.ui.components.TeslaIcon
import com.example.ui.components.TeslaIconButton
import com.example.ui.components.TeslaListRow
import com.example.ui.components.TeslaQuickControl
import com.example.ui.components.TeslaStatusDot
import com.example.ui.components.TeslaText
import com.example.ui.components.TrackRow
import com.example.ui.theme.SonataUI
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    tracks: List<Track>,
    favoriteIds: Set<String>,
    stats: ListeningStats,
    currentTrack: Track?,
    currentTrackId: String?,
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    positionFlow: StateFlow<PlaybackPosition>,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayPauseCurrent: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onImportAudio: () -> Unit,
    onRequestPermissionAndScan: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLibrary: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTrackMore: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    val favoriteTracks = remember(tracks, favoriteIds) { tracks.filter { it.id in favoriteIds } }
    val heroTrack = currentTrack ?: tracks.firstOrNull()
    val topFormat = remember(tracks) {
        tracks.groupingBy { it.format }.eachCount().maxByOrNull { it.value }?.key ?: "PCM"
    }
    val totalDurationMs = remember(tracks) { tracks.sumOf { it.durationMs } }
    val statusText = when {
        isScanning -> "Scanning storage…"
        isPlaying && currentTrack != null -> "Playing · ${currentTrack.format}"
        tracks.isEmpty() -> "No media loaded"
        currentTrack != null -> "Paused · ${currentTrack.format}"
        else -> "${tracks.size} tracks · Ready"
    }
    val statusColor = when {
        isPlaying -> colors.accentGreen
        isScanning -> colors.accentBlue
        tracks.isEmpty() -> colors.textMuted
        else -> colors.textSecondary
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("home_screen"),
    ) {
        // Minimal Tesla top header: product identity + live status on left, discreet icons on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = tracks.isNotEmpty(), onClick = onOpenLibrary),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TeslaText(
                    text = "Sonata",
                    style = SonataUI.type.heroTitle,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TeslaStatusDot(color = statusColor, size = 6.dp)
                    TeslaText(
                        text = statusText,
                        style = SonataUI.type.rowSubtitle,
                        color = if (isPlaying) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TeslaIconButton(
                onClick = onOpenEqualizer,
                modifier = Modifier.testTag("home_eq_button"),
            ) {
                TeslaIcon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Sound studio",
                    tint = colors.iconInactive,
                    modifier = Modifier.size(22.dp),
                )
            }
            TeslaIconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("home_settings_button"),
            ) {
                TeslaIcon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings and credits",
                    tint = colors.iconInactive,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
        ) {
            if (tracks.isEmpty()) {
                // Architectural acoustic-ring hero canvas for empty state (zero AI clipart)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AcousticEngineGraphic(
                            isActive = isScanning,
                            modifier = Modifier.size(220.dp),
                        )
                        Spacer(Modifier.height(20.dp))
                        TeslaText(
                            text = "Offline audio engine ready",
                            style = SonataUI.type.screenTitle,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        TeslaText(
                            text = "Scan device storage or import local FLAC, MP3, WAV, or M4A files.",
                            style = SonataUI.type.bodyMuted,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(28.dp))
                        TeslaActionButton(
                            label = if (isScanning) "Scanning…" else "Scan device storage",
                            leadingIcon = Icons.Rounded.Refresh,
                            variant = TeslaButtonVariant.PRIMARY,
                            enabled = !isScanning,
                            onClick = onRequestPermissionAndScan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_scan_button"),
                        )
                        Spacer(Modifier.height(10.dp))
                        TeslaActionButton(
                            label = "Import audio files",
                            leadingIcon = Icons.Rounded.CreateNewFolder,
                            variant = TeslaButtonVariant.SECONDARY,
                            onClick = onImportAudio,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_import_button"),
                        )
                    }
                }
            } else {
                // Hero canvas: ambient digital-twin stage framing current/featured track
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (currentTrack != null) onOpenNowPlaying()
                                else onPlayAll()
                            }
                            .padding(top = 12.dp, bottom = 20.dp, start = 20.dp, end = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.size(224.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            HeroStatusRing(
                                positionFlow = positionFlow,
                                hasCurrentTrack = currentTrack != null,
                                isPlaying = isPlaying,
                                modifier = Modifier.fillMaxSize(),
                            )
                            AlbumArt(
                                artUri = heroTrack?.artUri,
                                contentDescription = heroTrack?.title ?: "Featured artwork",
                                size = 164.dp,
                                shape = RoundedCornerShape(6.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        TeslaText(
                            text = heroTrack?.title.orEmpty(),
                            style = SonataUI.type.screenTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TeslaText(
                                text = heroTrack?.artist.orEmpty(),
                                style = SonataUI.type.rowSubtitle,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (heroTrack != null) {
                                FormatBadge(label = heroTrack.format)
                            }
                        }
                    }
                }

                // Signature Tesla horizontal quick-control strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TeslaQuickControl(
                            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            label = if (isPlaying) "Pause" else "Play",
                            active = isPlaying,
                            onClick = {
                                if (currentTrack != null) onPlayPauseCurrent()
                                else onPlayAll()
                            },
                            modifier = Modifier.testTag("hero_play_button"),
                        )
                        TeslaQuickControl(
                            icon = Icons.Rounded.Shuffle,
                            label = "Shuffle",
                            active = shuffleEnabled,
                            accentFill = true,
                            onClick = onShuffleAll,
                            modifier = Modifier.testTag("hero_shuffle_button"),
                        )
                        TeslaQuickControl(
                            icon = Icons.Rounded.Tune,
                            label = "Studio",
                            active = false,
                            onClick = onOpenEqualizer,
                        )
                        TeslaQuickControl(
                            icon = Icons.Rounded.CreateNewFolder,
                            label = "Import",
                            active = false,
                            onClick = onImportAudio,
                            modifier = Modifier.testTag("home_import_button"),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    TeslaHairline()
                }

                if (!hasAudioPermission) {
                    item {
                        TeslaListRow(
                            title = "Device audio access",
                            subtitle = "Tap to allow local MediaStore indexing",
                            leadingIcon = Icons.Rounded.Refresh,
                            leadingTint = colors.accentBlue,
                            trailingText = "Scan",
                            showChevron = true,
                            onClick = onRequestPermissionAndScan,
                        )
                        TeslaHairline()
                    }
                }

                // Calm stacked Tesla feature modules (borderless, hairline-separated)
                item {
                    TeslaListRow(
                        title = "Library",
                        subtitle = "${tracks.size} songs · ${formatDuration(totalDurationMs)} · $topFormat",
                        leadingIcon = Icons.Rounded.LibraryMusic,
                        showChevron = true,
                        onClick = onOpenLibrary,
                    )
                    TeslaHairline(horizontalPadding = 20.dp)
                }

                item {
                    TeslaListRow(
                        title = "Sound Studio",
                        subtitle = "10-band equalizer, presets & dynamics",
                        leadingIcon = Icons.Rounded.Tune,
                        showChevron = true,
                        onClick = onOpenEqualizer,
                    )
                    TeslaHairline(horizontalPadding = 20.dp)
                }

                item {
                    TeslaListRow(
                        title = "Listening Glance",
                        subtitle = if (stats.totalPlays > 0) {
                            "${formatHoursMinutes(stats.totalListeningMs)} · ${stats.totalPlays} plays"
                        } else {
                            "Local playback telemetry"
                        },
                        leadingIcon = Icons.Rounded.BarChart,
                        trailingText = if (stats.streakDays > 0) "${stats.streakDays}d" else null,
                        showChevron = true,
                        onClick = onOpenStats,
                        modifier = Modifier.testTag("home_stats_card"),
                    )
                    TeslaHairline()
                }

                if (favoriteTracks.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(12.dp))
                        SectionHeader(title = "Favorites")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(favoriteTracks, key = { it.id }) { track ->
                                Column(
                                    modifier = Modifier
                                        .width(128.dp)
                                        .clickable { onPlayTrack(track, favoriteTracks) },
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AlbumArt(
                                        artUri = track.artUri,
                                        contentDescription = track.title,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f),
                                    )
                                    Column {
                                        TeslaText(
                                            text = track.title,
                                            style = SonataUI.type.body,
                                            color = if (track.id == currentTrackId) colors.accentGreen else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        TeslaText(
                                            text = track.artist,
                                            style = SonataUI.type.caption,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                } else {
                    item {
                        TeslaListRow(
                            title = "Favorites",
                            subtitle = "Heart any track to pin it here",
                            leadingIcon = Icons.Rounded.FavoriteBorder,
                            showChevron = false,
                        )
                        TeslaHairline()
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader(
                        title = "Tracks",
                        actionLabel = "See all",
                        onAction = onOpenLibrary,
                    )
                }

                items(tracks.take(6), key = { it.id }) { track ->
                    TrackRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying && track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        onClick = { onPlayTrack(track, tracks) },
                        onToggleFavorite = { onToggleFavorite(track.id) },
                        onMoreClick = { onTrackMore(track) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatusRing(
    positionFlow: StateFlow<PlaybackPosition>,
    hasCurrentTrack: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    val pos by positionFlow.collectAsStateWithLifecycle()
    val progress = if (hasCurrentTrack && pos.durationMs > 0L) {
        (pos.positionMs.toFloat() / pos.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    // Run infinite pulse strictly when actively playing — zero idle GPU churn when paused
    val pulse = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "hero_pulse")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = AnimRepeatMode.Restart,
            ),
            label = "pulse",
        ).value
    } else 0f

    val glowColor = if (isPlaying) colors.accentGreen else colors.textMuted

    Spacer(
        modifier = modifier.drawWithCache {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = (size.minDimension / 2f) - 4.dp.toPx()
            val glowBrush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = if (isPlaying) 0.16f else 0.06f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = outerR * 1.05f,
            )
            val baseStroke = Stroke(width = 1.2.dp.toPx())
            val arcStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val tickInner = outerR - 5.dp.toPx()
            val tickOuter = outerR + 3.dp.toPx()
            val tickWidth = 1.dp.toPx()
            val dotRadius = 3.dp.toPx()
            val haloBase = 7.dp.toPx()

            onDrawBehind {
                drawCircle(brush = glowBrush, radius = outerR * 1.05f, center = Offset(cx, cy))
                drawCircle(color = colors.divider, radius = outerR, center = Offset(cx, cy), style = baseStroke)

                if (progress > 0f) {
                    drawArc(
                        color = if (isPlaying) colors.accentGreen else colors.textSecondary,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(cx - outerR, cy - outerR),
                        size = Size(outerR * 2f, outerR * 2f),
                        style = arcStroke,
                    )
                }

                for (i in 0 until 4) {
                    val angle = (i * 90.0 - 90.0) * PI / 180.0
                    drawLine(
                        color = colors.textMuted.copy(alpha = 0.5f),
                        start = Offset(cx + (tickInner * cos(angle)).toFloat(), cy + (tickInner * sin(angle)).toFloat()),
                        end = Offset(cx + (tickOuter * cos(angle)).toFloat(), cy + (tickOuter * sin(angle)).toFloat()),
                        strokeWidth = tickWidth,
                    )
                }

                if (isPlaying) {
                    val orbitAngle = ((progress * 360f) - 90f) * PI / 180.0
                    val dotPos = Offset(
                        cx + (outerR * cos(orbitAngle)).toFloat(),
                        cy + (outerR * sin(orbitAngle)).toFloat(),
                    )
                    drawCircle(
                        color = colors.accentGreen.copy(alpha = 0.25f + 0.15f * sin(pulse * 2f * PI.toFloat())),
                        radius = haloBase,
                        center = dotPos,
                    )
                    drawCircle(color = colors.accentGreen, radius = dotRadius, center = dotPos)
                }
            }
        },
    )
}

@Composable
private fun AcousticEngineGraphic(
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    // Animate only while scanning; static architectural wireframe when idle
    val sweep = if (isActive) {
        val infinite = rememberInfiniteTransition(label = "engine_scan")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = AnimRepeatMode.Restart,
            ),
            label = "sweep",
        ).value
    } else -45f

    Spacer(
        modifier = modifier.drawWithCache {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension / 2f - 8.dp.toPx()
            val glowBrush = Brush.radialGradient(
                colors = listOf(
                    (if (isActive) colors.accentBlue else colors.textMuted).copy(alpha = 0.12f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = maxR,
            )
            val outerStroke = Stroke(width = 1.2.dp.toPx())
            val innerStroke = Stroke(width = 0.9.dp.toPx())
            val arcStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val hairWidth = 0.7.dp.toPx()
            val hubRadius = 3.5.dp.toPx()
            val ringRatios = floatArrayOf(1f, 0.78f, 0.56f, 0.34f, 0.12f)

            onDrawBehind {
                drawCircle(brush = glowBrush, radius = maxR, center = Offset(cx, cy))
                ringRatios.forEachIndexed { idx, ratio ->
                    drawCircle(
                        color = if (idx == 0) colors.textMuted.copy(alpha = 0.55f) else colors.divider,
                        radius = maxR * ratio,
                        center = Offset(cx, cy),
                        style = if (idx == 0) outerStroke else innerStroke,
                    )
                }
                drawLine(colors.divider, Offset(cx - maxR, cy), Offset(cx + maxR, cy), hairWidth)
                drawLine(colors.divider, Offset(cx, cy - maxR), Offset(cx, cy + maxR), hairWidth)
                drawArc(
                    color = if (isActive) colors.accentBlue else colors.textPrimary.copy(alpha = 0.75f),
                    startAngle = sweep,
                    sweepAngle = if (isActive) 84f else 48f,
                    useCenter = false,
                    topLeft = Offset(cx - maxR, cy - maxR),
                    size = Size(maxR * 2f, maxR * 2f),
                    style = arcStroke,
                )
                drawCircle(
                    color = if (isActive) colors.accentBlue else colors.textPrimary,
                    radius = hubRadius,
                    center = Offset(cx, cy),
                )
            }
        },
    )
}
