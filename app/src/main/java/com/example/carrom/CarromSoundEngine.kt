package com.example.carrom

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural wood-percussion synthesizer for carrom clacks,
 * cushioned wall rebounds, and deep pocket drops.
 */
class CarromSoundEngine {
    private val sampleRate = 22050
    private val coinPcm: ShortArray = buildWoodClackPcm(
        durationSec = 0.065,
        freqStart = 1150.0,
        freqEnd = 420.0,
        decay = 48.0,
        noiseMix = 0.22,
    )
    private val wallPcm: ShortArray = buildWoodClackPcm(
        durationSec = 0.075,
        freqStart = 390.0,
        freqEnd = 165.0,
        decay = 36.0,
        noiseMix = 0.14,
    )
    private val pocketPcm: ShortArray = buildPocketDropPcm()
    private val strikePcm: ShortArray = buildWoodClackPcm(
        durationSec = 0.08,
        freqStart = 920.0,
        freqEnd = 300.0,
        decay = 38.0,
        noiseMix = 0.18,
    )

    private var lastCoinPlayMs = 0L
    private var lastWallPlayMs = 0L

    fun playStrike(power: Float) {
        playBuffer(strikePcm, volume = (0.28f + power * 0.55f).coerceIn(0.2f, 0.9f))
    }

    fun playCoinClick(strength: Float) {
        val now = System.currentTimeMillis()
        if (now - lastCoinPlayMs < 35L) return
        lastCoinPlayMs = now
        playBuffer(coinPcm, volume = (0.18f + strength * 0.65f).coerceIn(0.15f, 0.85f))
    }

    fun playWallBounce(strength: Float) {
        val now = System.currentTimeMillis()
        if (now - lastWallPlayMs < 45L) return
        lastWallPlayMs = now
        playBuffer(wallPcm, volume = (0.15f + strength * 0.52f).coerceIn(0.12f, 0.72f))
    }

    fun playPocketDrop() {
        playBuffer(pocketPcm, volume = 0.82f)
    }

    private fun playBuffer(pcm: ShortArray, volume: Float) {
        try {
            val byteLen = pcm.size * 2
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
                .setBufferSizeInBytes(byteLen)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setVolume(volume)
            track.setNotificationMarkerPosition(pcm.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    try {
                        t?.release()
                    } catch (_: Exception) {
                    }
                }

                override fun onPeriodicNotification(t: AudioTrack?) = Unit
            })
            track.play()
        } catch (_: Exception) {
            // Silently ignore if audio subsystem unavailable (e.g., headless test runner)
        }
    }

    private fun buildWoodClackPcm(
        durationSec: Double,
        freqStart: Double,
        freqEnd: Double,
        decay: Double,
        noiseMix: Double,
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val frac = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-decay * t)
            val tone = sin(phase) * 0.72 + sin(phase * 2.13) * 0.28
            val noise = (Random.nextDouble() * 2.0 - 1.0) * exp(-decay * 1.9 * t)
            val sample = (tone * (1.0 - noiseMix) + noise * noiseMix) * env * 0.85
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildPocketDropPcm(): ShortArray {
        val count = (sampleRate * 0.16).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-20.0 * t)
            val freq = 260.0 - 140.0 * (i.toDouble() / count)
            phase += 2.0 * PI * freq / sampleRate
            val thump = sin(phase) * env
            val rattle = sin(2.0 * PI * 680.0 * t) * exp(-55.0 * (t - 0.045).coerceAtLeast(0.0)) * 0.3
            val sample = (thump * 0.85 + if (t > 0.045) rattle else 0.0)
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
