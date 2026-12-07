package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.remote.DriveApkUploadResult
import com.example.domain.model.AppReleaseConfig
import com.example.domain.update.AppUpdateChecker
import com.example.domain.update.AppUpdateDecision
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.openExternalUpdateUrl
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.DriveUploadUiState

@Composable
fun AdminAppUpdatesTabContent(
    currentRelease: AppReleaseConfig?,
    apkUploadState: DriveUploadUiState,
    screenshotUploadState: DriveUploadUiState,
    isSaving: Boolean,
    onUploadApkToDrive: (android.net.Uri, onUploaded: (DriveApkUploadResult) -> Unit) -> Unit,
    onUploadScreenshotToDrive: (android.net.Uri, onUploaded: (String) -> Unit) -> Unit,
    onSaveRelease: (
        latestVersionCode: Int,
        latestVersionName: String,
        downloadUrl: String,
        screenshotUrl: String,
        releaseNotes: String,
        isMandatory: Boolean,
        isActive: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizPad = responsive.horizontalPadding

    val installedCode = BuildConfig.VERSION_CODE
    val installedName = BuildConfig.VERSION_NAME

    var versionCodeText by remember {
        mutableStateOf(
            (currentRelease?.latestVersionCode ?: (installedCode + 1)).toString()
        )
    }
    var versionName by remember {
        mutableStateOf(
            currentRelease?.latestVersionName?.takeIf { it.isNotBlank() } ?: suggestNextVersionName(installedName)
        )
    }
    var downloadUrl by remember { mutableStateOf(currentRelease?.downloadUrl.orEmpty()) }
    var screenshotUrl by remember { mutableStateOf(currentRelease?.screenshotUrl.orEmpty()) }
    var releaseNotes by remember {
        mutableStateOf(
            currentRelease?.releaseNotes?.takeIf { it.isNotBlank() }
                ?: "• Performance improvements & bug fixes\n• New songs, video songs & smoother playback"
        )
    }
    var isMandatory by remember { mutableStateOf(currentRelease?.isMandatory ?: false) }
    var isActive by remember { mutableStateOf(currentRelease?.isActive ?: true) }
    var autoPublishOnApkUpload by remember { mutableStateOf(true) }
    var lastUploadedApkName by remember { mutableStateOf<String?>(null) }
    var lastUploadedApkCode by remember { mutableStateOf<Int?>(null) }
    var showPreviewPopup by remember { mutableStateOf(false) }

    // Sync initial fields when Firestore loads existing release config for the first time
    var syncedFromRemote by remember { mutableStateOf(false) }
    LaunchedEffect(currentRelease) {
        if (currentRelease != null && !syncedFromRemote) {
            versionCodeText = currentRelease.latestVersionCode.toString()
            versionName = currentRelease.latestVersionName
            downloadUrl = currentRelease.downloadUrl
            screenshotUrl = currentRelease.screenshotUrl
            if (currentRelease.releaseNotes.isNotBlank()) {
                releaseNotes = currentRelease.releaseNotes
            }
            isMandatory = currentRelease.isMandatory
            isActive = currentRelease.isActive
            syncedFromRemote = true
        }
    }

    val screenshotPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadScreenshotToDrive(uri) { uploadedUrl ->
                screenshotUrl = uploadedUrl
            }
        }
    }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadApkToDrive(uri) { result ->
                downloadUrl = result.downloadUrl
                lastUploadedApkName = result.fileName
                lastUploadedApkCode = result.apkVersionCode

                // Always align build metadata to the real versionCode/versionName inside the APK
                // so users never get stuck in an update loop after installing it.
                val resolvedCode = result.apkVersionCode
                    ?: versionCodeText.trim().toIntOrNull()
                    ?: maxOf(installedCode, currentRelease?.latestVersionCode ?: installedCode) + 1
                val resolvedName = result.apkVersionName?.takeIf { it.isNotBlank() }
                    ?: versionName.trim().ifBlank { suggestNextVersionName(installedName) }

                versionCodeText = resolvedCode.coerceAtLeast(1).toString()
                versionName = resolvedName

                if (autoPublishOnApkUpload) {
                    isActive = true
                    onSaveRelease(
                        resolvedCode.coerceAtLeast(1),
                        resolvedName,
                        result.downloadUrl,
                        screenshotUrl.trim(),
                        releaseNotes.trim(),
                        isMandatory,
                        true
                    )
                }
            }
        }
    }

    val isUploadingApk = apkUploadState is DriveUploadUiState.InProgress
    val isUploadingScreenshot = screenshotUploadState is DriveUploadUiState.InProgress
    val parsedVersionCode = versionCodeText.trim().toIntOrNull()
    val urlValid = AppUpdateChecker.resolveDirectDownloadUrl(downloadUrl) != null
    val hasApkVersionMismatch = lastUploadedApkCode != null &&
        parsedVersionCode != null &&
        parsedVersionCode > lastUploadedApkCode!!

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizPad),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Release Status Hero Card
        NeumorphicCard(
            cornerRadius = 22.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                VioletPrimary.copy(alpha = 0.14f),
                                CyanAccent.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(VioletPrimary.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = VioletPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Update & APK Publisher",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = neu.textPrimary
                            )
                            Text(
                                text = "This device build: v$installedName (Code $installedCode)",
                                style = MaterialTheme.typography.bodySmall,
                                color = neu.textSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when {
                                currentRelease?.isActive == true -> EmeraldSuccess.copy(alpha = 0.18f)
                                currentRelease != null -> AmberWarning.copy(alpha = 0.18f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = when {
                                    currentRelease?.isActive == true -> "LIVE"
                                    currentRelease != null -> "PAUSED"
                                    else -> "NOT SET"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    currentRelease?.isActive == true -> EmeraldSuccess
                                    currentRelease != null -> AmberWarning
                                    else -> neu.textSecondary
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (currentRelease != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Published Release: v${currentRelease.latestVersionName} (Build ${currentRelease.latestVersionCode})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = neu.textPrimary
                                )
                                Text(
                                    text = buildString {
                                        append(if (currentRelease.isMandatory) "Mandatory update" else "Optional update")
                                        append(" • Users on Build < ${currentRelease.latestVersionCode} auto-prompt on launch")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.textSecondary
                                )
                            }
                        }
                    }

                    // 3-Step Release Workflow Summary
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CyanAccent.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Release Workflow",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CyanAccent
                            )
                            Text(
                                text = "1. Build APK (or GitHub Release tag v*) → 2. Upload APK to Drive or paste direct HTTPS link → 3. Publish to push Home Screen pop-up + Update banner to all listeners.",
                                style = MaterialTheme.typography.bodySmall,
                                color = neu.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 2. Direct APK Upload to Google Drive Card
        NeumorphicCard(
            cornerRadius = 22.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Android,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "1. Upload New APK to Google Drive",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary
                    )
                }

                Text(
                    text = "Pick your latest .apk file from this device. It uploads directly to Google Drive (Resonance Studio/App Releases) with a public download link ready for all users.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Publish to All Users",
                            style = MaterialTheme.typography.labelLarge,
                            color = neu.textPrimary
                        )
                        Text(
                            text = "Automatically notify older app installs right after APK upload finishes",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = autoPublishOnApkUpload,
                        onCheckedChange = { autoPublishOnApkUpload = it },
                        modifier = Modifier.testTag("admin_auto_publish_apk_switch")
                    )
                }

                Button(
                    onClick = {
                        apkPickerLauncher.launch(
                            arrayOf(
                                "application/vnd.android.package-archive",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    },
                    enabled = !isUploadingApk && !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSuccess,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_upload_apk_button")
                ) {
                    if (isUploadingApk) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Uploading APK...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select & Upload APK to Drive", fontWeight = FontWeight.Bold)
                    }
                }

                // Live Upload Progress / Result Pill
                when (apkUploadState) {
                    is DriveUploadUiState.InProgress -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = apkUploadState.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = VioletPrimary
                            )
                            val prog = apkUploadState.progress
                            if (prog != null) {
                                LinearProgressIndicator(
                                    progress = { prog.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = EmeraldSuccess
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                    is DriveUploadUiState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldSuccess.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                Text(
                                    text = apkUploadState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSuccess
                                )
                            }
                        }
                    }
                    is DriveUploadUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoseFavourite.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = RoseFavourite, modifier = Modifier.size(18.dp))
                                Text(
                                    text = apkUploadState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoseFavourite
                                )
                            }
                        }
                    }
                    DriveUploadUiState.Idle -> {
                        if (!lastUploadedApkName.isNullOrBlank()) {
                            Text(
                                text = "Last uploaded: $lastUploadedApkName",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Release Details & Push to Users Card
        NeumorphicCard(
            cornerRadius = 22.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "2. Release Version, Screenshot & Rollout Settings",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = neu.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = versionCodeText,
                        onValueChange = { input -> versionCodeText = input.filter { it.isDigit() }.take(6) },
                        label = { Text("Version Code *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val next = (versionCodeText.toIntOrNull() ?: installedCode) + 1
                                    versionCodeText = next.toString()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increment version code", tint = VioletPrimary)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_update_version_code_input")
                    )

                    OutlinedTextField(
                        value = versionName,
                        onValueChange = { versionName = it.take(40) },
                        label = { Text("Version Name *") },
                        placeholder = { Text("e.g. 1.6.2") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_update_version_name_input")
                    )
                }

                // Quick Version Preset Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            versionCodeText = installedCode.toString()
                            versionName = installedName
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_version_match_current_button")
                    ) {
                        Text(
                            text = "This Build (v$installedName)",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val nextCode = (parsedVersionCode ?: installedCode) + 1
                            versionCodeText = nextCode.toString()
                            versionName = suggestNextVersionName(versionName.ifBlank { installedName })
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_version_bump_next_button")
                    ) {
                        Text(
                            text = "Bump Next (+1)",
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (hasApkVersionMismatch) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoseFavourite.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = RoseFavourite, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Version Code ($parsedVersionCode) is higher than the uploaded APK's actual build ($lastUploadedApkCode). Set it to $lastUploadedApkCode so users don't get prompted again after updating.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoseFavourite
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = downloadUrl,
                    onValueChange = { downloadUrl = it.take(1000) },
                    label = { Text("APK Download / Store Link *") },
                    placeholder = { Text("Auto-filled after APK upload or paste GitHub/Drive URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                                    if (!pasted.isNullOrBlank()) {
                                        downloadUrl = pasted
                                    } else {
                                        Toast.makeText(context, "Clipboard is empty.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = "Paste link", tint = VioletPrimary)
                            }
                            if (urlValid) {
                                IconButton(
                                    onClick = { openExternalUpdateUrl(context, downloadUrl) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Test link", tint = CyanAccent)
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_url_input")
                )

                // Release Screenshot (Optional) section for Home Screen Update Pop-Up
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = null,
                                tint = VioletPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Release Screenshot Preview (Optional)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = neu.textPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                screenshotPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isUploadingScreenshot && !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_pick_update_screenshot_button")
                        ) {
                            if (isUploadingScreenshot) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = VioletPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Uploading Screenshot...", color = VioletPrimary)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = VioletPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pick & Upload Screenshot to Drive", color = VioletPrimary)
                            }
                        }

                        OutlinedTextField(
                            value = screenshotUrl,
                            onValueChange = { screenshotUrl = it.take(1000) },
                            label = { Text("Screenshot Image URL") },
                            placeholder = { Text("Auto-filled or paste https:// / Drive image link") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                                            if (!pasted.isNullOrBlank()) {
                                                screenshotUrl = pasted
                                            } else {
                                                Toast.makeText(context, "Clipboard is empty.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.ContentPaste, contentDescription = "Paste screenshot link", tint = VioletPrimary)
                                    }
                                    if (screenshotUrl.isNotBlank()) {
                                        IconButton(
                                            onClick = { screenshotUrl = "" },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Clear screenshot", tint = RoseFavourite)
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_update_screenshot_url_input")
                        )

                        if (screenshotUrl.isNotBlank()) {
                            ResonanceArtwork(
                                imageUrl = screenshotUrl,
                                contentDescription = "Selected update release screenshot preview",
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .testTag("admin_update_screenshot_preview")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = releaseNotes,
                    onValueChange = { releaseNotes = it.take(2000) },
                    label = { Text("What's New / Release Notes") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_notes_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mandatory Update", style = MaterialTheme.typography.labelLarge, color = neu.textPrimary)
                        Text(
                            text = "Require listeners on older builds to update (Admins always keep a Skip option)",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isMandatory,
                        onCheckedChange = { isMandatory = it },
                        modifier = Modifier.testTag("admin_update_mandatory_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Rollout", style = MaterialTheme.typography.labelLarge, color = neu.textPrimary)
                        Text(
                            text = "Prompt older versions on launch (stops automatically once updated)",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("admin_update_active_switch")
                    )
                }

                // Publish & Pause buttons
                Button(
                    onClick = {
                        val code = parsedVersionCode ?: (installedCode + 1)
                        onSaveRelease(
                            code,
                            versionName.trim().ifBlank { suggestNextVersionName(installedName) },
                            downloadUrl.trim(),
                            screenshotUrl.trim(),
                            releaseNotes.trim(),
                            isMandatory,
                            isActive
                        )
                    },
                    enabled = !isSaving &&
                        !isUploadingApk &&
                        !isUploadingScreenshot &&
                        !hasApkVersionMismatch &&
                        parsedVersionCode != null &&
                        versionName.isNotBlank() &&
                        (!isActive || urlValid),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_publish_update_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publishing...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isActive) "Publish Update to All Users" else "Save Paused Release",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showPreviewPopup = true },
                    enabled = versionName.isNotBlank() && parsedVersionCode != null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_preview_update_popup_button")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp), tint = VioletPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Preview Home Screen Pop-Up", color = VioletPrimary)
                }

                if (currentRelease?.isMandatory == true) {
                    OutlinedButton(
                        onClick = {
                            isMandatory = false
                            onSaveRelease(
                                currentRelease.latestVersionCode,
                                currentRelease.latestVersionName,
                                currentRelease.downloadUrl,
                                currentRelease.screenshotUrl,
                                currentRelease.releaseNotes,
                                false,
                                currentRelease.isActive
                            )
                        },
                        enabled = !isSaving && !isUploadingApk,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_turn_off_mandatory_button")
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp), tint = CyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Turn Off Mandatory Requirement", color = CyanAccent)
                    }
                }

                if (currentRelease?.isActive == true) {
                    OutlinedButton(
                        onClick = {
                            isActive = false
                            isMandatory = false
                            onSaveRelease(
                                currentRelease.latestVersionCode,
                                currentRelease.latestVersionName,
                                currentRelease.downloadUrl,
                                currentRelease.screenshotUrl,
                                currentRelease.releaseNotes,
                                false,
                                false
                            )
                        },
                        enabled = !isSaving && !isUploadingApk,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_pause_update_button")
                    ) {
                        Icon(Icons.Filled.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp), tint = AmberWarning)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pause Update Prompt", color = AmberWarning)
                    }
                }

                if (currentRelease != null &&
                    (currentRelease.isActive || currentRelease.isMandatory || currentRelease.latestVersionCode > installedCode)
                ) {
                    OutlinedButton(
                        onClick = {
                            versionCodeText = installedCode.toString()
                            versionName = installedName
                            isMandatory = false
                            isActive = false
                            onSaveRelease(
                                installedCode,
                                installedName,
                                currentRelease.downloadUrl,
                                currentRelease.screenshotUrl,
                                currentRelease.releaseNotes,
                                false,
                                false
                            )
                        },
                        enabled = !isSaving && !isUploadingApk,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_rollback_update_button")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp), tint = RoseFavourite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Roll Back to Current Build (v$installedName)", color = RoseFavourite)
                    }
                }
            }
        }
    }

    if (showPreviewPopup) {
        val previewConfig = AppReleaseConfig(
            latestVersionCode = parsedVersionCode ?: (installedCode + 1),
            latestVersionName = versionName.trim().ifBlank { suggestNextVersionName(installedName) },
            downloadUrl = downloadUrl.trim().ifBlank { "https://example.com/resonance-release.apk" },
            screenshotUrl = screenshotUrl.trim(),
            releaseNotes = releaseNotes.trim(),
            isMandatory = isMandatory,
            isActive = true
        )
        AppUpdateDialog(
            update = AppUpdateDecision.UpdateAvailable(
                config = previewConfig,
                installedVersionCode = installedCode,
                installedVersionName = installedName
            ),
            isAdmin = true,
            isPreview = true,
            onUpdateNow = {},
            onLater = { showPreviewPopup = false },
            onSkipVersion = { showPreviewPopup = false }
        )
    }
}

private fun suggestNextVersionName(current: String): String {
    val parts = current.trim().split(".")
    val lastNum = parts.lastOrNull()?.toIntOrNull()
    return if (parts.size >= 2 && lastNum != null) {
        (parts.dropLast(1) + (lastNum + 1).toString()).joinToString(".")
    } else {
        "1.5.0"
    }
}
