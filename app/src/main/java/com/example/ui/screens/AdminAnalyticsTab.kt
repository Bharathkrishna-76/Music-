package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.foundation.clickable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.PlayEvent
import com.example.domain.model.Song
import com.example.domain.model.UserListeningStats
import com.example.domain.streak.StreakAchievementEngine
import com.example.ui.components.AnimatedStreakFlame
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicChip
import com.example.ui.components.NeumorphicIconButton
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.neumorphicInset
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.AdminAnalyticsData
import com.example.ui.viewmodel.DailyWatchPoint
import com.example.ui.viewmodel.GenreAnalyticsItem
import com.example.ui.viewmodel.TrendingSongMetric
import java.util.Locale

private val RankGold = Color(0xFFF5B72F)
private val RankSilver = Color(0xFFB4C0D2)
private val RankBronze = Color(0xFFCD7F32)
private val FlameOrange = Color(0xFFFF6B2B)

/**
 * Full real-time Admin Analytics Dashboard rendered inside AdminDashboardScreen's LazyColumn.
 */
fun LazyListScope.adminAnalyticsContent(
    analytics: AdminAnalyticsData,
    onPreviewSong: (Song) -> Unit,
    onOpenUsersTab: (AdminUserFilter) -> Unit = {}
) {
    // 1. Executive KPI Grid (2x2)
    item(key = "analytics_kpi_grid") {
        AnalyticsKpiGrid(
            analytics = analytics,
            onOpenUsersTab = onOpenUsersTab
        )
    }

    // 1b. Total & Active Users Quick Directory Card
    item(key = "analytics_users_preview") {
        TotalAndActiveUsersPreviewCard(
            analytics = analytics,
            onOpenUsersTab = onOpenUsersTab
        )
    }

    // 2. Daily Watch Time (7-Day Bar Chart + DAU Strip)
    item(key = "analytics_watch_time_chart") {
        DailyWatchTimeChartCard(
            dailyPoints = analytics.dailyWatchTrend,
            todayWatchMs = analytics.todayWatchMs,
            weekWatchMs = analytics.weekWatchMs
        )
    }

    // 3. Trending Songs Leaderboard (Today / 7 Days / All-Time)
    item(key = "analytics_trending_songs") {
        TrendingSongsAnalyticsCard(
            analytics = analytics,
            onPreviewSong = onPreviewSong
        )
    }

    // 4. Top Active Listeners & Daily Streaks Leaderboard
    item(key = "analytics_top_listeners") {
        TopListenersStreakCard(topListeners = analytics.topListeners)
    }

    // 5. Live Recent Activity Feed
    item(key = "analytics_recent_activity") {
        LiveUserActivityCard(recentActivity = analytics.recentActivity)
    }

    // 6. Top Genres & Catalog Health Breakdown
    item(key = "analytics_genres_health") {
        GenreAndCatalogHealthCard(
            genres = analytics.genreBreakdown,
            publishedCount = analytics.publishedTracksCount,
            draftCount = analytics.draftTracksCount,
            offlineAllowedCount = analytics.offlineEnabledTracksCount
        )
    }
}

