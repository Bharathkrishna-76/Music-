package com.example.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.update.AppUpdateChecker
import com.example.domain.update.AppUpdateDecision
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.VioletPrimary

/**
 * Opens the direct APK download URL using standard [Intent.ACTION_VIEW].
 */
fun openExternalUpdateUrl(context: Context, rawUrl: String): Boolean {
    val safeUrl = AppUpdateChecker.resolveDirectDownloadUrl(rawUrl) ?: return false
    val uri = Uri.parse(safeUrl)
    return runCatching {
        val baseIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (safeUrl.contains("drive.usercontent.google.com", ignoreCase = true) ||
            safeUrl.contains(".apk", ignoreCase = true)
        ) {
            val browserPackage = resolvePreferredBrowserPackage(context)
            if (!browserPackage.isNullOrBlank()) {
                val browserIntent = Intent(baseIntent).setPackage(browserPackage)
                val started = runCatching {
                    context.startActivity(browserIntent)
                    true
                }.getOrDefault(false)
                if (started) return@runCatching true
            }
        }
        context.startActivity(baseIntent)
        true
    }.onFailure {
        Toast.makeText(context, "Unable to open update download on this device.", Toast.LENGTH_SHORT).show()
    }.getOrDefault(false)
}

/**
 * Opens the system Downloads screen via [DownloadManager.ACTION_VIEW_DOWNLOADS] so the user
 * can tap the downloaded APK and install it via Android's system Package Installer.
 */
fun openSystemDownloads(context: Context): Boolean {
    return runCatching {
        val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.onFailure {
        Toast.makeText(
            context,
            "Open your notification bar or Files → Downloads to install the update.",
            Toast.LENGTH_LONG
        ).show()
    }.getOrDefault(false)
}

@Suppress("DEPRECATION")
private fun resolvePreferredBrowserPackage(context: Context): String? {
    return runCatching {
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        val pm = context.packageManager
        val defaultResolve = pm.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)
        val defaultPkg = defaultResolve?.activityInfo?.packageName
        if (!defaultPkg.isNullOrBlank() &&
            defaultPkg != "android" &&
            !defaultPkg.contains("docs", ignoreCase = true)
        ) {
            return@runCatching defaultPkg
        }
        val candidates = pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
            .mapNotNull { it.activityInfo?.packageName }
            .filter { pkg -> pkg != "android" && !pkg.contains("docs", ignoreCase = true) }
        candidates.firstOrNull { it == "com.android.chrome" } ?: candidates.firstOrNull()
    }.getOrNull()
}

/**
 * Clean, simple Home Screen update pop-up displaying what changed in the new workflow release
 * with clear "Install & Update" and "Later" options.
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
    val neu = LocalNeumorphicColors.current
    val config = update.config
    val canDismiss = isPreview || !config.isMandatory || isAdmin
    var downloadTriggered by rememberSaveable(config.latestVersionCode, isPreview) {
        mutableStateOf(false)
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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (downloadTriggered) {
                                    listOf(EmeraldSuccess.copy(alpha = 0.28f), CyanAccent.copy(alpha = 0.22f))
                                } else {
                                    listOf(VioletPrimary.copy(alpha = 0.24f), CyanAccent.copy(alpha = 0.22f))
                                }
                            )
                        )
                ) {
                    Icon(
                        imageVector = if (downloadTriggered) Icons.Filled.InstallMobile else Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = if (downloadTriggered) EmeraldSuccess else VioletPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (downloadTriggered) "Ready to Install" else "App Update Available",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VioletPrimary.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NewReleases,
                                contentDescription = null,
                                tint = VioletPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            val versionPillText = if (update.installedVersionName.equals(config.latestVersionName, ignoreCase = true)) {
                                "v${update.installedVersionName} (Build ${update.installedVersionCode})  →  Build ${config.latestVersionCode}"
                            } else {
                                "v${update.installedVersionName}  →  v${config.latestVersionName} (Build ${config.latestVersionCode})"
                            }
                            Text(
                                text = versionPillText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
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

                // What's New / Changes Done
                val changesText = config.releaseNotes
                    .lineSequence()
                    .filterNot { it.trim().startsWith("###") }
                    .joinToString("\n")
                    .trim()
                    .ifBlank { "• Latest improvements, new features & bug fixes" }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "WHAT'S NEW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = neu.accent
                        )
                        Text(
                            text = changesText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = neu.textPrimary
                        )
                    }
                }

                // Primary Action: Install & Update -> Open Downloads to Install
                AnimatedContent(
                    targetState = downloadTriggered,
                    label = "update_action_state"
                ) { started ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!started) {
                            Button(
                                onClick = {
                                    if (isPreview) {
                                        downloadTriggered = true
                                    } else if (openExternalUpdateUrl(context, config.downloadUrl)) {
                                        downloadTriggered = true
                                        onUpdateNow()
                                    }
                                },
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
                                    text = "Install & Update",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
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
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Download started. Tap below to open Downloads and install Resonance v${config.latestVersionName}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = neu.textPrimary
                                    )
                                }
                            }

                            Button(
                                onClick = { openSystemDownloads(context) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldSuccess,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("app_update_open_downloads_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Open Downloads to Install",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            TextButton(
                                onClick = {
                                    if (!isPreview) {
                                        openExternalUpdateUrl(context, config.downloadUrl)
                                    }
                                },
                                modifier = Modifier.testTag("app_update_redownload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = VioletPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Download Again",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VioletPrimary
                                )
                            }
                        }
                    }
                }

                if (canDismiss) {
                    OutlinedButton(
                        onClick = onLater,
                        shape = RoundedCornerShape(14.dp),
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
        }
    }
}
