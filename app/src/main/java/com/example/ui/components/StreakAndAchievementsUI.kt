package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.UserListeningStats
import com.example.domain.streak.AchievementDefinition
import com.example.domain.streak.AchievementProgress
import com.example.domain.streak.AchievementTier
import com.example.domain.streak.DaySlot
import com.example.domain.streak.StreakAchievementEngine
import com.example.domain.streak.StreakCelebration
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary

private val FlameCoreOrange = Color(0xFFFF6B2B)
private val FlameHotGold = Color(0xFFFFB830)
private val TierBronze = Color(0xFFCD7F32)
private val TierSilver = Color(0xFFA8B5C8)
private val TierGold = Color(0xFFF5B72F)
private val TierDiamond = Color(0xFF38BDF8)

fun tierAccentColor(tier: AchievementTier): Color = when (tier) {
    AchievementTier.BRONZE -> TierBronze
    AchievementTier.SILVER -> TierSilver
    AchievementTier.GOLD -> TierGold
    AchievementTier.DIAMOND -> TierDiamond
}

fun badgeIconFor(badgeId: String): ImageVector = when {
    badgeId.startsWith("streak_") -> Icons.Filled.LocalFireDepartment
    badgeId.startsWith("listen_") -> Icons.Filled.Headphones
    badgeId == "first_note" -> Icons.Filled.MusicNote
    badgeId == "curator" -> Icons.AutoMirrored.Filled.QueueMusic
    badgeId == "superfan" -> Icons.Filled.Favorite
    else -> Icons.Filled.EmojiEvents
}

/**
 * Animated multi-layer living flame for daily streaks with evolving color tiers and rising embers.
 */
@Composable
fun AnimatedStreakFlame(
    streakDays: Int,
    isActiveToday: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    LivingStreakFlame(
        streakDays = streakDays,
        isActiveToday = isActiveToday,
        modifier = modifier,
        size = size
    )
}

/**
 * Compact Neumorphic Daily Streak & Goal card displayed on the Home Screen.
 */
@Composable
fun HomeDailyStreakCard(
    stats: UserListeningStats,
    playlistsCount: Int,
    favouritesCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val todayKey = remember { StreakAchievementEngine.dateKeyForMillis() }
    val yesterdayKey = remember { StreakAchievementEngine.yesterdayKeyForMillis() }
    val activeStreak = StreakAchievementEngine.effectiveCurrentStreak(stats, todayKey, yesterdayKey)
    val isActiveToday = stats.lastActiveDate == todayKey
    val todayMs = StreakAchievementEngine.effectiveTodayListenMs(stats, todayKey)
    val goalProgressTarget = (todayMs.toFloat() / StreakAchievementEngine.DAILY_GOAL_MS.toFloat()).coerceIn(0f, 1f)
    val animatedGoalProgress by animateFloatAsState(
        targetValue = goalProgressTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "home_daily_goal_progress"
    )
    val daySlots = remember(stats.activeDays, todayKey) {
        StreakAchievementEngine.last7DaySlots(stats.activeDays)
    }
    val achievements = remember(stats, playlistsCount, favouritesCount) {
        StreakAchievementEngine.evaluateAchievements(stats, playlistsCount, favouritesCount)
    }
    val unlockedCount = achievements.count { it.isUnlocked }

    val flamePalette = remember(activeStreak, isActiveToday) {
        streakFlamePaletteFor(activeStreak, isActiveToday)
    }

    NeumorphicCard(
        onClick = onClick,
        cornerRadius = 22.dp,
        accentBorder = if (activeStreak > 0) flamePalette.outerColor.copy(alpha = 0.48f) else neu.accent.copy(alpha = 0.25f),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
            .testTag("home_daily_streak_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            StreakCardEmberShimmer(
                streakDays = activeStreak,
                isActiveToday = isActiveToday,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                if (activeStreak > 0) flamePalette.outerColor.copy(alpha = if (neu.isDark) 0.16f else 0.09f)
                                else neu.accent.copy(alpha = 0.07f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AnimatedStreakFlame(
                        streakDays = activeStreak,
                        isActiveToday = isActiveToday,
                        size = 46.dp
                    )
                    Column {
                        Text(
                            text = if (activeStreak > 0) "$activeStreak-Day Streak" else "Start Your Daily Streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isActiveToday) {
                                "Today: ${StreakAchievementEngine.formatWatchTime(todayMs)} / ${StreakAchievementEngine.DAILY_GOAL_MINUTES}m goal"
                            } else if (activeStreak > 0) {
                                "Play a track today to keep your flame alive!"
                            } else {
                                "Listen daily to unlock studio achievements"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = TierGold.copy(alpha = if (neu.isDark) 0.20f else 0.15f),
                    border = BorderStroke(1.dp, TierGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = TierGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$unlockedCount/${achievements.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TierGold
                        )
                    }
                }
            }

            // Daily Goal Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .neumorphicInset(cornerRadius = 50.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedGoalProgress.coerceAtLeast(if (todayMs > 0L) 0.04f else 0f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(FlameCoreOrange, FlameHotGold, VioletPrimary)
                            )
                        )
                )
            }

            // 7-Day Activity Dots
            SevenDayStreakStrip(daySlots = daySlots)
            }
        }
    }
}

