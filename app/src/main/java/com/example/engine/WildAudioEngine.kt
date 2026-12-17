package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.model.AnimalCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class WildAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile
    var muted: Boolean = false

    fun playRoar(category: AnimalCategory) {
        if (muted) return
        scope.launch {
            val sampleRate = 22050
            val durationSec = 0.45f
            val count = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(count)
            val baseFreq = when (category) {
                AnimalCategory.MAMMALS -> 115.0
                AnimalCategory.BIRDS -> 920.0
                AnimalCategory.REPTILES -> 160.0
                AnimalCategory.MARINE -> 680.0
                AnimalCategory.INSECTS -> 1400.0
            }
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = sin(PI * (i.toDouble() / count)) * exp(-t * 2.2)
                val freqSweep = if (category == AnimalCategory.BIRDS) {
                    baseFreq - t * 480.0
                } else {
                    baseFreq * (1.0 - 0.32 * t)
                }
                val tone = sin(2.0 * PI * freqSweep * t)
                val grit = (Random.nextDouble() * 2.0 - 1.0) * (if (category == AnimalCategory.MAMMALS || category == AnimalCategory.REPTILES) 0.38 else 0.12)
                val sample = ((tone * 0.68 + grit) * env * 14000.0).toInt().coerceIn(-32767, 32767)
                pcm[i] = sample.toShort()
            }
            playPcm(pcm, sampleRate)
        }
    }

    fun playStrike() {
        if (muted) return
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * 0.18f).toInt()
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 18.0)
                val thud = sin(2.0 * PI * (140.0 - t * 450.0).coerceAtLeast(45.0) * t)
                val snap = (Random.nextDouble() * 2.0 - 1.0) * 0.45
                pcm[i] = ((thud * 0.7 + snap) * env * 16000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(pcm, sampleRate)
        }
    }

    fun playWaterDrink() {
        if (muted) return
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * 0.25f).toInt()
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = sin(PI * (i.toDouble() / count))
                val droplet = sin(2.0 * PI * (420.0 + t * 550.0) * t)
                val rush = (Random.nextDouble() * 2.0 - 1.0) * 0.25
                pcm[i] = ((droplet * 0.5 + rush) * env * 10000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(pcm, sampleRate)
        }
    }

    private fun playPcm(pcm: ShortArray, sampleRate: Int) {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(pcm.size * 2)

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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
            track.stop()
            track.release()
        } catch (e: Exception) {
            Log.d("WildAudio", "Audio playback skipped: ${e.message}")
        }
    }
}
