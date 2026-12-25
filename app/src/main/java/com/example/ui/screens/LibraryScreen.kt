package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.components.TeslaActionButton
import com.example.ui.components.TeslaButtonVariant
import com.example.ui.components.TeslaDialogOverlay
import com.example.ui.components.TeslaHairline
import com.example.ui.components.TeslaIcon
import com.example.ui.components.TeslaIconButton
import com.example.ui.components.TeslaListRow
import com.example.ui.components.TeslaSheetOverlay
import com.example.ui.components.TeslaText
import com.example.ui.components.TeslaTextField
import com.example.ui.components.TeslaTopBar
import com.example.ui.components.TrackRow
import com.example.ui.theme.SonataUI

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
    val colors = SonataUI.colors
    var selectedAlbumName by remember { mutableStateOf<String?>(null) }
    var selectedArtistName by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var showSortSheet by remember { mutableStateOf(false) }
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
            .background(colors.background)
            .testTag("library_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            when {
                selectionMode -> {
                    val allSelected = visibleSelectableTracks.isNotEmpty() &&
                        visibleSelectableTracks.all { it.id in selectedIds }
                    TeslaTopBar(
                        title = if (selectedIds.isEmpty()) "Select songs" else "${selectedIds.size} selected",
                        navigationContent = {
                            TeslaIconButton(
                                onClick = onClearSelection,
                                modifier = Modifier.testTag("selection_close_button"),
                            ) {
                                TeslaIcon(Icons.Rounded.Close, contentDescription = "Exit selection", modifier = Modifier.size(22.dp))
                            }
                        },
                        actions = {
                            if (visibleSelectableTracks.isNotEmpty()) {
                                TeslaIconButton(
                                    onClick = {
                                        if (allSelected) onSelectAll(emptyList())
                                        else onSelectAll(visibleSelectableTracks)
                                    },
                                    modifier = Modifier.testTag("selection_select_all_button"),
                                ) {
                                    TeslaIcon(
                                        imageVector = Icons.Rounded.DoneAll,
                                        contentDescription = if (allSelected) "Deselect all" else "Select all",
                                        tint = if (allSelected) colors.accentBlue else colors.iconActive,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        },
                    )
                }

                inDetail -> {
                    TeslaTopBar(
                        title = activeAlbum?.name ?: activeArtist?.name ?: activePlaylist?.name.orEmpty(),
                        navigationContent = {
                            TeslaIconButton(
                                onClick = {
                                    selectedAlbumName = null
                                    selectedArtistName = null
                                    selectedPlaylistId = null
                                },
                            ) {
                                TeslaIcon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(22.dp))
                            }
                        },
                        actions = {
                            if (visibleSelectableTracks.isNotEmpty()) {
                                TeslaIconButton(
                                    onClick = { onEnterSelection(null) },
                                    modifier = Modifier.testTag("library_select_button"),
                                ) {
                                    TeslaIcon(Icons.Rounded.Checklist, contentDescription = "Select songs", tint = colors.iconInactive, modifier = Modifier.size(22.dp))
                                }
                            }
                            if (activePlaylist != null) {
                                TeslaIconButton(onClick = { editingPlaylist = activePlaylist }) {
                                    TeslaIcon(Icons.Rounded.Edit, contentDescription = "Edit playlist", tint = colors.iconInactive, modifier = Modifier.size(20.dp))
                                }
                                TeslaIconButton(
                                    onClick = {
                                        onDeletePlaylist(activePlaylist.id)
                                        selectedPlaylistId = null
                                    },
                                ) {
                                    TeslaIcon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = colors.accentRed, modifier = Modifier.size(20.dp))
                                }
                            }
                        },
                    )
                }

                else -> {
                    TeslaTopBar(
                        title = "Library",
                        subtitle = "${allTracks.size} songs · ${albums.size} albums · ${playlists.size} playlists",
                        actions = {
                            if (visibleSelectableTracks.isNotEmpty()) {
                                TeslaIconButton(
                                    onClick = { onEnterSelection(null) },
                                    modifier = Modifier.testTag("library_select_button"),
                                ) {
                                    TeslaIcon(Icons.Rounded.Checklist, contentDescription = "Select songs", tint = colors.iconInactive, modifier = Modifier.size(22.dp))
                                }
                            }
                            TeslaIconButton(
                                onClick = onImportAudio,
                                modifier = Modifier.testTag("library_import_button"),
                            ) {
                                TeslaIcon(Icons.Rounded.CreateNewFolder, contentDescription = "Import audio", tint = colors.iconInactive, modifier = Modifier.size(22.dp))
                            }
                            TeslaIconButton(
                                onClick = { showSortSheet = true },
                                modifier = Modifier.testTag("library_sort_button"),
                            ) {
                                TeslaIcon(Icons.Rounded.Sort, contentDescription = "Sort tracks", tint = colors.iconInactive, modifier = Modifier.size(22.dp))
                            }
                        },
                    )
                }
            }

            if (activeAlbum != null) {
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    item {
                        DetailHeader(
                            title = activeAlbum.name,
                            subtitle = "${activeAlbum.artist} · ${activeAlbum.trackCount} songs · ${formatDuration(activeAlbum.totalDurationMs)}",
                            artUri = activeAlbum.artUri,
                            onPlay = { activeAlbum.tracks.firstOrNull()?.let { onPlayTrack(it, activeAlbum.tracks) } },
                            onShuffle = {
                                val shuffled = activeAlbum.tracks.shuffled()
                                shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                            },
                        )
                    }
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
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    item {
                        DetailHeader(
                            title = activeArtist.name,
                            subtitle = "${activeArtist.albumCount} albums · ${activeArtist.trackCount} songs",
                            artUri = activeArtist.artUri,
                            onPlay = { activeArtist.tracks.firstOrNull()?.let { onPlayTrack(it, activeArtist.tracks) } },
                            onShuffle = {
                                val shuffled = activeArtist.tracks.shuffled()
                                shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                            },
                        )
                    }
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
                if (playlistTracks.isEmpty()) {
                    EmptyFilterMessage("Playlist is empty", "Tap ⋯ on any track to add it here.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                        item {
                            DetailHeader(
                                title = activePlaylist.name,
                                subtitle = activePlaylist.description.ifBlank { "${playlistTracks.size} tracks" },
                                artUri = playlistTracks.firstOrNull()?.artUri,
                                onPlay = { onPlayTrack(playlistTracks.first(), playlistTracks) },
                                onShuffle = {
                                    val shuffled = playlistTracks.shuffled()
                                    onPlayTrack(shuffled.first(), shuffled)
                                },
                            )
                        }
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
                // Minimal monochrome search field
                TeslaTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = "Search songs, artists, albums",
                    leadingContent = {
                        TeslaIcon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingContent = if (searchQuery.isNotEmpty()) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onSearchChange("") },
                                contentAlignment = Alignment.Center,
                            ) {
                                TeslaIcon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .testTag("library_search_input"),
                )

                Spacer(Modifier.height(10.dp))

                // Tesla minimal underline filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    LibraryFilter.entries.forEach { tab ->
                        val active = filter == tab
                        Column(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onFilterChange(tab) }
                                .testTag("library_tab_${tab.name.lowercase()}"),
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            TeslaText(
                                text = tab.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = SonataUI.type.button,
                                color = if (active) colors.textPrimary else colors.textMuted,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (active) 28.dp else 0.dp)
                                    .height(2.dp)
                                    .background(if (active) colors.textPrimary else Color.Transparent),
                            )
                        }
                    }
                }
                TeslaHairline()

                AnimatedContent(
                    targetState = filter,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "library_filter_content",
                    modifier = Modifier.weight(1f),
                ) { currentFilter ->
                    when (currentFilter) {
                        LibraryFilter.SONGS -> {
                            if (tracks.isEmpty()) {
                                EmptyFilterMessage("No matching tracks", "Try a different search or import audio files.")
                            } else {
                                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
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
                                EmptyFilterMessage("No albums yet", "Add music to populate your collection.")
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(156.dp),
                                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    items(albums, key = { it.name }) { album ->
                                        Column(
                                            modifier = Modifier.clickable { selectedAlbumName = album.name },
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            AlbumArt(
                                                artUri = album.artUri,
                                                contentDescription = album.name,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f),
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                TeslaText(
                                                    text = album.name,
                                                    style = SonataUI.type.rowTitle,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                TeslaText(
                                                    text = album.artist,
                                                    style = SonataUI.type.rowSubtitle,
                                                    color = colors.textSecondary,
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
                                EmptyFilterMessage("No artists yet", "Scan or import music files to get started.")
                            } else {
                                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                                    items(artists, key = { it.name }) { artist ->
                                        TeslaListRow(
                                            title = artist.name,
                                            subtitle = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                                            leadingContent = {
                                                if (!artist.artUri.isNullOrBlank()) {
                                                    AlbumArt(
                                                        artUri = artist.artUri,
                                                        contentDescription = artist.name,
                                                        size = 44.dp,
                                                        shape = CircleShape,
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(CircleShape)
                                                            .background(colors.surface)
                                                            .border(0.6.dp, colors.divider, CircleShape),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        TeslaIcon(Icons.Rounded.Person, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(22.dp))
                                                    }
                                                }
                                            },
                                            showChevron = true,
                                            onClick = { selectedArtistName = artist.name },
                                        )
                                        TeslaHairline(horizontalPadding = 20.dp)
                                    }
                                }
                            }
                        }

                        LibraryFilter.PLAYLISTS -> {
                            if (playlists.isEmpty()) {
                                EmptyFilterMessage("No playlists yet", "Create your first local playlist below.")
                            } else {
                                LazyColumn(contentPadding = PaddingValues(bottom = 136.dp)) {
                                    items(playlists, key = { it.id }) { pl ->
                                        TeslaListRow(
                                            title = pl.name,
                                            subtitle = "${pl.trackIds.size} tracks" +
                                                if (pl.description.isNotBlank()) " · ${pl.description}" else "",
                                            leadingIcon = Icons.Rounded.PlaylistPlay,
                                            leadingTint = colors.textPrimary,
                                            showChevron = true,
                                            onClick = { selectedPlaylistId = pl.id },
                                        )
                                        TeslaHairline(horizontalPadding = 20.dp)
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
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
        ) {
            TeslaActionButton(
                label = "New playlist",
                leadingIcon = Icons.Rounded.Add,
                variant = TeslaButtonVariant.PRIMARY,
                onClick = { showCreatePlaylistDialog = true },
                modifier = Modifier.testTag("create_playlist_fab"),
            )
        }

        // Clean Tesla bottom-sheet sort selector
        TeslaSheetOverlay(
            visible = showSortSheet,
            onDismiss = { showSortSheet = false },
        ) {
            TeslaText(
                text = "Sort library",
                style = SonataUI.type.screenTitle,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            TeslaHairline()
            LibrarySort.entries.forEach { mode ->
                val isSelected = mode == sortMode
                TeslaListRow(
                    title = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                    titleColor = if (isSelected) colors.accentBlue else colors.textPrimary,
                    trailingContent = if (isSelected) {
                        {
                            TeslaIcon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = colors.accentBlue,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else null,
                    onClick = {
                        onSortChange(mode)
                        showSortSheet = false
                    },
                )
                TeslaHairline(horizontalPadding = 20.dp)
            }
        }
    }

    if (showCreatePlaylistDialog) {
        PlaylistEditorDialog(
            title = "New playlist",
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
            title = "Edit playlist",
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
private fun DetailHeader(
    title: String,
    subtitle: String,
    artUri: String?,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
) {
    val colors = SonataUI.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AlbumArt(
            artUri = artUri,
            contentDescription = title,
            size = 180.dp,
            shape = RoundedCornerShape(6.dp),
        )
        TeslaText(
            text = title,
            style = SonataUI.type.heroTitle,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        TeslaText(
            text = subtitle,
            style = SonataUI.type.rowSubtitle,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TeslaActionButton(
                label = "Play",
                leadingIcon = Icons.Rounded.PlayArrow,
                variant = TeslaButtonVariant.PRIMARY,
                onClick = onPlay,
                modifier = Modifier.weight(1f),
            )
            TeslaActionButton(
                label = "Shuffle",
                leadingIcon = Icons.Rounded.Shuffle,
                variant = TeslaButtonVariant.SECONDARY,
                onClick = onShuffle,
                modifier = Modifier.weight(1f),
            )
        }
        TeslaHairline(modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun EmptyFilterMessage(title: String, subtitle: String) {
    val colors = SonataUI.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TeslaIcon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(40.dp),
        )
        TeslaText(text = title, style = SonataUI.type.rowTitle)
        TeslaText(
            text = subtitle,
            style = SonataUI.type.bodyMuted,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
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

    TeslaDialogOverlay(
        title = title,
        onDismiss = onDismiss,
        content = {
            TeslaTextField(
                value = name,
                onValueChange = { name = it },
                label = "Name",
                placeholder = "Playlist name",
                modifier = Modifier.testTag("playlist_name_input"),
            )
            TeslaTextField(
                value = desc,
                onValueChange = { desc = it },
                label = "Description",
                placeholder = "Optional notes",
            )
        },
        actions = {
            TeslaActionButton(
                label = "Cancel",
                variant = TeslaButtonVariant.SUBTLE,
                onClick = onDismiss,
            )
            TeslaActionButton(
                label = confirmLabel,
                variant = TeslaButtonVariant.PRIMARY,
                enabled = name.isNotBlank(),
                onClick = { if (name.isNotBlank()) onConfirm(name, desc) },
                modifier = Modifier.testTag("playlist_confirm_button"),
            )
        },
    )
}
