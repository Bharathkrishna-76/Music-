package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesDataStore
import com.example.domain.model.AudioQuality
import com.example.domain.model.Song
import com.example.service.AudioEffectsState
import com.example.service.PlaybackController
import com.example.service.PlaybackSnapshot
import com.example.service.ResonancePlaybackService
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val playbackController: PlaybackController,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    val playbackState: StateFlow<PlaybackSnapshot> = playbackController.state
    val audioEffectsState: StateFlow<AudioEffectsState> = ResonancePlaybackService.audioEffectsState

    init {
        playbackController.connect()
    }

    fun playSong(
        song: Song,
        queue: List<Song> = listOf(song),
        preferredQuality: AudioQuality = AudioQuality.HIGH,
        startPositionMs: Long = 0L
    ) {
        val list = if (queue.any { it.id == song.id }) queue else listOf(song)
        val index = list.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        viewModelScope.launch {
            val settings = preferencesDataStore.settingsFlow.first()
            playbackController.playQueue(
                songs = list,
                startIndex = index,
                preferredQuality = preferredQuality,
                backendBaseUrl = settings.backendBaseUrl,
                allowPublicTestingMode = settings.publicDriveTestingEnabled,
                startPositionMs = startPositionMs
            )
        }
    }

    fun retryPlayback(preferredQuality: AudioQuality = AudioQuality.HIGH) {
        viewModelScope.launch {
            val settings = preferencesDataStore.settingsFlow.first()
            playbackController.retryCurrent(
                preferredQuality = preferredQuality,
                backendBaseUrl = settings.backendBaseUrl,
                allowPublicTestingMode = settings.publicDriveTestingEnabled
            )
        }
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun seekTo(ms: Long) = playbackController.seekTo(ms)
    fun next() = playbackController.next()
    fun previous() = playbackController.previous()
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun moveQueueItem(from: Int, to: Int) = playbackController.moveQueueItem(from, to)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun playQueueIndex(index: Int) = playbackController.seekToQueueIndex(index)
    fun startSleepTimer(minutes: Int) = playbackController.startSleepTimer(minutes)
    fun cancelSleepTimer() = playbackController.cancelSleepTimer()
    fun setSpeedAndPitch(speed: Float, pitch: Float) = playbackController.setSpeedAndPitch(speed, pitch)
    fun setLoopPointA(ms: Long? = null) = playbackController.setLoopPointA(ms)
    fun setLoopPointB(ms: Long? = null) = playbackController.setLoopPointB(ms)
    fun clearLoopPoints() = playbackController.clearLoopPoints()
    fun clearError() = playbackController.clearError()

    fun applyEqualizerPreset(preset: String, bassStrength: Int, trebleMb: Int) {
        ResonancePlaybackService.activeServiceRef?.applyEqualizerSettings(preset, bassStrength, trebleMb)
        viewModelScope.launch {
            preferencesDataStore.saveEqSettings(preset, bassStrength, trebleMb)
        }
    }

    fun setCustomBand(bandIndex: Int, levelMb: Int) {
        ResonancePlaybackService.activeServiceRef?.setCustomBandLevel(bandIndex, levelMb)
    }

    fun shareSong(context: Context, song: Song) {
        // Never include private Google Drive URLs or file IDs in shared links
        val deepLink = "resonance://song/${song.id}"
        val text = buildString {
            append("Listen to \"${song.title}\" by ${song.artistName}")
            song.albumTitle?.takeIf { it.isNotBlank() }?.let { append(" ($it)") }
            append(" on Resonance.\nOpen in app: $deepLink")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${song.title} — ${song.artistName}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Track"))
    }

    override fun onCleared() {
        super.onCleared()
        playbackController.release()
    }
}
