package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueOnDark
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnDarkSoft
import com.example.ui.theme.SonataMotion
import com.example.ui.theme.StripeBlueDark
import com.example.ui.theme.StripeBlueLight
import com.example.ui.theme.StripeRed
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceDarkElevated
import com.example.ui.theme.SurfaceDarkHighest
import com.example.ui.theme.pressScale

@Composable
fun TricolorStripeDivider(
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
) {
    Row(modifier = modifier.fillMaxWidth().height(height)) {
        Box(modifier = Modifier.weight(1f).height(height).background(StripeBlueLight))
        Box(modifier = Modifier.weight(1f).height(height).background(StripeBlueDark))
        Box(modifier = Modifier.weight(1f).height(height).background(StripeRed))
    }
}

@Composable
fun PrecisionPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RectangleShape,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandBlue,
            contentColor = Color.White,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, pressedScale = 0.96f),
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.0.sp,
                fontSize = 13.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun PrecisionSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val borderColor = if (onDark) OnDark.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
    val contentColor = if (onDark) OnDark else MaterialTheme.colorScheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RectangleShape,
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (onDark) Color.Transparent else MaterialTheme.colorScheme.background,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, pressedScale = 0.96f),
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.0.sp,
                fontSize = 13.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun PrecisionTextLink(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, letterSpacing = 1.4.sp),
            color = color,
        )
        Spacer(Modifier.width(2.dp))
        Icon(
            painter = painterResource(Lucide.ChevronRight),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
fun AlbumArt(
    artUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    shape: Shape = RectangleShape,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_album_placeholder_1798161501587)
    } else null
    val sizedModifier = if (size != null) modifier.size(size) else modifier

    AsyncImage(
        model = artUri ?: R.drawable.img_album_placeholder_1798161501587,
        contentDescription = contentDescription,
        placeholder = previewPainter ?: painterResource(R.drawable.img_album_placeholder_1798161501587),
        error = painterResource(R.drawable.img_album_placeholder_1798161501587),
        contentScale = ContentScale.Crop,
        modifier = sizedModifier.background(MaterialTheme.colorScheme.surfaceContainer),
    )
}

@Composable
fun LiveEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val infinite = rememberInfiniteTransition(label = "eq_bars")
    val ease = androidx.compose.animation.core.FastOutSlowInEasing
    val raw1 by infinite.animateFloat(
        initialValue = 0.22f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(460, easing = ease), RepeatMode.Reverse),
        label = "b1",
    )
    val raw2 by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(tween(580, easing = ease), RepeatMode.Reverse),
        label = "b2",
    )
    val raw3 by infinite.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(400, easing = ease), RepeatMode.Reverse),
        label = "b3",
    )
    val amplitude by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = SonataMotion.smoothSpring(),
        label = "eq_amp",
    )

    val rest = listOf(0.24f, 0.44f, 0.28f)
    val active = listOf(raw1, raw2, raw3)

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        active.indices.forEach { i ->
            val frac = rest[i] + (active[i] - rest[i]) * amplitude
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((14f * frac).dp)
                    .background(color),
            )
        }
    }
}

