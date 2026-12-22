package com.pulse4pro.buds.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.pulse4pro.buds.audio.EqMath
import com.pulse4pro.buds.model.EqPresets
import com.pulse4pro.buds.ui.theme.ObsidianTokens
import kotlin.math.roundToInt

/**
 * Interactive 9-band Bézier EQ curve editor.
 * Drag anywhere horizontally to pick a band and vertically to shape -12 dB .. +12 dB in real time.
 */
@Composable
fun EqCurveEditor(
    bandsDb: List<Float>,
    bypassed: Boolean,
    onBandChange: (index: Int, gainDb: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var activeBand by remember { mutableIntStateOf(-1) }
    val displayBands = if (bypassed) List(9) { 0f } else bandsDb

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianTokens.BackgroundElevated)
            .border(1.dp, ObsidianTokens.Hairline, RoundedCornerShape(22.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        // Active band readout header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (bypassed) {
                    "BYPASS · FLAT RESPONSE"
                } else if (activeBand in 0..8) {
                    val v = bandsDb.getOrElse(activeBand) { 0f }
                    val sign = if (v > 0f) "+" else ""
                    "${EqPresets.BAND_LABELS[activeBand]} Hz  ·  $sign${"%.1f".format(v)} dB"
                } else {
                    "DRAG NODES TO SHAPE CURVE"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (activeBand in 0..8 && !bypassed) ObsidianTokens.IceCyan else ObsidianTokens.TextMuted
            )
            Text(
                text = "+12 / -12 dB",
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianTokens.TextMuted
            )
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .pointerInput(bypassed, bandsDb) {
                    if (bypassed) return@pointerInput
                    detectTapGestures { pos ->
                        val padX = 22.dp.toPx()
                        val padY = 18.dp.toPx()
                        val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                        val usableH = (size.height - padY * 2).coerceAtLeast(1f)
                        val idx = (((pos.x - padX) / usableW) * 8f).roundToInt().coerceIn(0, 8)
                        val normY = ((pos.y - padY) / usableH).coerceIn(0f, 1f)
                        val gain = ((1f - normY) * 24f - 12f)
                        val snapped = (gain * 2f).roundToInt() / 2f
                        activeBand = idx
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBandChange(idx, snapped)
                    }
                }
                .pointerInput(bypassed) {
                    if (bypassed) return@pointerInput
                    detectDragGestures(
                        onDragStart = { pos ->
                            val padX = 22.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            activeBand = (((pos.x - padX) / usableW) * 8f).roundToInt().coerceIn(0, 8)
                        },
                        onDragEnd = { activeBand = -1 },
                        onDragCancel = { activeBand = -1 },
                        onDrag = { change, _ ->
                            change.consume()
                            val padX = 22.dp.toPx()
                            val padY = 18.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            val usableH = (size.height - padY * 2).coerceAtLeast(1f)
                            val idx = if (activeBand in 0..8) {
                                activeBand
                            } else {
                                (((change.position.x - padX) / usableW) * 8f).roundToInt().coerceIn(0, 8)
                            }
                            val normY = ((change.position.y - padY) / usableH).coerceIn(0f, 1f)
                            val gain = ((1f - normY) * 24f - 12f)
                            val snapped = (gain * 2f).roundToInt() / 2f
                            onBandChange(idx, snapped)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 22.dp.toPx()
                val padY = 18.dp.toPx()
                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                val usableH = (size.height - padY * 2).coerceAtLeast(1f)
                val zeroY = padY + usableH / 2f

                // Horizontal dB grid lines
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
                listOf(-12f, -6f, 0f, 6f, 12f).forEach { db ->
                    val y = padY + usableH * (1f - (db + 12f) / 24f)
                    drawLine(
                        color = if (db == 0f) ObsidianTokens.HairlineBright else ObsidianTokens.Hairline.copy(alpha = 0.65f),
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = if (db == 0f) 1.4.dp.toPx() else 1.dp.toPx(),
                        pathEffect = if (db == 0f) null else dash
                    )
                }

                // Vertical frequency stems
                val accent = if (bypassed) ObsidianTokens.TextMuted else ObsidianTokens.IceCyan
                val nodePoints = displayBands.mapIndexed { idx, gain ->
                    val x = padX + (idx / 8f) * usableW
                    val y = padY + usableH * (1f - (gain.coerceIn(-12f, 12f) + 12f) / 24f)
                    Offset(x, y)
                }

                nodePoints.forEachIndexed { idx, pt ->
                    val isSelected = idx == activeBand && !bypassed
                    drawLine(
                        color = if (isSelected) accent.copy(alpha = 0.55f) else ObsidianTokens.Hairline.copy(alpha = 0.55f),
                        start = Offset(pt.x, padY),
                        end = Offset(pt.x, size.height - padY),
                        strokeWidth = if (isSelected) 2.dp.toPx() else 1.dp.toPx()
                    )
                }

                // Smooth spline path using Catmull-Rom interpolation
                val samples = 72
                val linePath = Path()
                val fillPath = Path()
                for (s in 0..samples) {
                    val normX = s.toFloat() / samples
                    val db = EqMath.sampleCurveDb(displayBands, normX)
                    val x = padX + normX * usableW
                    val y = padY + usableH * (1f - (db + 12f) / 24f)
                    if (s == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, zeroY)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(padX + usableW, zeroY)
                fillPath.close()

                // Gradient under/over curve
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = if (bypassed) 0.08f else 0.34f),
                            ObsidianTokens.WarmAmber.copy(alpha = if (bypassed) 0.03f else 0.08f),
                            Color.Transparent
                        ),
                        startY = padY,
                        endY = size.height - padY
                    )
                )

                // Outer glow stroke
                drawPath(
                    path = linePath,
                    color = accent.copy(alpha = if (bypassed) 0.15f else 0.35f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )

                // Primary curve stroke
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(
                        listOf(
                            if (bypassed) ObsidianTokens.TextMuted else ObsidianTokens.WarmAmber,
                            accent,
                            if (bypassed) ObsidianTokens.TextMuted else ObsidianTokens.Violet
                        )
                    ),
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )

                // Interactive fader nodes
                nodePoints.forEachIndexed { idx, pt ->
                    val isSelected = idx == activeBand && !bypassed
                    val nodeColor = when {
                        bypassed -> ObsidianTokens.TextMuted
                        idx <= 2 -> ObsidianTokens.WarmAmber
                        idx >= 6 -> ObsidianTokens.Violet
                        else -> ObsidianTokens.IceCyan
                    }
                    if (isSelected) {
                        drawCircle(
                            color = nodeColor.copy(alpha = 0.28f),
                            radius = 16.dp.toPx(),
                            center = pt
                        )
                    }
                    drawCircle(
                        color = ObsidianTokens.Background,
                        radius = if (isSelected) 9.dp.toPx() else 7.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = nodeColor,
                        radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        // Frequency labels aligned with the 9 bands
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            EqPresets.BAND_LABELS.forEachIndexed { idx, label ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (idx == activeBand && !bypassed) ObsidianTokens.IceCyan else ObsidianTokens.TextSecondary
                    )
                    val gain = displayBands.getOrElse(idx) { 0f }
                    Text(
                        text = "%+.0f".format(gain),
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianTokens.TextMuted
                    )
                }
            }
        }
    }
}
