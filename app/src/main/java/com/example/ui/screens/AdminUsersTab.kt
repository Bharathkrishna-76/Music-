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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.streak.StreakAchievementEngine
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicChip
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.AdminAnalyticsData
import com.example.ui.viewmodel.AdminUserRecord

enum class AdminUserFilter(val label: String) {
    ALL("Total Users"),
    ACTIVE_TODAY("Active Today"),
    ACTIVE_WEEK("Active 7d")
}

/**
 * Dedicated Admin Users Directory rendered inside AdminDashboardScreen's LazyColumn.
 * Displays real-time Total Users, Active Today, and Active 7d counts plus a searchable,
 * filterable directory of all Google-authenticated listeners.
 */
fun LazyListScope.adminUsersTabContent(
    analytics: AdminAnalyticsData,
    selectedFilter: AdminUserFilter,
    onFilterChange: (AdminUserFilter) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    val allUsers = analytics.allUsers
    val activeTodayCount = allUsers.count { it.isActiveToday }.coerceAtLeast(analytics.activeUsersToday)
    val activeWeekCount = allUsers.count { it.isActiveWeek }.coerceAtLeast(analytics.activeUsersWeek)
    val totalUsersCount = maxOf(allUsers.size, analytics.totalRegisteredUsers)

    val filteredByStatus = when (selectedFilter) {
        AdminUserFilter.ALL -> allUsers
        AdminUserFilter.ACTIVE_TODAY -> allUsers.filter { it.isActiveToday }
        AdminUserFilter.ACTIVE_WEEK -> allUsers.filter { it.isActiveWeek }
    }

    val filteredUsers = filteredByStatus.filter { user ->
        searchQuery.isBlank() ||
            user.displayName.contains(searchQuery, ignoreCase = true) ||
            user.email.contains(searchQuery, ignoreCase = true)
    }

    // 1. Total & Active Users Summary Header
    item(key = "admin_users_summary_kpis") {
        UsersSummaryKpiRow(
            totalUsers = totalUsersCount,
            activeToday = activeTodayCount,
            activeWeek = activeWeekCount
        )
    }

    // 2. Filter Chips (Total Users / Active Today / Active 7d)
    item(key = "admin_users_filter_chips") {
        val responsive = LocalResponsiveWindowInfo.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = responsive.horizontalPadding)
                .testTag("admin_users_filter_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val counts = mapOf(
                AdminUserFilter.ALL to totalUsersCount,
                AdminUserFilter.ACTIVE_TODAY to activeTodayCount,
                AdminUserFilter.ACTIVE_WEEK to activeWeekCount
            )
            AdminUserFilter.entries.forEach { filter ->
                val count = counts[filter] ?: 0
                NeumorphicChip(
                    label = "${filter.label} ($count)",
                    selected = selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_users_filter_${filter.name.lowercase()}")
                )
            }
        }
    }

    // 3. Search Bar
    item(key = "admin_users_search_bar") {
        val responsive = LocalResponsiveWindowInfo.current
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = "Search users by name or Google email...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear user search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = responsive.horizontalPadding)
                .testTag("admin_users_search_input")
        )
    }

    // 4. User List
    if (filteredUsers.isEmpty()) {
        item(key = "admin_users_empty") {
            EmptyStateCard(
                title = when {
                    searchQuery.isNotBlank() -> "No Matching Users"
                    selectedFilter == AdminUserFilter.ACTIVE_TODAY -> "No Active Users Today Yet"
                    selectedFilter == AdminUserFilter.ACTIVE_WEEK -> "No Active Users This Week"
                    else -> "No Registered Users Yet"
                },
                subtitle = when {
                    searchQuery.isNotBlank() -> "Try a different name or email address."
                    selectedFilter != AdminUserFilter.ALL -> "Switch to Total Users to view all Google-authenticated accounts."
                    else -> "Users appear here automatically as soon as they sign in with Google."
                }
            )
        }
    } else {
        items(filteredUsers, key = { it.uid }) { user ->
            AdminUserRowCard(user = user)
        }
    }
}

@Composable
private fun UsersSummaryKpiRow(
    totalUsers: Int,
    activeToday: Int,
    activeWeek: Int
) {
    val responsive = LocalResponsiveWindowInfo.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_users_kpi_row"),
        horizontalArrangement = Arrangement.spacedBy(if (responsive.isSmallWidth) 8.dp else 10.dp)
    ) {
        UserMetricPillCard(
            label = "Total Users",
            value = "$totalUsers",
            accent = VioletPrimary,
            icon = Icons.Filled.Group,
            modifier = Modifier.weight(1f)
        )
        UserMetricPillCard(
            label = "Active Today",
            value = "$activeToday",
            accent = EmeraldSuccess,
            icon = Icons.Filled.VerifiedUser,
            modifier = Modifier.weight(1f)
        )
        UserMetricPillCard(
            label = "Active 7d",
            value = "$activeWeek",
            accent = CyanAccent,
            icon = Icons.Filled.Schedule,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun UserMetricPillCard(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    NeumorphicCard(
        cornerRadius = 18.dp,
        accentBorder = accent.copy(alpha = 0.36f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = if (neu.isDark) 0.16f else 0.10f), Color.Transparent)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = neu.textPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = neu.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminUserRowCard(user: AdminUserRecord) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val isAdminUser = user.role.equals("ADMIN", ignoreCase = true)
    val statusColor = when {
        user.isActiveToday -> EmeraldSuccess
        user.isActiveWeek -> CyanAccent
        else -> neu.textMuted
    }
    val statusLabel = when {
        user.isActiveToday -> "Active Today"
        user.isActiveWeek -> "Active 7d"
        else -> "Inactive"
    }

    NeumorphicCard(
        cornerRadius = 20.dp,
        accentBorder = if (user.isActiveToday) EmeraldSuccess.copy(alpha = 0.3f) else null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_user_card_${user.uid}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (responsive.isSmallWidth) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar with active indicator dot
            Box(modifier = Modifier.size(46.dp)) {
                if (!user.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = user.photoUrl,
                        contentDescription = user.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(VioletPrimary.copy(alpha = 0.2f))
                    ) {
                        val initial = user.displayName.take(1).uppercase()
                        if (initial.isNotBlank()) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = VioletPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PersonOutline,
                                contentDescription = null,
                                tint = VioletPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                if (user.isActiveToday || user.isActiveWeek) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = user.displayName.ifBlank { "Resonance Listener" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isAdminUser) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AmberWarning.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Admin",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberWarning
                                )
                            }
                        }
                    }
                }

                if (user.email.isNotBlank()) {
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildString {
                            append("Seen ")
                            append(formatRelativeUserTime(user.lastActiveMs))
                            if (user.totalListenMs > 0L) {
                                append(" • ")
                                append(StreakAchievementEngine.formatWatchTime(user.totalListenMs))
                            }
                            if (user.totalSongsPlayed > 0) {
                                append(" • ")
                                append("${user.totalSongsPlayed} plays")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = neu.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (user.currentStreak > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFF6B2B),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${user.currentStreak}d",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF6B2B)
                            )
                        }
                    }
                }
            }

            // Active / Status Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

internal fun formatRelativeUserTime(epochMs: Long): String {
    if (epochMs <= 0L) return "recently"
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        diffSec < 604800L -> "${diffSec / 86400L}d ago"
        else -> "${diffSec / 604800L}w ago"
    }
}
