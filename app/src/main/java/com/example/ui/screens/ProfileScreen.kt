package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Explicit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.text.style.TextOverflow
import com.example.BuildConfig
import com.example.data.local.AppSettings
import com.example.domain.model.AppReleaseConfig
import com.example.domain.model.UserListeningStats
import com.example.domain.model.UserProfile
import com.example.domain.update.AppUpdateChecker
import com.example.domain.update.AppUpdateDecision
import com.example.service.ReleaseNotificationHelper
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicButton
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicChip
import com.example.ui.components.ProfileStreakAndAchievementsCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.ResonanceGradients
import com.example.ui.theme.RoseFavourite
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    firebaseUser: FirebaseUser?,
    userProfile: UserProfile?,
    appSettings: AppSettings,
    isTrustedAdmin: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignInClick: (Activity) -> Unit,
    onSignOut: () -> Unit,
    onUpdateThemeMode: (String) -> Unit,
    onToggleExplicitFilter: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onUpdateDefaultSleepTimer: (Int) -> Unit,
    onUpdateLyricsFontSize: (String) -> Unit,
    onClearCache: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    listeningStats: UserListeningStats = UserListeningStats(),
    playlistsCount: Int = 0,
    favouritesCount: Int = 0,
    onOpenStreakSheet: () -> Unit = {},
    appReleaseConfig: AppReleaseConfig? = null,
    onCheckForUpdatesClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizPad = responsive.horizontalPadding
    val cardPad = if (responsive.isSmallWidth) 14.dp else 18.dp
    val wrapChipRows = responsive.isSmallWidth || responsive.isLargeFontScale

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleNotifications(granted)
        if (granted) {
            ReleaseNotificationHelper.sendTestNotification(context)
        }
    }

    val testNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReleaseNotificationHelper.sendTestNotification(context)
            Toast.makeText(context, "Release alert sent!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Notification permission denied.", Toast.LENGTH_SHORT).show()
        }
    }

    val displayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.displayName
        ?: "Guest Listener"
    val email = userProfile?.email?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.email
        ?: "Browsing as guest"
    val photoUrl = userProfile?.photoUrl ?: firebaseUser?.photoUrl?.toString()
    val notificationsEnabled = userProfile?.notificationsEnabled ?: true

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(horizontal = horizPad, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Profile & Studio", style = MaterialTheme.typography.headlineLarge, color = neu.textPrimary)
        }

        // Profile Avatar & Role Badge Card
        item {
            NeumorphicCard(
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(cardPad),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val avatarSize = if (responsive.isSmallWidth) 56.dp else 68.dp
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "User profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(avatarSize)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(avatarSize)
                                .clip(CircleShape)
                                .background(neu.elevated)
                        ) {
                            Text(
                                text = displayName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = neu.accent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(if (responsive.isSmallWidth) 12.dp else 16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = neu.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (email.isNotBlank()) {
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodyMedium,
                                color = neu.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isTrustedAdmin) neu.accent.copy(alpha = 0.18f) else neu.accentCyan.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (isTrustedAdmin) neu.accent else neu.accentCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isTrustedAdmin) "ADMIN" else "LISTENER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTrustedAdmin) neu.accent else neu.accentCyan
                                )
                            }
                        }
                    }
                }
            }
        }

        // Admin Panel Entry (Strictly shown to trusted admins only)
        if (isTrustedAdmin) {
            item {
                NeumorphicCard(
                    onClick = onOpenAdminDashboard,
                    cornerRadius = 20.dp,
                    accentBorder = neu.accent.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_admin_dashboard_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ResonanceGradients.adaptiveMiniPlayer())
                            .padding(cardPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = neu.accent, modifier = Modifier.size(28.dp))
                            Column {
                                Text("Admin Music Studio", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                                Text("Upload tracks & song groups, albums, artists & playlists", style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Daily Streak & Trophy Achievements Card
        item(key = "profile_streak_item") {
            ProfileStreakAndAchievementsCard(
                stats = listeningStats,
                playlistsCount = playlistsCount,
                favouritesCount = favouritesCount,
                onViewAllBadges = onOpenStreakSheet
            )
        }

        // Appearance & Theme Mode Selector
        item {
            NeumorphicCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = neu.accent)
                        Text("Appearance & Theme", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                    }
                    Text(
                        text = "Switch seamlessly between Obsidian Dark and Dawn Light Neumorphic studio themes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary
                    )
                    val themeItems = listOf(
                        Triple("DARK", "Dark", Icons.Filled.DarkMode),
                        Triple("LIGHT", "Light", Icons.Filled.LightMode),
                        Triple("SYSTEM", "Auto", Icons.Filled.BrightnessAuto)
                    )
                    if (wrapChipRows) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            themeItems.forEach { (mode, label, icon) ->
                                val selected = appSettings.themeMode.equals(mode, ignoreCase = true)
                                NeumorphicChip(
                                    label = label,
                                    selected = selected,
                                    onClick = { onUpdateThemeMode(mode) },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("theme_chip_${mode.lowercase()}")
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            themeItems.forEach { (mode, label, icon) ->
                                val selected = appSettings.themeMode.equals(mode, ignoreCase = true)
                                NeumorphicChip(
                                    label = label,
                                    selected = selected,
                                    onClick = { onUpdateThemeMode(mode) },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_chip_${mode.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Synchronized Lyrics Text Size Preference
        item {
            NeumorphicCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.FormatSize, contentDescription = null, tint = neu.accent)
                        Text("Synchronized Lyrics Font Scale", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                    }
                    Text(
                        text = "Adjust default text sizing inside the full-screen synchronized lyrics overlay.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary
                    )
                    val lyricSizes = listOf(
                        "SMALL" to "Compact",
                        "MEDIUM" to "Standard",
                        "LARGE" to "Large"
                    )
                    if (wrapChipRows) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lyricSizes.forEach { (size, label) ->
                                val selected = appSettings.lyricsFontSize.equals(size, ignoreCase = true)
                                NeumorphicChip(
                                    label = label,
                                    selected = selected,
                                    onClick = { onUpdateLyricsFontSize(size) },
                                    modifier = Modifier.testTag("lyrics_size_chip_${size.lowercase()}")
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lyricSizes.forEach { (size, label) ->
                                val selected = appSettings.lyricsFontSize.equals(size, ignoreCase = true)
                                NeumorphicChip(
                                    label = label,
                                    selected = selected,
                                    onClick = { onUpdateLyricsFontSize(size) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lyrics_size_chip_${size.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Default Sleep Timer Preset
        item {
            NeumorphicCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = ElectricBlue)
                        Text("Default Sleep Timer Preset", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                    }
                    Text(
                        text = "One-tap bedtime shutdown preset when playing music at night.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary
                    )
                    val timerOptions = listOf(15, 30, 45, 60)
                    if (wrapChipRows) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            timerOptions.forEach { mins ->
                                val selected = appSettings.defaultSleepTimerMinutes == mins
                                NeumorphicChip(
                                    label = "${mins}m",
                                    selected = selected,
                                    onClick = { onUpdateDefaultSleepTimer(mins) },
                                    modifier = Modifier.testTag("sleep_timer_chip_${mins}m")
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            timerOptions.forEach { mins ->
                                val selected = appSettings.defaultSleepTimerMinutes == mins
                                NeumorphicChip(
                                    label = "${mins}m",
                                    selected = selected,
                                    onClick = { onUpdateDefaultSleepTimer(mins) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sleep_timer_chip_${mins}m")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Data Saver & Content Safety Switches
        item {
            NeumorphicCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(Icons.Filled.DataUsage, contentDescription = null, tint = neu.accentCyan)
                            Column {
                                Text("Cellular Data Saver", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                                Text("Reduces stream bandwidth while using mobile data", style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
                            }
                        }
                        Switch(
                            checked = appSettings.dataSaverEnabled,
                            onCheckedChange = { onToggleDataSaver(it) },
                            modifier = Modifier.testTag("data_saver_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(Icons.Filled.Explicit, contentDescription = null, tint = AmberWarning)
                            Column {
                                Text("Explicit Content Filter", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                                Text("Hide compositions tagged with explicit language", style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
                            }
                        }
                        Switch(
                            checked = appSettings.explicitFilterEnabled,
                            onCheckedChange = { onToggleExplicitFilter(it) },
                            modifier = Modifier.testTag("explicit_filter_switch")
                        )
                    }
                }
            }
        }

        // Equalizer & Release Notifications
        item {
            NeumorphicCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenEqualizer)
                            .padding(vertical = 4.dp)
                            .testTag("profile_equalizer_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = neu.accentCyan)
                            Column {
                                Text("Studio Audio Equalizer", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                                Text("Bass boost, treble & presets", style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
                            }
                        }
                    }

                    HorizontalDivider(color = neu.borderHighlight)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = neu.accent)
                            Column {
                                Text("New Release Notifications", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                                Text("Instant alerts for new songs, groups & offline downloads", style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
                            }
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReleaseNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleNotifications(enable)
                                }
                            },
                            modifier = Modifier.testTag("notifications_switch")
                        )
                    }

                    NeumorphicButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReleaseNotificationHelper.hasNotificationPermission(context)
                            ) {
                                testNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                ReleaseNotificationHelper.sendTestNotification(context)
                                Toast.makeText(context, "Test release notification sent!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        isAccent = false,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_test_notification_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = neu.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Test Release Alert", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Cache Manager & Data Backup
        item {
            NeumorphicCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = neu.accent)
                        Text("Storage & Data Backup", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                    }
                    Text(
                        text = "Manage cached album covers, offline buffer, or export your personal library backup.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary
                    )
                    if (wrapChipRows) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeumorphicButton(
                                onClick = {
                                    onClearCache()
                                    Toast.makeText(context, "App audio and image cache cleared.", Toast.LENGTH_SHORT).show()
                                },
                                isAccent = false,
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clear_cache_button")
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Cache", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            NeumorphicButton(
                                onClick = {
                                    onExportBackup()
                                    Toast.makeText(context, "Library backup copied to clipboard.", Toast.LENGTH_SHORT).show()
                                },
                                isAccent = false,
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_backup_button")
                            ) {
                                Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export Backup", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeumorphicButton(
                                onClick = {
                                    onClearCache()
                                    Toast.makeText(context, "App audio and image cache cleared.", Toast.LENGTH_SHORT).show()
                                },
                                isAccent = false,
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("clear_cache_button")
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Cache", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            NeumorphicButton(
                                onClick = {
                                    onExportBackup()
                                    Toast.makeText(context, "Library backup copied to clipboard.", Toast.LENGTH_SHORT).show()
                                },
                                isAccent = false,
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_backup_button")
                            ) {
                                Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export Backup", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // About Resonance Studio & App Updates
        item {
            val updateCheck = AppUpdateChecker.evaluate(
                config = appReleaseConfig,
                installedVersionCode = BuildConfig.VERSION_CODE,
                installedVersionName = BuildConfig.VERSION_NAME,
                dismissedVersionCode = 0,
                ignoreDismissed = true
            )
            val hasNewerUpdate = updateCheck is AppUpdateDecision.UpdateAvailable
            val latestVerLabel = (updateCheck as? AppUpdateDecision.UpdateAvailable)?.config?.latestVersionName

            NeumorphicCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = ElectricBlue)
                            Text("About & App Updates", style = MaterialTheme.typography.titleMedium, color = neu.textPrimary)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasNewerUpdate) neu.accent.copy(alpha = 0.16f) else EmeraldSuccess.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (hasNewerUpdate) "v$latestVerLabel Ready" else "Up to Date",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hasNewerUpdate) neu.accent else EmeraldSuccess,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Media3 ExoPlayer Engine\nGoogle Drive Streaming, Video Songs & Cloud Firestore Sync",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary
                    )
                    NeumorphicButton(
                        onClick = onCheckForUpdatesClick,
                        isAccent = hasNewerUpdate,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_check_updates_button")
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasNewerUpdate) "Update to v$latestVerLabel Now" else "Check for Updates",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Sign In / Sign Out Button
        item {
            if (firebaseUser == null) {
                NeumorphicButton(
                    onClick = {
                        val activity = context as? Activity
                        if (activity != null) {
                            onSignInClick(activity)
                        }
                    },
                    isAccent = true,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_sign_in_button")
                ) {
                    Text("Sign in with Google", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoseFavourite.copy(alpha = 0.16f),
                        contentColor = RoseFavourite
                    ),
                    border = BorderStroke(1.dp, RoseFavourite.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(modifier = Modifier.height(120.dp))
        }
    }
}
