package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.data.model.formatDuration
import androidx.compose.ui.res.painterResource
import com.example.ui.LyricsUiState
import com.example.ui.components.AlbumArt
import com.example.ui.components.FormatBadge
import com.example.ui.components.Lucide
import com.example.ui.components.PrecisionPrimaryButton
import com.example.ui.components.WaveformScrubber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueActive
import com.example.ui.theme.BrandBlueOnDark
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnDarkSoft
import com.example.ui.theme.SonataMotion
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceDarkElevated
import com.example.ui.theme.pressScale

private enum class NowPlayingPane { ART, LYRICS, QUEUE }

@Composable
fun NowPlayingSheet(
    playback: PlaybackUiState,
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

    val track = playback.currentTrack ?: return
    var activePane by remember { mutableStateOf(NowPlayingPane.ART) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val dismissThresholdPx = with(LocalDensity.current) { 120.dp.toPx() }
    val dragOffsetY = remember { Animatable(0f) }

    val progress = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val stageBg = MaterialTheme.colorScheme.surfaceContainerLow
    val stageTitle = MaterialTheme.colorScheme.onSurface
    val stageSubtitle = MaterialTheme.colorScheme.onSurfaceVariant

    // Cohesive theme-matched stage + control deck (soft gallery plate on Light, deep navy on Dark)
    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = dragOffsetY.value
            }
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("now_playing_sheet"),
    ) {
        // Artwork Stage — supports direct swipe-down to dismiss with spring snap-back
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(stageBg)
                .pointerInput(activePane) {
                    if (activePane != NowPlayingPane.ART) return@pointerInput
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffsetY.value > dismissThresholdPx) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClose()
                                scope.launch { dragOffsetY.snapTo(0f) }
                            } else {
                                scope.launch {
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                                )
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            if (dragOffsetY.value > 0f || dragAmount > 0f) {
                                change.consume()
                                scope.launch {
                                    val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                    dragOffsetY.snapTo(next)
                                }
                            }
                        },
                    )
                }
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("now_playing_close")) {
                    Icon(
                        painter = painterResource(Lucide.ChevronDown),
                        contentDescription = stringResource(R.string.cd_close),
                        tint = stageTitle,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = stageSubtitle,
                    )
                    Text(
                        text = track.album,
                        style = MaterialTheme.typography.titleSmall,
                        color = stageTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { showInfoDialog = true }) {
                    Icon(painterResource(Lucide.Info), contentDescription = "Track info", tint = stageTitle, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val artScale by animateFloatAsState(
                    targetValue = if (playback.isPlaying) 1f else 0.90f,
                    animationSpec = SonataMotion.smoothSpring(),
                    label = "np_art_scale",
                )
                AnimatedContent(
                    targetState = activePane,
                    transitionSpec = {
                        (fadeIn(tween(240, easing = SonataMotion.EaseOut)) +
                            scaleIn(tween(240, easing = SonataMotion.EaseOut), initialScale = 0.95f)) togetherWith
                            (fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.96f))
                    },
                    label = "np_pane",
                ) { pane ->
                    when (pane) {
                        NowPlayingPane.ART -> {
                            AlbumArt(
                                artUri = track.artUri,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .fillMaxWidth(0.90f)
                                    .aspectRatio(1f)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    .graphicsLayer {
                                        scaleX = artScale
                                        scaleY = artScale
                                    },
                            )
                        }
                        NowPlayingPane.LYRICS -> {
                            LyricsPane(
                                lyricsState = lyricsState,
                                positionMs = playback.positionMs,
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
            Spacer(Modifier.height(14.dp))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        // Control Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        FormatBadge(label = track.format)
                    }
                }
                val favScale by animateFloatAsState(
                    targetValue = if (isFavorite) 1.12f else 1f,
                    animationSpec = SonataMotion.gentleSpring(),
                    label = "np_fav_scale",
                )
                val favColor by animateColorAsState(
                    targetValue = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "np_fav_color",
                )
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleFavorite()
                    },
                    modifier = Modifier.testTag("now_playing_favorite"),
                ) {
                    AnimatedContent(
                        targetState = isFavorite,
                        transitionSpec = { SonataMotion.iconTransition() },
                        label = "np_fav_icon",
                    ) { _ ->
                        Icon(
                            painter = painterResource(Lucide.Heart),
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = favColor,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = favScale
                                    scaleY = favScale
                                },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            WaveformScrubber(
                trackId = track.id,
                progress = progress,
                onSeekFraction = { frac -> onSeekTo((frac * playback.durationMs).toLong()) },
            )

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatDuration(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${track.sampleRateHz / 1000.0} kHz" + if (track.bitrateKbps > 0) "  ·  ${track.bitrateKbps} kbps" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(formatDuration(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(18.dp))

            // Transport Controls (rectangular #1C69D4 primary play button)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleShuffle()
                    },
                    modifier = Modifier.testTag("np_shuffle"),
                ) {
                    val shuffleColor by animateColorAsState(
                        targetValue = if (playback.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = SonataMotion.microSpring(),
                        label = "np_shuffle_color",
                    )
                    Icon(
                        painter = painterResource(Lucide.Shuffle),
                        contentDescription = stringResource(R.string.cd_shuffle),
                        tint = shuffleColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPrevious()
                    },
                    modifier = Modifier.testTag("np_previous"),
                ) {
                    Icon(
                        painter = painterResource(Lucide.SkipBack),
                        contentDescription = stringResource(R.string.cd_previous_track),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
                val playInteraction = remember { MutableInteractionSource() }
                val playBg by animateColorAsState(
                    targetValue = if (playback.isPlaying) BrandBlueActive else BrandBlue,
                    animationSpec = SonataMotion.microSpring(),
                    label = "np_play_bg",
                )
                Box(
                    modifier = Modifier
                        .size(width = 78.dp, height = 54.dp)
                        .pressScale(playInteraction, pressedScale = 0.92f)
                        .background(playBg)
                        .clickable(interactionSource = playInteraction, indication = null) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlayPause()
                        }
                        .testTag("np_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = playback.isPlaying,
                        transitionSpec = { SonataMotion.iconTransition() },
                        label = "np_play_icon",
                    ) { playing ->
                        Icon(
                            painter = painterResource(if (playing) Lucide.Pause else Lucide.Play),
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNext()
                    },
                    modifier = Modifier.testTag("np_next"),
                ) {
                    Icon(
                        painter = painterResource(Lucide.SkipForward),
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("np_repeat")) {
                    Icon(
                        painter = painterResource(if (playback.repeatMode == RepeatMode.ONE) Lucide.Repeat1 else Lucide.Repeat),
                        contentDescription = stringResource(R.string.cd_repeat),
                        tint = if (playback.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            // Secondary Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrecisionFilterChip(
                        label = "LYRICS",
                        selected = activePane == NowPlayingPane.LYRICS,
                        onClick = {
                            activePane = if (activePane == NowPlayingPane.LYRICS) NowPlayingPane.ART else NowPlayingPane.LYRICS
                        },
                        modifier = Modifier.testTag("np_lyrics_toggle"),
                    )
                    PrecisionFilterChip(
                        label = "QUEUE",
                        selected = activePane == NowPlayingPane.QUEUE,
                        onClick = {
                            activePane = if (activePane == NowPlayingPane.QUEUE) NowPlayingPane.ART else NowPlayingPane.QUEUE
                        },
                        modifier = Modifier.testTag("np_queue_toggle"),
                    )
                }
                Row {
                    IconButton(onClick = {
                        onClose()
                        onOpenEqualizer()
                    }) {
                        Icon(painterResource(Lucide.AudioLines), contentDescription = "Open equalizer", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showSleepDialog = true }) {
                        Icon(
                            painter = painterResource(Lucide.Moon),
                            contentDescription = "Sleep timer",
                            tint = if (playback.sleepTimerRemainingSec > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            shape = RectangleShape,
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant),
            title = { Text("Sleep Timer", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    listOf(0 to "Turn Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes")
                        .forEach { (mins, label) ->
                            TextButton(
                                onClick = {
                                    onSetSleepTimer(mins)
                                    showSleepDialog = false
                                },
                                shape = RectangleShape,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(label, modifier = Modifier.fillMaxWidth())
                            }
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }, shape = RectangleShape) {
                    Text("CLOSE", style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            shape = RectangleShape,
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant),
            title = { Text("Technical Specifications", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Title", track.title)
                    InfoRow("Artist", track.artist)
                    InfoRow("Album", track.album)
                    InfoRow("Format", track.format)
                    InfoRow("Sample Rate", "${track.sampleRateHz} Hz")
                    InfoRow("Bitrate", if (track.bitrateKbps > 0) "${track.bitrateKbps} kbps" else "Variable")
                    InfoRow("Duration", formatDuration(track.durationMs))
                    InfoRow("Source", track.folder.ifBlank { "Local Storage" })
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }, shape = RectangleShape) {
                    Text("DONE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            },
        )
    }
}

@Composable
private fun LyricsPane(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onFetchOnline: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val primaryText = MaterialTheme.colorScheme.onSurface
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, hairline),
    ) {
        when {
            lyricsState.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        strokeCap = StrokeCap.Butt,
                    )
                }
            }
            lyricsState.lines.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(painterResource(Lucide.Music2), contentDescription = null, modifier = Modifier.size(34.dp), tint = accent)
                    Spacer(Modifier.height(10.dp))
                    Text("No local lyrics found", style = MaterialTheme.typography.titleMedium, color = primaryText)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = lyricsState.errorMessage ?: "Add a matching .lrc file or fetch synced lyrics from LRCLib.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    PrecisionPrimaryButton(label = "Fetch via LRCLib", onClick = onFetchOnline)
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
                        Text(
                            text = lyricsState.sourceLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        )
                        HorizontalDivider(color = hairline)
                    }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        itemsIndexed(lyricsState.lines) { idx, line ->
                            val isActive = idx == activeIndex
                            Text(
                                text = line.text,
                                style = if (isActive) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Light,
                                color = if (isActive) primaryText else mutedText.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSeekTo(line.timestampMs) }
                                    .padding(vertical = 4.dp),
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
    val accent = MaterialTheme.colorScheme.primary
    val primaryText = MaterialTheme.colorScheme.onSurface
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, hairline),
    ) {
        Text(
            text = "UP NEXT (${queue.size})",
            style = MaterialTheme.typography.labelLarge,
            color = primaryText,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        )
        HorizontalDivider(color = hairline)
        LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
            itemsIndexed(queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, item ->
                val isCurrent = idx == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isCurrent) accent.copy(alpha = 0.10f) else Color.Transparent)
                        .clickable { onJumpTo(idx) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArt(item.artUri, contentDescription = null, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isCurrent) accent else primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            item.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!isCurrent) {
                        IconButton(onClick = { onRemove(idx) }) {
                            Icon(painterResource(Lucide.X), contentDescription = "Remove from queue", tint = mutedText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                HorizontalDivider(color = hairline)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
