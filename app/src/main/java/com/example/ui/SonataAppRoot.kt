package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Track
import com.example.ui.components.AlbumArt
import com.example.ui.components.BatchPlaylistPickerDialog
import com.example.ui.components.DeleteTracksDialog
import com.example.ui.components.EditTrackMetadataDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SelectionActionBar
import com.example.ui.components.TeslaHairline
import com.example.ui.components.TeslaIcon
import com.example.ui.components.TeslaListRow
import com.example.ui.components.TeslaSheetOverlay
import com.example.ui.components.TeslaText
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.PlaylistEditorDialog
import com.example.ui.screens.SettingsCreditsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.StudioSubTab
import com.example.ui.theme.SonataUI
import com.example.ui.theme.TeslaMotion
import kotlinx.coroutines.delay

private data class NavDestination(
    val tab: SonataTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val PrimaryDestinations = listOf(
    NavDestination(SonataTab.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(SonataTab.LIBRARY, "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
)

@Composable
fun SonataAppRoot(
    viewModel: SonataViewModel,
    onRequestPermissionAndScan: () -> Unit,
    onImportAudio: () -> Unit,
    onDeleteDeviceTracks: (List<Track>) -> Unit,
) {
    val colors = SonataUI.colors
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

    var toastText by remember { mutableStateOf<String?>(null) }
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
        viewModel.toastMessage.collect { msg ->
            toastText = msg
        }
    }

    LaunchedEffect(toastText) {
        if (toastText != null) {
            delay(2600L)
            toastText = null
        }
    }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedTrackIds = emptySet()
    }

    BackHandler(enabled = !isSelectionMode && !isNowPlayingExpanded && selectedTab != SonataTab.HOME) {
        viewModel.selectTab(SonataTab.HOME)
    }

    val isSecondaryOpen = selectedTab == SonataTab.SETTINGS || selectedTab == SonataTab.EQUALIZER || selectedTab == SonataTab.STATS
    var lastPrimaryTab by remember { mutableStateOf(SonataTab.HOME) }
    LaunchedEffect(selectedTab) {
        if (selectedTab == SonataTab.HOME || selectedTab == SonataTab.LIBRARY) {
            lastPrimaryTab = selectedTab
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        val useRail = maxWidth >= 600.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            if (useRail && !isSecondaryOpen) {
                TeslaNavRail(
                    selectedTab = selectedTab,
                    onSelect = viewModel::selectTab,
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "primary_screen_transition",
                    ) { screen ->
                        when (screen) {
                            SonataTab.HOME -> HomeScreen(
                                tracks = allTracks,
                                favoriteIds = favoriteIds,
                                stats = stats,
                                currentTrack = playback.currentTrack,
                                currentTrackId = playback.currentTrack?.id,
                                isPlaying = playback.isPlaying,
                                shuffleEnabled = playback.shuffleEnabled,
                                positionFlow = viewModel.playbackPosition,
                                hasAudioPermission = hasAudioPermission,
                                isScanning = isScanning,
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                onPlayPauseCurrent = { viewModel.playback.togglePlayPause() },
                                onOpenNowPlaying = { viewModel.setNowPlayingExpanded(true) },
                                onPlayAll = { allTracks.firstOrNull()?.let { viewModel.playTrack(it, allTracks) } },
                                onShuffleAll = { viewModel.playAllShuffled(allTracks) },
                                onImportAudio = onImportAudio,
                                onRequestPermissionAndScan = onRequestPermissionAndScan,
                                onOpenEqualizer = { viewModel.selectTab(SonataTab.EQUALIZER) },
                                onOpenStats = { viewModel.selectTab(SonataTab.STATS) },
                                onOpenSettings = { viewModel.selectTab(SonataTab.SETTINGS) },
                                onOpenLibrary = { viewModel.selectTab(SonataTab.LIBRARY) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onTrackMore = { optionsTrack = it },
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
                                initialSubTab = if (screen == SonataTab.STATS) StudioSubTab.STATS else StudioSubTab.EQUALIZER,
                                onToggleEqEnabled = viewModel::setEqEnabled,
                                onSelectPreset = viewModel::selectEqPreset,
                                onSelectHeadphoneProfile = viewModel::selectHeadphoneProfile,
                                onBandChange = { idx, db -> viewModel.setEqBand(idx, db) },
                                onBassBoostChange = { viewModel.setBassBoost(it) },
                                onVirtualizerChange = { viewModel.setVirtualizer(it) },
                                onCommitEq = viewModel::commitEqSettings,
                                onPlaybackSpeedChange = { viewModel.setPlaybackSpeed(it) },
                                onCommitPlaybackSpeed = viewModel::commitPlaybackSpeed,
                                onCrossfadeChange = { viewModel.setCrossfadeSeconds(it) },
                                onCommitCrossfade = viewModel::commitCrossfadeSeconds,
                                onClearStats = viewModel::clearStats,
                                onBack = { viewModel.selectTab(lastPrimaryTab) },
                            )

                            SonataTab.SETTINGS -> SettingsCreditsScreen(
                                settings = settings,
                                sleepTimerRemainingSec = playback.sleepTimerRemainingSec,
                                onBack = { viewModel.selectTab(lastPrimaryTab) },
                                onThemeModeChange = viewModel::setThemeMode,
                                onDynamicColorChange = viewModel::setDynamicColor,
                                onGaplessChange = viewModel::setGaplessPlayback,
                                onOpenStudio = { viewModel.selectTab(SonataTab.EQUALIZER) },
                                onSleepTimerSelect = viewModel::setSleepTimer,
                                onRescanLibrary = onRequestPermissionAndScan,
                                onImportAudio = onImportAudio,
                            )
                        }
                    }

                    // Tablet / expanded floating mini player or selection bar
                    if (useRail && !isSecondaryOpen) {
                        if (isSelectionMode) {
                            SelectionActionBar(
                                selectedCount = selectedTracks.size,
                                onEdit = { editMetadataTracks = selectedTracks },
                                onAddToPlaylist = { playlistPickerTracks = selectedTracks },
                                onDelete = { deleteConfirmTracks = selectedTracks },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(0.72f)
                                    .windowInsetsPadding(WindowInsets.navigationBars),
                            )
                        } else {
                            playback.currentTrack?.let { current ->
                                MiniPlayerBar(
                                    track = current,
                                    isPlaying = playback.isPlaying,
                                    isFavorite = current.id in favoriteIds,
                                    positionFlow = viewModel.playbackPosition,
                                    onOpenNowPlaying = { viewModel.setNowPlayingExpanded(true) },
                                    onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                                    onToggleFavorite = { viewModel.toggleFavorite(current.id) },
                                    onNext = { viewModel.playback.skipNext() },
                                    onPrevious = { viewModel.playback.skipPrevious() },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth(0.72f)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .border(0.8.dp, colors.divider),
                                )
                            }
                        }
                    }
                }

                // Compact phone bottom bar (flush monochrome Tesla styling + safe area insets)
                AnimatedVisibility(visible = !useRail && !isSecondaryOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.background)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        AnimatedContent(
                            targetState = isSelectionMode,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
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
                                    AnimatedVisibility(visible = playback.currentTrack != null) {
                                        playback.currentTrack?.let { current ->
                                            MiniPlayerBar(
                                                track = current,
                                                isPlaying = playback.isPlaying,
                                                isFavorite = current.id in favoriteIds,
                                                positionFlow = viewModel.playbackPosition,
                                                onOpenNowPlaying = { viewModel.setNowPlayingExpanded(true) },
                                                onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                                                onToggleFavorite = { viewModel.toggleFavorite(current.id) },
                                                onNext = { viewModel.playback.skipNext() },
                                                onPrevious = { viewModel.playback.skipPrevious() },
                                            )
                                        }
                                    }
                                    TeslaBottomNavBar(
                                        selectedTab = selectedTab,
                                        onSelect = viewModel::selectTab,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-screen Now Playing control sheet
        AnimatedVisibility(
            visible = isNowPlayingExpanded && playback.currentTrack != null,
            enter = slideInVertically(animationSpec = TeslaMotion.fastOffset) { it },
            exit = slideOutVertically(animationSpec = TeslaMotion.fastOffset) { it },
        ) {
            val currentId = playback.currentTrack?.id
            NowPlayingSheet(
                playback = playback,
                positionFlow = viewModel.playbackPosition,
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

        // Track action sheet (pure Tesla bottom sheet)
        TeslaSheetOverlay(
            visible = optionsTrack != null,
            onDismiss = { optionsTrack = null },
        ) {
            val track = optionsTrack
            if (track != null) {
                val isFav = track.id in favoriteIds
                TeslaListRow(
                    title = track.title,
                    subtitle = "${track.artist} · ${track.format}",
                    leadingContent = {
                        AlbumArt(
                            artUri = track.artUri,
                            contentDescription = null,
                            size = 44.dp,
                            shape = RoundedCornerShape(4.dp),
                        )
                    },
                )
                TeslaHairline()
                TeslaListRow(
                    title = if (isFav) "Remove from favorites" else "Add to favorites",
                    leadingIcon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    leadingTint = if (isFav) colors.accentBlue else colors.iconInactive,
                    onClick = {
                        viewModel.toggleFavorite(track.id)
                        optionsTrack = null
                    },
                )
                TeslaListRow(
                    title = "Play next",
                    leadingIcon = Icons.Rounded.PlayArrow,
                    onClick = {
                        viewModel.playNext(track)
                        optionsTrack = null
                    },
                )
                TeslaListRow(
                    title = "Add to queue",
                    leadingIcon = Icons.Rounded.QueueMusic,
                    onClick = {
                        viewModel.addToQueue(track)
                        optionsTrack = null
                    },
                )
                TeslaListRow(
                    title = "Add to playlist",
                    leadingIcon = Icons.Rounded.PlaylistAdd,
                    onClick = {
                        playlistPickerTracks = listOf(track)
                        optionsTrack = null
                    },
                )
                TeslaListRow(
                    title = "Edit metadata",
                    leadingIcon = Icons.Rounded.Edit,
                    onClick = {
                        editMetadataTracks = listOf(track)
                        optionsTrack = null
                    },
                )
                TeslaHairline(horizontalPadding = 20.dp)
                TeslaListRow(
                    title = if (track.id.startsWith("ms_")) "Delete or hide" else "Remove from library",
                    titleColor = colors.accentRed,
                    leadingIcon = Icons.Rounded.Delete,
                    leadingTint = colors.accentRed,
                    onClick = {
                        deleteConfirmTracks = listOf(track)
                        optionsTrack = null
                    },
                )
            }
        }

        // Sleek floating Tesla toast notification
        AnimatedVisibility(
            visible = toastText != null,
            enter = slideInVertically(animationSpec = TeslaMotion.fastOffset) { -it } + fadeIn(),
            exit = slideOutVertically(animationSpec = TeslaMotion.fastOffset) { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp, start = 20.dp, end = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surfaceElevated)
                    .border(0.8.dp, colors.divider, RoundedCornerShape(6.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                TeslaText(
                    text = toastText.orEmpty(),
                    style = SonataUI.type.body,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
            title = "New playlist",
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
private fun TeslaBottomNavBar(
    selectedTab: SonataTab,
    onSelect: (SonataTab) -> Unit,
) {
    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background),
    ) {
        TeslaHairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            PrimaryDestinations.forEach { dest ->
                val selected = selectedTab == dest.tab
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(dest.tab)
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("nav_${dest.tab.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TeslaIcon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                        tint = if (selected) colors.iconActive else colors.iconInactive,
                        modifier = Modifier.size(22.dp),
                    )
                    // Only show label for the currently active tab
                    AnimatedVisibility(visible = selected) {
                        TeslaText(
                            text = dest.label,
                            style = SonataUI.type.button,
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeslaNavRail(
    selectedTab: SonataTab,
    onSelect: (SonataTab) -> Unit,
) {
    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current

    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(76.dp)
                .fillMaxHeight()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PrimaryDestinations.forEach { dest ->
                val selected = selectedTab == dest.tab
                Column(
                    modifier = Modifier
                        .width(64.dp)
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(dest.tab)
                        }
                        .padding(vertical = 8.dp)
                        .testTag("rail_${dest.tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TeslaIcon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                        tint = if (selected) colors.iconActive else colors.iconInactive,
                        modifier = Modifier.size(22.dp),
                    )
                    if (selected) {
                        TeslaText(
                            text = dest.label,
                            style = SonataUI.type.caption,
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .width(0.8.dp)
                .fillMaxHeight()
                .background(colors.divider),
        )
    }
}
