package com.example.service

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

data class AudioEffectsState(
    val isSupported: Boolean = false,
    val presetNames: List<String> = listOf("Flat", "Pop", "Rock", "Classical", "Jazz", "Custom"),
    val selectedPreset: String = "Flat",
    val bassBoostStrength: Int = 0, // 0..1000
    val trebleLevel: Int = 0, // -1500..1500 mB
    val bandCount: Int = 0,
    val bandLevels: List<Int> = emptyList(),
    val minBandLevelMb: Int = -1500,
    val maxBandLevelMb: Int = 1500
)

@OptIn(UnstableApi::class)
class ResonancePlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    override fun onCreate() {
        super.onCreate()

        val authTokenInterceptor = Interceptor { chain ->
            val original = chain.request()
            val url = original.url
            val host = url.host.lowercase()
            val isPublicDriveHost = host.endsWith("drive.google.com") || host.endsWith("googleusercontent.com")
            val isSecureBackendStream = url.isHttps &&
                !isPublicDriveHost &&
                url.encodedPath.startsWith("/api/stream/")
            val builder = original.newBuilder()
            if (isSecureBackendStream) {
                val token = runCatching {
                    runBlocking { Firebase.auth.currentUser?.getIdToken(false)?.await()?.token }
                }.getOrNull()
                if (!token.isNullOrBlank()) {
                    builder.header("Authorization", "Bearer $token")
                }
            }
            chain.proceed(builder.build())
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(authTokenInterceptor)
            .build()

        val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent("ResonanceAndroidPlayer/1.0")
        val dataSourceFactory = DefaultDataSource.Factory(this, okHttpFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    initializeAudioEffects(audioSessionId)
                }
            }
        })

        exoPlayer = player

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .build()

        activeServiceRef = this
        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            initializeAudioEffects(player.audioSessionId)
        }
    }

    private fun initializeAudioEffects(audioSessionId: Int) {
        releaseAudioEffects()
        try {
            val eq = Equalizer(0, audioSessionId).apply { enabled = true }
            val bass = BassBoost(0, audioSessionId).apply { enabled = true }
            equalizer = eq
            bassBoost = bass

            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500
            val levels = (0 until bands).map { eq.getBandLevel(it.toShort()).toInt() }

            _audioEffectsState.value = _audioEffectsState.value.copy(
                isSupported = true,
                bandCount = bands,
                bandLevels = levels,
                minBandLevelMb = minMb,
                maxBandLevelMb = maxMb
            )
            applyEqualizerSettings(
                preset = _audioEffectsState.value.selectedPreset,
                bassStrength = _audioEffectsState.value.bassBoostStrength,
                trebleMb = _audioEffectsState.value.trebleLevel
            )
        } catch (e: Exception) {
            Log.w(TAG, "Hardware AudioEffect unavailable on this device: ${e.message}")
            _audioEffectsState.value = _audioEffectsState.value.copy(isSupported = false)
        }
    }

    fun applyEqualizerSettings(preset: String, bassStrength: Int, trebleMb: Int) {
        val current = _audioEffectsState.value
        val clampedBass = bassStrength.coerceIn(0, 1000)
        val clampedTreble = trebleMb.coerceIn(current.minBandLevelMb, current.maxBandLevelMb)
        _audioEffectsState.value = current.copy(
            selectedPreset = preset,
            bassBoostStrength = clampedBass,
            trebleLevel = clampedTreble
        )

        val eq = equalizer ?: return
        val bass = bassBoost
        try {
            if (bass != null && bass.strengthSupported) {
                bass.setStrength(clampedBass.toShort())
            }
            val bands = eq.numberOfBands.toInt()
            if (bands > 0) {
                val baseCurve = when (preset) {
                    "Pop" -> listOf(150, 450, 300, 150, 350)
                    "Rock" -> listOf(500, 300, -150, 300, 550)
                    "Classical" -> listOf(400, 200, -100, 250, 450)
                    "Jazz" -> listOf(350, 250, -150, 350, 400)
                    "Custom" -> current.bandLevels
                    else -> List(bands) { 0 }
                }
                val newLevels = mutableListOf<Int>()
                for (i in 0 until bands) {
                    val base = baseCurve.getOrElse(i) { 0 }
                    val adjusted = if (i == bands - 1 && preset != "Custom") {
                        (base + clampedTreble / 2).coerceIn(current.minBandLevelMb, current.maxBandLevelMb)
                    } else {
                        base.coerceIn(current.minBandLevelMb, current.maxBandLevelMb)
                    }
                    eq.setBandLevel(i.toShort(), adjusted.toShort())
                    newLevels.add(adjusted)
                }
                _audioEffectsState.value = _audioEffectsState.value.copy(bandLevels = newLevels)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed applying EQ settings: ${e.message}")
        }
    }

    fun setCustomBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _audioEffectsState.value
        val eq = equalizer ?: return
        try {
            val clamped = levelMb.coerceIn(current.minBandLevelMb, current.maxBandLevelMb)
            if (bandIndex in 0 until eq.numberOfBands.toInt()) {
                eq.setBandLevel(bandIndex.toShort(), clamped.toShort())
                val updated = current.bandLevels.toMutableList()
                if (bandIndex < updated.size) {
                    updated[bandIndex] = clamped
                }
                _audioEffectsState.value = current.copy(
                    selectedPreset = "Custom",
                    bandLevels = updated
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed setting custom EQ band: ${e.message}")
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        activeServiceRef = null
        releaseAudioEffects()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        exoPlayer = null
        super.onDestroy()
    }

    private fun releaseAudioEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
    }

    companion object {
        private const val TAG = "ResonancePlaybackSvc"
        private val _audioEffectsState = MutableStateFlow(AudioEffectsState())
        val audioEffectsState: StateFlow<AudioEffectsState> = _audioEffectsState.asStateFlow()

        @Volatile
        var activeServiceRef: ResonancePlaybackService? = null
            private set
    }
}
