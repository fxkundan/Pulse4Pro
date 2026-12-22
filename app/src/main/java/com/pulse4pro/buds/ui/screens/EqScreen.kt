package com.pulse4pro.buds.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse4pro.buds.model.BudsUiState
import com.pulse4pro.buds.model.EqEngineMode
import com.pulse4pro.buds.model.EqPresets
import com.pulse4pro.buds.model.HwEqPreset
import com.pulse4pro.buds.ui.BudsViewModel
import com.pulse4pro.buds.ui.components.EqCurveEditor
import com.pulse4pro.buds.ui.components.GlassCard
import com.pulse4pro.buds.ui.components.SectionHeader
import com.pulse4pro.buds.ui.components.SettingToggleRow
import com.pulse4pro.buds.ui.components.StatusPill
import com.pulse4pro.buds.ui.theme.ObsidianTokens

@Composable
fun EqScreen(
    state: BudsUiState,
    viewModel: BudsViewModel
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Studio EQ",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ObsidianTokens.TextPrimary
                    )
                    Text(
                        text = if (state.eqEngineMode == EqEngineMode.STUDIO_DSP) {
                            "${state.dspBackendLabel} · Auto-headroom ${"%.1f".format(state.preampDb)} dB"
                        } else {
                            "On-Buds Hardware EQ (Phone DSP flat)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianTokens.IceCyan
                    )
                }
                StatusPill(
                    text = if (state.eqBypassed) "BYPASSED" else "A/B ON",
                    dotColor = if (state.eqBypassed) ObsidianTokens.WarmAmber else ObsidianTokens.Emerald,
                    onClick = { viewModel.setEqBypassed(!state.eqBypassed) }
                )
            }
        }

        // Engine switcher: Studio 9-Band DSP vs Buds Hardware Presets
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianTokens.BackgroundElevated)
                    .border(1.dp, ObsidianTokens.Hairline, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EqEngineMode.entries.forEach { mode ->
                    val selected = state.eqEngineMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) ObsidianTokens.SurfaceActive else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) ObsidianTokens.IceCyan.copy(alpha = 0.45f) else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.setEqEngineMode(mode) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) ObsidianTokens.TextPrimary else ObsidianTokens.TextSecondary
                        )
                    }
                }
            }
        }

        if (state.eqEngineMode == EqEngineMode.STUDIO_DSP) {
            // Interactive 9-Band Bézier curve editor
            item {
                EqCurveEditor(
                    bandsDb = state.eqBandsDb,
                    bypassed = state.eqBypassed,
                    onBandChange = viewModel::setEqBand
                )
            }

            // Action strip: A/B Bypass, Save Preset, Flatten
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactActionButton(
                        icon = Icons.Rounded.CompareArrows,
                        label = if (state.eqBypassed) "Enable EQ" else "Bypass A/B",
                        active = state.eqBypassed,
                        accent = ObsidianTokens.WarmAmber,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setEqBypassed(!state.eqBypassed) }
                    )
                    CompactActionButton(
                        icon = Icons.Rounded.BookmarkAdd,
                        label = "Save",
                        active = false,
                        accent = ObsidianTokens.IceCyan,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            presetNameInput = ""
                            showSaveDialog = true
                        }
                    )
                    CompactActionButton(
                        icon = Icons.Rounded.Refresh,
                        label = "Flat",
                        active = false,
                        accent = ObsidianTokens.TextSecondary,
                        modifier = Modifier.weight(1f),
                        onClick = viewModel::resetEqFlat
                    )
                }
            }

            // Audiophile Presets + Custom Saved Presets
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Presets",
                        subtitle = "Curated for the 11mm woofer + 5.5mm planar tweeter"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allPresets = EqPresets.BUILT_IN + state.customPresets
                        allPresets.forEach { preset ->
                            val selected = preset.id == state.activeEqPresetId && !state.eqBypassed
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) ObsidianTokens.IceCyanDim else ObsidianTokens.SurfaceCard
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) ObsidianTokens.IceCyan.copy(alpha = 0.7f) else ObsidianTokens.Hairline,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { viewModel.selectEqPreset(preset) }
                                    .padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Column {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) ObsidianTokens.IceCyan else ObsidianTokens.TextPrimary
                                    )
                                    Text(
                                        text = preset.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianTokens.TextMuted
                                    )
                                }
                                if (preset.isCustom) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Delete preset",
                                        tint = ObsidianTokens.TextMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { viewModel.deleteCustomPreset(preset.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Analog-style Shaping Rack
            item {
                GlassCard {
                    SectionHeader(
                        title = "Soundstage & Dynamics",
                        subtitle = "Pre-amp headroom prevents clipping on heavy bass boosts"
                    )
                    Spacer(Modifier.height(14.dp))

                    RackSlider(
                        label = "Sub-Bass Punch",
                        valueText = "${(state.bassBoostAmount * 100).toInt()}%",
                        value = state.bassBoostAmount,
                        accent = ObsidianTokens.WarmAmber,
                        onValueChange = viewModel::setBassBoost
                    )
                    Spacer(Modifier.height(10.dp))

                    RackSlider(
                        label = "Spatial Width",
                        valueText = "${(state.spatialWidthAmount * 100).toInt()}%",
                        value = state.spatialWidthAmount,
                        accent = ObsidianTokens.Violet,
                        onValueChange = viewModel::setSpatialWidth
                    )
                    Spacer(Modifier.height(10.dp))

                    // L/R Balance
                    val balText = when {
                        state.stereoBalance < -0.04f -> "L ${(-state.stereoBalance * 100).toInt()}%"
                        state.stereoBalance > 0.04f -> "R ${(state.stereoBalance * 100).toInt()}%"
                        else -> "Center"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "L / R Balance",
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianTokens.TextSecondary
                        )
                        Text(
                            text = balText,
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianTokens.IceCyan
                        )
                    }
                    Slider(
                        value = state.stereoBalance,
                        onValueChange = viewModel::setStereoBalance,
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = ObsidianTokens.IceCyan,
                            activeTrackColor = ObsidianTokens.IceCyan,
                            inactiveTrackColor = ObsidianTokens.SurfaceActive
                        )
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.Shield,
                        title = "Auto-Headroom Limiter",
                        subtitle = "Applies ${"%.1f".format(state.preampDb)} dB pre-amp to stop distortion",
                        checked = state.autoHeadroomEnabled,
                        accent = ObsidianTokens.Emerald,
                        onCheckedChange = viewModel::setAutoHeadroom
                    )
                }
            }
        } else {
            // Hardware On-Buds EQ preset picker (sends SPP 0x86 directly to Buds4 Pro)
            item {
                GlassCard {
                    SectionHeader(
                        title = "On-Buds Hardware EQ",
                        subtitle = "Stored in earbud firmware (SPP msg 0x86). Phone DSP is kept flat so curves never stack."
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HwEqPreset.entries.forEach { preset ->
                            val selected = preset == state.activeHwPreset
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) ObsidianTokens.IceCyanDim else ObsidianTokens.Background)
                                    .border(
                                        1.dp,
                                        if (selected) ObsidianTokens.IceCyan else ObsidianTokens.Hairline,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { viewModel.selectHwPreset(preset) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) ObsidianTokens.IceCyan else ObsidianTokens.TextPrimary
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ObsidianTokens.TextSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) ObsidianTokens.IceCyan else ObsidianTokens.HairlineBright)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = ObsidianTokens.SurfaceCard,
            title = { Text("Save Custom EQ Preset", color = ObsidianTokens.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ObsidianTokens.IceCyan,
                        focusedLabelColor = ObsidianTokens.IceCyan,
                        cursorColor = ObsidianTokens.IceCyan,
                        focusedTextColor = ObsidianTokens.TextPrimary,
                        unfocusedTextColor = ObsidianTokens.TextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCustomPreset(presetNameInput)
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianTokens.IceCyan,
                        contentColor = ObsidianTokens.Background
                    )
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = ObsidianTokens.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RackSlider(
    label: String,
    valueText: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = ObsidianTokens.TextSecondary)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ObsidianTokens.SurfaceActive
            )
        )
    }
}

@Composable
private fun CompactActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) accent.copy(alpha = 0.2f) else ObsidianTokens.SurfaceCard)
            .border(1.dp, if (active) accent else ObsidianTokens.Hairline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else ObsidianTokens.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) accent else ObsidianTokens.TextPrimary
        )
    }
}
