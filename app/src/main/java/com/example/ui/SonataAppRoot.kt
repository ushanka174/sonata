package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Track
import com.example.ui.components.AlbumArt
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.PlaylistEditorDialog
import com.example.ui.screens.SettingsCreditsScreen
import com.example.ui.screens.StatsScreen

private data class NavDestination(
    val tab: SonataTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val Destinations = listOf(
    NavDestination(SonataTab.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(SonataTab.LIBRARY, "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavDestination(SonataTab.EQUALIZER, "EQ", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavDestination(SonataTab.STATS, "Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    NavDestination(SonataTab.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonataAppRoot(
    viewModel: SonataViewModel,
    onRequestPermissionAndScan: () -> Unit,
    onImportAudio: () -> Unit,
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val isNowPlayingExpanded by viewModel.isNowPlayingExpanded.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var playlistPickerTrack by remember { mutableStateOf<Track?>(null) }
    var showQuickCreatePlaylist by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back from non-Home tab returns to Home
    BackHandler(enabled = !isNowPlayingExpanded && selectedTab != SonataTab.HOME) {
        viewModel.selectTab(SonataTab.HOME)
    }

    val miniProgress = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        playback.currentTrack?.let { current ->
                            MiniPlayerBar(
                                track = current,
                                isPlaying = playback.isPlaying,
                                progress = miniProgress,
                                onOpenNowPlaying = { viewModel.setNowPlayingExpanded(true) },
                                onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                                onNext = { viewModel.playback.skipNext() },
                            )
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                        ) {
                            Destinations.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Destinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        SonataTab.HOME -> HomeScreen(
                            tracks = allTracks,
                            favoriteIds = favoriteIds,
                            stats = stats,
                            currentTrackId = playback.currentTrack?.id,
                            isPlaying = playback.isPlaying,
                            hasAudioPermission = hasAudioPermission,
                            isScanning = isScanning,
                            onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                            onPlayAll = {
                                allTracks.firstOrNull()?.let { viewModel.playTrack(it, allTracks) }
                            },
                            onShuffleAll = { viewModel.playAllShuffled(allTracks) },
                            onImportAudio = onImportAudio,
                            onRequestPermissionAndScan = onRequestPermissionAndScan,
                            onOpenEqualizer = { viewModel.selectTab(SonataTab.EQUALIZER) },
                            onOpenLibrary = { viewModel.selectTab(SonataTab.LIBRARY) },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onTrackMore = { optionsTrack = it },
                            onLoadStarterTracks = { viewModel.setStarterTracksEnabled(true) },
                        )

                        SonataTab.LIBRARY -> LibraryScreen(
                            tracks = filteredTracks,
                            allTracks = allTracks,
                            albums = albums,
                            artists = artists,
                            playlists = playlists,
                            favoriteIds = favoriteIds,
                            currentTrackId = playback.currentTrack?.id,
                            isPlaying = playback.isPlaying,
                            filter = libraryFilter,
                            searchQuery = searchQuery,
                            sortMode = sortMode,
                            onFilterChange = viewModel::selectLibraryFilter,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSortChange = viewModel::updateSortMode,
                            onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onTrackMore = { optionsTrack = it },
                            onCreatePlaylist = viewModel::createPlaylist,
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist,
                            onImportAudio = onImportAudio,
                        )

                        SonataTab.EQUALIZER -> EqualizerScreen(
                            eqState = eqState,
                            effectiveBands = viewModel.equalizer.effectiveBands(),
                            playbackSpeed = settings.playbackSpeed,
                            crossfadeSeconds = settings.crossfadeSeconds,
                            onToggleEnabled = viewModel::setEqEnabled,
                            onSelectPreset = viewModel::selectEqPreset,
                            onSelectHeadphoneProfile = viewModel::selectHeadphoneProfile,
                            onBandChange = viewModel::setEqBand,
                            onBassBoostChange = viewModel::setBassBoost,
                            onVirtualizerChange = viewModel::setVirtualizer,
                            onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
                            onCrossfadeChange = viewModel::setCrossfadeSeconds,
                        )

                        SonataTab.STATS -> StatsScreen(
                            stats = stats,
                            onClearStats = viewModel::clearStats,
                        )

                        SonataTab.SETTINGS -> SettingsCreditsScreen(
                            settings = settings,
                            sleepTimerRemainingSec = playback.sleepTimerRemainingSec,
                            onThemeModeChange = viewModel::setThemeMode,
                            onDynamicColorChange = viewModel::setDynamicColor,
                            onGaplessChange = viewModel::setGaplessPlayback,
                            onStarterTracksToggle = viewModel::setStarterTracksEnabled,
                            onSleepTimerSelect = viewModel::setSleepTimer,
                            onRescanLibrary = onRequestPermissionAndScan,
                            onImportAudio = onImportAudio,
                        )
                    }

                    if (useRail) {
                        playback.currentTrack?.let { current ->
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(0.75f)
                                    .padding(bottom = 12.dp),
                            ) {
                                MiniPlayerBar(
                                    track = current,
                                    isPlaying = playback.isPlaying,
                                    progress = miniProgress,
                                    onOpenNowPlaying = { viewModel.setNowPlayingExpanded(true) },
                                    onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                                    onNext = { viewModel.playback.skipNext() },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-screen animated Now Playing sheet
        AnimatedVisibility(
            visible = isNowPlayingExpanded && playback.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
        ) {
            val currentId = playback.currentTrack?.id
            NowPlayingSheet(
                playback = playback,
                lyricsState = lyricsState,
                isFavorite = currentId != null && currentId in favoriteIds,
                onClose = { viewModel.setNowPlayingExpanded(false) },
                onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                onPrevious = { viewModel.playback.skipPrevious() },
                onNext = { viewModel.playback.skipNext() },
                onSeekTo = { viewModel.playback.seekTo(it) },
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeat,
                onToggleFavorite = { currentId?.let(viewModel::toggleFavorite) },
                onJumpToQueueIndex = { viewModel.playback.jumpToQueueIndex(it) },
                onRemoveFromQueue = { viewModel.playback.removeFromQueue(it) },
                onFetchLyricsOnline = viewModel::fetchLyricsOnline,
                onOpenEqualizer = { viewModel.selectTab(SonataTab.EQUALIZER) },
                onSetSleepTimer = viewModel::setSleepTimer,
            )
        }
    }

    // Track context bottom sheet
    optionsTrack?.let { track ->
        val isFav = track.id in favoriteIds
        ModalBottomSheet(onDismissRequest = { optionsTrack = null }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArt(track.artUri, contentDescription = null, size = 48.dp, shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} • ${track.album}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                SheetActionRow(Icons.AutoMirrored.Rounded.PlaylistPlay, "Play Next") {
                    viewModel.playNext(track)
                    optionsTrack = null
                }
                SheetActionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to Queue") {
                    viewModel.addToQueue(track)
                    optionsTrack = null
                }
                SheetActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist") {
                    playlistPickerTrack = track
                    optionsTrack = null
                }
                SheetActionRow(
                    if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (isFav) "Remove from Favorites" else "Add to Favorites",
                ) {
                    viewModel.toggleFavorite(track.id)
                    optionsTrack = null
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Add-to-Playlist Picker Dialog
    playlistPickerTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { playlistPickerTrack = null },
            title = { Text("Add to Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (playlists.isEmpty()) {
                        Text(
                            "You don't have any playlists yet. Create one now?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        playlists.forEach { pl ->
                            TextButton(
                                onClick = {
                                    viewModel.addTrackToPlaylist(pl.id, track.id, pl.name)
                                    playlistPickerTrack = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("${pl.name} (${pl.trackIds.size})", modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickCreatePlaylist = true }) {
                    Text("+ New Playlist")
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistPickerTrack = null }) { Text("Close") }
            },
        )
    }

    if (showQuickCreatePlaylist) {
        PlaylistEditorDialog(
            title = "New Playlist",
            initialName = "",
            initialDescription = "",
            confirmLabel = "Create",
            onDismiss = { showQuickCreatePlaylist = false },
            onConfirm = { name, desc ->
                viewModel.createPlaylist(name, desc)
                showQuickCreatePlaylist = false
            },
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
