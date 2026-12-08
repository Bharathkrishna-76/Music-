package com.example.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientChannel(
    val title: String,
    val subtitle: String
) {
    RAIN("Midnight Rain", "Soft filtered rainfall"),
    VINYL("Vinyl Crackle", "Warm lo-fi needle pops"),
    OCEAN("Ocean Surf", "Slow breathing sea waves"),
    FOCUS_HUM("432 Hz Drone", "Warm meditative harmonic")
}

enum class BeatPadSound(
    val label: String,
    val subtitle: String
) {
    KICK_808("808 Kick", "Deep sub punch"),
    SNARE("Studio Snare", "Crisp snap"),
    HI_HAT("Hi-Hat", "Bright shimmer"),
    CHIME("Cosmic Chime", "Warm fifth chord")
}

data class AmbientMixerState(
    val rainVolume: Float = 0f,
    val vinylVolume: Float = 0f,
    val oceanVolume: Float = 0f,
    val focusHumVolume: Float = 0f
) {
    val isAnyActive: Boolean
        get() = rainVolume > 0.01f || vinylVolume > 0.01f || oceanVolume > 0.01f || focusHumVolume > 0.01f

    val activeCount: Int
        get() = listOf(rainVolume, vinylVolume, oceanVolume, focusHumVolume).count { it > 0.01f }

    fun volumeFor(channel: AmbientChannel): Float = when (channel) {
        AmbientChannel.RAIN -> rainVolume
        AmbientChannel.VINYL -> vinylVolume
        AmbientChannel.OCEAN -> oceanVolume
        AmbientChannel.FOCUS_HUM -> focusHumVolume
    }
}

/**
 * Pure Kotlin real-time DSP audio synthesizer using Android [AudioTrack] to layer procedural
 * ambient soundscapes over music and play instant low-latency beat pads with zero external files.
 */
object AmbientSoundscapeEngine {

    private const val SAMPLE_RATE = 22_050
    private const val CHUNK_SAMPLES = 1024

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _mixerState = MutableStateFlow(AmbientMixerState())
    val mixerState: StateFlow<AmbientMixerState> = _mixerState.asStateFlow()

    @Volatile
    private var ambientJob: Job? = null

    fun setChannelVolume(channel: AmbientChannel, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val cur = _mixerState.value
        val updated = when (channel) {
            AmbientChannel.RAIN -> cur.copy(rainVolume = clamped)
            AmbientChannel.VINYL -> cur.copy(vinylVolume = clamped)
            AmbientChannel.OCEAN -> cur.copy(oceanVolume = clamped)
            AmbientChannel.FOCUS_HUM -> cur.copy(focusHumVolume = clamped)
        }
        _mixerState.value = updated
        if (updated.isAnyActive) {
            ensureAmbientLoopRunning()
        } else {
            stopAllAmbient()
        }
    }

    fun toggleChannel(channel: AmbientChannel) {
        val currentVol = _mixerState.value.volumeFor(channel)
        setChannelVolume(channel, if (currentVol > 0.01f) 0f else 0.45f)
    }

    fun stopAllAmbient() {
        _mixerState.value = AmbientMixerState()
        ambientJob?.cancel()
        ambientJob = null
    }

    private fun ensureAmbientLoopRunning() {
        if (ambientJob?.isActive == true) return
        ambientJob = scope.launch {
            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(CHUNK_SAMPLES * 4)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBufBytes)
                    .build()
            }.getOrNull() ?: return@launch

            val pcm = ShortArray(CHUNK_SAMPLES)
            val rng = Random(System.currentTimeMillis())

            var rainFilter = 0.0
            var oceanFilter = 0.0
            var vinylHiss = 0.0
            var sampleCounter = 0L

