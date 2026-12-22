package com.pulse4pro.buds.audio

import com.pulse4pro.buds.model.EqPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqMathTest {

    @Test
    fun autoHeadroomProtectsAgainstPeakBoostAndBassBoost() {
        val preamp = EqMath.computeAutoHeadroomDb(
            bandsDb = listOf(6f, 2f, 0f, -1f, 0f, 1f, 3f, 2f, 1f),
            bassBoostAmount = 0.5f,
            enabled = true
        )
        assertEquals(-7.5f, preamp, 0.01f)
    }

    @Test
    fun autoHeadroomZeroWhenDisabledOrCutOnly() {
        assertEquals(0f, EqMath.computeAutoHeadroomDb(listOf(-4f, -2f, 0f), 0f, true), 0.01f)
        assertEquals(0f, EqMath.computeAutoHeadroomDb(listOf(8f, 6f), 1f, false), 0.01f)
    }

    @Test
    fun splineInterpolationHitsEndpointsAndClamps() {
        val gains = EqPresets.ENDGAME.gainsDb
        assertEquals(gains.first(), EqMath.sampleCurveDb(gains, 0f), 0.01f)
        assertEquals(gains.last(), EqMath.sampleCurveDb(gains, 1f), 0.01f)
        val extreme = listOf(12f, -12f, 12f, -12f, 12f)
        val mid = EqMath.sampleCurveDb(extreme, 0.37f)
        assertTrue(mid in -12f..12f)
    }

    @Test
    fun stereoBalanceComputesExpectedChannelGains() {
        assertEquals(1f to 1f, EqMath.stereoChannelGains(0f))
        val (l1, r1) = EqMath.stereoChannelGains(-0.4f)
        assertEquals(1f, l1, 0.001f)
        assertEquals(0.6f, r1, 0.001f)
        val (l2, r2) = EqMath.stereoChannelGains(0.5f)
        assertEquals(0.5f, l2, 0.001f)
        assertEquals(1f, r2, 0.001f)
    }
}
