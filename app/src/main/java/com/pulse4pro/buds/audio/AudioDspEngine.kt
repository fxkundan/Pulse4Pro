package com.pulse4pro.buds.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Build
import com.pulse4pro.buds.model.EqPresets
import kotlin.math.abs
import kotlin.math.log2

/**
 * Real Android audio DSP engine delivering a true 9-band equalizer + preamp + limiter
 * using DynamicsProcessing (API 28+) with automatic fallback to Equalizer + BassBoost + Virtualizer.
 *
 * Note: Attaches to audio session 0 (global output mix) where permitted by the OEM Android build.
 */
class AudioDspEngine {
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var legacyEqualizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    var backendLabel: String = "Initializing..."
        private set

    var isActive: Boolean = false
        private set

    fun initialize(audioSessionId: Int = 0) {
        release()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val dpResult = runCatching {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    /* channelCount = */ 2,
                    /* preEqInUse = */ false, 0,
                    /* mbcInUse = */ false, 0,
                    /* postEqInUse = */ true, EqPresets.BAND_FREQUENCIES_HZ.size,
                    /* limiterInUse = */ true
                ).build()

                val dp = DynamicsProcessing(0, audioSessionId, config)
                val postEq = DynamicsProcessing.Eq(true, true, EqPresets.BAND_FREQUENCIES_HZ.size)
                EqPresets.BAND_FREQUENCIES_HZ.forEachIndexed { idx, freqHz ->
                    val band = postEq.getBand(idx)
                    band.isEnabled = true
                    band.cutoffFrequency = freqHz.toFloat() * 1.38f
                    band.gain = 0f
                }
                dp.setPostEqAllChannelsTo(postEq)

                val limiter = DynamicsProcessing.Limiter(
                    true, true, 0, 1.0f, 60.0f, 4.0f, -0.5f, 0.0f
                )
                dp.setLimiterAllChannelsTo(limiter)
                dp.enabled = true
                dp
            }

            if (dpResult.isSuccess) {
                dynamicsProcessing = dpResult.getOrNull()
                backendLabel = "DynamicsProcessing 9-Band"
                isActive = true
            }
        }

        if (dynamicsProcessing == null) {
            val eqResult = runCatching {
                Equalizer(0, audioSessionId).apply { enabled = true }
            }
            if (eqResult.isSuccess) {
                legacyEqualizer = eqResult.getOrNull()
                val bandCount = legacyEqualizer?.numberOfBands?.toInt() ?: 5
                backendLabel = "Android Equalizer ($bandCount-Band)"
                isActive = true
            } else {
                backendLabel = "Preview DSP (Session restricted)"
                isActive = false
            }
        }

        bassBoost = runCatching {
            BassBoost(0, audioSessionId).apply { enabled = true }
        }.getOrNull()

        virtualizer = runCatching {
            Virtualizer(0, audioSessionId).apply { enabled = true }
        }.getOrNull()
    }

    fun applySettings(
        bandsDb: List<Float>,
        bypassed: Boolean,
        autoHeadroomEnabled: Boolean,
        bassBoostAmount: Float,
        spatialWidthAmount: Float,
        stereoBalance: Float
    ) {
        val effectiveBands = if (bypassed) List(EqPresets.BAND_FREQUENCIES_HZ.size) { 0f } else bandsDb
        val preampDb = if (bypassed) 0f else EqMath.computeAutoHeadroomDb(
            effectiveBands,
            bassBoostAmount = bassBoostAmount,
            enabled = autoHeadroomEnabled
        )
        val (leftGain, rightGain) = EqMath.stereoChannelGains(stereoBalance)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dynamicsProcessing?.let { dp ->
                runCatching {
                    dp.enabled = !bypassed
                    val postEq = DynamicsProcessing.Eq(true, !bypassed, EqPresets.BAND_FREQUENCIES_HZ.size)
                    EqPresets.BAND_FREQUENCIES_HZ.forEachIndexed { idx, freqHz ->
                        val band = postEq.getBand(idx)
                        band.isEnabled = true
                        band.cutoffFrequency = freqHz.toFloat() * 1.38f
                        band.gain = EqMath.clampGain(effectiveBands.getOrElse(idx) { 0f })
                    }
                    dp.setPostEqAllChannelsTo(postEq)

                    val leftOffset = if (leftGain < 1f) (20f * kotlin.math.log10(leftGain.coerceAtLeast(0.05f))) else 0f
                    val rightOffset = if (rightGain < 1f) (20f * kotlin.math.log10(rightGain.coerceAtLeast(0.05f))) else 0f
                    dp.setInputGainbyChannel(0, preampDb + leftOffset)
                    dp.setInputGainbyChannel(1, preampDb + rightOffset)
                }
            }
        }

        legacyEqualizer?.let { eq ->
            runCatching {
                eq.enabled = !bypassed
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val count = eq.numberOfBands.toInt()
                for (bandIdx in 0 until count) {
                    val centerHz = eq.getCenterFreq(bandIdx.toShort()) / 1000f
                    val gainDb = interpolateForFrequency(effectiveBands, centerHz) + preampDb * 0.5f
                    val millibels = (gainDb * 100f).toInt().coerceIn(minMb, maxMb)
                    eq.setBandLevel(bandIdx.toShort(), millibels.toShort())
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                bb.enabled = !bypassed && bassBoostAmount > 0.01f
                if (bb.strengthSupported) {
                    bb.setStrength((bassBoostAmount.coerceIn(0f, 1f) * 1000f).toInt().toShort())
                }
            }
        }

        virtualizer?.let { vz ->
            runCatching {
                vz.enabled = !bypassed && spatialWidthAmount > 0.01f
                if (vz.strengthSupported) {
                    vz.setStrength((spatialWidthAmount.coerceIn(0f, 1f) * 1000f).toInt().toShort())
                }
            }
        }
    }

    private fun interpolateForFrequency(bandsDb: List<Float>, freqHz: Float): Float {
        val logMin = log2(EqPresets.BAND_FREQUENCIES_HZ.first().toDouble())
        val logMax = log2(EqPresets.BAND_FREQUENCIES_HZ.last().toDouble())
        val logCur = log2(freqHz.coerceAtLeast(20f).toDouble())
        val normalized = ((logCur - logMin) / abs(logMax - logMin)).toFloat().coerceIn(0f, 1f)
        return EqMath.sampleCurveDb(bandsDb, normalized)
    }

    fun release() {
        runCatching { dynamicsProcessing?.release() }
        runCatching { legacyEqualizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        dynamicsProcessing = null
        legacyEqualizer = null
        bassBoost = null
        virtualizer = null
        isActive = false
    }
}
