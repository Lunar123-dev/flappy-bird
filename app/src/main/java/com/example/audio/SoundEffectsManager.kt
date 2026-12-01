package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class SoundEffectsManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    private val flapSamples: ShortArray by lazy {
        synthesizeSweep(
            durationMs = 75,
            startFreq = 340.0,
            endFreq = 620.0,
            volume = 0.24f
        )
    }

    private val scoreSamples: ShortArray by lazy {
        val first = synthesizeSweep(durationMs = 55, startFreq = 784.0, endFreq = 784.0, volume = 0.26f)
        val second = synthesizeSweep(durationMs = 110, startFreq = 1046.5, endFreq = 1046.5, volume = 0.28f)
        first + second
    }

    private val crashSamples: ShortArray by lazy {
        synthesizeSweep(
            durationMs = 170,
            startFreq = 220.0,
            endFreq = 75.0,
            volume = 0.34f
        )
    }

    fun playFlap(enabled: Boolean) {
        if (!enabled) return
        playBuffer(flapSamples)
    }

    fun playScore(enabled: Boolean) {
        if (!enabled) return
        playBuffer(scoreSamples)
    }

    fun playCrash(enabled: Boolean) {
        if (!enabled) return
        playBuffer(crashSamples)
    }

    fun release() {
        scope.cancel()
    }

    private fun playBuffer(samples: ShortArray) {
        scope.launch {
            runCatching {
                val bufferBytes = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / sampleRate + 60L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizeSweep(
        durationMs: Int,
        startFreq: Double,
        endFreq: Double,
        volume: Float
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val envelope = when {
                t < 0.1 -> t / 0.1
                else -> (1.0 - t) / 0.9
            }.coerceIn(0.0, 1.0)
            val sample = sin(phase) * envelope * volume * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
