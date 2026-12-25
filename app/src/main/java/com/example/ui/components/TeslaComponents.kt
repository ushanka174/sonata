package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import com.example.ui.theme.SonataUI
import com.example.ui.theme.TeslaMotion
import kotlin.math.roundToInt

/**
 * Pure Jetpack Compose Foundation icon renderer using existing vector assets
 * without any Material UI button/theme chrome.
 */
@Composable
fun TeslaIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = SonataUI.colors.iconActive,
) {
    Image(
        imageVector = imageVector,
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier,
    )
}

@Composable
fun TeslaText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = SonataUI.type.body,
    color: Color = style.color,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    fontWeight: FontWeight? = null,
) {
    val resolved = style.copy(
        color = if (color == Color.Unspecified) SonataUI.colors.textPrimary else color,
        fontWeight = fontWeight ?: style.fontWeight,
        textAlign = textAlign ?: style.textAlign,
    )
    BasicText(
        text = text,
        style = resolved,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier,
    )
}

@Composable
fun TeslaHairline(
    modifier: Modifier = Modifier,
    color: Color = SonataUI.colors.divider,
    horizontalPadding: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(0.8.dp)
            .background(color),
    )
}

@Composable
fun TeslaStatusDot(
    color: Color,
    size: Dp = 6.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun TeslaIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    activeColor: Color = SonataUI.colors.accentBlue,
    filled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current
    val bg by animateColorAsState(
        targetValue = when {
            active && filled -> activeColor
            filled -> colors.controlFill
            else -> Color.Transparent
        },
        animationSpec = tween(160),
        label = "icon_btn_bg",
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .background(bg)
            .alpha(if (enabled) 1f else 0.36f)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

enum class TeslaButtonVariant { PRIMARY, SECONDARY, SUBTLE, DANGER }

@Composable
fun TeslaActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: TeslaButtonVariant = TeslaButtonVariant.SECONDARY,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(4.dp)

    val bg = when (variant) {
        TeslaButtonVariant.PRIMARY -> colors.accentBlue
        TeslaButtonVariant.SECONDARY -> colors.controlFill
        TeslaButtonVariant.SUBTLE -> Color.Transparent
        TeslaButtonVariant.DANGER -> colors.accentRed
    }
    val fg = when (variant) {
        TeslaButtonVariant.PRIMARY -> Color.White
        TeslaButtonVariant.SECONDARY -> colors.textPrimary
        TeslaButtonVariant.SUBTLE -> colors.textSecondary
        TeslaButtonVariant.DANGER -> Color.White
    }
    val borderMod = if (variant == TeslaButtonVariant.SUBTLE) {
        Modifier.border(0.8.dp, colors.divider, shape)
    } else Modifier

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bg)
            .then(borderMod)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            TeslaIcon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        TeslaText(
            text = label,
            style = SonataUI.type.button,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Signature Tesla quick-control action circle with instant monochrome/accent fill
 * and concise label underneath.
 */
@Composable
fun TeslaQuickControl(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    accentFill: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current

    val circleBg by animateColorAsState(
        targetValue = when {
            active && accentFill -> colors.accentBlue
            active -> colors.controlFillActive
            else -> colors.controlFill
        },
        animationSpec = tween(160),
        label = "quick_ctrl_bg",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            active && accentFill -> Color.White
            active -> colors.onControlActive
            else -> colors.iconActive
        },
        animationSpec = tween(160),
        label = "quick_ctrl_tint",
    )

    Column(
        modifier = modifier
            .sizeIn(minWidth = 56.dp, minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(circleBg),
            contentAlignment = Alignment.Center,
        ) {
            TeslaIcon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        TeslaText(
            text = label,
            style = SonataUI.type.caption,
            color = if (active) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
        )
    }
}

/**
 * Calm borderless Tesla stacked feature row separated by subtle hairlines.
 */
@Composable
fun TeslaListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = SonataUI.colors.iconInactive,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingText: String? = null,
    showChevron: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    titleColor: Color = SonataUI.colors.textPrimary,
    onClick: (() -> Unit)? = null,
) {
    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current
    val clickMod = if (onClick != null) {
        Modifier.clickable(role = Role.Button) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else Modifier

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(clickMod)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (leadingContent != null) {
            leadingContent()
        } else if (leadingIcon != null) {
            TeslaIcon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = leadingTint,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TeslaText(
                text = title,
                style = SonataUI.type.rowTitle,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                TeslaText(
                    text = subtitle,
                    style = SonataUI.type.rowSubtitle,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailingContent != null) {
            trailingContent()
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!trailingText.isNullOrBlank()) {
                    TeslaText(
                        text = trailingText,
                        style = SonataUI.type.mono,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
                if (showChevron) {
                    TeslaIcon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TeslaToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accentBlue else colors.controlFill,
        animationSpec = tween(160),
        label = "toggle_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 700f),
        label = "toggle_thumb",
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 52.dp, minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

@Composable
fun TeslaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    activeColor: Color = SonataUI.colors.textPrimary,
    trackColor: Color = SonataUI.colors.divider,
    showThumb: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }

    val fraction = if (valueRange.endInclusive > valueRange.start) {
        ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    } else 0f

    val thumbRadiusDp by animateDpAsState(
        targetValue = when {
            !showThumb -> 0.dp
            isDragging -> 8.dp
            else -> 5.5.dp
        },
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 750f),
        label = "slider_thumb_r",
    )

    fun mapXToValue(x: Float): Float {
        val f = (x / widthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        return valueRange.start + f * (valueRange.endInclusive - valueRange.start)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onValueChange(mapXToValue(offset.x))
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        onValueChange(mapXToValue(offset.x))
                    },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onValueChange(mapXToValue(change.position.x))
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
        ) {
            val cy = size.height / 2f
            val trackH = 3.dp.toPx()
            val radius = thumbRadiusDp.toPx()
            val activeX = (fraction * size.width).coerceIn(0f, size.width)

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
            )
            if (activeX > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(activeX, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                )
            }
            if (showThumb && radius > 0f) {
                drawCircle(
                    color = activeColor,
                    radius = radius,
                    center = Offset(activeX.coerceIn(radius, (size.width - radius).coerceAtLeast(radius)), cy),
                )
            }
        }
    }
}

@Composable
fun TeslaProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
    activeColor: Color = SonataUI.colors.accentGreen,
    trackColor: Color = SonataUI.colors.divider,
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(120),
        label = "tesla_progress",
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        drawRect(color = trackColor)
        if (animProgress > 0f) {
            drawRect(
                color = activeColor,
                size = Size(size.width * animProgress, size.height),
            )
        }
    }
}

/**
 * Flat monochrome segmented selector with a sliding active pill (Tesla Vehicle/Climate/Theme style).
 */
@Composable
fun TeslaSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    optionTestTag: ((Int) -> String)? = null,
) {
    val colors = SonataUI.colors
    val haptics = LocalHapticFeedback.current
    val count = options.size.coerceAtLeast(1)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(colors.surface)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / count
        val indicatorX by animateDpAsState(
            targetValue = segmentWidth * selectedIndex.coerceIn(0, count - 1),
            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.88f, stiffness = 680f),
            label = "seg_indicator_x",
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorX)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(if (colors.isDark) colors.surfaceElevated else Color.White)
                .border(0.6.dp, colors.divider, RoundedCornerShape(4.dp)),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .semantics {
                            role = Role.RadioButton
                            contentDescription = label
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        }
                        .let { mod ->
                            val tag = optionTestTag?.invoke(idx)
                            if (tag != null) mod.testTagCompat(tag) else mod
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    TeslaText(
                        text = label,
                        style = SonataUI.type.button,
                        color = if (active) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun Modifier.testTagCompat(tag: String): Modifier = this.testTag(tag)

@Composable
fun TeslaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
) {
    val colors = SonataUI.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!label.isNullOrBlank()) {
            TeslaText(
                text = label,
                style = SonataUI.type.label,
                color = colors.textSecondary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colors.surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (leadingContent != null) leadingContent()
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    TeslaText(
                        text = placeholder,
                        style = SonataUI.type.body,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    textStyle = SonataUI.type.body.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accentBlue),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (trailingContent != null) trailingContent()
        }
    }
}