@Composable
fun FormatBadge(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionLabel != null && onAction != null) {
            PrecisionTextLink(
                label = actionLabel,
                onClick = onAction,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * Calm, uncluttered track row: artwork + title + single clean subtitle + trailing menu icon.
 * Supports multi-selection mode (via long-press or Select button) with crisp rectangular checkboxes.
 */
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
    val primaryColor = MaterialTheme.colorScheme.primary
    val targetBg = when {
        selectionMode && isSelected -> primaryColor.copy(alpha = 0.10f)
        isCurrent && !selectionMode -> MaterialTheme.colorScheme.surfaceContainer
        else -> Color.Transparent
    }
    val rowBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(SonataMotion.DurationFast, easing = SonataMotion.EaseOut),
        label = "row_bg",
    )
    val targetTitleColor = when {
        selectionMode && isSelected -> primaryColor
        isCurrent && !selectionMode -> primaryColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    val titleColor by animateColorAsState(
        targetValue = targetTitleColor,
        animationSpec = tween(SonataMotion.DurationFast, easing = SonataMotion.EaseOut),
        label = "row_title_color",
    )
    val dividerStart by animateDpAsState(
        targetValue = if (selectionMode) 60.dp else 88.dp,
        animationSpec = SonataMotion.snappySpring(),
        label = "divider_inset",
    )
    val endPad by animateDpAsState(
        targetValue = if (selectionMode) 24.dp else 12.dp,
        animationSpec = SonataMotion.snappySpring(),
        label = "row_end_pad",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(start = 24.dp, end = endPad, top = 12.dp, bottom = 12.dp)
                .testTag("track_row_${track.id}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = selectionMode,
                enter = fadeIn(tween(150)) + expandHorizontally(SonataMotion.snappySpring()),
                exit = fadeOut(tween(120)) + shrinkHorizontally(SonataMotion.snappySpring()),
            ) {
                val boxBg by animateColorAsState(
                    targetValue = if (isSelected) BrandBlue else Color.Transparent,
                    animationSpec = tween(140),
                    label = "check_bg",
                )
                val boxBorder by animateColorAsState(
                    targetValue = if (isSelected) BrandBlue else MaterialTheme.colorScheme.outline,
                    animationSpec = tween(140),
                    label = "check_border",
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(boxBg)
                            .border(width = 1.5.dp, color = boxBorder),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isSelected,
                            enter = scaleIn(SonataMotion.snappySpring(), initialScale = 0.4f) + fadeIn(tween(100)),
                            exit = scaleOut(tween(90), targetScale = 0.4f) + fadeOut(tween(90)),
                        ) {
                            Icon(
                                painter = painterResource(Lucide.Check),
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                }
            }

            Box(contentAlignment = Alignment.Center) {
                AlbumArt(
                    artUri = track.artUri,
                    contentDescription = stringResource(R.string.cd_album_art),
                    size = 48.dp,
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = isCurrent && !selectionMode,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140)),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color(0xFF1A2129).copy(alpha = 0.60f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        LiveEqualizerBars(isPlaying = isPlaying, color = Color.White)
                    }
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${track.artist} · ${formatDuration(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedVisibility(
                visible = !selectionMode,
                enter = fadeIn(tween(140)) + expandHorizontally(),
                exit = fadeOut(tween(100)) + shrinkHorizontally(),
            ) {
                IconButton(onClick = onMoreClick) {
                    Icon(
                        painter = painterResource(Lucide.EllipsisVertical),
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            thickness = 1.dp,
            modifier = Modifier.padding(start = dividerStart, end = 24.dp),
        )
    }
}

/**
 * Sharp dark-navy BMW mini-player docked directly above the bottom navigation rail,
 * aligned strictly to the 24.dp horizontal grid with a flat 2.dp blue progress line.
 */
@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    progress: Float,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = SonataMotion.smoothSpring(),
        label = "mini_progress",
    )
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barBg = if (isDark) SurfaceDarkElevated else MaterialTheme.colorScheme.surfaceContainerLow
    val trackBg = if (isDark) SurfaceDarkHighest else MaterialTheme.colorScheme.outlineVariant
    val accentColor = if (isDark) BrandBlueOnDark else MaterialTheme.colorScheme.primary
    val titleColor = if (isDark) OnDark else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (isDark) OnDarkSoft else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barBg)
            .clickable {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onOpenNowPlaying()
            }
            .testTag("mini_player_bar"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(trackBg),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(smoothProgress)
                    .height(2.dp)
                    .background(accentColor),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(start = 24.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = track,
                transitionSpec = {
                    (fadeIn(tween(180, easing = SonataMotion.EaseOut)) +
                        slideInVertically(SonataMotion.sheetSpring()) { it / 3 }) togetherWith
                        (fadeOut(tween(110)) +
                            slideOutVertically(tween(110)) { -it / 3 })
                },
                label = "mini_track_info",
                modifier = Modifier.weight(1f),
            ) { shown ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArt(
                        artUri = shown.artUri,
                        contentDescription = stringResource(R.string.cd_album_art),
                        size = 40.dp,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shown.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = shown.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onTogglePlayPause()
                },
                modifier = Modifier.testTag("mini_player_play_pause"),
            ) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = { SonataMotion.iconTransition() },
                    label = "mini_play_icon",
                ) { playing ->
                    Icon(
                        painter = painterResource(if (playing) Lucide.Pause else Lucide.Play),
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = accentColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onNext()
                },
                modifier = Modifier.testTag("mini_player_next"),
            ) {
                Icon(
                    painter = painterResource(Lucide.SkipForward),
                    contentDescription = stringResource(R.string.cd_next_track),
                    tint = titleColor,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
