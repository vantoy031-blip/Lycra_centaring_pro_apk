package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Original synthesized mechanical typewriter click + safe haptic detent engine.
 * Preloads reusable static AudioTracks for instant, zero-backlog rapid tapping.
 */
class TactileFeedbackEngine(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 44100
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile private var released = false

    private val markClickPcm: ShortArray = synthesizeMechanicalKey(
        durationMs = 42,
        thudFreqHz = 260.0,
        metallicFreqHz = 2950.0,
        amplitude = 0.85
    )

    private val clearClickPcm: ShortArray = synthesizeMechanicalKey(
        durationMs = 34,
        thudFreqHz = 195.0,
        metallicFreqHz = 1950.0,
        amplitude = 0.65
    )

    private val introChimePcm: ShortArray = synthesizeIntroChime()

    private var markTrack: AudioTrack? = null
    private var clearTrack: AudioTrack? = null
    private var introTrack: AudioTrack? = null
    private val audioLock = Any()

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    init {
        executor.execute {
            synchronized(audioLock) {
                if (!released) {
                    markTrack = buildStaticTrack(markClickPcm)
                    clearTrack = buildStaticTrack(clearClickPcm)
                    introTrack = buildStaticTrack(introChimePcm)
                }
            }
        }
    }

    fun triggerKeyFeedback(
        isMarkingProblem: Boolean,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        if (vibrationEnabled) {
            vibrateShort(if (isMarkingProblem) 24L else 14L)
        }
        if (soundEnabled && !released) {
            executor.execute { playPreloaded(isMarkingProblem) }
        }
    }

    fun playIntroChime() {
        if (!released) {
            executor.execute {
                synchronized(audioLock) {
                    if (released) return@execute
                    runCatching {
                        val active = introTrack ?: buildStaticTrack(introChimePcm).also { introTrack = it } ?: return@execute
                        if (active.playState == AudioTrack.PLAYSTATE_PLAYING) active.stop()
                        active.reloadStaticData()
                        active.play()
                    }
                }
            }
        }
    }

    fun testSound() {
        if (!released) {
            executor.execute { playPreloaded(isMarkingProblem = true) }
        }
    }

    fun testVibration() {
        vibrateShort(35L)
    }

    private fun vibrateShort(durationMs: Long) {
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs,
                        VibrationEffect.DEFAULT_AMPLITUDE
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun buildStaticTrack(samples: ShortArray): AudioTrack? = runCatching {
        val byteSize = samples.size * 2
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
            .setBufferSizeInBytes(byteSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track
    }.getOrNull()

    private fun playPreloaded(isMarkingProblem: Boolean) {
        synchronized(audioLock) {
            if (released) return
            runCatching {
                var track = if (isMarkingProblem) markTrack else clearTrack
                if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                    track?.release()
                    track = buildStaticTrack(if (isMarkingProblem) markClickPcm else clearClickPcm)
                    if (isMarkingProblem) markTrack = track else clearTrack = track
                }
                val active = track ?: return
                if (active.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    active.stop()
                }
                active.reloadStaticData()
                active.play()
            }
        }
    }

    private fun synthesizeMechanicalKey(
        durationMs: Int,
        thudFreqHz: Double,
        metallicFreqHz: Double,
        amplitude: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(42)

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val noiseEnv = exp(-t * 520.0)
            val latchNoise = (rng.nextDouble() * 2.0 - 1.0) * noiseEnv * 0.65

            val metalEnv = exp(-t * 210.0)
            val metal = sin(2.0 * PI * metallicFreqHz * t) * metalEnv * 0.28

            val thudEnv = exp(-t * 145.0)
            val thud = sin(2.0 * PI * thudFreqHz * t) * thudEnv * 0.42

            val tickT = t - 0.014
            val tick = if (tickT > 0.0) {
                val tickEnv = exp(-tickT * 620.0)
                (sin(2.0 * PI * 3600.0 * tickT) * 0.16 +
                    (rng.nextDouble() * 2.0 - 1.0) * 0.12) * tickEnv
            } else 0.0

            val sample = ((latchNoise + metal + thud + tick) * amplitude).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeIntroChime(): ShortArray {
        val durationMs = 680
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 4.2) * (1.0 - exp(-t * 95.0))
            // Warm industrial metallic fifth chord (A4 440Hz + E5 659Hz + faint harmonic shimmer)
            val tone = (sin(2.0 * PI * 440.0 * t) * 0.42 +
                sin(2.0 * PI * 659.25 * t) * 0.30 +
                sin(2.0 * PI * 880.0 * t) * 0.14) * env * 0.36
            out[i] = (tone.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun release() {
        released = true
        synchronized(audioLock) {
            runCatching { markTrack?.release() }
            runCatching { clearTrack?.release() }
            runCatching { introTrack?.release() }
            markTrack = null
            clearTrack = null
            introTrack = null
        }
        executor.shutdownNow()
    }
}
