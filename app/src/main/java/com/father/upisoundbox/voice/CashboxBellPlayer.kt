package com.father.upisoundbox.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Plays a crisp, loud two-tone metallic Cashbox Bell ("Ding-Dong!") chime
 * before voice announcements to grab attention and prevent Bluetooth/speaker clipping.
 */
object CashboxBellPlayer {

    private const val SAMPLE_RATE = 44100
    private val bellPcm: ShortArray by lazy { generateBellPcm() }

    /**
     * Plays the bell chime synchronously on a background thread and invokes [onFinished]
     * after a short ring-out pause so TTS starts cleanly.
     */
    fun playBellAndThen(onFinished: () -> Unit) {
        Thread {
            try {
                playBlocking()
            } catch (_: Exception) {
                // Ignore audio hardware failures and proceed to TTS
            }
            onFinished()
        }.start()
    }

    private fun playBlocking() {
        val pcm = bellPcm
        val bufferSizeBytes = pcm.size * 2

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(bufferSizeBytes)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            // Wait ~430ms so the bell rings out cleanly before TTS begins
            Thread.sleep(430)
            track.stop()
        } finally {
            track.release()
        }
    }

    private fun generateBellPcm(): ShortArray {
        val durationSec = 0.55
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(totalSamples)

        val note1Freq = 1046.50 // C6
        val note2Freq = 1318.51 // E6
        val note2StartSample = (SAMPLE_RATE * 0.13).toInt()

        for (i in 0 until totalSamples) {
            var value = 0.0

            // First chime ("Ding")
            val t1 = i.toDouble() / SAMPLE_RATE
            val env1 = exp(-t1 * 7.5)
            value += env1 * (
                0.55 * sin(2.0 * PI * note1Freq * t1) +
                    0.25 * sin(2.0 * PI * note1Freq * 2.0 * t1) +
                    0.12 * sin(2.0 * PI * note1Freq * 3.02 * t1)
                )

            // Second chime ("Dong")
            if (i >= note2StartSample) {
                val t2 = (i - note2StartSample).toDouble() / SAMPLE_RATE
                val env2 = exp(-t2 * 6.5)
                value += env2 * (
                    0.60 * sin(2.0 * PI * note2Freq * t2) +
                        0.28 * sin(2.0 * PI * note2Freq * 2.0 * t2) +
                        0.14 * sin(2.0 * PI * note2Freq * 3.02 * t2)
                    )
            }

            val clamped = (value * 0.75).coerceIn(-1.0, 1.0)
            samples[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }

        return samples
    }
}
