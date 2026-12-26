package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.audio.PlaybackPosition
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.ui.theme.SonataUI
import kotlinx.coroutines.flow.StateFlow

@Composable
fun AlbumArt(
    artUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    shape: Shape = RoundedCornerShape(6.dp),
) {
    val colors = SonataUI.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_album_placeholder_1798161501587)
    } else null
    val base = if (size != null) modifier.size(size) else modifier
    val targetPx = remember(size, density) {
        if (size != null) with(density) { size.roundToPx() }.coerceAtLeast(64) else 512
    }
    val model = remember(artUri, targetPx, context) {
        ImageRequest.Builder(context)
            .data(artUri ?: R.drawable.img_album_placeholder_1798161501587)
            .size(targetPx, targetPx)
            .crossfade(false)
            .allowHardware(true)
            .build()
    }
    val fallbackPainter = painterResource(R.drawable.img_album_placeholder_1798161501587)

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter ?: fallbackPainter,
        error = fallbackPainter,
        contentScale = ContentScale.Crop,
        modifier = base
            .clip(shape)
            .background(colors.surface)
            .border(0.6.dp, colors.divider, shape),
    )
}

@Composable
fun FormatBadge(
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(colors.surface)
            .border(0.6.dp, colors.divider, RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        TeslaText(
            text = label.uppercase(),
            style = SonataUI.type.monoSmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TeslaText(
            text = title,
            style = SonataUI.type.sectionTitle,
            color = colors.textSecondary,
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .combinedClickable(onClick = onAction)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                TeslaText(
                    text = actionLabel,
                    style = SonataUI.type.label,
                    color = colors.accentBlue,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = SonataUI.colors
    val rowBg = when {
        selectionMode && isSelected -> colors.accentBlue.copy(alpha = 0.14f)
        isCurrent && !selectionMode -> colors.surfaceSubtle
        else -> Color.Transparent
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(rowBg)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(start = 20.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                .testTag("track_row_${track.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accentBlue else Color.Transparent)
                        .border(
                            width = 1.5.dp,
                            color = if (isSelected) colors.accentBlue else colors.textMuted,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        TeslaIcon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Box(contentAlignment = Alignment.Center) {
                AlbumArt(
                    artUri = track.artUri,
                    contentDescription = track.title,
                    size = 44.dp,
                    shape = RoundedCornerShape(4.dp),
                )
                if (isCurrent && !selectionMode) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.56f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        TeslaIcon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = if (isPlaying) "Playing" else "Paused",
                            tint = if (isPlaying) colors.accentGreen else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TeslaText(
                    text = track.title,
                    style = SonataUI.type.rowTitle,
                    color = if (isCurrent && !selectionMode) colors.accentGreen else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TeslaText(
                    text = "${track.artist} · ${track.format}",
                    style = SonataUI.type.rowSubtitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!selectionMode) {
                TeslaText(
                    text = formatDuration(track.durationMs),
                    style = SonataUI.type.monoSmall,
                    color = colors.textMuted,
                )
                TeslaIconButton(onClick = onMoreClick) {
                    TeslaIcon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = colors.iconInactive,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
        }
        TeslaHairline(horizontalPadding = 20.dp)
    }
}

@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    isFavorite: Boolean,
    positionFlow: StateFlow<PlaybackPosition>,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SonataUI.colors
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragX = 0f },
                    onDragEnd = {
                        if (dragX < -72f) onNext()
                        else if (dragX > 72f) onPrevious()
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                ) { _, amount -> dragX += amount }
            }
            .pointerInput(track.id) {
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onDragEnd = {
                        if (dragY < -44f) onOpenNowPlaying()
                        dragY = 0f
                    },
                    onDragCancel = { dragY = 0f },
                ) { _, amount -> dragY += amount }
            }
            .combinedClickable(onClick = onOpenNowPlaying)
            .testTag("mini_player_bar"),
    ) {
        MiniPlayerProgressLine(
            positionFlow = positionFlow,
            isPlaying = isPlaying,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AlbumArt(
                artUri = track.artUri,
                contentDescription = stringResource(R.string.cd_album_art),
                size = 40.dp,
                shape = RoundedCornerShape(4.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                TeslaText(
                    text = track.title,
                    style = SonataUI.type.rowTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TeslaStatusDot(
                        color = if (isPlaying) colors.accentGreen else colors.textMuted,
                        size = 5.dp,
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
            TeslaIconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("mini_player_favorite"),
            ) {
                TeslaIcon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (isFavorite) colors.accentBlue else colors.iconInactive,
                    modifier = Modifier.size(20.dp),
                )
            }
            TeslaIconButton(
                onClick = onTogglePlayPause,
                filled = true,
                active = isPlaying,
                activeColor = colors.controlFillActive,
                modifier = Modifier.testTag("mini_player_play_pause"),
            ) {
                TeslaIcon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = if (isPlaying) colors.onControlActive else colors.iconActive,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerProgressLine(
    positionFlow: StateFlow<PlaybackPosition>,
    isPlaying: Boolean,
) {
    val colors = SonataUI.colors
    val pos by positionFlow.collectAsStateWithLifecycle()
    val progress = if (pos.durationMs > 0L) {
        (pos.positionMs.toFloat() / pos.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    TeslaProgressBar(
        progress = progress,
        height = 2.dp,
        activeColor = if (isPlaying) colors.accentGreen else colors.textMuted,
        trackColor = colors.divider,
    )
}
