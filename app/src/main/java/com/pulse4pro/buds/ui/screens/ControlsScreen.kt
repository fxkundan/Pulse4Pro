package com.pulse4pro.buds.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Earbuds
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse4pro.buds.model.BudsUiState
import com.pulse4pro.buds.model.FitStatus
import com.pulse4pro.buds.model.GestureAction
import com.pulse4pro.buds.model.NoiseControlMode
import com.pulse4pro.buds.ui.BudsViewModel
import com.pulse4pro.buds.ui.components.GlassCard
import com.pulse4pro.buds.ui.components.SectionHeader
import com.pulse4pro.buds.ui.components.SettingToggleRow
import com.pulse4pro.buds.ui.theme.ObsidianTokens

@Composable
fun ControlsScreen(
    state: BudsUiState,
    viewModel: BudsViewModel
) {
    val holdOptions = listOf(
        GestureAction.NOISE_CONTROL,
        GestureAction.VOICE_ASSISTANT,
        GestureAction.VOLUME,
        GestureAction.SPOTIFY_PLAY
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Blade & Fit",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ObsidianTokens.TextPrimary
                )
                Text(
                    text = "Pinch, swipe, head gestures & acoustic seal test",
                    style = MaterialTheme.typography.labelSmall,
                    color = ObsidianTokens.WarmAmber
                )
            }
        }

        // Ear-Tip Fit Test Card
        item {
            GlassCard(
                borderColor = ObsidianTokens.Emerald.copy(alpha = 0.35f)
            ) {
                SectionHeader(
                    title = "Ear-Tip Fit Test",
                    subtitle = "Sweeps low-end seal tone on both earbuds (SPP 0x9D)"
                )
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FitBadge(
                        ear = "LEFT BUD",
                        status = state.leftFitStatus,
                        modifier = Modifier.weight(1f)
                    )
                    FitBadge(
                        ear = "RIGHT BUD",
                        status = state.rightFitStatus,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (state.fitTestRunning) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { state.fitTestProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = ObsidianTokens.Emerald,
                        trackColor = ObsidianTokens.Background
                    )
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = viewModel::runFitTest,
                    enabled = !state.fitTestRunning,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianTokens.Emerald,
                        contentColor = ObsidianTokens.Background
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Earbuds,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (state.fitTestRunning) "Measuring Acoustic Seal..." else "Start Fit Test",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Blade Pinch & Hold mapping
        item {
            GlassCard {
                SectionHeader(
                    title = "Pinch & Hold Actions",
                    subtitle = "Assign independent actions for Left and Right blades"
                )
                Spacer(Modifier.height(12.dp))

                Text("Left Blade", style = MaterialTheme.typography.labelMedium, color = ObsidianTokens.IceCyan)
                Spacer(Modifier.height(6.dp))
                ActionChipRow(
                    options = holdOptions,
                    selected = state.leftHoldAction,
                    onSelect = { viewModel.setHoldActions(it, state.rightHoldAction) }
                )

                Spacer(Modifier.height(14.dp))
                Text("Right Blade", style = MaterialTheme.typography.labelMedium, color = ObsidianTokens.WarmAmber)
                Spacer(Modifier.height(6.dp))
                ActionChipRow(
                    options = holdOptions,
                    selected = state.rightHoldAction,
                    onSelect = { viewModel.setHoldActions(state.leftHoldAction, it) }
                )

                Spacer(Modifier.height(14.dp))
                Text("Noise Cycle Modes", style = MaterialTheme.typography.labelMedium, color = ObsidianTokens.TextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CycleChip("ANC", state.cycleAnc, ObsidianTokens.IceCyan, Modifier.weight(1f)) {
                        viewModel.toggleCycleMode(NoiseControlMode.ANC)
                    }
                    CycleChip("Adapt", state.cycleAdaptive, ObsidianTokens.Violet, Modifier.weight(1f)) {
                        viewModel.toggleCycleMode(NoiseControlMode.ADAPTIVE)
                    }
                    CycleChip("Amb", state.cycleAmbient, ObsidianTokens.WarmAmber, Modifier.weight(1f)) {
                        viewModel.toggleCycleMode(NoiseControlMode.AMBIENT)
                    }
                    CycleChip("Off", state.cycleOff, ObsidianTokens.TextSecondary, Modifier.weight(1f)) {
                        viewModel.toggleCycleMode(NoiseControlMode.OFF)
                    }
                }
            }
        }

        // Gestures & smart sensing
        item {
            GlassCard {
                SectionHeader(title = "Gestures & Voice")
                Spacer(Modifier.height(6.dp))
                SettingToggleRow(
                    icon = Icons.Rounded.SwipeVertical,
                    title = "Blade Swipe Volume",
                    subtitle = "Slide up or down along the stem",
                    checked = state.bladeSwipeVolume,
                    accent = ObsidianTokens.IceCyan,
                    onCheckedChange = viewModel::setBladeSwipeVolume
                )
                SettingToggleRow(
                    icon = Icons.Rounded.Face,
                    title = "Head Gestures",
                    subtitle = "Nod to answer calls · Shake to decline",
                    checked = state.headGesturesEnabled,
                    accent = ObsidianTokens.Violet,
                    onCheckedChange = viewModel::setHeadGestures
                )
                SettingToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Siren Detect",
                    subtitle = "Blend ambient sound for alarms & traffic",
                    checked = state.sirenDetectEnabled,
                    accent = ObsidianTokens.WarmAmber,
                    onCheckedChange = viewModel::setSirenDetect
                )
                SettingToggleRow(
                    icon = Icons.Rounded.Call,
                    title = "Ambient Sound During Calls",
                    subtitle = "Hear your own voice naturally (Sidetone)",
                    checked = state.sideToneEnabled,
                    accent = ObsidianTokens.Emerald,
                    onCheckedChange = viewModel::setSideTone
                )
                SettingToggleRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "Noise Control with One Bud",
                    subtitle = "Allow ANC/Ambient while wearing a single bud",
                    checked = state.noiseControlOneEar,
                    accent = ObsidianTokens.IceCyan,
                    onCheckedChange = viewModel::setNoiseControlOneEar
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Voice Detect return timer",
                        style = MaterialTheme.typography.labelMedium,
                        color = ObsidianTokens.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 15).forEach { sec ->
                            val selected = state.voiceDetectTimeoutSec == sec
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) ObsidianTokens.WarmAmberDim else ObsidianTokens.Background)
                                    .border(
                                        1.dp,
                                        if (selected) ObsidianTokens.WarmAmber else ObsidianTokens.Hairline,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { viewModel.setVoiceDetectTimeout(sec) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${sec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ObsidianTokens.WarmAmber else ObsidianTokens.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FitBadge(ear: String, status: FitStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        FitStatus.GOOD -> ObsidianTokens.Emerald
        FitStatus.LOOSE -> ObsidianTokens.WarmAmber
        FitStatus.FAILED -> ObsidianTokens.Coral
        FitStatus.NOT_TESTED -> ObsidianTokens.TextMuted
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(text = ear, style = MaterialTheme.typography.labelSmall, color = ObsidianTokens.TextMuted)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.titleMedium,
                color = color
            )
        }
    }
}

@Composable
private fun ActionChipRow(
    options: List<GestureAction>,
    selected: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { action ->
                    val isSelected = action == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) ObsidianTokens.SurfaceActive else ObsidianTokens.Background)
                            .border(
                                1.dp,
                                if (isSelected) ObsidianTokens.IceCyan else ObsidianTokens.Hairline,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(action) }
                            .padding(vertical = 10.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) ObsidianTokens.TextPrimary else ObsidianTokens.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleChip(
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) accent.copy(alpha = 0.18f) else ObsidianTokens.Background)
            .border(1.dp, if (active) accent else ObsidianTokens.Hairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) accent else ObsidianTokens.TextMuted
        )
    }
}