@Composable
fun TeslaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationContent: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = SonataUI.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigationContent != null) {
            navigationContent()
            Spacer(Modifier.width(4.dp))
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            TeslaText(
                text = title,
                style = SonataUI.type.screenTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                TeslaText(
                    text = subtitle,
                    style = SonataUI.type.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (actions != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                actions()
            }
        }
    }
}

@Composable
fun TeslaDialogOverlay(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val colors = SonataUI.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .border(0.8.dp, colors.divider, RoundedCornerShape(10.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TeslaText(
                    text = title,
                    style = SonataUI.type.screenTitle,
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    content()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions()
                }
            }
        }
    }
}

/**
 * Thumb-zone bottom sheet overlay with translucent scrim, crisp drag handle,
 * and fast spring animation.
 */
@Composable
fun TeslaSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SonataUI.colors
    var dragY by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(animationSpec = TeslaMotion.fastOffset) { it },
            exit = slideOutVertically(animationSpec = TeslaMotion.fastOffset) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                    .background(colors.surface)
                    .border(
                        width = 0.8.dp,
                        color = colors.divider,
                        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    )
                    .offset { IntOffset(0, dragY.roundToInt().coerceAtLeast(0)) }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { dragY = 0f },
                            onDragEnd = {
                                if (dragY > 120f) onDismiss()
                                dragY = 0f
                            },
                            onDragCancel = { dragY = 0f },
                        ) { _, amount ->
                            dragY = (dragY + amount).coerceAtLeast(0f)
                        }
                    }
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.textMuted.copy(alpha = 0.55f)),
                    )
                }
                content()
            }
        }
    }
}
