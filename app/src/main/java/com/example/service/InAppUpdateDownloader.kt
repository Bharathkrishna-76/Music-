package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.domain.update.AppUpdateChecker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateDownloadState

    data class ReadyToInstall(
        val apkFile: File,
        val fileSizeBytes: Long
    ) : UpdateDownloadState

    data class Error(
        val message: String
    ) : UpdateDownloadState
}

/**
 * Downloads GitHub Release APKs directly inside the app with real-time progress reporting,
 * cancellation, APK header verification, and handoff to Android's system Package Installer
 * via a scoped [FileProvider] without redirecting to Chrome.
 */
class InAppUpdateDownloader {

    private val _state = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val state: StateFlow<UpdateDownloadState> = _state.asStateFlow()

    private var activeJob: Job? = null
    @Volatile
    private var activeCall: Call? = null
    @Volatile
    private var activePartFile: File? = null

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun startDownload(
        context: Context,
        rawUrl: String,
        versionCode: Int,
        scope: CoroutineScope,
        onDownloadCompleted: (File) -> Unit
    ) {
        val safeUrl = AppUpdateChecker.resolveDirectDownloadUrl(rawUrl)
        if (safeUrl == null) {
            _state.value = UpdateDownloadState.Error("Invalid HTTPS update link.")
            return
        }

        cancelDownload()

        val appContext = context.applicationContext
        _state.value = UpdateDownloadState.Downloading(
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = -1L
        )

        activeJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val updatesDir = File(appContext.cacheDir, "app_updates").apply { mkdirs() }
                    // Clean up previous cached updates so cache stays lean
                    updatesDir.listFiles()?.forEach { oldFile ->
                        runCatching { oldFile.delete() }
                    }

                    val targetFile = File(updatesDir, "resonance-update-v$versionCode.apk")
                    val partFile = File(updatesDir, "resonance-update-v$versionCode.apk.part")
                    activePartFile = partFile

                    val request = Request.Builder()
                        .url(safeUrl)
                        .header("User-Agent", "Resonance-Android-Updater")
                        .header("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                        .get()
                        .build()

                    val call = client.newCall(request)
                    activeCall = call

                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Download failed (HTTP ${response.code}).")
                        }
                        val body = response.body ?: throw IllegalStateException("Empty download response.")
                        val totalBytes = body.contentLength()
                        var downloadedBytes = 0L
                        var lastEmitTimeMs = 0L
                        var lastEmitPercent = -1

                        body.byteStream().use { input ->
                            FileOutputStream(partFile).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                var firstChunkChecked = false
                                while (true) {
                                    if (!isActive) {
                                        throw CancellationException("Download cancelled")
                                    }
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    if (!firstChunkChecked && read >= 4) {
                                        val isZipApk = buffer[0] == 0x50.toByte() &&
                                            buffer[1] == 0x4B.toByte() &&
                                            buffer[2] == 0x03.toByte() &&
                                            buffer[3] == 0x04.toByte()
                                        if (!isZipApk) {
                                            throw IllegalStateException("Server did not return a valid APK file.")
                                        }
                                        firstChunkChecked = true
                                    }
                                    output.write(buffer, 0, read)
                                    downloadedBytes += read

                                    val now = System.currentTimeMillis()
                                    val pct = if (totalBytes > 0L) {
                                        ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    } else {
                                        -1
                                    }
                                    if (pct != lastEmitPercent || now - lastEmitTimeMs >= 90L) {
                                        lastEmitPercent = pct
                                        lastEmitTimeMs = now
                                        _state.value = UpdateDownloadState.Downloading(
                                            progressPercent = pct.coerceAtLeast(0),
                                            downloadedBytes = downloadedBytes,
                                            totalBytes = totalBytes
                                        )
                                    }
                                }
                                output.flush()
                            }
                        }

                        if (downloadedBytes < 100_000L) {
                            throw IllegalStateException("Downloaded file is too small to be a valid APK.")
                        }
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!partFile.renameTo(targetFile)) {
                        partFile.copyTo(targetFile, overwrite = true)
                        partFile.delete()
                    }
                    activePartFile = null
                    targetFile
                }
            }

            activeCall = null
            result.onSuccess { apkFile ->
                _state.value = UpdateDownloadState.ReadyToInstall(
                    apkFile = apkFile,
                    fileSizeBytes = apkFile.length()
                )
                onDownloadCompleted(apkFile)
            }.onFailure { err ->
                activePartFile?.let { runCatching { it.delete() } }
                activePartFile = null
                if (err is CancellationException) {
                    _state.value = UpdateDownloadState.Idle
                } else {
                    _state.value = UpdateDownloadState.Error(
                        err.message?.takeIf { it.isNotBlank() } ?: "Unable to download update."
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        runCatching { activeCall?.cancel() }
        activeCall = null
        activeJob?.cancel()
        activeJob = null
        activePartFile?.let { runCatching { it.delete() } }
        activePartFile = null
        _state.value = UpdateDownloadState.Idle
    }

    fun reset() {
        cancelDownload()
    }

    companion object {
        fun canInstallPackages(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            } else {
                true
            }
        }

        fun createUnknownSourcesSettingsIntent(context: Context): Intent {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                )
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }
        }

        fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
            return runCatching {
                require(apkFile.exists() && apkFile.length() > 0L) {
                    "Update APK file is missing."
                }
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.updateprovider",
                    apkFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
            }
        }

        fun formatMegabytes(bytes: Long): String {
            if (bytes <= 0L) return "0.0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return String.format(Locale.US, "%.1f MB", mb)
        }
    }
}
