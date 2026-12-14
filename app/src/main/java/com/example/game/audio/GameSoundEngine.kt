package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SoundEffect {
    UI_CLICK,
    SWORD_SLASH,
    MAGIC_BLAST,
    SKILL_GREEN,
    SKILL_ULTIMATE,
    HIT_NORMAL,
    HIT_CRIT,
    JUMP,
    REWARD,
    UPGRADE,
    EQUIP,
}

class GameSoundEngine {
    companion object {
        private const val SAMPLE_RATE = 22050
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sfxExecutor = Executors.newFixedThreadPool(3)
    private val buffers = ConcurrentHashMap<SoundEffect, ShortArray>()

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var bgmEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopBgm() else if (!isPaused) startBgm()
        }

    @Volatile
    private var isPaused = false

    private var bgmJob: Job? = null

    init {
        scope.launch {
            SoundEffect.entries.forEach { effect ->
                buffers[effect] = synthesize(effect)
            }
        }
    }

    fun play(effect: SoundEffect) {
        if (!sfxEnabled || isPaused) return
        sfxExecutor.execute {
            val samples = buffers[effect] ?: synthesize(effect).also { buffers[effect] = it }
            playStaticSamples(samples, volume = 0.55f)
        }
    }

    fun startBgm() {
        if (!bgmEnabled || isPaused || bgmJob?.isActive == true) return
        bgmJob = scope.launch {
            val scaleHz = doubleArrayOf(293.66, 329.63, 392.00, 440.00, 523.25, 587.33, 659.25) // D pentatonic
            val melodyPattern = intArrayOf(0, 2, 3, 5, 4, 3, 2, 1, 0, 3, 4, 6, 5, 3, 2, 0)
            var step = 0
            while (isActive && bgmEnabled && !isPaused) {
                val freq = scaleHz[melodyPattern[step % melodyPattern.size]]
                val pluck = synthesizePluck(freq = freq, durationSec = 0.65)
                playStaticSamples(pluck, volume = 0.14f)
                step++
                delay(720L)
            }
        }
    }

    fun stopBgm() {
        bgmJob?.cancel()
        bgmJob = null
    }

    fun onPause() {
        isPaused = true
        stopBgm()
    }

    fun onResume() {
        isPaused = false
        if (bgmEnabled) {
            startBgm()
        }
    }

    fun release() {
        stopBgm()
        sfxExecutor.shutdownNow()
    }

