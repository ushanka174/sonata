package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.ui.theme.SonataUI

@Composable
fun SelectionActionBar(
    selectedCount: Int,
    onEdit: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    val hasSelection = selectedCount > 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .testTag("selection_action_bar"),
    ) {
        TeslaHairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            SelectionActionItem(
                icon = Icons.Rounded.Edit,
                label = "Edit",
                enabled = hasSelection,
                onClick = onEdit,
                modifier = Modifier.testTag("selection_edit_button"),
            )
            SelectionActionItem(
                icon = Icons.Rounded.PlaylistAdd,
                label = "Playlist",
                enabled = hasSelection,
                onClick = onAddToPlaylist,
                modifier = Modifier.testTag("selection_playlist_button"),
            )
            SelectionActionItem(
                icon = Icons.Rounded.Delete,
                label = "Delete",
                tint = if (hasSelection) colors.accentRed else colors.textMuted,
                enabled = hasSelection,
                onClick = onDelete,
                modifier = Modifier.testTag("selection_delete_button"),
            )
        }
    }
}

@Composable
private fun SelectionActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color = SonataUI.colors.iconActive,
) {
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TeslaIcon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        TeslaText(text = label, style = SonataUI.type.caption, color = tint)
    }
}

@Composable
fun EditTrackMetadataDialog(
    tracks: List<Track>,
    hasOverrideForSingle: Boolean,
    onDismiss: () -> Unit,
    onSaveSingle: (Track, String, String, String) -> Unit,
    onSaveBatch: (List<Track>, String, String) -> Unit,
    onResetSingle: (Track) -> Unit,
) {
    val colors = SonataUI.colors
    val isSingle = tracks.size == 1
    val singleTrack = tracks.firstOrNull()
    var title by remember(tracks) { mutableStateOf(singleTrack?.title.orEmpty()) }
    var artist by remember(tracks) {
        mutableStateOf(
            if (isSingle) singleTrack?.artist.orEmpty()
            else {
                val distinct = tracks.map { it.artist }.distinct()
                if (distinct.size == 1) distinct.first() else ""
            },
        )
    }
    var album by remember(tracks) {
        mutableStateOf(
            if (isSingle) singleTrack?.album.orEmpty()
            else {
                val distinct = tracks.map { it.album }.distinct()
                if (distinct.size == 1) distinct.first() else ""
            },
        )
    }
    val canSave = if (isSingle) title.isNotBlank() else (artist.isNotBlank() || album.isNotBlank())

    TeslaDialogOverlay(
        title = if (isSingle) "Edit metadata" else "Edit ${tracks.size} songs",
        onDismiss = onDismiss,
        content = {
            if (isSingle) {
                TeslaTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    placeholder = "Track title",
                    modifier = Modifier.testTag("edit_title_input"),
                )
            }
            TeslaTextField(
                value = artist,
                onValueChange = { artist = it },
                label = "Artist",
                placeholder = if (!isSingle) "Keep unchanged" else "Artist name",
                modifier = Modifier.testTag("edit_artist_input"),
            )
            TeslaTextField(
                value = album,
                onValueChange = { album = it },
                label = "Album",
                placeholder = if (!isSingle) "Keep unchanged" else "Album name",
                modifier = Modifier.testTag("edit_album_input"),
            )
            if (isSingle && hasOverrideForSingle && singleTrack != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            onResetSingle(singleTrack)
                            onDismiss()
                        }
                        .testTag("edit_reset_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TeslaText(
                        text = "Reset to original file tags",
                        style = SonataUI.type.label,
                        color = colors.accentBlue,
                    )
                }
            }
        },
        actions = {
            TeslaActionButton(
                label = "Cancel",
                variant = TeslaButtonVariant.SUBTLE,
                onClick = onDismiss,
            )
            TeslaActionButton(
                label = "Save",
                variant = TeslaButtonVariant.PRIMARY,
                enabled = canSave,
                onClick = {
                    if (isSingle && singleTrack != null) {
                        onSaveSingle(singleTrack, title, artist, album)
                    } else {
                        onSaveBatch(tracks, artist, album)
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("edit_save_button"),
            )
        },
    )
}

@Composable
fun DeleteTracksDialog(
    tracks: List<Track>,
    onDismiss: () -> Unit,
    onDeleteFromDevice: (List<Track>) -> Unit,
    onRemoveFromLibraryOnly: (List<Track>) -> Unit,
) {
    val colors = SonataUI.colors
    val count = tracks.size
    val hasDeviceFiles = tracks.any { it.id.startsWith("ms_") }

    TeslaDialogOverlay(
        title = if (count == 1) "Delete song" else "Delete $count songs",
        onDismiss = onDismiss,
        content = {
            TeslaText(
                text = if (hasDeviceFiles) {
                    if (count == 1) "Delete \"${tracks.first().title}\" from your device storage or hide it from Sonata?"
                    else "Delete $count selected songs from your device storage or hide them from Sonata?"
                } else {
                    if (count == 1) "Remove \"${tracks.first().title}\" from your library? The original file stays on your device."
                    else "Remove $count selected songs from your library? The original files stay on your device."
                },
                style = SonataUI.type.bodyMuted,
                color = colors.textSecondary,
            )
            if (hasDeviceFiles) {
                TeslaActionButton(
                    label = "Hide from Sonata only",
                    variant = TeslaButtonVariant.SECONDARY,
                    onClick = {
                        onRemoveFromLibraryOnly(tracks)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_hide_only_button"),
                )
            }
        },
        actions = {
            TeslaActionButton(
                label = "Cancel",
                variant = TeslaButtonVariant.SUBTLE,
                onClick = onDismiss,
            )
            TeslaActionButton(
                label = if (hasDeviceFiles) "Delete" else "Remove",
                variant = TeslaButtonVariant.DANGER,
                onClick = {
                    if (hasDeviceFiles) onDeleteFromDevice(tracks)
                    else onRemoveFromLibraryOnly(tracks)
                    onDismiss()
                },
                modifier = Modifier.testTag("delete_confirm_button"),
            )
        },
    )
}

@Composable
fun BatchPlaylistPickerDialog(
    songCount: Int,
    playlists: List<PlaylistSummary>,
    onPickPlaylist: (PlaylistSummary) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SonataUI.colors
    TeslaDialogOverlay(
        title = if (songCount <= 1) "Add to playlist" else "Add $songCount songs",
        onDismiss = onDismiss,
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .border(0.8.dp, colors.divider, androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                    .clickable {
                        onDismiss()
                        onCreateNew()
                    }
                    .padding(horizontal = 14.dp)
                    .testTag("picker_new_playlist_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TeslaIcon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.accentBlue,
                    modifier = Modifier.size(20.dp),
                )
                TeslaText(
                    text = "New playlist",
                    style = SonataUI.type.button,
                    color = colors.accentBlue,
                )
            }
            if (playlists.isNotEmpty()) {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { onPickPlaylist(pl) }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TeslaIcon(
                                imageVector = Icons.Rounded.PlaylistPlay,
                                contentDescription = null,
                                tint = colors.iconInactive,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                TeslaText(text = pl.name, style = SonataUI.type.rowTitle)
                                TeslaText(
                                    text = "${pl.trackIds.size} tracks",
                                    style = SonataUI.type.monoSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                        TeslaHairline()
                    }
                }
            }
        },
        actions = {
            TeslaActionButton(
                label = "Close",
                variant = TeslaButtonVariant.SUBTLE,
                onClick = onDismiss,
            )
        },
    )
}
