package com.mrx7014.aivo.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Plays ultra-gentle synthesized chime cues for the Guided Tour while strictly honoring
 * both the user's Mute toggle and Android's Silent / Vibrate ringer modes.
 */
object TourSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun canPlaySound(context: Context, muted: Boolean): Boolean {
        if (muted) return false
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return false
        val streamVol = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        return streamVol > 0
    }

    fun playStepCue(context: Context, muted: Boolean, isFinal: Boolean = false) {
        if (!canPlaySound(context, muted)) return
        scope.launch {
            runCatching {
                val freqStart = if (isFinal) 587.33 else 493.88 // D5 or B4
                val freqEnd = if (isFinal) 880.0 else 659.25 // A5 or E5
                val durationMs = if (isFinal) 180 else 120
                playSoftChime(freqStart, freqEnd, durationMs)
            }
        }
    }

    private fun playSoftChime(freqStartHz: Double, freqEndHz: Double, durationMs: Int) {
        val sampleRate = 22_050
        val totalSamples = (sampleRate * durationMs) / 1000
        if (totalSamples <= 0) return

        val pcm = ShortArray(totalSamples)
        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / totalSamples
            val freq = freqStartHz + (freqEndHz - freqStartHz) * t
            phase += 2.0 * PI * freq / sampleRate
            // Smooth attack (12%) + exponential release envelope at gentle amplitude (14%)
            val attack = (t / 0.12).coerceAtMost(1.0)
            val release = ((1.0 - t) / 0.88).coerceIn(0.0, 1.0)
            val env = attack * release * release
            val sample = sin(phase) * env * 0.14 * Short.MAX_VALUE
            pcm[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(pcm.size * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 40L)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
