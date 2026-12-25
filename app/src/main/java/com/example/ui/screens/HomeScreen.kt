package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ListeningStats
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.data.model.formatHoursMinutes
import com.example.ui.components.AlbumArt
import com.example.ui.components.Lucide
import com.example.ui.components.PrecisionPrimaryButton
import com.example.ui.components.PrecisionTextLink
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRow
import com.example.ui.components.TricolorStripeDivider
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnDarkSoft
import com.example.ui.theme.SonataMotion
import com.example.ui.theme.SurfaceDark

@Composable
fun HomeScreen(
    tracks: List<Track>,
    favoriteIds: Set<String>,
    stats: ListeningStats,
    currentTrackId: String?,
    isPlaying: Boolean,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onImportAudio: () -> Unit,
    onRequestPermissionAndScan: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLibrary: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTrackMore: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val favoriteTracks = remember(tracks, favoriteIds) { tracks.filter { it.id in favoriteIds } }
    val topFormat = remember(tracks) {
        tracks.groupingBy { it.format }.eachCount().maxByOrNull { it.value }?.key ?: "PCM"
    }

    val heroPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_architecture_1798169512017)
    } else null
    val emptyPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_library_1798161500787)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        // Minimal 60.dp top bar: v0-style brand mark + wordmark + clean Settings icon
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(start = 24.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_sonata_v0_mark_1798165506859),
                        contentDescription = stringResource(R.string.cd_app_icon),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Sonata",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenEqualizer,
                        modifier = Modifier.testTag("home_eq_button"),
                    ) {
                        Icon(
                            painter = painterResource(Lucide.SlidersVertical),
                            contentDescription = "Equalizer",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button"),
                    ) {
                        Icon(
                            painter = painterResource(Lucide.Settings),
                            contentDescription = "Settings and credits",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
        }

        // Single calm dark navy hero band (#1A2129) — 1 primary button + 1 quiet link
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark),
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_architecture_1798169512017,
                    contentDescription = "Sonata acoustic banner",
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    alpha = 0.85f,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    SurfaceDark.copy(alpha = 0.90f),
                                    SurfaceDark.copy(alpha = 0.55f),
                                    SurfaceDark.copy(alpha = 0.25f),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 34.dp),
                ) {
                    Text(
                        text = if (tracks.isEmpty()) "Your music, local." else "${tracks.size} tracks ready",
                        style = MaterialTheme.typography.displayMedium,
                        color = OnDark,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (stats.totalPlays > 0) {
                            "${formatHoursMinutes(stats.totalListeningMs)} listened · ${stats.totalPlays} plays"
                        } else {
                            "Offline playback, 10-band EQ, and synced lyrics."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = OnDarkSoft,
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        PrecisionPrimaryButton(
                            label = if (tracks.isNotEmpty()) "Play All" else "Import Audio",
                            onClick = { if (tracks.isNotEmpty()) onPlayAll() else onImportAudio() },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(if (tracks.isNotEmpty()) Lucide.Play else Lucide.FolderPlus),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("hero_play_button"),
                        )
                        if (tracks.isNotEmpty()) {
                            PrecisionTextLink(
                                label = "Shuffle",
                                onClick = onShuffleAll,
                                color = OnDark,
                                modifier = Modifier.testTag("hero_shuffle_button"),
                            )
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                ) {
                    AsyncImage(
                        model = R.drawable.img_empty_library_1798161500787,
                        contentDescription = "Studio headphones",
                        placeholder = emptyPreview,
                        error = emptyPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "No music yet",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Scan your device storage or import audio files directly from a folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(20.dp))
                    PrecisionPrimaryButton(
                        label = if (isScanning) "Scanning" else "Scan Device Storage",
                        onClick = onRequestPermissionAndScan,
                        leadingIcon = {
                            Icon(painter = painterResource(Lucide.RefreshCw), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("quick_scan_button"),
                    )
                    Spacer(Modifier.height(10.dp))
                    PrecisionTextLink(
                        label = "Import Audio Files",
                        onClick = onImportAudio,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("empty_import_button"),
                    )
                }
            }
        } else {
            // Subtle permission strip only when needed
            if (!hasAudioPermission) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable(onClick = onRequestPermissionAndScan)
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Add music from this device",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        PrecisionTextLink(label = "Scan", onClick = onRequestPermissionAndScan, color = MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            if (favoriteTracks.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(32.dp))
                    SectionHeader(title = "FAVORITES")
                    Spacer(Modifier.height(14.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(favoriteTracks, key = { it.id }) { track ->
                            MinimalFavoriteCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, favoriteTracks) },
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(32.dp))
                SectionHeader(
                    title = "TRACKS",
                    actionLabel = "See All",
                    onAction = onOpenLibrary,
                )
                Spacer(Modifier.height(8.dp))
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

            // Quiet soft-grey summary footer with razor tricolor top line
            item {
                Spacer(Modifier.height(32.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    TricolorStripeDivider(height = 2.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        QuietStat("${tracks.size}", "TRACKS")
                        QuietStat(formatDuration(tracks.sumOf { it.durationMs }), "RUNTIME")
                        QuietStat(topFormat, "FORMAT")
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalFavoriteCard(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(148.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .clickable(onClick = onClick),
    ) {
        AlbumArt(
            artUri = track.artUri,
            contentDescription = track.title,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        )
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun QuietStat(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