@Composable
private fun AnalyticsKpiGrid(
    analytics: AdminAnalyticsData,
    onOpenUsersTab: (AdminUserFilter) -> Unit
) {
    val responsive = LocalResponsiveWindowInfo.current
    val avgStreakText = String.format(Locale.US, "%.1f", analytics.avgStreak)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_analytics_kpi_grid"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (responsive.isSmallWidth) 8.dp else 12.dp)
        ) {
            AnalyticsKpiTile(
                title = "Daily Watch Time",
                value = StreakAchievementEngine.formatWatchTime(analytics.todayWatchMs),
                subtitle = "Total: ${StreakAchievementEngine.formatWatchTime(analytics.totalWatchMs)}",
                icon = Icons.Filled.Schedule,
                accent = CyanAccent,
                modifier = Modifier.weight(1f)
            )
            AnalyticsKpiTile(
                title = "Active / Total Users",
                value = "${analytics.activeUsersToday} / ${analytics.totalRegisteredUsers}",
                subtitle = "${analytics.activeUsersWeek} active 7d • Tap list",
                icon = Icons.Filled.Group,
                accent = EmeraldSuccess,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenUsersTab(AdminUserFilter.ACTIVE_TODAY) }
                    .testTag("admin_kpi_users_tile")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (responsive.isSmallWidth) 8.dp else 12.dp)
        ) {
            AnalyticsKpiTile(
                title = "Studio Plays",
                value = "${analytics.totalPlaysAllTime}",
                subtitle = "Avg/user: ${StreakAchievementEngine.formatWatchTime(analytics.avgWatchMsPerActiveUser)}",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                accent = VioletPrimary,
                modifier = Modifier.weight(1f)
            )
            AnalyticsKpiTile(
                title = "Top Daily Streak",
                value = "${analytics.highestStreak}d",
                subtitle = "Avg active: ${avgStreakText}d",
                icon = Icons.Filled.LocalFireDepartment,
                accent = FlameOrange,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AnalyticsKpiTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    NeumorphicCard(
        cornerRadius = 20.dp,
        accentBorder = accent.copy(alpha = 0.34f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = if (neu.isDark) 0.14f else 0.09f), Color.Transparent)
                    )
                )
                .padding(if (responsive.isSmallWidth) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (responsive.isSmallWidth) 26.dp else 30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = neu.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = neu.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TotalAndActiveUsersPreviewCard(
    analytics: AdminAnalyticsData,
    onOpenUsersTab: (AdminUserFilter) -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val previewUsers = analytics.allUsers.take(5)

    NeumorphicCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_users_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(if (responsive.isSmallWidth) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Group, contentDescription = null, tint = EmeraldSuccess)
                    Column {
                        Text(
                            text = "Total & Active Users",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary
                        )
                        Text(
                            text = "${analytics.totalRegisteredUsers} total • ${analytics.activeUsersToday} active today • ${analytics.activeUsersWeek} this week",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = { onOpenUsersTab(AdminUserFilter.ALL) },
                    modifier = Modifier.testTag("admin_view_all_users_button")
                ) {
                    Text("View All", color = CyanAccent, fontWeight = FontWeight.SemiBold)
                }
            }

            if (previewUsers.isEmpty()) {
                Text(
                    text = "Registered Google users will appear here automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary
                )
            } else {
                previewUsers.forEachIndexed { idx, user ->
                    val statusColor = when {
                        user.isActiveToday -> EmeraldSuccess
                        user.isActiveWeek -> CyanAccent
                        else -> neu.textMuted
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = user.displayName.take(1).uppercase().ifBlank { "U" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = neu.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = user.email.ifBlank { "Seen ${formatRelativeUserTime(user.lastActiveMs)}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = neu.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = when {
                                    user.isActiveToday -> "Active Today"
                                    user.isActiveWeek -> "Active 7d"
                                    else -> "Offline"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (idx < previewUsers.lastIndex) {
                        HorizontalDivider(color = neu.borderHighlight.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyWatchTimeChartCard(
    dailyPoints: List<DailyWatchPoint>,
    todayWatchMs: Long,
    weekWatchMs: Long
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val maxMinutes = (dailyPoints.maxOfOrNull { it.watchMinutes } ?: 0).coerceAtLeast(1)
    val totalWeekPlays = dailyPoints.sumOf { it.playCount }
    val peakDau = dailyPoints.maxOfOrNull { it.activeUsers } ?: 0

    NeumorphicCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_daily_watch_chart")
    ) {
        Column(
            modifier = Modifier.padding(if (responsive.isSmallWidth) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Watch Time (7 Days)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary
                    )
                    Text(
                        text = "Real listener playback minutes per day",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CyanAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${StreakAchievementEngine.formatWatchTime(weekWatchMs)} / 7d",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CyanAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Animated Bar Chart Canvas + Labels
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .neumorphicInset(cornerRadius = 18.dp)
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Minute value labels row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dailyPoints.forEach { pt ->
                            Text(
                                text = if (pt.watchMinutes > 0) "${pt.watchMinutes}m" else "0m",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (pt.isToday) CyanAccent else neu.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Canvas Vertical Rounded Bars
                    val animatedFractions = dailyPoints.map { pt ->
                        val frac by animateFloatAsState(
                            targetValue = if (pt.watchMinutes > 0) {
                                (pt.watchMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.14f, 1f)
                            } else {
                                0.06f
                            },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "bar_${pt.dayKey}"
                        )
                        frac
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                    ) {
                        if (dailyPoints.isEmpty()) return@Canvas
                        val slotWidth = size.width / dailyPoints.size
                        val barWidth = (slotWidth * 0.46f).coerceIn(14f, 44f)
                        val trackColor = neu.elevated.copy(alpha = 0.55f)

                        // Subtle horizontal guide lines
                        for (i in 1..2) {
                            val y = size.height * (i / 3f)
                            drawLine(
                                color = neu.borderHighlight.copy(alpha = 0.25f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f
                            )
                        }

                        dailyPoints.forEachIndexed { idx, pt ->
                            val frac = animatedFractions.getOrElse(idx) { 0.06f }
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val barHeight = (size.height * frac).coerceAtLeast(8f)
                            val top = size.height - barHeight
                            val radius = CornerRadius(barWidth / 2.2f, barWidth / 2.2f)

                            // Background track
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(left, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = radius
                            )

                            // Foreground bar
                            val barBrush = if (pt.isToday) {
                                Brush.verticalGradient(listOf(CyanAccent, VioletPrimary))
                            } else if (pt.watchMinutes > 0) {
                                Brush.verticalGradient(listOf(VioletPrimary, ElectricBlue))
                            } else {
                                Brush.verticalGradient(listOf(neu.textMuted.copy(alpha = 0.35f), neu.textMuted.copy(alpha = 0.2f)))
                            }
                            drawRoundRect(
                                brush = barBrush,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = radius
                            )
                        }
                    }

                    // Day Initials Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dailyPoints.forEach { pt ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (pt.isToday) "Today" else pt.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (pt.isToday) neu.accent else neu.textSecondary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${pt.activeUsers}u",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neu.textMuted
                                )
                            }
                        }
                    }
                }
            }

            // Summary Pills Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsMiniPill(
                    label = "Today",
                    value = StreakAchievementEngine.formatWatchTime(todayWatchMs),
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsMiniPill(
                    label = "7d Plays",
                    value = "$totalWeekPlays",
                    accent = VioletPrimary,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsMiniPill(
                    label = "Peak DAU",
                    value = "$peakDau",
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AnalyticsMiniPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (neu.isDark) 0.14f else 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
        }
    }
}

@Composable
private fun TrendingSongsAnalyticsCard(
    analytics: AdminAnalyticsData,
    onPreviewSong: (Song) -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    var selectedWindow by remember { mutableIntStateOf(0) }
    val windows = listOf("Today", "7 Days", "All-Time")
    val list: List<TrendingSongMetric> = when (selectedWindow) {
        0 -> analytics.trendingToday
        1 -> analytics.trendingWeek
        else -> analytics.trendingAllTime
    }
    val maxMetric = list.maxOfOrNull {
        when (selectedWindow) {
            0 -> it.playsToday
            1 -> it.playsWeek
            else -> it.totalPlays
        }
    }?.coerceAtLeast(1L) ?: 1L

    NeumorphicCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_trending_songs_card")
    ) {
        Column(
            modifier = Modifier.padding(if (responsive.isSmallWidth) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = CyanAccent)
                Column {
                    Text(
                        text = "Trending Songs Leaderboard",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary
                    )
                    Text(
                        text = "Ranked by live listener plays & watch time",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                windows.forEachIndexed { idx, label ->
                    NeumorphicChip(
                        label = label,
                        selected = selectedWindow == idx,
                        onClick = { selectedWindow = idx },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_trending_window_$idx")
                    )
                }
            }

            if (list.isEmpty()) {
                Text(
                    text = "No catalog tracks yet. Upload tracks to view live trending performance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                list.take(6).forEachIndexed { index, item ->
                    val metricPlays = when (selectedWindow) {
                        0 -> item.playsToday
                        1 -> item.playsWeek
                        else -> item.totalPlays
                    }
                    val barFrac by animateFloatAsState(
                        targetValue = if (metricPlays > 0L) {
                            (metricPlays.toFloat() / maxMetric.toFloat()).coerceIn(0.08f, 1f)
                        } else 0.04f,
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "trend_bar_${item.song.id}"
                    )
                    val rankColor = when (index) {
                        0 -> RankGold
                        1 -> RankSilver
                        2 -> RankBronze
                        else -> neu.textSecondary
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(rankColor.copy(alpha = if (index < 3) 0.22f else 0.12f))
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = rankColor
                                )
                            }
                            ResonanceArtwork(
                                imageUrl = item.song.coverImageUrl,
                                contentDescription = item.song.title,
                                modifier = Modifier.size(44.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.song.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = neu.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(item.song.artistName)
                                        append(" • ")
                                        append("$metricPlays plays")
                                        if (item.watchMs > 0L) {
                                            append(" • ")
                                            append(StreakAchievementEngine.formatWatchTime(item.watchMs))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neu.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            NeumorphicIconButton(
                                onClick = { onPreviewSong(item.song) },
                                size = 38.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Preview ${item.song.title}",
                                    tint = CyanAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Popularity relative progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(neu.elevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(barFrac)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                if (index == 0) RankGold else VioletPrimary,
                                                CyanAccent
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    if (index < list.take(6).lastIndex) {
                        HorizontalDivider(color = neu.borderHighlight.copy(alpha = 0.45f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopListenersStreakCard(topListeners: List<UserListeningStats>) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val todayKey = remember { StreakAchievementEngine.dateKeyForMillis() }
    val yesterdayKey = remember { StreakAchievementEngine.yesterdayKeyForMillis() }

    NeumorphicCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_top_listeners_card")
    ) {
        Column(
            modifier = Modifier.padding(if (responsive.isSmallWidth) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = RankGold)
                Column {
                    Text(
                        text = "Top Listener Streaks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary
                    )
                    Text(
                        text = "Most dedicated daily fans & watch time",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textSecondary
                    )
                }
            }

            if (topListeners.isEmpty()) {
                Text(
                    text = "Listener streaks will appear here automatically as fans stream tracks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary
                )
            } else {
                topListeners.take(6).forEachIndexed { idx, listener ->
                    val streak = StreakAchievementEngine.effectiveCurrentStreak(listener, todayKey, yesterdayKey)
                    val todayMs = StreakAchievementEngine.effectiveTodayListenMs(listener, todayKey)
                    val isActiveToday = listener.lastActiveDate == todayKey

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(neu.accent.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = listener.displayName.take(1).uppercase().ifBlank { "L" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = neu.accent
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = listener.displayName.ifBlank { "Listener" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = neu.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Today: ${StreakAchievementEngine.formatWatchTime(todayMs)} • Total: ${StreakAchievementEngine.formatWatchTime(listener.totalListenMs)} • ${listener.unlockedBadges.size} trophies",
                                style = MaterialTheme.typography.labelSmall,
                                color = neu.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = FlameOrange.copy(alpha = if (streak > 0) 0.18f else 0.08f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                AnimatedStreakFlame(
                                    streakDays = streak,
                                    isActiveToday = isActiveToday,
                                    size = 20.dp
                                )
                                Text(
                                    text = "${streak}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (streak > 0) FlameOrange else neu.textMuted
                                )
                            }
                        }
                    }

                    if (idx < topListeners.take(6).lastIndex) {
                        HorizontalDivider(color = neu.borderHighlight.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveUserActivityCard(recentActivity: List<PlayEvent>) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    NeumorphicCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_live_activity_card")
    ) {
        Column(
            modifier = Modifier.padding(if (responsive.isSmallWidth) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.History, contentDescription = null, tint = EmeraldSuccess)
                Column {
                    Text(
                        text = "Live Users Activity Feed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary
                    )
                    Text(
                        text = "Recent playback & watch-time checkpoints",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textSecondary
                    )
                }
            }

            if (recentActivity.isEmpty()) {
                Text(
                    text = "No playback events logged yet. Activity appears in real time as listeners play music.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary
                )
            } else {
                recentActivity.take(8).forEachIndexed { idx, ev ->
                    val timeLabel = formatRelativeEventTime(ev.playedAt?.toDate()?.time)
                    val isWatchPing = ev.durationMs > 0L

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isWatchPing) CyanAccent.copy(alpha = 0.16f)
                                    else VioletPrimary.copy(alpha = 0.16f)
                                )
                        ) {
                            Icon(
                                imageVector = if (isWatchPing) Icons.Filled.Schedule else Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = if (isWatchPing) CyanAccent else VioletPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ev.userDisplayName.ifBlank { "Listener" }} • ${ev.songTitle.ifBlank { "Track" }}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = neu.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ev.artistName.ifBlank { "Resonance" }} • $timeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = neu.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isWatchPing) EmeraldSuccess.copy(alpha = 0.16f) else VioletPrimary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (isWatchPing) "+${StreakAchievementEngine.formatWatchTime(ev.durationMs)}" else "PLAY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isWatchPing) EmeraldSuccess else VioletPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (idx < recentActivity.take(8).lastIndex) {
                        HorizontalDivider(color = neu.borderHighlight.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreAndCatalogHealthCard(
    genres: List<GenreAnalyticsItem>,
    publishedCount: Int,
    draftCount: Int,
    offlineAllowedCount: Int
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    NeumorphicCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("admin_genres_health_card")
    ) {
        Column(
            modifier = Modifier.padding(if (responsive.isSmallWidth) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Genres & Catalog Health",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = neu.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsMiniPill(
                    label = "Published",
                    value = "$publishedCount",
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsMiniPill(
                    label = "Drafts",
                    value = "$draftCount",
                    accent = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsMiniPill(
                    label = "Offline Ready",
                    value = "$offlineAllowedCount",
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
            }

            if (genres.isEmpty()) {
                EmptyStateCard(
                    title = "No Genre Metrics Yet",
                    subtitle = "Publish tracks with genre tags to see catalog distribution."
                )
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                genres.forEach { item ->
                    val animFrac by animateFloatAsState(
                        targetValue = item.shareFraction,
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "genre_${item.genre}"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.genre,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = neu.textPrimary
                            )
                            Text(
                                text = "${item.trackCount} tracks • ${item.totalPlays} plays",
                                style = MaterialTheme.typography.labelSmall,
                                color = neu.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(neu.elevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animFrac)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(VioletPrimary, CyanAccent))
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeEventTime(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "Just now"
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}
