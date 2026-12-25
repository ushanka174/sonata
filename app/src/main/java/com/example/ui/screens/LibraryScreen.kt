package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistSummary
import com.example.data.model.LibrarySort
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.ui.LibraryFilter
import com.example.ui.components.AlbumArt
import com.example.ui.components.TrackRow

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
    BackHandler(enabled = inDetail) {
        selectedAlbumName = null
        selectedArtistName = null
        selectedPlaylistId = null
    }

    Box(modifier = modifier.fillMaxSize().testTag("library_screen")) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (inDetail) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            selectedAlbumName = null
                            selectedArtistName = null
                            selectedPlaylistId = null
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${allTracks.size} songs • ${albums.size} albums • ${playlists.size} playlists",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!inDetail) {
                    Row {
                        IconButton(onClick = onImportAudio, modifier = Modifier.testTag("library_import_button")) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = "Import audio")
                        }
                        Box {
                            IconButton(onClick = { showSortMenu = true }, modifier = Modifier.testTag("library_sort_button")) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort tracks")
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                LibrarySort.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = mode.name.lowercase().replaceFirstChar { it.uppercase() } +
                                                    if (mode == sortMode) " ✓" else "",
                                            )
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

            if (activeAlbum != null) {
                DetailHeaderCard(
                    title = activeAlbum.name,
                    subtitle = "${activeAlbum.artist} • ${activeAlbum.trackCount} songs • ${formatDuration(activeAlbum.totalDurationMs)}",
                    artUri = activeAlbum.artUri,
                    onPlayAll = { activeAlbum.tracks.firstOrNull()?.let { onPlayTrack(it, activeAlbum.tracks) } },
                )
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(activeAlbum.tracks, key = { it.id }) { track ->
                        TrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onPlayTrack(track, activeAlbum.tracks) },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onMoreClick = { onTrackMore(track) },
                        )
                    }
                }
            } else if (activeArtist != null) {
                DetailHeaderCard(
                    title = activeArtist.name,
                    subtitle = "${activeArtist.albumCount} albums • ${activeArtist.trackCount} songs",
                    artUri = activeArtist.artUri,
                    onPlayAll = { activeArtist.tracks.firstOrNull()?.let { onPlayTrack(it, activeArtist.tracks) } },
                )
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(activeArtist.tracks, key = { it.id }) { track ->
                        TrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onPlayTrack(track, activeArtist.tracks) },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onMoreClick = { onTrackMore(track) },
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
                        .padding(horizontal = 20.dp, vertical = 6.dp),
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
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit playlist")
                    }
                    IconButton(onClick = {
                        onDeletePlaylist(activePlaylist.id)
                        selectedPlaylistId = null
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist")
                    }
                }
                if (playlistTracks.isNotEmpty()) {
                    Button(
                        onClick = { onPlayTrack(playlistTracks.first(), playlistTracks) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play Playlist")
                    }
                }
                if (playlistTracks.isEmpty()) {
                    EmptyFilterMessage(
                        title = "Playlist is empty",
                        subtitle = "Tap the ⋮ button on any track to add it here.",
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                        items(playlistTracks, key = { it.id }) { track ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TrackRow(
                                    track = track,
                                    isCurrent = track.id == currentTrackId,
                                    isPlaying = isPlaying && track.id == currentTrackId,
                                    isFavorite = track.id in favoriteIds,
                                    onClick = { onPlayTrack(track, playlistTracks) },
                                    onToggleFavorite = { onToggleFavorite(track.id) },
                                    onMoreClick = { onRemoveFromPlaylist(activePlaylist.id, track.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            } else {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search songs, artists, FLAC, WAV…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("library_search_input"),
                )

                Spacer(Modifier.height(10.dp))

                // Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LibraryFilter.entries.forEach { tab ->
                        FilterChip(
                            selected = filter == tab,
                            onClick = { onFilterChange(tab) },
                            label = {
                                Text(tab.name.lowercase().replaceFirstChar { it.uppercase() }, maxLines = 1)
                            },
                            modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}"),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                when (filter) {
                    LibraryFilter.SONGS -> {
                        if (tracks.isEmpty()) {
                            EmptyFilterMessage(
                                title = "No matching tracks",
                                subtitle = "Try a different search term or import audio files.",
                            )
                        } else {
                            LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                                items(tracks, key = { it.id }) { track ->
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

                    LibraryFilter.ALBUMS -> {
                        if (albums.isEmpty()) {
                            EmptyFilterMessage("No albums yet", "Add music to see your album shelf.")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(156.dp),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp, top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(albums, key = { it.name }) { album ->
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { selectedAlbumName = album.name },
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            AlbumArt(
                                                artUri = album.artUri,
                                                contentDescription = album.name,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f),
                                                shape = RoundedCornerShape(14.dp),
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = album.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${album.artist} • ${album.trackCount}",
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
                            EmptyFilterMessage("No artists yet", "Scan or import music files to populate artists.")
                        } else {
                            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                                items(artists, key = { it.name }) { artist ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { selectedArtistName = artist.name },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                modifier = Modifier.size(48.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    )
                                                }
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
                                                    text = "${artist.albumCount} albums • ${artist.trackCount} tracks",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                                item { Spacer(Modifier.height(110.dp)) }
                            }
                        }
                    }

                    LibraryFilter.PLAYLISTS -> {
                        if (playlists.isEmpty()) {
                            EmptyFilterMessage(
                                title = "No playlists yet",
                                subtitle = "Tap + below to build your first local playlist.",
                            )
                        } else {
                            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                                items(playlists, key = { it.id }) { pl ->
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { selectedPlaylistId = pl.id },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(52.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.AutoMirrored.Rounded.QueueMusic,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pl.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                )
                                                Text(
                                                    text = "${pl.trackIds.size} tracks" +
                                                        if (pl.description.isNotBlank()) " • ${pl.description}" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                                item { Spacer(Modifier.height(110.dp)) }
                            }
                        }
                    }
                }
            }
        }

        if (filter == LibraryFilter.PLAYLISTS && !inDetail) {
            FloatingActionButton(
                onClick = { showCreatePlaylistDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 96.dp)
                    .testTag("create_playlist_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
            }
        }
    }

    if (showCreatePlaylistDialog) {
        PlaylistEditorDialog(
            title = "New Playlist",
            initialName = "",
            initialDescription = "",
            confirmLabel = "Create",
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
            confirmLabel = "Save",
            onDismiss = { editingPlaylist = null },
            onConfirm = { name, desc ->
                onRenamePlaylist(pl.id, name, desc)
                editingPlaylist = null
            },
        )
    }
}

@Composable
private fun DetailHeaderCard(
    title: String,
    subtitle: String,
    artUri: String?,
    onPlayAll: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(
                artUri = artUri,
                contentDescription = title,
                size = 76.dp,
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onPlayAll, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Play")
                }
            }
        }
    }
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
            Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(10.dp))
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

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("playlist_name_input"),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, desc) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("playlist_confirm_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
