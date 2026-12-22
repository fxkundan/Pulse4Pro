package com.pulse4pro.buds.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse4pro.buds.model.EarPlacement
import com.pulse4pro.buds.model.NoiseControlMode
import com.pulse4pro.buds.ui.theme.ObsidianTokens

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ObsidianTokens.Hairline,
    backgroundBrush: Brush = Brush.verticalGradient(
        listOf(ObsidianTokens.SurfaceCard, ObsidianTokens.BackgroundElevated)
    ),
    cornerRadius: Int = 24,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(cornerRadius.dp)),
        shape = RoundedCornerShape(cornerRadius.dp),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .background(backgroundBrush)
                .padding(18.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clickableMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Row(
        modifier = clickableMod
            .clip(CircleShape)
            .background(ObsidianTokens.SurfaceActive)
            .border(1.dp, ObsidianTokens.HairlineBright, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = ObsidianTokens.TextPrimary
        )
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ObsidianTokens.TextPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ObsidianTokens.TextSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color = ObsidianTokens.IceCyan,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (checked) accent.copy(alpha = 0.16f) else ObsidianTokens.SurfaceActive)
                .border(
                    1.dp,
                    if (checked) accent.copy(alpha = 0.45f) else ObsidianTokens.Hairline,
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) accent else ObsidianTokens.TextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ObsidianTokens.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ObsidianTokens.TextSecondary
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianTokens.Background,
                checkedTrackColor = accent,
                uncheckedThumbColor = ObsidianTokens.TextSecondary,
                uncheckedTrackColor = ObsidianTokens.SurfaceActive,
                uncheckedBorderColor = ObsidianTokens.HairlineBright
            )
        )
    }
}

/**
 * Stylized metallic blade Galaxy Buds4 Pro hero visualization with animated acoustic halo.
 */
@Composable
fun BudsHeroStage(
    leftBattery: Int,
    rightBattery: Int,
    caseBattery: Int,
    leftCharging: Boolean,
    rightCharging: Boolean,
    caseCharging: Boolean,
    leftPlacement: EarPlacement,
    rightPlacement: EarPlacement,
    noiseMode: NoiseControlMode,
    modifier: Modifier = Modifier
) {
    val accent = when (noiseMode) {
        NoiseControlMode.ANC -> ObsidianTokens.IceCyan
        NoiseControlMode.ADAPTIVE -> ObsidianTokens.Violet
        NoiseControlMode.AMBIENT -> ObsidianTokens.WarmAmber
        NoiseControlMode.OFF -> ObsidianTokens.TextMuted
    }

    val pulseTransition = rememberInfiniteTransition(label = "buds_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f - 4.dp.toPx()

                // Ambient glow behind buds
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = 128.dp.toPx()
                    ),
                    radius = 128.dp.toPx(),
                    center = Offset(cx, cy)
                )

                // Concentric acoustic pulse rings
                if (noiseMode != NoiseControlMode.OFF) {
                    val r1 = 56.dp.toPx() + pulse * 58.dp.toPx()
                    drawCircle(
                        color = accent.copy(alpha = (1f - pulse) * 0.42f),
                        radius = r1,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val p2 = (pulse + 0.5f) % 1f
                    val r2 = 56.dp.toPx() + p2 * 58.dp.toPx()
                    drawCircle(
                        color = accent.copy(alpha = (1f - p2) * 0.28f),
                        radius = r2,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                // Stylized metallic case silhouette behind bottom center
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF282E3E), Color(0xFF151924))
                    ),
                    topLeft = Offset(cx - 56.dp.toPx(), cy + 28.dp.toPx()),
                    size = Size(112.dp.toPx(), 42.dp.toPx()),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                )
                drawRoundRect(
                    color = ObsidianTokens.HairlineBright,
                    topLeft = Offset(cx - 56.dp.toPx(), cy + 28.dp.toPx()),
                    size = Size(112.dp.toPx(), 42.dp.toPx()),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Case LED indicator
                drawCircle(
                    color = if (caseCharging) ObsidianTokens.Emerald else accent,
                    radius = 2.8.dp.toPx(),
                    center = Offset(cx, cy + 52.dp.toPx())
                )

                // Left blade earbud
                drawBladeEarbud(
                    center = Offset(cx - 48.dp.toPx(), cy - 16.dp.toPx()),
                    isLeft = true,
                    accent = accent
                )
                // Right blade earbud
                drawBladeEarbud(
                    center = Offset(cx + 48.dp.toPx(), cy - 16.dp.toPx()),
                    isLeft = false,
                    accent = accent
                )
            }
        }

        // L / Case / R Battery Readout Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BatteryPodCard(
                label = "LEFT",
                percent = leftBattery,
                charging = leftCharging,
                statusText = leftPlacement.label,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            BatteryPodCard(
                label = "CASE",
                percent = caseBattery,
                charging = caseCharging,
                statusText = if (caseCharging) "Charging" else "Ready",
                accent = if (caseCharging) ObsidianTokens.Emerald else ObsidianTokens.WarmAmber,
                modifier = Modifier.weight(1f)
            )
            BatteryPodCard(
                label = "RIGHT",
                percent = rightBattery,
                charging = rightCharging,
                statusText = rightPlacement.label,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBladeEarbud(
    center: Offset,
    isLeft: Boolean,
    accent: Color
) {
    val stemWidth = 10.dp.toPx()
    val stemHeight = 56.dp.toPx()
    val headRadius = 17.dp.toPx()
    val tipOffsetX = if (isLeft) 11.dp.toPx() else -11.dp.toPx()

    // Silicone ear-tip
    drawCircle(
        color = Color(0xFF1A1E29),
        radius = 10.dp.toPx(),
        center = Offset(center.x + tipOffsetX, center.y - 3.dp.toPx())
    )

    // Metallic sculpted head
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFDFE6F2), Color(0xFF6B778F), Color(0xFF283042)),
            start = Offset(center.x - headRadius, center.y - headRadius),
            end = Offset(center.x + headRadius, center.y + headRadius)
        ),
        radius = headRadius,
        center = Offset(center.x, center.y - 4.dp.toPx())
    )

    // Angular metallic blade stem
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF3A445A), Color(0xFFD5DFEE), Color(0xFF4D5870)),
            startX = center.x - stemWidth / 2f,
            endX = center.x + stemWidth / 2f
        ),
        topLeft = Offset(center.x - stemWidth / 2f, center.y + 4.dp.toPx()),
        size = Size(stemWidth, stemHeight),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )

    // Blade light strip
    drawLine(
        color = accent.copy(alpha = 0.9f),
        start = Offset(center.x, center.y + 10.dp.toPx()),
        end = Offset(center.x, center.y + 46.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

@Composable
private fun BatteryPodCard(
    label: String,
    percent: Int,
    charging: Boolean,
    statusText: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val barColor = when {
        charging -> ObsidianTokens.Emerald
        percent <= 20 -> ObsidianTokens.Coral
        else -> accent
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianTokens.SurfaceActive.copy(alpha = 0.72f))
            .border(BorderStroke(1.dp, ObsidianTokens.Hairline), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianTokens.TextMuted
            )
            if (charging) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Charging",
                    tint = ObsidianTokens.Emerald,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "$percent%",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = ObsidianTokens.TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(ObsidianTokens.Background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = ObsidianTokens.TextSecondary
        )
    }
}

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun ObsidianSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0
) {
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)
    androidx.compose.material3.Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        modifier = modifier,
        thumb = {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(2.5.dp, ObsidianTokens.Background, CircleShape)
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(ObsidianTokens.SurfaceActive)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
    )
}

