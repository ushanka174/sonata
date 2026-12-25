package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistSummary
import com.example.data.model.LibrarySort
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.data.model.formatDuration
import androidx.compose.ui.res.painterResource
import com.example.ui.LibraryFilter
import com.example.ui.components.AlbumArt
import com.example.ui.components.Lucide
import com.example.ui.components.PrecisionPrimaryButton
import com.example.ui.components.PrecisionTextLink
import com.example.ui.components.TrackRow
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.SonataMotion
import com.example.ui.theme.SonataMotion.subTabTransition

@Composable
fun LibraryScreen(
    tracks: List<Track>,
    allTracks: List<Track>,
    albums: List<AlbumSummary>,
    artists: List<ArtistSummary>,
    playlists: List<PlaylistSummary>,
    favoriteIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    filter: LibraryFilter,
    searchQuery: String,
    sortMode: LibrarySort,
    onFilterChange: (LibraryFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (LibrarySort) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTrackMore: (Track) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onRenamePlaylist: (Long, String, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onImportAudio: () -> Unit,
    selectionMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onEnterSelection: (String?) -> Unit = {},
    onToggleSelect: (String) -> Unit = {},
    onSelectAll: (List<Track>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedAlbumName by remember { mutableStateOf<String?>(null) }
    var selectedArtistName by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }

    val activeAlbum = albums.firstOrNull { it.name == selectedAlbumName }
    val activeArtist = artists.firstOrNull { it.name == selectedArtistName }
    val activePlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }

    val inDetail = activeAlbum != null || activeArtist != null || activePlaylist != null
    BackHandler(enabled = inDetail && !selectionMode) {
        selectedAlbumName = null
        selectedArtistName = null
        selectedPlaylistId = null
    }

    val visibleSelectableTracks: List<Track> = when {
        activeAlbum != null -> activeAlbum.tracks
        activeArtist != null -> activeArtist.tracks
        activePlaylist != null -> {
            val map = allTracks.associateBy { it.id }
            activePlaylist.trackIds.mapNotNull { map[it] }
        }
        filter == LibraryFilter.SONGS -> tracks
        else -> emptyList()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("library_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar smoothly morphs between Library Header and Selection Header
            AnimatedContent(
                targetState = selectionMode,
                transitionSpec = {
                    fadeIn(tween(180, easing = SonataMotion.EaseOut)) togetherWith fadeOut(tween(120))
                },
                label = "library_topbar",
            ) { selecting ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = if (selecting) 12.dp else 24.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (selecting) {
                        val allVisibleSelected = visibleSelectableTracks.isNotEmpty() &&
                            visibleSelectableTracks.all { it.id in selectedIds }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = onClearSelection,
                                modifier = Modifier.testTag("selection_close_button"),
                            ) {
                                Icon(painterResource(Lucide.X), contentDescription = "Exit selection", modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (selectedIds.isEmpty()) "Select songs" else "${selectedIds.size} selected",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        if (visibleSelectableTracks.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    if (allVisibleSelected) onSelectAll(emptyList())
                                    else onSelectAll(visibleSelectableTracks)
                                },
                                modifier = Modifier.testTag("selection_select_all_button"),
                            ) {
                                Icon(
                                    painter = painterResource(Lucide.CheckCheck),
                                    contentDescription = if (allVisibleSelected) "Deselect all" else "Select all",
                                    tint = if (allVisibleSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    } else {
                        if (inDetail) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                IconButton(onClick = {
                                    selectedAlbumName = null
                                    selectedArtistName = null
                                    selectedPlaylistId = null
                                }) {
                                    Icon(painterResource(Lucide.ArrowLeft), contentDescription = "Back", modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = activeAlbum?.name ?: activeArtist?.name ?: activePlaylist?.name.orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Column {
                                Text(
                                    text = "Library",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = "${allTracks.size} SONGS  ·  ${albums.size} ALBUMS  ·  ${playlists.size} PLAYLISTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row {
                            if (visibleSelectableTracks.isNotEmpty()) {
                                IconButton(
                                    onClick = { onEnterSelection(null) },
                                    modifier = Modifier.testTag("library_select_button"),
                                ) {
                                    Icon(painterResource(Lucide.ListChecks), contentDescription = "Select songs", modifier = Modifier.size(22.dp))
                                }
                            }
                            if (!inDetail) {
                                IconButton(onClick = onImportAudio, modifier = Modifier.testTag("library_import_button")) {
                                    Icon(painterResource(Lucide.FolderPlus), contentDescription = "Import audio", modifier = Modifier.size(22.dp))
                                }
                                Box {
                                    IconButton(onClick = { showSortMenu = true }, modifier = Modifier.testTag("library_sort_button")) {
                                        Icon(painterResource(Lucide.ArrowUpDown), contentDescription = "Sort tracks", modifier = Modifier.size(20.dp))
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        shape = RectangleShape,
                                        containerColor = MaterialTheme.colorScheme.background,
                                        tonalElevation = 0.dp,
                                        shadowElevation = 0.dp,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        LibrarySort.entries.forEach { mode ->
                                            val isSelected = mode == sortMode
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = mode.name,
                                                            style = MaterialTheme.typography.labelLarge.copy(
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            ),
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        )
                                                        if (isSelected) {
                                                            Spacer(Modifier.width(12.dp))
                                                            Icon(
                                                                painter = painterResource(Lucide.Check),
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(15.dp),
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    onSortChange(mode)
                                                    showSortMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (activeAlbum != null) {
                DetailHeaderBand(
                    title = activeAlbum.name,
                    subtitle = "${activeAlbum.artist}  ·  ${activeAlbum.trackCount} songs  ·  ${formatDuration(activeAlbum.totalDurationMs)}",
                    artUri = activeAlbum.artUri,
                    onPlayAll = { activeAlbum.tracks.firstOrNull()?.let { onPlayTrack(it, activeAlbum.tracks) } },
                )
                LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                    items(activeAlbum.tracks, key = { it.id }) { track ->
                        TrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onClick = {
                                if (selectionMode) onToggleSelect(track.id)
                                else onPlayTrack(track, activeAlbum.tracks)
                            },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onMoreClick = { onTrackMore(track) },
                            selectionMode = selectionMode,
                            isSelected = track.id in selectedIds,
                            onLongClick = {
                                if (selectionMode) onToggleSelect(track.id)
                                else onEnterSelection(track.id)
                            },
                        )
                    }
                }
            } else if (activeArtist != null) {
                DetailHeaderBand(
                    title = activeArtist.name,
                    subtitle = "${activeArtist.albumCount} albums  ·  ${activeArtist.trackCount} songs",
                    artUri = activeArtist.artUri,
                    onPlayAll = { activeArtist.tracks.firstOrNull()?.let { onPlayTrack(it, activeArtist.tracks) } },
                )
                LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                    items(activeArtist.tracks, key = { it.id }) { track ->
                        TrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onClick = {
                                if (selectionMode) onToggleSelect(track.id)
                                else onPlayTrack(track, activeArtist.tracks)
                            },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onMoreClick = { onTrackMore(track) },
                            selectionMode = selectionMode,
                            isSelected = track.id in selectedIds,
                            onLongClick = {
                                if (selectionMode) onToggleSelect(track.id)
                                else onEnterSelection(track.id)
                            },
                        )
                    }
                }
            } else if (activePlaylist != null) {
                val trackMap = remember(allTracks) { allTracks.associateBy { it.id } }
                val playlistTracks = remember(activePlaylist, trackMap) {
                    activePlaylist.trackIds.mapNotNull { trackMap[it] }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activePlaylist.description.ifBlank { "${playlistTracks.size} tracks" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { editingPlaylist = activePlaylist }) {
                        Icon(painterResource(Lucide.SquarePen), contentDescription = "Edit playlist", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = {
                        onDeletePlaylist(activePlaylist.id)
                        selectedPlaylistId = null
                    }) {
                        Icon(painterResource(Lucide.Trash2), contentDescription = "Delete playlist", modifier = Modifier.size(20.dp))
                    }
                }
                if (playlistTracks.isNotEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
                        PrecisionPrimaryButton(
                            label = "Play Playlist",
                            onClick = { onPlayTrack(playlistTracks.first(), playlistTracks) },
                            leadingIcon = { Icon(painterResource(Lucide.Play), contentDescription = null, modifier = Modifier.size(16.dp)) },
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (playlistTracks.isEmpty()) {
                    EmptyFilterMessage("Playlist is empty", "Tap ⋮ on any track to add it here.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                        items(playlistTracks, key = { it.id }) { track ->
                            TrackRow(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                isFavorite = track.id in favoriteIds,
                                onClick = {
                                    if (selectionMode) onToggleSelect(track.id)
                                    else onPlayTrack(track, playlistTracks)
                                },
                                onToggleFavorite = { onToggleFavorite(track.id) },
                                onMoreClick = { onRemoveFromPlaylist(activePlaylist.id, track.id) },
                                selectionMode = selectionMode,
                                isSelected = track.id in selectedIds,
                                onLongClick = {
                                    if (selectionMode) onToggleSelect(track.id)
                                    else onEnterSelection(track.id)
                                },
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search songs, artists, FLAC, WAV…", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(painterResource(Lucide.Search), contentDescription = stringResource(R.string.cd_search), modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        AnimatedVisibility(
                            visible = searchQuery.isNotEmpty(),
                            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.7f),
                            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.7f),
                        ) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(painterResource(Lucide.X), contentDescription = stringResource(R.string.cd_clear_search), modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .testTag("library_search_input"),
                )

                Spacer(Modifier.height(10.dp))

                // Uppercase Category Underline Tabs with smooth spring indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    LibraryFilter.entries.forEach { tab ->
                        val active = filter == tab
                        val textColor by animateColorAsState(
                            targetValue = if (active) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(180, easing = SonataMotion.EaseOut),
                            label = "lib_tab_color",
                        )
                        val lineFraction by animateFloatAsState(
                            targetValue = if (active) 1f else 0f,
                            animationSpec = SonataMotion.snappySpring(),
                            label = "lib_tab_line",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onFilterChange(tab) }
                                .testTag("library_tab_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = tab.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = textColor,
                                modifier = Modifier.padding(vertical = 12.dp),
                                maxLines = 1,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(lineFraction)
                                    .height(2.5.dp)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                AnimatedContent(
                    targetState = filter.ordinal,
                    transitionSpec = { subTabTransition() },
                    label = "library_filter_content",
                    modifier = Modifier.weight(1f),
                ) { ordinal ->
                when (LibraryFilter.entries[ordinal]) {
                    LibraryFilter.SONGS -> {
                        if (tracks.isEmpty()) {
                            EmptyFilterMessage("No matching tracks", "Try a different query or import audio files.")
                        } else {
                            LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                                items(tracks, key = { it.id }) { track ->
                                    TrackRow(
                                        track = track,
                                        isCurrent = track.id == currentTrackId,
                                        isPlaying = isPlaying && track.id == currentTrackId,
                                        isFavorite = track.id in favoriteIds,
                                        onClick = {
                                            if (selectionMode) onToggleSelect(track.id)
                                            else onPlayTrack(track, tracks)
                                        },
                                        onToggleFavorite = { onToggleFavorite(track.id) },
                                        onMoreClick = { onTrackMore(track) },
                                        selectionMode = selectionMode,
                                        isSelected = track.id in selectedIds,
                                        onLongClick = {
                                            if (selectionMode) onToggleSelect(track.id)
                                            else onEnterSelection(track.id)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    LibraryFilter.ALBUMS -> {
                        if (albums.isEmpty()) {
                            EmptyFilterMessage("No albums yet", "Add music to populate the album grid.")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(156.dp),
                                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp, top = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(albums, key = { it.name }) { album ->
                                    Column(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            .clickable { selectedAlbumName = album.name },
                                    ) {
                                        AlbumArt(
                                            artUri = album.artUri,
                                            contentDescription = album.name,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f),
                                        )
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = album.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = album.artist,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilter.ARTISTS -> {
                        if (artists.isEmpty()) {
                            EmptyFilterMessage("No artists yet", "Scan or import music files.")
                        } else {
                            LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                                items(artists, key = { it.name }) { artist ->
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedArtistName = artist.name }
                                                .padding(horizontal = 24.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    painter = painterResource(Lucide.User),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = artist.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${artist.albumCount} albums  ·  ${artist.trackCount} tracks",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            PrecisionTextLink(label = "VIEW", onClick = { selectedArtistName = artist.name })
                                        }
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilter.PLAYLISTS -> {
                        if (playlists.isEmpty()) {
                            EmptyFilterMessage("No playlists yet", "Tap + to create a local playlist.")
                        } else {
                            LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                                items(playlists, key = { it.id }) { pl ->
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedPlaylistId = pl.id }
                                                .padding(horizontal = 24.dp, vertical = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    painter = painterResource(Lucide.ListMusic),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "${pl.trackIds.size} tracks" +
                                                        if (pl.description.isNotBlank()) "  ·  ${pl.description}" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        AnimatedVisibility(
            visible = filter == LibraryFilter.PLAYLISTS && !inDetail && !selectionMode,
            enter = scaleIn(SonataMotion.snappySpring(), initialScale = 0.6f) + fadeIn(tween(180)),
            exit = scaleOut(tween(120), targetScale = 0.6f) + fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 24.dp),
        ) {
            FloatingActionButton(
                onClick = { showCreatePlaylistDialog = true },
                shape = RectangleShape,
                containerColor = BrandBlue,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                modifier = Modifier.testTag("create_playlist_fab"),
            ) {
                Icon(painterResource(Lucide.Plus), contentDescription = "Create playlist", modifier = Modifier.size(22.dp))
            }
        }
    }

    if (showCreatePlaylistDialog) {
        PlaylistEditorDialog(
            title = "New Playlist",
            initialName = "",
            initialDescription = "",
            confirmLabel = "CREATE",
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreatePlaylistDialog = false
            },
        )
    }

    editingPlaylist?.let { pl ->
        PlaylistEditorDialog(
            title = "Edit Playlist",
            initialName = pl.name,
            initialDescription = pl.description,
            confirmLabel = "SAVE",
            onDismiss = { editingPlaylist = null },
            onConfirm = { name, desc ->
                onRenamePlaylist(pl.id, name, desc)
                editingPlaylist = null
            },
        )
    }
}

@Composable
private fun DetailHeaderBand(
    title: String,
    subtitle: String,
    artUri: String?,
    onPlayAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(artUri = artUri, contentDescription = title, size = 80.dp)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            PrecisionPrimaryButton(
                label = "Play",
                onClick = onPlayAll,
                leadingIcon = { Icon(painterResource(Lucide.Play), contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun EmptyFilterMessage(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(Lucide.Music),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PlaylistEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDescription) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.onSurface,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant),
        icon = { Icon(painterResource(Lucide.ListPlus), contentDescription = null, modifier = Modifier.size(22.dp)) },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("playlist_name_input"),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            PrecisionPrimaryButton(
                label = confirmLabel,
                onClick = { if (name.isNotBlank()) onConfirm(name, desc) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("playlist_confirm_button"),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RectangleShape) {
                Text("CANCEL", style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}
