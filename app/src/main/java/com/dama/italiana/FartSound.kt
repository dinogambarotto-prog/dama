package com.dama.italiana

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.sin
import kotlin.random.Random

object FartSound {
    fun play() {
        Thread {
            val sampleRate = 22050
            val duration = 0.45
            val numSamples = (sampleRate * duration).toInt()
            val samples = ShortArray(numSamples)

            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val progress = t / duration

                // Descending base frequency with wobble
                val baseFreq = 120.0 - progress * 60.0
                val wobble = sin(t * 30.0) * 15.0
                val freq = baseFreq + wobble

                // Envelope: quick attack, sustain, fade
                val envelope = when {
                    progress < 0.05 -> progress / 0.05
                    progress < 0.7 -> 1.0
                    else -> (1.0 - progress) / 0.3
                }

                phase += freq / sampleRate
                val saw = (phase % 1.0) * 2.0 - 1.0
                val square = if ((phase * 2.0).toInt() % 2 == 0) 0.6 else -0.6
                val noise = (Random.nextDouble() * 2.0 - 1.0) * 0.3

                val mixed = (saw * 0.4 + square * 0.3 + noise * 0.3) * envelope
                samples[i] = (mixed * Short.MAX_VALUE * 0.7).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
        }.start()
    }
}
