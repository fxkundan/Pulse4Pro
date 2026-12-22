package com.pulse4pro.buds.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates clean, ear-safe sine tones routed strictly to Left or Right channel
 * for quick hearing balance checks and ear-tip fit test previews.
 */
class TestTonePlayer {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun playTone(
        scope: CoroutineScope,
        frequencyHz: Int,
        ear: String, // "L", "R", or "BOTH"
        durationMs: Long = 2200L,
        onFinished: () -> Unit = {}
    ) {
        stop()
        playJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 48000
            val totalSamples = (sampleRate * (durationMs / 1000.0)).toInt()
            val pcm = ShortArray(totalSamples * 2)
            val leftAmp = if (ear == "R") 0.0 else 0.18
            val rightAmp = if (ear == "L") 0.0 else 0.18
            val fadeSamples = (sampleRate * 0.06).toInt()

            for (i in 0 until totalSamples) {
                val env = when {
                    i < fadeSamples -> i.toDouble() / fadeSamples
                    i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                    else -> 1.0
                }
                val sample = sin(2.0 * PI * frequencyHz * i / sampleRate) * env
                pcm[i * 2] = (sample * leftAmp * Short.MAX_VALUE).toInt().toShort()
                pcm[i * 2 + 1] = (sample * rightAmp * Short.MAX_VALUE).toInt().toShort()
            }

            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()

                audioTrack = track
                track.write(pcm, 0, pcm.size)
                track.play()

                val start = System.currentTimeMillis()
                while (isActive && System.currentTimeMillis() - start < durationMs + 100) {
                    kotlinx.coroutines.delay(80)
                }
            }
            stopInternal()
            onFinished()
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        stopInternal()
    }

    private fun stopInternal() {
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
    }
}
