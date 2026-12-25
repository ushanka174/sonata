package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnDarkSoft
import com.example.ui.theme.SemanticErrorOnDark
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.pressScale

/**
 * Sleek dark-navy rectangular bottom action bar shown while tracks are selected in Library.
 */
@Composable
fun SelectionActionBar(
    selectedCount: Int,
    onEdit: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = selectedCount > 0
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceDark)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("selection_action_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        SelectionActionItem(
            iconRes = Lucide.SquarePen,
            label = "Edit",
            enabled = enabled,
            onClick = onEdit,
            modifier = Modifier
                .weight(1f)
                .testTag("selection_edit_button"),
        )
        SelectionActionItem(
            iconRes = Lucide.FolderPlus,
            label = "Playlist",
            enabled = enabled,
            onClick = onAddToPlaylist,
            modifier = Modifier
                .weight(1f)
                .testTag("selection_playlist_button"),
        )
        SelectionActionItem(
            iconRes = Lucide.Trash2,
            label = "Delete",
            enabled = enabled,
            tint = SemanticErrorOnDark,
            onClick = onDelete,
            modifier = Modifier
                .weight(1f)
                .testTag("selection_delete_button"),
        )
    }
}

@Composable
private fun SelectionActionItem(
    @DrawableRes iconRes: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = OnDark,
) {
    val contentColor = if (enabled) tint else OnDarkSoft.copy(alpha = 0.45f)
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .pressScale(interactionSource, pressedScale = 0.92f)
            .clickable(enabled = enabled, interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 0.3.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}

/**
 * Edit metadata dialog supporting both single-track full edit (Title, Artist, Album + file details)
 * and multi-track batch edit (Artist / Album applied to every selected track when non-blank).
 */
@Composable
fun EditTrackMetadataDialog(
    tracks: List<Track>,
    hasOverrideForSingle: Boolean,
    onDismiss: () -> Unit,
    onSaveSingle: (Track, String, String, String) -> Unit,
    onSaveBatch: (List<Track>, String, String) -> Unit,
    onResetSingle: (Track) -> Unit,
) {
    if (tracks.isEmpty()) return
    val isSingle = tracks.size == 1
    val single = tracks.first()

    var title by remember(tracks) { mutableStateOf(if (isSingle) single.title else "") }
    var artist by remember(tracks) {
        mutableStateOf(
            if (isSingle) single.artist
            else tracks.map { it.artist }.distinct().singleOrNull().orEmpty(),
        )
    }
    var album by remember(tracks) {
        mutableStateOf(
            if (isSingle) single.album
            else tracks.map { it.album }.distinct().singleOrNull().orEmpty(),
        )
    }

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
        title = {
            Text(
                text = if (isSingle) "Edit Metadata" else "Edit ${tracks.size} Songs",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isSingle) {
                        "Updates display tags inside Sonata without modifying the original audio file."
                    } else {
                        "Leave a field blank to keep each song's current value."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (isSingle) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        shape = RectangleShape,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("metadata_title_input"),
                    )
                }

                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text(if (isSingle) "Artist" else "Artist (optional)") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("metadata_artist_input"),
                )

                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text(if (isSingle) "Album" else "Album (optional)") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("metadata_album_input"),
                )

                if (isSingle) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val sizeMb = if (single.sizeBytes > 0) "%.1f MB".format(single.sizeBytes / (1024f * 1024f)) else "—"
                        Text(
                            text = "${single.format} · ${formatDuration(single.durationMs)} · $sizeMb",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (single.folder.isNotBlank()) {
                            Text(
                                text = "Folder: ${single.folder}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (hasOverrideForSingle) {
                        TextButton(
                            onClick = {
                                onResetSingle(single)
                                onDismiss()
                            },
                            shape = RectangleShape,
                            modifier = Modifier.testTag("metadata_reset_button"),
                        ) {
                            Icon(
                                painter = painterResource(Lucide.RefreshCw),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "RESET TO ORIGINAL",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            PrecisionPrimaryButton(
                label = "Save",
                onClick = {
                    if (isSingle) onSaveSingle(single, title, artist, album)
                    else onSaveBatch(tracks, artist, album)
                    onDismiss()
                },
                enabled = if (isSingle) title.isNotBlank() else (artist.isNotBlank() || album.isNotBlank()),
                modifier = Modifier.testTag("metadata_save_button"),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RectangleShape) {
                Text("CANCEL", style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

/**
 * Confirmation dialog differentiating device MediaStore files (offers permanent delete OR hide from Sonata)
 * from imported SAF / built-in starter tracks (removes from Sonata library).
 */
@Composable
fun DeleteTracksDialog(
    tracks: List<Track>,
    onDismiss: () -> Unit,
    onDeleteFromDevice: (List<Track>) -> Unit,
    onRemoveFromLibraryOnly: (List<Track>) -> Unit,
) {
    if (tracks.isEmpty()) return
    val deviceTracks = tracks.filter { it.id.startsWith("ms_") }
    val hasDeviceFiles = deviceTracks.isNotEmpty()
    val countLabel = if (tracks.size == 1) "\"${tracks.first().title}\"" else "${tracks.size} selected songs"

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant),
        icon = {
            Icon(
                painter = painterResource(Lucide.Trash2),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = {
            Text(
                text = if (hasDeviceFiles) "Delete or hide?" else "Remove from Sonata?",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasDeviceFiles) {
                        "Choose whether to hide $countLabel from Sonata only, or permanently delete the device audio file${if (deviceTracks.size > 1) "s" else ""} (Android will ask for confirmation)."
                    } else {
                        "This removes $countLabel from Sonata's library, playlists, and favorites. Your original imported files stay untouched on storage."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (hasDeviceFiles) {
                    TextButton(
                        onClick = {
                            onRemoveFromLibraryOnly(tracks)
                            onDismiss()
                        },
                        shape = RectangleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hide_only_button"),
                    ) {
                        Text(
                            text = "Hide from Sonata only",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (hasDeviceFiles) onDeleteFromDevice(tracks)
                    else onRemoveFromLibraryOnly(tracks)
                    onDismiss()
                },
                shape = RectangleShape,
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_button"),
            ) {
                Text(
                    text = if (hasDeviceFiles) "DELETE FILE${if (deviceTracks.size > 1) "S" else ""}" else "REMOVE",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.0.sp, fontSize = 13.sp),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RectangleShape) {
                Text("CANCEL", style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

/**
 * Reusable picker to add 1 or more selected songs to an existing or newly created playlist.
 */
@Composable
fun BatchPlaylistPickerDialog(
    songCount: Int,
    playlists: List<PlaylistSummary>,
    onPickPlaylist: (PlaylistSummary) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant),
        title = {
            Text(
                text = if (songCount == 1) "Add to Playlist" else "Add $songCount Songs",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (playlists.isEmpty()) {
                    Text(
                        "No playlists yet. Create one to organize your tracks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    playlists.forEach { pl ->
                        TextButton(
                            onClick = { onPickPlaylist(pl) },
                            shape = RectangleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${pl.name} (${pl.trackIds.size})", modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCreateNew, shape = RectangleShape) {
                Text("NEW PLAYLIST", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RectangleShape) {
                Text("CLOSE", style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}
