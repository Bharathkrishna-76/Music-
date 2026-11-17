package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AppSettings
import com.example.domain.model.AudioQuality
import com.example.domain.model.UserProfile
import com.example.service.ReleaseNotificationHelper
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ResonanceGradients
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    firebaseUser: FirebaseUser?,
    userProfile: UserProfile?,
    appSettings: AppSettings,
    isTrustedAdmin: Boolean,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignInClick: (Activity) -> Unit,
    onSignOut: () -> Unit,
    onUpdateThemeMode: (String) -> Unit,
    onUpdateCrossfade: (Int) -> Unit,
    onToggleExplicitFilter: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onUpdateDefaultSleepTimer: (Int) -> Unit,
    onUpdateLyricsFontSize: (String) -> Unit,
    onClearCache: () -> Unit = {},
    onExportBackup: () -> Unit = {}
) {
    val context = LocalContext.current
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleNotifications(granted)
    }

    val displayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.displayName
        ?: "Guest Listener"
    val email = userProfile?.email?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.email
        ?: "Browsing as guest"
    val photoUrl = userProfile?.photoUrl ?: firebaseUser?.photoUrl?.toString()
    val currentQuality = AudioQuality.fromRaw(userProfile?.preferredAudioQuality)
    val notificationsEnabled = userProfile?.notificationsEnabled ?: true

    var showAboutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Profile & Studio", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
        }

        // Profile Avatar & Role Badge Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "User profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(CharcoalElevated)
                        ) {
                            Text(
                                text = displayName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = VioletPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        if (email.isNotBlank()) {
                            Text(email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isTrustedAdmin) VioletPrimary.copy(alpha = 0.2f) else CyanAccent.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (isTrustedAdmin) VioletPrimary else CyanAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isTrustedAdmin) "ADMIN" else "LISTENER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTrustedAdmin) VioletPrimary else CyanAccent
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
                Surface(
                    onClick = onOpenAdminDashboard,
                    shape = RoundedCornerShape(20.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_admin_dashboard_button")
                ) {
                    Row(
                        modifier = Modifier
                            .background(ResonanceGradients.MiniPlayerGlass)
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = VioletPrimary, modifier = Modifier.size(28.dp))
                            Column {
                                Text("Admin Music Studio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Manage Drive audio, covers, albums, artists & lyrics", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // FEATURE 1: Appearance & Theme Mode Selector
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = VioletPrimary)
                        Text("Appearance & Theme", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Customize the visual appearance of the streaming studio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("DARK", "Dark (Obsidian)", Icons.Filled.DarkMode),
                            Triple("LIGHT", "Light (Dawn)", Icons.Filled.LightMode),
                            Triple("SYSTEM", "System Auto", Icons.Filled.BrightnessAuto)
                        ).forEach { (mode, label, icon) ->
                            val selected = appSettings.themeMode.equals(mode, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(label) },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletPrimary.copy(alpha = 0.22f),
                                    selectedLabelColor = VioletPrimary,
                                    selectedLeadingIconColor = VioletPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("theme_chip_${mode.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // FEATURE 2: Audio Quality Selector
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.HighQuality, contentDescription = null, tint = VioletPrimary)
                        Text("Streaming Audio Quality", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Selects separate encoded Drive audio files per quality tier.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    AudioQuality.entries.forEach { quality ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectAudioQuality(quality) }
                                .padding(vertical = 4.dp)
                                .testTag("quality_option_${quality.raw.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentQuality == quality,
                                onClick = { onSelectAudioQuality(quality) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(quality.label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text(quality.bitrateLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // FEATURE 3: Audio Transitions & Gapless Crossfade
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = CyanAccent)
                        Text("Track Transitions & Crossfade", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Smoothly blends outgoing and incoming compositions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to "Gapless (0s)",
                            2 to "2s Fade",
                            4 to "4s Fade",
                            6 to "6s Fade"
                        ).forEach { (secs, label) ->
                            val selected = appSettings.crossfadeSeconds == secs
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateCrossfade(secs) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                    selectedLabelColor = CyanAccent
                                ),
                                modifier = Modifier.weight(1f).testTag("crossfade_chip_${secs}s")
                            )
                        }
                    }
                }
            }
        }

        // FEATURE 4: Synchronized Lyrics Text Size Preference
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.FormatSize, contentDescription = null, tint = VioletPrimary)
                        Text("Synchronized Lyrics Font Scale", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Adjust default text sizing inside the full-screen synchronized lyrics overlay.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "SMALL" to "Compact (22sp)",
                            "MEDIUM" to "Standard (26sp)",
                            "LARGE" to "Large (32sp)"
                        ).forEach { (size, label) ->
                            val selected = appSettings.lyricsFontSize.equals(size, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateLyricsFontSize(size) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletPrimary.copy(alpha = 0.22f),
                                    selectedLabelColor = VioletPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("lyrics_size_chip_${size.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // FEATURE 5: Default Sleep Timer Preset
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = ElectricBlue)
                        Text("Default Sleep Timer Preset", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "One-tap bedtime shutdown preset when playing music at night.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 45, 60).forEach { mins ->
                            val selected = appSettings.defaultSleepTimerMinutes == mins
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateDefaultSleepTimer(mins) },
                                label = { Text("${mins}m") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.22f),
                                    selectedLabelColor = ElectricBlue
                                ),
                                modifier = Modifier.weight(1f).testTag("sleep_timer_chip_${mins}m")
                            )
                        }
                    }
                }
            }
        }

        // FEATURE 6: Data Saver & Content Safety Switches
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.DataUsage, contentDescription = null, tint = CyanAccent)
                            Column {
                                Text("Cellular Data Saver", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Reduces stream bandwidth while using mobile data", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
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
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Explicit, contentDescription = null, tint = AmberWarning)
                            Column {
                                Text("Explicit Content Filter", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Hide compositions tagged with explicit language", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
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

        // FEATURE 7: Equalizer & Release Notifications
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenEqualizer)
                            .padding(vertical = 4.dp)
                            .testTag("profile_equalizer_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = CyanAccent)
                            Column {
                                Text("Studio Audio Equalizer", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Bass boost, treble & presets", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = VioletPrimary)
                            Column {
                                Text("New Release Notifications", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Alerts for new songs, albums & playlists", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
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
                }
            }
        }

        // FEATURE 8: Cache Manager & Data Backup
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = VioletPrimary)
                        Text("Storage & Data Backup", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Manage cached album covers, offline buffer, or export your personal library backup.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onClearCache()
                                Toast.makeText(context, "App audio and image cache cleared.", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("clear_cache_button")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Cache")
                        }

                        OutlinedButton(
                            onClick = {
                                onExportBackup()
                                Toast.makeText(context, "Library backup copied to clipboard.", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Backup")
                        }
                    }
                }
            }
        }

        // FEATURE 9: About Resonance Studio & Architecture Info
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = ElectricBlue)
                        Text("About Resonance Studio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Version 1.2.0 • Media3 ExoPlayer Engine\nGoogle Drive MP3 Streaming with Cloud Firestore Sync\nSynchronized LRC Karaoke Lyrics Engine",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // Sign In / Sign Out Button
        item {
            if (firebaseUser == null) {
                Button(
                    onClick = {
                        val activity = context as? Activity
                        if (activity != null) {
                            onSignInClick(activity)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletPrimary,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_sign_in_button")
                ) {
                    Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoseFavourite.copy(alpha = 0.2f),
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
