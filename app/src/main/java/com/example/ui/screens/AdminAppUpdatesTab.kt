package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.model.AppReleaseConfig
import com.example.domain.update.AppUpdateChecker
import com.example.domain.update.AppUpdateDecision
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.VioletPrimary

/**
 * Clean, update-check-only App Updates tab inside Admin Studio.
 * All releases are built & published automatically by the GitHub Actions workflow — no manual URL,
 * APK upload, or version entry required.
 */
@Composable
fun AdminAppUpdatesTabContent(
    currentRelease: AppReleaseConfig?,
    isCheckingUpdate: Boolean,
    lastCheckMessage: String?,
    onCheckForUpdates: () -> Unit,
    onOpenUpdatePopup: (AppUpdateDecision.UpdateAvailable) -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizPad = responsive.horizontalPadding

    val installedCode = BuildConfig.VERSION_CODE
    val installedName = BuildConfig.VERSION_NAME
    val updateDecision = AppUpdateChecker.evaluate(
        config = currentRelease,
        installedVersionCode = installedCode,
        installedVersionName = installedName,
        dismissedVersionCode = 0,
        ignoreDismissed = true,
        isAdmin = true,
        completedVersionCode = 0
    )
    val availableUpdate = updateDecision as? AppUpdateDecision.UpdateAvailable

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizPad),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NeumorphicCard(
            cornerRadius = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_app_update_check_card")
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
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (availableUpdate != null) {
                                        VioletPrimary.copy(alpha = 0.22f)
                                    } else {
                                        EmeraldSuccess.copy(alpha = 0.18f)
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = if (availableUpdate != null) {
                                    Icons.Filled.SystemUpdate
                                } else {
                                    Icons.Filled.CloudDone
                                },
                                contentDescription = null,
                                tint = if (availableUpdate != null) VioletPrimary else EmeraldSuccess,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Updates",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = neu.textPrimary
                            )
                            Text(
                                text = "Installed: v$installedName (Build $installedCode)",
                                style = MaterialTheme.typography.bodySmall,
                                color = neu.textSecondary
                            )
                            val linkedRepo = BuildConfig.GITHUB_RELEASES_REPO.trim()
                            if (linkedRepo.isNotBlank()) {
                                Text(
                                    text = "Release source: $linkedRepo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neu.textSecondary
                                )
                            }
                        }
                    }

                    // Live status badge
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (availableUpdate != null) {
                            VioletPrimary.copy(alpha = 0.12f)
                        } else {
                            EmeraldSuccess.copy(alpha = 0.12f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (availableUpdate != null) {
                                VioletPrimary.copy(alpha = 0.35f)
                            } else {
                                EmeraldSuccess.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (availableUpdate != null) {
                                        Icons.Filled.SystemUpdate
                                    } else {
                                        Icons.Filled.CheckCircle
                                    },
                                    contentDescription = null,
                                    tint = if (availableUpdate != null) VioletPrimary else EmeraldSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (availableUpdate != null) {
                                        "Update Available: v${availableUpdate.config.latestVersionName} (Build ${availableUpdate.config.latestVersionCode})"
                                    } else {
                                        "You're on the latest version"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = neu.textPrimary
                                )
                            }

                            val notesPreview = availableUpdate?.config?.releaseNotes
                                ?.lineSequence()
                                ?.filterNot { it.trim().startsWith("###") }
                                ?.joinToString("\n")
                                ?.trim()
                            if (!notesPreview.isNullOrBlank()) {
                                Text(
                                    text = notesPreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.textSecondary
                                )
                            } else if (!lastCheckMessage.isNullOrBlank()) {
                                Text(
                                    text = lastCheckMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.textSecondary
                                )
                            } else {
                                Text(
                                    text = "Updates are detected automatically after each GitHub workflow release.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.textSecondary
                                )
                            }
                        }
                    }

                    if (availableUpdate != null) {
                        Button(
                            onClick = { onOpenUpdatePopup(availableUpdate) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VioletPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_open_update_popup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Install & Update to v${availableUpdate.config.latestVersionName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Button(
                        onClick = onCheckForUpdates,
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (availableUpdate != null) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                VioletPrimary
                            },
                            contentColor = if (availableUpdate != null) {
                                neu.textPrimary
                            } else {
                                Color.White
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_check_updates_button")
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking for Updates...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Check for Updates",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
