package com.example.sieve

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin

object SieveAudioSynth {
    private val scope = CoroutineScope(Dispatchers.Default)

    fun playWin() {
        scope.launch {
            try {
                // Rising penta-tonic triumph sequence: C5, E5, G5, C6 representing a successful option execution
                playTone(523.25, 120, 0.4, isSquare = false)
                playTone(659.25, 120, 0.4, isSquare = false)
                playTone(783.99, 120, 0.5, isSquare = false)
                playTone(1046.50, 240, 0.6, isSquare = false)
            } catch (e: Exception) {
                Log.e("SieveAudioSynth", "Error playing win alarm", e)
            }
        }
    }

    fun playLoss() {
        scope.launch {
            try {
                // Descending low-frequency structural alarm growl representing stoploss / reversion failure
                playTone(220.0, 160, 0.5, isSquare = true)
                playTone(146.83, 320, 0.5, isSquare = true)
            } catch (e: Exception) {
                Log.e("SieveAudioSynth", "Error playing loss alarms", e)
            }
        }
    }

    private fun playTone(frequency: Double, durationMs: Int, volume: Double, isSquare: Boolean = false) {
        val sampleRate = 44100
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        if (numSamples <= 0) return
        val generatedSnd = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val raw = if (isSquare) {
                if (sin(2.0 * Math.PI * frequency * t) >= 0.0) 1.0 else -1.0
            } else {
                sin(2.0 * Math.PI * frequency * t)
            }
            
            // Apply quick sound decay envelope to completely prevent start/end clicking noises
            val env = if (i > numSamples - 1000) {
                (numSamples - i).toDouble() / 1000.0
            } else if (i < 500) {
                i.toDouble() / 500.0
            } else {
                1.0
            }
            
            generatedSnd[i] = (raw * Short.MAX_VALUE * volume * env).toInt().toShort()
        }

        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        try {
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                .setBufferSizeInBytes(maxOf(minBufferSize, generatedSnd.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(generatedSnd, 0, generatedSnd.size)
            audioTrack.play()
            
            try {
                Thread.sleep(durationMs.toLong() + 20)
            } catch (ie: InterruptedException) {
                // Ignore
            }
            
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {
            Log.e("AudioSynth", "Error writing audio buffer to track", e)
        }
    }
}
