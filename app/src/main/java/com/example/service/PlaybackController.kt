package com.example.service

import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.domain.model.AudioQuality
import com.example.domain.model.Song
import com.example.domain.playback.PlaybackSourceResolution
import com.example.domain.playback.PlaybackStreamProvider
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackSnapshot(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackError: String? = null,
    val isTestingStreamMode: Boolean = false,
    val isOfflinePlayback: Boolean = false,
    val sleepTimerRemainingMs: Long = 0L,
    val isOnline: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val loopStartMs: Long? = null,
    val loopEndMs: Long? = null
)

class PlaybackController(
    private val context: Context,
    private val streamProvider: PlaybackStreamProvider,
    private val onPlayStarted: suspend (Song) -> Unit = {},
    private val onPositionCheckpoint: suspend (Song, Long) -> Unit = { _, _ -> }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastCheckpointMs: Long = 0L

    private val _state = MutableStateFlow(PlaybackSnapshot(isOnline = checkCurrentOnline()))
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _state.value = _state.value.copy(isOnline = true)
        }

        override fun onLost(network: Network) {
            _state.value = _state.value.copy(isOnline = checkCurrentOnline())
        }
    }

    init {
        registerNetworkMonitor()
    }

    private fun checkCurrentOnline(): Boolean {
        val cm = connectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkMonitor() {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, ResonancePlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    attachPlayerListener(controller)
                    startPositionTicker()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    private fun attachPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val dur = controller.duration.takeIf { it > 0L } ?: _state.value.currentSong?.durationMs ?: 0L
                _state.value = _state.value.copy(
                    isBuffering = buffering,
                    durationMs = dur
                )
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val songId = mediaItem?.mediaId ?: return
                val queue = _state.value.queue
                val idx = queue.indexOfFirst { it.id == songId }
                if (idx >= 0) {
                    val song = queue[idx]
                    _state.value = _state.value.copy(
                        currentSong = song,
                        currentIndex = idx,
                        durationMs = controller.duration.takeIf { it > 0L } ?: song.durationMs,
                        playbackError = null,
                        loopStartMs = null,
                        loopEndMs = null
                    )
                    scope.launch { onPlayStarted(song) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val msg = if (!_state.value.isOnline && !_state.value.isOfflinePlayback) {
                    "No internet connection. Connect to the internet or play an offline download."
                } else {
                    "Audio playback error: ${error.localizedMessage ?: "Unable to stream track"}"
                }
                _state.value = _state.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    playbackError = msg
                )
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _state.value = _state.value.copy(shuffleEnabled = shuffleModeEnabled)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _state.value = _state.value.copy(repeatMode = repeatMode)
            }
        })
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _state.value.currentSong?.durationMs
                        ?: 0L
                    val cur = _state.value
                    val loopStart = cur.loopStartMs
                    val loopEnd = cur.loopEndMs
                    if (controller.isPlaying &&
                        InteractiveAudioMath.isValidLoopRange(loopStart, loopEnd) &&
                        pos >= loopEnd!!
                    ) {
                        controller.seekTo(loopStart!!)
                        _state.value = cur.copy(positionMs = loopStart, durationMs = dur)
                    } else {
                        _state.value = cur.copy(positionMs = pos, durationMs = dur)
                    }

                    val song = _state.value.currentSong
                    if (song != null && controller.isPlaying && kotlin.math.abs(pos - lastCheckpointMs) >= 10_000L) {
                        lastCheckpointMs = pos
                        launch { onPositionCheckpoint(song, pos) }
                    }
                }
                val hasActiveLoop = InteractiveAudioMath.isValidLoopRange(_state.value.loopStartMs, _state.value.loopEndMs)
                delay(if (hasActiveLoop) 220L else 500L)
            }
        }
    }

    fun playQueue(
        songs: List<Song>,
        startIndex: Int,
        preferredQuality: AudioQuality,
        backendBaseUrl: String,
        allowPublicTestingMode: Boolean,
        startPositionMs: Long = 0L
    ) {
        if (songs.isEmpty() || startIndex !in songs.indices) return
        val targetSong = songs[startIndex]

        scope.launch {
            _state.value = _state.value.copy(
                currentSong = targetSong,
                queue = songs,
                currentIndex = startIndex,
                isBuffering = true,
                playbackError = null
            )

            val resolvedItems = mutableListOf<MediaItem>()
            var targetTesting = false
            var targetOffline = false

            for ((idx, song) in songs.withIndex()) {
                when (val resolution = streamProvider.resolvePlaybackSource(
                    song = song,
                    preferredQuality = preferredQuality,
                    backendBaseUrl = backendBaseUrl,
                    allowPublicTestingMode = allowPublicTestingMode
                )) {
                    is PlaybackSourceResolution.Ready -> {
                        if (idx == startIndex) {
                            targetTesting = resolution.isTestingMode
                            targetOffline = resolution.isOfflineLocal
                        }
                        resolvedItems.add(buildMediaItem(song, resolution.uri, resolution.requiresAuthHeader))
                    }
                    is PlaybackSourceResolution.Unavailable -> {
                        if (idx == startIndex) {
                            _state.value = _state.value.copy(
                                isBuffering = false,
                                isPlaying = false,
                                playbackError = resolution.message
                            )
                            return@launch
                        }
                    }
                }
            }

            if (resolvedItems.isEmpty()) return@launch

            val controller = mediaController
            if (controller == null) {
                connect()
                delay(350L)
            }

            val activeController = mediaController ?: run {
                _state.value = _state.value.copy(
                    isBuffering = false,
                    playbackError = "Playback service is initializing. Tap Retry."
                )
                return@launch
            }

            val safeIndex = resolvedItems.indexOfFirst { it.mediaId == targetSong.id }.coerceAtLeast(0)
            val currentSpeed = _state.value.playbackSpeed
            val currentPitch = _state.value.playbackPitch
            _state.value = _state.value.copy(
                isTestingStreamMode = targetTesting,
                isOfflinePlayback = targetOffline,
                loopStartMs = null,
                loopEndMs = null
            )

            activeController.setMediaItems(resolvedItems, safeIndex, startPositionMs)
            activeController.setPlaybackParameters(PlaybackParameters(currentSpeed, currentPitch))
            activeController.prepare()
            activeController.play()
            lastCheckpointMs = startPositionMs
            onPlayStarted(targetSong)
        }
    }

    fun retryCurrent(
        preferredQuality: AudioQuality,
        backendBaseUrl: String,
        allowPublicTestingMode: Boolean
    ) {
        val current = _state.value
        val idx = current.currentIndex.takeIf { it in current.queue.indices } ?: return
        playQueue(
            songs = current.queue,
            startIndex = idx,
            preferredQuality = preferredQuality,
            backendBaseUrl = backendBaseUrl,
            allowPublicTestingMode = allowPublicTestingMode,
            startPositionMs = current.positionMs
        )
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
            _state.value.currentSong?.let { song ->
                scope.launch { onPositionCheckpoint(song, controller.currentPosition) }
            }
        } else {
            controller.play()
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _state.value = _state.value.copy(positionMs = positionMs.coerceAtLeast(0L))
    }

    fun next() {
        mediaController?.seekToNextMediaItem()
    }

    fun previous() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 4000L) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val nextMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = nextMode
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val current = _state.value.queue.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        mediaController?.moveMediaItem(fromIndex, toIndex)
        val newCurrentIdx = mediaController?.currentMediaItemIndex ?: _state.value.currentIndex
        _state.value = _state.value.copy(queue = current, currentIndex = newCurrentIdx)
    }

    fun removeFromQueue(index: Int) {
        val current = _state.value.queue.toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        mediaController?.removeMediaItem(index)
        _state.value = _state.value.copy(queue = current)
    }

    fun seekToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekTo(index, 0L)
            controller.play()
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.value = _state.value.copy(sleepTimerRemainingMs = 0L)
            return
        }
        val totalMs = minutes * 60_000L
        val endMs = System.currentTimeMillis() + totalMs
        sleepTimerJob = scope.launch {
            while (isActive) {
                val remaining = endMs - System.currentTimeMillis()
                if (remaining <= 0L) {
                    _state.value = _state.value.copy(sleepTimerRemainingMs = 0L)
                    mediaController?.pause()
                    break
                }
                _state.value = _state.value.copy(sleepTimerRemainingMs = remaining)
                delay(1000L)
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _state.value = _state.value.copy(sleepTimerRemainingMs = 0L)
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        val safeSpeed = InteractiveAudioMath.clampSpeed(speed)
        val safePitch = InteractiveAudioMath.clampPitch(pitch)
        mediaController?.setPlaybackParameters(PlaybackParameters(safeSpeed, safePitch))
        _state.value = _state.value.copy(
            playbackSpeed = safeSpeed,
            playbackPitch = safePitch
        )
    }

    fun setLoopPointA(explicitMs: Long? = null) {
        val pos = (explicitMs ?: mediaController?.currentPosition ?: _state.value.positionMs).coerceAtLeast(0L)
        val existingEnd = _state.value.loopEndMs
        val validEnd = existingEnd?.takeIf { it - pos >= 1_500L }
        _state.value = _state.value.copy(
            loopStartMs = pos,
            loopEndMs = validEnd
        )
    }

    fun setLoopPointB(explicitMs: Long? = null) {
        val pos = (explicitMs ?: mediaController?.currentPosition ?: _state.value.positionMs).coerceAtLeast(0L)
        val start = _state.value.loopStartMs ?: 0L
        if (pos - start >= 1_500L) {
            _state.value = _state.value.copy(
                loopStartMs = start,
                loopEndMs = pos
            )
            mediaController?.seekTo(start)
        }
    }

    fun clearLoopPoints() {
        _state.value = _state.value.copy(loopStartMs = null, loopEndMs = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(playbackError = null)
    }

    fun release() {
        positionTickerJob?.cancel()
        sleepTimerJob?.cancel()
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun buildMediaItem(song: Song, uri: Uri, requiresAuth: Boolean): MediaItem {
        val extras = Bundle().apply {
            putBoolean("requiresAuth", requiresAuth)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artistName)
            .setAlbumTitle(song.albumTitle ?: "Original Composition")
            .setArtworkUri(song.coverImageUrl.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }
}