/**
 * Embedded Streak & Achievements Card for ProfileScreen.
 */
@Composable
fun ProfileStreakAndAchievementsCard(
    stats: UserListeningStats,
    playlistsCount: Int,
    favouritesCount: Int,
    onViewAllBadges: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    val todayKey = remember { StreakAchievementEngine.dateKeyForMillis() }
    val yesterdayKey = remember { StreakAchievementEngine.yesterdayKeyForMillis() }
    val activeStreak = StreakAchievementEngine.effectiveCurrentStreak(stats, todayKey, yesterdayKey)
    val isActiveToday = stats.lastActiveDate == todayKey
    val todayMs = StreakAchievementEngine.effectiveTodayListenMs(stats, todayKey)
    val daySlots = remember(stats.activeDays, todayKey) {
        StreakAchievementEngine.last7DaySlots(stats.activeDays)
    }
    val achievements = remember(stats, playlistsCount, favouritesCount) {
        StreakAchievementEngine.evaluateAchievements(stats, playlistsCount, favouritesCount)
    }
    val unlockedCount = achievements.count { it.isUnlocked }

    NeumorphicCard(
        onClick = onViewAllBadges,
        cornerRadius = 22.dp,
        accentBorder = FlameCoreOrange.copy(alpha = 0.35f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_streak_achievements_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                    AnimatedStreakFlame(
                        streakDays = activeStreak,
                        isActiveToday = isActiveToday,
                        size = 52.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeStreak > 0) "$activeStreak-Day Streak" else "Daily Listening Streak",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Best: ${maxOf(stats.longestStreak, activeStreak)}d • Total: ${StreakAchievementEngine.formatWatchTime(stats.totalListenMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = neu.accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$unlockedCount/${achievements.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = neu.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Quick Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStreakMetricBox(
                    label = "Today",
                    value = StreakAchievementEngine.formatWatchTime(todayMs),
                    accent = FlameCoreOrange,
                    modifier = Modifier.weight(1f)
                )
                MiniStreakMetricBox(
                    label = "Tracks",
                    value = "${stats.totalSongsPlayed}",
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                MiniStreakMetricBox(
                    label = "Trophies",
                    value = "$unlockedCount",
                    accent = TierGold,
                    modifier = Modifier.weight(1f)
                )
            }

            SevenDayStreakStrip(daySlots = daySlots)

            // Featured Trophy Preview Row (4 badges)
            val previewBadges = remember(achievements) {
                (achievements.filter { it.isUnlocked } + achievements.filter { !it.isUnlocked }).take(4)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                previewBadges.forEach { progress ->
                    val tierColor = tierAccentColor(progress.definition.tier)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (progress.isUnlocked) tierColor.copy(alpha = 0.15f)
                                else neu.elevated.copy(alpha = 0.65f)
                            )
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (progress.isUnlocked) badgeIconFor(progress.definition.id) else Icons.Filled.Lock,
                                contentDescription = progress.definition.title,
                                tint = if (progress.isUnlocked) tierColor else neu.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = progress.definition.title.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (progress.isUnlocked) neu.textPrimary else neu.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            NeumorphicButton(
                onClick = onViewAllBadges,
                isAccent = false,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_open_achievements_button")
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = TierGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Streak & Trophy Vault", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MiniStreakMetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .neumorphicInset(cornerRadius = 14.dp)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = neu.textSecondary
        )
    }
}

@Composable
fun SevenDayStreakStrip(
    daySlots: List<DaySlot>,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val responsive = LocalResponsiveWindowInfo.current
    val circleSize = if (responsive.isSmallWidth) 26.dp else 30.dp
    val checkSize = if (responsive.isSmallWidth) 14.dp else 16.dp

    val infinite = rememberInfiniteTransition(label = "seven_day_strip_pulse")
    val todayPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "today_dot_pulse"
    )
    val effectivePulse = if (reduceMotion) 1f else todayPulse

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        daySlots.forEach { slot ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(circleSize + 6.dp)
                ) {
                    if (slot.isCompleted || slot.isToday) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val glowColor = if (slot.isCompleted) FlameCoreOrange else neu.accent
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glowColor.copy(alpha = if (slot.isToday) 0.34f else 0.24f),
                                        Color.Transparent
                                    )
                                ),
                                radius = (size.minDimension / 2f) * (if (slot.isToday) effectivePulse else 1f)
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(circleSize)
                            .scale(if (slot.isToday && !slot.isCompleted) 0.96f + (effectivePulse - 0.88f) * 0.25f else 1f)
                            .clip(CircleShape)
                            .background(
                                when {
                                    slot.isCompleted -> Brush.linearGradient(listOf(FlameCoreOrange, FlameHotGold))
                                    slot.isToday -> Brush.linearGradient(
                                        listOf(neu.accent.copy(alpha = 0.28f), neu.accent.copy(alpha = 0.14f))
                                    )
                                    else -> Brush.linearGradient(listOf(neu.elevated, neu.elevated))
                                }
                            )
                    ) {
                        if (slot.isCompleted) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Completed ${slot.dayKey}",
                                tint = Color.White,
                                modifier = Modifier.size(checkSize)
                            )
                        } else if (slot.isToday) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .scale(effectivePulse)
                                    .clip(CircleShape)
                                    .background(neu.accent)
                            )
                        }
                    }
                }
                Text(
                    text = slot.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (slot.isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (slot.isToday) neu.accent else neu.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Full-screen Modal Bottom Sheet displaying the animated Streak Ring, 7-day Calendar,
 * Watch-time Insights, and the complete 10-badge Achievements Trophy Grid.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakAndAchievementsSheet(
    stats: UserListeningStats,
    playlistsCount: Int,
    favouritesCount: Int,
    onDismiss: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val todayKey = remember { StreakAchievementEngine.dateKeyForMillis() }
    val yesterdayKey = remember { StreakAchievementEngine.yesterdayKeyForMillis() }
    val activeStreak = StreakAchievementEngine.effectiveCurrentStreak(stats, todayKey, yesterdayKey)
    val isActiveToday = stats.lastActiveDate == todayKey
    val todayMs = StreakAchievementEngine.effectiveTodayListenMs(stats, todayKey)
    val goalFractionTarget = (todayMs.toFloat() / StreakAchievementEngine.DAILY_GOAL_MS.toFloat()).coerceIn(0f, 1f)
    val animatedGoal by animateFloatAsState(
        targetValue = goalFractionTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "sheet_goal_ring"
    )
    val daySlots = remember(stats.activeDays, todayKey) {
        StreakAchievementEngine.last7DaySlots(stats.activeDays)
    }
    val achievements = remember(stats, playlistsCount, favouritesCount) {
        StreakAchievementEngine.evaluateAchievements(stats, playlistsCount, favouritesCount)
    }
    val unlockedCount = achievements.count { it.isUnlocked }
    val maxSheetHeight = (responsive.heightDp.dp * 0.85f).coerceIn(260.dp, 680.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = neu.surface,
        contentColor = neu.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .navigationBarsPadding()
                .testTag("streak_achievements_sheet"),
            contentPadding = PaddingValues(horizontal = responsive.horizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Daily Streak & Trophies",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary
                        )
                        Text(
                            text = "Your live listening consistency & milestones",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TierGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, TierGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "$unlockedCount / ${achievements.size}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TierGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Hero Animated Ring + Flame Card
            item {
                val heroPalette = remember(activeStreak, isActiveToday) {
                    streakFlamePaletteFor(activeStreak, isActiveToday)
                }
                NeumorphicCard(
                    cornerRadius = 24.dp,
                    accentBorder = heroPalette.outerColor.copy(alpha = 0.48f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        StreakCardEmberShimmer(
                            streakDays = activeStreak,
                            isActiveToday = isActiveToday,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(152.dp)
                            ) {
                                AnimatedStreakHeroRing(
                                    progress = animatedGoal,
                                    streakDays = activeStreak,
                                    isActiveToday = isActiveToday,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnimatedStreakFlame(
                                        streakDays = activeStreak,
                                        isActiveToday = isActiveToday,
                                        size = 58.dp
                                    )
                                    Text(
                                        text = "$activeStreak",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = neu.textPrimary
                                    )
                                    Text(
                                        text = if (activeStreak == 1) "DAY" else "DAYS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = heroPalette.outerColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = heroPalette.outerColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, heroPalette.outerColor.copy(alpha = 0.42f))
                            ) {
                                Text(
                                    text = "${heroPalette.tierTitle.uppercase()} TIER",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = heroPalette.outerColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }

                        Text(
                            text = if (todayMs >= StreakAchievementEngine.DAILY_GOAL_MS) {
                                "Daily 15-minute goal smashed! (${StreakAchievementEngine.formatWatchTime(todayMs)} today)"
                            } else {
                                "Daily Goal: ${StreakAchievementEngine.formatWatchTime(todayMs)} of ${StreakAchievementEngine.DAILY_GOAL_MINUTES}m"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = neu.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        SevenDayStreakStrip(daySlots = daySlots)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MiniStreakMetricBox(
                                label = "Best Streak",
                                value = "${maxOf(stats.longestStreak, activeStreak)}d",
                                accent = FlameCoreOrange,
                                modifier = Modifier.weight(1f)
                            )
                            MiniStreakMetricBox(
                                label = "Total Listen",
                                value = StreakAchievementEngine.formatWatchTime(stats.totalListenMs),
                                accent = VioletPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MiniStreakMetricBox(
                                label = "Songs Played",
                                value = "${stats.totalSongsPlayed}",
                                accent = CyanAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    }
                }
            }

            item {
                HorizontalDivider(color = neu.borderHighlight)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Achievements Trophy Vault",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = neu.textPrimary
                )
            }

            // Adaptive Trophy Grid rows (1 col on <340dp / large font compact, 2 cols on standard phones, 3 cols on tablets)
            val cols = responsive.trophyGridColumns.coerceAtLeast(1)
            val rows = achievements.chunked(cols)
            items(rows.size) { rowIdx ->
                val chunk = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    chunk.forEach { badge ->
                        AchievementBadgeCard(
                            progress = badge,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val remaining = cols - chunk.size
                    repeat(remaining) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun AchievementBadgeCard(
    progress: AchievementProgress,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    val def = progress.definition
    val tierColor = tierAccentColor(def.tier)
    val animatedBar by animateFloatAsState(
        targetValue = if (progress.isUnlocked) 1f else progress.fraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "badge_progress_${def.id}"
    )

    NeumorphicCard(
        cornerRadius = 18.dp,
        accentBorder = if (progress.isUnlocked) tierColor.copy(alpha = 0.55f) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (progress.isUnlocked) {
                        Brush.verticalGradient(listOf(tierColor.copy(alpha = 0.14f), Color.Transparent))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (progress.isUnlocked) tierColor.copy(alpha = 0.22f)
                            else neu.elevated
                        )
                ) {
                    Icon(
                        imageVector = if (progress.isUnlocked) badgeIconFor(def.id) else Icons.Filled.Lock,
                        contentDescription = def.title,
                        tint = if (progress.isUnlocked) tierColor else neu.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (progress.isUnlocked) EmeraldSuccess.copy(alpha = 0.18f) else tierColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (progress.isUnlocked) "EARNED" else def.tier.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (progress.isUnlocked) EmeraldSuccess else tierColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = def.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (progress.isUnlocked) neu.textPrimary else neu.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = def.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(neu.elevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedBar)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (progress.isUnlocked) tierColor else neu.accent)
                    )
                }
                Text(
                    text = "${progress.currentValue} / ${def.targetValue} ${def.unitLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (progress.isUnlocked) tierColor else neu.textSecondary
                )
            }
        }
    }
}

/**
 * Celebratory animated modal shown when a user extends their daily streak or unlocks a new achievement.
 */
@Composable
fun AchievementCelebrationDialog(
    celebration: StreakCelebration,
    onDismiss: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    var appeared by remember { mutableStateOf(false) }
    var burstTrigger by remember { mutableStateOf(0) }
    LaunchedEffect(celebration) {
        appeared = true
        burstTrigger += 1
    }

    val popScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "celebration_pop"
    )

    val badge = celebration.badge
    val streakPalette = remember(celebration.streakDays) {
        streakFlamePaletteFor(celebration.streakDays.coerceAtLeast(1), isActiveToday = true)
    }
    val accentColor = badge?.let { tierAccentColor(it.tier) } ?: streakPalette.outerColor

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        NeumorphicCard(
            cornerRadius = 28.dp,
            accentBorder = accentColor.copy(alpha = 0.65f),
            modifier = Modifier
                .fillMaxWidth()
                .scale(popScale)
                .testTag("achievement_celebration_dialog")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                StreakCelebrationFireworksCanvas(
                    accentColor = accentColor,
                    burstTrigger = burstTrigger,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    accentColor.copy(alpha = if (neu.isDark) 0.22f else 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (badge != null) {
                        Surface(
                            onClick = { burstTrigger += 1 },
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.22f),
                            modifier = Modifier.size(90.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = badgeIconFor(badge.id),
                                    contentDescription = badge.title,
                                    tint = accentColor,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accentColor.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "${badge.tier.label.uppercase()} TROPHY",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            onClick = { burstTrigger += 1 },
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier.size(96.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedStreakFlame(
                                    streakDays = celebration.streakDays.coerceAtLeast(1),
                                    isActiveToday = true,
                                    size = 92.dp
                                )
                            }
                        }
                    }

                Text(
                    text = celebration.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = neu.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = celebration.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                NeumorphicButton(
                    onClick = onDismiss,
                    isAccent = true,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("celebration_dismiss_button")
                ) {
                    Text(
                        text = "Keep Listening",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                }
            }
        }
    }
}
