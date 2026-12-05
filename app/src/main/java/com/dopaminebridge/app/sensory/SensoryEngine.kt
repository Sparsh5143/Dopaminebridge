package com.dopaminebridge.app.sensory

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class HapticIntensity { OFF, CRISP, STRONG }

enum class SoundscapeId { DEEP_BROWN_NOISE, RAIN_STATIC, GAMMA_40HZ_HUM }

enum class AudioProfile { CRYSTAL_CHIMES, WARM_MARIMBA, DEEP_SYNTH }

private const val SAMPLE_RATE = 44100

/**
 * Thread-safe tone generator, real-time streaming noise/gamma DSP loop, and tiered haptics.
 * One background AudioTrack streaming thread runs at a time; stop() always releases it.
 */
class SensoryEngine(context: Context) {

    private val appContext = context.applicationContext
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @Volatile private var streamJob: Job? = null
    @Volatile private var streamingTrack: AudioTrack? = null
    private val streamLock = Any()

    private fun buildTrack(bufferFrames: Int): AudioTrack {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val minBuf = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val bufBytes = maxOf(minBuf, bufferFrames * 2)
        return AudioTrack(attrs, format, bufBytes, AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE)
    }

    /** Plays a single short tone (one-shot), used for chimes / marimba / synth hits. */
    fun playTone(frequencyHz: Double, durationMs: Int = 180, profile: AudioProfile = AudioProfile.CRYSTAL_CHIMES, volume: Float = 0.5f) {
        engineScope.launch {
            val frames = (SAMPLE_RATE * durationMs / 1000.0).toInt()
            val samples = ShortArray(frames)
            val attackFrames = (frames * 0.05).toInt().coerceAtLeast(1)
            val releaseFrames = (frames * 0.5).toInt().coerceAtLeast(1)
            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                var sample = when (profile) {
                    AudioProfile.CRYSTAL_CHIMES -> sin(2 * PI * frequencyHz * t) * 0.6 +
                        sin(2 * PI * frequencyHz * 2.0 * t) * 0.25 +
                        sin(2 * PI * frequencyHz * 3.0 * t) * 0.1
                    AudioProfile.WARM_MARIMBA -> sin(2 * PI * frequencyHz * t) * 0.7 +
                        sin(2 * PI * frequencyHz * 4.0 * t) * exp(-t * 18.0) * 0.3
                    AudioProfile.DEEP_SYNTH -> {
                        val saw = 2.0 * (frequencyHz * t - kotlin.math.floor(frequencyHz * t + 0.5))
                        saw * 0.5 + sin(2 * PI * frequencyHz * 0.5 * t) * 0.3
                    }
                }
                val envelope = when {
                    i < attackFrames -> i.toDouble() / attackFrames
                    i > frames - releaseFrames -> (frames - i).toDouble() / releaseFrames
                    else -> 1.0
                }
                sample *= envelope * exp(-t * 2.5)
                samples[i] = (sample * Short.MAX_VALUE * volume).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = buildTrack(frames)
            track.play()
            track.write(samples, 0, samples.size)
            track.stop()
            track.release()
        }
    }

    fun playChord(frequenciesHz: List<Double>, durationMs: Int = 500, profile: AudioProfile = AudioProfile.CRYSTAL_CHIMES) {
        frequenciesHz.forEach { playTone(it, durationMs, profile, volume = 0.35f) }
    }

    fun playAscendingChime(stepIndex: Int, profile: AudioProfile = AudioProfile.CRYSTAL_CHIMES) {
        val pentatonic = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)
        val freq = pentatonic[stepIndex % pentatonic.size]
        playTone(freq, 120, profile, volume = 0.3f)
    }

    /** Starts a continuous streaming soundscape. Cancels any prior stream first. */
    fun startSoundscape(soundscape: SoundscapeId, volume: Float = 0.4f) {
        stopSoundscape()
        val job = engineScope.launch {
            val bufferFrames = SAMPLE_RATE / 10
            val track = buildTrack(bufferFrames)
            synchronized(streamLock) { streamingTrack = track }
            track.play()
            val buffer = ShortArray(bufferFrames)
            var brownState = 0.0
            var phase40 = 0.0
            try {
                while (kotlinx.coroutines.currentCoroutineContext().isActive) {
                    for (i in buffer.indices) {
                        val sample = when (soundscape) {
                            SoundscapeId.DEEP_BROWN_NOISE -> {
                                val white = Random.nextDouble(-1.0, 1.0)
                                brownState = (brownState + white * 0.02).coerceIn(-1.0, 1.0)
                                brownState * 0.9
                            }
                            SoundscapeId.RAIN_STATIC -> {
                                val white = Random.nextDouble(-1.0, 1.0)
                                brownState = brownState * 0.85 + white * 0.15
                                brownState * 0.6 + white * 0.1
                            }
                            SoundscapeId.GAMMA_40HZ_HUM -> {
                                phase40 += 40.0 / SAMPLE_RATE
                                if (phase40 > 1.0) phase40 -= 1.0
                                val carrier = sin(2 * PI * 200.0 * (i.toDouble() / SAMPLE_RATE))
                                val mod = (sin(2 * PI * phase40) * 0.5 + 0.5)
                                carrier * mod * 0.5
                            }
                        }
                        buffer[i] = (sample * Short.MAX_VALUE * volume).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } finally {
                track.stop()
                track.release()
                synchronized(streamLock) { streamingTrack = null }
            }
        }
        streamJob = job
    }

    fun stopSoundscape() {
        streamJob?.cancel()
        streamJob = null
        synchronized(streamLock) {
            streamingTrack?.let {
                try { it.stop() } catch (_: IllegalStateException) {}
                it.release()
            }
            streamingTrack = null
        }
    }

    fun haptic(intensity: HapticIntensity, pattern: HapticPattern = HapticPattern.TICK) {
        if (intensity == HapticIntensity.OFF) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val amplitude = if (intensity == HapticIntensity.STRONG) 255 else 110
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val durationMs = when (pattern) {
                HapticPattern.TICK -> 12L
                HapticPattern.SUCCESS -> 60L
                HapticPattern.ERROR -> 180L
                HapticPattern.WARNING_PULSE -> 90L
            }
            val effect = VibrationEffect.createOneShot(durationMs, amplitude)
            v.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(if (pattern == HapticPattern.ERROR) 180 else 20)
        }
    }

    fun release() {
        stopSoundscape()
        engineScope.launch { }
    }
}

enum class HapticPattern { TICK, SUCCESS, ERROR, WARNING_PULSE }