            try {
                track.play()
                while (isActive && _mixerState.value.isAnyActive) {
                    val state = _mixerState.value
                    for (i in 0 until CHUNK_SAMPLES) {
                        val t = sampleCounter.toDouble() / SAMPLE_RATE.toDouble()
                        sampleCounter++

                        var mix = 0.0

                        // 1) Rain: smooth low-pass filtered pink-ish noise + soft occasional drop shimmer
                        if (state.rainVolume > 0.01f) {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            rainFilter = rainFilter * 0.84 + white * 0.16
                            val drop = if (rng.nextInt(900) == 0) (rng.nextDouble() - 0.5) * 0.45 else 0.0
                            mix += (rainFilter * 1.45 + drop) * state.rainVolume * 0.42
                        }

                        // 2) Vinyl Crackle: warm low-level hiss + crisp sporadic needle pops
                        if (state.vinylVolume > 0.01f) {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            vinylHiss = vinylHiss * 0.92 + white * 0.08
                            val pop = when (rng.nextInt(1800)) {
                                0 -> (rng.nextDouble() * 1.4 - 0.7)
                                1, 2 -> (rng.nextDouble() * 0.65 - 0.325)
                                else -> 0.0
                            }
                            val hum = sin(2.0 * PI * 60.0 * t) * 0.04
                            mix += (vinylHiss * 0.6 + pop + hum) * state.vinylVolume * 0.48
                        }

                        // 3) Ocean Surf: heavily low-passed brown noise modulated by slow wave LFO
                        if (state.oceanVolume > 0.01f) {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            oceanFilter = oceanFilter * 0.965 + white * 0.035
                            val waveEnv = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.12 * t))
                            mix += oceanFilter * 3.8 * waveEnv * state.oceanVolume * 0.52
                        }

                        // 4) 432 Hz Warm Meditative Focus Drone (root + gentle fifth + soft shimmer)
                        if (state.focusHumVolume > 0.01f) {
                            val swell = 0.75 + 0.25 * sin(2.0 * PI * 0.18 * t)
                            val drone = sin(2.0 * PI * 216.0 * t) * 0.55 +
                                sin(2.0 * PI * 324.0 * t) * 0.28 +
                                sin(2.0 * PI * 432.0 * t) * 0.17
                            mix += drone * swell * state.focusHumVolume * 0.28
                        }

                        val clampedSample = (mix.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt()
                        pcm[i] = clampedSample.toShort()
                    }
                    track.write(pcm, 0, CHUNK_SAMPLES)
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                }
            }
        }
    }

    /**
     * Synthesizes and plays a snappy one-shot beat pad sound in real time on a background thread.
     */
    fun triggerBeatPad(sound: BeatPadSound) {
        scope.launch {
            val durationSec = when (sound) {
                BeatPadSound.KICK_808 -> 0.28
                BeatPadSound.SNARE -> 0.18
                BeatPadSound.HI_HAT -> 0.08
                BeatPadSound.CHIME -> 0.45
            }
            val numSamples = (SAMPLE_RATE * durationSec).toInt()
            val pcm = ShortArray(numSamples)
            val rng = Random(System.nanoTime())
            var phase = 0.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val progress = i.toDouble() / numSamples.toDouble()
                val sample = when (sound) {
                    BeatPadSound.KICK_808 -> {
                        val freq = 48.0 + 130.0 * exp(-t * 28.0)
                        phase += 2.0 * PI * freq / SAMPLE_RATE.toDouble()
                        val env = exp(-t * 11.0)
                        sin(phase) * env * 0.92
                    }
                    BeatPadSound.SNARE -> {
                        val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 22.0) * 0.72
                        val tone = sin(2.0 * PI * 195.0 * t) * exp(-t * 32.0) * 0.42
                        (noise + tone) * 0.85
                    }
                    BeatPadSound.HI_HAT -> {
                        val white = rng.nextDouble() * 2.0 - 1.0
                        val metallic = sin(2.0 * PI * 6800.0 * t) * 0.35 + white * 0.65
                        metallic * exp(-t * 52.0) * 0.55
                    }
                    BeatPadSound.CHIME -> {
                        val env = exp(-t * 6.5) * (1.0 - exp(-t * 120.0))
                        val chord = sin(2.0 * PI * 523.25 * t) * 0.45 +
                            sin(2.0 * PI * 659.25 * t) * 0.32 +
                            sin(2.0 * PI * 783.99 * t) * 0.23
                        chord * env * (1.0 - progress * 0.2) * 0.7
                    }
                }
                pcm[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
            }

            val bufSize = (numSamples * 2).coerceAtLeast(
                AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
            )

            runCatching {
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
                    .setBufferSizeInBytes(bufSize)
                    .build()

                track.write(pcm, 0, numSamples)
                track.play()
                kotlinx.coroutines.delay((durationSec * 1000).toLong() + 40L)
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }
}
