package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EqUiState
import com.example.data.model.ListeningStats
import com.example.ui.components.Lucide
import com.example.ui.theme.SonataMotion
import com.example.ui.theme.SonataMotion.subTabTransition

private enum class StudioSubTab { EQUALIZER, STATS }

@Composable
fun StudioScreen(
    eqState: EqUiState,
    effectiveBands: List<Float>,
    playbackSpeed: Float,
    crossfadeSeconds: Int,
    stats: ListeningStats,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onSelectHeadphoneProfile: (String) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onVirtualizerChange: (Float) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onClearStats: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val haptics = LocalHapticFeedback.current
    var activeSubTab by remember { mutableStateOf(StudioSubTab.EQUALIZER) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Sharp 2-tab Studio bar with back button anchored at the left keyline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(start = 12.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("studio_back_button"),
            ) {
                Icon(
                    painter = painterResource(Lucide.ArrowLeft),
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalAlignment = Alignment.Bottom,
            ) {
                StudioSubTab.entries.forEach { tab ->
                    val selected = activeSubTab == tab
                    val textColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = SonataMotion.microSpring(),
                        label = "studio_tab_color",
                    )
                    val lineFraction by animateFloatAsState(
                        targetValue = if (selected) 1f else 0f,
                        animationSpec = SonataMotion.snappySpring(),
                        label = "studio_tab_line",
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(interactionSource = interactionSource, indication = null) {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeSubTab = tab
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (tab == StudioSubTab.EQUALIZER) "EQUALIZER" else "STATISTICS",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = textColor,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(lineFraction)
                                .height(2.5.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        AnimatedContent(
            targetState = activeSubTab.ordinal,
            transitionSpec = { subTabTransition() },
            label = "studio_subtab_content",
            modifier = Modifier.weight(1f),
        ) { ordinal ->
            when (StudioSubTab.entries[ordinal]) {
                StudioSubTab.EQUALIZER -> EqualizerScreen(
                    eqState = eqState,
                    effectiveBands = effectiveBands,
                    playbackSpeed = playbackSpeed,
                    crossfadeSeconds = crossfadeSeconds,
                    onToggleEnabled = onToggleEqEnabled,
                    onSelectPreset = onSelectPreset,
                    onSelectHeadphoneProfile = onSelectHeadphoneProfile,
                    onBandChange = onBandChange,
                    onBassBoostChange = onBassBoostChange,
                    onVirtualizerChange = onVirtualizerChange,
                    onPlaybackSpeedChange = onPlaybackSpeedChange,
                    onCrossfadeChange = onCrossfadeChange,
                    modifier = Modifier.fillMaxSize(),
                )

                StudioSubTab.STATS -> StatsScreen(
                    stats = stats,
                    onClearStats = onClearStats,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
