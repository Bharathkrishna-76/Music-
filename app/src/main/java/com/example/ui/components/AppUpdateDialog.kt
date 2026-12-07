package com.example.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.update.AppUpdateChecker
import com.example.domain.update.AppUpdateDecision
import com.example.service.InAppUpdateDownloader
import com.example.service.UpdateDownloadState
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import java.io.File

/**
 * Fallback helper kept for external links if needed elsewhere.
 */
fun openExternalUpdateUrl(context: Context, rawUrl: String): Boolean {
    val safeUrl = AppUpdateChecker.resolveDirectDownloadUrl(rawUrl) ?: return false
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.onFailure {
        Toast.makeText(context, "Unable to open update link on this device.", Toast.LENGTH_SHORT).show()
    }.getOrDefault(false)
}

fun openSystemDownloads(context: Context): Boolean {
    return runCatching {
        val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

/**
 * In-app Update Pop-up with live download progress (MB + percentage), cancellation, and direct
 * Android Package Installer handoff—no Chrome browser redirect required.
 */
@Composable
fun AppUpdateDialog(
    update: AppUpdateDecision.UpdateAvailable,
    isAdmin: Boolean = false,
    isPreview: Boolean = false,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onSkipVersion: () -> Unit = {},
    onManageInAdmin: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val neu = LocalNeumorphicColors.current
    val config = update.config

    val downloader = remember(config.latestVersionCode, config.downloadUrl) {
        InAppUpdateDownloader()
    }
    val downloadState by downloader.state.collectAsStateWithLifecycle()
    var needsInstallPermission by remember(config.latestVersionCode) { mutableStateOf(false) }
    var installError by remember(config.latestVersionCode) { mutableStateOf<String?>(null) }
    var pendingInstallFile by remember(config.latestVersionCode) { mutableStateOf<File?>(null) }

    val triggerInstall: (File) -> Unit = remember(context) {
        { apkFile ->
            installError = null
            if (InAppUpdateDownloader.canInstallPackages(context)) {
                needsInstallPermission = false
                pendingInstallFile = apkFile
                onUpdateNow()
                InAppUpdateDownloader.launchApkInstaller(context, apkFile)
                    .onFailure { err ->
                        installError = err.message ?: "Unable to launch Android installer."
                    }
            } else {
                needsInstallPermission = true
                pendingInstallFile = apkFile
            }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = pendingInstallFile
            ?: (downloadState as? UpdateDownloadState.ReadyToInstall)?.apkFile
        if (InAppUpdateDownloader.canInstallPackages(context)) {
            needsInstallPermission = false
            if (apk != null && apk.exists()) {
                triggerInstall(apk)
            }
        } else {
            needsInstallPermission = true
        }
    }

    DisposableEffect(downloader) {
        onDispose {
            if (downloader.state.value is UpdateDownloadState.Downloading) {
                downloader.cancelDownload()
            }
        }
    }

    val isDownloading = downloadState is UpdateDownloadState.Downloading
    val canDismiss = !isDownloading && (isPreview || !config.isMandatory || isAdmin)

    val startInAppDownload: () -> Unit = {
        installError = null
        needsInstallPermission = false
        if (!isPreview) {
            downloader.startDownload(
                context = context,
                rawUrl = config.downloadUrl,
                versionCode = config.latestVersionCode,
                scope = scope,
                onDownloadCompleted = { apkFile ->
                    triggerInstall(apkFile)
                }
            )
        }
    }

    Dialog(
        onDismissRequest = {
            if (canDismiss) onLater()
        },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("app_update_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row matching clean update sheet design
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    when (downloadState) {
                                        is UpdateDownloadState.ReadyToInstall -> listOf(EmeraldSuccess, CyanAccent)
                                        is UpdateDownloadState.Error -> listOf(RoseFavourite, VioletPrimary)
                                        else -> listOf(VioletPrimary, CyanAccent)
                                    }
                                )
                            )
                    ) {
                        Icon(
                            imageVector = when (downloadState) {
                                is UpdateDownloadState.ReadyToInstall -> Icons.Filled.InstallMobile
                                is UpdateDownloadState.Error -> Icons.Filled.ErrorOutline
                                else -> Icons.Filled.SystemUpdate
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Resonance",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = VioletPrimary
                        )
                        Text(
                            text = when (downloadState) {
                                is UpdateDownloadState.ReadyToInstall -> "Ready to Install"
                                else -> "New Update Available"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary
                        )
                    }
                }

                Text(
                    text = "A newer version is ready with improvements and fixes. Your playlists, streaks, and account remain safe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary
                )

                // Installed -> Latest Version Card
                val sameVersionName = update.installedVersionName.equals(config.latestVersionName, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = "Installed",
                                style = MaterialTheme.typography.labelSmall,
                                color = neu.textSecondary
                            )
                            Text(
                                text = if (sameVersionName) {
                                    "v${update.installedVersionName} (#${update.installedVersionCode})"
                                } else {
                                    "v${update.installedVersionName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = neu.textPrimary
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = VioletPrimary,
                            modifier = Modifier.size(20.dp)
                        )

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Latest",
                                style = MaterialTheme.typography.labelSmall,
                                color = VioletPrimary
                            )
                            Text(
                                text = if (sameVersionName) {
                                    "v${config.latestVersionName} (#${config.latestVersionCode})"
                                } else {
                                    "v${config.latestVersionName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = VioletPrimary
                            )
                        }
                    }
                }

                if (config.screenshotUrl.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.22f)),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_update_screenshot_preview")
                    ) {
                        ResonanceArtwork(
                            imageUrl = config.screenshotUrl,
                            contentDescription = "Preview for Resonance v${config.latestVersionName}",
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                    }
                }

                // What's New Card
                val changesText = config.releaseNotes
                    .lineSequence()
                    .filterNot { it.trim().startsWith("###") }
                    .joinToString("\n")
                    .trim()
                    .ifBlank { "• Latest improvements, new features & bug fixes" }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "What's New",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary
                        )
                        Text(
                            text = changesText,
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary
                        )
                    }
                }

                // Live Download Progress / Install Action Section
                AnimatedContent(
                    targetState = downloadState,
                    label = "in_app_update_download_state"
                ) { state ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (state) {
                            UpdateDownloadState.Idle -> {
                                Button(
                                    onClick = startInAppDownload,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VioletPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("app_update_download_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Download & Install",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (canDismiss) {
                                    OutlinedButton(
                                        onClick = onLater,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("app_update_later_button")
                                    ) {
                                        Text(
                                            text = "Later",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }

                            is UpdateDownloadState.Downloading -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Downloading update...",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = neu.textPrimary
                                        )
                                        val sizeLabel = if (state.totalBytes > 0L) {
                                            "${state.progressPercent}% • ${InAppUpdateDownloader.formatMegabytes(state.downloadedBytes)} / ${InAppUpdateDownloader.formatMegabytes(state.totalBytes)}"
                                        } else {
                                            InAppUpdateDownloader.formatMegabytes(state.downloadedBytes)
                                        }
                                        Text(
                                            text = sizeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = VioletPrimary
                                        )
                                    }

                                    if (state.totalBytes > 0L) {
                                        LinearProgressIndicator(
                                            progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                                            color = VioletPrimary,
                                            trackColor = VioletPrimary.copy(alpha = 0.16f),
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(50))
                                                .testTag("app_update_progress_bar")
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            color = VioletPrimary,
                                            trackColor = VioletPrimary.copy(alpha = 0.16f),
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(50))
                                                .testTag("app_update_progress_bar")
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { downloader.cancelDownload() },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("app_update_cancel_download_button")
                                ) {
                                    Text(
                                        text = "Cancel Download",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VioletPrimary
                                    )
                                }
                            }

                            is UpdateDownloadState.ReadyToInstall -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = EmeraldSuccess.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (needsInstallPermission) Icons.Filled.Security else Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (needsInstallPermission) {
                                                "Download complete (${InAppUpdateDownloader.formatMegabytes(state.fileSizeBytes)}). Tap below to allow Resonance to install updates."
                                            } else {
                                                "Download complete (${InAppUpdateDownloader.formatMegabytes(state.fileSizeBytes)}). Ready to install Resonance v${config.latestVersionName}."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = neu.textPrimary
                                        )
                                    }
                                }

                                if (!installError.isNullOrBlank()) {
                                    Text(
                                        text = installError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoseFavourite,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (needsInstallPermission && !InAppUpdateDownloader.canInstallPackages(context)) {
                                            runCatching {
                                                unknownSourcesLauncher.launch(
                                                    InAppUpdateDownloader.createUnknownSourcesSettingsIntent(context)
                                                )
                                            }.onFailure {
                                                installError = "Enable 'Install unknown apps' for Resonance in Settings, then tap Install."
                                            }
                                        } else {
                                            triggerInstall(state.apkFile)
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSuccess,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("app_update_install_now_button")
                                ) {
                                    Icon(
                                        imageVector = if (needsInstallPermission) Icons.Filled.Security else Icons.Filled.InstallMobile,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (needsInstallPermission) {
                                            "Allow & Install Update"
                                        } else {
                                            "Install Update"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (canDismiss) {
                                    OutlinedButton(
                                        onClick = onLater,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("app_update_later_button")
                                    ) {
                                        Text(
                                            text = "Later",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }

                            is UpdateDownloadState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = RoseFavourite.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, RoseFavourite.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = RoseFavourite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = neu.textPrimary
                                        )
                                    }
                                }

                                Button(
                                    onClick = startInAppDownload,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VioletPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("app_update_retry_download_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Retry Download",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (canDismiss) {
                                    TextButton(
                                        onClick = onLater,
                                        modifier = Modifier.testTag("app_update_later_button")
                                    ) {
                                        Text("Later", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                // Data preservation footer note
                Text(
                    text = "All playlists, streaks, settings, and your signed-in account stay preserved during update.",
                    style = MaterialTheme.typography.labelSmall,
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
