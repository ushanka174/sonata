package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.PlaybackPosition
import com.example.audio.PlaybackUiState
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.ui.LyricsUiState
import com.example.ui.components.AlbumArt
import com.example.ui.components.FormatBadge
import com.example.ui.components.TeslaActionButton
import com.example.ui.components.TeslaButtonVariant
import com.example.ui.components.TeslaHairline
import com.example.ui.components.TeslaIcon
import com.example.ui.components.TeslaIconButton
import com.example.ui.components.TeslaListRow
import com.example.ui.components.TeslaSegmentedBar
import com.example.ui.components.TeslaSheetOverlay
import com.example.ui.components.TeslaSlider
import com.example.ui.components.TeslaText
import com.example.ui.theme.SonataUI
import kotlinx.coroutines.flow.StateFlow

private enum class NowPlayingPane(val label: String) {
    ART("Art"),
    LYRICS("Lyrics"),
    QUEUE("Queue"),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingSheet(
    playback: PlaybackUiState,
    positionFlow: StateFlow<PlaybackPosition>,
    lyricsState: LyricsUiState,
    isFavorite: Boolean,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onFetchLyricsOnline: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current
    val track = playback.currentTrack ?: return
    var activePane by remember { mutableStateOf(NowPlayingPane.ART) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .pointerInput(activePane) {
                if (activePane != NowPlayingPane.ART) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onDragEnd = {
                        if (dragY > 180f) onClose()
                        dragY = 0f
                    },
                    onDragCancel = { dragY = 0f },
                ) { _, amount ->
                    if (amount > 0f) dragY += amount
                }
            }
            .testTag("now_playing_sheet"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Subtle drag handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.textMuted.copy(alpha = 0.5f)),
                )
            }

            // Minimal header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeslaIconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("now_playing_close"),
                ) {
                    TeslaIcon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = colors.iconActive,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TeslaText(
                        text = "Now playing",
                        style = SonataUI.type.caption,
                        color = colors.textMuted,
                    )
                    TeslaText(
                        text = track.album,
                        style = SonataUI.type.rowTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TeslaIconButton(onClick = { showInfoSheet = true }) {
                    TeslaIcon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Track info",
                        tint = colors.iconInactive,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Flat Tesla segmented pane switcher: Art | Lyrics | Queue
            TeslaSegmentedBar(
                options = NowPlayingPane.entries.map { it.label },
                selectedIndex = NowPlayingPane.entries.indexOf(activePane),
                onSelect = { idx -> activePane = NowPlayingPane.entries[idx] },
                optionTestTag = { idx ->
                    when (NowPlayingPane.entries[idx]) {
                        NowPlayingPane.ART -> "np_art_toggle"
                        NowPlayingPane.LYRICS -> "np_lyrics_toggle"
                        NowPlayingPane.QUEUE -> "np_queue_toggle"
                    }
                },
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
            )

            // Main showcase region
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = activePane,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "np_pane",
                ) { pane ->
                    when (pane) {
                        NowPlayingPane.ART -> {
                            AlbumArt(
                                artUri = track.artUri,
                                contentDescription = track.title,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .aspectRatio(1f),
                            )
                        }
                        NowPlayingPane.LYRICS -> {
                            LyricsPane(
                                lyricsState = lyricsState,
                                positionFlow = positionFlow,
                                onSeekTo = onSeekTo,
                                onFetchOnline = onFetchLyricsOnline,
                            )
                        }
                        NowPlayingPane.QUEUE -> {
                            QueuePane(
                                queue = playback.queue,
                                currentIndex = playback.currentIndex,
                                onJumpTo = onJumpToQueueIndex,
                                onRemove = onRemoveFromQueue,
                            )
                        }
                    }
                }
            }

            // Metadata + Scrubber + Transport
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TeslaText(
                            text = track.title,
                            style = SonataUI.type.heroTitle,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TeslaText(
                                text = track.artist,
                                style = SonataUI.type.bodyMuted,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            FormatBadge(label = track.format)
                        }
                    }
                    TeslaIconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("now_playing_favorite"),
                    ) {
                        TeslaIcon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (isFavorite) colors.accentBlue else colors.iconInactive,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                // Precision hairline scrubber (isolated tick consumer)
                NowPlayingScrubberSection(
                    positionFlow = positionFlow,
                    isPlaying = playback.isPlaying,
                    sampleRateHz = track.sampleRateHz,
                    bitrateKbps = track.bitrateKbps,
                    onSeekTo = onSeekTo,
                )

                Spacer(Modifier.height(6.dp))

                // Crisp monochrome transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TeslaIconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.testTag("np_shuffle"),
                    ) {
                        TeslaIcon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.cd_shuffle),
                            tint = if (playback.shuffleEnabled) colors.accentBlue else colors.iconInactive,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    TeslaIconButton(
                        onClick = onPrevious,
                        modifier = Modifier.testTag("np_previous"),
                    ) {
                        TeslaIcon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous_track),
                            tint = colors.iconActive,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(colors.controlFillActive)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            }
                            .testTag("np_play_pause"),
                        contentAlignment = Alignment.Center,
                    ) {
                        TeslaIcon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = colors.onControlActive,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    TeslaIconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("np_next"),
                    ) {
                        TeslaIcon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_track),
                            tint = colors.iconActive,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    TeslaIconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.testTag("np_repeat"),
                    ) {
                        TeslaIcon(
                            imageVector = if (playback.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne
                            else Icons.Rounded.Repeat,
                            contentDescription = stringResource(R.string.cd_repeat),
                            tint = if (playback.repeatMode != RepeatMode.OFF) colors.accentBlue else colors.iconInactive,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                TeslaHairline()

                // Quiet utility strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                onClose()
                                onOpenEqualizer()
                            }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TeslaIcon(Icons.Rounded.Tune, contentDescription = "Open equalizer", tint = colors.iconInactive, modifier = Modifier.size(18.dp))
                        TeslaText("Studio", style = SonataUI.type.label, color = colors.textSecondary)
                    }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { showSleepSheet = true }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val timerOn = playback.sleepTimerRemainingSec > 0
                        TeslaIcon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Sleep timer",
                            tint = if (timerOn) colors.accentAmber else colors.iconInactive,
                            modifier = Modifier.size(18.dp),
                        )
                        TeslaText(
                            text = if (timerOn) {
                                "${playback.sleepTimerRemainingSec / 60}:${"%02d".format(playback.sleepTimerRemainingSec % 60)}"
                            } else "Timer",
                            style = if (timerOn) SonataUI.type.mono else SonataUI.type.label,
                            color = if (timerOn) colors.accentAmber else colors.textSecondary,
                        )
                    }
                }
            }
        }

        // Thumb-zone sleep timer sheet
        TeslaSheetOverlay(
            visible = showSleepSheet,
            onDismiss = { showSleepSheet = false },
        ) {
            TeslaText(
                text = "Sleep timer",
                style = SonataUI.type.screenTitle,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            TeslaHairline()
            listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes")
                .forEach { (mins, label) ->
                    TeslaListRow(
                        title = label,
                        onClick = {
                            onSetSleepTimer(mins)
                            showSleepSheet = false
                        },
                    )
                    TeslaHairline(horizontalPadding = 20.dp)
                }
        }

        // Thumb-zone track telemetry sheet
        TeslaSheetOverlay(
            visible = showInfoSheet,
            onDismiss = { showInfoSheet = false },
        ) {
            TeslaText(
                text = "Audio details",
                style = SonataUI.type.screenTitle,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            TeslaHairline()
            InfoRow("Title", track.title)
            InfoRow("Artist", track.artist)
            InfoRow("Album", track.album)
            InfoRow("Format", track.format)
            InfoRow("Sample rate", "${track.sampleRateHz} Hz")
            InfoRow("Bitrate", if (track.bitrateKbps > 0) "${track.bitrateKbps} kbps" else "Variable")
            InfoRow("Duration", formatDuration(track.durationMs))
            InfoRow("Source", track.folder.ifBlank { "Local storage" })
        }
    }
}