    private fun playStaticSamples(samples: ShortArray, volume: Float) {
        try {
            val byteSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()

            track.write(samples, 0, samples.size)
            track.setVolume(volume)
            track.play()

            val durationMs = (samples.size * 1000L / SAMPLE_RATE) + 40L
            Thread.sleep(durationMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Safe no-op in headless/Robolectric environments without audio hardware
        }
    }

    private fun synthesizePluck(freq: Double, durationSec: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 4.8) * (1.0 - exp(-t * 80.0))
            val wave = sin(2.0 * PI * freq * t) * 0.72 +
                sin(2.0 * PI * (freq * 2.0) * t) * 0.20 * exp(-t * 8.0) +
                sin(2.0 * PI * (freq * 0.5) * t) * 0.18
            out[i] = (wave * env * 18000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesize(effect: SoundEffect): ShortArray {
        return when (effect) {
            SoundEffect.UI_CLICK -> genTone(0.055) { t, _ ->
                val env = exp(-t * 48.0)
                val f = 760.0 + 420.0 * (1.0 - t / 0.055)
                sin(2.0 * PI * f * t) * env * 0.55
            }
            SoundEffect.SWORD_SLASH -> genTone(0.16) { t, rng ->
                val env = exp(-t * 16.0)
                val sweep = sin(2.0 * PI * (1280.0 - 900.0 * (t / 0.16)) * t) * 0.45
                val air = (rng.nextDouble() * 2.0 - 1.0) * 0.48 * exp(-t * 18.0)
                (sweep + air) * env
            }
            SoundEffect.MAGIC_BLAST -> genTone(0.20) { t, rng ->
                val env = exp(-t * 11.0) * (1.0 - exp(-t * 90.0))
                val mod = sin(2.0 * PI * 42.0 * t) * 65.0
                val f = 540.0 - 290.0 * (t / 0.20) + mod
                val body = sin(2.0 * PI * f * t) * 0.65 + sin(2.0 * PI * f * 1.5 * t) * 0.25
                val spark = (rng.nextDouble() * 2.0 - 1.0) * 0.15
                (body + spark) * env
            }
            SoundEffect.SKILL_GREEN -> genTone(0.28) { t, rng ->
                val env = exp(-t * 8.5) * (1.0 - exp(-t * 75.0))
                val f1 = 460.0 + 480.0 * sin(PI * (t / 0.28))
                val chime = sin(2.0 * PI * f1 * t) * 0.5 + sin(2.0 * PI * (f1 * 1.498) * t) * 0.3
                val wind = (rng.nextDouble() * 2.0 - 1.0) * 0.35 * exp(-t * 10.0)
                (chime + wind) * env
            }
            SoundEffect.SKILL_ULTIMATE -> genTone(0.36) { t, rng ->
                val env = exp(-t * 6.5) * (1.0 - exp(-t * 80.0))
                val sub = sin(2.0 * PI * (145.0 - 70.0 * (t / 0.36)) * t) * 0.55
                val chord = (sin(2.0 * PI * 587.33 * t) + sin(2.0 * PI * 880.0 * t)) * 0.25
                val roar = (rng.nextDouble() * 2.0 - 1.0) * 0.32 * exp(-t * 9.0)
                (sub + chord + roar) * env
            }
            SoundEffect.HIT_NORMAL -> genTone(0.095) { t, rng ->
                val env = exp(-t * 28.0)
                val punch = sin(2.0 * PI * (195.0 - 125.0 * (t / 0.095)) * t) * 0.72
                val crack = (rng.nextDouble() * 2.0 - 1.0) * 0.35 * exp(-t * 45.0)
                (punch + crack) * env
            }
            SoundEffect.HIT_CRIT -> genTone(0.17) { t, rng ->
                val env = exp(-t * 16.0)
                val punch = sin(2.0 * PI * (240.0 - 140.0 * (t / 0.17)) * t) * 0.55
                val ring = sin(2.0 * PI * 1480.0 * t) * 0.38 * exp(-t * 12.0)
                val crack = (rng.nextDouble() * 2.0 - 1.0) * 0.32 * exp(-t * 38.0)
                (punch + ring + crack) * env
            }
            SoundEffect.JUMP -> genTone(0.12) { t, rng ->
                val env = exp(-t * 18.0) * (1.0 - exp(-t * 65.0))
                val f = 260.0 + 380.0 * (t / 0.12)
                val tone = sin(2.0 * PI * f * t) * 0.45
                val air = (rng.nextDouble() * 2.0 - 1.0) * 0.22
                (tone + air) * env
            }
            SoundEffect.REWARD -> genArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), noteSec = 0.085)
            SoundEffect.UPGRADE -> genArpeggio(doubleArrayOf(587.33, 739.99, 880.00, 1174.66), noteSec = 0.075)
            SoundEffect.EQUIP -> genArpeggio(doubleArrayOf(660.0, 990.0), noteSec = 0.06)
        }
    }

    private inline fun genTone(durationSec: Double, generator: (Double, Random) -> Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val v = generator(t, rng)
            out[i] = (v * 26000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun genArpeggio(notesHz: DoubleArray, noteSec: Double): ShortArray {
        val noteSamples = (SAMPLE_RATE * noteSec).toInt()
        val tailSamples = (SAMPLE_RATE * 0.12).toInt()
        val out = ShortArray(notesHz.size * noteSamples + tailSamples)
        notesHz.forEachIndexed { idx, freq ->
            val start = idx * noteSamples
            val len = noteSamples + tailSamples
            for (i in 0 until len) {
                val pos = start + i
                if (pos >= out.size) break
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 14.0) * (1.0 - exp(-t * 140.0))
                val sample = (sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * freq * 2.0 * t) * 0.2) * env * 18000.0
                out[pos] = (out[pos] + sample.toInt()).coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }
}
