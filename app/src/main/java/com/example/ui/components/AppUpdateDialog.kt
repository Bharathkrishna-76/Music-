package com.example.ui.components

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.update.AppUpdateChecker
import com.example.domain.update.AppUpdateDecision
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.VioletPrimary

/**
 * Opens an external app update link in the user's web browser via standard [Intent.ACTION_VIEW]
 * (and rewrites Google Drive share URLs to `drive.usercontent.google.com` direct downloads so
 * Android phones never get trapped inside the Google Drive preview app).
 */
fun openExternalUpdateUrl(context: Context, rawUrl: String): Boolean {
    val safeUrl = AppUpdateChecker.resolveDirectDownloadUrl(rawUrl) ?: return false
    val uri = Uri.parse(safeUrl)
    return runCatching {
        val baseIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        // Explicitly prefer an installed web browser when opening direct APK downloads so OEM
        // Drive/file handlers don't intercept and stall the download.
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
        Toast.makeText(context, "Unable to open update link on this device.", Toast.LENGTH_SHORT).show()
    }.getOrDefault(false)
}

/**
 * Opens the system Downloads screen via standard zero-permission
 * [DownloadManager.ACTION_VIEW_DOWNLOADS] so the user can tap their downloaded APK
 * and install it with Android's built-in Package Installer.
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

@Composable
fun AppUpdateDialog(
    update: AppUpdateDecision.UpdateAvailable,
    isAdmin: Boolean = false,
    isPreview: Boolean = false,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onSkipVersion: () -> Unit,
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
            if (canDismiss) {
                onLater()
            }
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
                if (isPreview) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CyanAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "HOME POP-UP PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Header Badge Icon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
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
                        modifier = Modifier.size(34.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when {
                            downloadTriggered -> "Ready to Install Update"
                            config.isMandatory -> "Important App Update"
                            else -> "New Update Available"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    // Version comparison chip
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (config.isMandatory) AmberWarning.copy(alpha = 0.16f) else VioletPrimary.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NewReleases,
                                contentDescription = null,
                                tint = if (config.isMandatory) AmberWarning else VioletPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "v${update.installedVersionName} (Build ${update.installedVersionCode})  →  v${config.latestVersionName} (Build ${config.latestVersionCode})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (config.isMandatory) AmberWarning else VioletPrimary
                            )
                        }
                    }
                }

                // 3-Step Visual Update Workflow Stepper
                UpdateWorkflowStepper(activeStep = if (downloadTriggered) 2 else 1)

                // Optional Release Screenshot Preview Banner
                if (config.screenshotUrl.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.25f)),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_update_screenshot_preview")
                    ) {
                        ResonanceArtwork(
                            imageUrl = config.screenshotUrl,
                            contentDescription = "Preview screenshot for Resonance v${config.latestVersionName}",
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                    }
                }

                // Release Notes Panel
                if (config.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 160.dp)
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
                                text = config.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = neu.textPrimary
                            )
                        }
                    }
                }

                // Guided Action Section (Step 1: Download -> Step 2: Open Downloads to Install)
                AnimatedContent(
                    targetState = downloadTriggered,
                    label = "update_workflow_cta"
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
                                    text = "Download & Update Now",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "Opens your browser for a fast direct APK download. After it finishes, tap the notification or Open Downloads to install.",
                                style = MaterialTheme.typography.bodySmall,
                                color = neu.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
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
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Download started in your browser. Once finished, tap Open Downloads below and select the Resonance APK to install.",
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

                            OutlinedButton(
                                onClick = {
                                    if (!isPreview) {
                                        openExternalUpdateUrl(context, config.downloadUrl)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("app_update_redownload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = VioletPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Re-open Download in Browser",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VioletPrimary
                                )
                            }
                        }
                    }
                }

                // Auto-silence reassurance note
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Once updated to v${config.latestVersionName}, this pop-up will not appear again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textSecondary
                    )
                }

                TextButton(
                    onClick = {
                        val resolved = AppUpdateChecker.resolveDirectDownloadUrl(config.downloadUrl)
                            ?: config.downloadUrl
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Resonance Update Link", resolved))
                        Toast.makeText(
                            context,
                            "Direct download link copied — paste in Chrome if needed.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("app_update_copy_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = CyanAccent
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Copy Direct Browser Link",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent
                    )
                }

                // Admin bypass shortcut when a mandatory update is active
                if (config.isMandatory && isAdmin && !isPreview) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberWarning.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Admin Access: You can skip this mandatory update or open Admin Studio to turn it off / roll back.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.textPrimary
                                )
                            }
                            if (onManageInAdmin != null) {
                                OutlinedButton(
                                    onClick = onManageInAdmin,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("app_update_admin_manage_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Manage / Roll Back in Admin Studio",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AmberWarning
                                    )
                                }
                            }
                        }
                    }
                }

                // Secondary controls: shown for optional updates, preview mode, and ALWAYS shown for admins
                if (canDismiss) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onLater,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("app_update_later_button")
                        ) {
                            Text(
                                text = if (isPreview) "Close Preview" else "Later",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (!isPreview) {
                            TextButton(
                                onClick = onSkipVersion,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("app_update_skip_button")
                            ) {
                                Text(
                                    text = "Skip v${config.latestVersionName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = neu.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateWorkflowStepper(activeStep: Int) {
    val neu = LocalNeumorphicColors.current
    val steps = listOf(
        Triple(1, "Download", Icons.AutoMirrored.Filled.OpenInNew),
        Triple(2, "Install APK", Icons.Filled.InstallMobile),
        Triple(3, "Up to Date", Icons.Filled.Verified)
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_update_workflow_stepper")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEach { (stepNum, label, icon) ->
                val isCompleted = stepNum < activeStep
                val isCurrent = stepNum == activeStep
                val accent = when {
                    isCompleted -> EmeraldSuccess
                    isCurrent -> VioletPrimary
                    else -> neu.textMuted
                }
                WorkflowStepNode(
                    stepNumber = stepNum,
                    label = label,
                    icon = if (isCompleted) Icons.Filled.CheckCircle else icon,
                    accent = accent,
                    highlighted = isCurrent || isCompleted,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WorkflowStepNode(
    stepNumber: Int,
    label: String,
    icon: ImageVector,
    accent: Color,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (highlighted) 0.2f else 0.08f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Step $stepNumber: $label",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = "$stepNumber. $label",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            color = if (highlighted) neu.textPrimary else neu.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
