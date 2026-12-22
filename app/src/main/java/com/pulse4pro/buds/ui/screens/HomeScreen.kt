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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.NoiseAware
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse4pro.buds.model.BudsUiState
import com.pulse4pro.buds.model.ConnectionMode
import com.pulse4pro.buds.model.EqPresets
import com.pulse4pro.buds.model.NoiseControlMode
import com.pulse4pro.buds.ui.BudsViewModel
import com.pulse4pro.buds.ui.components.BudsHeroStage
import com.pulse4pro.buds.ui.components.GlassCard
import com.pulse4pro.buds.ui.components.SectionHeader
import com.pulse4pro.buds.ui.components.SettingToggleRow
import com.pulse4pro.buds.ui.components.StatusPill
import com.pulse4pro.buds.ui.theme.ObsidianTokens

@Composable
fun HomeScreen(
    state: BudsUiState,
    viewModel: BudsViewModel,
    onOpenDevicePicker: () -> Unit,
    onNavigateToEq: () -> Unit,
    onNavigateToLab: () -> Unit,
    onNavigateToControls: () -> Unit
) {
    val activePresetName = (EqPresets.BUILT_IN + state.customPresets)
        .firstOrNull { it.id == state.activeEqPresetId }?.name ?: "Custom"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.deviceName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = ObsidianTokens.TextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${state.codecLabel} · ${state.sampleRateLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianTokens.IceCyan
                    )
                }
                val (pillLabel, dotColor) = when (state.connectionMode) {
                    ConnectionMode.LIVE_SPP -> "LIVE SPP" to ObsidianTokens.Emerald
                    ConnectionMode.CONNECTING -> "LINKING" to ObsidianTokens.WarmAmber
                    ConnectionMode.DEMO_PREVIEW -> "STUDIO DEMO" to ObsidianTokens.IceCyan
                    ConnectionMode.DISCONNECTED -> "OFFLINE" to ObsidianTokens.Coral
                }
                StatusPill(
                    text = pillLabel,
                    dotColor = dotColor,
                    onClick = onOpenDevicePicker
                )
            }
        }

        // Hero Buds4 Pro visual + batteries
        item {
            GlassCard(
                borderColor = ObsidianTokens.HairlineBright.copy(alpha = 0.7f),
                backgroundBrush = Brush.verticalGradient(
                    listOf(Color(0xFF151A27), ObsidianTokens.BackgroundElevated)
                )
            ) {
                BudsHeroStage(
                    leftBattery = state.leftBattery,
                    rightBattery = state.rightBattery,
                    caseBattery = state.caseBattery,
                    leftCharging = state.leftCharging,
                    rightCharging = state.rightCharging,
                    caseCharging = state.caseCharging,
                    leftPlacement = state.leftPlacement,
                    rightPlacement = state.rightPlacement,
                    noiseMode = state.noiseMode
                )
            }
        }

        // Noise Control cockpit
        item {
            GlassCard {
                SectionHeader(
                    title = "Noise Control",
                    subtitle = state.noiseMode.label
                )
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianTokens.Background)
                        .border(1.dp, ObsidianTokens.Hairline, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NoiseModeButton(
                        label = "Off",
                        icon = Icons.Rounded.NoiseControlOff,
                        selected = state.noiseMode == NoiseControlMode.OFF,
                        accent = ObsidianTokens.TextSecondary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setNoiseMode(NoiseControlMode.OFF) }
                    )
                    NoiseModeButton(
                        label = "ANC",
                        icon = Icons.Rounded.VolumeOff,
                        selected = state.noiseMode == NoiseControlMode.ANC,
                        accent = ObsidianTokens.IceCyan,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setNoiseMode(NoiseControlMode.ANC) }
                    )
                    NoiseModeButton(
                        label = "Adapt",
                        icon = Icons.Rounded.AutoAwesome,
                        selected = state.noiseMode == NoiseControlMode.ADAPTIVE,
                        accent = ObsidianTokens.Violet,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setNoiseMode(NoiseControlMode.ADAPTIVE) }
                    )
                    NoiseModeButton(
                        label = "Amb",
                        icon = Icons.Rounded.Hearing,
                        selected = state.noiseMode == NoiseControlMode.AMBIENT,
                        accent = ObsidianTokens.WarmAmber,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setNoiseMode(NoiseControlMode.AMBIENT) }
                    )
                }

                if (state.noiseMode == NoiseControlMode.ANC || state.noiseMode == NoiseControlMode.ADAPTIVE) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.noiseMode == NoiseControlMode.ADAPTIVE) "Adaptive ceiling" else "ANC cancellation depth",
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianTokens.TextSecondary
                        )
                        Text(
                            text = "Level ${state.ancStrength + 1} / 5",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.noiseMode == NoiseControlMode.ADAPTIVE) ObsidianTokens.Violet else ObsidianTokens.IceCyan
                        )
                    }
                    Slider(
                        value = state.ancStrength.toFloat(),
                        onValueChange = { viewModel.setAncStrength(it.toInt()) },
                        valueRange = 0f..4f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = if (state.noiseMode == NoiseControlMode.ADAPTIVE) ObsidianTokens.Violet else ObsidianTokens.IceCyan,
                            activeTrackColor = if (state.noiseMode == NoiseControlMode.ADAPTIVE) ObsidianTokens.Violet else ObsidianTokens.IceCyan,
                            inactiveTrackColor = ObsidianTokens.SurfaceActive
                        )
                    )
                }

                if (state.noiseMode == NoiseControlMode.AMBIENT) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ambient pass-through volume",
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianTokens.TextSecondary
                        )
                        Text(
                            text = "Level ${state.ambientVolume + 1} / 5",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianTokens.WarmAmber
                        )
                    }
                    Slider(
                        value = state.ambientVolume.toFloat(),
                        onValueChange = { viewModel.setAmbientVolume(it.toInt()) },
                        valueRange = 0f..4f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = ObsidianTokens.WarmAmber,
                            activeTrackColor = ObsidianTokens.WarmAmber,
                            inactiveTrackColor = ObsidianTokens.SurfaceActive
                        )
                    )
                    SettingToggleRow(
                        icon = Icons.Rounded.NoiseAware,
                        title = "Extra High Ambient",
                        subtitle = "Amplify soft distant voices",
                        checked = state.extraHighAmbient,
                        accent = ObsidianTokens.WarmAmber,
                        onCheckedChange = viewModel::setExtraHighAmbient
                    )
                }
            }
        }

        // Quick jump tiles (EQ, Find, Fit Test)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.GraphicEq,
                    title = "9-Band EQ",
                    subtitle = if (state.eqBypassed) "Bypassed" else activePresetName,
                    accent = ObsidianTokens.IceCyan,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToEq
                )
                QuickActionTile(
                    icon = Icons.Rounded.MyLocation,
                    title = "Find Buds",
                    subtitle = if (state.findMyBudsActive) "Ringing..." else "Radar & mute",
                    accent = if (state.findMyBudsActive) ObsidianTokens.Coral else ObsidianTokens.WarmAmber,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToLab
                )
            }
        }

        // Immersive audio & intelligence toggles
        item {
            GlassCard {
                SectionHeader(title = "Audio & Intelligence")
                Spacer(Modifier.height(6.dp))
                SettingToggleRow(
                    icon = Icons.Rounded.SpatialAudio,
                    title = "360 Spatial Audio",
                    subtitle = "Wide Dolby-style soundstage",
                    checked = state.spatialAudioEnabled,
                    accent = ObsidianTokens.IceCyan,
                    onCheckedChange = viewModel::setSpatialAudio
                )
                SettingToggleRow(
                    icon = Icons.Rounded.SurroundSound,
                    title = "Head Tracking",
                    subtitle = "Anchor audio direction as you turn",
                    checked = state.headTrackingEnabled,
                    accent = ObsidianTokens.Violet,
                    onCheckedChange = viewModel::setHeadTracking
                )
                SettingToggleRow(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = "Voice Detect 2.0",
                    subtitle = "Auto-duck media & switch to Ambient",
                    checked = state.voiceDetectEnabled,
                    accent = ObsidianTokens.WarmAmber,
                    onCheckedChange = viewModel::setVoiceDetect
                )
                SettingToggleRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "Lock Blade Touches",
                    subtitle = "Prevent accidental pinches or swipes",
                    checked = state.touchLocked,
                    accent = ObsidianTokens.Coral,
                    onCheckedChange = viewModel::setTouchLocked
                )
            }
        }

        // Quick Fit summary card
        item {
            GlassCard(
                modifier = Modifier.clickable(onClick = onNavigateToControls)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Ear-Tip Seal",
                            style = MaterialTheme.typography.titleMedium,
                            color = ObsidianTokens.TextPrimary
                        )
                        Text(
                            text = "L: ${state.leftFitStatus.label}  ·  R: ${state.rightFitStatus.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ObsidianTokens.Emerald
                        )
                    }
                    StatusPill(
                        text = "RETEST",
                        dotColor = ObsidianTokens.Emerald,
                        onClick = onNavigateToControls
                    )
                }
            }
        }
    }
}

@Composable
private fun NoiseModeButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accent else ObsidianTokens.TextSecondary,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) ObsidianTokens.TextPrimary else ObsidianTokens.TextSecondary
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianTokens.SurfaceCard)
            .border(1.dp, ObsidianTokens.Hairline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ObsidianTokens.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianTokens.TextSecondary
            )
        }
    }
}