@Composable
private fun NowPlayingScrubberSection(
    positionFlow: StateFlow<PlaybackPosition>,
    isPlaying: Boolean,
    sampleRateHz: Int,
    bitrateKbps: Int,
    onSeekTo: (Long) -> Unit,
) {
    val colors = SonataUI.colors
    val pos by positionFlow.collectAsStateWithLifecycle()
    val progress = if (pos.durationMs > 0L) {
        (pos.positionMs.toFloat() / pos.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column {
        TeslaSlider(
            value = progress,
            onValueChange = { frac -> onSeekTo((frac * pos.durationMs).toLong()) },
            activeColor = if (isPlaying) colors.accentGreen else colors.textPrimary,
            trackColor = colors.divider,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TeslaText(
                text = formatDuration(pos.positionMs),
                style = SonataUI.type.monoSmall,
                color = colors.textSecondary,
            )
            TeslaText(
                text = "${sampleRateHz / 1000.0} kHz" +
                    if (bitrateKbps > 0) " · $bitrateKbps kbps" else "",
                style = SonataUI.type.monoSmall,
                color = colors.textMuted,
            )
            TeslaText(
                text = formatDuration(pos.durationMs),
                style = SonataUI.type.monoSmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun LyricsPane(
    lyricsState: LyricsUiState,
    positionFlow: StateFlow<PlaybackPosition>,
    onSeekTo: (Long) -> Unit,
    onFetchOnline: () -> Unit,
) {
    val colors = SonataUI.colors
    val pos by positionFlow.collectAsStateWithLifecycle()
    val positionMs = pos.positionMs
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            lyricsState.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    TeslaText(
                        text = "Fetching lyrics…",
                        style = SonataUI.type.mono,
                        color = colors.textSecondary,
                    )
                }
            }
            lyricsState.lines.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TeslaIcon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(36.dp),
                    )
                    TeslaText("No synced lyrics yet", style = SonataUI.type.rowTitle)
                    TeslaText(
                        text = lyricsState.errorMessage ?: "Add a matching .lrc file or fetch synced lyrics from LRCLib.",
                        style = SonataUI.type.bodyMuted,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    TeslaActionButton(
                        label = "Fetch via LRCLib",
                        variant = TeslaButtonVariant.PRIMARY,
                        onClick = onFetchOnline,
                    )
                }
            }
            else -> {
                val activeIndex = lyricsState.lines.indexOfLast { it.timestampMs <= positionMs }.coerceAtLeast(0)
                val listState = rememberLazyListState()
                LaunchedEffect(activeIndex) {
                    listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    if (lyricsState.sourceLabel.isNotBlank()) {
                        TeslaText(
                            text = lyricsState.sourceLabel,
                            style = SonataUI.type.monoSmall,
                            color = colors.accentBlue,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        itemsIndexed(lyricsState.lines) { idx, line ->
                            val isActive = idx == activeIndex
                            TeslaText(
                                text = line.text,
                                style = SonataUI.type.heroTitle.copy(
                                    fontSize = if (isActive) 22.sp else 17.sp,
                                    lineHeight = if (isActive) 28.sp else 23.sp,
                                ),
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isActive) colors.textPrimary else colors.textMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSeekTo(line.timestampMs) }
                                    .padding(vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePane(
    queue: List<Track>,
    currentIndex: Int,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val colors = SonataUI.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TeslaText("Up next", style = SonataUI.type.sectionTitle)
            TeslaText("${queue.size}", style = SonataUI.type.mono, color = colors.textMuted)
        }
        TeslaHairline()
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, item ->
                val isCurrent = idx == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .background(if (isCurrent) colors.surface else Color.Transparent)
                        .clickable { onJumpTo(idx) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AlbumArt(
                        artUri = item.artUri,
                        contentDescription = null,
                        size = 40.dp,
                        shape = RoundedCornerShape(4.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        TeslaText(
                            text = item.title,
                            style = SonataUI.type.rowTitle,
                            color = if (isCurrent) colors.accentGreen else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TeslaText(
                            text = item.artist,
                            style = SonataUI.type.caption,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!isCurrent) {
                        TeslaIconButton(onClick = { onRemove(idx) }) {
                            TeslaIcon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                TeslaHairline()
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = SonataUI.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TeslaText(label, style = SonataUI.type.rowSubtitle, color = colors.textSecondary)
            Spacer(Modifier.width(16.dp))
            TeslaText(
                text = value,
                style = SonataUI.type.mono,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TeslaHairline(horizontalPadding = 20.dp)
    }
}
