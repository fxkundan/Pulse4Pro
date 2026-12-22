package com.pulse4pro.buds.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse4pro.buds.model.BudsUiState
import com.pulse4pro.buds.model.EqPresets
import com.pulse4pro.buds.ui.BudsViewModel
import com.pulse4pro.buds.ui.components.GlassCard
import com.pulse4pro.buds.ui.components.SectionHeader
import com.pulse4pro.buds.ui.components.StatusPill
import com.pulse4pro.buds.ui.theme.ObsidianTokens

@Composable
fun LabScreen(
    state: BudsUiState,
    viewModel: BudsViewModel
) {
    val radarAnim = rememberInfiniteTransition(label = "find_radar")
    val radarProgress by radarAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Audio Lab",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ObsidianTokens.TextPrimary
                )
                Text(
                    text = "Find My Buds · Scene Profiles · Hearing Check · SPP Console",
                    style = MaterialTheme.typography.labelSmall,
                    color = ObsidianTokens.Violet
                )
            }
        }

        // Find My Earbuds radar card
        item {
            GlassCard(
                borderColor = if (state.findMyBudsActive) ObsidianTokens.Coral.copy(alpha = 0.6f) else ObsidianTokens.Hairline
            ) {
                SectionHeader(
                    title = "Find My Earbuds",
                    subtitle = "Remove buds from your ears before ringing"
                )
                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val color = if (state.findMyBudsActive) ObsidianTokens.Coral else ObsidianTokens.IceCyan
                        listOf(22.dp, 40.dp, 58.dp).forEach { r ->
                            drawCircle(
                                color = color.copy(alpha = 0.22f),
                                radius = r.toPx(),
                                center = center,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        if (state.findMyBudsActive) {
                            drawCircle(
                                color = ObsidianTokens.Coral.copy(alpha = 1f - radarProgress),
                                radius = 16.dp.toPx() + radarProgress * 46.dp.toPx(),
                                center = center,
                                style = Stroke(width = 2.6.dp.toPx())
                            )
                        }
                        drawCircle(
                            color = color,
                            radius = 9.dp.toPx(),
                            center = center
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = ObsidianTokens.Background,
                        modifier = Modifier.size(12.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = viewModel::toggleFindMyBuds,
                        modifier = Modifier.weight(1.4f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.findMyBudsActive) ObsidianTokens.Coral else ObsidianTokens.WarmAmber,
                            contentColor = ObsidianTokens.Background
                        )
                    ) {
                        Icon(
                            imageVector = if (state.findMyBudsActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.findMyBudsActive) "Stop Beep" else "Ring Buds",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    MuteChip(
                        label = "L",
                        muted = state.findMuteLeft,
                        enabled = state.findMyBudsActive,
                        modifier = Modifier.weight(0.55f),
                        onClick = viewModel::toggleFindMuteLeft
                    )
                    MuteChip(
                        label = "R",
                        muted = state.findMuteRight,
                        enabled = state.findMyBudsActive,
                        modifier = Modifier.weight(0.55f),
                        onClick = viewModel::toggleFindMuteRight
                    )
                }
            }
        }

        // Smart Scene Profiles
        item {
            GlassCard {
                SectionHeader(
                    title = "Quick Scene Profiles",
                    subtitle = "One tap switches ANC, EQ, and 360 Audio together"
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EqPresets.DEFAULT_SCENES.forEach { scene ->
                        val active = state.activeSceneId == scene.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) ObsidianTokens.IceCyanDim else ObsidianTokens.Background)
                                .border(
                                    1.dp,
                                    if (active) ObsidianTokens.IceCyan else ObsidianTokens.Hairline,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { viewModel.applySceneProfile(scene) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = scene.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) ObsidianTokens.IceCyan else ObsidianTokens.TextPrimary
                                )
                                Text(
                                    text = scene.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ObsidianTokens.TextSecondary
                                )
                            }
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(ObsidianTokens.IceCyan)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hearing Balance Check (real per-ear sine tone)
        item {
            GlassCard {
                SectionHeader(
                    title = "Per-Ear Balance Check",
                    subtitle = "Plays a gentle sine tone to check L/R symmetry"
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("L" to "Left", "R" to "Right", "BOTH" to "Both").forEach { (key, label) ->
                        val selected = state.hearingTestEar == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) ObsidianTokens.Violet.copy(alpha = 0.2f) else ObsidianTokens.Background)
                                .border(
                                    1.dp,
                                    if (selected) ObsidianTokens.Violet else ObsidianTokens.Hairline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.selectHearingEar(key) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ObsidianTokens.Violet else ObsidianTokens.TextSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(250, 500, 1000, 2000, 4000, 8000).forEach { hz ->
                        val selected = state.hearingTestFreqHz == hz
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ObsidianTokens.IceCyanDim else ObsidianTokens.Background)
                                .border(
                                    1.dp,
                                    if (selected) ObsidianTokens.IceCyan else ObsidianTokens.Hairline,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { viewModel.selectHearingFreq(hz) }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (hz >= 1000) "${hz / 1000}k" else "$hz",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ObsidianTokens.IceCyan else ObsidianTokens.TextSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = viewModel::toggleHearingTestTone,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.hearingTestPlaying) ObsidianTokens.Coral else ObsidianTokens.IceCyan,
                        contentColor = ObsidianTokens.Background
                    )
                ) {
                    Icon(
                        imageVector = if (state.hearingTestPlaying) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.hearingTestPlaying) {
                            "Stop ${state.hearingTestFreqHz} Hz Tone"
                        } else {
                            "Play ${state.hearingTestFreqHz} Hz (${state.hearingTestEar})"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Device telemetry & live SPP hex packet console
        item {
            GlassCard {
                val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                SectionHeader(
                    title = "SPP Protocol Console",
                    subtitle = "FW ${state.firmwareVersion} · ${state.deviceAddress}",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = "COPY",
                                dotColor = ObsidianTokens.IceCyan,
                                onClick = {
                                    val text = state.packetLog.joinToString("\n") { e ->
                                        "${e.direction} ${e.msgIdHex} ${e.summary}${if (e.rawHex.isNotEmpty()) " | ${e.rawHex}" else ""}"
                                    }
                                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(text))
                                }
                            )
                            StatusPill(
                                text = "CLEAR",
                                dotColor = ObsidianTokens.TextMuted,
                                onClick = viewModel::clearPacketLog
                            )
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianTokens.Background)
                        .border(1.dp, ObsidianTokens.Hairline, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.packetLog.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = ObsidianTokens.TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "No SPP frames logged yet",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianTokens.TextMuted
                            )
                        }
                    } else {
                        state.packetLog.take(18).forEach { entry ->
                            val dirColor = when (entry.direction) {
                                "TX" -> ObsidianTokens.IceCyan
                                "RX" -> ObsidianTokens.Emerald
                                else -> ObsidianTokens.WarmAmber
                            }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${entry.direction} · ${entry.msgIdHex} · ${entry.summary}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dirColor
                                    )
                                }
                                if (entry.rawHex.isNotEmpty()) {
                                    Text(
                                        text = entry.rawHex,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianTokens.TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MuteChip(
    label: String,
    muted: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    !enabled -> ObsidianTokens.Background
                    muted -> ObsidianTokens.CoralDim
                    else -> ObsidianTokens.SurfaceActive
                }
            )
            .border(
                1.dp,
                if (muted && enabled) ObsidianTokens.Coral else ObsidianTokens.Hairline,
                RoundedCornerShape(14.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            contentDescription = label,
            tint = when {
                !enabled -> ObsidianTokens.TextMuted
                muted -> ObsidianTokens.Coral
                else -> ObsidianTokens.TextPrimary
            },
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) ObsidianTokens.TextPrimary else ObsidianTokens.TextMuted
        )
    }
}
