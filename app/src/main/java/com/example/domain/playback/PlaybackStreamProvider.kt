package com.example.domain.playback

import android.net.Uri
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadStatus
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.AudioQuality
import com.example.domain.model.PlaybackMode
import com.example.domain.model.Song
import java.io.File

sealed interface PlaybackSourceResolution {
    data class Ready(
        val uri: Uri,
        val requiresAuthHeader: Boolean,
        val isOfflineLocal: Boolean,
        val isTestingMode: Boolean
    ) : PlaybackSourceResolution

    data class Unavailable(val message: String) : PlaybackSourceResolution
}

/**
 * Modular playback provider interface so Google Drive backend streaming can be
 * swapped for another private storage provider without changing UI or player layers.
 */
interface PlaybackStreamProvider {
    suspend fun resolvePlaybackSource(
        song: Song,
        preferredQuality: AudioQuality,
        backendBaseUrl: String,
        allowPublicTestingMode: Boolean
    ): PlaybackSourceResolution
}

class DriveAwarePlaybackStreamProvider(
    private val downloadDao: DownloadDao
) : PlaybackStreamProvider {

    override suspend fun resolvePlaybackSource(
        song: Song,
        preferredQuality: AudioQuality,
        backendBaseUrl: String,
        allowPublicTestingMode: Boolean
    ): PlaybackSourceResolution {
        // 1. Prefer verified offline downloaded file if present on disk
        val downloaded = downloadDao.getById(song.id)
        if (downloaded != null && downloaded.status == DownloadStatus.COMPLETED.raw) {
            val file = File(downloaded.localFilePath)
            if (file.exists() && file.length() > 0L) {
                return PlaybackSourceResolution.Ready(
                    uri = Uri.fromFile(file),
                    requiresAuthHeader = false,
                    isOfflineLocal = true,
                    isTestingMode = false
                )
            }
        }

        // 2. Secure Production Backend Mode (Authenticated Firebase ID Token + Range streaming)
        val cleanBase = backendBaseUrl.trim().trimEnd('/')
        if (cleanBase.startsWith("https://") || cleanBase.startsWith("http://10.0.2.2") || cleanBase.startsWith("http://127.0.0.1")) {
            val selectedQuality = if (song.availableQualities.contains(preferredQuality.raw)) {
                preferredQuality.raw
            } else {
                song.availableQualities.firstOrNull() ?: AudioQuality.HIGH.raw
            }
            val uri = Uri.parse("$cleanBase/api/stream/${song.id}?quality=$selectedQuality")
            return PlaybackSourceResolution.Ready(
                uri = uri,
                requiresAuthHeader = true,
                isOfflineLocal = false,
                isTestingMode = false
            )
        }

        // 3. Direct Google Drive Streaming (used seamlessly when no custom backend URL is set)
        if (!song.publicTestFileId.isNullOrBlank()) {
            val raw = song.publicTestFileId.trim()
            val streamUrl = if (raw.startsWith("http://") || raw.startsWith("https://")) {
                val parsed = DriveLinkParser.extractAndValidate(raw)
                if (parsed is DriveLinkParser.ParseResult.Valid) {
                    DriveLinkParser.buildPublicTestingStreamUrl(parsed.fileId)
                } else {
                    raw
                }
            } else {
                val parsed = DriveLinkParser.extractAndValidate(raw)
                if (parsed is DriveLinkParser.ParseResult.Valid) {
                    DriveLinkParser.buildPublicTestingStreamUrl(parsed.fileId)
                } else {
                    DriveLinkParser.buildPublicTestingStreamUrl(raw)
                }
            }
            return PlaybackSourceResolution.Ready(
                uri = Uri.parse(streamUrl),
                requiresAuthHeader = false,
                isOfflineLocal = false,
                isTestingMode = song.playbackMode == PlaybackMode.PUBLIC_TEST.raw || allowPublicTestingMode
            )
        }

        // 4. Honest error when neither backend endpoint nor Google Drive file ID is available
        return PlaybackSourceResolution.Unavailable(
            "Audio stream unavailable for this track. Please update the Google Drive link in Admin Studio."
        )
    }
}
