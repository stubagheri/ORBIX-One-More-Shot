package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundAndHapticManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var vibrationEnabled: Boolean = true

    private val sampleRate = 22050
    private val tapBuffer by lazy { generateSweepTone(startHz = 620.0, endHz = 880.0, durationMs = 28, volume = 0.25) }
    private val attachBuffer by lazy { generateHarmonicPing(freqHz = 523.25, durationMs = 60, volume = 0.34) }
    private val clearBuffer by lazy { generateTwoNoteChime(firstHz = 587.33, secondHz = 880.0, durationMs = 210, volume = 0.36) }
    private val gameOverBuffer by lazy { generateSweepTone(startHz = 210.0, endHz = 68.0, durationMs = 240, volume = 0.42) }

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    fun onTap() {
        if (soundEnabled) playPcm(tapBuffer)
        if (vibrationEnabled) vibrateMs(10L, 65)
    }

    fun onAttach() {
        if (soundEnabled) playPcm(attachBuffer)
        if (vibrationEnabled) vibrateMs(18L, 120)
    }

    fun onLevelClear() {
        if (soundEnabled) playPcm(clearBuffer)
        if (vibrationEnabled) vibrateMs(28L, 145)
    }

    fun onGameOver() {
        if (soundEnabled) playPcm(gameOverBuffer)
        if (vibrationEnabled) vibrateMs(70L, 210)
    }

    private fun playPcm(samples: ShortArray) {
        scope.launch {
            runCatching {
                val byteCount = samples.size * 2
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack(
                    attributes,
                    format,
                    byteCount,
                    AudioTrack.MODE_STATIC,
                    android.media.AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / sampleRate + 60L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun vibrateMs(durationMs: Long, amplitude: Int) {
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vib.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    private fun generateSweepTone(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        var phase = 0.0
        for (i in 0 until numSamples) {
            val t = i.toDouble() / numSamples
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - t) * exp(-2.5 * t)
            val sample = sin(phase) * volume * env
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateHarmonicPing(
        freqHz: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / numSamples
            val env = exp(-5.0 * t)
            val base = sin(2.0 * PI * freqHz * i / sampleRate)
            val overtone = 0.35 * sin(2.0 * PI * (freqHz * 2.0) * i / sampleRate)
            val sample = (base + overtone) * volume * env
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateTwoNoteChime(
        firstHz: Double,
        secondHz: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val split = numSamples / 2
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val isSecond = i >= split
            val localIdx = if (isSecond) i - split else i
            val localLen = if (isSecond) (numSamples - split) else split
            val t = localIdx.toDouble() / localLen
            val freq = if (isSecond) secondHz else firstHz
            val env = exp(-3.8 * t)
            val sample = sin(2.0 * PI * freq * localIdx / sampleRate) * volume * env
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    fun release() {
        scope.cancel()
    }
}
