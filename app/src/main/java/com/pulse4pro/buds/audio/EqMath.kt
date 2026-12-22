package com.pulse4pro.buds.audio

import com.pulse4pro.buds.model.EqPresets
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure math utilities for the 9-band EQ curve, auto-headroom preamp protection,
 * and smooth band interpolation (unit-tested on JVM).
 */
object EqMath {

    fun clampGain(gainDb: Float): Float =
        gainDb.coerceIn(EqPresets.MIN_GAIN_DB, EqPresets.MAX_GAIN_DB)

    /**
     * Computes negative preamp gain (dB) to avoid digital clipping when any EQ band
     * or sub-bass boost pushes the signal above 0 dBFS.
     */
    fun computeAutoHeadroomDb(
        bandsDb: List<Float>,
        bassBoostAmount: Float = 0f,
        enabled: Boolean = true
    ): Float {
        if (!enabled || bandsDb.isEmpty()) return 0f
        val maxBandBoost = bandsDb.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        val bassExtra = bassBoostAmount.coerceIn(0f, 1f) * 3.0f
        val needed = max(0f, maxBandBoost + bassExtra)
        return -((needed * 2f).roundToInt() / 2f).coerceAtMost(15f)
    }

    /**
     * Evaluates a smooth cubic Hermite (Catmull-Rom) interpolated gain at normalized x in [0, 1].
     */
    fun sampleCurveDb(bandsDb: List<Float>, normalizedX: Float): Float {
        if (bandsDb.isEmpty()) return 0f
        if (bandsDb.size == 1) return clampGain(bandsDb[0])

        val clampedX = normalizedX.coerceIn(0f, 1f)
        val scaled = clampedX * (bandsDb.size - 1)
        val idx = scaled.toInt().coerceIn(0, bandsDb.size - 2)
        val t = scaled - idx

        val p0 = bandsDb[(idx - 1).coerceAtLeast(0)]
        val p1 = bandsDb[idx]
        val p2 = bandsDb[idx + 1]
        val p3 = bandsDb[(idx + 2).coerceAtMost(bandsDb.lastIndex)]

        val t2 = t * t
        val t3 = t2 * t
        val v = 0.5f * (
            (2f * p1) +
                (-p0 + p2) * t +
                (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                (-p0 + 3f * p1 - 3f * p2 + p3) * t3
            )
        return clampGain(v)
    }

    /**
     * Computes normalized L/R gain pair in [0, 1] from a stereo balance slider in [-1, 1].
     */
    fun stereoChannelGains(balance: Float): Pair<Float, Float> {
        val b = balance.coerceIn(-1f, 1f)
        val left = if (b > 0f) 1f - b else 1f
        val right = if (b < 0f) 1f + b else 1f
        return left to right
    }
}
