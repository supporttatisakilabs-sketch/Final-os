package com.example.system

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

enum class Win11SoundKind {
    BOOT,
    SIGN_IN,
    CLICK,
    NOTIFY,
    ERROR,
    RECYCLE
}

object Win11SoundSynthesizer {
    private data class NoteSpec(val freqHz: Double, val startSec: Double, val durSec: Double, val amp: Double)

    fun synthesizeToneSamples(kind: Win11SoundKind, sampleRate: Int = 22050): ShortArray {
        val notes = when (kind) {
            Win11SoundKind.BOOT -> listOf(
                NoteSpec(329.63, 0.00, 0.36, 0.25), // E4
                NoteSpec(493.88, 0.09, 0.38, 0.24), // B4
                NoteSpec(659.25, 0.18, 0.45, 0.26), // E5
                NoteSpec(739.99, 0.30, 0.50, 0.22)  // F#5
            )
            Win11SoundKind.SIGN_IN -> listOf(
                NoteSpec(523.25, 0.00, 0.20, 0.25), // C5
                NoteSpec(659.25, 0.08, 0.24, 0.24), // E5
                NoteSpec(783.99, 0.16, 0.30, 0.22)  // G5
            )
            Win11SoundKind.CLICK -> listOf(
                NoteSpec(880.0, 0.00, 0.032, 0.14)
            )
            Win11SoundKind.NOTIFY -> listOf(
                NoteSpec(587.33, 0.00, 0.16, 0.24), // D5
                NoteSpec(880.00, 0.10, 0.26, 0.22)  // A5
            )
            Win11SoundKind.ERROR -> listOf(
                NoteSpec(220.0, 0.00, 0.16, 0.28),
                NoteSpec(185.0, 0.12, 0.22, 0.26)
            )
            Win11SoundKind.RECYCLE -> listOf(
                NoteSpec(440.0, 0.00, 0.09, 0.20),
                NoteSpec(311.13, 0.06, 0.14, 0.18)
            )
        }
        val totalSec = notes.maxOf { it.startSec + it.durSec }
        val totalSamples = (totalSec * sampleRate).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = (note.startSec * sampleRate).roundToInt().coerceIn(0, totalSamples - 1)
            val len = (note.durSec * sampleRate).roundToInt().coerceAtLeast(1)
            val endIdx = (startIdx + len).coerceAtMost(totalSamples)
            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / sampleRate
                val progress = t / note.durSec
                val attack = (progress / 0.08).coerceIn(0.0, 1.0)
                val decay = exp(-3.4 * progress)
                val env = attack * decay
                val wave = sin(2.0 * PI * note.freqHz * t) + 0.18 * sin(4.0 * PI * note.freqHz * t)
                mix[i] += wave * note.amp * env
            }
        }

        return ShortArray(totalSamples) { i ->
            (mix[i].coerceIn(-0.92, 0.92) * Short.MAX_VALUE).roundToInt().toShort()
        }
    }
}

class Win11SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var lastClickAtMs = 0L

    fun play(kind: Win11SoundKind, enabled: Boolean) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (kind == Win11SoundKind.CLICK) {
            if (now - lastClickAtMs < 60L) return
            lastClickAtMs = now
        }

        scope.launch {
            runCatching {
                val sampleRate = 22050
                val pcm = Win11SoundSynthesizer.synthesizeToneSamples(kind, sampleRate)
                val byteLen = pcm.size * 2
                val track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(byteLen)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val playMs = ((pcm.size.toDouble() / sampleRate) * 1000.0).toLong() + 120L
                kotlinx.coroutines.delay(playMs)
                runCatching { track.stop() }
                track.release()
            }
        }
    }
}
