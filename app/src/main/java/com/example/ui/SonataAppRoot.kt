package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Track
import androidx.compose.ui.graphics.Color
import com.example.ui.components.AlbumArt
import com.example.ui.components.BatchPlaylistPickerDialog
import com.example.ui.components.DeleteTracksDialog
import com.example.ui.components.EditTrackMetadataDialog
import com.example.ui.components.Lucide
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SelectionActionBar
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.PlaylistEditorDialog
import com.example.ui.screens.SettingsCreditsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.SonataMotion
import com.example.ui.theme.pressScale
import androidx.compose.ui.graphics.graphicsLayer

private data class NavDestination(
    val tab: SonataTab,
    val label: String,
    @DrawableRes val iconRes: Int,
)

// Calm, spacious 3-destination navigation powered by Lucide (lucide.dev)
private val PrimaryDestinations = listOf(
    NavDestination(SonataTab.HOME, "Home", Lucide.House),
    NavDestination(SonataTab.LIBRARY, "Library", Lucide.Music),
    NavDestination(SonataTab.EQUALIZER, "Studio", Lucide.SlidersVertical),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonataAppRoot(
    viewModel: SonataViewModel,
    onRequestPermissionAndScan: () -> Unit,
    onImportAudio: () -> Unit,
    onDeleteDeviceTracks: (List<Track>) -> Unit,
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
    val editedTrackIds by viewModel.editedTrackIds.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val isNowPlayingExpanded by viewModel.isNowPlayingExpanded.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var playlistPickerTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var editMetadataTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var deleteConfirmTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var showQuickCreatePlaylist by remember { mutableStateOf(false) }

    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedTrackIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val selectedTracks = remember(allTracks, selectedTrackIds) {
        allTracks.filter { it.id in selectedTrackIds }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab != SonataTab.LIBRARY && isSelectionMode) {
            isSelectionMode = false
            selectedTrackIds = emptySet()
        }
    }

    LaunchedEffect(allTracks) {
        if (selectedTrackIds.isNotEmpty()) {
            val validIds = allTracks.map { it.id }.toSet()
            val pruned = selectedTrackIds.intersect(validIds)
            if (pruned.size != selectedTrackIds.size) {
                selectedTrackIds = pruned
                if (pruned.isEmpty()) isSelectionMode = false
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedTrackIds = emptySet()
    }

    BackHandler(enabled = !isSelectionMode && !isNowPlayingExpanded && selectedTab != SonataTab.HOME) {
        viewModel.selectTab(SonataTab.HOME)
    }

    val miniProgress = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val isSettingsOpen = selectedTab == SonataTab.SETTINGS

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                AnimatedVisibility(
                    visible = !useRail && !isSettingsOpen,
                    enter = slideInVertically(tween(240, easing = SonataMotion.EaseOut)) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(180, easing = SonataMotion.EaseInOut)) { it } + fadeOut(tween(140)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        AnimatedContent(
                            targetState = isSelectionMode,
                            transitionSpec = {
                                (fadeIn(tween(200, easing = SonataMotion.EaseOut)) +
                                    slideInVertically(tween(220, easing = SonataMotion.EaseOut)) { it / 2 }) togetherWith
                                    (fadeOut(tween(140)) +
                                        slideOutVertically(tween(140)) { it / 2 })
                            },
                            label = "bottom_bar_mode",
                        ) { selecting ->
                            if (selecting) {
                                SelectionActionBar(
                                    selectedCount = selectedTracks.size,
                                    onEdit = { editMetadataTracks = selectedTracks },
                                    onAddToPlaylist = { playlistPickerTracks = selectedTracks },
                                    onDelete = { deleteConfirmTracks = selectedTracks },
                                )
                            } else {
                                Column {
                                    AnimatedVisibility(
                                        visible = playback.currentTrack != null,
                                        enter = slideInVertically(SonataMotion.smoothSpring()) { it } + fadeIn(tween(200)),
                                        exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
                                    ) {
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
                                    }
                                    CleanBottomNavBar(
                                        selectedTab = selectedTab,
                                        onSelect = viewModel::selectTab,
                                    )
                                }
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
                if (useRail && !isSettingsOpen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.height(16.dp))
                        PrimaryDestinations.forEach { dest ->
                            val selected = selectedTab == dest.tab || (dest.tab == SonataTab.EQUALIZER && selectedTab == SonataTab.STATS)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        painter = painterResource(dest.iconRes),
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp),
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = if (selectedTab == SonataTab.STATS) SonataTab.EQUALIZER else selectedTab,
                        transitionSpec = { SonataMotion.screenTransition() },
                        label = "primary_screen_transition",
                    ) { screen ->
                        when (screen) {
                            SonataTab.HOME -> HomeScreen(
                                tracks = allTracks,
                                favoriteIds = favoriteIds,
                                stats = stats,
                                currentTrackId = playback.currentTrack?.id,
                                isPlaying = playback.isPlaying,
                                hasAudioPermission = hasAudioPermission,
                                isScanning = isScanning,
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                onPlayAll = { allTracks.firstOrNull()?.let { viewModel.playTrack(it, allTracks) } },
                                onShuffleAll = { viewModel.playAllShuffled(allTracks) },
                                onImportAudio = onImportAudio,
                                onRequestPermissionAndScan = onRequestPermissionAndScan,
                                onOpenSettings = { viewModel.selectTab(SonataTab.SETTINGS) },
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
                                selectionMode = isSelectionMode,
                                selectedIds = selectedTrackIds,
                                onEnterSelection = { initialId ->
                                    isSelectionMode = true
                                    selectedTrackIds = if (initialId != null) setOf(initialId) else emptySet()
                                },
                                onToggleSelect = { id ->
                                    selectedTrackIds = if (id in selectedTrackIds) {
                                        selectedTrackIds - id
                                    } else {
                                        selectedTrackIds + id
                                    }
                                },
                                onSelectAll = { visible ->
                                    selectedTrackIds = visible.map { it.id }.toSet()
                                },
                                onClearSelection = {
                                    isSelectionMode = false
                                    selectedTrackIds = emptySet()
                                },
                            )

                            SonataTab.EQUALIZER, SonataTab.STATS -> StudioScreen(
                                eqState = eqState,
                                effectiveBands = viewModel.equalizer.effectiveBands(),
                                playbackSpeed = settings.playbackSpeed,
                                crossfadeSeconds = settings.crossfadeSeconds,
                                stats = stats,
                                onToggleEqEnabled = viewModel::setEqEnabled,
                                onSelectPreset = viewModel::selectEqPreset,
                                onSelectHeadphoneProfile = viewModel::selectHeadphoneProfile,
                                onBandChange = viewModel::setEqBand,
                                onBassBoostChange = viewModel::setBassBoost,
                                onVirtualizerChange = viewModel::setVirtualizer,
                                onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
                                onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                onClearStats = viewModel::clearStats,
                            )

                            SonataTab.SETTINGS -> SettingsCreditsScreen(
                                settings = settings,
                                sleepTimerRemainingSec = playback.sleepTimerRemainingSec,
                                onBack = { viewModel.selectTab(SonataTab.HOME) },
                                onThemeModeChange = viewModel::setThemeMode,
                                onDynamicColorChange = viewModel::setDynamicColor,
                                onGaplessChange = viewModel::setGaplessPlayback,
                                onStarterTracksToggle = viewModel::setStarterTracksEnabled,
                                onSleepTimerSelect = viewModel::setSleepTimer,
                                onRescanLibrary = onRequestPermissionAndScan,
                                onImportAudio = onImportAudio,
                            )
                        }
                    }

                    if (useRail && !isSettingsOpen) {
                        if (isSelectionMode) {
                            SelectionActionBar(
                                selectedCount = selectedTracks.size,
                                onEdit = { editMetadataTracks = selectedTracks },
                                onAddToPlaylist = { playlistPickerTracks = selectedTracks },
                                onDelete = { deleteConfirmTracks = selectedTracks },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(0.75f),
                            )
                        } else {
                            playback.currentTrack?.let { current ->
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth(0.75f),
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
        }

        AnimatedVisibility(
            visible = isNowPlayingExpanded && playback.currentTrack != null,
            enter = slideInVertically(tween(340, easing = SonataMotion.EaseOut)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(260, easing = SonataMotion.EaseInOut)) { it } + fadeOut(tween(180)),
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

    optionsTrack?.let { track ->
        val isFav = track.id in favoriteIds
        ModalBottomSheet(
            onDismissRequest = { optionsTrack = null },
            shape = RectangleShape,
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArt(track.artUri, contentDescription = null, size = 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} · ${track.format}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(4.dp))
                SheetActionRow(
                    Lucide.Heart,
                    if (isFav) "Remove from Favorites" else "Add to Favorites",
                    tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                ) {
                    viewModel.toggleFavorite(track.id)
                    optionsTrack = null
                }
                SheetActionRow(Lucide.Play, "Play Next") {
                    viewModel.playNext(track)
                    optionsTrack = null
                }
                SheetActionRow(Lucide.ListMusic, "Add to Queue") {
                    viewModel.addToQueue(track)
                    optionsTrack = null
                }
                SheetActionRow(Lucide.FolderPlus, "Add to Playlist") {
                    playlistPickerTracks = listOf(track)
                    optionsTrack = null
                }
                SheetActionRow(Lucide.SquarePen, "Edit Metadata") {
                    editMetadataTracks = listOf(track)
                    optionsTrack = null
                }
                SheetActionRow(
                    Lucide.Trash2,
                    if (track.id.startsWith("ms_")) "Delete or Hide" else "Remove from Library",
                    tint = MaterialTheme.colorScheme.error,
                ) {
                    deleteConfirmTracks = listOf(track)
                    optionsTrack = null
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (playlistPickerTracks.isNotEmpty()) {
        BatchPlaylistPickerDialog(
            songCount = playlistPickerTracks.size,
            playlists = playlists,
            onPickPlaylist = { pl ->
                viewModel.addTracksToPlaylist(pl.id, playlistPickerTracks, pl.name)
                playlistPickerTracks = emptyList()
                isSelectionMode = false
                selectedTrackIds = emptySet()
            },
            onCreateNew = { showQuickCreatePlaylist = true },
            onDismiss = { playlistPickerTracks = emptyList() },
        )
    }

    if (editMetadataTracks.isNotEmpty()) {
        val singleId = editMetadataTracks.singleOrNull()?.id
        EditTrackMetadataDialog(
            tracks = editMetadataTracks,
            hasOverrideForSingle = singleId != null && singleId in editedTrackIds,
            onDismiss = { editMetadataTracks = emptyList() },
            onSaveSingle = { track, title, artist, album ->
                viewModel.saveTrackMetadata(track, title, artist, album)
                isSelectionMode = false
                selectedTrackIds = emptySet()
            },
            onSaveBatch = { tracks, artist, album ->
                viewModel.saveBatchTrackMetadata(tracks, artist, album)
                isSelectionMode = false
                selectedTrackIds = emptySet()
            },
            onResetSingle = { track ->
                viewModel.resetTrackMetadata(track)
            },
        )
    }

    if (deleteConfirmTracks.isNotEmpty()) {
        DeleteTracksDialog(
            tracks = deleteConfirmTracks,
            onDismiss = { deleteConfirmTracks = emptyList() },
            onDeleteFromDevice = { tracks ->
                onDeleteDeviceTracks(tracks)
                isSelectionMode = false
                selectedTrackIds = emptySet()
            },
            onRemoveFromLibraryOnly = { tracks ->
                val hasDevice = tracks.any { it.id.startsWith("ms_") }
                if (hasDevice) viewModel.hideTracksFromLibrary(tracks)
                else viewModel.finalizeTracksRemoved(tracks)
                isSelectionMode = false
                selectedTrackIds = emptySet()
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

/**
 * Calm, spacious 3-tab bottom navigation bar following M3 and modern music player best practices:
 * clean sentence-case labels, generous horizontal breathing room, zero heavy indicator boxes.
 */
@Composable
private fun CleanBottomNavBar(
    selectedTab: SonataTab,
    onSelect: (SonataTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(MaterialTheme.colorScheme.background),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrimaryDestinations.forEach { dest ->
            val selected = selectedTab == dest.tab || (dest.tab == SonataTab.EQUALIZER && selectedTab == SonataTab.STATS)
            val primaryColor = MaterialTheme.colorScheme.primary
            val tint by animateColorAsState(
                targetValue = if (selected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(180, easing = SonataMotion.EaseOut),
                label = "nav_tint_${dest.label}",
            )
            val indicatorFraction by animateFloatAsState(
                targetValue = if (selected) 0.42f else 0f,
                animationSpec = SonataMotion.snappySpring(),
                label = "nav_indicator_${dest.label}",
            )
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.08f else 1f,
                animationSpec = SonataMotion.snappySpring(),
                label = "nav_scale_${dest.label}",
            )
            val interactionSource = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pressScale(interactionSource, pressedScale = 0.93f)
                    .clickable(interactionSource = interactionSource, indication = null) { onSelect(dest.tab) }
                    .testTag("nav_${dest.tab.name.lowercase()}"),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(indicatorFraction)
                        .height(2.dp)
                        .background(primaryColor),
                )
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painter = painterResource(dest.iconRes),
                        contentDescription = dest.label,
                        tint = tint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.2.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    @DrawableRes iconRes: Int,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp), tint = tint)
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
