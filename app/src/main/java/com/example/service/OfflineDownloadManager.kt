package com.example.service

import android.content.Context
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedSongEntity
import com.example.data.remote.AuthRepository
import com.example.domain.model.AudioQuality
import com.example.domain.model.Song
import com.example.domain.playback.PlaybackSourceResolution
import com.example.domain.playback.PlaybackStreamProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class OfflineDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val streamProvider: PlaybackStreamProvider,
    private val authRepository: AuthRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Private app-internal storage vault inside the APK sandbox (`context.filesDir`).
     * Never exposed to public Downloads/Music folders or external media scanners.
     */
    private val downloadDir: File by lazy {
        File(context.filesDir, "resonance_vault").apply {
            mkdirs()
            val noMedia = File(this, ".nomedia")
            if (!noMedia.exists()) {
                runCatching { noMedia.createNewFile() }
            }
        }
    }

    private val legacyDownloadDir: File by lazy {
        File(context.filesDir, "offline_audio")
    }

    fun observeDownloads(): Flow<List<DownloadedSongEntity>> = downloadDao.observeDownloads()

    fun startOrResumeDownload(
        song: Song,
        preferredQuality: AudioQuality,
        backendBaseUrl: String,
        allowPublicTestingMode: Boolean,
        onError: (String) -> Unit
    ) {
        if (!song.downloadAllowed) {
            onError("Offline downloads are disabled for this composition.")
            return
        }
        if (activeJobs[song.id]?.isActive == true) return

        val job = scope.launch {
            val safeId = song.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val targetFile = File(downloadDir, "${safeId}.rso")
            val existing = downloadDao.getById(song.id)
            val existingBytes = if (targetFile.exists()) targetFile.length() else 0L

            val resolution = streamProvider.resolvePlaybackSource(
                song = song,
                preferredQuality = preferredQuality,
                backendBaseUrl = backendBaseUrl,
                allowPublicTestingMode = allowPublicTestingMode
            )

            if (resolution !is PlaybackSourceResolution.Ready) {
                val err = (resolution as? PlaybackSourceResolution.Unavailable)?.message
                    ?: "Download source unavailable."
                onError(err)
                return@launch
            }
            if (resolution.isOfflineLocal) return@launch

            downloadDao.upsert(
                DownloadedSongEntity(
                    songId = song.id,
                    title = song.title,
                    artistName = song.artistName,
                    albumTitle = song.albumTitle,
                    genre = song.genre,
                    language = song.language,
                    coverImageUrl = song.coverImageUrl,
                    localFilePath = targetFile.absolutePath,
                    durationMs = song.durationMs,
                    audioQuality = preferredQuality.raw,
                    bytesDownloaded = existingBytes,
                    totalBytes = existing?.totalBytes ?: 0L,
                    status = DownloadStatus.DOWNLOADING.raw,
                    lyrics = song.lyrics,
                    downloadedAtMs = System.currentTimeMillis()
                )
            )

            try {
                var currentExistingBytes = existingBytes
                val resolvedUrl = resolution.uri.toString()
                val isSecureHttps = resolvedUrl.startsWith("https://", ignoreCase = true)
                val requestBuilder = Request.Builder().url(resolvedUrl)
                if (resolution.requiresAuthHeader && isSecureHttps) {
                    val token = authRepository.getFreshIdToken()
                    if (!token.isNullOrBlank()) {
                        requestBuilder.header("Authorization", "Bearer $token")
                    }
                }
                if (currentExistingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$currentExistingBytes-")
                }

                var activeResponse = client.newCall(requestBuilder.build()).execute()
                // If partial file is corrupted, past EOF, or server rejected byte range (HTTP 416)
                if (activeResponse.code == 416 && currentExistingBytes > 0L) {
                    activeResponse.close()
                    runCatching { targetFile.delete() }
                    currentExistingBytes = 0L
                    val freshBuilder = Request.Builder().url(resolvedUrl)
                    if (resolution.requiresAuthHeader && isSecureHttps) {
                        val token = authRepository.getFreshIdToken()
                        if (!token.isNullOrBlank()) {
                            freshBuilder.header("Authorization", "Bearer $token")
                        }
                    }
                    activeResponse = client.newCall(freshBuilder.build()).execute()
                }

                activeResponse.use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IllegalStateException("Server returned HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response body")
                    val append = response.code == 206 && currentExistingBytes > 0L
                    val contentLen = body.contentLength()
                    val totalBytes = if (append && contentLen > 0L) currentExistingBytes + contentLen else contentLen

                    var downloadedSoFar = if (append) currentExistingBytes else 0L
                    var lastReportTime = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile, append).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedSoFar += read

                                val now = System.currentTimeMillis()
                                if (now - lastReportTime > 300L) {
                                    lastReportTime = now
                                    downloadDao.upsert(
                                        DownloadedSongEntity(
                                            songId = song.id,
                                            title = song.title,
                                            artistName = song.artistName,
                                            albumTitle = song.albumTitle,
                                            genre = song.genre,
                                            language = song.language,
                                            coverImageUrl = song.coverImageUrl,
                                            localFilePath = targetFile.absolutePath,
                                            durationMs = song.durationMs,
                                            audioQuality = preferredQuality.raw,
                                            bytesDownloaded = downloadedSoFar,
                                            totalBytes = totalBytes,
                                            status = DownloadStatus.DOWNLOADING.raw,
                                            lyrics = song.lyrics,
                                            downloadedAtMs = now
                                        )
                                    )
                                }
                            }
                        }
                    }

                    downloadDao.upsert(
                        DownloadedSongEntity(
                            songId = song.id,
                            title = song.title,
                            artistName = song.artistName,
                            albumTitle = song.albumTitle,
                            genre = song.genre,
                            language = song.language,
                            coverImageUrl = song.coverImageUrl,
                            localFilePath = targetFile.absolutePath,
                            durationMs = song.durationMs,
                            audioQuality = preferredQuality.raw,
                            bytesDownloaded = downloadedSoFar,
                            totalBytes = downloadedSoFar.coerceAtLeast(totalBytes),
                            status = DownloadStatus.COMPLETED.raw,
                            lyrics = song.lyrics,
                            downloadedAtMs = System.currentTimeMillis()
                        )
                    )
                    ReleaseNotificationHelper.notifyDownloadCompleted(
                        context = context,
                        songTitle = song.title,
                        artistName = song.artistName
                    )
                }
            } catch (e: CancellationException) {
                val current = downloadDao.getById(song.id)
                if (current != null && current.status == DownloadStatus.DOWNLOADING.raw) {
                    downloadDao.upsert(current.copy(status = DownloadStatus.PAUSED.raw))
                }
                throw e
            } catch (e: Exception) {
                val current = downloadDao.getById(song.id)
                if (current != null) {
                    downloadDao.upsert(current.copy(status = DownloadStatus.FAILED.raw))
                }
                onError(e.localizedMessage ?: "Download failed.")
            } finally {
                activeJobs.remove(song.id)
            }
        }
        activeJobs[song.id] = job
    }

    fun pauseDownload(songId: String) {
        activeJobs.remove(songId)?.cancel()
        scope.launch {
            val existing = downloadDao.getById(songId) ?: return@launch
            if (existing.status == DownloadStatus.DOWNLOADING.raw) {
                downloadDao.upsert(existing.copy(status = DownloadStatus.PAUSED.raw))
            }
        }
    }

    fun cancelAndDeleteDownload(songId: String) {
        activeJobs.remove(songId)?.cancel()
        scope.launch {
            downloadDao.getById(songId)?.let { entity ->
                runCatching { File(entity.localFilePath).delete() }
            }
            downloadDao.deleteById(songId)
        }
    }

    fun deleteAllDownloads() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        scope.launch {
            downloadDir.listFiles()?.forEach { file ->
                if (file.name != ".nomedia") runCatching { file.delete() }
            }
            if (legacyDownloadDir.exists()) {
                legacyDownloadDir.listFiles()?.forEach { runCatching { it.delete() } }
            }
            downloadDao.deleteAll()
        }
    }
}
