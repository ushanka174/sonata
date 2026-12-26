package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.EqUiState
import com.example.data.model.ListeningStats
import com.example.ui.components.TeslaHairline
import com.example.ui.components.TeslaIcon
import com.example.ui.components.TeslaIconButton
import com.example.ui.components.TeslaSegmentedBar
import com.example.ui.components.TeslaTopBar
import com.example.ui.theme.SonataUI

enum class StudioSubTab { EQUALIZER, STATS }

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
    onCommitEq: () -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onCommitPlaybackSpeed: () -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onCommitCrossfade: () -> Unit,
    onClearStats: () -> Unit,
    onBack: () -> Unit,
    initialSubTab: StudioSubTab = StudioSubTab.EQUALIZER,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val colors = SonataUI.colors
    var activeSubTab by remember { mutableStateOf(initialSubTab) }

    LaunchedEffect(initialSubTab) {
        activeSubTab = initialSubTab
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        TeslaTopBar(
            title = "Sound Studio",
            navigationContent = {
                TeslaIconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("studio_back_button"),
                ) {
                    TeslaIcon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(22.dp))
                }
            },
        )

        TeslaSegmentedBar(
            options = listOf("Equalizer", "Statistics"),
            selectedIndex = StudioSubTab.entries.indexOf(activeSubTab),
            onSelect = { idx -> activeSubTab = StudioSubTab.entries[idx] },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        TeslaHairline()

        AnimatedContent(
            targetState = activeSubTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "studio_subtab_content",
            modifier = Modifier.weight(1f),
        ) { tab ->
            when (tab) {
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
                    onCommitEq = onCommitEq,
                    onPlaybackSpeedChange = onPlaybackSpeedChange,
                    onCommitPlaybackSpeed = onCommitPlaybackSpeed,
                    onCrossfadeChange = onCrossfadeChange,
                    onCommitCrossfade = onCommitCrossfade,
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
